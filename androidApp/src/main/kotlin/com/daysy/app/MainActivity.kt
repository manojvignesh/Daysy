package com.daysy.app

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.daysy.app.domain.AppAction
import com.daysy.app.domain.AppActionParser
import com.daysy.app.domain.CreateEventResult
import com.daysy.app.ui.editor.EventEditorScreen
import com.daysy.app.ui.editor.EventEditorStateHolder
import com.daysy.app.ui.home.EventsHomeScreen
import com.daysy.app.ui.home.EventsHomeStateHolder
import com.daysy.app.ui.theme.DaysyTheme
import com.daysy.app.ui.widgetconfig.WidgetConfigScreen
import com.daysy.app.ui.widgetconfig.WidgetConfigStateHolder
import com.daysy.app.widget.DaysyWidgetReceiver
import com.daysy.app.widget.WidgetPinHelper
import kotlinx.coroutines.launch

sealed interface AppRoute {
    data object Home : AppRoute
    data class EventEditor(
        val eventId: String?,
        val returnToWidgetConfig: Boolean = false,
        val prefill: AppAction.CreateEvent? = null
    ) : AppRoute
    data class WidgetConfig(
        val appWidgetId: Int,
        val initialEventId: String? = null
    ) : AppRoute
    data class PendingAction(val action: AppAction) : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as DaysyApplication).container
        val initialRoute = resolveInitialRoute(intent)

        setContent {
            DaysyAppTheme {
                DaysyNavHost(
                    container = container,
                    initialRoute = initialRoute
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val container = (application as DaysyApplication).container
        val initialRoute = resolveInitialRoute(intent)
        setContent {
            DaysyAppTheme {
                DaysyNavHost(
                    container = container,
                    initialRoute = initialRoute
                )
            }
        }
    }

    private fun resolveInitialRoute(intent: Intent?): AppRoute {
        val appAction = AppActionParser.parseUri(intent?.dataString)
        if (appAction != null) {
            return when (appAction) {
                is AppAction.OpenEvent -> AppRoute.EventEditor(eventId = appAction.eventId)
                is AppAction.CreateEvent -> if (appAction.saveImmediately) {
                    AppRoute.PendingAction(appAction)
                } else {
                    AppRoute.EventEditor(eventId = null, prefill = appAction)
                }
                is AppAction.ConfigureWidget -> {
                    val widgetId = appAction.appWidgetId
                    if (widgetId != null) {
                        AppRoute.WidgetConfig(
                            appWidgetId = widgetId,
                            initialEventId = appAction.eventId
                        )
                    } else {
                        AppRoute.PendingAction(appAction)
                    }
                }
                is AppAction.PinWidget -> AppRoute.PendingAction(appAction)
            }
        }

        val launchEventId = intent?.getStringExtra(EXTRA_EVENT_ID)
        val launchWidgetId = intent?.getIntExtra(EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        return when {
            launchWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID -> {
                AppRoute.WidgetConfig(
                    appWidgetId = launchWidgetId,
                    initialEventId = launchEventId
                )
            }
            launchEventId != null -> AppRoute.EventEditor(eventId = launchEventId)
            else -> AppRoute.Home
        }
    }

    companion object {
        const val EXTRA_EVENT_ID = "com.daysy.app.EXTRA_EVENT_ID"
        const val EXTRA_WIDGET_ID = "com.daysy.app.EXTRA_WIDGET_ID"
    }
}

@Composable
internal fun DaysyAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val dynamicScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    DaysyTheme(
        darkTheme = darkTheme,
        dynamicColorScheme = dynamicScheme,
        content = content
    )
}

@Composable
private fun DaysyNavHost(
    container: AppContainer,
    initialRoute: AppRoute
) {
    val scope = rememberCoroutineScope()
    val backStack = remember {
        mutableStateListOf<AppRoute>().apply {
            if (initialRoute != AppRoute.Home) {
                add(AppRoute.Home)
            }
            add(initialRoute)
        }
    }

    val homeStateHolder = remember(container) {
        EventsHomeStateHolder(
            eventRepository = container.eventRepository,
            clock = container::now,
            timeZoneProvider = container::timeZone,
            scope = scope
        )
    }
    val editorStateHolder = remember(container) {
        EventEditorStateHolder(
            eventRepository = container.eventRepository,
            clock = container::now,
            timeZoneProvider = container::timeZone
        )
    }
    val widgetConfigStateHolder = remember(container) {
        WidgetConfigStateHolder(
            eventRepository = container.eventRepository,
            widgetConfigRepository = container.widgetConfigRepository,
            clock = container::now,
            timeZoneProvider = container::timeZone
        )
    }

    val context = LocalContext.current
    val currentRoute = backStack.last()
    var activeWidgetRoute by remember { mutableStateOf<AppRoute.WidgetConfig?>(null) }

    suspend fun resolveTargetWidgetId(): Int {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, DaysyWidgetReceiver::class.java))
        if (ids.isEmpty()) return DEFAULT_PREVIEW_WIDGET_ID
        val unconfigured = ids.firstOrNull { id ->
            val cfg = container.widgetConfigRepository.getByWidgetId(id)
            cfg == null || cfg.eventId == null
        }
        return unconfigured ?: ids.first()
    }

    fun pop() {
        if (backStack.size > 1) {
            val popped = backStack.removeAt(backStack.lastIndex)
            if (popped is AppRoute.WidgetConfig && popped == activeWidgetRoute) {
                activeWidgetRoute = null
            }
        }
    }

    BackHandler(enabled = backStack.size > 1) {
        pop()
    }

    when (currentRoute) {
        AppRoute.Home -> {
            val state by homeStateHolder.state.collectAsState()
            EventsHomeScreen(
                state = state,
                onAddEvent = { backStack.add(AppRoute.EventEditor(eventId = null)) },
                onEventClick = { eventId -> backStack.add(AppRoute.EventEditor(eventId = eventId)) },
                onOpenWidgetConfig = {
                    scope.launch {
                        val targetWidgetId = resolveTargetWidgetId()
                        backStack.add(
                            AppRoute.WidgetConfig(
                                appWidgetId = targetWidgetId,
                                initialEventId = state.cards.firstOrNull()?.eventId
                            )
                        )
                    }
                }
            )
        }

        is AppRoute.EventEditor -> {
            LaunchedEffect(currentRoute) {
                editorStateHolder.load(currentRoute.eventId)
                if (currentRoute.prefill != null) {
                    editorStateHolder.applyPrefill(currentRoute.prefill)
                }
            }
            val state by editorStateHolder.state.collectAsState()
            EventEditorScreen(
                state = state,
                onBack = ::pop,
                onSave = {
                    scope.launch {
                        val savedId = editorStateHolder.save() ?: return@launch
                        container.refreshWidgets()
                        if (currentRoute.prefill?.pinWidget == true) {
                            val pinned = WidgetPinHelper.requestPinWidget(
                                context = context,
                                eventId = savedId
                            )
                            if (!pinned) {
                                Toast.makeText(
                                    context,
                                    R.string.widget_pin_unsupported_toast,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        if (currentRoute.returnToWidgetConfig) {
                            widgetConfigStateHolder.onEventCreated(savedId)
                        }
                        pop()
                    }
                },
                onDelete = {
                    scope.launch {
                        if (editorStateHolder.delete()) {
                            container.refreshWidgets()
                            pop()
                        }
                    }
                },
                onConfigureWidget = {
                    scope.launch {
                        val eventIdToConfigure = editorStateHolder.save() ?: return@launch
                        container.refreshWidgets()
                        val targetWidgetId = resolveTargetWidgetId()
                        val idx = backStack.lastIndex
                        if (idx >= 0 && backStack[idx] is AppRoute.EventEditor) {
                            backStack[idx] = currentRoute.copy(eventId = eventIdToConfigure)
                        }
                        backStack.add(
                            AppRoute.WidgetConfig(
                                appWidgetId = targetWidgetId,
                                initialEventId = eventIdToConfigure
                            )
                        )
                    }
                },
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

        is AppRoute.WidgetConfig -> {
            LaunchedEffect(currentRoute) {
                if (activeWidgetRoute != currentRoute) {
                    widgetConfigStateHolder.load(
                        appWidgetId = currentRoute.appWidgetId,
                        initialEventId = currentRoute.initialEventId
                    )
                    activeWidgetRoute = currentRoute
                }
            }
            val state by widgetConfigStateHolder.state.collectAsState()
            WidgetConfigScreen(
                state = state,
                previewTextForSlot = widgetConfigStateHolder::previewTextForSlot,
                onBack = ::pop,
                onApply = {
                    scope.launch {
                        widgetConfigStateHolder.apply()
                        container.refreshWidgets()
                        pop()
                    }
                },
                onCreateEvent = {
                    backStack.add(
                        AppRoute.EventEditor(
                            eventId = null,
                            returnToWidgetConfig = true
                        )
                    )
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

        is AppRoute.PendingAction -> {
            LaunchedEffect(currentRoute) {
                when (val action = currentRoute.action) {
                    is AppAction.CreateEvent -> {
                        when (val result = container.appActionExecutor.createEvent(action)) {
                            is CreateEventResult.Success -> {
                                container.refreshWidgets()
                                Toast.makeText(
                                    context,
                                    R.string.event_created_toast,
                                    Toast.LENGTH_SHORT
                                ).show()
                                backStack.removeAt(backStack.lastIndex)
                                if (action.pinWidget) {
                                    val pinned = WidgetPinHelper.requestPinWidget(
                                        context = context,
                                        eventId = result.event.id
                                    )
                                    if (!pinned) {
                                        Toast.makeText(
                                            context,
                                            R.string.widget_pin_unsupported_toast,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        val targetWidgetId = resolveTargetWidgetId()
                                        backStack.add(
                                            AppRoute.WidgetConfig(
                                                appWidgetId = targetWidgetId,
                                                initialEventId = result.event.id
                                            )
                                        )
                                    }
                                }
                            }
                            is CreateEventResult.Invalid -> {
                                backStack[backStack.lastIndex] = AppRoute.EventEditor(
                                    eventId = null,
                                    prefill = action
                                )
                            }
                        }
                    }

                    is AppAction.ConfigureWidget -> {
                        val targetWidgetId = action.appWidgetId ?: resolveTargetWidgetId()
                        backStack[backStack.lastIndex] = AppRoute.WidgetConfig(
                            appWidgetId = targetWidgetId,
                            initialEventId = action.eventId
                        )
                    }

                    is AppAction.PinWidget -> {
                        val pinned = WidgetPinHelper.requestPinWidget(
                            context = context,
                            eventId = action.eventId,
                            surfaceStyle = action.surfaceStyle,
                            alignment = action.alignment
                        )
                        backStack.removeAt(backStack.lastIndex)
                        if (!pinned) {
                            Toast.makeText(
                                context,
                                R.string.widget_pin_unsupported_toast,
                                Toast.LENGTH_SHORT
                            ).show()
                            val targetWidgetId = resolveTargetWidgetId()
                            backStack.add(
                                AppRoute.WidgetConfig(
                                    appWidgetId = targetWidgetId,
                                    initialEventId = action.eventId
                                )
                            )
                        }
                    }

                    is AppAction.OpenEvent -> {
                        backStack[backStack.lastIndex] = AppRoute.EventEditor(
                            eventId = action.eventId
                        )
                    }
                }
            }
        }
    }
}

private const val DEFAULT_PREVIEW_WIDGET_ID = 0
