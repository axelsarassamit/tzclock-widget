package dev.axels.tzclock
import dev.axels.tzclock.data.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
class ForecastParserTest {
    private val now=1_800_000_000_000L
    private fun data(time: Long=now)=JSONObject().put("current_units",JSONObject().put("temperature_2m","°C"))
        .put("current",JSONObject().put("time",time/1000).put("temperature_2m",31.9).put("weather_code",51).put("is_day",1))
    @Test fun freshForecastKeepsItsValidTime() {
        val r=ForecastParser.parse(data(now-900_000),now)!!
        assertEquals(31.9,r.celsius,.001);assertEquals(51,r.code);assertEquals(now-900_000,r.validAt)
    }
    @Test fun oldMissingAndIncorrectUnitDataAreRejected() {
        assertNull(ForecastParser.parse(data(now-7_200_000),now))
        val missing=data();missing.getJSONObject("current").remove("time");assertNull(ForecastParser.parse(missing,now))
        val units=data();units.getJSONObject("current_units").put("temperature_2m","°F");assertNull(ForecastParser.parse(units,now))
        val temp=data();temp.getJSONObject("current").put("temperature_2m",JSONObject.NULL);assertNull(ForecastParser.parse(temp,now))
    }
    @Test fun futureClockToleranceIsBounded() {
        assertNotNull(ForecastParser.parse(data(now+240_000),now))
        assertNull(ForecastParser.parse(data(now+360_000),now))
    }
    @Test fun zeroPrecipitationModelDrizzleFallsBackToCloudCover() {
        val dryDrizzle = data(now).apply {
            getJSONObject("current").put("precipitation", 0.0).put("cloud_cover", 22.0)
        }
        val parsedDry = ForecastParser.parse(dryDrizzle, now)!!
        assertEquals(1, parsedDry.code)

        val wetDrizzle = data(now).apply {
            getJSONObject("current").put("precipitation", 0.8).put("cloud_cover", 85.0)
        }
        val parsedWet = ForecastParser.parse(wetDrizzle, now)!!
        assertEquals(51, parsedWet.code)
    }
}
