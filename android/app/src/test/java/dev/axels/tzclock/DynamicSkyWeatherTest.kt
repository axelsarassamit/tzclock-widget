package dev.axels.tzclock

import dev.axels.tzclock.data.*
import dev.axels.tzclock.widget.WidgetRefreshWorker
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class DynamicSkyWeatherTest {

    private fun weather(code: Int, day: Boolean = true) =
        Weather(26.0, code, day, 1_800_000_000_000L, "noaa", 1_800_000_000_000L, "VTBS", "Suvarnabhumi", 10.0)

    @Test fun animatedResourcesRespectAllFourSolarPhases() {
        // Clear skies distinguish all 4 solar phases
        assertEquals(R.drawable.weather_clear_dawn_live, WeatherBackground.animatedResource(weather(0), SkyPhase.DAWN))
        assertEquals(R.drawable.weather_clear_day_live, WeatherBackground.animatedResource(weather(0), SkyPhase.DAY))
        assertEquals(R.drawable.weather_clear_dusk_live, WeatherBackground.animatedResource(weather(0), SkyPhase.DUSK))
        assertEquals(R.drawable.weather_clear_night_live, WeatherBackground.animatedResource(weather(0), SkyPhase.NIGHT))

        // Partly cloudy at night never uses the daytime sunlit drawable
        assertEquals(R.drawable.weather_partly_cloudy_dawn_live, WeatherBackground.animatedResource(weather(2), SkyPhase.DAWN))
        assertEquals(R.drawable.weather_partly_cloudy_live, WeatherBackground.animatedResource(weather(2), SkyPhase.DAY))
        assertEquals(R.drawable.weather_partly_cloudy_dusk_live, WeatherBackground.animatedResource(weather(2), SkyPhase.DUSK))
        assertEquals(R.drawable.weather_partly_cloudy_night_live, WeatherBackground.animatedResource(weather(2), SkyPhase.NIGHT))
        assertNotEquals(
            WeatherBackground.animatedResource(weather(2), SkyPhase.DAY),
            WeatherBackground.animatedResource(weather(2), SkyPhase.NIGHT),
        )

        // Cloudy, fog, rain, snow, and thunderstorm adapt across day / twilight / night
        assertEquals(R.drawable.weather_cloudy_live, WeatherBackground.animatedResource(weather(3), SkyPhase.DAY))
        assertEquals(R.drawable.weather_cloudy_twilight_live, WeatherBackground.animatedResource(weather(3), SkyPhase.DUSK))
        assertEquals(R.drawable.weather_cloudy_night_live, WeatherBackground.animatedResource(weather(3), SkyPhase.NIGHT))

        assertEquals(R.drawable.weather_fog_live, WeatherBackground.animatedResource(weather(45), SkyPhase.DAY))
        assertEquals(R.drawable.weather_fog_twilight_live, WeatherBackground.animatedResource(weather(45), SkyPhase.DAWN))
        assertEquals(R.drawable.weather_fog_night_live, WeatherBackground.animatedResource(weather(45), SkyPhase.NIGHT))

        assertEquals(R.drawable.weather_rain_live, WeatherBackground.animatedResource(weather(61), SkyPhase.DAY))
        assertEquals(R.drawable.weather_rain_twilight_live, WeatherBackground.animatedResource(weather(61), SkyPhase.DUSK))
        assertEquals(R.drawable.weather_rain_night_live, WeatherBackground.animatedResource(weather(61), SkyPhase.NIGHT))

        assertEquals(R.drawable.weather_snow_live, WeatherBackground.animatedResource(weather(73), SkyPhase.DAY))
        assertEquals(R.drawable.weather_snow_night_live, WeatherBackground.animatedResource(weather(73), SkyPhase.NIGHT))

        assertEquals(R.drawable.weather_thunderstorm_day_live, WeatherBackground.animatedResource(weather(95), SkyPhase.DAY))
        assertEquals(R.drawable.weather_thunderstorm_live, WeatherBackground.animatedResource(weather(95), SkyPhase.NIGHT))
    }

    @Test fun skyOnlyFallbackCoversEverySolarPhase() {
        val unique = SkyPhase.entries.map { WeatherBackground.skyResource(it) }.toSet()
        assertEquals(4, unique.size)
    }

    @Test fun weatherCitiesCatalogNormalizesAliasesAndFiltersInvalidEntries() {
        assertEquals("Asia/Kolkata", WeatherCities.normalizeZone("Asia/Calcutta"))
        assertEquals("Asia/Ho_Chi_Minh", WeatherCities.normalizeZone("Asia/Saigon"))
        assertEquals("Europe/Kyiv", WeatherCities.normalizeZone("Europe/Kiev"))
        assertEquals("America/New_York", WeatherCities.normalizeZone("US/Eastern"))

        val parsed = WeatherCities.parseCatalog(
            """{"Asia/Bangkok":[13.75,100.5],"Bad/Lat":[999.0,10.0],"Bad/Short":[10.0]}""",
        )
        assertEquals(1, parsed.size)
        assertEquals(13.75 to 100.5, parsed["Asia/Bangkok"])

        // Validate the real shipped weather-cities.json asset
        val assetFile = listOf(
            File("src/main/assets/weather-cities.json"),
            File("app/src/main/assets/weather-cities.json"),
        ).first { it.exists() }
        val shipped = WeatherCities.parseCatalog(assetFile.readText())
        assertTrue("Expected expanded global city catalog (>=180), got ${shipped.size}", shipped.size >= 180)
        assertNotNull(shipped["Asia/Bangkok"])
        assertNotNull(shipped["Asia/Ho_Chi_Minh"])
        assertNotNull(shipped["Europe/Kyiv"])
        assertNotNull(shipped["America/New_York"])
    }

    @Test fun parallelRefreshRunsConcurrentlyAndCompletesAllItems() {
        val items = listOf("zone1", "zone2", "zone3", "zone4")
        val started = CountDownLatch(4)
        val completed = CopyOnWriteArrayList<String>()
        val active = AtomicInteger(0)
        val peakActive = AtomicInteger(0)

        WidgetRefreshWorker.refreshPlacesParallel(items, maxConcurrency = 4) { item ->
            val current = active.incrementAndGet()
            peakActive.accumulateAndGet(current, ::maxOf)
            started.countDown()
            started.await(2, TimeUnit.SECONDS)
            completed.add(item)
            active.decrementAndGet()
        }

        assertEquals(items.toSet(), completed.toSet())
        assertTrue("Expected parallel execution (peak >= 2), got ${peakActive.get()}", peakActive.get() >= 2)
    }

    @Test fun updateCenterErrorMessagesDistinguishHttpStatusCodes() {
        val msg404 = UpdateCenterActivity.errorMessage(WeatherHttpFailure(404))
        assertTrue(msg404.contains("HTTP 404"))
        assertTrue(msg404.contains("private", ignoreCase = true))

        val msg403 = UpdateCenterActivity.errorMessage(WeatherHttpFailure(403))
        assertTrue(msg403.contains("HTTP 403"))
        assertTrue(msg403.contains("rate limit", ignoreCase = true))

        val msg429 = UpdateCenterActivity.errorMessage(WeatherHttpFailure(429))
        assertTrue(msg429.contains("HTTP 429"))
        assertTrue(msg429.contains("rate limit", ignoreCase = true))

        val msg502 = UpdateCenterActivity.errorMessage(WeatherHttpFailure(502))
        assertTrue(msg502.contains("HTTP 502"))

        val msgOffline = UpdateCenterActivity.errorMessage(java.io.IOException("offline"))
        assertTrue(msgOffline.contains("internet connection", ignoreCase = true))
    }
}
