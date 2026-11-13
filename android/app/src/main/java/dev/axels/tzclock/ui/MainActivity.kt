package dev.axels.tzclock.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.axels.tzclock.data.WidgetPreferencesStore
import dev.axels.tzclock.model.WidgetConfig
import dev.axels.tzclock.widget.TZClockWidgetProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                val installedIds = remember {
                    manager.getAppWidgetIds(
                        ComponentName(applicationContext, TZClockWidgetProvider::class.java)
                    ).toList()
                }
                var selectedWidgetId by remember {
                    mutableStateOf(installedIds.firstOrNull() ?: 1)
                }
                var loadedConfig by remember { mutableStateOf<WidgetConfig?>(null) }

                LaunchedEffect(selectedWidgetId) {
                    loadedConfig = store.getWidgetConfig(selectedWidgetId)
                }

                val current = loadedConfig
                if (current != null) {
                    if (installedIds.isEmpty()) {
                        Surface(color = Color(0xFF070B14), modifier = Modifier.fillMaxSize()) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Add the 4×2 TZ Clock widget from your phone home-screen widget picker to pin it.",
                                        color = Color(0xFF9AA6C8),
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                WidgetEditorScreen(
                                    initialConfig = current,
                                    title = "TZ Clock Setup",
                                    onSave = { updated ->
                                        scope.launch {
                                            store.saveWidgetConfig(updated)
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Defaults saved for your next 4×2 widget",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    saveButtonLabel = "Save Defaults"
                                )
                            }
                        }
                    } else {
                        WidgetEditorScreen(
                            initialConfig = current,
                            title = "TZ Clock Companion",
                            activeWidgetIds = installedIds,
                            onSelectWidgetId = { selectedWidgetId = it },
                            onSave = { updated ->
                                scope.launch {
                                    store.saveWidgetConfig(updated)
                                    TZClockWidgetProvider.updateSingleWidget(
                                        applicationContext,
                                        manager,
                                        updated.widgetId,
                                        fetchWeatherIfNeeded = true
                                    )
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Widget #${updated.widgetId} updated",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }
                } else {
                    Surface(color = Color(0xFF070B14), modifier = Modifier.fillMaxSize()) {
                        Box(contentAlignment = Alignment.Center) {
                            Spacer(Modifier.height(1.dp))
                            Text("Loading TZ Clock...", color = Color(0xFFF5F7FF), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}
