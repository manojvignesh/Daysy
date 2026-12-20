package com.daysy.app.widget

import com.daysy.app.domain.PatternParser
import com.daysy.app.domain.PatternResult
import com.daysy.app.domain.WidgetConfig
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

object WidgetRefreshPolicy {
    fun needsHourlyRefresh(configs: List<WidgetConfig>): Boolean =
        configs
            .asSequence()
            .filter { it.appWidgetId > 0 }
            .flatMap { it.formatSlots.asSequence() }
            .any { slot ->
                val result = PatternParser.parse(slot.pattern)
                result is PatternResult.Valid && result.pattern.usesHours
            }

    fun nextDelayMillis(
        configs: List<WidgetConfig>,
        now: Instant,
        timeZone: TimeZone
    ): Long {
        val targetInstant = if (needsHourlyRefresh(configs)) {
            val localNow = now.toLocalDateTime(timeZone)
            val currentHourStart = LocalDateTime(
                date = localNow.date,
                time = LocalTime(hour = localNow.hour, minute = 0)
            ).toInstant(timeZone)
            currentHourStart + 1.hours + 1.minutes
        } else {
            val nextDate = now.toLocalDateTime(timeZone).date.plus(1, DateTimeUnit.DAY)
            nextDate.atStartOfDayIn(timeZone) + 1.minutes
        }

        return (targetInstant - now).inWholeMilliseconds.coerceAtLeast(1_000L)
    }
}
