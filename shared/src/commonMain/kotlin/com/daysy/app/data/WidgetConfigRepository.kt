package com.daysy.app.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.daysy.app.db.DaysyDatabase
import com.daysy.app.db.Format_slots
import com.daysy.app.db.Widget_configs
import com.daysy.app.domain.DisplayStyle
import com.daysy.app.domain.FormatSlot
import com.daysy.app.domain.SurfaceStyle
import com.daysy.app.domain.WidgetAlignment
import com.daysy.app.domain.WidgetConfig
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

interface WidgetConfigRepository {
    fun observeAll(): Flow<List<WidgetConfig>>
    suspend fun getByWidgetId(appWidgetId: Int): WidgetConfig?
    suspend fun getAll(): List<WidgetConfig>
    suspend fun save(config: WidgetConfig)
    suspend fun delete(appWidgetId: Int)
}

class SqlDelightWidgetConfigRepository(
    private val database: DaysyDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : WidgetConfigRepository {

    private val queries get() = database.daysyQueries

    override fun observeAll(): Flow<List<WidgetConfig>> {
        val configsFlow = queries.selectAllWidgetConfigs().asFlow().mapToList(dispatcher)
        val slotsFlow = queries.selectAllFormatSlots().asFlow().mapToList(dispatcher)
        return combine(configsFlow, slotsFlow) { configs, slots ->
            val slotsByWidget = slots.groupBy { it.app_widget_id }
            configs.map { config ->
                config.toDomain(
                    slotsByWidget[config.app_widget_id].orEmpty().map { it.toDomain() }
                )
            }
        }
    }

    override suspend fun getByWidgetId(appWidgetId: Int): WidgetConfig? = withContext(dispatcher) {
        val id = appWidgetId.toLong()
        val config = queries.selectWidgetConfigById(id).executeAsOneOrNull() ?: return@withContext null
        val slots = queries.selectFormatSlotsByWidgetId(id).executeAsList().map { it.toDomain() }
        config.toDomain(slots)
    }

    override suspend fun getAll(): List<WidgetConfig> = withContext(dispatcher) {
        val configs = queries.selectAllWidgetConfigs().executeAsList()
        val slotsByWidget = queries.selectAllFormatSlots().executeAsList().groupBy { it.app_widget_id }
        configs.map { config ->
            config.toDomain(
                slotsByWidget[config.app_widget_id].orEmpty().map { it.toDomain() }
            )
        }
    }

    override suspend fun save(config: WidgetConfig): Unit = withContext(dispatcher) {
        val widgetId = config.appWidgetId.toLong()
        database.transaction {
            val existing = queries.selectWidgetConfigById(widgetId).executeAsOneOrNull()
            if (existing == null) {
                queries.insertWidgetConfig(
                    app_widget_id = widgetId,
                    event_id = config.eventId,
                    surface_style = config.surfaceStyle.name,
                    show_title = if (config.showTitle) 1L else 0L,
                    show_target_date = if (config.showTargetDate) 1L else 0L,
                    show_progress_bar = if (config.showProgressBar) 1L else 0L,
                    alignment = config.alignment.name
                )
            } else {
                queries.updateWidgetConfig(
                    event_id = config.eventId,
                    surface_style = config.surfaceStyle.name,
                    show_title = if (config.showTitle) 1L else 0L,
                    show_target_date = if (config.showTargetDate) 1L else 0L,
                    show_progress_bar = if (config.showProgressBar) 1L else 0L,
                    alignment = config.alignment.name,
                    app_widget_id = widgetId
                )
            }

            queries.deleteFormatSlotsByWidgetId(widgetId)
            config.formatSlots.forEach { slot ->
                queries.insertFormatSlot(
                    app_widget_id = widgetId,
                    id = slot.id,
                    pattern = slot.pattern,
                    display_style = slot.displayStyle.name,
                    show_decimals = if (slot.showDecimals) 1L else 0L,
                    slot_order = slot.order.toLong()
                )
            }
        }
    }

    override suspend fun delete(appWidgetId: Int): Unit = withContext(dispatcher) {
        queries.deleteWidgetConfigById(appWidgetId.toLong())
    }

    private fun Widget_configs.toDomain(slots: List<FormatSlot>): WidgetConfig = WidgetConfig(
        appWidgetId = app_widget_id.toInt(),
        eventId = event_id,
        surfaceStyle = SurfaceStyle.valueOf(surface_style),
        showTitle = show_title != 0L,
        showTargetDate = show_target_date != 0L,
        showProgressBar = show_progress_bar != 0L,
        formatSlots = slots,
        alignment = WidgetAlignment.valueOf(alignment)
    )

    private fun Format_slots.toDomain(): FormatSlot = FormatSlot(
        id = id,
        pattern = pattern,
        displayStyle = DisplayStyle.valueOf(display_style),
        showDecimals = show_decimals != 0L,
        order = slot_order.toInt()
    )
}
