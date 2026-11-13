package dev.axels.tzclock.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.axels.tzclock.data.WidgetPreferencesStore
import dev.axels.tzclock.model.WidgetConfig
import dev.axels.tzclock.widget.TZClockWidgetProvider
import kotlinx.coroutines.launch

class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val store = WidgetPreferencesStore(applicationContext)
        val manager = AppWidgetManager.getInstance(applicationContext)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF6FE7D1),
                    background = Color(0xFF070B14),
                    surface = Color(0xFF0E1524)
                )
            ) {
                val scope = rememberCoroutineScope()
                var loadedConfig by remember { mutableStateOf<WidgetConfig?>(null) }

                LaunchedEffect(appWidgetId) {
                    loadedConfig = store.getWidgetConfig(appWidgetId)
                }

                val current = loadedConfig
                if (current != null) {
                    WidgetEditorScreen(
                        initialConfig = current,
                        title = "Configure 4×2 Widget",
                        onSave = { updated ->
                            scope.launch {
                                store.saveWidgetConfig(updated)
                                TZClockWidgetProvider.updateSingleWidget(
                                    applicationContext,
                                    manager,
                                    appWidgetId,
                                    fetchWeatherIfNeeded = true
                                )
                                val resultIntent = Intent().putExtra(
                                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                                    appWidgetId
                                )
                                setResult(Activity.RESULT_OK, resultIntent)
                                finish()
                            }
                        },
                        onCancel = { finish() }
                    )
                } else {
                    Surface(color = Color(0xFF070B14), modifier = Modifier.fillMaxSize()) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Loading widget...", color = Color(0xFFF5F7FF))
                        }
                    }
                }
            }
        }
    }
}
