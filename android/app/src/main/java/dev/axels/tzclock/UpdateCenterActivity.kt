package dev.axels.tzclock

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import dev.axels.tzclock.data.FeatureRules
import dev.axels.tzclock.data.WeatherRepository
import kotlinx.coroutines.*

class UpdateCenterActivity : AppCompatActivity() {

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 32, 32, 32) }
        setContentView(ScrollView(this).apply { addView(content) })
        content.addView(TextView(this).apply { text = "Update Center"; textSize = 26f })
        content.addView(TextView(this).apply { text = "TZClock ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}\ndev.axels.tzclock" })
        val status = TextView(this).apply { text = "Check published releases on GitHub."; setPadding(0, 24, 0, 24) }
        val check = Button(this).apply { text = "Check GitHub" }
        val open = Button(this).apply { text = "Open release"; visibility = android.view.View.GONE }
        content.addView(status); content.addView(check); content.addView(open)
        content.addView(TextView(this).apply {
            text = "Only published stable releases are checked. Install updates signed by the original publisher to preserve your widgets and settings. Android verifies upgrade signatures.\n\nWeather data: Open-Meteo.com"
        })
        check.setOnClickListener {
            check.isEnabled = false; open.visibility = android.view.View.GONE; status.text = "Checking…"
            lifecycleScope.launch {
                val result = withContext(Dispatchers.IO) { runCatching {
                    WeatherRepository.getJson("https://api.github.com/repos/axelsarassamit/tzclock-widget/releases/latest")
                } }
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
                        "\nChecked: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date())}\n\n" + release.optString("body").take(20000)
                    open.visibility = android.view.View.VISIBLE
                    open.setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                }, { error ->
                    status.text = if (error.message == "HTTP 404") "No published stable release is available." else "Could not check GitHub. You may be offline or rate limited. Try again later."
                })
            }
        }
    }
}
