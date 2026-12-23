package dev.axels.tzclock

import dev.axels.tzclock.data.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class HyperlocalWeatherTest {

    private val now = Instant.parse("2026-12-09T06:00:00Z").toEpochMilli()

    private fun metNorwayJson(timeIso: String, temp: Double, symbol: String): JSONObject = JSONObject().put(
        "properties",
        JSONObject().put(
            "timeseries",
            JSONArray().put(
                JSONObject()
                    .put("time", timeIso)
                    .put(
                        "data",
                        JSONObject()
                            .put(
                                "instant",
                                JSONObject().put("details", JSONObject().put("air_temperature", temp)),
                            )
                            .put(
                                "next_1_hours",
                                JSONObject().put("summary", JSONObject().put("symbol_code", symbol)),
                            ),
                    ),
            ),
        ),
    )

    @Test fun metNorwayParserHandlesConditionsAndRejectsStaleOrOutOfRange() {
        val clear = MetNorwayParser.parse(metNorwayJson("2026-12-09T06:00:00Z", 31.4, "clearsky_day"), 13.75, 100.5, now)!!
        assertEquals(31.4, clear.celsius, 0.001)
        assertEquals(0, clear.code)
        assertTrue(clear.day)

        val rain = MetNorwayParser.parse(metNorwayJson("2026-12-09T06:15:00Z", 26.0, "heavyrainshowers_day"), 13.75, 100.5, now)!!
        assertEquals(65, rain.code)

        val storm = MetNorwayParser.parse(metNorwayJson("2026-12-09T05:30:00Z", 25.0, "rainandthunder"), 13.75, 100.5, now)!!
        assertEquals(95, storm.code)

        val snow = MetNorwayParser.parse(metNorwayJson("2026-12-09T06:00:00Z", -2.0, "lightsnow_night"), 59.3, 18.06, now)!!
        assertEquals(71, snow.code)

        val fog = MetNorwayParser.parse(metNorwayJson("2026-12-09T06:00:00Z", 12.0, "fog"), 59.3, 18.06, now)!!
        assertEquals(45, fog.code)

        assertNull(MetNorwayParser.parse(metNorwayJson("2026-12-09T02:00:00Z", 25.0, "clearsky_day"), 13.75, 100.5, now))
        assertNull(MetNorwayParser.parse(metNorwayJson("2026-12-09T06:00:00Z", 120.0, "clearsky_day"), 13.75, 100.5, now))
    }

    @Test fun weatherApiParserExtractsDistrictConditionAndRejectsInvalidData() {
        val epoch = now / 1000L - 300L
        val valid = JSONObject()
            .put("location", JSONObject().put("name", "Pathum Wan"))
            .put(
                "current",
                JSONObject()
                    .put("last_updated_epoch", epoch)
                    .put("temp_c", 32.8)
                    .put("is_day", 1)
                    .put("condition", JSONObject().put("code", 1183).put("text", "Light rain")),
            )

        val reading = WeatherApiParser.parse(valid, now)!!
        assertEquals(32.8, reading.celsius, 0.001)
        assertEquals(61, reading.code)
        assertTrue(reading.day)
        assertEquals("Light rain", reading.conditionText)
        assertEquals("Pathum Wan", reading.locationName)

        val storm = JSONObject(valid.toString()).apply {
            getJSONObject("current").getJSONObject("condition").put("code", 1276).put("text", "Moderate or heavy rain with thunder")
        }
        assertEquals(95, WeatherApiParser.parse(storm, now)!!.code)

        val stale = JSONObject(valid.toString()).apply {
            getJSONObject("current").put("last_updated_epoch", epoch - 6000L)
        }
        assertNull(WeatherApiParser.parse(stale, now))
    }

    @Test fun weatherCacheSupportsMetNorwayAndWeatherApiProviders() {
        val met = Weather(28.5, 2, true, now, "met-no", now - 600_000L)
        assertEquals(met, WeatherCache.decode(WeatherCache.encode(met), now))
        assertTrue(met.sourceSummary(now).contains("MET Norway (Yr.no)"))
        assertTrue(met.sourceSummary(now).contains("exact GPS"))

        val wapi = Weather(31.0, 61, true, now, "weatherapi", now - 300_000L, stationName = "Sukhumvit", conditionLabel = "Light rain")
        assertEquals(wapi, WeatherCache.decode(WeatherCache.encode(wapi), now))
        assertTrue(wapi.sourceSummary(now).contains("WeatherAPI"))
        assertTrue(wapi.sourceSummary(now).contains("Sukhumvit"))
    }

    @Test fun metNorwayZeroPrecipitationDowngradesLightRainAndCacheAcceptsFutureSlot() {
        val json = JSONObject().put(
            "properties",
            JSONObject().put(
                "timeseries",
                JSONArray().put(
                    JSONObject()
                        .put("time", "2026-12-09T06:30:00Z")
                        .put(
                            "data",
                            JSONObject()
                                .put(
                                    "instant",
                                    JSONObject().put(
                                        "details",
                                        JSONObject().put("air_temperature", 29.0).put("cloud_area_fraction", 12.0),
                                    ),
                                )
                                .put(
                                    "next_1_hours",
                                    JSONObject()
                                        .put("summary", JSONObject().put("symbol_code", "lightrainshowers_day"))
                                        .put("details", JSONObject().put("precipitation_amount", 0.0)),
                                ),
                        ),
                ),
            ),
        )
        val reading = MetNorwayParser.parse(json, 13.75, 100.5, now)!!
        assertEquals(0, reading.code)
        val cachedFuture = Weather(reading.celsius, reading.code, reading.day, now, "met-no", reading.validAt)
        assertEquals(cachedFuture, WeatherCache.decode(WeatherCache.encode(cachedFuture), now))
        assertTrue(cachedFuture.sourceSummary(now).contains("forecast"))
    }
}
