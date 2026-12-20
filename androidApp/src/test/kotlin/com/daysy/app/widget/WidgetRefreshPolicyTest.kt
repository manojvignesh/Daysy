package com.daysy.app.widget

import com.daysy.app.domain.DisplayStyle
import com.daysy.app.domain.FormatSlot
import com.daysy.app.domain.SurfaceStyle
import com.daysy.app.domain.WidgetAlignment
import com.daysy.app.domain.WidgetConfig
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WidgetRefreshPolicyTest {

    private val utc = TimeZone.UTC

    private fun slot(id: String, pattern: String, order: Int = 0) = FormatSlot(
        id = id,
        pattern = pattern,
        displayStyle = DisplayStyle.COMPACT_UNITS,
        showDecimals = false,
        order = order
    )

    private fun config(appWidgetId: Int, vararg patterns: String) = WidgetConfig(
        appWidgetId = appWidgetId,
        eventId = "event-1",
        surfaceStyle = SurfaceStyle.DYNAMIC,
        showTitle = true,
        showTargetDate = false,
        showProgressBar = false,
        formatSlots = patterns.mapIndexed { index, pattern -> slot("s$index", pattern, index) },
        alignment = WidgetAlignment.START
    )

    @Test
    fun emptyConfigs_schedulesNextMidnightPlusOneMinute() {
        val now = Instant.parse("2026-12-20T14:35:00Z")
        // Next midnight UTC: 2026-12-21T00:00:00Z -> +1 min = 2026-12-21T00:01:00Z
        // Delay: 9h 26m = 566 min = 33_960_000 ms
        assertFalse(WidgetRefreshPolicy.needsHourlyRefresh(emptyList()))
        assertEquals(
            33_960_000L,
            WidgetRefreshPolicy.nextDelayMillis(emptyList(), now, utc)
        )
    }

    @Test
    fun dateOnlyConfigs_schedulesNextMidnightPlusOneMinute() {
        val configs = listOf(
            config(1, "DD"),
            config(2, "WW:DD", "MM:DD")
        )
        val now = Instant.parse("2026-12-20T10:15:30Z")
        // Next midnight + 1 min: 2026-12-21T00:01:00Z
        // Delay: 13h 45m 30s = 49_530_000 ms
        assertFalse(WidgetRefreshPolicy.needsHourlyRefresh(configs))
        assertEquals(
            49_530_000L,
            WidgetRefreshPolicy.nextDelayMillis(configs, now, utc)
        )
    }

    @Test
    fun configWithHours_schedulesNextTopOfHourPlusOneMinute() {
        val configs = listOf(
            config(1, "DD"),
            config(2, "DD:HH")
        )
        val now = Instant.parse("2026-12-20T14:35:00Z")
        // Next top of hour + 1 min: 2026-12-20T15:01:00Z
        // Delay: 26 min = 1_560_000 ms
        assertTrue(WidgetRefreshPolicy.needsHourlyRefresh(configs))
        assertEquals(
            1_560_000L,
            WidgetRefreshPolicy.nextDelayMillis(configs, now, utc)
        )
    }

    @Test
    fun configWithSingleHToken_needsHourlyRefresh() {
        val configs = listOf(config(1, "H"))
        val now = Instant.parse("2026-12-20T23:59:30Z")
        // Next top of hour + 1 min: 2026-12-21T00:01:00Z
        // Delay: 90s = 90_000 ms
        assertTrue(WidgetRefreshPolicy.needsHourlyRefresh(configs))
        assertEquals(
            90_000L,
            WidgetRefreshPolicy.nextDelayMillis(configs, now, utc)
        )
    }

    @Test
    fun previewConfigWithNonPositiveId_isIgnored() {
        val configs = listOf(
            config(0, "DD:HH"),
            config(-1, "H"),
            config(42, "DD")
        )
        val now = Instant.parse("2026-12-20T14:35:00Z")
        // Preview configs (appWidgetId <= 0) must not force hourly refresh.
        assertFalse(WidgetRefreshPolicy.needsHourlyRefresh(configs))
        assertEquals(
            33_960_000L,
            WidgetRefreshPolicy.nextDelayMillis(configs, now, utc)
        )
    }
}
