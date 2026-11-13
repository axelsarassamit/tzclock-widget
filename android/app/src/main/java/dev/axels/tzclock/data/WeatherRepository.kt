package dev.axels.tzclock.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

data class Weather(val celsius: Double, val code: Int, val day: Boolean, val fetched: Long) {

    fun temperature(unit: String) = "${(if (unit == "F") celsius * 9 / 5 + 32 else celsius).roundToInt()}°$unit"
}
class WeatherRepository(private val context: Context) {
    private val cache = context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE)

    fun cached(zone: String): Weather? = runCatching {
        val json = JSONObject(cache.getString(zone, null) ?: return null)
        Weather(json.getDouble("temp"), json.getInt("code"), json.getBoolean("day"), json.getLong("fetched"))
            .takeIf { System.currentTimeMillis() - it.fetched in 0..7_200_000 }
    }.getOrNull()

    fun refresh(zone: String,force: Boolean=false) = refresh(WeatherPlace(zone,zone),force)
    fun refresh(place: WeatherPlace,force: Boolean=false) {
        if(!force && cached(place.key)?.let {System.currentTimeMillis()-it.fetched<900_000}==true) return
        val coordinates=if(place.latitude!=null && place.longitude!=null) place.latitude to place.longitude else {
            val cities=JSONObject(context.assets.open("weather-cities.json").bufferedReader().use {it.readText()})
            val city=cities.optJSONArray(place.key) ?: return
            city.getDouble(0) to city.getDouble(1)
        }
        require(coordinates.first.isFinite() && coordinates.second.isFinite() && coordinates.first in -90.0..90.0 && coordinates.second in -180.0..180.0)
        val url="https://api.open-meteo.com/v1/forecast?latitude=${coordinates.first}&longitude=${coordinates.second}&current=temperature_2m,weather_code,is_day"
        val current=getJson(url).getJSONObject("current")
        val temp=current.getDouble("temperature_2m");require(temp.isFinite() && temp in -100.0..70.0)
        cache.edit().putString(place.key,JSONObject().put("temp",temp).put("code",current.getInt("weather_code")).put("day",current.getInt("is_day")==1).put("fetched",System.currentTimeMillis()).toString()).apply()
    }

    companion object {
        fun getJson(url: String): JSONObject {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000; connection.readTimeout = 10_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "TZClock-Android")
            try {
                check(connection.responseCode == 200) { "HTTP ${connection.responseCode}" }
                return connection.inputStream.bufferedReader().use { reader ->
                    val text = reader.readText()
                    require(text.length < 2_000_000)
                    JSONObject(text)
                }
            } finally { connection.disconnect() }
        }
    }
}
