package dev.axels.tzclock
import dev.axels.tzclock.data.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
class WeatherCacheTest {
    private val now=1_800_000_000_000L
    @Test fun stationMetadataRoundTripsWithoutLosingObservationTime() {
        val w=Weather(32.0,2,true,now,"noaa",now-1_800_000,"TEST","Test station",20.0,"Scattered clouds")
        assertEquals(w,WeatherCache.decode(WeatherCache.encode(w),now))
        assertTrue(w.sourceSummary(now).contains("NOAA"));assertTrue(w.sourceSummary(now).contains("20 km"));assertTrue(w.sourceSummary(now).contains("30 min ago"))
    }
    @Test fun newFetchTimeCannotMakeAnOldObservationFresh() {
        val w=Weather(32.0,0,true,now,"noaa",now-5_400_001,"TEST","Test station",2.0,"Clear")
        assertNull(WeatherCache.decode(WeatherCache.encode(w),now))
    }
    @Test fun legacyCacheIsNeverMislabelledAsAnObservation() {
        val old=JSONObject().put("temp",32).put("code",61).put("day",true).put("fetched",now)
        val result=WeatherCache.decode(old,now)!!
        assertEquals("legacy",result.provider);assertTrue(result.sourceSummary(now).contains("forecast"))
        assertFalse(result.sourceSummary(now).contains("NOAA"))
    }
    @Test fun corruptStationMetadataIsRejected() {
        val w=Weather(32.0,0,true,now,"noaa",now,"TEST","Test station",100.0,"Clear")
        assertNull(WeatherCache.decode(WeatherCache.encode(w),now))
    }
    @Test fun drizzleAndShowersAreNotAllCalledRainy() {
        assertEquals("Light drizzle",WeatherConditions.label(51,true))
        assertEquals("Heavy rain",WeatherConditions.label(65,true))
        assertEquals("Mostly clear",WeatherConditions.label(1,true))
    }
}
