package dev.axels.tzclock.data
import org.json.JSONObject

data class ForecastReading(val celsius: Double,val code: Int,val day: Boolean,val validAt: Long)
object ForecastParser {
    fun parse(json: JSONObject,now: Long): ForecastReading? = runCatching {
        require(json.getJSONObject("current_units").getString("temperature_2m")=="°C")
        val current=json.getJSONObject("current")
        val seconds=current.getLong("time");require(seconds in 946684800L..7258118400L)
        val valid=seconds*1000;require(now-valid in -300_000L..NoaaObservations.MAX_AGE)
        val temperature=current.getDouble("temperature_2m");require(temperature.isFinite() && temperature in -100.0..70.0)
        val code=current.getInt("weather_code");require(code in setOf(0,1,2,3,45,48,51,53,55,56,57,61,63,65,66,67,71,73,75,77,80,81,82,85,86,95,96,99))
        val day=current.getInt("is_day");require(day==0 || day==1)
        ForecastReading(temperature,code,day==1,valid)
    }.getOrNull()
}
