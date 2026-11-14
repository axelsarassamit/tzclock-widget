package dev.axels.tzclock

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import dev.axels.tzclock.data.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class NoaaRepositoryIntegrationTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val now=1_800_000_000_000L
    private val place=WeatherPlace("test-place","Test",0.0,0.0)
    private fun observation(age: Long=600_000)=JSONArray().put(JSONObject().put("icaoId","TEST").put("name","Test station")
        .put("lat",0).put("lon",.01).put("temp",32).put("obsTime",(now-age)/1000).put("wxString",JSONObject.NULL)
        .put("clouds",JSONArray().put(JSONObject().put("cover","SCT")))).toString()
    private fun forecast(age: Long=900_000)=JSONObject().put("current_units",JSONObject().put("temperature_2m","°C"))
        .put("current",JSONObject().put("time",(now-age)/1000).put("temperature_2m",31.9).put("weather_code",51).put("is_day",1)).toString()
    private fun run(name: String,body: (String)->Unit) {
        val cache="noaa_integration_$name"
        context.getSharedPreferences(cache,Context.MODE_PRIVATE).edit().clear().commit()
        try {body(cache)} finally {context.getSharedPreferences(cache,Context.MODE_PRIVATE).edit().clear().commit()}
    }
    @Test fun observationBeatsRainForecastAndRoutineRefreshUsesCache()=run("preferred") {cache ->
        var noaa=0;var model=0
        val repository=WeatherRepository(context,{url -> if("aviationweather.gov" in url){noaa++;observation()} else {model++;forecast()}},{now},cache)
        repository.refresh(place)
        val result=repository.cached(place.key)!!
        assertEquals("noaa",result.provider);assertEquals("Scattered clouds",result.conditionText());assertEquals(2,result.code)
        assertEquals(0,model);assertEquals(1,noaa)
        repository.refresh(place);assertEquals(1,noaa)
        assertTrue(result.sourceSummary(now).contains("NOAA"));assertTrue(result.sourceSummary(now).contains("10 min ago"))
    }
    @Test fun staleStationUsesClearlyIdentifiedTimestampedForecast()=run("fallback") {cache ->
        val repository=WeatherRepository(context,{url -> if("aviationweather.gov" in url)observation(91*60_000) else forecast()},{now},cache)
        repository.refresh(place)
        val result=repository.cached(place.key)!!
        assertEquals("open-meteo",result.provider);assertEquals("Light drizzle",result.conditionText())
        assertTrue(result.sourceSummary(now).contains("forecast"));assertNotNull(result.fallbackReason)
        assertEquals(now-900_000,result.validAt)
    }
    @Test fun rateLimitKeepsFreshObservationAndHonorsBackoff()=run("backoff") {cache ->
        var noaa=0;var rateLimited=false
        val repository=WeatherRepository(context,{url ->
            if("aviationweather.gov" in url) {noaa++;if(rateLimited)throw WeatherHttpFailure(429,300);observation()}
            else throw AssertionError("Fresh observation must not be replaced by forecast")
        },{now},cache)
        repository.refresh(place);rateLimited=true
        repository.refresh(place,true);repository.refresh(place,true)
        assertEquals(2,noaa)
        val result=repository.cached(place.key)!!
        assertEquals("noaa",result.provider);assertEquals(now-600_000,result.validAt)
        assertTrue(result.sourceSummary(now).contains("cached"))
    }
    @Test fun twoHourServerBackoffIsNotShortened()=run("long_backoff") {cache ->
        var instant=now;var calls=0;var limited=false
        val repository=WeatherRepository(context,{url ->
            if("aviationweather.gov" in url) {
                calls++
                if(limited)throw WeatherHttpFailure(429,7200)
                observation().replace(((now-600_000)/1000).toString(),((instant-600_000)/1000).toString())
            } else throw AssertionError("Fresh observation must remain available")
        },{instant},cache)
        repository.refresh(place);limited=true;repository.refresh(place,true)
        instant+=65*60_000
        repository.refresh(place,true);assertEquals(2,calls)
        instant+=56*60_000;limited=false
        repository.refresh(place,true);assertEquals(3,calls)
        assertEquals("noaa",repository.cached(place.key)!!.provider)
    }
    @Test fun expiredObservationAndOldForecastNeverBecomeCurrentAgain()=run("expired") {cache ->
        val old=Weather(32.0,0,true,now,"noaa",now-91*60_000,"TEST","Test station",1.0,"Clear")
        context.getSharedPreferences(cache,Context.MODE_PRIVATE).edit().putString(place.key,WeatherCache.encode(old).toString()).commit()
        val repository=WeatherRepository(context,{url -> if("aviationweather.gov" in url)observation(91*60_000) else forecast(3*60*60_000)},{now},cache)
        assertThrows(IllegalStateException::class.java){repository.refresh(place,true)}
        assertNull(repository.cached(place.key))
    }
}
