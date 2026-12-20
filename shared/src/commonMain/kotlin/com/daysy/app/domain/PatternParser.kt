package com.daysy.app.domain

data class ParsedToken(
    val unit: TimeUnitToken,
    val padWidth: Int
)

data class ParsedPattern(
    val tokens: List<ParsedToken>,
    val separators: List<String>,
    val isSingleUnit: Boolean,
    val usesHours: Boolean
)

sealed interface PatternResult {
    data class Valid(val pattern: ParsedPattern) : PatternResult
    data class Invalid(val message: String, val suggestedPattern: String?) : PatternResult
}

object PatternParser {
    private val UNIT_ORDER = mapOf(
        TimeUnitToken.YEARS to 0,
        TimeUnitToken.MONTHS to 1,
        TimeUnitToken.WEEKS to 2,
        TimeUnitToken.DAYS to 3,
        TimeUnitToken.HOURS to 4
    )

    fun parse(raw: String): PatternResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return PatternResult.Invalid("Pattern cannot be empty.", null)
        }

        val tokens = mutableListOf<ParsedToken>()
        val separators = mutableListOf<String>()

        var index = 0
        while (index < trimmed.length) {
            if (!trimmed[index].isAsciiLetter()) {
                return PatternResult.Invalid(
                    "Pattern must start and end with a time unit token (Y, M, W, D, or H).",
                    null
                )
            }

            val tokenStart = index
            while (index < trimmed.length && trimmed[index].isAsciiLetter()) {
                index++
            }
            val tokenStr = trimmed.substring(tokenStart, index)
            val parsed = parseToken(tokenStr)
                ?: return PatternResult.Invalid(
                    "Unsupported token '$tokenStr'. Use Y, M, W, D, or H.",
                    null
                )
            tokens.add(parsed)

            if (index < trimmed.length) {
                val sepStart = index
                while (index < trimmed.length && !trimmed[index].isAsciiLetter()) {
                    index++
                }
                if (index == trimmed.length) {
                    return PatternResult.Invalid(
                        "Pattern cannot end with a trailing separator.",
                        null
                    )
                }
                separators.add(trimmed.substring(sepStart, index))
            }
        }

        if (tokens.isEmpty()) {
            return PatternResult.Invalid("Pattern must contain at least one time unit.", null)
        }

        val primarySeparator = separators.firstOrNull() ?: ":"

        val seenUnits = mutableSetOf<TimeUnitToken>()
        var duplicateUnit: TimeUnitToken? = null
        for (token in tokens) {
            if (!seenUnits.add(token.unit) && duplicateUnit == null) {
                duplicateUnit = token.unit
            }
        }
        if (duplicateUnit != null) {
            val uniqueCanonical = tokens
                .distinctBy { it.unit }
                .sortedBy { UNIT_ORDER.getValue(it.unit) }
            val suggested = formatSuggestion(uniqueCanonical, primarySeparator)
            return PatternResult.Invalid(
                "Duplicate unit '${duplicateUnit.symbol}'. Each unit may appear only once.",
                suggested
            )
        }

        for (i in 0 until tokens.lastIndex) {
            val currentOrder = UNIT_ORDER.getValue(tokens[i].unit)
            val nextOrder = UNIT_ORDER.getValue(tokens[i + 1].unit)
            if (currentOrder >= nextOrder) {
                val sorted = tokens.sortedBy { UNIT_ORDER.getValue(it.unit) }
                val suggested = formatSuggestion(sorted, primarySeparator)
                return PatternResult.Invalid(
                    "Units must be in descending order (Y → M → W → D → H).",
                    suggested
                )
            }
        }

        return PatternResult.Valid(
            ParsedPattern(
                tokens = tokens,
                separators = separators,
                isSingleUnit = tokens.size == 1,
                usesHours = tokens.any { it.unit == TimeUnitToken.HOURS }
            )
        )
    }

    private fun parseToken(token: String): ParsedToken? = when (token) {
        "Y" -> ParsedToken(TimeUnitToken.YEARS, 1)
        "YY" -> ParsedToken(TimeUnitToken.YEARS, 2)
        "M" -> ParsedToken(TimeUnitToken.MONTHS, 1)
        "MM", "MMM" -> ParsedToken(TimeUnitToken.MONTHS, 2)
        "W" -> ParsedToken(TimeUnitToken.WEEKS, 1)
        "WW" -> ParsedToken(TimeUnitToken.WEEKS, 2)
        "D" -> ParsedToken(TimeUnitToken.DAYS, 1)
        "DD" -> ParsedToken(TimeUnitToken.DAYS, 2)
        "H" -> ParsedToken(TimeUnitToken.HOURS, 1)
        "HH" -> ParsedToken(TimeUnitToken.HOURS, 2)
        else -> null
    }

    private fun formatSuggestion(tokens: List<ParsedToken>, separator: String): String =
        tokens.joinToString(separator) { it.unit.symbol.repeat(it.padWidth) }

    private fun Char.isAsciiLetter(): Boolean =
        this in 'a'..'z' || this in 'A'..'Z'
}
