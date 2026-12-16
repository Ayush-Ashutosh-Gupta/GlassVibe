package com.aagstudios.glassvibe.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import com.aagstudios.glassvibe.ui.theme.icons.Layers
import com.aagstudios.glassvibe.ui.theme.icons.MusicNote
import com.aagstudios.glassvibe.ui.theme.icons.NotificationsActive
import com.aagstudios.glassvibe.ui.theme.icons.SportsEsports
import com.aagstudios.glassvibe.ui.theme.icons.Timer
import com.aagstudios.glassvibe.ui.theme.icons.Tune
import com.aagstudios.glassvibe.ui.theme.icons.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.live.GlassVibeLiveNotificationManager
import com.aagstudios.glassvibe.live.GlassVibeLiveService
import com.aagstudios.glassvibe.live.GlassVibeMediaListenerService
import com.aagstudios.glassvibe.live.GlassVibeOverlayController
import com.aagstudios.glassvibe.live.OverlayStatus
import com.aagstudios.glassvibe.live.LiveAnimationIntensity
import com.aagstudios.glassvibe.live.LiveGlassAppearance
import com.aagstudios.glassvibe.live.LivePositionPref
import com.aagstudios.glassvibe.live.LivePreferences
import com.aagstudios.glassvibe.live.LivePresentationPref
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.screens.rememberGlassUiPalette
import com.aagstudios.glassvibe.utils.HapticHelper

