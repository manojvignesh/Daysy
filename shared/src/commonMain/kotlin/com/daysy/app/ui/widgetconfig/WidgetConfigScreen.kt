package com.daysy.app.ui.widgetconfig

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daysy.app.domain.DirectionMode
import com.daysy.app.domain.DisplayStyle
import com.daysy.app.domain.Event
import com.daysy.app.domain.FormatPreset
import com.daysy.app.domain.FormatSlot
import com.daysy.app.domain.SurfaceStyle
import com.daysy.app.domain.TimeUnitToken
import com.daysy.app.domain.WidgetAlignment
import com.daysy.app.domain.WidgetLayoutCalculator
import com.daysy.app.ui.components.DaysyProgressBar
import com.daysy.app.ui.home.formatTargetDate
import com.daysy.app.ui.theme.resolveWidgetSurfaceColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetConfigScreen(
    state: WidgetConfigUiState,
    previewTextForSlot: (FormatSlot) -> String,
    onBack: () -> Unit,
    onApply: () -> Unit,
    onCreateEvent: () -> Unit,
    onSelectEvent: (String) -> Unit,
    onPreviewSizeChange: (WidgetPreviewSize) -> Unit,
    onSurfaceStyleChange: (SurfaceStyle) -> Unit,
    onShowTitleChange: (Boolean) -> Unit,
    onShowTargetDateChange: (Boolean) -> Unit,
    onShowProgressBarChange: (Boolean) -> Unit,
    onAlignmentChange: (WidgetAlignment) -> Unit,
    onOpenAddSlot: () -> Unit,
    onOpenEditSlot: (Int) -> Unit,
    onMoveSlot: (Int, Int) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onDismissSlotDraft: () -> Unit,
    onSelectDraftPreset: (FormatPreset) -> Unit,
    onSelectDraftCustom: () -> Unit,
    onToggleDraftCustomUnit: (TimeUnitToken) -> Unit,
    onDraftDisplayStyleChange: (DisplayStyle) -> Unit,
    onDraftShowDecimalsChange: (Boolean) -> Unit,
    onSaveSlotDraft: () -> Unit
) {
    val selectedEvent = state.availableEvents.firstOrNull { it.id == state.selectedEventId }
    val isDark = isSystemInDarkTheme()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Configure widget",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Cancel")
                    }
                },
                actions = {
                    Button(
                        onClick = onApply,
                        enabled = state.selectedEventId != null,
                        modifier = Modifier.padding(end = 12.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Apply")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (state.availableEvents.isEmpty()) {
                ZeroEventsEmptyStateCard(onCreateEvent = onCreateEvent)
            } else {
                WidgetLivePreviewSection(
                    event = selectedEvent,
                    state = state,
                    isDark = isDark,
                    previewTextForSlot = previewTextForSlot,
                    onPreviewSizeChange = onPreviewSizeChange
                )

                EventPickerSection(
                    events = state.availableEvents,
                    selectedEvent = selectedEvent,
                    onSelectEvent = onSelectEvent,
                    onCreateEvent = onCreateEvent
                )
            }

            FormatSlotsSection(
                slots = state.formatSlots,
                previewTextForSlot = previewTextForSlot,
                onOpenAddSlot = onOpenAddSlot,
                onOpenEditSlot = onOpenEditSlot,
                onMoveSlot = onMoveSlot,
                onRemoveSlot = onRemoveSlot
            )

            SurfaceStyleSection(
                selected = state.surfaceStyle,
                onSelect = onSurfaceStyleChange
            )

            DisplayOptionsSection(
                showTitle = state.showTitle,
                showTargetDate = state.showTargetDate,
                showProgressBar = state.showProgressBar,
                alignment = state.alignment,
                onShowTitleChange = onShowTitleChange,
                onShowTargetDateChange = onShowTargetDateChange,
                onShowProgressBarChange = onShowProgressBarChange,
                onAlignmentChange = onAlignmentChange
            )
        }
    }

    val draft = state.activeSlotDraft
    if (draft != null) {
        if (draft.existingId == null) {
            AddFormatSlotSheet(
                draft = draft,
                onDismiss = onDismissSlotDraft,
                onSelectPreset = onSelectDraftPreset,
                onSelectCustom = onSelectDraftCustom,
                onToggleCustomUnit = onToggleDraftCustomUnit,
                onDisplayStyleChange = onDraftDisplayStyleChange,
                onShowDecimalsChange = onDraftShowDecimalsChange,
                onConfirm = onSaveSlotDraft
            )
        } else {
            EditFormatSlotSheet(
                draft = draft,
                canRemove = state.formatSlots.size > 1,
                onDismiss = onDismissSlotDraft,
                onSelectPreset = onSelectDraftPreset,
                onSelectCustom = onSelectDraftCustom,
                onToggleCustomUnit = onToggleDraftCustomUnit,
                onDisplayStyleChange = onDraftDisplayStyleChange,
                onShowDecimalsChange = onDraftShowDecimalsChange,
                onRemove = { onRemoveSlot(draft.slotIndex) },
                onConfirm = onSaveSlotDraft
            )
        }
    }
}

