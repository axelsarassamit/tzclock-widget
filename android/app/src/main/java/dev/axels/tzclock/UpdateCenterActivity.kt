package dev.axels.tzclock

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import dev.axels.tzclock.data.FeatureRules
import dev.axels.tzclock.data.WeatherHttpFailure
import dev.axels.tzclock.data.WeatherRepository
import dev.axels.tzclock.ui.UiChrome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UpdateCenterActivity : AppCompatActivity() {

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
        val status = TextView(this).apply {
            text = "Check published stable releases on GitHub."
            textSize = 13f
            setTextColor(getColor(R.color.text_muted))
            setPadding(0, dp(8), 0, dp(16))
        }
        val check = MaterialButton(this).apply {
            text = "Check GitHub"
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50))
        }
        val open = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Open releases page"
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply {
                topMargin = dp(8)
            }
            setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL))) }
        }
        content.addView(status)
        content.addView(check)
        content.addView(open)
        content.addView(TextView(this).apply {
            text = "Only published stable releases are checked. Install updates signed by the original publisher to preserve your widgets and settings. Android verifies upgrade signatures.\n\nWeather observations: NOAA Aviation Weather Center\nForecast fallback: Open-Meteo.com"
            textSize = 11f
            setTextColor(getColor(R.color.text_muted))
            setPadding(0, dp(20), 0, 0)
        })

        check.setOnClickListener {
            check.isEnabled = false
            open.text = "Open releases page"
            open.setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL))) }
            status.text = "Checking…"
            lifecycleScope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        WeatherRepository.getJson("https://api.github.com/repos/axelsarassamit/tzclock-widget/releases/latest")
                    }
                }
                check.isEnabled = true
                result.fold({ release ->
                    val tag = release.getString("tag_name")
                    val url = release.getString("html_url")
                    if (!url.startsWith("https://github.com/axelsarassamit/tzclock-widget/releases/tag/")) {
                        status.text = "Unexpected release link. Please check the repository directly."
                        return@fold
                    }
                    val newer = FeatureRules.newer(tag, BuildConfig.VERSION_NAME)
                    status.text = (if (newer) "Update available: $tag" else "No newer stable version. Latest: $tag") +
                        "\nChecked: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date())}\n\n" +
                        release.optString("body").take(20000)
                    open.text = "Open release $tag"
                    open.setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                }, { error ->
                    status.text = errorMessage(error)
                })
            }
        }
    }

    companion object {
        private const val RELEASES_URL = "https://github.com/axelsarassamit/tzclock-widget/releases"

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
