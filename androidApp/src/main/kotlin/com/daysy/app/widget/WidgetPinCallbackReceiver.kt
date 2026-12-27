package com.daysy.app.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.daysy.app.DaysyApplication
import com.daysy.app.domain.AppActionExecutor
import com.daysy.app.domain.SurfaceStyle
import com.daysy.app.domain.WidgetAlignment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WidgetPinCallbackReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val eventId = intent.getStringExtra(WidgetPinHelper.EXTRA_EVENT_ID)
        val surfaceStyle = intent.getStringExtra(WidgetPinHelper.EXTRA_SURFACE_STYLE)
            ?.let { raw -> SurfaceStyle.entries.firstOrNull { it.name == raw } }
            ?: SurfaceStyle.DYNAMIC
        val alignment = intent.getStringExtra(WidgetPinHelper.EXTRA_ALIGNMENT)
            ?.let { raw -> WidgetAlignment.entries.firstOrNull { it.name == raw } }
            ?: WidgetAlignment.START

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val container = (appContext as DaysyApplication).container
                val config = AppActionExecutor.buildDefaultWidgetConfig(
                    appWidgetId = appWidgetId,
                    eventId = eventId,
                    surfaceStyle = surfaceStyle,
                    alignment = alignment
                )
                container.widgetConfigRepository.save(config)
                container.refreshWidgets()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
