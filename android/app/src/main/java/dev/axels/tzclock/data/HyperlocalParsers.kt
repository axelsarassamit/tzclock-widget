package dev.axels.tzclock.data

import org.json.JSONObject
import java.time.Instant
import java.util.Locale
import kotlin.math.abs

data class WeatherApiReading(
    val celsius: Double,
    val code: Int,
    val day: Boolean,
    val validAt: Long,
    val conditionText: String,
    val locationName: String?,
)

object MetNorwayParser {
    private const val PAST_WINDOW_MS = 5_400_000L
    private const val FUTURE_WINDOW_MS = 3_600_000L

    fun parse(json: JSONObject, latitude: Double, longitude: Double, now: Long): ForecastReading? = runCatching {
        val series = json.getJSONObject("properties").getJSONArray("timeseries")
        var bestEntry: JSONObject? = null
        var bestTime = 0L
        var bestDiff = Long.MAX_VALUE

        for (i in 0 until series.length()) {
            val item = series.optJSONObject(i) ?: continue
            val timeStr = item.optString("time", "").takeIf { it.isNotBlank() } ?: continue
            val ts = runCatching { Instant.parse(timeStr).toEpochMilli() }.getOrNull() ?: continue
            val delta = ts - now
            if (delta !in -PAST_WINDOW_MS..FUTURE_WINDOW_MS) continue
            val absDiff = abs(delta)
            if (absDiff < bestDiff) {
                bestDiff = absDiff
                bestEntry = item
                bestTime = ts
            }
        }

        val entry = bestEntry ?: return null
        val data = entry.getJSONObject("data")
        val details = data.getJSONObject("instant").getJSONObject("details")
        val temp = details.getDouble("air_temperature")
        require(temp.isFinite() && temp in -100.0..70.0)
        val cloudFraction = details.optDouble("cloud_area_fraction", Double.NaN).takeIf { it.isFinite() && it in 0.0..100.0 }

        val next1h = data.optJSONObject("next_1_hours")
        val next6h = data.optJSONObject("next_6_hours")
        val block = next1h?.takeIf { !it.optJSONObject("summary")?.optString("symbol_code", "").isNullOrBlank() } ?: next6h
        val symbol = block?.optJSONObject("summary")?.optString("symbol_code", "")?.takeIf { it.isNotBlank() } ?: return null
        val precipAmount = block.optJSONObject("details")?.optDouble("precipitation_amount", Double.NaN)
            ?.takeIf { it.isFinite() && it >= 0.0 }

        val rawCode = mapSymbolToWmo(symbol) ?: return null
        val code = ForecastParser.effectiveWmoCode(rawCode, precipAmount, cloudFraction)
        val isDay = SolarDaylight.isDay(latitude, longitude, now)
        ForecastReading(temp, code, isDay, bestTime, precipAmount)
    }.getOrNull()

    fun mapSymbolToWmo(symbolCode: String): Int? {
        val base = symbolCode.trim().lowercase(Locale.ROOT)
            .removeSuffix("_day")
            .removeSuffix("_night")
            .removeSuffix("_polartwilight")
        if (base.isEmpty()) return null
        if ("thunder" in base) return 95
        return when (base) {
            "clearsky" -> 0
            "fair" -> 1
            "partlycloudy" -> 2
            "cloudy" -> 3
            "fog" -> 45
            "lightrain", "lightrainshowers" -> 61
            "rain", "rainshowers" -> 63
            "heavyrain", "heavyrainshowers" -> 65
            "lightsleet", "sleet", "heavysleet",
            "lightsleetshowers", "sleetshowers", "heavysleetshowers" -> 66
            "lightsnow", "lightsnowshowers" -> 71
            "snow", "snowshowers" -> 73
            "heavysnow", "heavysnowshowers" -> 75
            else -> null
        }
    }
}

object WeatherApiParser {
    fun parse(json: JSONObject, now: Long): WeatherApiReading? = runCatching {
        val current = json.getJSONObject("current")
        val seconds = current.getLong("last_updated_epoch")
        require(seconds in 946684800L..7258118400L)
        val validAt = seconds * 1000L
        require(now - validAt in -300_000L..NoaaObservations.MAX_AGE)

        val temp = current.getDouble("temp_c")
        require(temp.isFinite() && temp in -100.0..70.0)

        val isDayInt = current.getInt("is_day")
        require(isDayInt == 0 || isDayInt == 1)
        val day = isDayInt == 1

        val condition = current.getJSONObject("condition")
        val apiCode = condition.getInt("code")
        val wmoCode = mapCodeToWmo(apiCode) ?: return null
        val text = condition.optString("text", "")
            .replace(Regex("[\\p{Cntrl}]"), " ")
            .trim()
            .take(80)
            .ifBlank { WeatherConditions.label(wmoCode, day) }

        val locationName = json.optJSONObject("location")
            ?.optString("name", "")
            ?.replace(Regex("[\\p{Cntrl}]"), " ")
            ?.trim()
            ?.take(80)
            ?.takeIf { it.isNotBlank() && it != "null" }

        WeatherApiReading(temp, wmoCode, day, validAt, text, locationName)
    }.getOrNull()

    fun mapCodeToWmo(code: Int): Int? = when (code) {
        1000 -> 0
        1003 -> 2
        1006, 1009 -> 3
        1030, 1135, 1147 -> 45
        1063, 1150, 1153, 1180, 1183, 1240 -> 61
        1186, 1189, 1243 -> 63
        1192, 1195, 1246 -> 65
        1069, 1072, 1168, 1171, 1198, 1201, 1204, 1207, 1249, 1252 -> 66
        1066, 1114, 1210, 1213, 1255 -> 71
        1216, 1219, 1258 -> 73
        1117, 1222, 1225 -> 75
        1237, 1261, 1264 -> 77
        1087, 1273, 1276 -> 95
        1279, 1282 -> 99
        else -> null
    }
}
