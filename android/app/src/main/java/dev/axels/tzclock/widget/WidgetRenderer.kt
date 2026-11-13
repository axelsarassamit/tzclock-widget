package dev.axels.tzclock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import dev.axels.tzclock.R
import dev.axels.tzclock.data.*
import java.time.Instant
import java.time.ZoneId
import dev.axels.tzclock.data.ZoneCatalog

/** Exactly one 4x2 widget: native self-updating TextClocks, no alarms. */
object WidgetRenderer {
    const val KIND_WIDE_4X2 = "wide_4x2"
    const val EXTRA_KIND = "dev.axels.tzclock.EXTRA_KIND"
    private const val TAG = "TZClock"

    fun update(context: Context, widgetId: Int, kind: String = KIND_WIDE_4X2) {
        try {
            AppWidgetManager.getInstance(context).updateAppWidget(widgetId, createViews(context, widgetId))
        } catch (error: Exception) {
            Log.e(TAG, "Failed to update widget $widgetId", error)
        }
    }

    fun createViews(context: Context, widgetId: Int): RemoteViews {
        val prefs = WidgetPrefs(context)
        val style = prefs.getStyle(widgetId)
        val options = prefs.options(widgetId)
        val now = Instant.now()
        val mainZone = ZoneId.of(prefs.resolvedZoneOrNull(widgetId, 0)!!)
        val repository = WeatherRepository(context)
        val weather = repository.cached(mainZone.id)
        val views = RemoteViews(context.packageName, R.layout.widget_wide_4x2)
        views.setInt(R.id.widgetRoot, "setBackgroundResource", style.bgRes)
        if (style == WidgetStyle.PHOTO) {
            val albumOptions = if (options.photos.isEmpty()) options.copy(photos = PhotoAlbums.bundled.first().second) else options
            val photo = albumOptions.photo(System.currentTimeMillis())?.let { PhotoBackground.bitmap(context, it, options.dim, options.blur) }
                ?: PhotoBackground.bitmap(context, PhotoAlbums.bundled.first().second.first(), options.dim, options.blur)
            if (photo != null) {
                views.setImageViewBitmap(R.id.photoBackground, photo)
                views.setInt(R.id.widgetRoot, "setBackgroundColor", android.graphics.Color.TRANSPARENT)
            }
        } else if (style == WidgetStyle.WEATHER && weather != null) {
            views.setImageViewBitmap(R.id.photoBackground, WeatherBackground.bitmap(weather))
            views.setInt(R.id.widgetRoot, "setBackgroundColor", android.graphics.Color.TRANSPARENT)
        }
        val weatherEnabled = options.weather || style == WidgetStyle.WEATHER
        views.setViewVisibility(R.id.weatherText, if (weatherEnabled) View.VISIBLE else View.GONE)
        views.setInt(R.id.weatherText, "setTextColor", style.textPrimary)
        views.setTextViewText(R.id.weatherText, "${ZoneCatalog.shortLabel(mainZone.id)} · " +
            (weather?.let { "${it.temperature(options.unit)} · ${FeatureRules.condition(it.code, it.day)}" } ?: "Weather unavailable"))
        val datePattern = FeatureRules.datePattern(options.dateFormat, options.showDate)
        views.setCharSequence(R.id.mainDay, "setFormat12Hour", datePattern)
        views.setCharSequence(R.id.mainDay, "setFormat24Hour", datePattern)
        val clockPattern = if (options.use24Hour) "HH:mm" else "h:mm a"
        views.setCharSequence(R.id.mainTime, "setFormat12Hour", clockPattern)
        views.setCharSequence(R.id.mainTime, "setFormat24Hour", clockPattern)
        views.setString(R.id.mainTime, "setTimeZone", prefs.getSlot(widgetId, 0))
        views.setString(R.id.mainDay, "setTimeZone", prefs.getSlot(widgetId, 0))
        runCatching { views.setInt(R.id.mainTime, "setTextColor", style.accent) }
        runCatching { views.setInt(R.id.mainDay, "setTextColor", style.textMuted) }
        views.setInt(R.id.dividerMain, "setBackgroundColor", style.divider)
        val rowIds = intArrayOf(R.id.secRow1, R.id.secRow2, R.id.secRow3, R.id.secRow4)
        val labelIds = intArrayOf(R.id.sec1Label, R.id.sec2Label, R.id.sec3Label, R.id.sec4Label)
        val weatherIds = intArrayOf(R.id.sec1Weather, R.id.sec2Weather, R.id.sec3Weather, R.id.sec4Weather)
        val timeIds = intArrayOf(R.id.sec1Time, R.id.sec2Time, R.id.sec3Time, R.id.sec4Time)
        val dividers = intArrayOf(0, R.id.sec2Divider, R.id.sec3Divider, R.id.sec4Divider)
        for (index in 0..3) {
            val zone = prefs.getSlot(widgetId, index + 1)
            if (zone.isNullOrBlank()) {
                views.setViewVisibility(rowIds[index], View.INVISIBLE)
            } else {
                views.setViewVisibility(rowIds[index], View.VISIBLE)
                val offset = FeatureRules.dayOffset(now, ZoneId.of(zone), mainZone)
                val suffix = if (offset == 0L) "" else if (offset > 0) " +$offset" else " $offset"
                views.setTextViewText(labelIds[index], ZoneCatalog.shortLabel(zone).uppercase() + suffix)
                val cityWeather = if (weatherEnabled) repository.cached(zone) else null
                val pattern = clockPattern
                views.setViewVisibility(weatherIds[index], if (weatherEnabled) View.VISIBLE else View.GONE)
                views.setTextViewText(weatherIds[index], cityWeather?.temperature(options.unit) ?: "Unavailable")
                views.setInt(weatherIds[index], "setTextColor", style.textMuted)
                views.setCharSequence(timeIds[index], "setFormat12Hour", pattern)
                views.setCharSequence(timeIds[index], "setFormat24Hour", pattern)
                views.setString(timeIds[index], "setTimeZone", zone)
                runCatching { views.setInt(labelIds[index], "setTextColor", style.textMuted) }
                runCatching { views.setInt(timeIds[index], "setTextColor", style.textPrimary) }
            }
            if (index > 0) views.setInt(dividers[index], "setBackgroundColor", style.divider)
        }
        val config = Intent(context, WidgetConfigActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            action = Intent.ACTION_VIEW
            data = Uri.parse("tzclock://config/$widgetId")
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        views.setOnClickPendingIntent(
            R.id.widgetRoot, PendingIntent.getActivity(context, widgetId, config, flags)
        )
        return views
    }


    fun updateAll(context: Context) {
        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, Wide4x2Widget::class.java))
        ids.forEach { update(context, it) }
    }
}
