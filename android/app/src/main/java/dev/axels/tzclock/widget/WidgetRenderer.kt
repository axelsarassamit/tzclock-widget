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

/** Preview snapshot for companion screens, optionally overriding the solar sky phase. */
data class WidgetPreviewConfig(
    val style: WidgetStyle,
    val options: WidgetOptions,
    val zones: List<String?>,
    val heightDp: Int = 190,
    val skyPhaseOverride: SkyPhase? = null,
)

/** Exactly one 4x2 widget: native self-updating TextClocks, no alarms. */
object WidgetRenderer {
    const val KIND_WIDE_4X2 = "wide_4x2"
    const val EXTRA_KIND = "dev.axels.tzclock.EXTRA_KIND"
    private const val TAG = "TZClock"

    fun widgetHeight(context: Context, id: Int): Int = runCatching {
        AppWidgetManager.getInstance(context)
            .getAppWidgetOptions(id)
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180)
            .takeIf { it > 0 } ?: 180
    }.getOrDefault(180)

    fun resolveSkyPhase(
        context: Context,
        place: WeatherPlace,
        weather: Weather?,
        nowMillis: Long = System.currentTimeMillis(),
        override: SkyPhase? = null,
    ): SkyPhase? {
        if (override != null) return override
        val coords = WeatherCities.resolveCoordinates(context, place)
        if (coords != null) return SolarDaylight.phase(coords.first, coords.second, nowMillis)
        return weather?.let { if (it.day) SkyPhase.DAY else SkyPhase.NIGHT }
    }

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
        fun slot(index: Int): String? =
            if (preview == null) prefs.getSlot(widgetId, index) else preview.zones.getOrNull(index)

        val now = Instant.now()
        val nowMillis = now.toEpochMilli()
        val mainZone = ZoneId.of(slot(0) ?: ZoneId.systemDefault().id)
        val repository = WeatherRepository(context)
        val mainPlace = LocationWeather.mainPlace(context, mainZone.id, slot(0) == null)
        val weather = repository.cached(mainPlace.key)
        val skyPhase = resolveSkyPhase(context, mainPlace, weather, nowMillis, preview?.skyPhaseOverride)

        val compact = (preview?.heightDp ?: widgetHeight(context, widgetId)) < 150
        val layout = ClockLayouts.resource(options.mainClockFont, options.mainClockSize, compact)
        // An explicit root identity makes RemoteViews reject stale-layout reapplication.
        // Some launchers otherwise reuse TextClocks and retain their old XML-only typeface.
        val views = if (android.os.Build.VERSION.SDK_INT >= 31) {
            RemoteViews(context.packageName, layout, R.id.widget_remote_root_v172)
        } else {
            RemoteViews(context.packageName, layout)
        }

        views.setInt(R.id.widgetRoot, "setBackgroundResource", style.bgRes)
        val weatherEnabled = options.weather || style == WidgetStyle.WEATHER
        val weatherView = R.id.weatherText
        val dateView = R.id.mainDay
        views.setViewVisibility(R.id.photoBackground, View.GONE)

        var cloudPhotoMissing = false
        var activeAccent = style.accent
        var activeMuted = style.textMuted

        if (style == WidgetStyle.PHOTO) {
            val cloudPhotos = if (options.googleAlbumUrl.isNotBlank()) {
                SharedAlbumRepository(context).snapshot(options.googleAlbumUrl)?.photos?.map { it.url }.orEmpty()
            } else {
                emptyList()
            }
            val photos = when {
                options.googleAlbumUrl.isNotBlank() -> cloudPhotos
                options.photos.isNotEmpty() -> options.photos
                else -> PhotoAlbums.bundled.first().second
            }
            val albumOptions = options.copy(photos = photos)
            val selected = albumOptions.photo(nowMillis)
            val photo = selected?.let { PhotoBackground.bitmap(context, it, options.dim, options.blur) }
                ?: photos.firstNotNullOfOrNull { PhotoBackground.bitmap(context, it, options.dim, options.blur) }
                ?: if (options.googleAlbumUrl.isBlank()) {
                    PhotoBackground.bitmap(context, PhotoAlbums.bundled.first().second.first(), options.dim, options.blur)
                } else {
                    null
                }
            cloudPhotoMissing = options.googleAlbumUrl.isNotBlank() && photo == null
            if (photo != null) {
                views.setViewVisibility(R.id.photoBackground, View.VISIBLE)
                views.setImageViewBitmap(R.id.photoBackground, photo)
                views.setInt(R.id.widgetRoot, "setBackgroundColor", android.graphics.Color.TRANSPARENT)
            }
        } else if (style == WidgetStyle.WEATHER) {
            val sceneRes = when {
                weather != null -> WeatherBackground.animatedResource(
                    weather,
                    skyPhase ?: if (weather.day) SkyPhase.DAY else SkyPhase.NIGHT,
                )
                skyPhase != null -> WeatherBackground.skyResource(skyPhase)
                else -> null
            }
            if (sceneRes != null) {
                views.setViewVisibility(R.id.photoBackground, View.VISIBLE)
                views.setImageViewResource(R.id.photoBackground, sceneRes)
                views.setInt(R.id.widgetRoot, "setBackgroundColor", android.graphics.Color.TRANSPARENT)
                if (skyPhase != null) {
                    activeAccent = WeatherBackground.accentColor(skyPhase, weather)
                    activeMuted = WeatherBackground.mutedColor(skyPhase)
                }
            }
        }

        val datePattern = FeatureRules.datePattern(options.dateFormat, options.showDate)
        views.setViewVisibility(dateView, if (datePattern.isBlank()) View.GONE else View.VISIBLE)
        views.setCharSequence(dateView, "setFormat12Hour", datePattern)
        views.setCharSequence(dateView, "setFormat24Hour", datePattern)

        val effectiveDay = skyPhase?.isDaylight ?: weather?.day ?: true
        views.setViewVisibility(
            weatherView,
            if (weatherEnabled && ClockAppearance.weather(options.mainWeatherDisplay) != "hidden") View.VISIBLE else View.GONE,
        )
        val icon = weather?.let {
            when (FeatureRules.condition(it.code, effectiveDay)) {
                "Sunny" -> "☀"
                "Clear night" -> "☾"
                "Rain" -> "🌧"
                "Snow" -> "❄"
                "Thunderstorm" -> "⛈"
                "Fog" -> "🌫"
                "Partly cloudy" -> if (effectiveDay) "⛅" else "☁"
                else -> "☁"
            }
        } ?: ""
        val conditionLabel = weather?.let {
            if (it.conditionLabel != null) it.conditionLabel else WeatherConditions.label(it.code, effectiveDay)
        }
        val badge = ClockAppearance.badge(options.mainWeatherDisplay, icon, weather?.temperature(options.unit), conditionLabel)
        val prefix = if (datePattern.isNotBlank() && badge.isNotBlank()) "· " else ""
        views.setTextViewText(weatherView, "$prefix$badge")
        views.setInt(weatherView, "setTextColor", activeAccent)
        views.setContentDescription(
            weatherView,
            "${mainPlace.label}: " + (weather?.let { "${it.temperature(options.unit)}, $conditionLabel" } ?: "Weather unavailable"),
        )

        if (cloudPhotoMissing) {
            views.setViewVisibility(weatherView, View.VISIBLE)
            views.setTextViewText(weatherView, "Google Photos: syncing")
            views.setContentDescription(weatherView, SharedAlbumRepository(context).status(options.googleAlbumUrl))
        }

        val clockPattern = if (options.use24Hour) "HH:mm" else "h:mm a"
        views.setCharSequence(R.id.mainTime, "setFormat12Hour", clockPattern)
        views.setCharSequence(R.id.mainTime, "setFormat24Hour", clockPattern)
        views.setString(R.id.mainTime, "setTimeZone", slot(0))
        views.setString(dateView, "setTimeZone", slot(0))
        runCatching { views.setInt(R.id.mainTime, "setTextColor", activeAccent) }
        runCatching { views.setInt(dateView, "setTextColor", activeMuted) }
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
                views.setViewVisibility(weatherIds[index], if (weatherEnabled && cityWeather != null) View.VISIBLE else View.GONE)
                views.setTextViewText(weatherIds[index], cityWeather?.temperature(options.unit)?.removeSuffix(options.unit) ?: "")
                views.setInt(weatherIds[index], "setTextColor", activeAccent)
                views.setCharSequence(timeIds[index], "setFormat12Hour", clockPattern)
                views.setCharSequence(timeIds[index], "setFormat24Hour", clockPattern)
                views.setString(timeIds[index], "setTimeZone", zone)
                runCatching { views.setInt(labelIds[index], "setTextColor", activeMuted) }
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
        if (preview == null) {
            views.setOnClickPendingIntent(
                R.id.widgetRoot,
                PendingIntent.getActivity(context, widgetId, config, flags),
            )
        }
        return views
    }

    fun updateAll(context: Context) {
        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, Wide4x2Widget::class.java))
        ids.forEach { update(context, it) }
    }
}
