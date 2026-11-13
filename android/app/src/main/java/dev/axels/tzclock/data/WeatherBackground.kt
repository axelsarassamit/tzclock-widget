package dev.axels.tzclock.data

import android.content.Context
import android.graphics.*
import dev.axels.tzclock.R

/** Artwork captured from the supplied WeatherScene component, not redrawn approximations. */
object WeatherBackground {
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
    fun bitmap(context: Context, weather: Weather): Bitmap {
        val source = BitmapFactory.decodeResource(context.resources, resource(weather))
        val result = Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.clipPath(Path().apply { addRoundRect(RectF(0f,0f,640f,320f),40f,40f,Path.Direction.CW) })
        canvas.drawBitmap(source,null,RectF(0f,0f,640f,320f),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        source.recycle()
        return result
    }
}
