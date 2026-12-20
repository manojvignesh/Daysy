package com.daysy.app.ui.home

import com.daysy.app.data.EventRepository
import com.daysy.app.domain.DirectionLabel
import com.daysy.app.domain.DisplayStyle
import com.daysy.app.domain.Event
import com.daysy.app.domain.FormatEngine
import com.daysy.app.domain.FormatPreset
import com.daysy.app.domain.FormatSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone

data class EventCardUiModel(
    val eventId: String,
    val title: String,
    val subtitle: String?,
    val heroText: String,
    val secondaryText: String,
    val directionLabel: DirectionLabel,
    val progress: Float?
)

data class EventsHomeUiState(
    val isLoading: Boolean,
    val cards: List<EventCardUiModel>
)

class EventsHomeStateHolder(
    eventRepository: EventRepository,
    private val clock: () -> LocalDateTime,
    private val timeZoneProvider: () -> TimeZone,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {
    private val heroSlot = FormatSlot(
        id = "home-hero",
        pattern = FormatPreset.WEEKS_DAYS.pattern,
        displayStyle = DisplayStyle.COMPACT_UNITS,
        showDecimals = false,
        order = 0
    )

    private val daysSlot = FormatSlot(
        id = "home-days",
        pattern = FormatPreset.DAYS.pattern,
        displayStyle = DisplayStyle.LONG_UNITS,
        showDecimals = false,
        order = 1
    )

    val state: StateFlow<EventsHomeUiState> = eventRepository.observeAll()
        .map { events ->
            val now = clock()
            val timeZone = timeZoneProvider()
            EventsHomeUiState(
                isLoading = false,
                cards = events.map { event -> event.toCardUiModel(now, timeZone) }
            )
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = EventsHomeUiState(isLoading = true, cards = emptyList())
        )

    private fun Event.toCardUiModel(now: LocalDateTime, timeZone: TimeZone): EventCardUiModel {
        val hero = FormatEngine.format(this, heroSlot, now, timeZone)
        val days = FormatEngine.format(this, daysSlot, now, timeZone)
        val formattedDate = formatTargetDate(targetDateTime.date)
        val secondary = when (hero.directionLabel) {
            DirectionLabel.LEFT -> "${days.text} left · $formattedDate"
            DirectionLabel.AGO -> "${days.text} ago · $formattedDate"
            DirectionLabel.NONE -> "Today · $formattedDate"
        }
        return EventCardUiModel(
            eventId = id,
            title = title,
            subtitle = subtitle,
            heroText = hero.text,
            secondaryText = secondary,
            directionLabel = hero.directionLabel,
            progress = hero.progress
        )
    }
}

internal fun formatTargetDate(date: LocalDate): String {
    val month = when (date.month) {
        Month.JANUARY -> "Jan"
        Month.FEBRUARY -> "Feb"
        Month.MARCH -> "Mar"
        Month.APRIL -> "Apr"
        Month.MAY -> "May"
        Month.JUNE -> "Jun"
        Month.JULY -> "Jul"
        Month.AUGUST -> "Aug"
        Month.SEPTEMBER -> "Sep"
        Month.OCTOBER -> "Oct"
        Month.NOVEMBER -> "Nov"
        Month.DECEMBER -> "Dec"
    }
    return "$month ${date.dayOfMonth}, ${date.year}"
}
