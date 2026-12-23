package dev.axels.tzclock.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.*
import dev.axels.tzclock.BuildConfig
import dev.axels.tzclock.data.*
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class WidgetRefreshWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val prefs = WidgetPrefs(applicationContext)
        val ids = AppWidgetManager.getInstance(applicationContext)
            .getAppWidgetIds(ComponentName(applicationContext, Wide4x2Widget::class.java))
        // Apply saved choices immediately, even when weather requests are slow or offline.
        ids.forEach { if (!isStopped) WidgetRenderer.update(applicationContext, it) }

        val albums = SharedAlbumRepository(applicationContext)
        val forceAlbum = inputData.getBoolean("forceAlbum", false)
        for (id in ids) {
            if (isStopped) return Result.success()
            val options = prefs.options(id)
            if (options.googleAlbumUrl.isNotBlank() && prefs.getStyle(id) == WidgetStyle.PHOTO) {
                albums.refresh(options.googleAlbumUrl, options, force = forceAlbum)
                WidgetRenderer.update(applicationContext, id)
            }
        }

        // Passively adopt the freshest OS-cached phone location without waking GPS.
        LocationWeather.refreshLastKnown(applicationContext)

        val zones = ids
            .filter { prefs.options(it).weather || prefs.getStyle(it) == WidgetStyle.WEATHER }
            .flatMap { id ->
                (0..4).mapNotNull { slot ->
                    prefs.resolvedZoneOrNull(id, slot)?.let { zone ->
                        LocationWeather.mainPlace(applicationContext, zone, slot == 0 && prefs.getSlot(id, 0) == null)
                    }
                }
            }
            .distinctBy { it.key }

        val anyWeatherFailed = AtomicBoolean(false)
        if (zones.isNotEmpty() && !isStopped) {
            val weather = WeatherRepository(applicationContext)
            val forceWeather = inputData.getBoolean("forceWeather", false)
            refreshPlacesParallel(zones, maxConcurrency = 4, isCancelled = { isStopped }) { place ->
                val result = runCatching { weather.refreshWithLiveStatus(place, force = forceWeather) }
                if (result.isFailure || result.getOrDefault(false) == false) {
                    anyWeatherFailed.set(true)
                }
            }
        }

        ids.forEach { if (!isStopped) WidgetRenderer.update(applicationContext, it) }

        if (!isStopped) {
            if (anyWeatherFailed.get()) {
                scheduleOnlineRetry(applicationContext)
            } else {
                WorkManager.getInstance(applicationContext).cancelUniqueWork("widget-weather-online")
            }
            // Quietly check GitHub at most once every 12h so MainActivity surfaces updates automatically.
            ReleaseUpdater.checkIfDue(applicationContext, minIntervalMs = 12 * 3_600_000L)
        }
        return Result.success()
    }

    companion object {
        /**
         * Refreshes multiple weather places concurrently with bounded parallelism so
         * multi-city widgets update 3-4x faster while respecting worker cancellation.
         */
        internal fun <T> refreshPlacesParallel(
            items: List<T>,
            maxConcurrency: Int = 4,
            isCancelled: () -> Boolean = { false },
            action: (T) -> Unit,
        ) {
            if (items.isEmpty() || isCancelled()) return
            val threads = maxConcurrency.coerceIn(1, items.size)
            if (threads == 1) {
                for (item in items) {
                    if (isCancelled()) break
                    action(item)
                }
                return
            }
            val pool = Executors.newFixedThreadPool(threads)
            val futures = mutableListOf<Future<*>>()
            try {
                for (item in items) {
                    futures.add(
                        pool.submit {
                            if (!isCancelled()) action(item)
                        },
                    )
                }
                for (future in futures) {
                    if (isCancelled()) {
                        futures.forEach { it.cancel(true) }
                        break
                    }
                    runCatching { future.get(30, TimeUnit.SECONDS) }
                }
            } finally {
                pool.shutdownNow()
            }
        }

        fun schedule(context: Context) {
            val app = context.applicationContext
            val ids = AppWidgetManager.getInstance(app)
                .getAppWidgetIds(ComponentName(app, Wide4x2Widget::class.java))
            if (ids.isEmpty()) {
                WorkManager.getInstance(app).cancelUniqueWork("widget-content")
                WorkManager.getInstance(app).cancelUniqueWork("widget-weather-online")
                return
            }
            // Use KEEP so frequent app opens or now() calls never reset the 15-minute periodic timer;
            // only UPDATE once when the app version changes to apply updated backoff/constraints.
            val state = app.getSharedPreferences("widget_worker_state", Context.MODE_PRIVATE)
            val scheduledVersion = state.getInt("scheduled_version", 0)
            val policy = if (scheduledVersion != BuildConfig.VERSION_CODE) {
                state.edit().putInt("scheduled_version", BuildConfig.VERSION_CODE).apply()
                ExistingPeriodicWorkPolicy.UPDATE
            } else {
                ExistingPeriodicWorkPolicy.KEEP
            }
            WorkManager.getInstance(app).enqueueUniquePeriodicWork(
                "widget-content",
                policy,
                PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                    .build(),
            )
        }

        private fun scheduleOnlineRetry(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "widget-weather-online",
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                    .build(),
            )
        }

        fun now(context: Context, forceWeather: Boolean = false) {
            schedule(context)
            WorkManager.getInstance(context).enqueueUniqueWork(
                "widget-refresh",
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                    .setInputData(workDataOf("forceAlbum" to true, "forceWeather" to forceWeather))
                    .build(),
            )
        }
    }
}
