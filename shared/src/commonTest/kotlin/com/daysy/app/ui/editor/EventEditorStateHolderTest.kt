package com.daysy.app.ui.editor

import com.daysy.app.data.EventRepository
import com.daysy.app.domain.DirectionMode
import com.daysy.app.domain.Event
import com.daysy.app.domain.EventValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EventEditorStateHolderTest {

    private class FakeEventRepository(initial: List<Event> = emptyList()) : EventRepository {
        private val eventsFlow = MutableStateFlow(initial)
        val events: List<Event> get() = eventsFlow.value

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

    private fun createHolder(
        repository: FakeEventRepository = FakeEventRepository(),
        nextId: () -> String = { "evt-new-1" }
    ) = EventEditorStateHolder(
        eventRepository = repository,
        clock = { fixedNow },
        timeZoneProvider = { fixedZone },
        idGenerator = nextId
    )

    @Test
    fun saveReturnsNullAndReportsErrorWhenTitleIsBlank() = runTest {
        val repository = FakeEventRepository()
        val holder = createHolder(repository)
        holder.load(null)
        holder.onTitleChange("   ")
        holder.onTargetDateChange(LocalDate(2027, 1, 10))

        val savedId = holder.save()

        assertNull(savedId)
        assertTrue(EventValidationError.EmptyTitle in holder.state.value.errors)
        assertFalse(holder.state.value.canSave)
        assertTrue(repository.events.isEmpty())
    }

    @Test
    fun saveReturnsNullAndReportsErrorWhenCountdownTargetIsInPast() = runTest {
        val repository = FakeEventRepository()
        val holder = createHolder(repository)
        holder.load(null)
        holder.onTitleChange("Launch Day")
        holder.onDirectionModeChange(DirectionMode.COUNTDOWN)
        holder.onTargetDateChange(LocalDate(2026, 12, 10))

        val savedId = holder.save()

        assertNull(savedId)
        assertTrue(EventValidationError.CountdownTargetInPast in holder.state.value.errors)
        assertFalse(holder.state.value.canSave)
        assertTrue(repository.events.isEmpty())
    }

    @Test
    fun switchingDirectionModeToCountUpWithFutureTargetFlagsError() = runTest {
        val holder = createHolder()
        holder.load(null)
        holder.onTitleChange("Anniversary")
        holder.onTargetDateChange(LocalDate(2027, 5, 12))
        holder.onDirectionModeChange(DirectionMode.AUTO)

        assertTrue(holder.state.value.errors.isEmpty())

        holder.onDirectionModeChange(DirectionMode.COUNT_UP)

        assertTrue(EventValidationError.CountUpTargetInFuture in holder.state.value.errors)
        assertFalse(holder.state.value.canSave)
    }

    @Test
    fun startDateOnOrAfterTargetFlagsStartAfterTarget() = runTest {
        val holder = createHolder()
        holder.load(null)
        holder.onTitleChange("Sprint")
        holder.onTargetDateChange(LocalDate(2026, 12, 30))
        holder.onHasStartDateChange(true)
        holder.onStartDateChange(LocalDate(2026, 12, 30))

        assertTrue(EventValidationError.StartAfterTarget in holder.state.value.errors)
        assertFalse(holder.state.value.canSave)
    }

    @Test
    fun validSavePersistsEventAndReturnsNewEventId() = runTest {
        val repository = FakeEventRepository()
        val holder = createHolder(repository, nextId = { "evt-created-42" })
        holder.load(null)
        holder.onTitleChange("  Product Launch  ")
        holder.onSubtitleChange("  Public release  ")
        holder.onTargetDateChange(LocalDate(2027, 5, 12))
        holder.onHasExplicitHourChange(true)
        holder.onTargetHourChange(9)
        holder.onHasStartDateChange(true)
        holder.onStartDateChange(LocalDate(2026, 12, 1))
        holder.onDirectionModeChange(DirectionMode.COUNTDOWN)

        val savedId = holder.save()

        assertEquals("evt-created-42", savedId)
        assertTrue(holder.state.value.isEditing)
        val saved = repository.getById("evt-created-42")
        assertNotNull(saved)
        assertEquals("Product Launch", saved.title)
        assertEquals("Public release", saved.subtitle)
        assertEquals(LocalDateTime(2027, 5, 12, 9, 0), saved.targetDateTime)
        assertTrue(saved.hasExplicitHour)
        assertEquals(LocalDateTime(2026, 12, 1, 0, 0), saved.startDateTime)
        assertEquals(DirectionMode.COUNTDOWN, saved.directionMode)
    }

    @Test
    fun deleteRemovesEventWhenEditingAndReturnsFalseWhenCreating() = runTest {
        val existing = Event(
            id = "evt-existing",
            title = "Conference",
            subtitle = null,
            targetDateTime = LocalDateTime(2027, 3, 15, 0, 0),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.AUTO,
            createdAt = Instant.parse("2026-12-01T00:00:00Z"),
            updatedAt = Instant.parse("2026-12-01T00:00:00Z")
        )
        val repository = FakeEventRepository(listOf(existing))
        val holder = createHolder(repository)

        holder.load(null)
        assertFalse(holder.delete())

        holder.load("evt-existing")
        assertTrue(holder.state.value.isEditing)
        assertEquals("Conference", holder.state.value.title)

        val deleted = holder.delete()

        assertTrue(deleted)
        assertNull(repository.getById("evt-existing"))
    }

    @Test
    fun livePreviewUpdatesImmediatelyWhenTargetDateOrStartDateChanges() = runTest {
        val holder = createHolder()
        holder.load(null)
        holder.onTitleChange("Milestone")
        holder.onTargetDateChange(LocalDate(2027, 5, 12))

        assertEquals("20w 3d", holder.state.value.previewHero)
        assertEquals("143 days left · May 12, 2027", holder.state.value.previewSecondary)
        assertNull(holder.state.value.previewProgress)

        holder.onTargetDateChange(LocalDate(2026, 12, 30))

        assertEquals("1w 3d", holder.state.value.previewHero)
        assertEquals("10 days left · Dec 30, 2026", holder.state.value.previewSecondary)

        holder.onHasStartDateChange(true)
        holder.onStartDateChange(LocalDate(2026, 12, 10))

        val progress = holder.state.value.previewProgress
        assertNotNull(progress)
        assertTrue(progress in 0.45f..0.55f)
    }
}
