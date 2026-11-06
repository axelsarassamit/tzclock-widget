package dev.axels.tzclock.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Receives the per-minute alarm and repaints every installed widget. */
class WidgetTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WidgetRenderer.ACTION_TICK) return
        WidgetRenderer.updateAll(context)
        WidgetAlarmScheduler.ensureScheduled(context)
    }
}
