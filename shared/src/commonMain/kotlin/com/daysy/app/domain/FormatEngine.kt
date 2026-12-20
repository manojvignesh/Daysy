package com.daysy.app.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.periodUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

object FormatEngine {
    private const val HOURS_PER_DAY = 24L
    private const val HOURS_PER_WEEK = 7L * HOURS_PER_DAY

    fun format(
        event: Event,
        slot: FormatSlot,
        now: LocalDateTime,
        timeZone: TimeZone,
        forceCompactForSmallWidget: Boolean = false,
        preferLongUnits: Boolean = false
    ): FormattedDuration {
        val progress = DurationMath.progress(event.startDateTime, event.targetDateTime, now)
        val parseResult = PatternParser.parse(slot.pattern)
        if (parseResult !is PatternResult.Valid) {
            return FormattedDuration(
                text = "—",
                directionLabel = DirectionLabel.NONE,
                progress = progress
            )
        }

        val pattern = parseResult.pattern
        val effectiveStyle = when (slot.displayStyle) {
            DisplayStyle.AUTO -> if (preferLongUnits && !forceCompactForSmallWidget) {
                DisplayStyle.LONG_UNITS
            } else {
                DisplayStyle.COMPACT_UNITS
            }
            DisplayStyle.LONG_UNITS -> if (forceCompactForSmallWidget) {
                DisplayStyle.COMPACT_UNITS
            } else {
                DisplayStyle.LONG_UNITS
            }
            DisplayStyle.COMPACT_UNITS -> DisplayStyle.COMPACT_UNITS
            DisplayStyle.NUMERIC -> DisplayStyle.NUMERIC
        }

        val effectiveTargetDateTime = if (event.hasExplicitHour) {
            event.targetDateTime
        } else {
            LocalDateTime(event.targetDateTime.date, LocalTime(0, 0))
        }

        if (pattern.usesHours) {
            val nowInstant = now.toInstant(timeZone)
            val targetInstant = effectiveTargetDateTime.toInstant(timeZone)
            val (directionLabel, earlier, later) = resolveBounds(
                mode = event.directionMode,
                isTargetFuture = targetInstant > nowInstant,
                isTargetPast = targetInstant < nowInstant,
                now = nowInstant,
                target = targetInstant
            )
            val formattedText = formatElapsed(pattern, effectiveStyle, earlier, later, timeZone)
            return FormattedDuration(formattedText, directionLabel, progress)
        } else {
            val nowDate = now.date
            val targetDate = effectiveTargetDateTime.date
            val (directionLabel, earlier, later) = resolveBounds(
                mode = event.directionMode,
                isTargetFuture = targetDate > nowDate,
                isTargetPast = targetDate < nowDate,
                now = nowDate,
                target = targetDate
            )
            val formattedText = formatDateOnly(pattern, effectiveStyle, slot.showDecimals, earlier, later)
            return FormattedDuration(formattedText, directionLabel, progress)
        }
    }

    private data class Bounds<T>(
        val directionLabel: DirectionLabel,
        val earlier: T,
        val later: T
    )

    private fun <T> resolveBounds(
        mode: DirectionMode,
        isTargetFuture: Boolean,
        isTargetPast: Boolean,
        now: T,
        target: T
    ): Bounds<T> = when (mode) {
        DirectionMode.COUNTDOWN -> if (isTargetFuture) {
            Bounds(DirectionLabel.LEFT, now, target)
        } else {
            Bounds(DirectionLabel.LEFT, now, now)
        }
        DirectionMode.COUNT_UP -> if (isTargetPast) {
            Bounds(DirectionLabel.AGO, target, now)
        } else {
            Bounds(DirectionLabel.AGO, now, now)
        }
        DirectionMode.AUTO -> when {
            isTargetFuture -> Bounds(DirectionLabel.LEFT, now, target)
            isTargetPast -> Bounds(DirectionLabel.AGO, target, now)
            else -> Bounds(DirectionLabel.NONE, now, now)
        }
    }

