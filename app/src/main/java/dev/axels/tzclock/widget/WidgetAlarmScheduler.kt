package dev.axels.tzclock.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * Schedules a repeating minute-aligned alarm that fires [WidgetTickReceiver].
 * We use ELAPSED_REALTIME (inexact) so the widget wakes even on doze, but
 * does not need to be pinned to the exact second.
 */
object WidgetAlarmScheduler {

    private const val REQ_CODE = 8811

    fun ensureScheduled(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = tickIntent(context)
        // Cancel first so we don't stack duplicates.
        runCatching { am.cancel(pi) }
        val msToNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
        val triggerAt = SystemClock.elapsedRealtime() + msToNextMinute
        runCatching {
            am.setRepeating(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAt,
                60_000L,
                pi
            )
        }
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        runCatching { am.cancel(tickIntent(context)) }
    }

    private fun tickIntent(context: Context): PendingIntent {
        val intent = Intent(context, WidgetTickReceiver::class.java).apply {
            action = WidgetRenderer.ACTION_TICK
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
