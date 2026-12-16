package com.aagstudios.glassvibe.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import com.aagstudios.glassvibe.ui.theme.icons.MyLocation
import com.aagstudios.glassvibe.ui.theme.icons.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.model.PersonalCardInfo
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.repository.NetworkDataRepository
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.components.GlassActionChip
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.appleGlassSurface
import com.aagstudios.glassvibe.ui.components.tabular
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.aagstudios.glassvibe.ui.screens.GlassUiPalette
import com.aagstudios.glassvibe.ui.screens.rememberGlassUiPalette
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker
import kotlinx.coroutines.launch

/**
 * Contextual real-data editor inside Customization Studio for Weather city/GPS,
 * Photo Picker (Play Policy compliant zero-permission PickVisualMedia), Notes/Todo/Countdown,
 * and App Launcher shortcuts.
 */
@Composable
fun WidgetContextualDataEditor(widget: WidgetItem) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val scope = rememberCoroutineScope()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            UserPreferencesRepository.saveCustomPhotoFromUri(context, uri)
            GlassWidgetFlowTicker.updateAllWidgets(context)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? LocationManager
                @Suppress("MissingPermission")
                val loc = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    ?: lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                if (loc != null) {
                    NetworkDataRepository.updateWeatherFromCoordinates(context, loc.latitude, loc.longitude)
                    GlassWidgetFlowTicker.updateAllWidgets(context)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .appleGlassSurface(
                cornerRadius = GlassTokens.RadiusTile,
                isDark = palette.isDark,
                accentTint = palette.primaryAccent,
                elevation = 3.dp
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "WIDGET CONTENT & DATA",
                color = palette.primaryAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.0.sp
            )
        }

        val actionTextColor = if (palette.isDark) Color(0xFF070707) else Color.White

        when {
            widget.category == WidgetCategory.WEATHER -> {
                var cityInput by remember { mutableStateOf(UserPreferencesRepository.getWeatherCity(context)) }
                var statusText by remember { mutableStateOf("") }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        label = { Text("City Name", fontSize = 11.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(GlassTokens.RadiusControl),
                        modifier = Modifier.weight(1f),
                        colors = studioFieldColors(palette)
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                statusText = "Updating..."
                                val info = NetworkDataRepository.fetchWeatherForCity(context, cityInput)
                                val ok = info.isConfigured && !info.isStaleOrOffline && info.temperatureC != null
                                statusText = if (ok) "Weather updated (${info.cityName})!" else "Offline or city not found"
                                GlassWidgetFlowTicker.updateAllWidgets(context)
                            }
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(GlassTokens.RadiusControl),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                    ) { Text("Set", color = actionTextColor, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    IconButton(
                        modifier = Modifier.size(48.dp),
                        onClick = {
                            val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasLoc) {
                                scope.launch {
                                    val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? LocationManager
                                    @Suppress("MissingPermission")
                                    val loc = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                                        ?: lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                                    if (loc != null) {
                                        NetworkDataRepository.updateWeatherFromCoordinates(context, loc.latitude, loc.longitude)
                                        statusText = "Updated via Coarse Location"
                                        GlassWidgetFlowTicker.updateAllWidgets(context)
                                    } else {
                                        statusText = "No recent location cached; enter city name."
                                    }
                                }
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        }
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Use approximate location", tint = palette.primaryAccent)
                    }
                }
                if (statusText.isNotEmpty()) {
                    Text(statusText, color = palette.textSecondary, fontSize = 11.sp)
                }
            }

            widget.id == "life_photo_frame" || widget.id == "life_photo_spotlight" || widget.id == "deco_transparent_photo" -> {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(GlassTokens.RadiusControl),
                    border = BorderStroke(GlassTokens.ThinStroke, palette.cardBorder)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = palette.primaryAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose Photo via Android Photo Picker", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            widget.id == "prod_quick_notes" || widget.id == "prod_note_card" || widget.id == "prod_pinned_note" -> {
                var noteText by remember { mutableStateOf(UserPreferencesRepository.getQuickNote(context)) }
                var notePinned by remember { mutableStateOf(UserPreferencesRepository.getNotePinned(context)) }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = {
                        noteText = it
                        UserPreferencesRepository.setQuickNote(context, it)
                        GlassWidgetFlowTicker.updateAllWidgets(context)
                    },
                    label = { Text("Sticky Note Text", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = studioFieldColors(palette)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin note", color = palette.textPrimary, fontSize = 12.sp)
                    Switch(
                        checked = notePinned,
                        onCheckedChange = {
                            notePinned = it
                            UserPreferencesRepository.saveNotePinned(context, it)
                            GlassWidgetFlowTicker.updateAllWidgets(context)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.primaryAccent
                        )
                    )
                }
            }

            widget.id == "prod_todo" || widget.id == "prod_next_task" -> {
                var newTask by remember { mutableStateOf("") }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTask,
                        onValueChange = { newTask = it },
                        label = { Text("Add Task", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = studioFieldColors(palette)
                    )
                    IconButton(
                        modifier = Modifier.size(48.dp),
                        onClick = {
                            if (newTask.isNotBlank()) {
                                UserPreferencesRepository.addTodo(context, newTask)
                                newTask = ""
                                GlassWidgetFlowTicker.updateAllWidgets(context)
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add task", tint = palette.primaryAccent)
                    }
                }
            }

            widget.id == "clock_countdown" || widget.id == "prod_countdown_event" -> {
                val cur = UserPreferencesRepository.getCountdown(context)
                var label by remember { mutableStateOf(cur.label) }
                var days by remember { mutableStateOf(cur.daysRemaining().toString()) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Milestone", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = studioFieldColors(palette)
                    )
                    OutlinedTextField(
                        value = days,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) days = it },
                        label = { Text("Days", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.width(76.dp),
                        textStyle = LocalTextStyle.current.tabular(),
                        colors = studioFieldColors(palette)
                    )
                    Button(
                        onClick = {
                            val d = days.toIntOrNull()?.coerceIn(0, 3650) ?: 14
                            val targetMs = System.currentTimeMillis() + d * 86_400_000L
                            UserPreferencesRepository.setCountdown(context, label, targetMs)
                            GlassWidgetFlowTicker.updateAllWidgets(context)
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(GlassTokens.RadiusControl),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                    ) { Text("Save", color = actionTextColor, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }

            widget.id == "life_app_launcher" || widget.id == "life_quick_shortcuts" -> {
                val installedApps = remember { RealSystemDataProvider.queryInstalledLaunchableApps(context) }
                var selectedShortcuts by remember { mutableStateOf(UserPreferencesRepository.getShortcuts(context)) }
                Text(
                    text = "Select up to 3 Quick Launch Apps (${selectedShortcuts.size}/3)",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    style = LocalTextStyle.current.tabular()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    installedApps.take(18).forEach { app ->
                        val selected = selectedShortcuts.any { it.packageName == app.packageName }
                        GlassActionChip(
                            label = app.label,
                            accent = palette.primaryAccent,
                            selected = selected,
                            onClick = {
                                val nextList: List<InstalledAppShortcut> = if (selected) {
                                    selectedShortcuts.filterNot { it.packageName == app.packageName }
                                } else {
                                    (selectedShortcuts + app).takeLast(3)
                                }
                                selectedShortcuts = nextList
                                UserPreferencesRepository.setShortcuts(context, nextList)
                                GlassWidgetFlowTicker.updateAllWidgets(context)
                            }
                        )
                    }
                }
            }

            widget.id == "life_personal_info" -> {
                val cur = remember { UserPreferencesRepository.getPersonalCard(context) }
                var displayName by remember { mutableStateOf(cur.displayName) }
                var roleTitle by remember { mutableStateOf(cur.roleTitle) }
                var statusBadge by remember { mutableStateOf(cur.statusBadge) }
                var savedNote by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = studioFieldColors(palette)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = roleTitle,
                        onValueChange = { roleTitle = it },
                        label = { Text("Subtitle / Role", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = studioFieldColors(palette)
                    )
                    OutlinedTextField(
                        value = statusBadge,
                        onValueChange = { statusBadge = it },
                        label = { Text("Badge", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.width(108.dp),
                        colors = studioFieldColors(palette)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(savedNote, color = palette.secondaryAccent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Button(
                        onClick = {
                            UserPreferencesRepository.savePersonalCard(
                                context,
                                PersonalCardInfo(
                                    displayName = displayName.ifBlank { "GlassVibe User" },
                                    roleTitle = roleTitle.ifBlank { "Creative Explorer" },
                                    statusBadge = statusBadge.ifBlank { "In Flow" }
                                )
                            )
                            GlassWidgetFlowTicker.updateAllWidgets(context)
                            savedNote = "Personal card updated!"
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(GlassTokens.RadiusControl),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                    ) { Text("Save Card", color = actionTextColor, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }

            widget.id == "prod_reminder_card" || widget.id == "prod_reminder_list" -> {
                var reminders by remember { mutableStateOf(UserPreferencesRepository.getReminders(context)) }
                var reminderTitle by remember { mutableStateOf("") }
                var reminderTime by remember { mutableStateOf("18:00") }
                val dueFormat = remember { SimpleDateFormat("EEE h:mm a", Locale.getDefault()) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    reminders.take(6).forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (item.dueAtMs > 0L) dueFormat.format(java.util.Date(item.dueAtMs)) else "No time set",
                                    color = palette.textSecondary,
                                    fontSize = 10.sp
                                )
                            }
                            Switch(
                                checked = item.isDone,
                                onCheckedChange = {
                                    UserPreferencesRepository.toggleReminder(context, item.id)
                                    reminders = UserPreferencesRepository.getReminders(context)
                                    GlassWidgetFlowTicker.updateAllWidgets(context)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = palette.primaryAccent
                                )
                            )
                            OutlinedButton(
                                onClick = {
                                    val remaining = UserPreferencesRepository.getReminders(context)
                                        .filterNot { it.id == item.id || (item.id == "legacy" && it.id == "legacy") }
                                    UserPreferencesRepository.saveReminders(context, remaining)
                                    reminders = UserPreferencesRepository.getReminders(context)
                                    GlassWidgetFlowTicker.updateAllWidgets(context)
                                },
                                shape = RoundedCornerShape(GlassTokens.RadiusControl),
                                border = BorderStroke(GlassTokens.ThinStroke, palette.cardBorder)
                            ) { Text("Remove", color = palette.textSecondary, fontSize = 10.sp) }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = reminderTitle,
                            onValueChange = { reminderTitle = it },
                            label = { Text("Reminder Title", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = studioFieldColors(palette)
                        )
                        OutlinedTextField(
                            value = reminderTime,
                            onValueChange = { reminderTime = it },
                            label = { Text("HH:mm", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.width(88.dp),
                            colors = studioFieldColors(palette)
                        )
                        IconButton(
                            modifier = Modifier.size(48.dp),
                            onClick = {
                                if (reminderTitle.isNotBlank()) {
                                    val due = parseReminderTime(reminderTime)
                                    UserPreferencesRepository.addReminder(context, reminderTitle, due)
                                    reminderTitle = ""
                                    reminders = UserPreferencesRepository.getReminders(context)
                                    GlassWidgetFlowTicker.updateAllWidgets(context)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add reminder", tint = palette.primaryAccent)
                        }
                    }
                }
            }

            else -> {
                Text(
                    text = widget.requiresPermissionHint ?: "Powered live by real Android device sensors & system telemetry.",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun studioFieldColors(palette: GlassUiPalette) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = palette.primaryAccent,
    unfocusedBorderColor = palette.cardBorder,
    focusedTextColor = palette.textPrimary,
    unfocusedTextColor = palette.textPrimary,
    focusedLabelColor = palette.primaryAccent,
    unfocusedLabelColor = palette.textSecondary,
    cursorColor = palette.primaryAccent
)

private fun parseReminderTime(raw: String): Long {
    val match = Regex("^(\\d{1,2}):(\\d{2})$").find(raw.trim()) ?: return 0L
    val hour = match.groupValues[1].toIntOrNull() ?: return 0L
    val minute = match.groupValues[2].toIntOrNull() ?: return 0L
    if (hour !in 0..23 || minute !in 0..59) return 0L
    val nowMs = System.currentTimeMillis()
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMs
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (cal.timeInMillis <= nowMs) cal.add(Calendar.DAY_OF_YEAR, 1)
    return cal.timeInMillis
}