@Composable
private fun ZeroEventsEmptyStateCard(
    onCreateEvent: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "No events yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Create an event to link with this widget. It will be selected automatically when you return.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onCreateEvent,
                shape = RoundedCornerShape(24.dp)
            ) {
                Text("Create Event")
            }
        }
    }
}

@Composable
private fun WidgetLivePreviewSection(
    event: Event?,
    state: WidgetConfigUiState,
    isDark: Boolean,
    previewTextForSlot: (FormatSlot) -> String,
    onPreviewSizeChange: (WidgetPreviewSize) -> Unit
) {
    val surfaceColors = resolveWidgetSurfaceColors(state.surfaceStyle, isDark)
    val backdropColors = if (isDark) {
        listOf(Color(0xFF2B2826), Color(0xFF1D1B1A))
    } else {
        listOf(Color(0xFFEBE6E1), Color(0xFFDAD3CC))
    }

    val previewWidth: Dp? = when (state.previewSize) {
        WidgetPreviewSize.SIZE_4X2 -> null
        WidgetPreviewSize.SIZE_2X2 -> 184.dp
        WidgetPreviewSize.SIZE_2X1 -> 208.dp
        WidgetPreviewSize.SIZE_1X1 -> 112.dp
    }
    val previewHeight: Dp = when (state.previewSize) {
        WidgetPreviewSize.SIZE_4X2 -> 168.dp
        WidgetPreviewSize.SIZE_2X2 -> 184.dp
        WidgetPreviewSize.SIZE_2X1 -> 104.dp
        WidgetPreviewSize.SIZE_1X1 -> 112.dp
    }

    val horizontalAlign = when (state.alignment) {
        WidgetAlignment.START -> Alignment.Start
        WidgetAlignment.CENTER -> Alignment.CenterHorizontally
    }
    val textAlign = when (state.alignment) {
        WidgetAlignment.START -> TextAlign.Start
        WidgetAlignment.CENTER -> TextAlign.Center
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Live preview",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(backdropColors))
                .padding(horizontal = 20.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            val widgetModifier = if (previewWidth != null) {
                Modifier.width(previewWidth).height(previewHeight)
            } else {
                Modifier.fillMaxWidth().height(previewHeight)
            }

            Surface(
                modifier = widgetModifier,
                shape = RoundedCornerShape(28.dp),
                color = Color(surfaceColors.background),
                border = surfaceColors.borderArgb?.let { BorderStroke(1.dp, Color(it)) }
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val layout = WidgetLayoutCalculator.layoutFor(maxWidth.value, maxHeight.value)
                    val heroSlot = state.formatSlots.firstOrNull()
                    val heroText = heroSlot?.let { previewTextForSlot(it) } ?: "—"
                    val secondaryTexts = state.formatSlots
                        .drop(1)
                        .take(layout.maxSecondaryLines)
                        .map(previewTextForSlot)
                    val directionText = if (!layout.is1x1 && event != null) {
                        when (event.directionMode) {
                            DirectionMode.COUNTDOWN -> "left"
                            DirectionMode.COUNT_UP -> "ago"
                            DirectionMode.AUTO -> null
                        }
                    } else {
                        null
                    }
                    val hasHeaderRow = !layout.is1x1 && (state.showTitle || (state.showTargetDate && !layout.isCompactHeight))
                    val hasBottomDate = !layout.is1x1 && state.showTargetDate && event != null &&
                        !layout.isCompactHeight && !(layout.isWide && state.showTitle)
                    val hasProgress = !layout.is1x1 && state.showProgressBar
                    val type = WidgetLayoutCalculator.typographyFor(
                        layout = layout,
                        heroText = heroText,
                        directionText = directionText,
                        secondaryCount = secondaryTexts.size,
                        showTitle = state.showTitle,
                        showTargetDate = state.showTargetDate && event != null,
                        showProgressBar = hasProgress
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = layout.horizontalPaddingDp.dp,
                                vertical = layout.verticalPaddingDp.dp
                            ),
                        horizontalAlignment = horizontalAlign,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (hasHeaderRow) {
                            if (layout.isWide && state.showTitle && state.showTargetDate && event != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = type.titleSp.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = Color(surfaceColors.onSurfaceVariant),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatTargetDate(event.targetDateTime.date),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = type.dateSp.sp),
                                        color = Color(surfaceColors.onSurfaceVariant),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.End
                                    )
                                }
                            } else if (state.showTitle) {
                                Text(
                                    text = event?.title ?: "Select an event",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = type.titleSp.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = Color(surfaceColors.onSurfaceVariant),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = textAlign
                                )
                            }
                            Spacer(modifier = Modifier.height(if (layout.isCompactHeight) 2.dp else 4.dp))
                        }

                        if (layout.is1x1) {
                            Text(
                                text = heroText,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = type.heroSp.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(surfaceColors.onSurface),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = textAlign
                            )
                            if (state.showTitle && event != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = type.titleSp.sp),
                                    color = Color(surfaceColors.onSurfaceVariant),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = textAlign
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = heroText,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = type.heroSp.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(surfaceColors.onSurface),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = textAlign
                                )
                                if (directionText != null) {
                                    Text(
                                        text = directionText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = type.directionSp.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = Color(surfaceColors.accent),
                                        maxLines = 1
                                    )
                                }
                            }

                            secondaryTexts.forEach { line ->
                                Spacer(modifier = Modifier.height(if (layout.isCompactHeight) 1.dp else 2.dp))
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = type.secondarySp.sp),
                                    color = Color(surfaceColors.onSurfaceVariant),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = textAlign
                                )
                            }

                            if (hasBottomDate && event != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = formatTargetDate(event.targetDateTime.date),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = type.dateSp.sp),
                                    color = Color(surfaceColors.onSurfaceVariant),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = textAlign
                                )
                            }

                            if (hasProgress) {
                                Spacer(modifier = Modifier.height(if (layout.isCompactHeight) 4.dp else 6.dp))
                                DaysyProgressBar(
                                    progress = 0.45f,
                                    trackColor = Color(surfaceColors.progressTrack),
                                    fillColor = Color(surfaceColors.accent)
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Resize preview",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetPreviewSize.entries.forEach { size ->
                    FilterChip(
                        selected = state.previewSize == size,
                        onClick = { onPreviewSizeChange(size) },
                        label = { Text(size.label) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EventPickerSection(
    events: List<Event>,
    selectedEvent: Event?,
    onSelectEvent: (String) -> Unit,
    onCreateEvent: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Linked event",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedEvent?.title ?: "Select an event",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selectedEvent != null) {
                            Text(
                                text = formatTargetDate(selectedEvent.targetDateTime.date),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                events.forEach { event ->
                    DropdownMenuItem(
                        text = { Text(event.title) },
                        onClick = {
                            expanded = false
                            onSelectEvent(event.id)
                        }
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Create new event") },
                    onClick = {
                        expanded = false
                        onCreateEvent()
                    }
                )
            }
        }
    }
}

@Composable
private fun FormatSlotsSection(
    slots: List<FormatSlot>,
    previewTextForSlot: (FormatSlot) -> String,
    onOpenAddSlot: () -> Unit,
    onOpenEditSlot: (Int) -> Unit,
    onMoveSlot: (Int, Int) -> Unit,
    onRemoveSlot: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Format slots",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${slots.size} stacked",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        slots.forEachIndexed { index, slot ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenEditSlot(index) },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = previewTextForSlot(slot),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = humanReadableFormatSummary(slot),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { onMoveSlot(index, index - 1) },
                            enabled = index > 0
                        ) {
                            Text("↑")
                        }
                        TextButton(
                            onClick = { onMoveSlot(index, index + 1) },
                            enabled = index < slots.lastIndex
                        ) {
                            Text("↓")
                        }
                        TextButton(
                            onClick = { onRemoveSlot(index) },
                            enabled = slots.size > 1
                        ) {
                            Text("Remove")
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onOpenAddSlot,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text("+ Add format slot")
        }
    }
}

@Composable
private fun SurfaceStyleSection(
    selected: SurfaceStyle,
    onSelect: (SurfaceStyle) -> Unit
) {
    val options = listOf(
        SurfaceStyle.DYNAMIC to "Dynamic",
        SurfaceStyle.LIGHT to "Light",
        SurfaceStyle.DARK to "Dark",
        SurfaceStyle.GLASS to "Glass"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Surface",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (style, label) ->
                FilterChip(
                    selected = selected == style,
                    onClick = { onSelect(style) },
                    label = { Text(label) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DisplayOptionsSection(
    showTitle: Boolean,
    showTargetDate: Boolean,
    showProgressBar: Boolean,
    alignment: WidgetAlignment,
    onShowTitleChange: (Boolean) -> Unit,
    onShowTargetDateChange: (Boolean) -> Unit,
    onShowProgressBarChange: (Boolean) -> Unit,
    onAlignmentChange: (WidgetAlignment) -> Unit
) {
    val alignments = listOf(
        WidgetAlignment.START to "Start",
        WidgetAlignment.CENTER to "Center"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToggleOptionRow(
                label = "Show title",
                checked = showTitle,
                onCheckedChange = onShowTitleChange
            )
            HorizontalDivider()
            ToggleOptionRow(
                label = "Show target date",
                checked = showTargetDate,
                onCheckedChange = onShowTargetDateChange
            )
            HorizontalDivider()
            ToggleOptionRow(
                label = "Show progress bar",
                checked = showProgressBar,
                onCheckedChange = onShowProgressBarChange
            )
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Alignment",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SingleChoiceSegmentedButtonRow {
                    alignments.forEachIndexed { index, (value, label) ->
                        SegmentedButton(
                            selected = alignment == value,
                            onClick = { onAlignmentChange(value) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = alignments.size
                            ),
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleOptionRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
