package com.daysy.app.widget

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.daysy.app.DaysyApplication
import kotlinx.datetime.Clock
import java.util.concurrent.TimeUnit

object WidgetRefreshScheduler {
    private const val UNIQUE_WORK_NAME = "daysy_widget_refresh"

    suspend fun reschedule(context: Context) {
        val appContext = context.applicationContext
        val container = (appContext as DaysyApplication).container
        val configs = container.widgetConfigRepository.getAll()
            .filter { it.appWidgetId > 0 }

        val workManager = WorkManager.getInstance(appContext)
        if (configs.isEmpty()) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val delayMillis = WidgetRefreshPolicy.nextDelayMillis(
            configs = configs,
            now = Clock.System.now(),
            timeZone = container.timeZone()
        )

        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
