package dev.axels.tzclock.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.axels.tzclock.model.DateFormatStyle
import dev.axels.tzclock.model.TempUnit
import dev.axels.tzclock.model.WidgetConfig
import dev.axels.tzclock.model.WidgetTheme
import dev.axels.tzclock.model.ZoneFormatter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WidgetEditorScreen(
    initialConfig: WidgetConfig,
    title: String,
    activeWidgetIds: List<Int> = emptyList(),
    onSelectWidgetId: ((Int) -> Unit)? = null,
    onSave: (WidgetConfig) -> Unit,
    onCancel: (() -> Unit)? = null,
    saveButtonLabel: String = "Save & Apply"
) {
    val context = LocalContext.current
    var config by remember(initialConfig.widgetId, initialConfig) { mutableStateOf(initialConfig) }
    var pickingSlot by remember { mutableStateOf<Int?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }
            }
            config = config.copy(
                theme = WidgetTheme.PHOTO,
                photoUris = uris.map { it.toString() },
                photoIndex = 0
            )
        }
    }

    Scaffold(
        containerColor = Color(0xFF070B14),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = title,
                            color = Color(0xFFF5F7FF),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "v1.5.1 · Widget #${config.widgetId}",
                            color = Color(0xFF6FE7D1),
                            fontSize = 12.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0B1220)),
                actions = {
                    if (onCancel != null) {
                        TextButton(onClick = onCancel) {
                            Text("Cancel", color = Color(0xFF9AA6C8))
                        }
                    }
                    Button(
                        onClick = { onSave(config) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF6FE7D1),
                            contentColor = Color(0xFF0B1220)
                        ),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(saveButtonLabel, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (activeWidgetIds.size > 1 && onSelectWidgetId != null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeWidgetIds.forEach { id ->
                        FilterChip(
                            selected = id == config.widgetId,
                            onClick = { onSelectWidgetId(id) },
                            label = { Text("Widget #$id") }
                        )
                    }
                }
            }

            // Live 4x2 Preview
            Widget4x2PreviewCard(config = config)

            // Theme Picker
            SectionCard(title = "Theme") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = config.theme == theme,
                            onClick = {
                                config = config.copy(
                                    theme = theme,
                                    showWeather = theme == WidgetTheme.WEATHER || config.showWeather
                                )
                            },
                            label = { Text(theme.label, fontSize = 12.sp) }
                        )
                    }
                }

                if (config.theme == WidgetTheme.PHOTO) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { photoPickerLauncher.launch(arrayOf("image/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (config.photoUris.isEmpty()) "Choose Album Photos (Using Built-In)"
                            else "${config.photoUris.size} Custom Photos Selected — Replace"
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Dimming: ${config.photoDimmingPercent}%",
                        color = Color(0xFF9AA6C8),
                        fontSize = 12.sp
                    )
                    Slider(
                        value = config.photoDimmingPercent.toFloat(),
                        onValueChange = { config = config.copy(photoDimmingPercent = it.toInt()) },
                        valueRange = 15f..80f
                    )
                }

                if (config.theme == WidgetTheme.WEATHER || config.showWeather) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Temperature Unit", color = Color(0xFFF5F7FF), fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TempUnit.entries.forEach { unit ->
                                FilterChip(
                                    selected = config.tempUnit == unit,
                                    onClick = { config = config.copy(tempUnit = unit) },
                                    label = { Text("°${unit.id}") }
                                )
                            }
                        }
                    }
                }
            }

            // Time & Date Options
            SectionCard(title = "Time & Date Format") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("24-Hour Clock", color = Color(0xFFF5F7FF), fontSize = 14.sp)
                    Switch(
                        checked = config.use24Hour,
                        onCheckedChange = { config = config.copy(use24Hour = it) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show Calendar Date", color = Color(0xFFF5F7FF), fontSize = 14.sp)
                    Switch(
                        checked = config.showDate,
                        onCheckedChange = { config = config.copy(showDate = it) }
                    )
                }
                if (config.showDate) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateFormatStyle.entries.forEach { style ->
                            FilterChip(
                                selected = config.dateFormat == style,
                                onClick = { config = config.copy(dateFormat = style) },
                                label = { Text(style.label, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }

            // Main & Secondary Cities
            SectionCard(title = "Clocks (Main + 4 World Cities)") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF141C2E))
                        .clickable { pickingSlot = -1 }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("MAIN CLOCK", color = Color(0xFF9AA6C8), fontSize = 11.sp)
                        Text(
                            text = if (config.mainZoneId == null) "Device Local Time" else ZoneFormatter.shortCityLabel(config.mainZoneId),
                            color = Color(0xFFF5F7FF),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit main timezone", tint = Color(0xFF6FE7D1))
                }

                Spacer(Modifier.height(8.dp))

                for (slot in 0..3) {
                    val zone = config.secondaryZones.getOrNull(slot)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF141C2E))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CITY ${slot + 1}", color = Color(0xFF9AA6C8), fontSize = 10.sp)
                            Text(
                                text = zone?.let { ZoneFormatter.shortCityLabel(it) } ?: "Hidden slot",
                                color = if (zone == null) Color(0xFF677494) else Color(0xFFF5F7FF),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                enabled = slot > 0,
                                onClick = {
                                    val list = config.secondaryZones.toMutableList()
                                    val tmp = list[slot - 1]
                                    list[slot - 1] = list[slot]
                                    list[slot] = tmp
                                    config = config.copy(secondaryZones = list)
                                }
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Color(0xFF9AA6C8))
                            }
                            IconButton(
                                enabled = slot < 3,
                                onClick = {
                                    val list = config.secondaryZones.toMutableList()
                                    val tmp = list[slot + 1]
                                    list[slot + 1] = list[slot]
                                    list[slot] = tmp
                                    config = config.copy(secondaryZones = list)
                                }
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Color(0xFF9AA6C8))
                            }
                            IconButton(onClick = { pickingSlot = slot }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Pick city", tint = Color(0xFF6FE7D1))
                            }
                            if (zone != null) {
                                IconButton(
                                    onClick = {
                                        val list = config.secondaryZones.toMutableList()
                                        list[slot] = null
                                        config = config.copy(secondaryZones = list)
                                    }
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear city", tint = Color(0xFFFF6B6B))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pickingSlot != null) {
        ZonePickerDialog(
            isMainSlot = pickingSlot == -1,
            onDismiss = { pickingSlot = null },
            onSelect = { zoneId ->
                val target = pickingSlot
                if (target == -1) {
                    config = config.copy(mainZoneId = zoneId)
                } else if (target != null) {
                    val list = config.secondaryZones.toMutableList()
                    while (list.size < 4) list.add(null)
                    list[target] = zoneId
                    config = config.copy(secondaryZones = list)
                }
                pickingSlot = null
            }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1524)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF1C2740), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title.uppercase(),
                color = Color(0xFF9AA6C8),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun Widget4x2PreviewCard(config: WidgetConfig) {
    val theme = config.theme
    val now = Instant.now()
    val mainZone = config.mainZoneId?.let { ZoneId.of(it) } ?: ZoneId.systemDefault()
    val pattern = if (config.use24Hour) "HH:mm" else "h:mm a"
    val formatter = DateTimeFormatter.ofPattern(pattern)
    val mainTime = now.atZone(mainZone).format(formatter)
    val subtitle = ZoneFormatter.formatDateHeader(config.mainZoneId, config.dateFormat, config.showDate, now)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(theme.cornerRadiusDp.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(theme.bgStartColor), Color(theme.bgEndColor))
                )
            )
            .border(1.dp, Color(theme.borderColor), RoundedCornerShape(theme.cornerRadiusDp.dp))
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = mainTime,
                color = Color(theme.accentColor),
                fontFamily = FontFamily.Monospace,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = Color(theme.textMutedColor),
                fontSize = 11.sp,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Color(theme.dividerColor))
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                for (i in 0..3) {
                    val z = config.secondaryZones.getOrNull(i)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = z?.let { ZoneFormatter.shortCityLabel(it) } ?: "",
                            color = Color(theme.textMutedColor),
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = z?.let { now.atZone(ZoneId.of(it)).format(formatter) } ?: "",
                            color = Color(theme.textPrimaryColor),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZonePickerDialog(
    isMainSlot: Boolean,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val allZones = remember {
        (ZoneFormatter.FAVORITE_ZONES + ZoneId.getAvailableZoneIds().sorted()).distinct()
    }
    val filtered = remember(query, allZones) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allZones else allZones.filter { it.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF121927),
        title = {
            Text(
                text = if (isMainSlot) "Main Clock Timezone" else "Pick City Timezone",
                color = Color(0xFFF5F7FF),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search city or region...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (isMainSlot) {
                    Surface(
                        color = Color(0xFF18233A),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(null) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color(0xFF6FE7D1))
                            Spacer(Modifier.width(8.dp))
                            Text("Use Device Current Timezone (Local)", color = Color(0xFF6FE7D1), fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    items(filtered.take(80)) { zoneId ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(zoneId) }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(zoneId, color = Color(0xFFF5F7FF), fontSize = 13.sp)
                        }
                        HorizontalDivider(color = Color(0xFF1E293B))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color(0xFF9AA6C8))
            }
        }
    )
}
