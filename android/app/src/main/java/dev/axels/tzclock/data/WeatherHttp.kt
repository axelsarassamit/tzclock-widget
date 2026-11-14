package dev.axels.tzclock.data

import dev.axels.tzclock.BuildConfig
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class WeatherHttpFailure(val status: Int,val retryAfterSeconds: Long?=null): IOException("Weather service HTTP $status")
object WeatherHttp {
    fun getText(url: String): String {
        val address=URL(url);require(address.protocol=="https")
        val connection=address.openConnection() as HttpURLConnection
        connection.connectTimeout=10_000;connection.readTimeout=10_000;connection.instanceFollowRedirects=false
        connection.setRequestProperty("Accept","application/json")
        connection.setRequestProperty("User-Agent","TZClock/${BuildConfig.VERSION_NAME} (+https://github.com/axelsarassamit/tzclock-widget)")
        try {
            val status=connection.responseCode
            if(status==204)return ""
            if(status!=200) {
                val retry=connection.getHeaderField("Retry-After")
                val seconds=retry?.toLongOrNull() ?: runCatching {
                    (ZonedDateTime.parse(retry,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()-System.currentTimeMillis())/1000
                }.getOrNull()
                throw WeatherHttpFailure(status,seconds?.coerceAtLeast(0))
            }
            return connection.inputStream.use { input ->
                val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
                while(true) {val count=input.read(buffer);if(count<0)break;require(out.size()+count<=2_000_000);out.write(buffer,0,count)}
                out.toString(Charsets.UTF_8.name())
            }
        } finally {connection.disconnect()}
    }
}
