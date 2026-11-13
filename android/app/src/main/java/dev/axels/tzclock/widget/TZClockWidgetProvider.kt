package dev.axels.tzclock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import dev.axels.tzclock.R
import dev.axels.tzclock.data.WeatherRepository
import dev.axels.tzclock.data.WidgetPreferencesStore
import dev.axels.tzclock.model.CityWeather
import dev.axels.tzclock.model.WidgetConfig
import dev.axels.tzclock.model.WidgetTheme
import dev.axels.tzclock.model.ZoneFormatter
import dev.axels.tzclock.ui.WidgetConfigActivity
import dev.axels.tzclock.worker.WidgetUpdateWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZoneId

class TZClockWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.schedulePeriodic(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (widgetId in appWidgetIds) {
                    updateSingleWidget(context, appWidgetManager, widgetId, fetchWeatherIfNeeded = true)
                }
                WidgetUpdateWorker.schedulePeriodic(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, TZClockWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    onUpdate(context, manager, ids)
                }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val store = WidgetPreferencesStore(context)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { store.deleteWidgetConfig(it) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val BUILTIN_DRAWABLES = listOf(
            R.drawable.album_yosemite,
            R.drawable.album_tokyo,
            R.drawable.album_aurora,
            R.drawable.album_fjords
        )

        suspend fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            widgetId: Int,
            fetchWeatherIfNeeded: Boolean = false
        ) {
            val store = WidgetPreferencesStore(context)
            val config = store.getWidgetConfig(widgetId)

            var weather: CityWeather? = null
            if (config.theme == WidgetTheme.WEATHER || config.showWeather) {
                val mainZone = config.mainZoneId ?: ZoneId.systemDefault().id
                if (fetchWeatherIfNeeded) {
                    val live = WeatherRepository.fetchLiveWeather(mainZone)
                    if (live != null) {
                        weather = live
                        store.saveCachedWeather(mainZone, live.tempC, live.conditionLabel, live.iconEmoji)
                    }
                }
                if (weather == null) {
                    val cached = store.getCachedWeather(mainZone)
                    if (cached != null) {
                        weather = CityWeather(
                            tempC = cached.first,
                            conditionLabel = cached.second,
                            iconEmoji = cached.third,
                            bgStartColor = config.theme.bgStartColor,
                            bgEndColor = config.theme.bgEndColor
                        )
                    }
                }
            }

            val views = buildRemoteViews(context, config, weather)
            appWidgetManager.updateAppWidget(widgetId, views)
        }

        private fun buildRemoteViews(
            context: Context,
            config: WidgetConfig,
            weather: CityWeather?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_tzclock_4x2)
            val theme = config.theme

            // Apply background gradient or photo wallpaper
            if (theme == WidgetTheme.PHOTO) {
                views.setViewVisibility(R.id.widget_bg_photo, View.VISIBLE)
                val photoBitmap = loadWidgetPhotoBitmap(context, config, theme.cornerRadiusDp)
                if (photoBitmap != null) {
                    views.setImageViewBitmap(R.id.widget_bg_photo, photoBitmap)
                } else {
                    views.setImageViewResource(
                        R.id.widget_bg_photo,
                        BUILTIN_DRAWABLES[config.photoIndex % BUILTIN_DRAWABLES.size]
                    )
                }
                val alpha = ((config.photoDimmingPercent.coerceIn(15, 80) / 100f) * 255).toInt()
                val overlayColor = Color.argb(alpha, 0, 0, 0)
                views.setImageViewBitmap(
                    R.id.widget_bg_tint,
                    renderRoundedGradientBitmap(overlayColor, overlayColor, Color.parseColor("#40FFFFFF"), theme.cornerRadiusDp)
                )
            } else {
                views.setViewVisibility(R.id.widget_bg_photo, View.GONE)
                val startCol = weather?.bgStartColor ?: theme.bgStartColor
                val endCol = weather?.bgEndColor ?: theme.bgEndColor
                views.setImageViewBitmap(
                    R.id.widget_bg_tint,
                    renderRoundedGradientBitmap(startCol, endCol, theme.borderColor, theme.cornerRadiusDp)
                )
            }

            // Configure primary TextClock
            val mainZone = config.mainZoneId ?: ZoneId.systemDefault().id
            views.setString(R.id.main_clock, "setTimeZone", mainZone)
            val mainPattern = if (config.use24Hour) "HH:mm" else "h:mm a"
            views.setCharSequence(R.id.main_clock, "setFormat24Hour", mainPattern)
            views.setCharSequence(R.id.main_clock, "setFormat12Hour", mainPattern)
            views.setTextColor(R.id.main_clock, theme.accentColor)

            // Main subtitle: Day, Date, optional Weather Temp, optional City name
            val dateText = ZoneFormatter.formatDateHeader(config.mainZoneId, config.dateFormat, config.showDate)
            val parts = mutableListOf(dateText)
            if (weather != null && (theme == WidgetTheme.WEATHER || config.showWeather)) {
                parts.add("${weather.iconEmoji} ${weather.formattedTemp(config.tempUnit)}")
            }
            if (!config.mainZoneId.isNullOrBlank()) {
                parts.add(ZoneFormatter.shortCityLabel(config.mainZoneId))
            }
            views.setTextViewText(R.id.main_subtitle, parts.joinToString(" · "))
            views.setTextColor(R.id.main_subtitle, theme.textMutedColor)

            // Dividers tint
            val dividerIds = listOf(R.id.main_divider, R.id.div_1_2, R.id.div_2_3, R.id.div_3_4)
            dividerIds.forEach { divId ->
                views.setInt(divId, "setBackgroundColor", theme.dividerColor)
            }

            // Secondary 4 slots
            val slotMeta = listOf(
                Triple(R.id.slot_1_container, R.id.slot_1_label, R.id.slot_1_clock),
                Triple(R.id.slot_2_container, R.id.slot_2_label, R.id.slot_2_clock),
                Triple(R.id.slot_3_container, R.id.slot_3_label, R.id.slot_3_clock),
                Triple(R.id.slot_4_container, R.id.slot_4_label, R.id.slot_4_clock)
            )
            val secPattern = if (config.use24Hour) "HH:mm" else "h:mm a"

            slotMeta.forEachIndexed { idx, (containerId, labelId, clockId) ->
                val zone = config.secondaryZones.getOrNull(idx)
                if (zone.isNullOrBlank()) {
                    views.setViewVisibility(containerId, View.INVISIBLE)
                } else {
                    views.setViewVisibility(containerId, View.VISIBLE)
                    views.setTextViewText(labelId, ZoneFormatter.shortCityLabel(zone))
                    views.setTextColor(labelId, theme.textMutedColor)
                    views.setString(clockId, "setTimeZone", zone)
                    views.setCharSequence(clockId, "setFormat24Hour", secPattern)
                    views.setCharSequence(clockId, "setFormat12Hour", secPattern)
                    views.setTextColor(clockId, theme.textPrimaryColor)
                }
            }

            // Tap anywhere on widget to open WidgetConfigActivity for this widgetId
            val clickIntent = Intent(context, WidgetConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, config.widgetId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                config.widgetId,
                clickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            return views
        }

        private fun loadWidgetPhotoBitmap(
            context: Context,
            config: WidgetConfig,
            cornerDp: Float
        ): Bitmap? {
            val rawBitmap = if (config.photoUris.isNotEmpty()) {
                val uriStr = config.photoUris[config.photoIndex % config.photoUris.size]
                try {
                    context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                } catch (_: Exception) {
                    null
                }
            } else {
                val drawableRes = BUILTIN_DRAWABLES[config.photoIndex % BUILTIN_DRAWABLES.size]
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeResource(context.resources, drawableRes, opts)
            } ?: return null

            return cropCenterRoundedBitmap(rawBitmap, cornerDp)
        }

        private fun cropCenterRoundedBitmap(source: Bitmap, cornerDp: Float): Bitmap {
            val targetW = 800
            val targetH = 400
            val radius = cornerDp * 2.2f
            val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)

            val srcRatio = source.width.toFloat() / source.height.toFloat().coerceAtLeast(1f)
            val dstRatio = targetW.toFloat() / targetH.toFloat()
            val scale = if (srcRatio > dstRatio) {
                targetH.toFloat() / source.height.toFloat()
            } else {
                targetW.toFloat() / source.width.toFloat()
            }
            val scaledW = source.width * scale
            val scaledH = source.height * scale
            val dx = (targetW - scaledW) / 2f
            val dy = (targetH - scaledH) / 2f

            val clipPath = android.graphics.Path().apply {
                addRoundRect(RectF(0f, 0f, targetW.toFloat(), targetH.toFloat()), radius, radius, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            val dstRect = RectF(dx, dy, dx + scaledW, dy + scaledH)
            canvas.drawBitmap(source, null, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            return output
        }

        private fun renderRoundedGradientBitmap(
            startColor: Int,
            endColor: Int,
            borderColor: Int,
            cornerDp: Float
        ): Bitmap {
            val width = 800
            val height = 400
            val radius = cornerDp * 2.2f
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val rect = RectF(1f, 1f, width - 1f, height - 1f)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    startColor, endColor, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, radius, radius, fillPaint)

            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = borderColor
            }
            canvas.drawRoundRect(rect, radius, radius, strokePaint)

            return bitmap
        }
    }
}
