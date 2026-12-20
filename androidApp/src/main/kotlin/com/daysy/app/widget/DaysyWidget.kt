package com.daysy.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.daysy.app.DaysyApplication
import com.daysy.app.MainActivity
import com.daysy.app.R
import com.daysy.app.WidgetConfigActivity
import com.daysy.app.domain.DirectionLabel
import com.daysy.app.domain.Event
import com.daysy.app.domain.FormattedDuration
import com.daysy.app.domain.FormatEngine
import com.daysy.app.domain.SurfaceStyle
import com.daysy.app.domain.WidgetAlignment
import com.daysy.app.domain.WidgetConfig
import com.daysy.app.domain.WidgetLayoutCalculator
import com.daysy.app.domain.WidgetLayoutSpec
import com.daysy.app.ui.theme.resolveWidgetSurfaceColors
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

class DaysyWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val container = (appContext as DaysyApplication).container
        val appWidgetId = GlanceAppWidgetManager(appContext).getAppWidgetId(id)
        val config = container.widgetConfigRepository.getByWidgetId(appWidgetId)
        val event = config?.eventId?.let { container.eventRepository.getById(it) }
        val now = container.now()
        val timeZone = container.timeZone()
        val isDark = (appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        provideContent {
            GlanceTheme {
                WidgetContent(
                    context = appContext,
                    appWidgetId = appWidgetId,
                    config = config,
                    event = event,
                    now = now,
                    timeZone = timeZone,
                    isDark = isDark
                )
            }
        }
    }

    companion object {
        val SIZE_1X1 = DpSize(70.dp, 70.dp)
        val SIZE_2X1 = DpSize(140.dp, 70.dp)
        val SIZE_2X2 = DpSize(140.dp, 140.dp)
        val SIZE_4X2 = DpSize(280.dp, 140.dp)
    }
}

private data class ResolvedGlancePalette(
    val background: ColorProvider?,
    val backgroundDrawableRes: Int?,
    val onSurface: ColorProvider,
    val onSurfaceVariant: ColorProvider,
    val accent: ColorProvider,
    val progressTrack: ColorProvider
)

@Composable
private fun resolvePalette(style: SurfaceStyle, isDark: Boolean): ResolvedGlancePalette =
    when (style) {
        SurfaceStyle.DYNAMIC -> ResolvedGlancePalette(
            background = GlanceTheme.colors.widgetBackground,
            backgroundDrawableRes = null,
            onSurface = GlanceTheme.colors.onSurface,
            onSurfaceVariant = GlanceTheme.colors.onSurfaceVariant,
            accent = GlanceTheme.colors.primary,
            progressTrack = GlanceTheme.colors.surfaceVariant
        )
        SurfaceStyle.LIGHT, SurfaceStyle.DARK -> {
            val colors = resolveWidgetSurfaceColors(style, isDark)
            ResolvedGlancePalette(
                background = ColorProvider(Color(colors.background)),
                backgroundDrawableRes = null,
                onSurface = ColorProvider(Color(colors.onSurface)),
                onSurfaceVariant = ColorProvider(Color(colors.onSurfaceVariant)),
                accent = ColorProvider(Color(colors.accent)),
                progressTrack = ColorProvider(Color(colors.progressTrack))
            )
        }
        SurfaceStyle.GLASS -> {
            val colors = resolveWidgetSurfaceColors(SurfaceStyle.GLASS, isDark)
            ResolvedGlancePalette(
                background = null,
                backgroundDrawableRes = if (isDark) {
                    R.drawable.widget_glass_bg_dark
                } else {
                    R.drawable.widget_glass_bg_light
                },
                onSurface = ColorProvider(Color(colors.onSurface)),
                onSurfaceVariant = ColorProvider(Color(colors.onSurfaceVariant)),
                accent = ColorProvider(Color(colors.accent)),
                progressTrack = ColorProvider(Color(colors.progressTrack))
            )
        }
    }

