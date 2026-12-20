package com.daysy.app.domain

import kotlinx.datetime.LocalDateTime

sealed interface EventValidationError {
    data object EmptyTitle : EventValidationError
    data object CountdownTargetInPast : EventValidationError
    data object CountUpTargetInFuture : EventValidationError
    data object StartAfterTarget : EventValidationError
}

object EventValidator {
    fun validate(
        title: String,
        targetDateTime: LocalDateTime,
        hasExplicitHour: Boolean,
        startDateTime: LocalDateTime?,
        directionMode: DirectionMode,
        now: LocalDateTime
    ): List<EventValidationError> = buildList {
        if (title.isBlank()) {
            add(EventValidationError.EmptyTitle)
        }

        val isTargetInPast = if (hasExplicitHour) {
            targetDateTime < now
        } else {
            targetDateTime.date < now.date
        }

        val isTargetInFuture = if (hasExplicitHour) {
            targetDateTime > now
        } else {
            targetDateTime.date > now.date
        }

        when (directionMode) {
            DirectionMode.COUNTDOWN -> if (isTargetInPast) {
                add(EventValidationError.CountdownTargetInPast)
            }
            DirectionMode.COUNT_UP -> if (isTargetInFuture) {
                add(EventValidationError.CountUpTargetInFuture)
            }
            DirectionMode.AUTO -> Unit
        }

        if (startDateTime != null && startDateTime >= targetDateTime) {
            add(EventValidationError.StartAfterTarget)
        }
    }
}
