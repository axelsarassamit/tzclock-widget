package dev.axels.tzclock.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.*

data class StationObservation(
    val celsius: Double,
    val code: Int,
    val description: String,
    val observedAt: Long,
    val stationId: String,
    val stationName: String,
    val distanceKm: Double,
)

data class WeatherBounds(val south: Double, val west: Double, val north: Double, val east: Double)

/** Freshness-weighted closest complete observation wins. Radius is an outer safety limit. */
object NoaaObservations {
    const val MAX_AGE = 90 * 60 * 1000L
    const val MAX_DISTANCE_KM = 50.0
    private const val FUTURE_TOLERANCE = 5 * 60 * 1000L
    private const val STALENESS_KM_PER_FIVE_MIN = 300_000.0
    private val RAW_CLOUD_GROUP = Regex("\\b(FEW|SCT|BKN|OVC|VV)\\d{3}\\b")

    fun select(rows: JSONArray, latitude: Double, longitude: Double, now: Long): StationObservation? {
        require(validPosition(latitude, longitude))
        // The API truncates at 400 rows; never assume an incomplete result contains the nearest.
        if (rows.length() >= 400) return null
        val latest = mutableMapOf<String, StationObservation>()
        for (i in 0 until rows.length()) {
            val report = rows.optJSONObject(i) ?: continue
            val candidate = runCatching { parse(report, latitude, longitude, now) }.getOrNull() ?: continue
            if (latest[candidate.stationId]?.observedAt?.let { it >= candidate.observedAt } != true) {
                latest[candidate.stationId] = candidate
            }
        }
        return latest.values.sortedWith(
            compareBy<StationObservation> {
                it.distanceKm + ((now - it.observedAt).coerceAtLeast(0L) / STALENESS_KM_PER_FIVE_MIN)
            }.thenByDescending { it.observedAt },
        ).firstOrNull()
    }

    private fun parse(row: JSONObject, latitude: Double, longitude: Double, now: Long): StationObservation? {
        val id = row.getString("icaoId").uppercase()
        if (!id.matches(Regex("[A-Z0-9]{4}"))) return null
        val lat = row.getDouble("lat")
        val lon = row.getDouble("lon")
        if (!validPosition(lat, lon)) return null
        val distance = distanceKm(latitude, longitude, lat, lon)
        if (distance > MAX_DISTANCE_KM) return null
        val temperature = row.getDouble("temp")
        if (!temperature.isFinite() || temperature !in -100.0..70.0) return null
        val seconds = row.getLong("obsTime")
        if (seconds !in 946684800L..7258118400L) return null
        val observed = seconds * 1000
        if (now - observed !in -FUTURE_TOLERANCE..MAX_AGE) return null
        val condition = condition(row) ?: return null
        val name = row.optString("name", id)
            .replace(Regex("[\\p{Cntrl}]"), " ")
            .take(120)
            .let { if (it.isBlank() || it == "null") id else it }
        return StationObservation(temperature, condition.first, condition.second, observed, id, name, distance)
    }

    private fun mapSkyCover(cover: String): Pair<Int, String>? = when (cover.uppercase()) {
        "CLR", "SKC", "NSC", "NCD", "CAVOK" -> 0 to "Clear"
        "FEW" -> 1 to "Mostly clear"
        "SCT" -> 2 to "Scattered clouds"
        "BKN" -> 3 to "Mostly cloudy"
        "OVC" -> 3 to "Overcast"
        "VV" -> 3 to "Obscured sky"
        else -> null
    }

