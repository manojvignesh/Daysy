package com.daysy.app

import android.content.Context
import com.daysy.app.data.DatabaseDriverFactory
import com.daysy.app.data.EventRepository
import com.daysy.app.data.SqlDelightEventRepository
import com.daysy.app.data.SqlDelightWidgetConfigRepository
import com.daysy.app.data.WidgetConfigRepository
import com.daysy.app.db.DaysyDatabase
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: DaysyDatabase = DaysyDatabase(
        DatabaseDriverFactory(appContext).createDriver()
    )

    val eventRepository: EventRepository = SqlDelightEventRepository(database)
    val widgetConfigRepository: WidgetConfigRepository = SqlDelightWidgetConfigRepository(database)

    var onWidgetsChanged: () -> Unit = {}

    fun timeZone(): TimeZone = TimeZone.currentSystemDefault()

    fun now(): LocalDateTime = Clock.System.now().toLocalDateTime(timeZone())
}
