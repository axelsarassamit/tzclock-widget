package dev.axels.tzclock.data

import org.json.JSONArray
import java.net.URI

data class AlbumPhoto(val id: String, val url: String)
data class SharedAlbumSnapshot(val title: String, val photos: List<AlbumPhoto>)

/** Public shared-page format, not the restricted Google Photos Library API. Fail closed on changes. */
object SharedAlbumParser {
    fun validateUrl(value: String): String {
        val uri = URI(value.trim())
        require(uri.scheme == "https" && uri.userInfo == null && uri.port == -1) { "Use an HTTPS Google Photos shared-album link." }
        require((uri.host == "photos.app.goo.gl" && uri.path.length > 1) ||
            (uri.host == "photos.google.com" && uri.path.startsWith("/share/"))) { "Use a Google Photos shared-album link." }
        return uri.toASCIIString()
    }
    fun isPhotoUrl(value: String): Boolean = runCatching {
        val uri=URI(value)
        uri.scheme=="https" && uri.userInfo==null && uri.port == -1 &&
            (uri.host == "lh3.googleusercontent.com" || uri.host?.matches(Regex("lh[0-9]+\\.googleusercontent\\.com")) == true)
    }.getOrDefault(false)

    fun parse(html: String): SharedAlbumSnapshot {
        require(html.length <= 4_000_000) { "Album page is too large." }
        val title=Regex("<title>(.*?)</title>",RegexOption.DOT_MATCHES_ALL).find(html)?.groupValues?.get(1)
            ?.removeSuffix(" - Google Photos")?.replace("&amp;","&")?.replace("&#39;","'")?.replace("&quot;","\"")?.trim() ?: "Google Photos album"
        val markers=Regex("AF_initDataCallback\\(\\{key:.*?data:",RegexOption.DOT_MATCHES_ALL)
        for (marker in markers.findAll(html)) {
            val start=html.indexOf('[',marker.range.last+1)
            if(start<0) continue
            val json=balancedArray(html,start) ?: continue
            val data=runCatching { JSONArray(json) }.getOrNull() ?: continue
            if(data.length()<4 || data.optJSONArray(3)==null) continue
            val records=data.optJSONArray(1) ?: continue
            require(data.optString(2,"").isBlank() || data.isNull(2)) { "This album needs pagination; keep the last complete cached album." }
            require(records.length() <= 500) { "Album exceeds the supported size." }
            val photos=ArrayList<AlbumPhoto>()
            for(i in 0 until records.length()) {
                val item=records.optJSONArray(i) ?: throw IllegalArgumentException("Album format changed.")
                val image=item.optJSONArray(1) ?: throw IllegalArgumentException("Album format changed.")
                val id=item.optString(0,""); val url=image.optString(0,"")
                require(id.isNotBlank() && isPhotoUrl(url) && image.optInt(1)>0 && image.optInt(2)>0) { "Album photo format changed." }
                photos.add(AlbumPhoto(id,url))
            }
            return SharedAlbumSnapshot(title,photos.distinctBy { it.id })
        }
        throw IllegalArgumentException("The shared album could not be read. Check link sharing or retry later.")
    }
    private fun balancedArray(text: String,start: Int): String? {
        var depth=0; var quoted=false; var escaped=false
        for(i in start until text.length) {
            val c=text[i]
            if(quoted) {
                if(escaped) escaped=false else if(c=='\\') escaped=true else if(c=='"') quoted=false
            } else when(c) {
                '"' -> quoted=true
                '[' -> depth++
                ']' -> { depth--; if(depth==0) return text.substring(start,i+1) }
            }
        }
        return null
    }
}