    private fun formatDateOnly(
        pattern: ParsedPattern,
        style: DisplayStyle,
        showDecimals: Boolean,
        earlier: LocalDate,
        later: LocalDate
    ): String {
        if (pattern.isSingleUnit) {
            val token = pattern.tokens.first()
            if (showDecimals && token.unit in setOf(TimeUnitToken.YEARS, TimeUnitToken.MONTHS, TimeUnitToken.WEEKS)) {
                val decimalValue = when (token.unit) {
                    TimeUnitToken.YEARS -> DurationMath.decimalYears(earlier, later)
                    TimeUnitToken.MONTHS -> DurationMath.decimalMonths(earlier, later)
                    TimeUnitToken.WEEKS -> DurationMath.decimalWeeks(earlier, later)
                    else -> 0.0
                }
                val numText = DurationMath.formatOneDecimal(decimalValue)
                return formatSingleDecimal(numText, token, style)
            }

            val value = when (token.unit) {
                TimeUnitToken.YEARS -> earlier.periodUntil(later).years.toLong()
                TimeUnitToken.MONTHS -> earlier.periodUntil(later).let { it.years * 12L + it.months }
                TimeUnitToken.WEEKS -> earlier.daysUntil(later).toLong() / 7L
                TimeUnitToken.DAYS -> earlier.daysUntil(later).toLong()
                TimeUnitToken.HOURS -> 0L
            }.coerceAtLeast(0L)
            return formatSingleWhole(value, token, style)
        }

        var cursor = earlier
        val values = pattern.tokens.map { token ->
            val value = when (token.unit) {
                TimeUnitToken.YEARS -> {
                    val years = cursor.periodUntil(later).years.coerceAtLeast(0)
                    cursor = cursor.plus(years, DateTimeUnit.YEAR)
                    years.toLong()
                }
                TimeUnitToken.MONTHS -> {
                    val period = cursor.periodUntil(later)
                    val months = (period.years * 12 + period.months).coerceAtLeast(0)
                    cursor = cursor.plus(months, DateTimeUnit.MONTH)
                    months.toLong()
                }
                TimeUnitToken.WEEKS -> {
                    val weeks = (cursor.daysUntil(later) / 7).coerceAtLeast(0)
                    cursor = cursor.plus(weeks * 7, DateTimeUnit.DAY)
                    weeks.toLong()
                }
                TimeUnitToken.DAYS -> {
                    val days = cursor.daysUntil(later).coerceAtLeast(0)
                    cursor = cursor.plus(days, DateTimeUnit.DAY)
                    days.toLong()
                }
                TimeUnitToken.HOURS -> 0L
            }
            value
        }

        return formatCompound(pattern, values, style)
    }

    private fun formatElapsed(
        pattern: ParsedPattern,
        style: DisplayStyle,
        earlier: Instant,
        later: Instant,
        timeZone: TimeZone
    ): String {
        val totalHours = (later - earlier).inWholeHours.coerceAtLeast(0L)

        if (pattern.isSingleUnit) {
            val token = pattern.tokens.first()
            return formatSingleWhole(totalHours, token, style)
        }

        var cursorInstant = earlier
        var remainingHours = totalHours

        val values = pattern.tokens.map { token ->
            when (token.unit) {
                TimeUnitToken.YEARS -> {
                    val cursorDateTime = cursorInstant.toLocalDateTime(timeZone)
                    val laterDateTime = later.toLocalDateTime(timeZone)
                    var years = cursorDateTime.date.periodUntil(laterDateTime.date).years.coerceAtLeast(0)
                    var nextInstant = LocalDateTime(
                        cursorDateTime.date.plus(years, DateTimeUnit.YEAR),
                        cursorDateTime.time
                    ).toInstant(timeZone)
                    while (years > 0 && nextInstant > later) {
                        years--
                        nextInstant = LocalDateTime(
                            cursorDateTime.date.plus(years, DateTimeUnit.YEAR),
                            cursorDateTime.time
                        ).toInstant(timeZone)
                    }
                    cursorInstant = nextInstant
                    remainingHours = (later - cursorInstant).inWholeHours.coerceAtLeast(0L)
                    years.toLong()
                }
                TimeUnitToken.MONTHS -> {
                    val cursorDateTime = cursorInstant.toLocalDateTime(timeZone)
                    val laterDateTime = later.toLocalDateTime(timeZone)
                    val period = cursorDateTime.date.periodUntil(laterDateTime.date)
                    var months = (period.years * 12 + period.months).coerceAtLeast(0)
                    var nextInstant = LocalDateTime(
                        cursorDateTime.date.plus(months, DateTimeUnit.MONTH),
                        cursorDateTime.time
                    ).toInstant(timeZone)
                    while (months > 0 && nextInstant > later) {
                        months--
                        nextInstant = LocalDateTime(
                            cursorDateTime.date.plus(months, DateTimeUnit.MONTH),
                            cursorDateTime.time
                        ).toInstant(timeZone)
                    }
                    cursorInstant = nextInstant
                    remainingHours = (later - cursorInstant).inWholeHours.coerceAtLeast(0L)
                    months.toLong()
                }
                TimeUnitToken.WEEKS -> {
                    val weeks = remainingHours / HOURS_PER_WEEK
                    remainingHours %= HOURS_PER_WEEK
                    weeks
                }
                TimeUnitToken.DAYS -> {
                    val days = remainingHours / HOURS_PER_DAY
                    remainingHours %= HOURS_PER_DAY
                    days
                }
                TimeUnitToken.HOURS -> {
                    val hours = remainingHours.coerceAtLeast(0L)
                    remainingHours = 0L
                    hours
                }
            }
        }

        return formatCompound(pattern, values, style)
    }

