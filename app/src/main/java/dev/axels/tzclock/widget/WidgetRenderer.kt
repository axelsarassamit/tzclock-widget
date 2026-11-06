package dev.axels.tzclock.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import dev.axels.tzclock.R
import dev.axels.tzclock.data.WidgetPrefs
import dev.axels.tzclock.data.ZoneCatalog
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Renders the widget content. One widget = one main slot (index 0, phone's
 * zone by default) plus up to [maxSecondaries] user-picked zones.
 *
 * The adaptive Wide 4×2 widget declares targetCellHeight=4 in its
 * `appwidget-provider` metadata so it can show all six secondary rows by
 * default. On launchers that support manual resize the user can shrink it
 * back to 4×1 (one row) or 4×2 (three rows) for fewer zones; each hidden
 * row collapses so the layout stays visually clean.
 */
object WidgetRenderer {

    const val KIND_WIDE_4X2 = "wide_4x2"
    const val KIND_WIDE_4X1 = "wide_4x1"
    const val KIND_TALL_2X4 = "tall_2x4"

    const val EXTRA_KIND = "dev.axels.tzclock.EXTRA_KIND"
    const val ACTION_TICK = "dev.axels.tzclock.ACTION_TICK"

    private const val TAG = "TZClock"

    private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val LABEL_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE")

    data class RowSpec(
        val rowId: Int,
        val labelId: Int,
        val timeId: Int,
    )

    fun maxSecondaries(kind: String): Int = when (kind) {
        KIND_WIDE_4X1 -> 2
        KIND_WIDE_4X2 -> 4
        KIND_TALL_2X4 -> 3
        else -> 3
    }

    fun layoutFor(kind: String): Int = when (kind) {
        KIND_WIDE_4X1 -> R.layout.widget_wide_4x1
        KIND_TALL_2X4 -> R.layout.widget_tall_2x4
        else -> R.layout.widget_wide_4x2
    }

    /**
     * Always the same layout for the adaptive widget. MIUI's launcher caches the
     * inflated view and will not re-inflate on a layoutId change, so we keep one
     * layout and scale purely via cell visibility + runtime main-clock sizing.
     */
    fun chooseLayout(kind: String, filled: Int): Int = layoutFor(kind)

    private fun slotSpecs(kind: String): List<RowSpec> = when (kind) {
        KIND_WIDE_4X1 -> listOf(
            RowSpec(R.id.secRow1, R.id.sec1Label, R.id.sec1Time),
            RowSpec(R.id.secRow2, R.id.sec2Label, R.id.sec2Time),
        )
        KIND_TALL_2X4 -> listOf(
            RowSpec(R.id.secRow1, R.id.sec1Label, R.id.sec1Time),
            RowSpec(R.id.secRow2, R.id.sec2Label, R.id.sec2Time),
            RowSpec(R.id.secRow3, R.id.sec3Label, R.id.sec3Time),
        )
        else -> listOf(
            RowSpec(R.id.secRow1, R.id.sec1Label, R.id.sec1Time),
            RowSpec(R.id.secRow2, R.id.sec2Label, R.id.sec2Time),
            RowSpec(R.id.secRow3, R.id.sec3Label, R.id.sec3Time),
            RowSpec(R.id.secRow4, R.id.sec4Label, R.id.sec4Time),
        )
    }

    fun kindForProvider(cn: ComponentName?): String? = when (cn?.className) {
        Wide4x2Widget::class.java.name -> KIND_WIDE_4X2
        Wide4x1Widget::class.java.name -> KIND_WIDE_4X1
        Tall2x4Widget::class.java.name -> KIND_TALL_2X4
        else -> null
    }

    fun providerClass(kind: String): Class<out android.appwidget.AppWidgetProvider> =
        when (kind) {
            KIND_WIDE_4X1 -> Wide4x1Widget::class.java
            KIND_TALL_2X4 -> Tall2x4Widget::class.java
            else -> Wide4x2Widget::class.java
        }

