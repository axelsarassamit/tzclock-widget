package dev.axels.tzclock.data
import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.*

/** Approximate solar elevation, including standard sunrise refraction. No timezone guess. */
object SolarDaylight {
    fun isDay(latitude: Double,longitude: Double,time: Long): Boolean {
        require(latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0)
        val utc=Instant.ofEpochMilli(time).atZone(ZoneOffset.UTC)
        val hour=utc.hour+utc.minute/60.0+utc.second/3600.0
        val days=if(utc.toLocalDate().isLeapYear)366.0 else 365.0
        val gamma=2*PI/days*(utc.dayOfYear-1+(hour-12)/24)
        val equation=229.18*(.000075+.001868*cos(gamma)-.032077*sin(gamma)-.014615*cos(2*gamma)-.040849*sin(2*gamma))
        val declination=.006918-.399912*cos(gamma)+.070257*sin(gamma)-.006758*cos(2*gamma)+.000907*sin(2*gamma)-.002697*cos(3*gamma)+.00148*sin(3*gamma)
        val solar=((hour*60+equation+4*longitude)%1440+1440)%1440
        val angle=Math.toRadians(solar/4-180)
        val lat=Math.toRadians(latitude)
        val altitude=asin((sin(lat)*sin(declination)+cos(lat)*cos(declination)*cos(angle)).coerceIn(-1.0,1.0))
        return Math.toDegrees(altitude)>=-.833
    }
}
