package com.daysy.app.ui.widgetconfig

import com.daysy.app.data.EventRepository
import com.daysy.app.data.WidgetConfigRepository
import com.daysy.app.domain.DisplayStyle
import com.daysy.app.domain.Event
import com.daysy.app.domain.FormatEngine
import com.daysy.app.domain.FormatPreset
import com.daysy.app.domain.FormatSlot
import com.daysy.app.domain.PatternParser
import com.daysy.app.domain.PatternResult
import com.daysy.app.domain.SurfaceStyle
import com.daysy.app.domain.TimeUnitToken
import com.daysy.app.domain.WidgetAlignment
import com.daysy.app.domain.WidgetConfig
import com.daysy.app.domain.WidgetLayoutCalculator
import com.daysy.app.domain.patternFromUnits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.random.Random

enum class WidgetPreviewSize(val label: String) {
    SIZE_4X2("4×2"),
    SIZE_2X2("2×2"),
    SIZE_2X1("2×1"),
    SIZE_1X1("1×1")
}

data class FormatSlotDraft(
    val existingId: String?,
    val slotIndex: Int,
    val selectedPreset: FormatPreset?,
    val isCustom: Boolean,
    val customUnits: Set<TimeUnitToken>,
    val displayStyle: DisplayStyle,
    val showDecimals: Boolean,
    val liveOutput: String,
    val decimalsEnabled: Boolean
)

data class WidgetConfigUiState(
    val appWidgetId: Int,
    val availableEvents: List<Event>,
    val selectedEventId: String?,
    val previewSize: WidgetPreviewSize,
    val surfaceStyle: SurfaceStyle,
    val showTitle: Boolean,
    val showTargetDate: Boolean,
    val showProgressBar: Boolean,
    val alignment: WidgetAlignment,
    val formatSlots: List<FormatSlot>,
    val activeSlotDraft: FormatSlotDraft?
)

