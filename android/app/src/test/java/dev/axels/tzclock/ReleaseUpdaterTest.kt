package dev.axels.tzclock

import dev.axels.tzclock.data.ReleaseUpdater
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ReleaseUpdaterTest {

    private val validSha = "03e4dbd7aa1f4cdf8baf326b5182bdd3691e653cdad44fcabc394c39772a7e77"

    @Test fun parseReleaseExtractsApkAssetAndDigest() {
        val json = JSONObject()
            .put("tag_name", "v1.8.1")
            .put("html_url", "https://github.com/axelsarassamit/tzclock-widget/releases/tag/v1.8.1")
            .put("body", "In-app updates and improved weather.")
            .put(
                "assets",
                JSONArray().put(
                    JSONObject()
                        .put("name", "TZClock-v1.8.1-release.apk")
                        .put("state", "uploaded")
                        .put("size", 5212999L)
                        .put("digest", "sha256:$validSha")
                        .put("browser_download_url", "https://github.com/axelsarassamit/tzclock-widget/releases/download/v1.8.1/TZClock-v1.8.1-release.apk"),
                ),
            )

        val info = ReleaseUpdater.parseRelease(json)
        assertNotNull(info)
        info!!
        assertEquals("v1.8.1", info.tag)
        assertEquals("https://github.com/axelsarassamit/tzclock-widget/releases/tag/v1.8.1", info.htmlUrl)
        assertEquals(
            "https://github.com/axelsarassamit/tzclock-widget/releases/download/v1.8.1/TZClock-v1.8.1-release.apk",
            info.apkUrl,
        )
        assertEquals("TZClock-v1.8.1-release.apk", info.apkName)
        assertEquals(5212999L, info.apkSizeBytes)
        assertEquals(validSha, info.expectedSha256)
    }

    @Test fun parseReleaseRejectsUntrustedUrlsAndNonApkAssets() {
        val badReleaseUrl = JSONObject()
            .put("tag_name", "v1.8.1")
            .put("html_url", "https://evil.example.com/releases/tag/v1.8.1")
        assertNull(ReleaseUpdater.parseRelease(badReleaseUrl))

        val untrustedAsset = JSONObject()
            .put("tag_name", "v1.8.1")
            .put("html_url", "https://github.com/axelsarassamit/tzclock-widget/releases/tag/v1.8.1")
            .put(
                "assets",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("name", "notes.txt")
                            .put("state", "uploaded")
                            .put("browser_download_url", "https://github.com/axelsarassamit/tzclock-widget/releases/download/v1.8.1/notes.txt"),
                    )
                    .put(
                        JSONObject()
                            .put("name", "TZClock-v1.8.1-release.apk")
                            .put("state", "uploaded")
                            .put("browser_download_url", "https://evil.example.com/TZClock.apk"),
                    ),
            )
        val info = ReleaseUpdater.parseRelease(untrustedAsset)!!
        assertNull(info.apkUrl)
    }

    @Test fun allowedDownloadHostsOnlyPermitGitHubDomains() {
        assertTrue(ReleaseUpdater.isAllowedDownloadHost("github.com"))
        assertTrue(ReleaseUpdater.isAllowedDownloadHost("objects.githubusercontent.com"))
        assertTrue(ReleaseUpdater.isAllowedDownloadHost("release-assets.githubusercontent.com"))
        assertTrue(ReleaseUpdater.isAllowedDownloadHost("RELEASE-ASSETS.GITHUBUSERCONTENT.COM"))

        assertFalse(ReleaseUpdater.isAllowedDownloadHost(null))
        assertFalse(ReleaseUpdater.isAllowedDownloadHost(""))
        assertFalse(ReleaseUpdater.isAllowedDownloadHost("githubusercontent.com"))
        assertFalse(ReleaseUpdater.isAllowedDownloadHost("evil-github.com"))
        assertFalse(ReleaseUpdater.isAllowedDownloadHost("example.com"))
    }

    @Test fun verifySha256ValidatesExactMatchCaseInsensitively() {
        assertTrue(ReleaseUpdater.verifySha256(validSha, validSha))
        assertTrue(ReleaseUpdater.verifySha256(validSha.uppercase(), validSha))
        assertTrue(ReleaseUpdater.verifySha256(validSha, null))
        assertFalse(ReleaseUpdater.verifySha256("0".repeat(64), validSha))
    }
}
