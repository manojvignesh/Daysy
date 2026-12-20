package com.daysy.app.ui.home

import com.daysy.app.data.EventRepository
import com.daysy.app.domain.DirectionLabel
import com.daysy.app.domain.DirectionMode
import com.daysy.app.domain.Event
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EventsHomeStateHolderTest {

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

    private val fixedNow = LocalDateTime(2026, 12, 20, 12, 0)
    private val fixedZone = TimeZone.UTC

    @Test
    fun emptyRepositoryProducesEmptyCards() = runTest {
        val repository = FakeEventRepository()
        val holder = EventsHomeStateHolder(
            eventRepository = repository,
            clock = { fixedNow },
            timeZoneProvider = { fixedZone }
        )

        val state = holder.state.first { !it.isLoading }

        assertEquals(emptyList(), state.cards)
    }

    @Test
    fun populatedEventsProduceFixedWeeksDaysHeroAndDaysSecondaryWithTargetDate() = runTest {
        val futureEvent = Event(
            id = "evt-future",
            title = "Product Launch",
            subtitle = "Public release",
            targetDateTime = LocalDateTime(2027, 5, 12, 0, 0),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.AUTO,
            createdAt = Instant.parse("2026-12-01T00:00:00Z"),
            updatedAt = Instant.parse("2026-12-01T00:00:00Z")
        )
        val pastEvent = Event(
            id = "evt-past",
            title = "Project Kickoff",
            subtitle = null,
            targetDateTime = LocalDateTime(2026, 12, 10, 0, 0),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.AUTO,
            createdAt = Instant.parse("2026-12-01T00:00:00Z"),
            updatedAt = Instant.parse("2026-12-01T00:00:00Z")
        )
        val repository = FakeEventRepository(listOf(futureEvent, pastEvent))
        val holder = EventsHomeStateHolder(
            eventRepository = repository,
            clock = { fixedNow },
            timeZoneProvider = { fixedZone }
        )

        val state = holder.state.first { !it.isLoading }

        assertEquals(2, state.cards.size)

        val futureCard = state.cards[0]
        assertEquals("evt-future", futureCard.eventId)
        assertEquals("Product Launch", futureCard.title)
        assertEquals("Public release", futureCard.subtitle)
        assertEquals("20w 3d", futureCard.heroText)
        assertEquals("143 days left · May 12, 2027", futureCard.secondaryText)
        assertEquals(DirectionLabel.LEFT, futureCard.directionLabel)

        val pastCard = state.cards[1]
        assertEquals("evt-past", pastCard.eventId)
        assertEquals("Project Kickoff", pastCard.title)
        assertNull(pastCard.subtitle)
        assertEquals("1w 3d", pastCard.heroText)
        assertEquals("10 days ago · Dec 10, 2026", pastCard.secondaryText)
        assertEquals(DirectionLabel.AGO, pastCard.directionLabel)
    }

    @Test
    fun startDateTimeControlsProgressPresence() = runTest {
        val withStart = Event(
            id = "evt-with-start",
            title = "Milestone",
            subtitle = null,
            targetDateTime = LocalDateTime(2026, 12, 30, 0, 0),
            hasExplicitHour = false,
            startDateTime = LocalDateTime(2026, 12, 10, 0, 0),
            directionMode = DirectionMode.COUNTDOWN,
            createdAt = Instant.parse("2026-12-01T00:00:00Z"),
            updatedAt = Instant.parse("2026-12-01T00:00:00Z")
        )
        val withoutStart = withStart.copy(
            id = "evt-no-start",
            startDateTime = null
        )
        val repository = FakeEventRepository(listOf(withStart, withoutStart))
        val holder = EventsHomeStateHolder(
            eventRepository = repository,
            clock = { fixedNow },
            timeZoneProvider = { fixedZone }
        )

        val state = holder.state.first { !it.isLoading }

        val cardWithProgress = state.cards.first { it.eventId == "evt-with-start" }
        val cardWithoutProgress = state.cards.first { it.eventId == "evt-no-start" }

        assertNotNull(cardWithProgress.progress)
        assertTrue(cardWithProgress.progress!! in 0f..1f)
        assertNull(cardWithoutProgress.progress)
    }
}
