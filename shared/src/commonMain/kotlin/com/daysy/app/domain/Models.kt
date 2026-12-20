package com.daysy.app.domain

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime

enum class DirectionMode {
    AUTO,
    COUNTDOWN,
    COUNT_UP
}

enum class DisplayStyle {
    AUTO,
    COMPACT_UNITS,
    LONG_UNITS,
    NUMERIC
}

enum class SurfaceStyle {
    DYNAMIC,
    LIGHT,
    DARK,
    GLASS
}

enum class WidgetAlignment {
    START,
    CENTER
}

enum class TimeUnitToken(val symbol: String, val label: String) {
    YEARS("Y", "Years"),
    MONTHS("M", "Months"),
    WEEKS("W", "Weeks"),
    DAYS("D", "Days"),
    HOURS("H", "Hours")
}

data class Event(
    val id: String,
    val title: String,
    val subtitle: String?,
    val targetDateTime: LocalDateTime,
    val hasExplicitHour: Boolean,
    val startDateTime: LocalDateTime?,
    val directionMode: DirectionMode,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class FormatSlot(
    val id: String,
    val pattern: String,
    val displayStyle: DisplayStyle,
    val showDecimals: Boolean,
    val order: Int
)

data class WidgetConfig(
    val appWidgetId: Int,
    val eventId: String?,
    val surfaceStyle: SurfaceStyle,
    val showTitle: Boolean,
    val showTargetDate: Boolean,
    val showProgressBar: Boolean,
    val formatSlots: List<FormatSlot>,
    val alignment: WidgetAlignment
)