    fun update(context: Context, appWidgetId: Int, kind: String) {
        try {
            val prefs = WidgetPrefs(context)
            val style = prefs.getStyle(appWidgetId)
            val filledCount = slotSpecs(kind).indices.count { i ->
                !prefs.getSlot(appWidgetId, i + 1).isNullOrBlank()
            }
            Log.i(TAG, "update id=$appWidgetId kind=$kind style=${style.id} filled=$filledCount")
            val views = RemoteViews(context.packageName, chooseLayout(kind, filledCount))

            // Surface for this style (background gradient + hairline stroke).
            views.setInt(R.id.widgetRoot, "setBackgroundResource", style.bgRes)

            // The 4x2 clocks are native TextClock views hosted by the launcher.
            // They update themselves every minute, even when this app is asleep.
            // A null time zone means follow the phone's current time zone.
            val pinnedMainZone = prefs.getSlot(appWidgetId, 0)
            if (kind == KIND_WIDE_4X2) {
                views.setString(R.id.mainTime, "setTimeZone", pinnedMainZone)
                views.setString(R.id.mainDay, "setTimeZone", pinnedMainZone)
            } else {
                // Preserve existing legacy widgets while only offering 4x2 to new installs.
                val mainZoneId = pinnedMainZone ?: ZoneId.systemDefault().id
                val mainNow = ZonedDateTime.now(safeZone(mainZoneId))
                views.setTextViewText(R.id.mainTime, mainNow.format(TIME_FMT))
                views.setTextViewText(R.id.mainDay, mainNow.format(LABEL_FMT).uppercase())
                views.setTextViewText(
                    R.id.mainCity,
                    if (pinnedMainZone == null) context.getString(R.string.widget_local)
                    else ZoneCatalog.shortLabel(mainZoneId)
                )
                views.setTextColor(R.id.mainCity, style.textPrimary)
            }
            views.setTextColor(R.id.mainTime, style.accent)
            views.setTextColor(R.id.mainDay, style.textMuted)

            // Divider hairline.
            runCatching { views.setInt(R.id.dividerMain, "setBackgroundColor", style.divider) }
            // Vertical column rules (cells 2..4).
            for (dv in intArrayOf(
                R.id.sec2Divider, R.id.sec3Divider, R.id.sec4Divider
            )) {
                runCatching { views.setInt(dv, "setBackgroundColor", style.divider) }
            }

            // Secondary slots — visibility handled at the row level.
            var visibleCount = 0
            val specs = slotSpecs(kind)
            for ((i, spec) in specs.withIndex()) {
                val slot = i + 1
                val zoneStr = prefs.getSlot(appWidgetId, slot)
                if (zoneStr.isNullOrBlank()) {
                    views.setViewVisibility(spec.rowId, View.GONE)
                    continue
                }
                views.setViewVisibility(spec.rowId, View.VISIBLE)
                views.setTextViewText(spec.labelId, ZoneCatalog.shortLabel(zoneStr).uppercase())
                if (kind == KIND_WIDE_4X2) {
                    views.setString(spec.timeId, "setTimeZone", zoneStr)
                } else {
                    val now = ZonedDateTime.now(safeZone(zoneStr))
                    views.setTextViewText(spec.timeId, now.format(TIME_FMT))
                }
                views.setTextColor(spec.labelId, style.textMuted)
                views.setTextColor(spec.timeId, style.textPrimary)
                visibleCount++
            }

            // Tap on widget body → open config for this instance.
            val cfgIntent = android.content.Intent(context, WidgetConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(EXTRA_KIND, kind)
                action = android.content.Intent.ACTION_VIEW
                data = android.net.Uri.parse("tzclock://config/$appWidgetId#$kind")
            }
            val flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                android.app.PendingIntent.FLAG_IMMUTABLE
            val pi = android.app.PendingIntent.getActivity(context, appWidgetId, cfgIntent, flags)
            views.setOnClickPendingIntent(R.id.widgetRoot, pi)

            val mgr = AppWidgetManager.getInstance(context)
            mgr.updateAppWidget(appWidgetId, views)
            Log.i(TAG, "updateAppWidget OK id=$appWidgetId visibleSec=$visibleCount")

            // Native TextClock views do not require alarms or background services.
        } catch (t: Throwable) {
            Log.e(TAG, "update FAILED id=$appWidgetId kind=$kind", t)
        }
    }

    fun updateAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        for (kind in listOf(KIND_WIDE_4X2, KIND_WIDE_4X1, KIND_TALL_2X4)) {
            val cls = providerClass(kind)
            val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
            for (id in ids) {
                update(context, id, kind)
            }
        }
    }

    private fun safeZone(id: String): ZoneId =
        try { ZoneId.of(id) } catch (_: Exception) { ZoneId.systemDefault() }
}
