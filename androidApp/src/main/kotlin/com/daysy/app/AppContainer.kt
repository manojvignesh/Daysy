package com.daysy.app

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.daysy.app.data.DatabaseDriverFactory
import com.daysy.app.data.EventRepository
import com.daysy.app.data.SqlDelightEventRepository
import com.daysy.app.data.SqlDelightWidgetConfigRepository
import com.daysy.app.data.WidgetConfigRepository
import com.daysy.app.db.DaysyDatabase
import com.daysy.app.domain.AppActionExecutor
import com.daysy.app.widget.DaysyWidget
import com.daysy.app.widget.WidgetRefreshScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database: DaysyDatabase = DaysyDatabase(
        DatabaseDriverFactory(appContext).createDriver()
    )

    val eventRepository: EventRepository = SqlDelightEventRepository(database)
    val widgetConfigRepository: WidgetConfigRepository = SqlDelightWidgetConfigRepository(database)
    val appActionExecutor: AppActionExecutor = AppActionExecutor(
        eventRepository = eventRepository,
        clock = ::now
    )

    suspend fun refreshWidgets() {
        DaysyWidget().updateAll(appContext)
        WidgetRefreshScheduler.reschedule(appContext)
    }

    var onWidgetsChanged: () -> Unit = {
        appScope.launch {
            refreshWidgets()
        }
    }

    fun timeZone(): TimeZone = TimeZone.currentSystemDefault()

    fun now(): LocalDateTime = Clock.System.now().toLocalDateTime(timeZone())
}
