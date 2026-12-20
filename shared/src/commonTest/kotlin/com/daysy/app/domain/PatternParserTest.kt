package com.daysy.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PatternParserTest {

    @Test
    fun parsesSingleUnitTokens() {
        val cases = listOf(
            "Y" to (TimeUnitToken.YEARS to 1),
            "YY" to (TimeUnitToken.YEARS to 2),
            "M" to (TimeUnitToken.MONTHS to 1),
            "MM" to (TimeUnitToken.MONTHS to 2),
            "MMM" to (TimeUnitToken.MONTHS to 2),
            "W" to (TimeUnitToken.WEEKS to 1),
            "WW" to (TimeUnitToken.WEEKS to 2),
            "D" to (TimeUnitToken.DAYS to 1),
            "DD" to (TimeUnitToken.DAYS to 2),
            "H" to (TimeUnitToken.HOURS to 1),
            "HH" to (TimeUnitToken.HOURS to 2)
        )

        for ((raw, expected) in cases) {
            val result = PatternParser.parse(raw)
            val valid = assertIs<PatternResult.Valid>(result, "Expected '$raw' to be valid")
            assertEquals(listOf(ParsedToken(expected.first, expected.second)), valid.pattern.tokens)
            assertTrue(valid.pattern.separators.isEmpty())
            assertTrue(valid.pattern.isSingleUnit)
            assertEquals(expected.first == TimeUnitToken.HOURS, valid.pattern.usesHours)
        }
    }

    @Test
    fun mmmAliasesMM() {
        val mmm = assertIs<PatternResult.Valid>(PatternParser.parse("MMM:DD"))
        val mm = assertIs<PatternResult.Valid>(PatternParser.parse("MM:DD"))
        assertEquals(mm.pattern, mmm.pattern)
    }

    @Test
    fun preservesSeparators() {
        val colon = assertIs<PatternResult.Valid>(PatternParser.parse("WW:DD"))
        assertEquals(listOf(":"), colon.pattern.separators)
        assertFalse(colon.pattern.isSingleUnit)

        val dot = assertIs<PatternResult.Valid>(PatternParser.parse("MM·DD"))
        assertEquals(listOf("·"), dot.pattern.separators)

        val slash = assertIs<PatternResult.Valid>(PatternParser.parse("YY/MM/DD"))
        assertEquals(listOf("/", "/"), slash.pattern.separators)

        val space = assertIs<PatternResult.Valid>(PatternParser.parse("DD HH"))
        assertEquals(listOf(" "), space.pattern.separators)
        assertTrue(space.pattern.usesHours)

        val spacedDot = assertIs<PatternResult.Valid>(PatternParser.parse("MM · DD"))
        assertEquals(listOf(" · "), spacedDot.pattern.separators)
    }

    @Test
    fun rejectsDuplicateUnitsWithSuggestion() {
        val result = assertIs<PatternResult.Invalid>(PatternParser.parse("DD:DD"))
        assertEquals("DD", result.suggestedPattern)

        val compoundDup = assertIs<PatternResult.Invalid>(PatternParser.parse("MM:DD:MM"))
        assertEquals("MM:DD", compoundDup.suggestedPattern)
    }

    @Test
    fun rejectsOutOfOrderUnitsWithCanonicalSuggestion() {
        val result = assertIs<PatternResult.Invalid>(PatternParser.parse("DD:MM"))
        assertEquals("MM:DD", result.suggestedPattern)

        val complex = assertIs<PatternResult.Invalid>(PatternParser.parse("HH:DD:YY"))
        assertEquals("YY:DD:HH", complex.suggestedPattern)
    }

    @Test
    fun rejectsUnsupportedTokens() {
        for (raw in listOf("", "   ", "m", "mm", "s", "SS", "DD:m", "DD:SS", "YYY", "XX")) {
            assertIs<PatternResult.Invalid>(PatternParser.parse(raw), "Expected '$raw' to be invalid")
        }
    }
}
