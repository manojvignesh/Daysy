package com.daysy.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.daysy.app.domain.SurfaceStyle
import com.daysy.app.domain.WidgetAlignment

object WidgetPinHelper {
    const val EXTRA_EVENT_ID = "com.daysy.app.widget.EXTRA_EVENT_ID"
    const val EXTRA_SURFACE_STYLE = "com.daysy.app.widget.EXTRA_SURFACE_STYLE"
    const val EXTRA_ALIGNMENT = "com.daysy.app.widget.EXTRA_ALIGNMENT"

    fun requestPinWidget(
        context: Context,
        eventId: String?,
        surfaceStyle: SurfaceStyle = SurfaceStyle.DYNAMIC,
        alignment: WidgetAlignment = WidgetAlignment.START
    ): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false

        val provider = ComponentName(context, DaysyWidgetReceiver::class.java)
        val callbackIntent = Intent(context, WidgetPinCallbackReceiver::class.java).apply {
            if (eventId != null) {
                putExtra(EXTRA_EVENT_ID, eventId)
            }
            putExtra(EXTRA_SURFACE_STYLE, surfaceStyle.name)
            putExtra(EXTRA_ALIGNMENT, alignment.name)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val successCallback = PendingIntent.getBroadcast(
            context,
            eventId?.hashCode() ?: 0,
            callbackIntent,
            flags
        )
        return manager.requestPinAppWidget(provider, null, successCallback)
    }
}
