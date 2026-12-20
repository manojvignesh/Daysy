package com.daysy.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FormatPresetTest {

    @Test
    fun patternFromUnitsUsesCanonicalDescendingOrder() {
        assertEquals(
            "WW:DD",
            patternFromUnits(setOf(TimeUnitToken.DAYS, TimeUnitToken.WEEKS))
        )
        assertEquals(
            "YY:MM:WW:DD:HH",
            patternFromUnits(
                setOf(
                    TimeUnitToken.HOURS,
                    TimeUnitToken.DAYS,
                    TimeUnitToken.WEEKS,
                    TimeUnitToken.MONTHS,
                    TimeUnitToken.YEARS
                )
            )
        )
        assertEquals("DD", patternFromUnits(setOf(TimeUnitToken.DAYS)))
    }

    @Test
    fun patternFromUnitsRespectsCustomSeparator() {
        assertEquals(
            "WW DD",
            patternFromUnits(setOf(TimeUnitToken.DAYS, TimeUnitToken.WEEKS), separator = " ")
        )
    }

    @Test
    fun patternFromUnitsThrowsOnEmptySet() {
        assertFailsWith<IllegalArgumentException> {
            patternFromUnits(emptySet())
        }
    }

    @Test
    fun presetsMatchExpectedLabelsAndPatterns() {
        assertEquals("Days", FormatPreset.DAYS.label)
        assertEquals("DD", FormatPreset.DAYS.pattern)

        assertEquals("Weeks", FormatPreset.WEEKS.label)
        assertEquals("WW", FormatPreset.WEEKS.pattern)

        assertEquals("Weeks & days", FormatPreset.WEEKS_DAYS.label)
        assertEquals("WW:DD", FormatPreset.WEEKS_DAYS.pattern)

        assertEquals("Months & days", FormatPreset.MONTHS_DAYS.label)
        assertEquals("MM:DD", FormatPreset.MONTHS_DAYS.pattern)

        assertEquals("Years, months & days", FormatPreset.YEARS_MONTHS_DAYS.label)
        assertEquals("YY:MM:DD", FormatPreset.YEARS_MONTHS_DAYS.pattern)

        assertEquals("Days & hours", FormatPreset.DAYS_HOURS.label)
        assertEquals("DD:HH", FormatPreset.DAYS_HOURS.pattern)
    }
}
