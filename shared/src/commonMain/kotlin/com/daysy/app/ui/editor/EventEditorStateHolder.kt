package com.daysy.app.ui.editor

import com.daysy.app.data.EventRepository
import com.daysy.app.domain.DirectionLabel
import com.daysy.app.domain.DirectionMode
import com.daysy.app.domain.DisplayStyle
import com.daysy.app.domain.Event
import com.daysy.app.domain.EventValidationError
import com.daysy.app.domain.EventValidator
import com.daysy.app.domain.FormatEngine
import com.daysy.app.domain.FormatPreset
import com.daysy.app.domain.FormatSlot
import com.daysy.app.ui.home.formatTargetDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.random.Random

data class EventEditorUiState(
    val isEditing: Boolean,
    val title: String,
    val subtitle: String,
    val targetDate: LocalDate,
    val hasExplicitHour: Boolean,
    val targetHour: Int,
    val hasStartDate: Boolean,
    val startDate: LocalDate,
    val directionMode: DirectionMode,
    val errors: List<EventValidationError>,
    val previewHero: String,
    val previewSecondary: String,
    val previewProgress: Float?,
    val canSave: Boolean
)

class EventEditorStateHolder(
    private val eventRepository: EventRepository,
    private val clock: () -> LocalDateTime,
    private val timeZoneProvider: () -> TimeZone,
    private val idGenerator: () -> String = ::defaultEventId
) {
    private val heroSlot = FormatSlot(
        id = "editor-hero",
        pattern = FormatPreset.WEEKS_DAYS.pattern,
        displayStyle = DisplayStyle.COMPACT_UNITS,
        showDecimals = false,
        order = 0
    )

    private val daysSlot = FormatSlot(
        id = "editor-days",
        pattern = FormatPreset.DAYS.pattern,
        displayStyle = DisplayStyle.LONG_UNITS,
        showDecimals = false,
        order = 1
    )

    private var editingEventId: String? = null
    private var existingCreatedAt: Instant? = null

    private val _state = MutableStateFlow(buildInitialState())
    val state: StateFlow<EventEditorUiState> = _state.asStateFlow()

    suspend fun load(eventId: String?) {
        if (eventId == null) {
            editingEventId = null
            existingCreatedAt = null
            _state.value = buildInitialState()
            return
        }

        val existing = eventRepository.getById(eventId)
        if (existing == null) {
            editingEventId = null
            existingCreatedAt = null
            _state.value = buildInitialState()
            return
        }

        val now = clock()
        editingEventId = existing.id
        existingCreatedAt = existing.createdAt
        _state.value = recompute(
            isEditing = true,
            title = existing.title,
            subtitle = existing.subtitle.orEmpty(),
            targetDate = existing.targetDateTime.date,
            hasExplicitHour = existing.hasExplicitHour,
            targetHour = existing.targetDateTime.hour,
            hasStartDate = existing.startDateTime != null,
            startDate = existing.startDateTime?.date ?: now.date,
            directionMode = existing.directionMode,
            now = now
        )
    }

    fun onTitleChange(value: String) = update { it.copy(title = value) }

    fun onSubtitleChange(value: String) = update { it.copy(subtitle = value) }

    fun onTargetDateChange(value: LocalDate) = update { it.copy(targetDate = value) }

    fun onHasExplicitHourChange(enabled: Boolean) = update { it.copy(hasExplicitHour = enabled) }

    fun onTargetHourChange(hour: Int) = update { it.copy(targetHour = hour.coerceIn(0, 23)) }

    fun onHasStartDateChange(enabled: Boolean) = update { it.copy(hasStartDate = enabled) }

    fun onStartDateChange(value: LocalDate) = update { it.copy(startDate = value) }

    fun onDirectionModeChange(mode: DirectionMode) = update { it.copy(directionMode = mode) }

    fun applyPrefill(action: com.daysy.app.domain.AppAction.CreateEvent) = update { current ->
        current.copy(
            title = action.title ?: current.title,
            subtitle = action.subtitle ?: current.subtitle,
            targetDate = action.targetDate ?: current.targetDate,
            hasExplicitHour = if (action.targetHour != null) true else current.hasExplicitHour,
            targetHour = action.targetHour?.coerceIn(0, 23) ?: current.targetHour,
            hasStartDate = if (action.startDate != null) true else current.hasStartDate,
            startDate = action.startDate ?: current.startDate,
            directionMode = action.directionMode
        )
    }

    suspend fun save(): String? {
        val now = clock()
        val timeZone = timeZoneProvider()
        val current = _state.value
        val refreshed = recompute(
            isEditing = current.isEditing,
            title = current.title,
            subtitle = current.subtitle,
            targetDate = current.targetDate,
            hasExplicitHour = current.hasExplicitHour,
            targetHour = current.targetHour,
            hasStartDate = current.hasStartDate,
            startDate = current.startDate,
            directionMode = current.directionMode,
            now = now
        )
        _state.value = refreshed

        if (refreshed.errors.isNotEmpty()) {
            return null
        }

        val nowInstant = now.toInstant(timeZone)
        val eventId = editingEventId ?: idGenerator()
        val createdAt = existingCreatedAt ?: nowInstant
        val targetDateTime = LocalDateTime(
            date = refreshed.targetDate,
            time = LocalTime(if (refreshed.hasExplicitHour) refreshed.targetHour else 0, 0)
        )
        val startDateTime = if (refreshed.hasStartDate) {
            LocalDateTime(refreshed.startDate, LocalTime(0, 0))
        } else {
            null
        }

        val event = Event(
            id = eventId,
            title = refreshed.title.trim(),
            subtitle = refreshed.subtitle.trim().ifBlank { null },
            targetDateTime = targetDateTime,
            hasExplicitHour = refreshed.hasExplicitHour,
            startDateTime = startDateTime,
            directionMode = refreshed.directionMode,
            createdAt = createdAt,
            updatedAt = nowInstant
        )

        eventRepository.upsert(event)
        editingEventId = event.id
        existingCreatedAt = event.createdAt
        _state.value = refreshed.copy(isEditing = true)
        return event.id
    }

    suspend fun delete(): Boolean {
        val id = editingEventId ?: return false
        eventRepository.delete(id)
        editingEventId = null
        existingCreatedAt = null
        _state.value = buildInitialState()
        return true
    }

    private fun buildInitialState(): EventEditorUiState {
        val now = clock()
        return recompute(
            isEditing = false,
            title = "",
            subtitle = "",
            targetDate = now.date.plus(DEFAULT_OFFSET_DAYS, DateTimeUnit.DAY),
            hasExplicitHour = false,
            targetHour = DEFAULT_TARGET_HOUR,
            hasStartDate = false,
            startDate = now.date,
            directionMode = DirectionMode.AUTO,
            now = now
        )
    }

    private fun update(transform: (EventEditorUiState) -> EventEditorUiState) {
        val next = transform(_state.value)
        _state.value = recompute(
            isEditing = next.isEditing,
            title = next.title,
            subtitle = next.subtitle,
            targetDate = next.targetDate,
            hasExplicitHour = next.hasExplicitHour,
            targetHour = next.targetHour,
            hasStartDate = next.hasStartDate,
            startDate = next.startDate,
            directionMode = next.directionMode,
            now = clock()
        )
    }

    private fun recompute(
        isEditing: Boolean,
        title: String,
        subtitle: String,
        targetDate: LocalDate,
        hasExplicitHour: Boolean,
        targetHour: Int,
        hasStartDate: Boolean,
        startDate: LocalDate,
        directionMode: DirectionMode,
        now: LocalDateTime
    ): EventEditorUiState {
        val clampedHour = targetHour.coerceIn(0, 23)
        val targetDateTime = LocalDateTime(
            date = targetDate,
            time = LocalTime(if (hasExplicitHour) clampedHour else 0, 0)
        )
        val startDateTime = if (hasStartDate) {
            LocalDateTime(startDate, LocalTime(0, 0))
        } else {
            null
        }

        val errors = EventValidator.validate(
            title = title,
            targetDateTime = targetDateTime,
            hasExplicitHour = hasExplicitHour,
            startDateTime = startDateTime,
            directionMode = directionMode,
            now = now
        )

        val timeZone = timeZoneProvider()
        val nowInstant = now.toInstant(timeZone)
        val previewEvent = Event(
            id = editingEventId ?: "preview",
            title = title.trim().ifBlank { "Untitled event" },
            subtitle = subtitle.trim().ifBlank { null },
            targetDateTime = targetDateTime,
            hasExplicitHour = hasExplicitHour,
            startDateTime = startDateTime,
            directionMode = directionMode,
            createdAt = existingCreatedAt ?: nowInstant,
            updatedAt = nowInstant
        )

        val hero = FormatEngine.format(previewEvent, heroSlot, now, timeZone)
        val days = FormatEngine.format(previewEvent, daysSlot, now, timeZone)
        val formattedDate = formatTargetDate(targetDate)
        val hourSuffix = if (hasExplicitHour) {
            " · ${clampedHour.toString().padStart(2, '0')}:00"
        } else {
            ""
        }
        val secondary = when (hero.directionLabel) {
            DirectionLabel.LEFT -> "${days.text} left · $formattedDate$hourSuffix"
            DirectionLabel.AGO -> "${days.text} ago · $formattedDate$hourSuffix"
            DirectionLabel.NONE -> "Today · $formattedDate$hourSuffix"
        }

        return EventEditorUiState(
            isEditing = isEditing,
            title = title,
            subtitle = subtitle,
            targetDate = targetDate,
            hasExplicitHour = hasExplicitHour,
            targetHour = clampedHour,
            hasStartDate = hasStartDate,
            startDate = startDate,
            directionMode = directionMode,
            errors = errors,
            previewHero = hero.text,
            previewSecondary = secondary,
            previewProgress = hero.progress,
            canSave = errors.isEmpty()
        )
    }

    private companion object {
        const val DEFAULT_OFFSET_DAYS = 30
        const val DEFAULT_TARGET_HOUR = 9
    }
}

private fun defaultEventId(): String = buildString(20) {
    val chars = "0123456789abcdef"
    repeat(20) { append(chars[Random.nextInt(chars.length)]) }
}
