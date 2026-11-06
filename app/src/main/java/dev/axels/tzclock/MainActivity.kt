package dev.axels.tzclock

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import dev.axels.tzclock.databinding.ActivityMainBinding
import dev.axels.tzclock.widget.Tall2x4Widget
import dev.axels.tzclock.widget.WidgetRenderer
import dev.axels.tzclock.widget.Wide4x1Widget
import dev.axels.tzclock.widget.Wide4x2Widget

/**
 * Simple launcher screen. Explains the three widget sizes and refreshes any
 * already-installed widgets when the user opens the app after changing config.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.refreshAll.setOnClickListener {
            refreshAllWidgets()
            binding.statusText.text = getString(R.string.main_refreshed)
        }

        binding.openConfigSample.setOnClickListener {
            // Open config on the first installed widget of any size, if present.
            val mgr = AppWidgetManager.getInstance(this)
            val kinds = listOf(
                Triple(Wide4x2Widget::class.java, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetRenderer.KIND_WIDE_4X2),
                Triple(Wide4x1Widget::class.java, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetRenderer.KIND_WIDE_4X1),
                Triple(Tall2x4Widget::class.java, AppWidgetManager.INVALID_APPWIDGET_ID, WidgetRenderer.KIND_TALL_2X4),
            )
            for ((cls, _, kind) in kinds) {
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
        WidgetRenderer.updateAll(this)
    }
}
