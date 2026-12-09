package dev.axels.tzclock.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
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
        // Legacy forecast data must not suppress the first NOAA lookup after upgrade.
        // 9-minute reuse ensures 15-minute WorkManager ticks with slight early jitter still refresh.
        if (!force && existing != null && existing.provider != "legacy" && now - existing.fetched in 0..540_000) return
        val coordinates = WeatherCities.resolveCoordinates(context, place) ?: return
        val (latitude, longitude) = coordinates
        require(latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0)
        var reason = "No fresh nearby station"
        val retryAt = cache.getLong("noaa_retry_after", 0)
        val coolingDown = retryAt > now
        val observation = if (coolingDown) {
            reason = "NOAA temporarily rate limited"
            null
        } else try {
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
                val seconds = (error.retryAfterSeconds ?: 600).coerceAtLeast(60)
                val deadline = runCatching { Math.addExact(clock(), Math.multiplyExact(seconds, 1000L)) }.getOrDefault(Long.MAX_VALUE)
                cache.edit().putLong("noaa_retry_after", deadline).apply()
                reason = "NOAA temporarily rate limited"
            } else {
                reason = "NOAA observation unavailable"
            }
            null
        }
        if (observation != null) {
            val checked = clock()
            val distantAndAged = observation.distanceKm > 25.0 && checked - observation.observedAt > 45 * 60_000L
            if (!distantAndAged) {
                save(
                    place.key,
                    Weather(
                        observation.celsius, observation.code, SolarDaylight.isDay(latitude, longitude, checked), checked,
                        "noaa", observation.observedAt, observation.stationId, observation.stationName,
                        observation.distanceKm, observation.description,
                    ),
                )
                return
            }
            reason = "Nearest NOAA station too distant and aged"
        }
        // A temporary endpoint outage must not replace a still-fresh observation with a forecast.
        if (existing?.provider == "noaa" && clock() - existing.validAt in -300_000L..NoaaObservations.MAX_AGE) {
            save(
                place.key,
                existing.copy(day = SolarDaylight.isDay(latitude, longitude, clock()), fetched = clock(), fallbackReason = reason),
            )
            return
        }
        val point = String.format(Locale.ROOT, "latitude=%.5f&longitude=%.5f", latitude, longitude)
        val forecast = ForecastParser.parse(
            JSONObject(
                fetchText("https://api.open-meteo.com/v1/forecast?$point&current=temperature_2m,weather_code,is_day&models=best_match&timeformat=unixtime"),
            ),
            clock(),
        ) ?: throw IllegalStateException("No current weather available")
        save(place.key, Weather(forecast.celsius, forecast.code, forecast.day, clock(), "open-meteo", forecast.validAt, fallbackReason = reason))
    }

    private fun save(key: String, weather: Weather) {
        cache.edit().putString(key, WeatherCache.encode(weather).toString()).apply()
    }

    companion object {
        private val locks = Array(32) { Any() }
        fun getJson(url: String) = JSONObject(WeatherHttp.getText(url))
    }
}