private val liveAccentSwatches = listOf(
    0xFF8B5CF6L,
    0xFF38BDF8L,
    0xFFF472B6L,
    0xFFFBBF24L,
    0xFF34D399L,
    0xFFFB7185L
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GlassVibeLiveCustomizationSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val dataVersion by UserPreferencesRepository.dataVersion.collectAsStateWithLifecycle()
    var prefs by remember(dataVersion) {
        mutableStateOf(UserPreferencesRepository.getLivePreferences(context))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var permRefreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permRefreshTick++
                GlassVibeLiveManager.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    var showOverlayDisclosure by remember { mutableStateOf(false) }
    var showMediaAccessDisclosure by remember { mutableStateOf(false) }
    var showNotifSettingsFallback by remember { mutableStateOf(false) }

    val notifGranted = remember(permRefreshTick) {
        GlassVibeLiveNotificationManager.hasNotificationPermission(context)
    }
    val overlayGranted = remember(permRefreshTick) {
        Settings.canDrawOverlays(context)
    }
    val mediaListenerGranted = remember(permRefreshTick) {
        GlassVibeMediaListenerService.hasNotificationListenerAccess(context)
    }
    val promotedAllowed = remember(permRefreshTick) {
        GlassVibeLiveNotificationManager.canPostPromotedNotifications(context)
    }

    val overlayStatus by GlassVibeOverlayController.overlayStatus.collectAsStateWithLifecycle()
    val serviceStartError by GlassVibeLiveService.lastStartError.collectAsStateWithLifecycle()

    fun updatePrefs(transform: (LivePreferences) -> LivePreferences) {
        val next = transform(prefs)
        prefs = next
        UserPreferencesRepository.saveLivePreferences(context, next)
        if (!next.liveOverlayOptIn) {
            GlassVibeOverlayController.dismiss(context)
        }
        GlassVibeLiveManager.refresh(context)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permRefreshTick++
        if (granted) {
            updatePrefs { it.copy(liveNotificationEnabled = true) }
        } else {
            showNotifSettingsFallback = true
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.isDark) GlassTokens.ObsidianElevated else GlassTokens.AlabasterElevated,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .testTag("live_customization_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "DYNAMIC ACTIVITY ENGINE",
                        color = palette.primaryAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        "GlassVibe Live 2.0",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        "Dynamic Island behavior, floating overlay, appearance & activity filters",
                        color = palette.textSecondary,
                        fontSize = 11.5.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.chipSurface)
                        .border(GlassTokens.Hairline, palette.cardBorder, CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("live_sheet_close"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                }
            }

            // Core Channels
            SheetSectionCard(title = "Experience & Channels", palette = palette) {
                LiveSwitchRow(
                    title = "Enable In-App Live Island",
                    subtitle = "Floating dynamic pill across all tabs",
                    checked = prefs.livePillEnabled,
                    accent = palette.primaryAccent,
                    textPrimary = palette.textPrimary,
                    textSecondary = palette.textSecondary,
                    testTag = "live_pref_pill_toggle"
                ) { next ->
                    updatePrefs { it.copy(livePillEnabled = next) }
                }

                LiveSwitchRow(
                    title = "System-Wide Floating Overlay",
                    subtitle = if (overlayGranted) "Display Over Other Apps granted" else "Requires explicit Display Over Apps opt-in",
                    checked = prefs.liveOverlayOptIn && overlayGranted,
                    accent = palette.primaryAccent,
                    textPrimary = palette.textPrimary,
                    textSecondary = palette.textSecondary,
                    testTag = "live_pref_overlay_toggle"
                ) { next ->
                    if (next && !overlayGranted) {
                        showOverlayDisclosure = true
                    } else {
                        updatePrefs { it.copy(liveOverlayOptIn = next) }
                    }
                }

                LiveSwitchRow(
                    title = "Live Ongoing Notifications",
                    subtitle = when {
                        Build.VERSION.SDK_INT >= 36 && promotedAllowed -> "Android 16 Promoted Live Updates ready"
                        Build.VERSION.SDK_INT >= 36 -> "Tap below to allow Promoted Live Updates"
                        notifGranted -> "Chronometer & transport notification active"
                        else -> "Requires notification permission"
                    },
                    checked = prefs.liveNotificationEnabled && notifGranted,
                    accent = palette.primaryAccent,
                    textPrimary = palette.textPrimary,
                    textSecondary = palette.textSecondary,
                    testTag = "live_pref_notif_toggle"
                ) { next ->
                    if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        updatePrefs { it.copy(liveNotificationEnabled = next) }
                    }
                }

                if (Build.VERSION.SDK_INT >= 36 && prefs.liveNotificationEnabled && !promotedAllowed) {
                    GlassActionChip(
                        label = "Allow Android 16 Promoted Live Updates",
                        icon = Icons.Default.NotificationsActive,
                        accent = palette.primaryAccent,
                        onClick = {
                            runCatching {
                                val intent = Intent("android.settings.MANAGE_APP_PROMOTED_NOTIFICATIONS").apply {
                                    data = Uri.parse("package:${context.packageName}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        }
                    )
                }

                // Media Session Metadata Access
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(GlassTokens.RadiusControl))
                        .background(palette.chipSurface)
                        .border(GlassTokens.Hairline, palette.cardBorder, RoundedCornerShape(GlassTokens.RadiusControl))
                        .clickable {
                            if (mediaListenerGranted) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            } else {
                                showMediaAccessDisclosure = true
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("live_media_access_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Music Track Metadata Access", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                if (mediaListenerGranted) "Connected — shows real track title, artist & art"
                                else "Optional — reads MediaSession track & artwork locally",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text(
                        if (mediaListenerGranted) "Active" else "Enable",
                        color = if (mediaListenerGranted) palette.secondaryAccent else palette.primaryAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                }

                val diagnosticMsg = when (val st = overlayStatus) {
                    is OverlayStatus.Error -> "Floating overlay failed: ${st.message}"
                    is OverlayStatus.PermissionRequired -> if (prefs.liveOverlayOptIn) "Display Over Other Apps permission is pending." else null
                    else -> serviceStartError?.let { "Live foreground service issue: $it" }
                }
                if (!diagnosticMsg.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GlassTokens.RadiusControl))
                            .background(palette.primaryAccent.copy(alpha = 0.14f))
                            .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(GlassTokens.RadiusControl))
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                            .testTag("live_diagnostic_banner"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = diagnosticMsg,
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        TextButton(onClick = { GlassVibeLiveManager.refresh(context) }) {
                            Text("Retry", color = palette.primaryAccent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Behavior & Position
            SheetSectionCard(title = "Behavior & Positioning", palette = palette) {
                Text("Default Presentation Mode", color = palette.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                GlassSegmentedControl(
                    options = LivePresentationPref.entries.map { it.label },
                    selectedIndex = LivePresentationPref.entries.indexOf(prefs.presentationPref),
                    onSelect = { idx ->
                        HapticHelper.click(context)
                        updatePrefs { it.copy(presentationPref = LivePresentationPref.entries[idx]) }
                    },
                    accent = palette.primaryAccent,
                    testTagPrefix = "live_pres_pref"
                )

                LiveSwitchRow(
                    title = "Auto-Expand on Key Events",
                    subtitle = "Briefly expand on Focus completion, charger plug-in, or new tracks",
                    checked = prefs.autoExpandOnEvents,
                    accent = palette.primaryAccent,
                    textPrimary = palette.textPrimary,
                    textSecondary = palette.textSecondary,
                    testTag = "live_pref_auto_expand"
                ) { next ->
                    updatePrefs { it.copy(autoExpandOnEvents = next) }
                }

                Text("Floating Overlay Placement", color = palette.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LivePositionPref.entries.forEach { pos ->
                        GlassActionChip(
                            label = pos.label,
                            accent = palette.primaryAccent,
                            selected = prefs.positionPref == pos,
                            onClick = {
                                HapticHelper.click(context)
                                updatePrefs { it.copy(positionPref = pos) }
                            },
                            modifier = Modifier.testTag("live_pos_${pos.name.lowercase()}")
                        )
                    }
                }
            }

            // Glass Style, Accent & Motion
            SheetSectionCard(title = "Visual Style & Motion", palette = palette) {
                Text("Glass Material", color = palette.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveGlassAppearance.entries.forEach { app ->
                        GlassActionChip(
                            label = app.label,
                            accent = palette.primaryAccent,
                            selected = prefs.glassAppearance == app,
                            onClick = {
                                HapticHelper.click(context)
                                updatePrefs { it.copy(glassAppearance = app) }
                            },
                            modifier = Modifier.testTag("live_glass_${app.name.lowercase()}")
                        )
                    }
                }

                Text("Island Accent Color", color = palette.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassActionChip(
                        label = "Theme",
                        accent = palette.primaryAccent,
                        selected = prefs.accentArgb == null,
                        onClick = {
                            HapticHelper.click(context)
                            updatePrefs { it.copy(accentArgb = null) }
                        }
                    )
                    liveAccentSwatches.forEach { argb ->
                        val selected = prefs.accentArgb == argb
                        val swatchColor = Color(argb)
                        val swatchLum = swatchColor.red * 0.299f + swatchColor.green * 0.587f + swatchColor.blue * 0.114f
                        Box(
                            modifier = Modifier
                                .size(if (selected) 32.dp else 26.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) palette.textPrimary else palette.cardBorder,
                                    shape = CircleShape
                                )
                                .clickable {
                                    HapticHelper.click(context)
                                    updatePrefs { it.copy(accentArgb = argb) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (swatchLum > 0.55f) Color(0xFF070707) else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Text("Animation Intensity", color = palette.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                GlassSegmentedControl(
                    options = LiveAnimationIntensity.entries.map { it.label },
                    selectedIndex = LiveAnimationIntensity.entries.indexOf(prefs.animationIntensity),
                    onSelect = { idx ->
                        HapticHelper.click(context)
                        updatePrefs { it.copy(animationIntensity = LiveAnimationIntensity.entries[idx]) }
                    },
                    accent = palette.primaryAccent,
                    testTagPrefix = "live_anim_intensity"
                )

                LiveSwitchRow(
                    title = "Tactile Haptics",
                    subtitle = "Subtle pulses on expansion and state milestones",
                    checked = prefs.hapticsEnabled,
                    accent = palette.primaryAccent,
                    textPrimary = palette.textPrimary,
                    textSecondary = palette.textSecondary
                ) { next ->
                    updatePrefs { it.copy(hapticsEnabled = next) }
                }
            }

            // Activity Visibility Filters
            SheetSectionCard(title = "Visible Activity Types", palette = palette) {
                ActivityToggleRow("Focus Timer", Icons.Default.Timer, prefs.showFocus, palette) { next ->
                    updatePrefs { it.copy(showFocus = next) }
                }
                ActivityToggleRow("Stopwatch & Laps", Icons.Default.Tune, prefs.showStopwatch, palette) { next ->
                    updatePrefs { it.copy(showStopwatch = next) }
                }
                ActivityToggleRow("Arcade & Aqua Games", Icons.Default.SportsEsports, prefs.showGames, palette) { next ->
                    updatePrefs { it.copy(showGames = next) }
                }
                ActivityToggleRow("Music & Audio Sessions", Icons.Default.MusicNote, prefs.showMusic, palette) { next ->
                    updatePrefs { it.copy(showMusic = next) }
                }
                ActivityToggleRow("Charging & Battery Telemetry", Icons.Default.BatteryChargingFull, prefs.showCharging, palette) { next ->
                    updatePrefs { it.copy(showCharging = next) }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showOverlayDisclosure) {
        AlertDialog(
            onDismissRequest = { showOverlayDisclosure = false },
            containerColor = if (palette.isDark) GlassTokens.ObsidianElevated else GlassTokens.AlabasterElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Enable Floating Dynamic Overlay?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "GlassVibe uses Display Over Other Apps only when enabled to float your active Focus timer, Stopwatch, Music, Game, or Charging island above other apps. " +
                        "Positioning automatically respects your display cutout and screen bounds."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showOverlayDisclosure = false
                    updatePrefs { it.copy(liveOverlayOptIn = true) }
                    if (!Settings.canDrawOverlays(context)) {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayDisclosure = false }) {
                    Text("Not Now")
                }
            }
        )
    }

    if (showMediaAccessDisclosure) {
        AlertDialog(
            onDismissRequest = { showMediaAccessDisclosure = false },
            containerColor = if (palette.isDark) GlassTokens.ObsidianElevated else GlassTokens.AlabasterElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Allow Media Session Access?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Android requires Notification Access so GlassVibe can read active media playback controllers (track title, artist, album art, duration, and Play/Pause/Skip controls). " +
                        "GlassVibe never reads, stores, or transmits your personal notifications or messages."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showMediaAccessDisclosure = false
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMediaAccessDisclosure = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showNotifSettingsFallback) {
        AlertDialog(
            onDismissRequest = { showNotifSettingsFallback = false },
            containerColor = if (palette.isDark) GlassTokens.ObsidianElevated else GlassTokens.AlabasterElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Enable Notifications in Settings", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Notification permission was denied. Open App Settings -> Notifications to allow GlassVibe Live ongoing updates."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showNotifSettingsFallback = false
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }) {
                    Text("Open App Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotifSettingsFallback = false }) {
                    Text("Not Now")
                }
            }
        )
    }
}

@Composable
private fun SheetSectionCard(
    title: String,
    palette: com.aagstudios.glassvibe.ui.screens.GlassUiPalette,
    content: @Composable () -> Unit
) {
    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = GlassTokens.RadiusCard,
        elevation = 4.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Layers, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(16.dp))
                Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            content()
        }
    }
}

@Composable
private fun LiveSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = textSecondary, fontSize = 11.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = accent,
                checkedTrackColor = accent.copy(alpha = 0.42f)
            )
        )
    }
}

@Composable
private fun ActivityToggleRow(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    palette: com.aagstudios.glassvibe.ui.screens.GlassUiPalette,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
            Text(title, color = palette.textPrimary, fontWeight = FontWeight.Medium, fontSize = 13.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.primaryAccent,
                checkedTrackColor = palette.primaryAccent.copy(alpha = 0.42f)
            )
        )
    }
}
