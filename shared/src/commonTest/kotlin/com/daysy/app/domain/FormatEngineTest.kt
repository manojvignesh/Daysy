package com.daysy.app.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FormatEngineTest {

    private val utc = TimeZone.UTC
    private val ny = TimeZone.of("America/New_York")

    private fun event(
        target: LocalDateTime,
        start: LocalDateTime? = null,
        direction: DirectionMode = DirectionMode.AUTO,
        hasExplicitHour: Boolean = false
    ) = Event(
        id = "evt-1",
        title = "Sample Event",
        subtitle = null,
        targetDateTime = target,
        hasExplicitHour = hasExplicitHour,
        startDateTime = start,
        directionMode = direction,
        createdAt = Instant.fromEpochSeconds(0),
        updatedAt = Instant.fromEpochSeconds(0)
    )

    private fun slot(
        pattern: String,
        style: DisplayStyle = DisplayStyle.COMPACT_UNITS,
        showDecimals: Boolean = false
    ) = FormatSlot(
        id = "slot-1",
        pattern = pattern,
        displayStyle = style,
        showDecimals = showDecimals,
        order = 0
    )

    @Test
    fun singleUnitDaysFormatsAllStyles() {
        val now = LocalDateTime(2027, 1, 1, 12, 0)
        val target = LocalDateTime(2027, 1, 1, 12, 0).let {
            LocalDateTime(it.date.plus(143, DateTimeUnit.DAY), LocalTime(0, 0))
        }
        val evt = event(target = target, direction = DirectionMode.COUNTDOWN)

        assertEquals(
            "143d",
            FormatEngine.format(evt, slot("DD", DisplayStyle.COMPACT_UNITS), now, utc).text
        )
        assertEquals(
            "143 days",
            FormatEngine.format(evt, slot("DD", DisplayStyle.LONG_UNITS), now, utc).text
        )
        assertEquals(
            "143",
            FormatEngine.format(evt, slot("DD", DisplayStyle.NUMERIC), now, utc).text
        )
    }

    @Test
    fun singleUnitWeeksWithAndWithoutDecimals() {
        val now = LocalDateTime(2027, 1, 1, 12, 0)
        val target = LocalDateTime(now.date.plus(143, DateTimeUnit.DAY), LocalTime(0, 0))
        val evt = event(target = target, direction = DirectionMode.COUNTDOWN)

        assertEquals(
            "20w",
            FormatEngine.format(evt, slot("WW", DisplayStyle.COMPACT_UNITS, showDecimals = false), now, utc).text
        )
        assertEquals(
            "20.4w",
            FormatEngine.format(evt, slot("WW", DisplayStyle.COMPACT_UNITS, showDecimals = true), now, utc).text
        )
        assertEquals(
            "20.4 weeks",
            FormatEngine.format(evt, slot("WW", DisplayStyle.LONG_UNITS, showDecimals = true), now, utc).text
        )
    }

    @Test
    fun compoundWeeksAndDaysFormatsAllStyles() {
        val now = LocalDateTime(2027, 1, 1, 12, 0)
        val target = LocalDateTime(now.date.plus(143, DateTimeUnit.DAY), LocalTime(0, 0))
        val evt = event(target = target, direction = DirectionMode.COUNTDOWN)

        assertEquals(
            "20w 3d",
            FormatEngine.format(evt, slot("WW:DD", DisplayStyle.COMPACT_UNITS), now, utc).text
        )
        assertEquals(
            "20 weeks 3 days",
            FormatEngine.format(evt, slot("WW:DD", DisplayStyle.LONG_UNITS), now, utc).text
        )
        assertEquals(
            "20:03",
            FormatEngine.format(evt, slot("WW:DD", DisplayStyle.NUMERIC), now, utc).text
        )
    }

    @Test
    fun compoundNumericPreservesSeparatorAndPadding() {
        val now = LocalDateTime(2027, 1, 1, 0, 0)
        val target = LocalDateTime(2027, 3, 5, 0, 0)
        val evt = event(target = target, direction = DirectionMode.COUNTDOWN)

        assertEquals(
            "02·04",
            FormatEngine.format(evt, slot("MM·DD", DisplayStyle.NUMERIC), now, utc).text
        )
        assertEquals(
            "2:4",
            FormatEngine.format(evt, slot("M:D", DisplayStyle.NUMERIC), now, utc).text
        )
    }

    @Test
    fun compoundYearsMonthsDaysAndDaysHours() {
        val now = LocalDateTime(2027, 1, 1, 10, 0)
        val ymdTarget = LocalDateTime(2028, 3, 15, 0, 0)
        val ymdEvent = event(target = ymdTarget, direction = DirectionMode.COUNTDOWN)

        assertEquals(
            "1 year 2 months 14 days",
            FormatEngine.format(ymdEvent, slot("YY:MM:DD", DisplayStyle.LONG_UNITS), now, utc).text
        )

        val dhTarget = LocalDateTime(2027, 1, 3, 11, 0)
        val dhEvent = event(target = dhTarget, direction = DirectionMode.COUNTDOWN, hasExplicitHour = true)

        assertEquals(
            "2 days 1 hour",
            FormatEngine.format(dhEvent, slot("DD:HH", DisplayStyle.LONG_UNITS), now, utc).text
        )
        assertEquals(
            "02:01",
            FormatEngine.format(dhEvent, slot("DD:HH", DisplayStyle.NUMERIC), now, utc).text
        )
    }

    @Test
    fun singularAndPluralRules() {
        val now = LocalDateTime(2027, 1, 1, 12, 0)

        assertEquals(
            "0 days",
            FormatEngine.format(event(LocalDateTime(2027, 1, 1, 0, 0)), slot("DD", DisplayStyle.LONG_UNITS), now, utc).text
        )
        assertEquals(
            "1 day",
            FormatEngine.format(event(LocalDateTime(2027, 1, 2, 0, 0)), slot("DD", DisplayStyle.LONG_UNITS), now, utc).text
        )
        assertEquals(
            "2 days",
            FormatEngine.format(event(LocalDateTime(2027, 1, 3, 0, 0)), slot("DD", DisplayStyle.LONG_UNITS), now, utc).text
        )
        assertEquals(
            "1 week",
            FormatEngine.format(event(LocalDateTime(2027, 1, 8, 0, 0)), slot("WW", DisplayStyle.LONG_UNITS), now, utc).text
        )
        assertEquals(
            "2 weeks",
            FormatEngine.format(event(LocalDateTime(2027, 1, 15, 0, 0)), slot("WW", DisplayStyle.LONG_UNITS), now, utc).text
        )
        assertEquals(
            "1 hour",
            FormatEngine.format(
                event(LocalDateTime(2027, 1, 1, 13, 0), hasExplicitHour = true),
                slot("HH", DisplayStyle.LONG_UNITS),
                now,
                utc
            ).text
        )
        assertEquals(
            "2 hours",
            FormatEngine.format(
                event(LocalDateTime(2027, 1, 1, 14, 0), hasExplicitHour = true),
                slot("HH", DisplayStyle.LONG_UNITS),
                now,
                utc
            ).text
        )
    }

    @Test
    fun directionBoundariesClampAtZeroAndAutoFlips() {
        val now = LocalDateTime(2027, 6, 15, 12, 0)
        val pastTarget = LocalDateTime(2027, 6, 10, 0, 0)
        val futureTarget = LocalDateTime(2027, 6, 20, 0, 0)

        val pastCountdown = FormatEngine.format(
            event(pastTarget, direction = DirectionMode.COUNTDOWN),
            slot("DD", DisplayStyle.COMPACT_UNITS),
            now,
            utc
        )
        assertEquals("0d", pastCountdown.text)
        assertEquals(DirectionLabel.LEFT, pastCountdown.directionLabel)

        val futureCountUp = FormatEngine.format(
            event(futureTarget, direction = DirectionMode.COUNT_UP),
            slot("DD", DisplayStyle.COMPACT_UNITS),
            now,
            utc
        )
        assertEquals("0d", futureCountUp.text)
        assertEquals(DirectionLabel.AGO, futureCountUp.directionLabel)

        val autoFuture = FormatEngine.format(
            event(futureTarget, direction = DirectionMode.AUTO),
            slot("DD", DisplayStyle.COMPACT_UNITS),
            now,
            utc
        )
        assertEquals("5d", autoFuture.text)
        assertEquals(DirectionLabel.LEFT, autoFuture.directionLabel)

        val autoPast = FormatEngine.format(
            event(pastTarget, direction = DirectionMode.AUTO),
            slot("DD", DisplayStyle.COMPACT_UNITS),
            now,
            utc
        )
        assertEquals("5d", autoPast.text)
        assertEquals(DirectionLabel.AGO, autoPast.directionLabel)
    }

    @Test
    fun progressIsNullWithoutStartAndClampedOtherwise() {
        val start = LocalDateTime(2027, 1, 1, 0, 0)
        val target = LocalDateTime(2027, 1, 11, 0, 0)

        assertNull(DurationMath.progress(null, target, LocalDateTime(2027, 1, 5, 0, 0)))
        assertEquals(0f, DurationMath.progress(start, target, LocalDateTime(2026, 12, 25, 0, 0)))
        assertEquals(1f, DurationMath.progress(start, target, LocalDateTime(2027, 1, 20, 0, 0)))

        val mid = DurationMath.progress(start, target, LocalDateTime(2027, 1, 6, 0, 0))
        assertNotNull(mid)
        assertEquals(0.5f, mid, 0.001f)
    }

    @Test
    fun dstSpringForwardDateOnlyCountdownReturnsTwoDays() {
        // America/New_York springs forward on 2027-03-14 (23-hour day)
        val now = LocalDateTime(2027, 3, 13, 12, 0)
        val target = LocalDateTime(2027, 3, 15, 0, 0)
        val evt = event(target = target, direction = DirectionMode.COUNTDOWN)

        val result = FormatEngine.format(evt, slot("DD", DisplayStyle.LONG_UNITS), now, ny)
        assertEquals("2 days", result.text)
    }

    @Test
    fun decimalMonthsMonotonicAcrossFeb28ToMar1NonLeapAndLeap() {
        // Non-leap year 2027
        val target2027 = LocalDateTime(2027, 5, 15, 0, 0)
        val evt2027 = event(target = target2027, direction = DirectionMode.COUNTDOWN)
        val days2027 = listOf(
            LocalDate(2027, 2, 26),
            LocalDate(2027, 2, 27),
            LocalDate(2027, 2, 28),
            LocalDate(2027, 3, 1),
            LocalDate(2027, 3, 2)
        )
        val values2027 = days2027.map { date ->
            val formatted = FormatEngine.format(
                evt2027,
                slot("MM", DisplayStyle.COMPACT_UNITS, showDecimals = true),
                LocalDateTime(date, LocalTime(9, 0)),
                utc
            ).text
            formatted.removeSuffix("m").toDouble()
        }
        for (i in 0 until values2027.lastIndex) {
            assertTrue(
                values2027[i] >= values2027[i + 1],
                "Expected non-leap decimal months to be non-increasing: $values2027"
            )
        }

        // Leap year 2028
        val target2028 = LocalDateTime(2028, 5, 15, 0, 0)
        val evt2028 = event(target = target2028, direction = DirectionMode.COUNTDOWN)
        val days2028 = listOf(
            LocalDate(2028, 2, 27),
            LocalDate(2028, 2, 28),
            LocalDate(2028, 2, 29),
            LocalDate(2028, 3, 1),
            LocalDate(2028, 3, 2)
        )
        val values2028 = days2028.map { date ->
            val formatted = FormatEngine.format(
                evt2028,
                slot("MM", DisplayStyle.COMPACT_UNITS, showDecimals = true),
                LocalDateTime(date, LocalTime(9, 0)),
                utc
            ).text
            formatted.removeSuffix("m").toDouble()
        }
        for (i in 0 until values2028.lastIndex) {
            assertTrue(
                values2028[i] >= values2028[i + 1],
                "Expected leap-year decimal months to be non-increasing: $values2028"
            )
        }
    }

    @Test
    fun forceCompactForSmallWidgetOverridesLongUnits() {
        val now = LocalDateTime(2027, 1, 1, 12, 0)
        val target = LocalDateTime(now.date.plus(143, DateTimeUnit.DAY), LocalTime(0, 0))
        val evt = event(target = target, direction = DirectionMode.COUNTDOWN)

        val formatted = FormatEngine.format(
            event = evt,
            slot = slot("WW:DD", DisplayStyle.LONG_UNITS),
            now = now,
            timeZone = utc,
            forceCompactForSmallWidget = true
        )
        assertEquals("20w 3d", formatted.text)
    }
}
