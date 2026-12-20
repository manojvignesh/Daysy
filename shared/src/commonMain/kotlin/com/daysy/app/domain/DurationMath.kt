package com.daysy.app.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.periodUntil
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.math.round

enum class DirectionLabel {
    LEFT,
    AGO,
    NONE
}

data class FormattedDuration(
    val text: String,
    val directionLabel: DirectionLabel,
    val progress: Float?
)

object DurationMath {
    fun progress(
        start: LocalDateTime?,
        target: LocalDateTime,
        now: LocalDateTime
    ): Float? {
        if (start == null) return null
        val startInstant = start.toInstant(TimeZone.UTC)
        val targetInstant = target.toInstant(TimeZone.UTC)
        val nowInstant = now.toInstant(TimeZone.UTC)
        val totalMillis = (targetInstant - startInstant).inWholeMilliseconds
        if (totalMillis <= 0L) {
            return if (nowInstant >= targetInstant) 1f else 0f
        }
        val elapsedMillis = (nowInstant - startInstant).inWholeMilliseconds
        return (elapsedMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
    }

    internal fun decimalMonths(earlier: LocalDate, later: LocalDate): Double {
        if (later <= earlier) return 0.0
        val period = earlier.periodUntil(later)
        val wholeMonths = period.years * 12 + period.months
        val anchor = earlier.plus(wholeMonths, DateTimeUnit.MONTH)
        val nextAnchor = earlier.plus(wholeMonths + 1, DateTimeUnit.MONTH)
        val remainingDays = anchor.daysUntil(later).coerceAtLeast(0)
        val monthLength = anchor.daysUntil(nextAnchor).coerceAtLeast(1)
        return wholeMonths.toDouble() + (remainingDays.toDouble() / monthLength.toDouble())
    }

    internal fun decimalYears(earlier: LocalDate, later: LocalDate): Double {
        if (later <= earlier) return 0.0
        val wholeYears = earlier.periodUntil(later).years
        val anchor = earlier.plus(wholeYears, DateTimeUnit.YEAR)
        val nextAnchor = earlier.plus(wholeYears + 1, DateTimeUnit.YEAR)
        val remainingDays = anchor.daysUntil(later).coerceAtLeast(0)
        val yearLength = anchor.daysUntil(nextAnchor).coerceAtLeast(1)
        return wholeYears.toDouble() + (remainingDays.toDouble() / yearLength.toDouble())
    }

    internal fun decimalWeeks(earlier: LocalDate, later: LocalDate): Double {
        if (later <= earlier) return 0.0
        return earlier.daysUntil(later).toDouble() / 7.0
    }

    internal fun formatOneDecimal(value: Double): String {
        val safe = value.coerceAtLeast(0.0)
        val scaled = round(safe * 10.0).toLong()
        val whole = scaled / 10L
        val fraction = scaled % 10L
        return "$whole.$fraction"
    }
}
