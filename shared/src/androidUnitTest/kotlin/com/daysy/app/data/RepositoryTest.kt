package com.daysy.app.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.daysy.app.db.DaysyDatabase
import com.daysy.app.domain.DirectionMode
import com.daysy.app.domain.DisplayStyle
import com.daysy.app.domain.Event
import com.daysy.app.domain.FormatSlot
import com.daysy.app.domain.SurfaceStyle
import com.daysy.app.domain.WidgetAlignment
import com.daysy.app.domain.WidgetConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RepositoryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: DaysyDatabase
    private lateinit var eventRepository: EventRepository
    private lateinit var widgetConfigRepository: WidgetConfigRepository

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply {
                put("foreign_keys", "true")
            }
        )
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        DaysyDatabase.Schema.create(driver)
        database = DaysyDatabase(driver)
        eventRepository = SqlDelightEventRepository(database)
        widgetConfigRepository = SqlDelightWidgetConfigRepository(database)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun upsertObserveUpdateDeleteEventRoundTripsAllFields() = runTest {
        val fullEvent = Event(
            id = "evt-1",
            title = "Annual Release",
            subtitle = "Public milestone",
            targetDateTime = LocalDateTime(2027, 6, 15, 9, 30),
            hasExplicitHour = true,
            startDateTime = LocalDateTime(2026, 12, 1, 0, 0),
            directionMode = DirectionMode.COUNTDOWN,
            createdAt = Instant.parse("2026-12-01T10:00:00.123456Z"),
            updatedAt = Instant.parse("2026-12-01T10:00:00.123456Z")
        )
        val minimalEvent = Event(
            id = "evt-2",
            title = "Project Kickoff",
            subtitle = null,
            targetDateTime = LocalDateTime(2026, 1, 10, 0, 0),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.COUNT_UP,
            createdAt = Instant.parse("2026-12-02T08:00:00Z"),
            updatedAt = Instant.parse("2026-12-02T08:00:00Z")
        )

        eventRepository.upsert(fullEvent)
        eventRepository.upsert(minimalEvent)

        assertEquals(fullEvent, eventRepository.getById("evt-1"))
        assertEquals(minimalEvent, eventRepository.getById("evt-2"))
        assertEquals(listOf(fullEvent, minimalEvent), eventRepository.observeAll().first())

        val updated = fullEvent.copy(
            title = "Annual Release v2",
            subtitle = null,
            startDateTime = null,
            directionMode = DirectionMode.AUTO,
            hasExplicitHour = false,
            updatedAt = Instant.parse("2026-12-05T12:00:00Z")
        )
        eventRepository.upsert(updated)
        assertEquals(updated, eventRepository.getById("evt-1"))
        assertEquals(listOf(updated, minimalEvent), eventRepository.observeAll().first())

        eventRepository.delete("evt-1")
        assertNull(eventRepository.getById("evt-1"))
        assertEquals(listOf(minimalEvent), eventRepository.observeAll().first())
    }

    @Test
    fun saveAndLoadWidgetConfigPreservesOrderedFormatSlots() = runTest {
        val event = sampleEvent("evt-1")
        eventRepository.upsert(event)

        val config = WidgetConfig(
            appWidgetId = 101,
            eventId = event.id,
            surfaceStyle = SurfaceStyle.GLASS,
            showTitle = true,
            showTargetDate = false,
            showProgressBar = true,
            formatSlots = listOf(
                FormatSlot("slot-c", "HH", DisplayStyle.NUMERIC, showDecimals = false, order = 2),
                FormatSlot("slot-a", "MM DD", DisplayStyle.LONG_UNITS, showDecimals = false, order = 0),
                FormatSlot("slot-b", "DD", DisplayStyle.COMPACT_UNITS, showDecimals = true, order = 1)
            ),
            alignment = WidgetAlignment.CENTER
        )

        widgetConfigRepository.save(config)

        val expectedOrdered = config.copy(
            formatSlots = config.formatSlots.sortedBy { it.order }
        )
        assertEquals(expectedOrdered, widgetConfigRepository.getByWidgetId(101))
        assertEquals(listOf(expectedOrdered), widgetConfigRepository.getAll())
        assertEquals(listOf(expectedOrdered), widgetConfigRepository.observeAll().first())
    }

    @Test
    fun updatingWidgetConfigReplacesFormatSlotsWithoutOrphans() = runTest {
        val event = sampleEvent("evt-1")
        eventRepository.upsert(event)

        val initial = WidgetConfig(
            appWidgetId = 202,
            eventId = event.id,
            surfaceStyle = SurfaceStyle.DYNAMIC,
            showTitle = true,
            showTargetDate = true,
            showProgressBar = false,
            formatSlots = listOf(
                FormatSlot("old-1", "DD", DisplayStyle.COMPACT_UNITS, showDecimals = false, order = 0),
                FormatSlot("old-2", "WW DD", DisplayStyle.LONG_UNITS, showDecimals = false, order = 1)
            ),
            alignment = WidgetAlignment.START
        )
        widgetConfigRepository.save(initial)

        val updated = initial.copy(
            surfaceStyle = SurfaceStyle.DARK,
            showProgressBar = true,
            alignment = WidgetAlignment.CENTER,
            formatSlots = listOf(
                FormatSlot("new-1", "MM", DisplayStyle.NUMERIC, showDecimals = true, order = 0)
            )
        )
        widgetConfigRepository.save(updated)

        assertEquals(updated, widgetConfigRepository.getByWidgetId(202))
        val rawSlots = database.daysyQueries.selectFormatSlotsByWidgetId(202L).executeAsList()
        assertEquals(1, rawSlots.size)
        assertEquals("new-1", rawSlots.single().id)
    }

    @Test
    fun updatingLinkedEventPreservesWidgetConfigLink() = runTest {
        val event = sampleEvent("evt-1")
        eventRepository.upsert(event)

        val config = WidgetConfig(
            appWidgetId = 303,
            eventId = event.id,
            surfaceStyle = SurfaceStyle.LIGHT,
            showTitle = true,
            showTargetDate = true,
            showProgressBar = false,
            formatSlots = listOf(
                FormatSlot("slot-1", "DD", DisplayStyle.COMPACT_UNITS, showDecimals = false, order = 0)
            ),
            alignment = WidgetAlignment.START
        )
        widgetConfigRepository.save(config)

        eventRepository.upsert(event.copy(title = "Renamed Event"))

        val reloaded = widgetConfigRepository.getByWidgetId(303)
        assertEquals("evt-1", reloaded?.eventId)
    }

    @Test
    fun deletingLinkedEventNullsEventIdAndPreservesWidgetConfigAndSlots() = runTest {
        val event = sampleEvent("evt-linked")
        eventRepository.upsert(event)

        val slots = listOf(
            FormatSlot("slot-1", "WW DD", DisplayStyle.LONG_UNITS, showDecimals = false, order = 0),
            FormatSlot("slot-2", "DD", DisplayStyle.NUMERIC, showDecimals = false, order = 1)
        )
        val config = WidgetConfig(
            appWidgetId = 404,
            eventId = event.id,
            surfaceStyle = SurfaceStyle.GLASS,
            showTitle = true,
            showTargetDate = true,
            showProgressBar = true,
            formatSlots = slots,
            alignment = WidgetAlignment.CENTER
        )
        widgetConfigRepository.save(config)

        eventRepository.delete(event.id)

        assertNull(eventRepository.getById(event.id))
        val reloaded = widgetConfigRepository.getByWidgetId(404)
        assertEquals(config.copy(eventId = null), reloaded)
        assertEquals(slots, reloaded?.formatSlots)
        assertTrue(widgetConfigRepository.observeAll().first().single().eventId == null)
    }

    @Test
    fun deletingWidgetConfigCascadesToFormatSlots() = runTest {
        val event = sampleEvent("evt-1")
        eventRepository.upsert(event)

        val config = WidgetConfig(
            appWidgetId = 505,
            eventId = event.id,
            surfaceStyle = SurfaceStyle.DARK,
            showTitle = false,
            showTargetDate = false,
            showProgressBar = false,
            formatSlots = listOf(
                FormatSlot("slot-1", "HH", DisplayStyle.COMPACT_UNITS, showDecimals = false, order = 0)
            ),
            alignment = WidgetAlignment.START
        )
        widgetConfigRepository.save(config)

        widgetConfigRepository.delete(505)

        assertNull(widgetConfigRepository.getByWidgetId(505))
        assertTrue(database.daysyQueries.selectFormatSlotsByWidgetId(505L).executeAsList().isEmpty())
    }

    private fun sampleEvent(id: String) = Event(
        id = id,
        title = "Sample Milestone",
        subtitle = "Generic subtitle",
        targetDateTime = LocalDateTime(2027, 4, 20, 0, 0),
        hasExplicitHour = false,
        startDateTime = LocalDateTime(2026, 12, 20, 0, 0),
        directionMode = DirectionMode.COUNTDOWN,
        createdAt = Instant.parse("2026-12-20T00:00:00Z"),
        updatedAt = Instant.parse("2026-12-20T00:00:00Z")
    )
}
