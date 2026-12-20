package com.daysy.app.ui.widgetconfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daysy.app.domain.DisplayStyle
import com.daysy.app.domain.FormatPreset
import com.daysy.app.domain.TimeUnitToken

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFormatSlotSheet(
    draft: FormatSlotDraft,
    onDismiss: () -> Unit,
    onSelectPreset: (FormatPreset) -> Unit,
    onSelectCustom: () -> Unit,
    onToggleCustomUnit: (TimeUnitToken) -> Unit,
    onDisplayStyleChange: (DisplayStyle) -> Unit,
    onShowDecimalsChange: (Boolean) -> Unit,
    onConfirm: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        FormatSlotSheetContent(
            title = "Add format slot",
            draft = draft,
            canRemove = false,
            confirmLabel = "Add slot",
            onSelectPreset = onSelectPreset,
            onSelectCustom = onSelectCustom,
            onToggleCustomUnit = onToggleCustomUnit,
            onDisplayStyleChange = onDisplayStyleChange,
            onShowDecimalsChange = onShowDecimalsChange,
            onRemove = null,
            onConfirm = onConfirm
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditFormatSlotSheet(
    draft: FormatSlotDraft,
    canRemove: Boolean,
    onDismiss: () -> Unit,
    onSelectPreset: (FormatPreset) -> Unit,
    onSelectCustom: () -> Unit,
    onToggleCustomUnit: (TimeUnitToken) -> Unit,
    onDisplayStyleChange: (DisplayStyle) -> Unit,
    onShowDecimalsChange: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onConfirm: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        FormatSlotSheetContent(
            title = "Edit format slot",
            draft = draft,
            canRemove = canRemove,
            confirmLabel = "Save slot",
            onSelectPreset = onSelectPreset,
            onSelectCustom = onSelectCustom,
            onToggleCustomUnit = onToggleCustomUnit,
            onDisplayStyleChange = onDisplayStyleChange,
            onShowDecimalsChange = onShowDecimalsChange,
            onRemove = onRemove,
            onConfirm = onConfirm
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FormatSlotSheetContent(
    title: String,
    draft: FormatSlotDraft,
    canRemove: Boolean,
    confirmLabel: String,
    onSelectPreset: (FormatPreset) -> Unit,
    onSelectCustom: () -> Unit,
    onToggleCustomUnit: (TimeUnitToken) -> Unit,
    onDisplayStyleChange: (DisplayStyle) -> Unit,
    onShowDecimalsChange: (Boolean) -> Unit,
    onRemove: (() -> Unit)?,
    onConfirm: () -> Unit
) {
    val styleOptions = listOf(
        DisplayStyle.AUTO to "Auto",
        DisplayStyle.COMPACT_UNITS to "Short",
        DisplayStyle.LONG_UNITS to "Full",
        DisplayStyle.NUMERIC to "Num"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Live preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = draft.liveOutput,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Units",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormatPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = !draft.isCustom && draft.selectedPreset == preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.label) }
                    )
                }
                FilterChip(
                    selected = draft.isCustom,
                    onClick = onSelectCustom,
                    label = { Text("Custom") }
                )
            }
        }

        if (draft.isCustom) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select one or more units",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeUnitToken.entries.forEach { unit ->
                        FilterChip(
                            selected = unit in draft.customUnits,
                            onClick = { onToggleCustomUnit(unit) },
                            label = { Text(unit.label) }
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Display style",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                styleOptions.forEachIndexed { index, (style, label) ->
                    SegmentedButton(
                        selected = draft.displayStyle == style,
                        onClick = { onDisplayStyleChange(style) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = styleOptions.size
                        ),
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Show decimals",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (draft.decimalsEnabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = if (draft.decimalsEnabled) {
                        "Displays one decimal place for this single unit."
                    } else {
                        "Available for single-unit Years, Months, or Weeks."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = draft.showDecimals,
                onCheckedChange = onShowDecimalsChange,
                enabled = draft.decimalsEnabled
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onRemove != null) {
                OutlinedButton(
                    onClick = onRemove,
                    enabled = canRemove,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Remove")
                }
            }
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(confirmLabel)
            }
        }
    }
}
