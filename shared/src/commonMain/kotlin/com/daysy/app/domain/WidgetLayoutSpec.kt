package com.daysy.app.domain

data class WidgetLayoutSpec(
    val is1x1: Boolean,
    val isCompactHeight: Boolean,
    val isWide: Boolean,
    val preferLongUnits: Boolean,
    val horizontalPaddingDp: Float,
    val verticalPaddingDp: Float,
    val innerWidthDp: Float,
    val innerHeightDp: Float,
    val maxSecondaryLines: Int
)

data class WidgetTypographySpec(
    val heroSp: Float,
    val directionSp: Float,
    val secondarySp: Float,
    val titleSp: Float,
    val dateSp: Float
)

object WidgetLayoutCalculator {
    const val LONG_UNITS_MIN_WIDTH_DP = 260f

    fun layoutFor(widthDp: Float, heightDp: Float): WidgetLayoutSpec {
        val is1x1 = widthDp < 120f && heightDp < 120f
        val isCompactHeight = !is1x1 && heightDp < 120f
        val isWide = widthDp >= 240f && heightDp >= 120f
        val preferLongUnits = !is1x1 && widthDp >= LONG_UNITS_MIN_WIDTH_DP
        val hPad = (widthDp * 0.055f).coerceIn(6f, 14f)
        val vPad = (heightDp * 0.055f).coerceIn(6f, 10f)
        val innerWidth = (widthDp - 2f * hPad).coerceAtLeast(32f)
        val innerHeight = (heightDp - 2f * vPad).coerceAtLeast(32f)
        val maxSecondaryLines = when {
            is1x1 -> 0
            isCompactHeight -> 1
            else -> Int.MAX_VALUE
        }

        return WidgetLayoutSpec(
            is1x1 = is1x1,
            isCompactHeight = isCompactHeight,
            isWide = isWide,
            preferLongUnits = preferLongUnits,
            horizontalPaddingDp = hPad,
            verticalPaddingDp = vPad,
            innerWidthDp = innerWidth,
            innerHeightDp = innerHeight,
            maxSecondaryLines = maxSecondaryLines
        )
    }

    fun typographyFor(
        layout: WidgetLayoutSpec,
        heroText: String,
        directionText: String?,
        secondaryCount: Int,
        showTitle: Boolean,
        showTargetDate: Boolean,
        showProgressBar: Boolean
    ): WidgetTypographySpec {
        if (layout.is1x1) {
            val titleSp = (layout.innerHeightDp * 0.14f).coerceIn(10f, 14f)
            val maxHeroHeight = if (showTitle) {
                (layout.innerHeightDp - titleSp * 1.4f) * 0.65f
            } else {
                layout.innerHeightDp * 0.62f
            }
            val maxHeroWidth = layout.innerWidthDp / (heroText.length.coerceAtLeast(1) * 0.62f)
            val heroSp = minOf(maxHeroWidth, maxHeroHeight).coerceIn(16f, if (showTitle) 36f else 44f)
            return WidgetTypographySpec(
                heroSp = heroSp,
                directionSp = (heroSp * 0.38f).coerceIn(11f, 16f),
                secondarySp = (heroSp * 0.36f).coerceIn(11f, 16f),
                titleSp = titleSp,
                dateSp = 11f
            )
        }

        val hasHeaderRow = showTitle || (showTargetDate && !layout.isCompactHeight)
        val hasBottomDate = showTargetDate && !layout.isCompactHeight && !(layout.isWide && showTitle)
        val effectiveHeroChars = heroText.length.coerceAtLeast(1) +
            if (directionText != null) (directionText.length + 1) * 0.45f else 0f
        val verticalUnits = 1.0f +
            (if (hasHeaderRow) 0.42f else 0f) +
            secondaryCount * 0.45f +
            (if (hasBottomDate) 0.35f else 0f) +
            (if (showProgressBar) 0.25f else 0f)
        val heroMaxByHeight = (layout.innerHeightDp / (verticalUnits * 1.18f)) * 0.90f
        val heroMaxByWidth = layout.innerWidthDp / (effectiveHeroChars * 0.60f)
        val heroSp = minOf(heroMaxByWidth, heroMaxByHeight).coerceIn(20f, 72f)

        return WidgetTypographySpec(
            heroSp = heroSp,
            directionSp = (heroSp * 0.38f).coerceIn(13f, 24f),
            secondarySp = (heroSp * 0.36f).coerceIn(13f, 24f),
            titleSp = (heroSp * 0.32f).coerceIn(12f, 18f),
            dateSp = (heroSp * 0.26f).coerceIn(11f, 15f)
        )
    }
}
