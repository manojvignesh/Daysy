package com.daysy.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.daysy.app.ui.editor.EventEditorScreen
import com.daysy.app.ui.editor.EventEditorStateHolder
import com.daysy.app.ui.widgetconfig.WidgetConfigScreen
import com.daysy.app.ui.widgetconfig.WidgetConfigStateHolder
import kotlinx.coroutines.launch

private enum class WidgetConfigRoute {
    CONFIG,
    CREATE_EVENT
}

class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )?.takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID }
            ?: intent?.data?.lastPathSegment?.toIntOrNull()
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val container = (application as DaysyApplication).container

        setContent {
            DaysyAppTheme {
                val scope = rememberCoroutineScope()
                var route by remember { mutableStateOf(WidgetConfigRoute.CONFIG) }

                val widgetConfigStateHolder = remember(container) {
                    WidgetConfigStateHolder(
                        eventRepository = container.eventRepository,
                        widgetConfigRepository = container.widgetConfigRepository,
                        clock = container::now,
                        timeZoneProvider = container::timeZone
                    )
                }
                val editorStateHolder = remember(container) {
                    EventEditorStateHolder(
                        eventRepository = container.eventRepository,
                        clock = container::now,
                        timeZoneProvider = container::timeZone
                    )
                }

                LaunchedEffect(appWidgetId) {
                    widgetConfigStateHolder.load(appWidgetId = appWidgetId, initialEventId = null)
                }

                BackHandler(enabled = route == WidgetConfigRoute.CREATE_EVENT) {
                    route = WidgetConfigRoute.CONFIG
                }

                when (route) {
                    WidgetConfigRoute.CONFIG -> {
                        val state by widgetConfigStateHolder.state.collectAsState()
                        WidgetConfigScreen(
                            state = state,
                            previewTextForSlot = widgetConfigStateHolder::previewTextForSlot,
                            onBack = {
                                setResult(Activity.RESULT_CANCELED)
                                finish()
                            },
                            onApply = {
                                scope.launch {
                                    widgetConfigStateHolder.apply()
                                    container.refreshWidgets()
                                    val resultValue = Intent().putExtra(
                                        AppWidgetManager.EXTRA_APPWIDGET_ID,
                                        appWidgetId
                                    )
                                    setResult(Activity.RESULT_OK, resultValue)
                                    finish()
                                }
                            },
                            onCreateEvent = {
                                route = WidgetConfigRoute.CREATE_EVENT
                            },
                            onSelectEvent = widgetConfigStateHolder::selectEvent,
                            onPreviewSizeChange = widgetConfigStateHolder::setPreviewSize,
                            onSurfaceStyleChange = widgetConfigStateHolder::setSurfaceStyle,
                            onShowTitleChange = widgetConfigStateHolder::setShowTitle,
                            onShowTargetDateChange = widgetConfigStateHolder::setShowTargetDate,
                            onShowProgressBarChange = widgetConfigStateHolder::setShowProgressBar,
                            onAlignmentChange = widgetConfigStateHolder::setAlignment,
                            onOpenAddSlot = widgetConfigStateHolder::openAddSlot,
                            onOpenEditSlot = widgetConfigStateHolder::openEditSlot,
                            onMoveSlot = widgetConfigStateHolder::moveSlot,
                            onRemoveSlot = widgetConfigStateHolder::removeSlot,
                            onDismissSlotDraft = widgetConfigStateHolder::dismissSlotDraft,
                            onSelectDraftPreset = widgetConfigStateHolder::selectDraftPreset,
                            onSelectDraftCustom = widgetConfigStateHolder::selectDraftCustom,
                            onToggleDraftCustomUnit = widgetConfigStateHolder::toggleDraftCustomUnit,
                            onDraftDisplayStyleChange = widgetConfigStateHolder::setDraftDisplayStyle,
                            onDraftShowDecimalsChange = widgetConfigStateHolder::setDraftShowDecimals,
                            onSaveSlotDraft = widgetConfigStateHolder::saveSlotDraft
                        )
                    }

                    WidgetConfigRoute.CREATE_EVENT -> {
                        LaunchedEffect(Unit) {
                            editorStateHolder.load(null)
                        }
                        val state by editorStateHolder.state.collectAsState()
                        EventEditorScreen(
                            state = state,
                            onBack = { route = WidgetConfigRoute.CONFIG },
                            onSave = {
                                scope.launch {
                                    val savedId = editorStateHolder.save() ?: return@launch
                                    container.refreshWidgets()
                                    widgetConfigStateHolder.onEventCreated(savedId)
                                    route = WidgetConfigRoute.CONFIG
                                }
                            },
                            onDelete = { route = WidgetConfigRoute.CONFIG },
                            onConfigureWidget = { route = WidgetConfigRoute.CONFIG },
                            onTitleChange = editorStateHolder::onTitleChange,
                            onSubtitleChange = editorStateHolder::onSubtitleChange,
                            onTargetDateChange = editorStateHolder::onTargetDateChange,
                            onHasExplicitHourChange = editorStateHolder::onHasExplicitHourChange,
                            onTargetHourChange = editorStateHolder::onTargetHourChange,
                            onHasStartDateChange = editorStateHolder::onHasStartDateChange,
                            onStartDateChange = editorStateHolder::onStartDateChange,
                            onDirectionModeChange = editorStateHolder::onDirectionModeChange
                        )
                    }
                }
            }
        }
    }
}
