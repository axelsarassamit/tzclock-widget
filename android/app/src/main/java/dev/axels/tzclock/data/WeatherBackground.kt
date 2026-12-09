package dev.axels.tzclock.data

import android.content.Context
import android.graphics.*
import dev.axels.tzclock.R

/**
 * Pure native animated vector scenes combining live weather conditions with
 * real-time astronomical sky phases (Dawn, Daylight, Dusk, Night).
 */
object WeatherBackground {

    /** Legacy static fallback drawable for bitmap rendering and compatibility checks. */
    fun resource(weather: Weather): Int = when (FeatureRules.condition(weather.code, weather.day)) {
        "Sunny" -> R.drawable.weather_clear_day
        "Clear night" -> R.drawable.weather_clear_night
        "Partly cloudy" -> R.drawable.weather_partly_cloudy
        "Cloudy" -> R.drawable.weather_cloudy
        "Fog" -> R.drawable.weather_fog
        "Rain" -> R.drawable.weather_rain
        "Snow" -> R.drawable.weather_snow
        "Thunderstorm" -> R.drawable.weather_thunderstorm
        else -> R.drawable.weather_cloudy
    }

    /**
     * Pure solar-sky animated vector scene used when weather observations are unavailable
     * so the Live Weather theme still reflects real-time astronomical Dawn/Day/Dusk/Night
     * without fabricating weather conditions.
     */
    fun skyResource(phase: SkyPhase): Int = when (phase) {
        SkyPhase.DAWN -> R.drawable.weather_clear_dawn_live
        SkyPhase.DAY -> R.drawable.weather_clear_day_live
        SkyPhase.DUSK -> R.drawable.weather_clear_dusk_live
        SkyPhase.NIGHT -> R.drawable.weather_clear_night_live
    }

    /**
     * Selects the continuous AnimatedVectorDrawable matching both the weather condition
     * and the current real-time solar sky phase.
     */
    fun animatedResource(
        weather: Weather,
        phase: SkyPhase = if (weather.day) SkyPhase.DAY else SkyPhase.NIGHT,
    ): Int {
        val condition = FeatureRules.condition(weather.code, phase.isDaylight)
        return when (condition) {
            "Sunny", "Clear night" -> skyResource(phase)
            "Partly cloudy" -> when (phase) {
                SkyPhase.DAWN -> R.drawable.weather_partly_cloudy_dawn_live
                SkyPhase.DAY -> R.drawable.weather_partly_cloudy_live
                SkyPhase.DUSK -> R.drawable.weather_partly_cloudy_dusk_live
                SkyPhase.NIGHT -> R.drawable.weather_partly_cloudy_night_live
            }
            "Cloudy" -> when (phase) {
                SkyPhase.DAWN, SkyPhase.DUSK -> R.drawable.weather_cloudy_twilight_live
                SkyPhase.NIGHT -> R.drawable.weather_cloudy_night_live
                SkyPhase.DAY -> R.drawable.weather_cloudy_live
            }
            "Fog" -> when (phase) {
                SkyPhase.DAWN, SkyPhase.DUSK -> R.drawable.weather_fog_twilight_live
                SkyPhase.NIGHT -> R.drawable.weather_fog_night_live
                SkyPhase.DAY -> R.drawable.weather_fog_live
            }
            "Rain" -> when (phase) {
                SkyPhase.DAWN, SkyPhase.DUSK -> R.drawable.weather_rain_twilight_live
                SkyPhase.NIGHT -> R.drawable.weather_rain_night_live
                SkyPhase.DAY -> R.drawable.weather_rain_live
            }
            "Snow" -> when (phase) {
                SkyPhase.NIGHT -> R.drawable.weather_snow_night_live
                else -> R.drawable.weather_snow_live
            }
            "Thunderstorm" -> when (phase) {
                SkyPhase.DAY -> R.drawable.weather_thunderstorm_day_live
                else -> R.drawable.weather_thunderstorm_live
            }
            else -> when (phase) {
                SkyPhase.DAWN, SkyPhase.DUSK -> R.drawable.weather_cloudy_twilight_live
                SkyPhase.NIGHT -> R.drawable.weather_cloudy_night_live
                SkyPhase.DAY -> R.drawable.weather_cloudy_live
            }
        }
    }

    /**
     * Harmonious accent tint for Live Weather typography matched to the current sky phase
     * and weather condition while preserving high contrast against the scene scrim.
     */
    fun accentColor(phase: SkyPhase, weather: Weather?): Int {
        val condition = weather?.let { FeatureRules.condition(it.code, phase.isDaylight) }
        return when {
            condition == "Thunderstorm" -> 0xFFFDE68A.toInt()
            condition == "Snow" -> 0xFFE0F2FE.toInt()
            phase == SkyPhase.DAWN -> 0xFFFFE4B5.toInt()
            phase == SkyPhase.DUSK -> 0xFFFFD8A8.toInt()
            phase == SkyPhase.DAY -> 0xFFFFF0A8.toInt()
            else -> 0xFFFFD166.toInt()
        }
    }

    /** Muted caption/label tint tuned for sky phase legibility. */
    fun mutedColor(phase: SkyPhase): Int = when (phase) {
        SkyPhase.DAWN -> 0xFFF2D7CE.toInt()
        SkyPhase.DUSK -> 0xFFF3CFC8.toInt()
        SkyPhase.DAY -> 0xFFDCECFB.toInt()
        SkyPhase.NIGHT -> 0xFFA2C2E8.toInt()
    }

    fun bitmap(context: Context, weather: Weather): Bitmap {
        val source = BitmapFactory.decodeResource(context.resources, resource(weather))
        val result = Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, 640f, 320f), 40f, 40f, Path.Direction.CW) })
        canvas.drawBitmap(source, null, RectF(0f, 0f, 640f, 320f), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        source.recycle()
        return result
    }
}
