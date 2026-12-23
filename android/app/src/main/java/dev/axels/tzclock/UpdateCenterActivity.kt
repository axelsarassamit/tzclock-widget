package dev.axels.tzclock

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import dev.axels.tzclock.data.FeatureRules
import dev.axels.tzclock.data.ReleaseInfo
import dev.axels.tzclock.data.ReleaseUpdater
import dev.axels.tzclock.data.WeatherHttpFailure
import dev.axels.tzclock.data.WeatherRepository
import dev.axels.tzclock.ui.UiChrome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class UpdateCenterActivity : AppCompatActivity() {

    private var currentRelease: ReleaseInfo? = null
    private var pendingApkFile: File? = null

    private lateinit var statusView: TextView
    private lateinit var installButton: MaterialButton
    private lateinit var progressBar: ProgressBar
    private lateinit var checkButton: MaterialButton
    private lateinit var openButton: MaterialButton

    private val unknownSourcesLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val apk = pendingApkFile ?: return@registerForActivityResult
        if (packageManager.canRequestPackageInstalls() && apk.exists()) {
            pendingApkFile = null
            launchInstaller(apk)
        } else {
            statusView.text = "Allow \"Install unknown apps\" for TZClock, then tap Install update again."
            setActionButtonsEnabled(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(24))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(getColor(R.color.screen_bg))
            addView(content)
        }
        setContentView(scroll)
        UiChrome.applyInsets(scroll)

        content.addView(TextView(this).apply {
            text = "Update Center"
            textSize = 25f
            setTextColor(getColor(R.color.text_primary))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        content.addView(TextView(this).apply {
            text = "TZClock ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}\n${BuildConfig.APPLICATION_ID}"
            textSize = 12f
            setTextColor(getColor(R.color.accent))
            setPadding(0, dp(6), 0, dp(16))
        })

        statusView = TextView(this).apply {
            text = "Checking published releases on GitHub…"
            textSize = 13f
            setTextColor(getColor(R.color.text_muted))
            setPadding(0, dp(8), 0, dp(16))
        }
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            isIndeterminate = false
            max = 100
            progress = 0
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)).apply {
                bottomMargin = dp(12)
            }
        }
        installButton = MaterialButton(this).apply {
            text = "Install update"
            isAllCaps = false
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply {
                bottomMargin = dp(8)
            }
        }
        checkButton = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Check GitHub"
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50))
        }
        openButton = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Open releases page"
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply {
                topMargin = dp(8)
            }
            setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL))) }
        }

        content.addView(statusView)
        content.addView(progressBar)
        content.addView(installButton)
        content.addView(checkButton)
        content.addView(openButton)
        content.addView(TextView(this).apply {
            text = "Updates download directly from verified GitHub releases and are verified by Android against the original publisher signature to preserve your widgets and settings.\n\nWeather: NOAA Aviation Weather Center · Open-Meteo.com · MET Norway (Yr.no) · WeatherAPI.com (optional)"
            textSize = 11f
            setTextColor(getColor(R.color.text_muted))
            setPadding(0, dp(20), 0, 0)
        })

        checkButton.setOnClickListener { checkForUpdates(autoInstall = false) }
        installButton.setOnClickListener {
            val release = currentRelease ?: return@setOnClickListener
            downloadAndInstall(release)
        }

        checkForUpdates(autoInstall = intent.getBooleanExtra(EXTRA_AUTO_INSTALL, false))
    }

    private fun setActionButtonsEnabled(enabled: Boolean) {
        checkButton.isEnabled = enabled
        installButton.isEnabled = enabled
        openButton.isEnabled = enabled
    }

    private fun checkForUpdates(autoInstall: Boolean = false) {
        setActionButtonsEnabled(false)
        installButton.visibility = View.GONE
        progressBar.visibility = View.GONE
        openButton.text = "Open releases page"
        openButton.setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL))) }
        statusView.text = "Checking…"

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = WeatherRepository.getJson(LATEST_RELEASE_API)
                    ReleaseUpdater.parseRelease(json) ?: error("Unexpected release format")
                }
            }
            setActionButtonsEnabled(true)
            result.fold({ release ->
                currentRelease = release
                val newer = FeatureRules.newer(release.tag, BuildConfig.VERSION_NAME)
                val sizeLabel = if (release.apkSizeBytes > 0L) {
                    String.format(Locale.US, " (%.1f MB)", release.apkSizeBytes / 1_048_576.0)
                } else {
                    ""
                }
                statusView.text = (if (newer) "Update available: ${release.tag}$sizeLabel" else "Up to date. Latest: ${release.tag}") +
                    "\nChecked: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date())}" +
                    if (release.body.isNotBlank()) "\n\n${release.body}" else ""

                if (newer && release.apkUrl != null) {
                    installButton.text = "Install update ${release.tag}"
                    installButton.visibility = View.VISIBLE
                    if (autoInstall) {
                        downloadAndInstall(release)
                    }
                } else {
                    installButton.visibility = View.GONE
                }
                openButton.text = "Open release ${release.tag}"
                openButton.setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.htmlUrl))) }
            }, { error ->
                statusView.text = errorMessage(error)
            })
        }
    }

    private fun downloadAndInstall(release: ReleaseInfo) {
        setActionButtonsEnabled(false)
        progressBar.visibility = View.VISIBLE
        progressBar.isIndeterminate = release.apkSizeBytes <= 0L
        progressBar.progress = 0
        statusView.text = "Starting download for ${release.tag}…"

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val apkFile = ReleaseUpdater.downloadApk(applicationContext, release) { downloaded, total ->
                        runOnUiThread {
                            if (!isDestroyed && !isFinishing) {
                                val mbDown = downloaded / 1_048_576.0
                                if (total > 0L) {
                                    val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                    val mbTotal = total / 1_048_576.0
                                    progressBar.isIndeterminate = false
                                    progressBar.progress = pct
                                    statusView.text = String.format(
                                        Locale.US,
                                        "Downloading %s… %.1f / %.1f MB (%d%%)",
                                        release.tag,
                                        mbDown,
                                        mbTotal,
                                        pct,
                                    )
                                } else {
                                    progressBar.isIndeterminate = true
                                    statusView.text = String.format(
                                        Locale.US,
                                        "Downloading %s… %.1f MB",
                                        release.tag,
                                        mbDown,
                                    )
                                }
                            }
                        }
                    }
                    val archivePkg = archivePackageName(apkFile)
                    if (archivePkg != "dev.axels.tzclock") {
                        apkFile.delete()
                        error("Downloaded APK package mismatch: $archivePkg")
                    }
                    apkFile
                }
            }

            progressBar.visibility = View.GONE
            result.fold({ apkFile ->
                setActionButtonsEnabled(true)
                launchInstaller(apkFile)
            }, { error ->
                setActionButtonsEnabled(true)
                statusView.text = "Download failed: ${error.message ?: errorMessage(error)}"
            })
        }
    }

    @Suppress("DEPRECATION")
    private fun archivePackageName(apkFile: File): String? {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageArchiveInfo(apkFile.path, PackageManager.PackageInfoFlags.of(0))
        } else {
            packageManager.getPackageArchiveInfo(apkFile.path, 0)
        }
        return info?.packageName
    }

    private fun launchInstaller(apkFile: File) {
        if (!packageManager.canRequestPackageInstalls()) {
            pendingApkFile = apkFile
            statusView.text = "Grant \"Install unknown apps\" permission for TZClock to finish installing."
            setActionButtonsEnabled(false)
            unknownSourcesLauncher.launch(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")),
            )
            return
        }
        val uri = FileProvider.getUriForFile(this, "${BuildConfig.APPLICATION_ID}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        statusView.text = "Ready to install. Confirm the update prompt to apply."
        startActivity(installIntent)
    }

    companion object {
        const val EXTRA_AUTO_INSTALL = "dev.axels.tzclock.AUTO_INSTALL"
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/axelsarassamit/tzclock-widget/releases/latest"
        private const val RELEASES_URL =
            "https://github.com/axelsarassamit/tzclock-widget/releases"

        internal fun errorMessage(error: Throwable): String = when {
            error is WeatherHttpFailure && error.status == 404 ->
                "No published public release is available (HTTP 404). The repository may be private or have no stable release yet."
            error is WeatherHttpFailure && (error.status == 403 || error.status == 429) ->
                "GitHub rate limit reached (HTTP ${error.status}). Try again later or open the releases page."
            error is WeatherHttpFailure ->
                "GitHub returned HTTP ${error.status}. Try again later or open the releases page."
            else ->
                "Could not reach GitHub. Check your internet connection and try again."
        }
    }
}
