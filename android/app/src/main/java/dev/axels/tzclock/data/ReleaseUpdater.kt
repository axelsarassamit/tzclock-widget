package dev.axels.tzclock.data

import android.content.Context
import dev.axels.tzclock.BuildConfig
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class ReleaseInfo(
    val tag: String,
    val htmlUrl: String,
    val body: String,
    val apkUrl: String?,
    val apkName: String?,
    val apkSizeBytes: Long,
    val expectedSha256: String?,
)

object ReleaseUpdater {
    const val LATEST_RELEASE_API = "https://api.github.com/repos/axelsarassamit/tzclock-widget/releases/latest"
    private const val RELEASE_TAG_PREFIX = "https://github.com/axelsarassamit/tzclock-widget/releases/tag/"
    private const val RELEASE_DOWNLOAD_PREFIX = "https://github.com/axelsarassamit/tzclock-widget/releases/download/"
    private const val MAX_APK_BYTES = 60_000_000L
    private const val MAX_REDIRECTS = 6
    private const val PREFS_FILE = "app_updates"
    private const val DEFAULT_CHECK_INTERVAL_MS = 6 * 3_600_000L
    private val SHA256_REGEX = Regex("^[0-9a-f]{64}$")

    fun parseRelease(json: JSONObject): ReleaseInfo? {
        val tag = json.optString("tag_name", "").trim()
        val htmlUrl = json.optString("html_url", "").trim()
        if (tag.isEmpty() || !htmlUrl.startsWith(RELEASE_TAG_PREFIX)) return null
        val body = json.optString("body", "").take(20_000)

        var fallbackAsset: JSONObject? = null
        var preferredAsset: JSONObject? = null
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val state = asset.optString("state", "uploaded")
                if (state != "uploaded") continue
                val name = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "")
                if (!name.endsWith(".apk", ignoreCase = true)) continue
                if (!downloadUrl.startsWith(RELEASE_DOWNLOAD_PREFIX)) continue
                if (name.startsWith("TZClock-", ignoreCase = true)) {
                    preferredAsset = asset
                    break
                }
                if (fallbackAsset == null) fallbackAsset = asset
            }
        }

        val chosen = preferredAsset ?: fallbackAsset
        val apkUrl = chosen?.optString("browser_download_url", "")?.takeIf { it.isNotEmpty() }
        val apkName = chosen?.optString("name", "")?.takeIf { it.isNotEmpty() }
        val apkSize = chosen?.optLong("size", 0L)?.coerceAtLeast(0L) ?: 0L
        val digestRaw = chosen?.optString("digest", "").orEmpty().trim()
        val expectedSha256 = if (digestRaw.startsWith("sha256:", ignoreCase = true)) {
            digestRaw.substring(7).lowercase(Locale.ROOT).takeIf { SHA256_REGEX.matches(it) }
        } else {
            null
        }

        return ReleaseInfo(
            tag = tag,
            htmlUrl = htmlUrl,
            body = body,
            apkUrl = apkUrl,
            apkName = apkName,
            apkSizeBytes = apkSize,
            expectedSha256 = expectedSha256,
        )
    }

    /** Returns the cached latest release if newer than [BuildConfig.VERSION_NAME]. */
    fun cachedAvailableUpdate(context: Context): ReleaseInfo? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)
        val raw = prefs.getString("latest_json", null) ?: return null
        val info = runCatching { parseRelease(JSONObject(raw)) }.getOrNull() ?: return null
        return info.takeIf { FeatureRules.newer(it.tag, BuildConfig.VERSION_NAME) && it.apkUrl != null }
    }

    /**
     * Checks GitHub for a newer release at most once per [minIntervalMs] unless [force] is true.
     * Never throws; returns the newer [ReleaseInfo] if one exists, or null.
     */
    fun checkIfDue(
        context: Context,
        force: Boolean = false,
        minIntervalMs: Long = DEFAULT_CHECK_INTERVAL_MS,
        fetchJson: (String) -> JSONObject = WeatherRepository::getJson,
        now: Long = System.currentTimeMillis(),
    ): ReleaseInfo? {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)
        val lastChecked = prefs.getLong("last_checked", 0L)
        if (!force && now - lastChecked in 0 until minIntervalMs) {
            return cachedAvailableUpdate(app)
        }
        val json = runCatching { fetchJson(LATEST_RELEASE_API) }.getOrNull() ?: return cachedAvailableUpdate(app)
        val info = parseRelease(json) ?: return null
        prefs.edit()
            .putLong("last_checked", now)
            .putString("latest_json", json.toString())
            .apply()
        return info.takeIf { FeatureRules.newer(it.tag, BuildConfig.VERSION_NAME) && it.apkUrl != null }
    }

    fun isAllowedDownloadHost(host: String?): Boolean {
        val h = host?.trim()?.lowercase(Locale.ROOT) ?: return false
        if (h.isEmpty()) return false
        return h == "github.com" ||
            h == "objects.githubusercontent.com" ||
            h == "release-assets.githubusercontent.com" ||
            (h.endsWith(".githubusercontent.com") && h.length > ".githubusercontent.com".length)
    }

    fun verifySha256(actualHex: String, expectedHex: String?): Boolean {
        if (expectedHex == null) return true
        return actualHex.equals(expectedHex, ignoreCase = true)
    }

    fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (downloaded: Long, total: Long) -> Unit,
    ): File {
        val initialUrl = release.apkUrl
            ?.takeIf { it.startsWith(RELEASE_DOWNLOAD_PREFIX) }
            ?: throw IOException("No valid APK asset URL in release")

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { it.delete() }

        val tmpFile = File(updatesDir, "tzclock-update.apk.tmp")
        val finalFile = File(updatesDir, "tzclock-update.apk")

        var currentUrl = initialUrl
        var success = false
        try {
            var connection: HttpURLConnection
            var hops = 0
            while (true) {
                val uri = URI(currentUrl)
                if (!uri.scheme.equals("https", ignoreCase = true) || !isAllowedDownloadHost(uri.host)) {
                    throw IOException("Blocked untrusted download host: ${uri.host}")
                }
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty(
                        "User-Agent",
                        "TZClock/${BuildConfig.VERSION_NAME} (+https://github.com/axelsarassamit/tzclock-widget)",
                    )
                }
                val status = conn.responseCode
                if (status in 300..399) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank()) throw IOException("Redirect missing Location header")
                    hops++
                    if (hops > MAX_REDIRECTS) throw IOException("Too many redirects while downloading APK")
                    currentUrl = uri.resolve(location).toString()
                    continue
                }
                if (status != 200) {
                    conn.disconnect()
                    throw WeatherHttpFailure(status)
                }
                connection = conn
                break
            }

            try {
                val contentLength = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
                if (contentLength > MAX_APK_BYTES) {
                    throw IOException("APK exceeds maximum allowed size")
                }
                val digest = MessageDigest.getInstance("SHA-256")
                var totalRead = 0L
                var lastReported = 0L
                val header = ByteArray(4)
                var headerRead = 0

                connection.inputStream.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(16_384)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            totalRead += count
                            if (totalRead > MAX_APK_BYTES) {
                                throw IOException("APK exceeded maximum download size")
                            }
                            if (headerRead < 4) {
                                val toCopy = minOf(4 - headerRead, count)
                                System.arraycopy(buffer, 0, header, headerRead, toCopy)
                                headerRead += toCopy
                            }
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                            if (totalRead - lastReported >= 65_536L) {
                                lastReported = totalRead
                                onProgress(totalRead, contentLength)
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(totalRead, contentLength)

                if (headerRead < 4 ||
                    header[0] != 0x50.toByte() ||
                    header[1] != 0x4B.toByte() ||
                    header[2] != 0x03.toByte() ||
                    header[3] != 0x04.toByte()
                ) {
                    throw IOException("Downloaded file is not a valid APK archive")
                }

                val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
                if (!verifySha256(actualSha256, release.expectedSha256)) {
                    throw IOException("Downloaded APK failed SHA-256 verification")
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tmpFile.renameTo(finalFile)) {
                    throw IOException("Failed to finalize downloaded APK")
                }
                success = true
                return finalFile
            } finally {
                connection.disconnect()
            }
        } finally {
            if (!success && tmpFile.exists()) {
                tmpFile.delete()
            }
        }
    }
}
