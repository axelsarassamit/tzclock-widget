package dev.axels.tzclock.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Refresh the widget after reboot, package replacement or timezone change. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED -> WidgetRefreshWorker.now(context)
        }
    }
}
