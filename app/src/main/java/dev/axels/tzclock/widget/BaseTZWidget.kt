package dev.axels.tzclock.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import dev.axels.tzclock.data.WidgetPrefs

/**
 * Shared behaviour for all three widget sizes. Each concrete provider just
 * declares its [kind]; onUpdate / onDeleted / options-changed all delegate to
 * [WidgetRenderer].
 */
abstract class BaseTZWidget(private val kind: String) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = WidgetPrefs(context)
        appWidgetIds.forEach { id ->
            prefs.setKind(id, kind)
            seedDefaultsIfEmpty(prefs, id, kind)
            WidgetRenderer.update(context, id, kind)
        }
    }

    private fun seedDefaultsIfEmpty(prefs: WidgetPrefs, appWidgetId: Int, kind: String) {
        if (prefs.isInitialized(appWidgetId)) return
        val max = WidgetRenderer.maxSecondaries(kind)
        val anySet = (1..max).any { prefs.getSlot(appWidgetId, it) != null }
        if (!anySet) {
            prefs.setSlot(appWidgetId, 1, "Asia/Singapore")
            if (max >= 2) prefs.setSlot(appWidgetId, 2, "Europe/London")
            if (max >= 3) prefs.setSlot(appWidgetId, 3, "America/New_York")
            if (max >= 4) prefs.setSlot(appWidgetId, 4, "Europe/Stockholm")
        }
        prefs.markInitialized(appWidgetId)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        WidgetRenderer.update(context, appWidgetId, kind)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = WidgetPrefs(context)
        appWidgetIds.forEach { prefs.clear(it) }
    }

    override fun onEnabled(context: Context) {
        // TextClock updates itself while the launcher is displaying the widget.
    }

    /**
     * Resolve the [kind] for any widget id via AppWidgetManager. Useful when
     * an external caller (e.g. config activity) didn't receive the kind in
     * the intent extras.
     */
    fun resolveKind(context: Context, appWidgetId: Int): String? {
        val mgr = AppWidgetManager.getInstance(context)
        val cn = mgr.getAppWidgetInfo(appWidgetId)?.provider ?: return null
        return WidgetRenderer.kindForProvider(cn)
    }

    companion object {
        /** Convenience for external code (config activity) that wants to
         *  redraw one widget only. */
        fun requestUpdate(context: Context, appWidgetId: Int, kind: String) {
            WidgetRenderer.update(context, appWidgetId, kind)
        }
    }
}

class Wide4x2Widget : BaseTZWidget(WidgetRenderer.KIND_WIDE_4X2)

class Wide4x1Widget : BaseTZWidget(WidgetRenderer.KIND_WIDE_4X1)

class Tall2x4Widget : BaseTZWidget(WidgetRenderer.KIND_TALL_2X4)
