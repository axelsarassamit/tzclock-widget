package dev.axels.tzclock.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Re-arm the minute alarm after reboot so widgets keep ticking. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        WidgetAlarmScheduler.ensureScheduled(context)
        WidgetRenderer.updateAll(context)
    }
}
