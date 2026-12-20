package com.daysy.app.ui.widgetconfig

import com.daysy.app.data.EventRepository
import com.daysy.app.data.WidgetConfigRepository
import com.daysy.app.domain.DirectionMode
import com.daysy.app.domain.DisplayStyle
import com.daysy.app.domain.Event
import com.daysy.app.domain.FormatPreset
import com.daysy.app.domain.FormatSlot
import com.daysy.app.domain.SurfaceStyle
import com.daysy.app.domain.TimeUnitToken
import com.daysy.app.domain.WidgetAlignment
import com.daysy.app.domain.WidgetConfig
import com.daysy.app.domain.patternFromUnits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WidgetConfigStateHolderTest {

    private class FakeEventRepository(initial: List<Event> = emptyList()) : EventRepository {
        private val eventsFlow = MutableStateFlow(initial)

        override fun observeAll(): Flow<List<Event>> = eventsFlow

        override suspend fun getById(id: String): Event? =
            eventsFlow.value.firstOrNull { it.id == id }

        override suspend fun upsert(event: Event) {
            val current = eventsFlow.value.toMutableList()
            val index = current.indexOfFirst { it.id == event.id }
            if (index >= 0) {
                current[index] = event
            } else {
                current.add(event)
            }
            eventsFlow.value = current
        }

        override suspend fun delete(id: String) {
            eventsFlow.value = eventsFlow.value.filterNot { it.id == id }
        }
    }

    private class FakeWidgetConfigRepository(
        initial: List<WidgetConfig> = emptyList()
    ) : WidgetConfigRepository {
        private val configsFlow = MutableStateFlow(initial)
        var lastSaved: WidgetConfig? = null
            private set

        override fun observeAll(): Flow<List<WidgetConfig>> = configsFlow

        override suspend fun getByWidgetId(appWidgetId: Int): WidgetConfig? =
            configsFlow.value.firstOrNull { it.appWidgetId == appWidgetId }

        override suspend fun getAll(): List<WidgetConfig> = configsFlow.value

        override suspend fun save(config: WidgetConfig) {
            lastSaved = config
            val current = configsFlow.value.toMutableList()
            val index = current.indexOfFirst { it.appWidgetId == config.appWidgetId }
            if (index >= 0) {
                current[index] = config
            } else {
                current.add(config)
            }
            configsFlow.value = current
        }

        override suspend fun delete(appWidgetId: Int) {
            configsFlow.value = configsFlow.value.filterNot { it.appWidgetId == appWidgetId }
        }
    }

    private val fixedNow = LocalDateTime(2026, 12, 20, 12, 0)
    private val fixedZone = TimeZone.UTC

    private fun sampleEvent(
        id: String = "evt-1",
        title: String = "Product Launch",
        target: LocalDateTime = LocalDateTime(2027, 5, 12, 0, 0)
    ) = Event(
        id = id,
        title = title,
        subtitle = null,
        targetDateTime = target,
        hasExplicitHour = false,
        startDateTime = LocalDateTime(2026, 12, 1, 0, 0),
        directionMode = DirectionMode.COUNTDOWN,
        createdAt = Instant.parse("2026-12-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-12-01T00:00:00Z")
    )

    private fun createHolder(
        eventRepository: FakeEventRepository = FakeEventRepository(),
        widgetConfigRepository: FakeWidgetConfigRepository = FakeWidgetConfigRepository(),
        idCounter: () -> String = run {
            var next = 1
            { "slot-${next++}" }
        }
    ) = WidgetConfigStateHolder(
        eventRepository = eventRepository,
        widgetConfigRepository = widgetConfigRepository,
        clock = { fixedNow },
        timeZoneProvider = { fixedZone },
        idGenerator = idCounter
    )

    @Test
    fun zeroEventsStartsUnselectedAndOnEventCreatedSelectsAfterReload() = runTest {
        val eventRepo = FakeEventRepository()
        val holder = createHolder(eventRepository = eventRepo)

        holder.load(appWidgetId = 101, initialEventId = null)

        assertNull(holder.state.value.selectedEventId)
        assertTrue(holder.state.value.availableEvents.isEmpty())

        val created = sampleEvent(id = "new-id", title = "Release Day")
        eventRepo.upsert(created)

        holder.onEventCreated("new-id")

        assertEquals("new-id", holder.state.value.selectedEventId)
        assertEquals(listOf(created), holder.state.value.availableEvents)
    }

    @Test
    fun customUnitBuilderYearsAndDaysYieldsPatternYYDDAndDisablesDecimals() = runTest {
        val eventRepo = FakeEventRepository(listOf(sampleEvent(target = LocalDateTime(2028, 1, 10, 0, 0))))
        val holder = createHolder(eventRepository = eventRepo)
        holder.load(appWidgetId = 102, initialEventId = "evt-1")

        holder.openAddSlot()
        holder.selectDraftCustom()
        holder.setDraftCustomUnits(setOf(TimeUnitToken.YEARS, TimeUnitToken.DAYS))

        val draft = holder.state.value.activeSlotDraft
        assertNotNull(draft)
        assertTrue(draft.isCustom)
        assertEquals("YY:DD", patternFromUnits(draft.customUnits))
        assertFalse(draft.decimalsEnabled)
        assertFalse(draft.showDecimals)

        holder.saveSlotDraft()

        val savedSlot = holder.state.value.formatSlots.last()
        assertEquals("YY:DD", savedSlot.pattern)
        assertFalse(savedSlot.showDecimals)
    }

    @Test
    fun singleUnitWeeksPresetEnablesDecimals() = runTest {
        val eventRepo = FakeEventRepository(listOf(sampleEvent()))
        val holder = createHolder(eventRepository = eventRepo)
        holder.load(appWidgetId = 103, initialEventId = "evt-1")

        holder.openAddSlot()
        holder.selectDraftPreset(FormatPreset.WEEKS)
        holder.setDraftShowDecimals(true)

        val draft = holder.state.value.activeSlotDraft
        assertNotNull(draft)
        assertFalse(draft.isCustom)
        assertEquals(FormatPreset.WEEKS, draft.selectedPreset)
        assertTrue(draft.decimalsEnabled)
        assertTrue(draft.showDecimals)
    }

    @Test
    fun removingLastRemainingSlotIsBlocked() = runTest {
        val eventRepo = FakeEventRepository(listOf(sampleEvent()))
        val holder = createHolder(eventRepository = eventRepo)
        holder.load(appWidgetId = 104, initialEventId = "evt-1")

        assertEquals(1, holder.state.value.formatSlots.size)

        holder.removeSlot(0)

        assertEquals(1, holder.state.value.formatSlots.size)
    }

    @Test
    fun moveSlotReindexesSlotsSequentially() = runTest {
        val eventRepo = FakeEventRepository(listOf(sampleEvent()))
        val holder = createHolder(eventRepository = eventRepo)
        holder.load(appWidgetId = 105, initialEventId = "evt-1")

        holder.openAddSlot()
        holder.selectDraftPreset(FormatPreset.DAYS)
        holder.saveSlotDraft()

        val before = holder.state.value.formatSlots
        assertEquals(2, before.size)
        val firstId = before[0].id
        val secondId = before[1].id

        holder.moveSlot(fromIndex = 1, toIndex = 0)

        val after = holder.state.value.formatSlots
        assertEquals(listOf(secondId, firstId), after.map { it.id })
        assertEquals(listOf(0, 1), after.map { it.order })
    }

    @Test
    fun applySavesAndReturnsWidgetConfig() = runTest {
        val eventRepo = FakeEventRepository(listOf(sampleEvent()))
        val widgetRepo = FakeWidgetConfigRepository()
        val holder = createHolder(eventRepository = eventRepo, widgetConfigRepository = widgetRepo)
        holder.load(appWidgetId = 200, initialEventId = "evt-1")

        holder.setSurfaceStyle(SurfaceStyle.GLASS)
        holder.setAlignment(WidgetAlignment.CENTER)
        holder.setShowTitle(true)
        holder.setShowTargetDate(false)
        holder.setShowProgressBar(true)
        holder.setPreviewSize(WidgetPreviewSize.SIZE_2X2)

        holder.openAddSlot()
        holder.selectDraftPreset(FormatPreset.WEEKS)
        holder.setDraftDisplayStyle(DisplayStyle.LONG_UNITS)
        holder.setDraftShowDecimals(true)
        holder.saveSlotDraft()

        val returned = holder.apply()

        assertEquals(returned, widgetRepo.lastSaved)
        assertEquals(200, returned.appWidgetId)
        assertEquals("evt-1", returned.eventId)
        assertEquals(SurfaceStyle.GLASS, returned.surfaceStyle)
        assertEquals(WidgetAlignment.CENTER, returned.alignment)
        assertTrue(returned.showTitle)
        assertFalse(returned.showTargetDate)
        assertTrue(returned.showProgressBar)
        assertEquals(2, returned.formatSlots.size)
        assertEquals(listOf(0, 1), returned.formatSlots.map { it.order })
        assertEquals(FormatSlot(
            id = returned.formatSlots[1].id,
            pattern = "WW",
            displayStyle = DisplayStyle.LONG_UNITS,
            showDecimals = true,
            order = 1
        ), returned.formatSlots[1])
    }
}
