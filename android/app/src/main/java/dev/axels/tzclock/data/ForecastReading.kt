package dev.axels.tzclock.data

import org.json.JSONObject

data class ForecastReading(
    val celsius: Double,
    val code: Int,
    val day: Boolean,
    val validAt: Long,
    val precipitationMm: Double? = null,
)

object ForecastParser {
    private val VALID_CODES = setOf(
        0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57,
        61, 63, 65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99,
    )
    private val LIGHT_PRECIP_MODEL_CODES = setOf(51, 53, 55, 61, 80, 81, 82)

    /**
     * Numerical weather models often emit light drizzle/showers (51/53/80) even when
     * instantaneous precipitation is 0.0–0.1 mm. When measured precipitation is trace/zero,
     * fall back to actual cloud cover so dry days don't appear permanently rainy.
     */
    fun effectiveWmoCode(rawCode: Int, precipitationMm: Double?, cloudCoverPct: Double?): Int {
        if (rawCode !in LIGHT_PRECIP_MODEL_CODES || precipitationMm == null || precipitationMm > 0.1) {
            return rawCode
        }
        return when {
            cloudCoverPct == null -> 2
            cloudCoverPct <= 15.0 -> 0
            cloudCoverPct <= 45.0 -> 1
            cloudCoverPct <= 75.0 -> 2
            else -> 3
        }
    }

    fun parse(json: JSONObject, now: Long): ForecastReading? = runCatching {
        require(json.getJSONObject("current_units").getString("temperature_2m") == "°C")
        val current = json.getJSONObject("current")
        val seconds = current.getLong("time")
        require(seconds in 946684800L..7258118400L)
        val valid = seconds * 1000L
        require(now - valid in -300_000L..NoaaObservations.MAX_AGE)
        val temperature = current.getDouble("temperature_2m")
        require(temperature.isFinite() && temperature in -100.0..70.0)
        val rawCode = current.getInt("weather_code")
        require(rawCode in VALID_CODES)
        val day = current.getInt("is_day")
        require(day == 0 || day == 1)

        val precipDirect = current.optDouble("precipitation", Double.NaN).takeIf { it.isFinite() && it >= 0.0 }
        val rainVal = current.optDouble("rain", Double.NaN).takeIf { it.isFinite() && it >= 0.0 }
        val showersVal = current.optDouble("showers", Double.NaN).takeIf { it.isFinite() && it >= 0.0 }
        val precip = precipDirect ?: if (rainVal != null || showersVal != null) {
            (rainVal ?: 0.0) + (showersVal ?: 0.0)
        } else {
            null
        }
        val cloudCover = current.optDouble("cloud_cover", Double.NaN).takeIf { it.isFinite() && it in 0.0..100.0 }
        val code = effectiveWmoCode(rawCode, precip, cloudCover)
        ForecastReading(temperature, code, day == 1, valid, precip)
    }.getOrNull()
}