    private fun formatSingleWhole(value: Long, token: ParsedToken, style: DisplayStyle): String =
        when (style) {
            DisplayStyle.AUTO, DisplayStyle.COMPACT_UNITS -> "$value${compactSuffix(token.unit)}"
            DisplayStyle.LONG_UNITS -> "$value ${longUnit(token.unit, isSingular = value == 1L)}"
            DisplayStyle.NUMERIC -> value.toString().padStart(token.padWidth, '0')
        }

    private fun formatSingleDecimal(formattedValue: String, token: ParsedToken, style: DisplayStyle): String =
        when (style) {
            DisplayStyle.AUTO, DisplayStyle.COMPACT_UNITS -> "$formattedValue${compactSuffix(token.unit)}"
            DisplayStyle.LONG_UNITS -> "$formattedValue ${longUnit(token.unit, isSingular = false)}"
            DisplayStyle.NUMERIC -> formattedValue
        }

    private fun formatCompound(
        pattern: ParsedPattern,
        values: List<Long>,
        style: DisplayStyle
    ): String = when (style) {
        DisplayStyle.AUTO, DisplayStyle.COMPACT_UNITS -> pattern.tokens.zip(values).joinToString(" ") { (token, value) ->
            "$value${compactSuffix(token.unit)}"
        }
        DisplayStyle.LONG_UNITS -> pattern.tokens.zip(values).joinToString(" ") { (token, value) ->
            "$value ${longUnit(token.unit, isSingular = value == 1L)}"
        }
        DisplayStyle.NUMERIC -> buildString {
            for (i in pattern.tokens.indices) {
                val token = pattern.tokens[i]
                val value = values[i]
                append(value.toString().padStart(token.padWidth, '0'))
                if (i < pattern.separators.size) {
                    append(pattern.separators[i])
                }
            }
        }
    }

    private fun compactSuffix(unit: TimeUnitToken): String = when (unit) {
        TimeUnitToken.YEARS -> "y"
        TimeUnitToken.MONTHS -> "m"
        TimeUnitToken.WEEKS -> "w"
        TimeUnitToken.DAYS -> "d"
        TimeUnitToken.HOURS -> "h"
    }

    private fun longUnit(unit: TimeUnitToken, isSingular: Boolean): String = when (unit) {
        TimeUnitToken.YEARS -> if (isSingular) "year" else "years"
        TimeUnitToken.MONTHS -> if (isSingular) "month" else "months"
        TimeUnitToken.WEEKS -> if (isSingular) "week" else "weeks"
        TimeUnitToken.DAYS -> if (isSingular) "day" else "days"
        TimeUnitToken.HOURS -> if (isSingular) "hour" else "hours"
    }
}
