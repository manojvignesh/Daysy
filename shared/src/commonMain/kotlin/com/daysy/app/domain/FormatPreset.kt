package com.daysy.app.domain

enum class FormatPreset(val label: String, val pattern: String) {
    DAYS("Days", "DD"),
    WEEKS("Weeks", "WW"),
    WEEKS_DAYS("Weeks & days", "WW:DD"),
    MONTHS_DAYS("Months & days", "MM:DD"),
    YEARS_MONTHS_DAYS("Years, months & days", "YY:MM:DD"),
    DAYS_HOURS("Days & hours", "DD:HH")
}

private val CANONICAL_UNIT_ORDER = listOf(
    TimeUnitToken.YEARS,
    TimeUnitToken.MONTHS,
    TimeUnitToken.WEEKS,
    TimeUnitToken.DAYS,
    TimeUnitToken.HOURS
)

fun patternFromUnits(units: Set<TimeUnitToken>, separator: String = ":"): String {
    require(units.isNotEmpty()) { "At least one time unit must be selected." }
    return CANONICAL_UNIT_ORDER
        .filter { it in units }
        .joinToString(separator) { "${it.symbol}${it.symbol}" }
}
