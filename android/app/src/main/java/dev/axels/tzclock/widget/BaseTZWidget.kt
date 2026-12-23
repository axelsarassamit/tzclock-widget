package dev.axels.tzclock.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import dev.axels.tzclock.data.WidgetPrefs

/** Single 4x2 home-screen widget provider. */
class Wide4x2Widget : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        WidgetRefreshWorker.now(context, forceWeather = true)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val prefs = WidgetPrefs(context)
        for (id in appWidgetIds) {
            prefs.setKind(id, WidgetRenderer.KIND_WIDE_4X2)
            if (!prefs.isInitialized(id)) {
                val defaults = arrayOf(
                    "Europe/Stockholm",
                    "Asia/Qatar",
                    "Asia/Singapore",
                    "Australia/Brisbane",
                )
                for (i in 1..4) {
                    if (prefs.getSlot(id, i) == null) {
                        prefs.setSlot(id, i, defaults[i - 1])
                    }
                }
                prefs.markInitialized(id)
            }
        }
        WidgetRefreshWorker.now(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        WidgetRefreshWorker.now(context)
    }

    override fun onDisabled(context: Context) {
        androidx.work.WorkManager.getInstance(context).cancelUniqueWork("widget-content")
        androidx.work.WorkManager.getInstance(context).cancelUniqueWork("widget-refresh")
        androidx.work.WorkManager.getInstance(context).cancelUniqueWork("widget-weather-online")
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = WidgetPrefs(context)
        appWidgetIds.forEach { prefs.clear(it) }
    }
}
