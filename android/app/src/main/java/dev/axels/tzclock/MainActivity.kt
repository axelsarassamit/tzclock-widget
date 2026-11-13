package dev.axels.tzclock

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import dev.axels.tzclock.databinding.ActivityMainBinding
import dev.axels.tzclock.widget.WidgetRenderer
import dev.axels.tzclock.widget.Wide4x2Widget

/**
 * Simple launcher screen. Explains the single 4x2 widget and refreshes any
 * already-installed widgets when the user opens the app after changing config.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.addWidget.setOnClickListener {
            val manager = AppWidgetManager.getInstance(this)
            val requested = runCatching {
                manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(
                    ComponentName(this, Wide4x2Widget::class.java), null, null
                )
            }.getOrDefault(false)
            binding.statusText.text = if (requested) {
                getString(R.string.main_confirm_widget)
            } else {
                getString(R.string.main_widget_picker_fallback, getString(R.string.app_name))
            }
        }
        binding.updateCenter.setOnClickListener {
            startActivity(android.content.Intent(this, UpdateCenterActivity::class.java))
        }
        dev.axels.tzclock.widget.WidgetRefreshWorker.schedule(this)
        binding.refreshAll.setOnClickListener {
            refreshAllWidgets()
            binding.statusText.text = getString(R.string.main_refreshed)
        }
        binding.openConfigSample.setOnClickListener {
            // Open config on the first installed widget of any size, if present.
            val mgr = AppWidgetManager.getInstance(this)
            val kinds = listOf(
                Pair(Wide4x2Widget::class.java, WidgetRenderer.KIND_WIDE_4X2)
            )
            for ((cls, kind) in kinds) {
                val ids = mgr.getAppWidgetIds(ComponentName(this, cls))
                if (ids.isNotEmpty()) {
                    val intent = android.content.Intent(this, dev.axels.tzclock.widget.WidgetConfigActivity::class.java).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, ids[0])
                        putExtra(WidgetRenderer.EXTRA_KIND, kind)
                    }
                    startActivity(intent)
                    return@setOnClickListener
                }
            }
            binding.statusText.text = getString(R.string.main_no_widget)
        }
    }

    private fun refreshAllWidgets() {
        dev.axels.tzclock.widget.WidgetRefreshWorker.now(this)
    }
}
