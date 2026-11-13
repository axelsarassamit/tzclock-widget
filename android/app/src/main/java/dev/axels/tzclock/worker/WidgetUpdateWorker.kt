package dev.axels.tzclock.worker

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.axels.tzclock.data.WidgetPreferencesStore
import dev.axels.tzclock.model.WidgetTheme
import dev.axels.tzclock.widget.TZClockWidgetProvider
import java.util.concurrent.TimeUnit

class WidgetUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val manager = AppWidgetManager.getInstance(applicationContext)
        val ids = manager.getAppWidgetIds(
            ComponentName(applicationContext, TZClockWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return Result.success()

        val store = WidgetPreferencesStore(applicationContext)
        for (id in ids) {
            val config = store.getWidgetConfig(id)
            if (config.theme == WidgetTheme.PHOTO) {
                store.advancePhotoIndex(id, fallbackCount = 4)
            }
            TZClockWidgetProvider.updateSingleWidget(
                context = applicationContext,
                appWidgetManager = manager,
                widgetId = id,
                fetchWeatherIfNeeded = (config.theme == WidgetTheme.WEATHER || config.showWeather)
            )
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "tzclock_periodic_refresh"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .build()

            val request = PeriodicWorkRequestBuilder<WidgetUpdateWorker>(30, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