    private fun condition(row: JSONObject): Pair<Int, String>? {
        val clouds = row.optJSONArray("clouds") ?: JSONArray()
        val covers = (0 until clouds.length()).mapNotNull { clouds.optJSONObject(it)?.optString("cover") }.toMutableList()
        row.optString("cover").takeIf { it.isNotBlank() && it != "null" }?.let { covers.add(it) }
        val raw = row.optString("rawOb").take(1024).uppercase()
        if (covers.isEmpty() && raw.isNotEmpty()) {
            RAW_CLOUD_GROUP.findAll(raw).forEach { covers.add(it.groupValues[1]) }
        }
        val sky = covers.mapNotNull(::mapSkyCover)
            .maxByOrNull { when (it.second) { "Overcast" -> 4; "Obscured sky" -> 5; else -> it.first } }
            ?: if (Regex("\\b(CAVOK|CLR|SKC|NSC|NCD)\\b").containsMatchIn(raw)) 0 to "Clear" else null

        val wx = if (row.isNull("wxString")) "" else row.optString("wxString").trim().uppercase()
        if (wx.length > 128) return null
        val active = mutableListOf<String>()
        var nearby: String? = null
        for (original in wx.split(Regex("\\s+")).filter { it.isNotBlank() }) {
            val token = original.removePrefix("-").removePrefix("+")
            when {
                token == "NSW" -> Unit
                token.startsWith("VC") -> {
                    val rest = token.removePrefix("VC")
                    if (rest !in listOf("SH", "TS", "FG", "RA", "SN", "DS", "SS")) return null
                    nearby = when (rest) {
                        "TS" -> "Storms nearby"
                        "FG" -> "Fog nearby"
                        else -> "Showers nearby"
                    }
                }
                token.startsWith("RE") -> {
                    val rest = token.removePrefix("RE")
                    if (!knownToken(rest)) return null
                    nearby = if ("RA" in rest || "DZ" in rest) "Recent rain" else "Recent weather"
                }
                !knownToken(token) -> return null
                else -> active.add(original)
            }
        }
        val text = active.joinToString(" ")
        val heavy = active.any { it.startsWith("+") }
        val light = active.isNotEmpty() && active.all { it.startsWith("-") }
        fun intensity(a: String, b: String, c: String) = if (heavy) c else if (light) a else b
        if ("TS" in text) {
            return (if ("GR" in text || "GS" in text) 99 else 95) to
                (if ("GR" in text || "GS" in text) "Thunderstorm with hail" else "Thunderstorm")
        }
        if ("FZRA" in text) return (if (heavy) 67 else 66) to "Freezing rain"
        if ("FZDZ" in text) return (if (heavy) 57 else 56) to "Freezing drizzle"
        if ("SN" in text && "RA" in text) return 73 to "Rain and snow"
        if ("SN" in text || "SG" in text || "IC" in text || "PL" in text || "GR" in text || "GS" in text) {
            val description = when {
                "GR" in text || "GS" in text -> "Hail"
                "PL" in text -> "Ice pellets"
                "IC" in text -> "Ice crystals"
                "BL" in text || "DR" in text -> "Blowing snow"
                else -> intensity("Light snow", "Snow", "Heavy snow")
            }
            return (if (heavy) 75 else if (light) 71 else 73) to description
        }
        if ("RA" in text || active.any { it.removePrefix("-").removePrefix("+") == "SH" }) {
            if ("SH" in text) return (if (heavy) 82 else if (light) 80 else 81) to intensity("Light showers", "Showers", "Heavy showers")
            return (if (heavy) 65 else if (light) 61 else 63) to intensity("Light rain", "Rain", "Heavy rain")
        }
        if ("DZ" in text) return (if (heavy) 55 else if (light) 51 else 53) to intensity("Light drizzle", "Drizzle", "Dense drizzle")
        if ("FG" in text) return (if ("FZFG" in text) 48 else 45) to "Fog"
        if ("BR" in text) return 45 to "Mist"
        if ("HZ" in text) return 45 to "Haze"
        if (listOf("FU", "DU", "SA", "VA", "SS", "DS").any { it in text }) {
            return 45 to when {
                "FU" in text -> "Smoke"
                "VA" in text -> "Volcanic ash"
                "SA" in text || "SS" in text -> "Sand"
                else -> "Dust"
            }
        }
        // Unknown precipitation cannot be rendered as a confident clear/rain condition.
        if (active.isNotEmpty()) return null
        return sky?.let { it.first to (nearby ?: it.second) }
    }

    private fun knownToken(token: String) =
        token == "TS" || token == "SH" ||
            Regex("^(MI|PR|BC|DR|BL|SH|TS|FZ)?(DZ|RA|SN|SG|IC|PL|GR|GS|UP|BR|FG|FU|VA|DU|SA|HZ|PY|PO|SQ|FC|SS|DS)+$").matches(token)

    private fun validPosition(lat: Double, lon: Double) =
        lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0

    fun distanceKm(lat: Double, lon: Double, toLat: Double, toLon: Double): Double {
        val a = Math.toRadians(lat)
        val b = Math.toRadians(toLat)
        val dl = Math.toRadians(toLat - lat)
        val dn = Math.toRadians(toLon - lon)
        val h = sin(dl / 2).pow(2) + cos(a) * cos(b) * sin(dn / 2).pow(2)
        return 6371.0088 * 2 * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    fun bounds(latitude: Double, longitude: Double): List<WeatherBounds> {
        require(validPosition(latitude, longitude))
        val delta = MAX_DISTANCE_KM / 111.0
        val south = (latitude - delta).coerceAtLeast(-90.0)
        val north = (latitude + delta).coerceAtMost(90.0)
        val maxLatitude = max(abs(south), abs(north))
        val lonDelta = if (maxLatitude >= 89.9) 180.0 else (delta / cos(Math.toRadians(maxLatitude))).coerceAtMost(180.0)
        if (lonDelta >= 180) return listOf(WeatherBounds(south, -180.0, north, 180.0))
        val west = longitude - lonDelta
        val east = longitude + lonDelta
        return when {
            west < -180 -> listOf(WeatherBounds(south, west + 360, north, 180.0), WeatherBounds(south, -180.0, north, east))
            east > 180 -> listOf(WeatherBounds(south, west, north, 180.0), WeatherBounds(south, -180.0, north, east - 360))
            else -> listOf(WeatherBounds(south, west, north, east))
        }
    }
}
