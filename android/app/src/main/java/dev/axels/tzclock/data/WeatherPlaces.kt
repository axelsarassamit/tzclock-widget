package dev.axels.tzclock.data
import java.util.Locale

data class WeatherCoordinates(val latitude: Double,val longitude: Double,val captured: Long)
data class WeatherPlace(val key: String,val label: String,val latitude: Double?=null,val longitude: Double?=null)
object WeatherPlaces {
    fun main(zone: String,automatic: Boolean,coordinates: WeatherCoordinates?,now: Long=System.currentTimeMillis()): WeatherPlace {
        val point=coordinates?.takeIf { it.latitude.isFinite() && it.longitude.isFinite() && it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 && now-it.captured in 0..86_400_000 }
        return if(automatic && point!=null) WeatherPlace("location:"+String.format(Locale.ROOT,"%.3f,%.3f",point.latitude,point.longitude),if(now-point.captured<1_800_000) "Near you" else "Last known location",point.latitude,point.longitude)
        else WeatherPlace(zone,zone.substringAfterLast('/').replace('_',' ')+" (timezone)")
    }
}