class WidgetConfigStateHolder(
    private val eventRepository: EventRepository,
    private val widgetConfigRepository: WidgetConfigRepository,
    private val clock: () -> LocalDateTime,
    private val timeZoneProvider: () -> TimeZone,
    private val idGenerator: () -> String = ::defaultSlotId
) {
    private val _state = MutableStateFlow(
        WidgetConfigUiState(
            appWidgetId = -1,
            availableEvents = emptyList(),
            selectedEventId = null,
            previewSize = WidgetPreviewSize.SIZE_4X2,
            surfaceStyle = SurfaceStyle.DYNAMIC,
            showTitle = true,
            showTargetDate = true,
            showProgressBar = true,
            alignment = WidgetAlignment.START,
            formatSlots = listOf(defaultPrimarySlot()),
            activeSlotDraft = null
        )
    )
    val state: StateFlow<WidgetConfigUiState> = _state.asStateFlow()

    suspend fun load(appWidgetId: Int, initialEventId: String?) {
        val events = eventRepository.observeAll().first()
        val existing = widgetConfigRepository.getByWidgetId(appWidgetId)

        val resolvedEventId = when {
            existing?.eventId != null && events.any { it.id == existing.eventId } -> existing.eventId
            initialEventId != null && events.any { it.id == initialEventId } -> initialEventId
            events.isNotEmpty() -> events.first().id
            else -> null
        }

        val resolvedSlots = existing?.formatSlots
            ?.sortedBy { it.order }
            ?.takeIf { it.isNotEmpty() }
            ?.mapIndexed { index, slot -> slot.copy(order = index) }
            ?: listOf(defaultPrimarySlot())

        _state.value = WidgetConfigUiState(
            appWidgetId = appWidgetId,
            availableEvents = events,
            selectedEventId = resolvedEventId,
            previewSize = _state.value.previewSize,
            surfaceStyle = existing?.surfaceStyle ?: SurfaceStyle.DYNAMIC,
            showTitle = existing?.showTitle ?: true,
            showTargetDate = existing?.showTargetDate ?: true,
            showProgressBar = existing?.showProgressBar ?: true,
            alignment = existing?.alignment ?: WidgetAlignment.START,
            formatSlots = resolvedSlots,
            activeSlotDraft = null
        )
    }

    suspend fun onEventCreated(eventId: String) {
        val events = eventRepository.observeAll().first()
        val current = _state.value
        val updated = current.copy(
            availableEvents = events,
            selectedEventId = eventId
        )
        _state.value = updated.copy(
            activeSlotDraft = updated.activeSlotDraft?.let { refreshDraft(it, updated) }
        )
    }

    fun selectEvent(eventId: String) {
        updateState { it.copy(selectedEventId = eventId) }
    }

    fun setPreviewSize(size: WidgetPreviewSize) {
        updateState { it.copy(previewSize = size) }
    }

    fun setSurfaceStyle(style: SurfaceStyle) {
        updateState { it.copy(surfaceStyle = style) }
    }

    fun setShowTitle(show: Boolean) {
        updateState { it.copy(showTitle = show) }
    }

    fun setShowTargetDate(show: Boolean) {
        updateState { it.copy(showTargetDate = show) }
    }

    fun setShowProgressBar(show: Boolean) {
        updateState { it.copy(showProgressBar = show) }
    }

    fun setAlignment(alignment: WidgetAlignment) {
        updateState { it.copy(alignment = alignment) }
    }

    fun openAddSlot() {
        val current = _state.value
        val preset = FormatPreset.WEEKS_DAYS
        val draft = FormatSlotDraft(
            existingId = null,
            slotIndex = current.formatSlots.size,
            selectedPreset = preset,
            isCustom = false,
            customUnits = parseUnits(preset.pattern),
            displayStyle = DisplayStyle.AUTO,
            showDecimals = false,
            liveOutput = "",
            decimalsEnabled = false
        )
        _state.value = current.copy(activeSlotDraft = refreshDraft(draft, current))
    }

    fun openEditSlot(index: Int) {
        val current = _state.value
        val slot = current.formatSlots.getOrNull(index) ?: return
        val matchedPreset = FormatPreset.entries.firstOrNull { it.pattern == slot.pattern }
        val units = parseUnits(slot.pattern)
        val draft = FormatSlotDraft(
            existingId = slot.id,
            slotIndex = index,
            selectedPreset = matchedPreset,
            isCustom = matchedPreset == null,
            customUnits = units,
            displayStyle = slot.displayStyle,
            showDecimals = slot.showDecimals,
            liveOutput = "",
            decimalsEnabled = isDecimalsSupported(units)
        )
        _state.value = current.copy(activeSlotDraft = refreshDraft(draft, current))
    }

    fun dismissSlotDraft() {
        _state.value = _state.value.copy(activeSlotDraft = null)
    }

    fun selectDraftPreset(preset: FormatPreset) {
        updateDraft { draft ->
            val units = parseUnits(preset.pattern)
            val decimalsEnabled = isDecimalsSupported(units)
            draft.copy(
                selectedPreset = preset,
                isCustom = false,
                customUnits = units,
                decimalsEnabled = decimalsEnabled,
                showDecimals = if (decimalsEnabled) draft.showDecimals else false
            )
        }
    }

    fun selectDraftCustom() {
        updateDraft { draft ->
            val units = draft.customUnits.ifEmpty { setOf(TimeUnitToken.DAYS) }
            val decimalsEnabled = isDecimalsSupported(units)
            draft.copy(
                selectedPreset = null,
                isCustom = true,
                customUnits = units,
                decimalsEnabled = decimalsEnabled,
                showDecimals = if (decimalsEnabled) draft.showDecimals else false
            )
        }
    }

    fun setDraftCustomUnits(units: Set<TimeUnitToken>) {
        if (units.isEmpty()) return
        updateDraft { draft ->
            val decimalsEnabled = isDecimalsSupported(units)
            draft.copy(
                isCustom = true,
                selectedPreset = null,
                customUnits = units,
                decimalsEnabled = decimalsEnabled,
                showDecimals = if (decimalsEnabled) draft.showDecimals else false
            )
        }
    }

    fun toggleDraftCustomUnit(unit: TimeUnitToken) {
        updateDraft { draft ->
            val next = draft.customUnits.toMutableSet()
            if (unit in next) {
                if (next.size <= 1) return@updateDraft draft
                next.remove(unit)
            } else {
                next.add(unit)
            }
            val decimalsEnabled = isDecimalsSupported(next)
            draft.copy(
                isCustom = true,
                selectedPreset = null,
                customUnits = next,
                decimalsEnabled = decimalsEnabled,
                showDecimals = if (decimalsEnabled) draft.showDecimals else false
            )
        }
    }

    fun setDraftDisplayStyle(style: DisplayStyle) {
        updateDraft { it.copy(displayStyle = style) }
    }

    fun setDraftShowDecimals(show: Boolean) {
        updateDraft { draft ->
            draft.copy(showDecimals = draft.decimalsEnabled && show)
        }
    }

    fun saveSlotDraft() {
        val current = _state.value
        val draft = current.activeSlotDraft ?: return
        val pattern = resolvePattern(draft)
        val slotId = draft.existingId ?: idGenerator()
        val updatedSlot = FormatSlot(
            id = slotId,
            pattern = pattern,
            displayStyle = draft.displayStyle,
            showDecimals = draft.decimalsEnabled && draft.showDecimals,
            order = draft.slotIndex
        )

        val slots = current.formatSlots.toMutableList()
        if (draft.existingId == null) {
            slots.add(updatedSlot)
        } else {
            val replaceIndex = slots.indexOfFirst { it.id == draft.existingId }
                .takeIf { it >= 0 } ?: draft.slotIndex
            if (replaceIndex in slots.indices) {
                slots[replaceIndex] = updatedSlot
            } else {
                slots.add(updatedSlot)
            }
        }

        _state.value = current.copy(
            formatSlots = slots.mapIndexed { index, slot -> slot.copy(order = index) },
            activeSlotDraft = null
        )
    }

    fun removeSlot(index: Int) {
        val current = _state.value
        if (current.formatSlots.size <= 1) return
        if (index !in current.formatSlots.indices) return

        val remaining = current.formatSlots
            .toMutableList()
            .apply { removeAt(index) }
            .mapIndexed { idx, slot -> slot.copy(order = idx) }

        val clearDraft = current.activeSlotDraft?.slotIndex == index
        _state.value = current.copy(
            formatSlots = remaining,
            activeSlotDraft = if (clearDraft) null else current.activeSlotDraft
        )
    }

    fun moveSlot(fromIndex: Int, toIndex: Int) {
        val current = _state.value
        if (fromIndex !in current.formatSlots.indices || toIndex !in current.formatSlots.indices) return
        if (fromIndex == toIndex) return

        val reordered = current.formatSlots.toMutableList().apply {
            val item = removeAt(fromIndex)
            add(toIndex, item)
        }.mapIndexed { idx, slot -> slot.copy(order = idx) }

        _state.value = current.copy(formatSlots = reordered)
    }

    suspend fun apply(): WidgetConfig {
        val current = _state.value
        val normalizedSlots = current.formatSlots.mapIndexed { idx, slot -> slot.copy(order = idx) }
        val config = WidgetConfig(
            appWidgetId = current.appWidgetId,
            eventId = current.selectedEventId,
            surfaceStyle = current.surfaceStyle,
            showTitle = current.showTitle,
            showTargetDate = current.showTargetDate,
            showProgressBar = current.showProgressBar,
            formatSlots = normalizedSlots,
            alignment = current.alignment
        )
        widgetConfigRepository.save(config)
        _state.value = current.copy(formatSlots = normalizedSlots)
        return config
    }

    fun previewTextForSlot(slot: FormatSlot): String {
        val current = _state.value
        val event = current.availableEvents.firstOrNull { it.id == current.selectedEventId }
            ?: return "—"
        val forceCompact = current.previewSize == WidgetPreviewSize.SIZE_1X1
        val preferLongUnits = current.previewSize == WidgetPreviewSize.SIZE_4X2
        return FormatEngine.format(
            event = event,
            slot = slot,
            now = clock(),
            timeZone = timeZoneProvider(),
            forceCompactForSmallWidget = forceCompact,
            preferLongUnits = preferLongUnits
        ).text
    }

    private fun updateState(transform: (WidgetConfigUiState) -> WidgetConfigUiState) {
        val updated = transform(_state.value)
        _state.value = updated.copy(
            activeSlotDraft = updated.activeSlotDraft?.let { refreshDraft(it, updated) }
        )
    }

    private fun updateDraft(transform: (FormatSlotDraft) -> FormatSlotDraft) {
        val current = _state.value
        val draft = current.activeSlotDraft ?: return
        _state.value = current.copy(
            activeSlotDraft = refreshDraft(transform(draft), current)
        )
    }

    private fun refreshDraft(draft: FormatSlotDraft, uiState: WidgetConfigUiState): FormatSlotDraft {
        val pattern = resolvePattern(draft)
        val units = if (draft.isCustom) draft.customUnits else parseUnits(pattern)
        val decimalsEnabled = isDecimalsSupported(units)
        val normalizedShowDecimals = decimalsEnabled && draft.showDecimals
        val event = uiState.availableEvents.firstOrNull { it.id == uiState.selectedEventId }
        val liveOutput = if (event == null) {
            "—"
        } else {
            val previewSlot = FormatSlot(
                id = draft.existingId ?: "draft-preview",
                pattern = pattern,
                displayStyle = draft.displayStyle,
                showDecimals = normalizedShowDecimals,
                order = draft.slotIndex
            )
            FormatEngine.format(
                event = event,
                slot = previewSlot,
                now = clock(),
                timeZone = timeZoneProvider(),
                forceCompactForSmallWidget = uiState.previewSize == WidgetPreviewSize.SIZE_1X1,
                preferLongUnits = uiState.previewSize == WidgetPreviewSize.SIZE_4X2
            ).text
        }

        return draft.copy(
            decimalsEnabled = decimalsEnabled,
            showDecimals = normalizedShowDecimals,
            liveOutput = liveOutput
        )
    }

    private fun defaultPrimarySlot(): FormatSlot = FormatSlot(
        id = idGenerator(),
        pattern = FormatPreset.WEEKS_DAYS.pattern,
        displayStyle = DisplayStyle.AUTO,
        showDecimals = false,
        order = 0
    )

    private fun resolvePattern(draft: FormatSlotDraft): String =
        if (!draft.isCustom && draft.selectedPreset != null) {
            draft.selectedPreset.pattern
        } else {
            patternFromUnits(draft.customUnits.ifEmpty { setOf(TimeUnitToken.DAYS) })
        }

    private fun parseUnits(pattern: String): Set<TimeUnitToken> =
        when (val result = PatternParser.parse(pattern)) {
            is PatternResult.Valid -> result.pattern.tokens.map { it.unit }.toSet()
            is PatternResult.Invalid -> setOf(TimeUnitToken.DAYS)
        }

    private fun isDecimalsSupported(units: Set<TimeUnitToken>): Boolean =
        units.size == 1 && units.first() in setOf(
            TimeUnitToken.YEARS,
            TimeUnitToken.MONTHS,
            TimeUnitToken.WEEKS
        )
}

internal fun humanReadableFormatSummary(slot: FormatSlot): String {
    val preset = FormatPreset.entries.firstOrNull { it.pattern == slot.pattern }
    val base = if (preset != null) {
        preset.label
    } else {
        when (val parsed = PatternParser.parse(slot.pattern)) {
            is PatternResult.Valid -> parsed.pattern.tokens.joinToString(" & ") { it.unit.label }
            is PatternResult.Invalid -> slot.pattern
        }
    }
    val style = when (slot.displayStyle) {
        DisplayStyle.AUTO -> "Auto"
        DisplayStyle.COMPACT_UNITS -> "Compact"
        DisplayStyle.LONG_UNITS -> "Long"
        DisplayStyle.NUMERIC -> "Numeric"
    }
    return if (slot.showDecimals) "$base · $style · Decimals" else "$base · $style"
}

private fun defaultSlotId(): String = buildString(16) {
    val chars = "0123456789abcdef"
    repeat(16) { append(chars[Random.nextInt(chars.length)]) }
}
