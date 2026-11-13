package dev.axels.tzclock.data

import android.graphics.Color
import dev.axels.tzclock.model.CityWeather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.ZoneId

object WeatherRepository {

    private val knownCoords = mapOf(
        "Europe/Stockholm" to (59.3293 to 18.0686),
        "Asia/Qatar" to (25.2854 to 51.5310),
        "Asia/Singapore" to (1.3521 to 103.8198),
        "Australia/Brisbane" to (-27.4705 to 153.0260),
        "Asia/Bangkok" to (13.7563 to 100.5018),
        "Asia/Tokyo" to (35.6762 to 139.6503),
        "Asia/Seoul" to (37.5665 to 126.9780),
        "Asia/Dubai" to (25.2048 to 55.2708),
        "Europe/London" to (51.5074 to -0.1278),
        "Europe/Paris" to (48.8566 to 2.3522),
        "Europe/Berlin" to (52.5200 to 13.4050),
        "America/New_York" to (40.7128 to -74.0060),
        "America/Chicago" to (41.8781 to -87.6298),
        "America/Los_Angeles" to (34.0522 to -118.2437),
        "Australia/Sydney" to (-33.8688 to 151.2093),
        "UTC" to (51.4769 to 0.0)
    )

    suspend fun fetchLiveWeather(zoneId: String?): CityWeather? = withContext(Dispatchers.IO) {
        val effectiveZone = zoneId?.takeIf { it.isNotBlank() } ?: ZoneId.systemDefault().id
        val coords = knownCoords[effectiveZone] ?: geocodeZone(effectiveZone) ?: return@withContext null

        val endpoint =
            "https://api.open-meteo.com/v1/forecast?latitude=${coords.first}&longitude=${coords.second}&current=temperature_2m,is_day,weather_code"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
        }

        try {
            if (conn.responseCode != 200) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val current = JSONObject(body).optJSONObject("current") ?: return@withContext null
            val tempC = Math.round(current.optDouble("temperature_2m", 20.0)).toInt()
            val code = current.optInt("weather_code", 0)
            val isNight = current.optInt("is_day", 1) == 0

            mapWeatherCode(tempC, code, isNight)
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun geocodeZone(zoneId: String): Pair<Double, Double>? {
        val city = zoneId.substringAfterLast('/').replace('_', ' ')
        if (city.isBlank() || city == "UTC") return knownCoords["UTC"]
        val encoded = URLEncoder.encode(city, "UTF-8")
        val endpoint = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&format=json"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
        }
        return try {
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val results = JSONObject(body).optJSONArray("results") ?: return null
            if (results.length() == 0) return null
            val first = results.getJSONObject(0)
            first.getDouble("latitude") to first.getDouble("longitude")
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    fun mapWeatherCode(tempC: Int, code: Int, isNight: Boolean): CityWeather {
        return when {
            code == 0 && !isNight -> CityWeather(
                tempC = tempC,
                conditionLabel = "Sunny",
                iconEmoji = "☀️",
                bgStartColor = Color.parseColor("#1E3A8A"),
                bgEndColor = Color.parseColor("#3B82F6")
            )
            code == 0 -> CityWeather(
                tempC = tempC,
                conditionLabel = "Clear Night",
                iconEmoji = "🌙",
                bgStartColor = Color.parseColor("#090D16"),
                bgEndColor = Color.parseColor("#1F2937")
            )
            code in 1..3 -> CityWeather(
                tempC = tempC,
                conditionLabel = if (code == 3) "Overcast" else "Cloudy",
                iconEmoji = if (code == 3) "☁️" else "⛅",
                bgStartColor = Color.parseColor("#1F2937"),
                bgEndColor = Color.parseColor("#374151")
            )
            code in 45..48 -> CityWeather(
                tempC = tempC,
                conditionLabel = "Foggy",
                iconEmoji = "🌫️",
                bgStartColor = Color.parseColor("#182234"),
                bgEndColor = Color.parseColor("#2D3A52")
            )
            code in 51..67 || code in 80..82 -> CityWeather(
                tempC = tempC,
                conditionLabel = "Rain",
                iconEmoji = "🌧️",
                bgStartColor = Color.parseColor("#0F172A"),
                bgEndColor = Color.parseColor("#334155")
            )
            code in 71..77 -> CityWeather(
                tempC = tempC,
                conditionLabel = "Snow",
                iconEmoji = "❄️",
                bgStartColor = Color.parseColor("#1E293B"),
                bgEndColor = Color.parseColor("#475569")
            )
            else -> CityWeather(
                tempC = tempC,
                conditionLabel = "Storm",
                iconEmoji = "⛈️",
                bgStartColor = Color.parseColor("#090514"),
                bgEndColor = Color.parseColor("#2A1B4E")
            )
        }
    }
}
