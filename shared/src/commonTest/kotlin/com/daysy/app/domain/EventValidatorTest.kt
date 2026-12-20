package com.daysy.app.domain

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventValidatorTest {

    private val now = LocalDateTime(2026, 6, 15, 12, 0, 0)

    @Test
    fun blankTitleReturnsEmptyTitle() {
        val emptyErrors = EventValidator.validate(
            title = "",
            targetDateTime = LocalDateTime(2026, 6, 20, 0, 0),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.AUTO,
            now = now
        )
        assertTrue(emptyErrors.contains(EventValidationError.EmptyTitle))

        val whitespaceErrors = EventValidator.validate(
            title = "   \t\n  ",
            targetDateTime = LocalDateTime(2026, 6, 20, 0, 0),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.AUTO,
            now = now
        )
        assertTrue(whitespaceErrors.contains(EventValidationError.EmptyTitle))
    }

    @Test
    fun countdownWithPastDateWithoutExplicitHourReturnsError() {
        val errors = EventValidator.validate(
            title = "Launch",
            targetDateTime = LocalDateTime(2026, 6, 14, 23, 59),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.COUNTDOWN,
            now = now
        )
        assertEquals(listOf(EventValidationError.CountdownTargetInPast), errors)
    }

    @Test
    fun countdownWithSameDateEarlierHourWithoutExplicitHourIsValid() {
        val errors = EventValidator.validate(
            title = "Launch",
            targetDateTime = LocalDateTime(2026, 6, 15, 8, 0),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.COUNTDOWN,
            now = now
        )
        assertTrue(errors.isEmpty())
    }

    @Test
    fun countdownWithPastDateTimeWithExplicitHourReturnsError() {
        val errors = EventValidator.validate(
            title = "Launch",
            targetDateTime = LocalDateTime(2026, 6, 15, 11, 59),
            hasExplicitHour = true,
            startDateTime = null,
            directionMode = DirectionMode.COUNTDOWN,
            now = now
        )
        assertEquals(listOf(EventValidationError.CountdownTargetInPast), errors)
    }

    @Test
    fun countdownWithExactNowDateTimeWithExplicitHourIsValid() {
        val errors = EventValidator.validate(
            title = "Launch",
            targetDateTime = now,
            hasExplicitHour = true,
            startDateTime = null,
            directionMode = DirectionMode.COUNTDOWN,
            now = now
        )
        assertTrue(errors.isEmpty())
    }

    @Test
    fun countUpWithFutureDateWithoutExplicitHourReturnsError() {
        val errors = EventValidator.validate(
            title = "Started",
            targetDateTime = LocalDateTime(2026, 6, 16, 0, 0),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.COUNT_UP,
            now = now
        )
        assertEquals(listOf(EventValidationError.CountUpTargetInFuture), errors)
    }

    @Test
    fun countUpWithSameDateLaterHourWithoutExplicitHourIsValid() {
        val errors = EventValidator.validate(
            title = "Started",
            targetDateTime = LocalDateTime(2026, 6, 15, 18, 0),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.COUNT_UP,
            now = now
        )
        assertTrue(errors.isEmpty())
    }

    @Test
    fun countUpWithFutureDateTimeWithExplicitHourReturnsError() {
        val errors = EventValidator.validate(
            title = "Started",
            targetDateTime = LocalDateTime(2026, 6, 15, 12, 1),
            hasExplicitHour = true,
            startDateTime = null,
            directionMode = DirectionMode.COUNT_UP,
            now = now
        )
        assertEquals(listOf(EventValidationError.CountUpTargetInFuture), errors)
    }

    @Test
    fun countUpWithPastDateTimeWithExplicitHourIsValid() {
        val errors = EventValidator.validate(
            title = "Started",
            targetDateTime = LocalDateTime(2026, 6, 15, 10, 0),
            hasExplicitHour = true,
            startDateTime = null,
            directionMode = DirectionMode.COUNT_UP,
            now = now
        )
        assertTrue(errors.isEmpty())
    }

    @Test
    fun autoAcceptsPastAndFutureTargets() {
        val pastErrors = EventValidator.validate(
            title = "Past",
            targetDateTime = LocalDateTime(2020, 1, 1, 0, 0),
            hasExplicitHour = true,
            startDateTime = null,
            directionMode = DirectionMode.AUTO,
            now = now
        )
        val futureErrors = EventValidator.validate(
            title = "Future",
            targetDateTime = LocalDateTime(2030, 1, 1, 0, 0),
            hasExplicitHour = false,
            startDateTime = null,
            directionMode = DirectionMode.AUTO,
            now = now
        )
        assertTrue(pastErrors.isEmpty())
        assertTrue(futureErrors.isEmpty())
    }

    @Test
    fun startAfterOrEqualTargetReturnsStartAfterTarget() {
        val target = LocalDateTime(2026, 7, 1, 10, 0)
        val equalErrors = EventValidator.validate(
            title = "Trip",
            targetDateTime = target,
            hasExplicitHour = true,
            startDateTime = target,
            directionMode = DirectionMode.AUTO,
            now = now
        )
        assertEquals(listOf(EventValidationError.StartAfterTarget), equalErrors)

        val afterErrors = EventValidator.validate(
            title = "Trip",
            targetDateTime = target,
            hasExplicitHour = true,
            startDateTime = LocalDateTime(2026, 7, 2, 10, 0),
            directionMode = DirectionMode.AUTO,
            now = now
        )
        assertEquals(listOf(EventValidationError.StartAfterTarget), afterErrors)

        val beforeErrors = EventValidator.validate(
            title = "Trip",
            targetDateTime = target,
            hasExplicitHour = true,
            startDateTime = LocalDateTime(2026, 6, 30, 10, 0),
            directionMode = DirectionMode.AUTO,
            now = now
        )
        assertFalse(beforeErrors.contains(EventValidationError.StartAfterTarget))
    }

    @Test
    fun multipleErrorsAreAllReported() {
        val errors = EventValidator.validate(
            title = "   ",
            targetDateTime = LocalDateTime(2026, 6, 10, 9, 0),
            hasExplicitHour = false,
            startDateTime = LocalDateTime(2026, 6, 12, 9, 0),
            directionMode = DirectionMode.COUNTDOWN,
            now = now
        )
        assertEquals(
            setOf(
                EventValidationError.EmptyTitle,
                EventValidationError.CountdownTargetInPast,
                EventValidationError.StartAfterTarget
            ),
            errors.toSet()
        )
    }
}
