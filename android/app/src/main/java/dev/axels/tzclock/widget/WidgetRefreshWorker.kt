package dev.axels.tzclock.widget

import android.content.Context
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.work.*
import dev.axels.tzclock.data.*
import java.util.concurrent.TimeUnit

class WidgetRefreshWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val prefs = WidgetPrefs(applicationContext)
        val ids = AppWidgetManager.getInstance(applicationContext).getAppWidgetIds(ComponentName(applicationContext, Wide4x2Widget::class.java))
        // Apply saved choices immediately, even when weather requests are slow or offline.
        ids.forEach { if (!isStopped) WidgetRenderer.update(applicationContext, it) }
        val albums=SharedAlbumRepository(applicationContext)
        for(id in ids) {
            if(isStopped) return Result.success()
            val options=prefs.options(id)
            if(options.googleAlbumUrl.isNotBlank() && prefs.getStyle(id)==WidgetStyle.PHOTO) {
                albums.refresh(options.googleAlbumUrl,options,force=inputData.getBoolean("forceAlbum",false))
                WidgetRenderer.update(applicationContext,id)
            }
        }
        val zones = ids.filter { prefs.options(it).weather || prefs.getStyle(it) == WidgetStyle.WEATHER }
            .flatMap { id -> (0..4).mapNotNull { slot -> prefs.resolvedZoneOrNull(id,slot)?.let { zone -> LocationWeather.mainPlace(applicationContext,zone,slot==0 && prefs.getSlot(id,0)==null) } } }.distinctBy {it.key}
        val weather = WeatherRepository(applicationContext)
        for (zone in zones) {
            if (isStopped) return Result.success()
            runCatching { weather.refresh(zone,force=inputData.getBoolean("forceWeather",false)) }
        }
        ids.forEach { if (!isStopped) WidgetRenderer.update(applicationContext, it) }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, Wide4x2Widget::class.java))
            if (ids.isEmpty()) {
                WorkManager.getInstance(context).cancelUniqueWork("widget-content")
                return
            }
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("widget-content", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES).build())
        }
        fun now(context: Context,forceWeather: Boolean=false) {
            schedule(context)
            WorkManager.getInstance(context).enqueueUniqueWork("widget-refresh", ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<WidgetRefreshWorker>().setInputData(workDataOf("forceAlbum" to true,"forceWeather" to forceWeather)).build())
        }
    }
}
