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
data class WidgetPreviewConfig(val style: WidgetStyle, val options: WidgetOptions, val zones: List<String?>)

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

    fun createViews(context: Context, widgetId: Int, preview: WidgetPreviewConfig? = null): RemoteViews {
        val prefs = WidgetPrefs(context)
        val style = preview?.style ?: prefs.getStyle(widgetId)
        val options = preview?.options ?: prefs.options(widgetId)
        fun slot(index: Int): String? = if (preview == null) prefs.getSlot(widgetId,index) else preview.zones.getOrNull(index)
        val now = Instant.now()
        val mainZone = ZoneId.of((slot(0) ?: ZoneId.systemDefault().id))
        val repository = WeatherRepository(context)
        val weather = repository.cached(mainZone.id)
        val views = RemoteViews(context.packageName, R.layout.widget_wide_4x2)
        views.setInt(R.id.widgetRoot, "setBackgroundResource", style.bgRes)
        var cloudPhotoMissing = false
        if (style == WidgetStyle.PHOTO) {
            val cloudPhotos = if (options.googleAlbumUrl.isNotBlank()) SharedAlbumRepository(context).snapshot(options.googleAlbumUrl)?.photos?.map { it.url }.orEmpty() else emptyList()
            val photos = when {
                options.googleAlbumUrl.isNotBlank() -> cloudPhotos
                options.photos.isNotEmpty() -> options.photos
                else -> PhotoAlbums.bundled.first().second
            }
            val albumOptions = options.copy(photos=photos)
            val selected = albumOptions.photo(System.currentTimeMillis())
            val photo = selected?.let { PhotoBackground.bitmap(context,it,options.dim,options.blur) }
                ?: photos.firstNotNullOfOrNull { PhotoBackground.bitmap(context,it,options.dim,options.blur) }
                ?: if(options.googleAlbumUrl.isBlank()) PhotoBackground.bitmap(context,PhotoAlbums.bundled.first().second.first(),options.dim,options.blur) else null
            cloudPhotoMissing = options.googleAlbumUrl.isNotBlank() && photo == null
            if (photo != null) {
                views.setImageViewBitmap(R.id.photoBackground, photo)
                views.setInt(R.id.widgetRoot, "setBackgroundColor", android.graphics.Color.TRANSPARENT)
            }
        } else if (style == WidgetStyle.WEATHER && weather != null) {
            views.setImageViewBitmap(R.id.photoBackground, WeatherBackground.bitmap(context, weather))
            views.setInt(R.id.widgetRoot, "setBackgroundColor", android.graphics.Color.TRANSPARENT)
        }
        val weatherEnabled = options.weather || style == WidgetStyle.WEATHER
        views.setViewVisibility(R.id.weatherText, if (weatherEnabled) View.VISIBLE else View.GONE)
        views.setInt(R.id.weatherText, "setTextColor", style.textPrimary)
        val icon = weather?.let { when (FeatureRules.condition(it.code,it.day)) {
            "Sunny" -> "☀"; "Clear night" -> "☾"; "Rain" -> "🌧"; "Snow" -> "❄"
            "Thunderstorm" -> "⛈"; "Fog" -> "🌫"; "Partly cloudy" -> "⛅"; else -> "☁"
        } } ?: ""
        val badge = weather?.let { "$icon ${it.temperature(options.unit)}" } ?: "Weather unavailable"
        val city = slot(0)?.let { " · ${ZoneCatalog.shortLabel(it).uppercase()}" } ?: ""
        views.setTextViewText(R.id.weatherText,"· $badge$city")
        views.setInt(R.id.weatherText,"setTextColor",style.accent)
        views.setContentDescription(R.id.weatherText, "${ZoneCatalog.shortLabel(mainZone.id)}: " +
            (weather?.let { "${it.temperature(options.unit)}, ${FeatureRules.condition(it.code,it.day)}" } ?: "Weather unavailable"))
        if (cloudPhotoMissing) {
            views.setViewVisibility(R.id.weatherText,View.VISIBLE)
            views.setTextViewText(R.id.weatherText,"Google Photos: syncing")
            views.setContentDescription(R.id.weatherText,SharedAlbumRepository(context).status(options.googleAlbumUrl))
        }
        val datePattern = FeatureRules.datePattern(options.dateFormat, options.showDate)
        views.setCharSequence(R.id.mainDay, "setFormat12Hour", datePattern)
        views.setCharSequence(R.id.mainDay, "setFormat24Hour", datePattern)
        val clockPattern = if (options.use24Hour) "HH:mm" else "h:mm a"
        views.setCharSequence(R.id.mainTime, "setFormat12Hour", clockPattern)
        views.setCharSequence(R.id.mainTime, "setFormat24Hour", clockPattern)
        views.setString(R.id.mainTime, "setTimeZone", slot(0))
        views.setString(R.id.mainDay, "setTimeZone", slot(0))
        runCatching { views.setInt(R.id.mainTime, "setTextColor", style.accent) }
        runCatching { views.setInt(R.id.mainDay, "setTextColor", style.textMuted) }
        views.setInt(R.id.dividerMain, "setBackgroundColor", style.divider)
        val rowIds = intArrayOf(R.id.secRow1, R.id.secRow2, R.id.secRow3, R.id.secRow4)
        val labelIds = intArrayOf(R.id.sec1Label, R.id.sec2Label, R.id.sec3Label, R.id.sec4Label)
        val weatherIds = intArrayOf(R.id.sec1Weather, R.id.sec2Weather, R.id.sec3Weather, R.id.sec4Weather)
        val timeIds = intArrayOf(R.id.sec1Time, R.id.sec2Time, R.id.sec3Time, R.id.sec4Time)
        val dividers = intArrayOf(0, R.id.sec2Divider, R.id.sec3Divider, R.id.sec4Divider)
        for (index in 0..3) {
            val zone = slot(index + 1)
            if (zone.isNullOrBlank()) {
                views.setViewVisibility(rowIds[index], View.INVISIBLE)
            } else {
                views.setViewVisibility(rowIds[index], View.VISIBLE)
                val offset = FeatureRules.dayOffset(now, ZoneId.of(zone), mainZone)
                val suffix = if (offset == 0L) "" else if (offset > 0) " +$offset" else " $offset"
                views.setTextViewText(labelIds[index], ZoneCatalog.shortLabel(zone).uppercase() + suffix)
                val cityWeather = if (weatherEnabled) repository.cached(zone) else null
                val pattern = clockPattern
                views.setViewVisibility(weatherIds[index], if (weatherEnabled && cityWeather != null) View.VISIBLE else View.GONE)
                views.setTextViewText(weatherIds[index], cityWeather?.temperature(options.unit)?.removeSuffix(options.unit) ?: "")
                views.setInt(weatherIds[index], "setTextColor", style.accent)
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
        if (preview == null) views.setOnClickPendingIntent(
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
