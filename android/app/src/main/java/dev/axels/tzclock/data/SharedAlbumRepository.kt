package dev.axels.tzclock.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

/** Refreshes only user-provided public Google Photos album pages. Never logs private album links. */
class SharedAlbumRepository(private val context: Context) {
    private val prefs=context.getSharedPreferences("google_photos_albums",Context.MODE_PRIVATE)
    private fun key(url: String)=digest(url)
    fun snapshot(url: String): SharedAlbumSnapshot? = runCatching {
        val data=JSONObject(prefs.getString(key(url)+"_snapshot",null) ?: return null)
        val items=data.getJSONArray("photos")
        SharedAlbumSnapshot(data.getString("title"),(0 until items.length()).map {
            val photo=items.getJSONObject(it); AlbumPhoto(photo.getString("id"),photo.getString("url"))
        })
    }.getOrNull()
    fun status(url: String): String {
        val cached=snapshot(url)
        val error=prefs.getString(key(url)+"_error",null)
        if(error!=null) return (cached?.let { "${it.photos.size} cached photos. " } ?: "")+error
        val checked=prefs.getLong(key(url)+"_checked",0)
        return if(cached==null) "Not synced yet" else "${cached.photos.size} photos · checked "+
            java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(checked))
    }
    fun refresh(url: String,options: WidgetOptions,force: Boolean=false) {
        val valid=SharedAlbumParser.validateUrl(url)
        val prefix=key(valid)
        try {
            if(options.albumWifiOnly && !unmetered()) {
                prefs.edit().putString(prefix+"_error","Waiting for Wi-Fi").apply(); return
            }
            val now=System.currentTimeMillis()
            if(force || now-prefs.getLong(prefix+"_checked",0)>=900_000 || snapshot(valid)==null) {
                val html=request(valid,false,4_000_000).toString(Charsets.UTF_8)
                val fresh=SharedAlbumParser.parse(html)
                val photos=JSONArray()
                fresh.photos.forEach { photos.put(JSONObject().put("id",it.id).put("url",it.url)) }
                prefs.edit().putString(prefix+"_snapshot",JSONObject().put("title",fresh.title).put("photos",photos).toString())
                    .putLong(prefix+"_checked",now).remove(prefix+"_error").apply()
            }
            val photos=snapshot(valid)?.photos.orEmpty()
            if(photos.isNotEmpty()) {
                val index=if(options.rotate) ((now/(FeatureRules.rotationMinutes(options.rotationMinutes)*60_000))%photos.size).toInt() else 0
                for(i in setOf(index,(index+1)%photos.size,0)) {
                    val photo=photos[i]; val file=photoFile(context,photo.url)
                    if(!file.exists()) {
                        val bytes=request(photo.url+"=w1280-h720",true,8_000_000)
                        val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
                        BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
                        require(bounds.outWidth in 1..4096 && bounds.outHeight in 1..4096)
                        file.parentFile?.mkdirs()
                        val temporary=File(file.parentFile,file.name+".tmp")
                        temporary.writeBytes(bytes)
                        check(temporary.renameTo(file))
                    }
                    file.setLastModified(now)
                }
            }
            prefs.edit().remove(prefix+"_error").apply()
            pruneCache()
        } catch(_: Exception) {
            prefs.edit().putString(prefix+"_error","Sync unavailable. Retry or check the shared link.").apply()
        }
    }
    private fun unmetered(): Boolean {
        val manager=context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)==true
    }
    private fun pruneCache() {
        val files=File(context.cacheDir,"google_photos").listFiles()?.filter { it.extension=="img" }?.sortedByDescending { it.lastModified() }.orEmpty()
        files.drop(64).forEach { it.delete() }
    }
    companion object {
        private fun digest(value: String)=MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
        fun photoFile(context: Context,url: String)=File(File(context.cacheDir,"google_photos"),digest(url)+".img")
        private fun request(initial: String,image: Boolean,maxBytes: Int): ByteArray {
            var current=initial
            repeat(6) {
                val uri=URI(current)
                require(if(image) SharedAlbumParser.isPhotoUrl(current) else
                    uri.scheme=="https" && uri.userInfo==null && uri.port == -1 && uri.host in setOf("photos.app.goo.gl","photos.google.com"))
                val connection=URL(current).openConnection() as HttpURLConnection
                connection.instanceFollowRedirects=false; connection.connectTimeout=8_000;connection.readTimeout=15_000
                connection.setRequestProperty("User-Agent","Mozilla/5.0 (Android) TZClock")
                connection.setRequestProperty("Accept-Language","en-US,en;q=0.9")
                try {
                    if(connection.responseCode in 300..399) {
                        current=uri.resolve(connection.getHeaderField("Location") ?: error("Redirect missing")).toString()
                    } else {
                        check(connection.responseCode==200)
                        return connection.inputStream.use { stream ->
                            val output=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
                            while(true) {
                                val count=stream.read(buffer);if(count<0) break
                                require(output.size()+count<=maxBytes)
                                output.write(buffer,0,count)
                            }
                            output.toByteArray()
                        }
                    }
                } finally { connection.disconnect() }
            }
            error("Too many redirects")
        }
    }
}