@Composable
private fun WidgetContent(
    context: Context,
    appWidgetId: Int,
    config: WidgetConfig?,
    event: Event?,
    now: LocalDateTime,
    timeZone: TimeZone,
    isDark: Boolean
) {
    val size = LocalSize.current
    val style = config?.surfaceStyle ?: SurfaceStyle.DYNAMIC
    val palette = resolvePalette(style, isDark)
    val baseModifier = GlanceModifier
        .fillMaxSize()
        .let { mod ->
            val bgDrawable = palette.backgroundDrawableRes
            val bgColor = palette.background
            when {
                bgDrawable != null -> mod.background(ImageProvider(bgDrawable))
                bgColor != null -> mod.background(bgColor).cornerRadius(28.dp)
                else -> mod.cornerRadius(28.dp)
            }
        }

    if (config == null || event == null) {
        val configureIntent = Intent(context, WidgetConfigActivity::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
            data = Uri.parse("daysy://widget/$appWidgetId")
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        MissingEventContent(
            modifier = baseModifier.clickable(actionStartActivity(configureIntent)),
            palette = palette,
            isTiny = size.width < 120.dp && size.height < 120.dp
        )
        return
    }

    val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val orderedSlots = config.formatSlots.sortedBy { it.order }
    val layout = WidgetLayoutCalculator.layoutFor(size.width.value, size.height.value)

    val horizontalAlignment = if (config.alignment == WidgetAlignment.CENTER) {
        Alignment.Horizontal.CenterHorizontally
    } else {
        Alignment.Horizontal.Start
    }
    val textAlign = if (config.alignment == WidgetAlignment.CENTER) {
        TextAlign.Center
    } else {
        TextAlign.Start
    }

    val heroSlot = orderedSlots.firstOrNull()
    val heroFormatted = heroSlot?.let {
        FormatEngine.format(
            event = event,
            slot = it,
            now = now,
            timeZone = timeZone,
            forceCompactForSmallWidget = layout.is1x1,
            preferLongUnits = layout.preferLongUnits
        )
    }

    Box(
        modifier = baseModifier
            .clickable(actionStartActivity(openAppIntent))
            .padding(
                horizontal = layout.horizontalPaddingDp.dp,
                vertical = layout.verticalPaddingDp.dp
            ),
        contentAlignment = if (config.alignment == WidgetAlignment.CENTER) {
            Alignment.Center
        } else {
            Alignment.CenterStart
        }
    ) {
        if (layout.is1x1) {
            SmallBadgeLayout(
                title = event.title,
                showTitle = config.showTitle,
                hero = heroFormatted,
                palette = palette,
                horizontalAlignment = horizontalAlignment,
                textAlign = textAlign,
                layout = layout
            )
        } else {
            val secondarySlots = orderedSlots.drop(1)
                .take(layout.maxSecondaryLines)
                .map { slot ->
                    FormatEngine.format(
                        event = event,
                        slot = slot,
                        now = now,
                        timeZone = timeZone,
                        forceCompactForSmallWidget = false,
                        preferLongUnits = layout.preferLongUnits
                    )
                }
            ExpandedWidgetLayout(
                event = event,
                config = config,
                hero = heroFormatted,
                secondary = secondarySlots,
                palette = palette,
                horizontalAlignment = horizontalAlignment,
                textAlign = textAlign,
                layout = layout
            )
        }
    }
}

@Composable
private fun MissingEventContent(
    modifier: GlanceModifier,
    palette: ResolvedGlancePalette,
    isTiny: Boolean
) {
    Column(
        modifier = modifier.padding(if (isTiny) 8.dp else 14.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
    ) {
        Text(
            text = if (isTiny) "Removed" else "Event removed",
            style = TextStyle(
                color = palette.onSurface,
                fontSize = if (isTiny) 12.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = if (isTiny) "Tap to pick" else "Tap to select an event",
            style = TextStyle(
                color = palette.onSurfaceVariant,
                fontSize = if (isTiny) 10.sp else 12.sp,
                textAlign = TextAlign.Center
            ),
            maxLines = 2
        )
    }
}

@Composable
private fun SmallBadgeLayout(
    title: String,
    showTitle: Boolean,
    hero: FormattedDuration?,
    palette: ResolvedGlancePalette,
    horizontalAlignment: Alignment.Horizontal,
    textAlign: TextAlign,
    layout: WidgetLayoutSpec
) {
    val heroText = hero?.text ?: "—"
    val type = WidgetLayoutCalculator.typographyFor(
        layout = layout,
        heroText = heroText,
        directionText = null,
        secondaryCount = 0,
        showTitle = showTitle,
        showTargetDate = false,
        showProgressBar = false
    )

    Column(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = horizontalAlignment
    ) {
        Text(
            text = heroText,
            style = TextStyle(
                color = palette.onSurface,
                fontSize = type.heroSp.sp,
                fontWeight = FontWeight.Bold,
                textAlign = textAlign
            ),
            maxLines = 1
        )
        if (showTitle) {
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = title,
                style = TextStyle(
                    color = palette.onSurfaceVariant,
                    fontSize = type.titleSp.sp,
                    textAlign = textAlign
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExpandedWidgetLayout(
    event: Event,
    config: WidgetConfig,
    hero: FormattedDuration?,
    secondary: List<FormattedDuration>,
    palette: ResolvedGlancePalette,
    horizontalAlignment: Alignment.Horizontal,
    textAlign: TextAlign,
    layout: WidgetLayoutSpec
) {
    val heroText = hero?.text ?: "—"
    val directionText = when (hero?.directionLabel) {
        DirectionLabel.LEFT -> "left"
        DirectionLabel.AGO -> "ago"
        else -> null
    }
    val dateLabel = formatShortDate(event.targetDateTime)

    val hasHeaderRow = config.showTitle || (config.showTargetDate && !layout.isCompactHeight)
    val hasBottomDate = config.showTargetDate && !layout.isCompactHeight && !(layout.isWide && config.showTitle)
    val hasProgress = config.showProgressBar && hero?.progress != null
    val type = WidgetLayoutCalculator.typographyFor(
        layout = layout,
        heroText = heroText,
        directionText = directionText,
        secondaryCount = secondary.size,
        showTitle = config.showTitle,
        showTargetDate = config.showTargetDate,
        showProgressBar = hasProgress
    )

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = horizontalAlignment
    ) {
        if (hasHeaderRow) {
            if (layout.isWide && config.showTitle && config.showTargetDate) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = event.title,
                        style = TextStyle(
                            color = palette.onSurfaceVariant,
                            fontSize = type.titleSp.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Start
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = dateLabel,
                        style = TextStyle(
                            color = palette.onSurfaceVariant,
                            fontSize = type.dateSp.sp,
                            textAlign = TextAlign.End
                        ),
                        maxLines = 1
                    )
                }
            } else if (config.showTitle) {
                Text(
                    text = event.title,
                    style = TextStyle(
                        color = palette.onSurfaceVariant,
                        fontSize = type.titleSp.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = textAlign
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.height(if (layout.isCompactHeight) 2.dp else 4.dp))
        }

        Row(
            verticalAlignment = Alignment.Vertical.Bottom,
            horizontalAlignment = horizontalAlignment
        ) {
            Text(
                text = heroText,
                style = TextStyle(
                    color = palette.onSurface,
                    fontSize = type.heroSp.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = textAlign
                ),
                maxLines = 1
            )
            if (directionText != null) {
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = directionText,
                    style = TextStyle(
                        color = palette.accent,
                        fontSize = type.directionSp.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }

        secondary.forEach { line ->
            Spacer(modifier = GlanceModifier.height(if (layout.isCompactHeight) 1.dp else 2.dp))
            Text(
                text = line.text,
                style = TextStyle(
                    color = palette.onSurfaceVariant,
                    fontSize = type.secondarySp.sp,
                    textAlign = textAlign
                ),
                maxLines = 1
            )
        }

        if (hasBottomDate) {
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = dateLabel,
                style = TextStyle(
                    color = palette.onSurfaceVariant,
                    fontSize = type.dateSp.sp,
                    textAlign = textAlign
                ),
                maxLines = 1
            )
        }

        val progress = hero?.progress
        if (hasProgress && progress != null) {
            Spacer(modifier = GlanceModifier.height(if (layout.isCompactHeight) 4.dp else 6.dp))
            LinearProgressIndicator(
                progress = progress.coerceIn(0f, 1f),
                modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                color = palette.accent,
                backgroundColor = palette.progressTrack
            )
        }
    }
}

private fun formatShortDate(dateTime: LocalDateTime): String {
    val monthName = dateTime.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
    return "$monthName ${dateTime.dayOfMonth}, ${dateTime.year}"
}
