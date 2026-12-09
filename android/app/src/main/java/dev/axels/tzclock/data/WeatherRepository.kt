package dev.axels.tzclock.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

class WeatherRepository(
    private val context: Context,
    private val fetchText: (String) -> String = WeatherHttp::getText,
    private val clock: () -> Long = System::currentTimeMillis,
    cacheName: String = "weather_cache",
) {
    private val cache = context.getSharedPreferences(cacheName, Context.MODE_PRIVATE)

    fun cached(zone: String): Weather? = runCatching {
        WeatherCache.decode(JSONObject(cache.getString(zone, null) ?: return null), clock())
    }.getOrNull()

    fun refresh(zone: String, force: Boolean = false) = refresh(WeatherPlace(zone, zone), force)

    fun refresh(place: WeatherPlace, force: Boolean = false) {
        synchronized(locks[place.key.hashCode() and 31]) { refreshLocked(place, force) }
    }

    private fun refreshLocked(place: WeatherPlace, force: Boolean) {
        val now = clock()
        val existing = cached(place.key)
        // 9-minute reuse ensures 15-minute WorkManager ticks with slight early jitter still refresh.
        if (!force && existing != null && existing.provider != "legacy" && now - existing.fetched in 0..540_000) return
        val coordinates = WeatherCities.resolveCoordinates(context, place) ?: return
        val (latitude, longitude) = coordinates
        require(latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0)

        val selectedProvider = WeatherSettings.provider(context)
        val apiKey = WeatherSettings.weatherApiKey(context)

        val result: Weather? = when (selectedProvider) {
            "open-meteo" -> {
                tryOpenMeteo(latitude, longitude, null)
                    ?: tryMetNorway(latitude, longitude, "Open-Meteo unavailable")
            }
            "met-no" -> {
                tryMetNorway(latitude, longitude, null)
                    ?: tryOpenMeteo(latitude, longitude, "MET Norway unavailable")
            }
            "weatherapi" -> {
                tryWeatherApi(latitude, longitude, apiKey)
                    ?: tryOpenMeteo(latitude, longitude, if (apiKey.isBlank()) "WeatherAPI key missing" else "WeatherAPI unavailable")
                    ?: tryMetNorway(latitude, longitude, "Fallback to MET Norway")
            }
            "noaa" -> {
                val (noaa, reason) = tryNoaa(latitude, longitude, maxDistanceKm = NoaaObservations.MAX_DISTANCE_KM, maxAgeMs = NoaaObservations.MAX_AGE, rejectDistantAged = true)
                noaa
                    ?: retainFreshNoaa(existing, latitude, longitude, reason ?: "NOAA unavailable")
                    ?: tryOpenMeteo(latitude, longitude, reason)
                    ?: tryMetNorway(latitude, longitude, reason)
            }
            else -> { // "auto" (Hyper-local)
                val apiWeather = if (apiKey.isNotBlank()) tryWeatherApi(latitude, longitude, apiKey) else null
                if (apiWeather != null) {
                    apiWeather
                } else {
                    val (nearbyNoaa, _) = tryNoaa(latitude, longitude, maxDistanceKm = 10.0, maxAgeMs = 30 * 60_000L, rejectDistantAged = false)
                    nearbyNoaa
                        ?: tryOpenMeteo(latitude, longitude, null)
                        ?: tryMetNorway(latitude, longitude, "Open-Meteo unavailable")
                        ?: retainFreshNoaa(existing, latitude, longitude, "Hyper-local endpoints unavailable")
                }
            }
        }

        if (result == null) {
            throw IllegalStateException("No current weather available")
        }
        save(place.key, result)
    }

    private fun isCoolingDown(key: String, now: Long): Boolean = cache.getLong(key, 0L) > now

    private fun setCooldown(key: String, retryAfterSeconds: Long?) {
        val seconds = (retryAfterSeconds ?: 600L).coerceAtLeast(60L)
        val deadline = runCatching { Math.addExact(clock(), Math.multiplyExact(seconds, 1000L)) }
            .getOrDefault(Long.MAX_VALUE)
        cache.edit().putLong(key, deadline).apply()
    }

    private fun retainFreshNoaa(existing: Weather?, latitude: Double, longitude: Double, reason: String): Weather? {
        if (existing?.provider != "noaa") return null
        val now = clock()
        if (now - existing.validAt !in -300_000L..NoaaObservations.MAX_AGE) return null
        return existing.copy(day = SolarDaylight.isDay(latitude, longitude, now), fetched = now, fallbackReason = reason)
    }

    private fun tryNoaa(
        latitude: Double,
        longitude: Double,
        maxDistanceKm: Double,
        maxAgeMs: Long,
        rejectDistantAged: Boolean,
    ): Pair<Weather?, String?> {
        val now = clock()
        if (isCoolingDown("noaa_retry_after", now)) {
            return null to "NOAA temporarily rate limited"
        }
        var reason = "No fresh nearby station"
        val observation = try {
            val combined = JSONArray()
            for (box in NoaaObservations.bounds(latitude, longitude)) {
                val bbox = String.format(Locale.ROOT, "%.5f,%.5f,%.5f,%.5f", box.south, box.west, box.north, box.east)
                val body = fetchText("https://aviationweather.gov/api/data/metar?bbox=$bbox&format=json&hours=2")
                val rows = if (body.isBlank()) JSONArray() else JSONArray(body)
                if (rows.length() >= 400) throw IllegalStateException("Incomplete observation area")
                for (i in 0 until rows.length()) combined.put(rows.get(i))
            }
            NoaaObservations.select(combined, latitude, longitude, clock())
        } catch (error: Exception) {
            if (error is WeatherHttpFailure && error.status == 429) {
                setCooldown("noaa_retry_after", error.retryAfterSeconds)
                reason = "NOAA temporarily rate limited"
            } else {
                reason = "NOAA observation unavailable"
            }
            null
        } ?: return null to reason

        val checked = clock()
        val age = checked - observation.observedAt
        if (observation.distanceKm > maxDistanceKm || age > maxAgeMs) {
            return null to "No NOAA station within ${maxDistanceKm.toInt()} km"
        }
        if (rejectDistantAged && observation.distanceKm > 25.0 && age > 45 * 60_000L) {
            return null to "Nearest NOAA station too distant and aged"
        }
        return Weather(
            observation.celsius,
            observation.code,
            SolarDaylight.isDay(latitude, longitude, checked),
            checked,
            "noaa",
            observation.observedAt,
            observation.stationId,
            observation.stationName,
            observation.distanceKm,
            observation.description,
        ) to null
    }

    private fun tryOpenMeteo(latitude: Double, longitude: Double, fallbackReason: String?): Weather? {
        val now = clock()
        if (isCoolingDown("openmeteo_retry_after", now)) return null
        return try {
            val point = String.format(Locale.ROOT, "latitude=%.5f&longitude=%.5f", latitude, longitude)
            val body = fetchText("https://api.open-meteo.com/v1/forecast?$point&current=temperature_2m,weather_code,is_day&models=best_match&timeformat=unixtime")
            val forecast = ForecastParser.parse(JSONObject(body), clock()) ?: return null
            val checked = clock()
            Weather(forecast.celsius, forecast.code, forecast.day, checked, "open-meteo", forecast.validAt, fallbackReason = fallbackReason)
        } catch (error: Exception) {
            if (error is WeatherHttpFailure && error.status == 429) {
                setCooldown("openmeteo_retry_after", error.retryAfterSeconds)
            }
            null
        }
    }

    private fun tryMetNorway(latitude: Double, longitude: Double, fallbackReason: String?): Weather? {
        val now = clock()
        if (isCoolingDown("metno_retry_after", now)) return null
        return try {
            val point = String.format(Locale.ROOT, "lat=%.4f&lon=%.4f", latitude, longitude)
            val body = fetchText("https://api.met.no/weatherapi/locationforecast/2.0/compact?$point")
            val checked = clock()
            val forecast = MetNorwayParser.parse(JSONObject(body), latitude, longitude, checked) ?: return null
            Weather(forecast.celsius, forecast.code, forecast.day, checked, "met-no", forecast.validAt, fallbackReason = fallbackReason)
        } catch (error: Exception) {
            if (error is WeatherHttpFailure && (error.status == 429 || error.status == 403)) {
                setCooldown("metno_retry_after", error.retryAfterSeconds)
            }
            null
        }
    }

    private fun tryWeatherApi(latitude: Double, longitude: Double, apiKey: String): Weather? {
        if (apiKey.isBlank()) return null
        val now = clock()
        if (isCoolingDown("weatherapi_retry_after", now)) return null
        return try {
            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val point = String.format(Locale.ROOT, "%.4f,%.4f", latitude, longitude)
            val body = fetchText("https://api.weatherapi.com/v1/current.json?key=$encodedKey&q=$point&aqi=no")
            val checked = clock()
            val reading = WeatherApiParser.parse(JSONObject(body), checked) ?: return null
            Weather(
                celsius = reading.celsius,
                code = reading.code,
                day = reading.day,
                fetched = checked,
                provider = "weatherapi",
                validAt = reading.validAt,
                stationName = reading.locationName,
                conditionLabel = reading.conditionText,
            )
        } catch (error: Exception) {
            if (error is WeatherHttpFailure && error.status in setOf(401, 403, 429)) {
                setCooldown("weatherapi_retry_after", error.retryAfterSeconds)
            }
            null
        }
    }

    private fun save(key: String, weather: Weather) {
        cache.edit().putString(key, WeatherCache.encode(weather).toString()).apply()
    }

    companion object {
        private val locks = Array(32) { Any() }
        fun getJson(url: String) = JSONObject(WeatherHttp.getText(url))
    }
}
