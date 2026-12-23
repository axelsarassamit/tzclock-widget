package dev.axels.tzclock.data

import org.json.JSONObject
import kotlin.math.roundToInt

data class Weather(
    val celsius: Double,
    val code: Int,
    val day: Boolean,
    val fetched: Long,
    val provider: String = "legacy",
    val validAt: Long = fetched,
    val stationId: String? = null,
    val stationName: String? = null,
    val distanceKm: Double? = null,
    val conditionLabel: String? = null,
    val fallbackReason: String? = null,
) {
    fun temperature(unit: String) = "${(if (unit == "F") celsius * 9 / 5 + 32 else celsius).roundToInt()}°$unit"
    fun conditionText() = conditionLabel ?: WeatherConditions.label(code, day)

    fun sourceSummary(now: Long = System.currentTimeMillis()): String {
        val minutes = ((now - validAt).coerceAtLeast(0) / 60_000)
        val age = if (minutes == 0L) "just now" else "$minutes min ago"
        return when (provider) {
            "noaa" -> {
                val name = stationName?.substringBefore(',')?.removeSuffix(" Arpt")?.ifBlank { stationId } ?: stationId.orEmpty()
                val distance = distanceKm?.let { if (it < 1) "<1 km away" else "${it.roundToInt()} km away" }.orEmpty()
                "NOAA observation · $name ($stationId) · $distance · $age" + (if (fallbackReason != null) " · cached" else "")
            }
            "open-meteo" -> "Open-Meteo best_match forecast · exact GPS · $age" + (fallbackReason?.let { " · $it" } ?: "")
            "met-no" -> "MET Norway (Yr.no) forecast · exact GPS · $age" + (fallbackReason?.let { " · $it" } ?: "")
            "weatherapi" -> "WeatherAPI · ${stationName ?: "exact GPS"} · $age" + (fallbackReason?.let { " · $it" } ?: "")
            else -> "Previous forecast cache · refreshing source"
        }
    }
}

object WeatherCache {
    private val KNOWN_PROVIDERS = setOf("noaa", "open-meteo", "met-no", "weatherapi", "legacy")

    fun encode(weather: Weather): JSONObject = JSONObject()
        .put("temp", weather.celsius)
        .put("code", weather.code)
        .put("day", weather.day)
        .put("fetched", weather.fetched)
        .put("provider", weather.provider)
        .put("valid", weather.validAt)
        .put("station", weather.stationId ?: JSONObject.NULL)
        .put("stationName", weather.stationName ?: JSONObject.NULL)
        .put("distance", weather.distanceKm ?: JSONObject.NULL)
        .put("condition", weather.conditionLabel ?: JSONObject.NULL)
        .put("fallback", weather.fallbackReason ?: JSONObject.NULL)

    fun decode(json: JSONObject, now: Long): Weather? = runCatching {
        val temp = json.getDouble("temp")
        require(temp.isFinite() && temp in -100.0..70.0)
        val fetched = json.getLong("fetched")
        require(now - fetched in -300_000L..7_200_000L)
        val provider = json.optString("provider", "legacy")
        require(provider in KNOWN_PROVIDERS)
        val valid = json.optLong("valid", fetched)
        fun optional(key: String) = if (json.isNull(key)) null else json.optString(key).takeIf { it.isNotBlank() && it != "null" }
        val station = optional("station")
        val distance = if (json.isNull("distance")) null else json.getDouble("distance")
        val minDelta = if (provider == "met-no") -3_600_000L else -300_000L
        if (provider != "legacy") require(now - valid in minDelta..NoaaObservations.MAX_AGE)
        if (provider == "noaa") {
            require(station?.matches(Regex("[A-Z0-9]{4}")) == true)
            require(distance != null && distance.isFinite() && distance in 0.0..NoaaObservations.MAX_DISTANCE_KM)
        }
        Weather(
            temp, json.getInt("code"), json.getBoolean("day"), fetched, provider, valid,
            station, optional("stationName"), distance, optional("condition"), optional("fallback"),
        )
    }.getOrNull()
}

object WeatherConditions {
    fun label(code: Int, day: Boolean): String = when (code) {
        0 -> if (day) "Clear" else "Clear night"
        1 -> "Mostly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45 -> "Fog"
        48 -> "Freezing fog"
        51 -> "Light drizzle"
        53 -> "Drizzle"
        55 -> "Dense drizzle"
        56, 57 -> "Freezing drizzle"
        61 -> "Light rain"
        63 -> "Rain"
        65 -> "Heavy rain"
        66, 67 -> "Freezing rain"
        71 -> "Light snow"
        73 -> "Snow"
        75 -> "Heavy snow"
        77 -> "Snow grains"
        80 -> "Light showers"
        81 -> "Showers"
        82 -> "Heavy showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm with hail"
        else -> "Unknown conditions"
    }
}
