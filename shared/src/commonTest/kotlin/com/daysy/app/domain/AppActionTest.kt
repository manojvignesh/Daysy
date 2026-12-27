package com.daysy.app.domain

import com.daysy.app.data.EventRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppActionTest {

    private class FakeEventRepository : EventRepository {
        private val eventsFlow = MutableStateFlow<List<Event>>(emptyList())
        val events: List<Event> get() = eventsFlow.value

        override fun observeAll(): Flow<List<Event>> = eventsFlow

        override suspend fun getById(id: String): Event? =
            eventsFlow.value.firstOrNull { it.id == id }

        override suspend fun upsert(event: Event) {
            val current = eventsFlow.value.toMutableList()
            val index = current.indexOfFirst { it.id == event.id }
            if (index >= 0) current[index] = event else current.add(event)
            eventsFlow.value = current
        }

        override suspend fun delete(id: String) {
            eventsFlow.value = eventsFlow.value.filterNot { it.id == id }
        }
    }

    private val fixedNow = LocalDateTime(2026, 12, 27, 9, 0)
    private val fixedInstant = Instant.parse("2026-12-27T09:00:00Z")

    @Test
    fun parseCreateEventUriWithAllParams() {
        val action = AppActionParser.parseUri(
            "daysy://event/new?title=Japan%20Trip&subtitle=Tokyo+%26+Kyoto&date=2027-04-10&hour=14&startDate=2026-12-27&direction=COUNTDOWN&save=true&pinWidget=true"
        )
        assertEquals(
            AppAction.CreateEvent(
                title = "Japan Trip",
                subtitle = "Tokyo & Kyoto",
                targetDate = LocalDate(2027, 4, 10),
                targetHour = 14,
                startDate = LocalDate(2026, 12, 27),
                directionMode = DirectionMode.COUNTDOWN,
                saveImmediately = true,
                pinWidget = true
            ),
            action
        )
    }

    @Test
    fun parseCreateEventMinimalDefaults() {
        val action = AppActionParser.parseUri("daysy://event/new?title=Launch")
        assertEquals(
            AppAction.CreateEvent(title = "Launch"),
            action
        )
    }

    @Test
    fun parseOpenEventByPathAndQuery() {
        assertEquals(
            AppAction.OpenEvent("evt-123"),
            AppActionParser.parseUri("daysy://event/evt-123")
        )
        assertEquals(
            AppAction.OpenEvent("evt-456"),
            AppActionParser.parseUri("daysy://event/open?id=evt-456")
        )
        assertNull(AppActionParser.parseUri("daysy://event/open"))
    }

    @Test
    fun parseWidgetConfigureAndPinUris() {
        assertEquals(
            AppAction.ConfigureWidget(appWidgetId = 42, eventId = "evt-1"),
            AppActionParser.parseUri("daysy://widget/config?widgetId=42&eventId=evt-1")
        )
        assertEquals(
            AppAction.PinWidget(
                eventId = "evt-9",
                surfaceStyle = SurfaceStyle.GLASS,
                alignment = WidgetAlignment.CENTER
            ),
            AppActionParser.parseUri("daysy://widget/pin?eventId=evt-9&surface=GLASS&alignment=CENTER")
        )
    }

    @Test
    fun parseInvalidUrisReturnNull() {
        assertNull(AppActionParser.parseUri(null))
        assertNull(AppActionParser.parseUri(""))
        assertNull(AppActionParser.parseUri("https://example.com/event/new"))
        assertNull(AppActionParser.parseUri("daysy://unknown/path"))
    }

    @Test
    fun executorCreatesValidEventAndSavesToRepository() = runTest {
        val repo = FakeEventRepository()
        val executor = AppActionExecutor(
            eventRepository = repo,
            clock = { fixedNow },
            instantClock = { fixedInstant },
            idGenerator = { "evt-agent-1" }
        )

        val result = executor.createEvent(
            AppAction.CreateEvent(
                title = "  New Year  ",
                subtitle = "Party",
                targetDate = LocalDate(2027, 1, 1),
                targetHour = 0,
                directionMode = DirectionMode.COUNTDOWN,
                saveImmediately = true
            )
        )

        val success = assertIs<CreateEventResult.Success>(result)
        assertEquals("evt-agent-1", success.event.id)
        assertEquals("New Year", success.event.title)
        assertEquals("Party", success.event.subtitle)
        assertEquals(LocalDateTime(2027, 1, 1, 0, 0), success.event.targetDateTime)
        assertTrue(success.event.hasExplicitHour)
        assertEquals(1, repo.events.size)
    }

    @Test
    fun executorRejectsInvalidEventWithoutSaving() = runTest {
        val repo = FakeEventRepository()
        val executor = AppActionExecutor(
            eventRepository = repo,
            clock = { fixedNow },
            instantClock = { fixedInstant },
            idGenerator = { "evt-bad" }
        )

        val result = executor.createEvent(
            AppAction.CreateEvent(
                title = "   ",
                targetDate = LocalDate(2026, 1, 1),
                directionMode = DirectionMode.COUNTDOWN,
                saveImmediately = true
            )
        )

        val invalid = assertIs<CreateEventResult.Invalid>(result)
        assertTrue(EventValidationError.EmptyTitle in invalid.errors)
        assertTrue(EventValidationError.CountdownTargetInPast in invalid.errors)
        assertTrue(repo.events.isEmpty())
    }

    @Test
    fun defaultWidgetConfigUsesAutoDisplayStyle() {
        val config = AppActionExecutor.buildDefaultWidgetConfig(
            appWidgetId = 7,
            eventId = "evt-1",
            surfaceStyle = SurfaceStyle.DARK,
            alignment = WidgetAlignment.CENTER,
            slotIdGenerator = { "slot-1" }
        )
        assertEquals(7, config.appWidgetId)
        assertEquals("evt-1", config.eventId)
        assertEquals(SurfaceStyle.DARK, config.surfaceStyle)
        assertEquals(WidgetAlignment.CENTER, config.alignment)
        assertEquals(1, config.formatSlots.size)
        assertEquals(DisplayStyle.AUTO, config.formatSlots.first().displayStyle)
        assertEquals(FormatPreset.WEEKS_DAYS.pattern, config.formatSlots.first().pattern)
    }
}
