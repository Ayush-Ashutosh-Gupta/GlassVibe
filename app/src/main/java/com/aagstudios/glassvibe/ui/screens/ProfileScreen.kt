package com.aagstudios.glassvibe.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.VolumeUp
import com.aagstudios.glassvibe.ui.theme.icons.Bookmark
import androidx.compose.material.icons.filled.Check
import com.aagstudios.glassvibe.ui.theme.icons.DarkMode
import com.aagstudios.glassvibe.ui.theme.icons.EmojiEvents
import com.aagstudios.glassvibe.ui.theme.icons.LightMode
import com.aagstudios.glassvibe.ui.theme.icons.LocalFireDepartment
import com.aagstudios.glassvibe.ui.theme.icons.NightsStay
import com.aagstudios.glassvibe.ui.theme.icons.NotificationsActive
import com.aagstudios.glassvibe.ui.theme.icons.Palette
import com.aagstudios.glassvibe.ui.theme.icons.Security
import com.aagstudios.glassvibe.ui.theme.icons.Speed
import com.aagstudios.glassvibe.ui.theme.icons.Tune
import com.aagstudios.glassvibe.ui.theme.icons.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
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
import com.aagstudios.glassvibe.model.PerformanceMode
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.repository.AchievementsRepository
import com.aagstudios.glassvibe.repository.GameProgressRepository
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.widgets.toArgbInt
import com.aagstudios.glassvibe.ui.components.AppleGlassCard
import com.aagstudios.glassvibe.ui.components.GlassActionChip
import com.aagstudios.glassvibe.ui.components.GlassSectionHeader
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.GlassVibeLiveCustomizationSheet
import com.aagstudios.glassvibe.ui.components.tabular
import com.aagstudios.glassvibe.ui.theme.AppThemeChoice
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.ui.theme.ThemeModeChoice
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.RealSystemDataState

@Composable
fun ProfileScreen(
    liveSystemData: RealSystemDataState,
    favoriteIds: Set<String>,
    installedCount: Int,
    onOpenWidgetEditor: (WidgetItem) -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenAmbient: () -> Unit
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
    val perfMode by ThemeManager.performanceMode.collectAsStateWithLifecycle()
    val isDark by ThemeManager.isDarkMode.collectAsStateWithLifecycle()
    val paletteChoice by ThemeManager.paletteChoice.collectAsStateWithLifecycle()
    val themeMode by ThemeManager.themeMode.collectAsStateWithLifecycle()
    val dataVersion by UserPreferencesRepository.dataVersion.collectAsStateWithLifecycle()
    val progressVersion by GameProgressRepository.progressVersion.collectAsStateWithLifecycle()

    val allStats = remember(progressVersion) { GameProgressRepository.getAllStats(context) }
    val totalPlayed = remember(allStats) { allStats.values.sumOf { it.gamesPlayed } }
    val totalWins = remember(allStats) { allStats.values.sumOf { it.wins } }
    val streak = remember(dataVersion, progressVersion) { UserPreferencesRepository.getDailyStreak(context) }
    val achievements = remember(dataVersion, progressVersion, installedCount, favoriteIds) {
        AchievementsRepository.getAchievements(context)
    }
    val unlockedCount = remember(achievements) { achievements.count { it.unlocked } }
    val favoriteWidgets = remember(favoriteIds) {
        favoriteIds.mapNotNull { WidgetCatalogRepository.findById(it) }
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

    var soundOn by remember(progressVersion) { mutableStateOf(GameProgressRepository.isSoundEnabled(context)) }
    var hapticsOn by remember(progressVersion) { mutableStateOf(GameProgressRepository.isHapticsEnabled(context)) }
    var liveNotifEnabled by remember(dataVersion) { mutableStateOf(UserPreferencesRepository.isLiveNotificationEnabled(context)) }
    var liveOverlayOptIn by remember(dataVersion) { mutableStateOf(UserPreferencesRepository.isLiveOverlayOptIn(context)) }
    var showOverlayDisclosure by remember { mutableStateOf(false) }
    var showLiveCustomizationSheet by remember { mutableStateOf(false) }
    var showMediaAccessDisclosure by remember { mutableStateOf(false) }
    var deniedPermPrompt by remember { mutableStateOf<Pair<String, String>?>(null) }

    val calendarGranted = remember(permRefreshTick) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }
    val activityGranted = remember(permRefreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }
    val notifGranted = remember(permRefreshTick) {
        GlassVibeLiveNotificationManager.hasNotificationPermission(context)
    }
    val overlayGranted = remember(permRefreshTick) {
        Settings.canDrawOverlays(context)
    }
    val mediaListenerGranted = remember(permRefreshTick) {
        GlassVibeMediaListenerService.hasNotificationListenerAccess(context)
    }

    val overlayStatus by GlassVibeOverlayController.overlayStatus.collectAsStateWithLifecycle()
    val serviceStartError by GlassVibeLiveService.lastStartError.collectAsStateWithLifecycle()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permRefreshTick++
        if (granted) {
            liveNotifEnabled = true
            UserPreferencesRepository.setLiveNotificationEnabled(context, true)
            GlassVibeLiveManager.refresh(context)
        } else {
            deniedPermPrompt = "Notification Permission Required" to
                "Android denied or silenced notification permission for GlassVibe. Open App Settings -> Notifications to enable Live Pill updates."
        }
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permRefreshTick++
        if (!granted) {
            deniedPermPrompt = "Calendar Permission Required" to
                "Grant Calendar permission in App Settings -> Permissions to display real agenda events on calendar widgets."
        }
    }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permRefreshTick++
        if (!granted) {
            deniedPermPrompt = "Physical Activity Permission Required" to
                "Grant Physical Activity permission in App Settings -> Permissions to read hardware step counts."
        }
    }

    val liveState by GlassVibeLiveManager.liveState.collectAsStateWithLifecycle()
    val topClearance = if (liveState.isPillEnabled) 52.dp else 10.dp

    Box(modifier = Modifier.fillMaxSize().testTag("profile_screen")) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .align(Alignment.TopCenter)
                .testTag("profile_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "IDENTITY & SYSTEM",
                            color = palette.primaryAccent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            "Profile & Settings",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            "Streaks, Achievements, Performance & Live Controls",
                            color = palette.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    GlassActionChip(
                        label = "Ambient",
                        icon = Icons.Default.NightsStay,
                        accent = palette.primaryAccent,
                        onClick = {
                            HapticHelper.click(context)
                            onOpenAmbient()
                        }
                    )
                }
            }

            // 1. Stats & Streak Summary Card
            item {
                AppleGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = GlassTokens.RadiusHero,
                    accentTint = palette.primaryAccent,
                    elevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(palette.primaryAccent.copy(alpha = 0.18f))
                                        .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(23.dp))
                                }
                                Column {
                                    Text("Daily Play Streak", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(
                                        "Best streak: ${streak.bestStreak} day(s)",
                                        color = palette.textSecondary,
                                        style = LocalTextStyle.current.tabular(),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                    .background(palette.primaryAccent.copy(alpha = 0.16f))
                                    .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.40f), RoundedCornerShape(GlassTokens.RadiusPill))
                                    .padding(horizontal = 13.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "${streak.currentStreak}d",
                                    color = palette.primaryAccent,
                                    style = LocalTextStyle.current.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ProfileStatTile("Games", "$totalPlayed", palette.primaryAccent, Modifier.weight(1f))
                            ProfileStatTile("Wins", "$totalWins", palette.primaryAccent, Modifier.weight(1f))
                            ProfileStatTile("Widgets", "$installedCount", palette.secondaryAccent, Modifier.weight(1f))
                            ProfileStatTile("Badges", "$unlockedCount/${achievements.size}", palette.primaryAccent, Modifier.weight(1f))
                        }
                    }
                }
            }

            // 2. Achievements Gallery
            item {
                GlassSectionHeader(title = "Achievements ($unlockedCount/${achievements.size} Unlocked)")
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    achievements.forEach { ach ->
                        val badgeAccent = if (ach.unlocked) palette.primaryAccent else palette.textSecondary
                        AppleGlassCard(
                            modifier = Modifier.width(190.dp),
                            cornerRadius = GlassTokens.RadiusCard,
                            accentTint = if (ach.unlocked) palette.primaryAccent else Color.Transparent,
                            elevation = 4.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(13.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                            .background(badgeAccent.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(ach.badgeLabel, color = badgeAccent, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                    }
                                    Icon(
                                        if (ach.unlocked) Icons.Default.EmojiEvents else Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (ach.unlocked) palette.secondaryAccent else palette.cardBorder,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(ach.title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(ach.description, color = palette.textSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                LinearProgressIndicator(
                                    progress = { (ach.progress.toFloat() / ach.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                    color = if (ach.unlocked) palette.primaryAccent else palette.primaryAccent,
                                    trackColor = palette.cardBorder
                                )
                                Text(
                                    "${ach.progress}/${ach.target}",
                                    color = badgeAccent,
                                    style = LocalTextStyle.current.tabular(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 3. Saved Favorite Widgets
            item {
                GlassSectionHeader(title = "Saved Widgets (${favoriteWidgets.size})")
                Spacer(modifier = Modifier.height(10.dp))
                if (favoriteWidgets.isEmpty()) {
                    AppleGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = GlassTokens.RadiusTile, elevation = 2.dp) {
                        Text(
                            "Bookmark any widget in Discover to keep quick shortcuts here.",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        favoriteWidgets.forEach { w ->
                            GlassActionChip(
                                label = w.title,
                                icon = Icons.Default.Bookmark,
                                accent = palette.primaryAccent,
                                onClick = { onOpenWidgetEditor(w) }
                            )
                        }
                    }
                }
            }

            // 4. Colour Themes & Appearance (Violet is the default)
            item {
                GlassSectionHeader(title = "Colour Themes & Appearance")
                Spacer(modifier = Modifier.height(10.dp))
                AppleGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = GlassTokens.RadiusCard, elevation = 4.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Colour theme",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        Text(
                            paletteChoice.description,
                            color = palette.textSecondary,
                            fontSize = 11.5.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("palette_picker"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeChoice.entries.forEach { choice ->
                                val darkNow = palette.isDark
                                val roles = com.aagstudios.glassvibe.ui.theme.ColourPalettes.forId(choice.paletteId, darkNow)
                                val selectedMode = paletteChoice == choice
                                GlassActionChip(
                                    label = choice.displayName,
                                    accent = roles.accent,
                                    selected = selectedMode,
                                    onClick = {
                                        ThemeManager.setPaletteChoice(context, choice, isSystemDark = null)
                                        HapticHelper.click(context)
                                    },
                                    modifier = Modifier.testTag("palette_choice_${choice.paletteId}")
                                )
                            }
                        }
                        Text(
                            "Mode",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("theme_mode_picker"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeModeChoice.entries.forEach { mode ->
                                GlassActionChip(
                                    label = mode.displayName,
                                    accent = palette.primaryAccent,
                                    selected = themeMode == mode,
                                    onClick = {
                                        ThemeManager.setThemeMode(context, mode, isSystemDark = null)
                                        HapticHelper.click(context)
                                    },
                                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                        Text(
                            "System follows your phone light or dark setting. Light and Dark force that ladder for every theme.",
                            color = palette.textSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            "Accent colour",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("accent_colour_picker"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeManager.accentPalette.forEach { colour ->
                                val selected = ThemeManager.customAccentArgb.value == colour.toArgbInt().toLong()
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(colour)
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) palette.textPrimary else palette.cardBorder, CircleShape)
                                        .clickable {
                                            ThemeManager.setCustomAccent(context, colour.toArgbInt().toLong())
                                            HapticHelper.click(context)
                                        }
                                        .testTag("accent_swatch")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("accent_secondary_picker"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeManager.accentPalette.forEach { colour ->
                                val selected = ThemeManager.customSecondaryArgb.value == colour.toArgbInt().toLong()
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(colour)
                                        .border(if (selected) 2.dp else 1.dp, if (selected) palette.textPrimary else palette.cardBorder, CircleShape)
                                        .clickable {
                                            ThemeManager.setCustomSecondary(context, colour.toArgbInt().toLong())
                                            HapticHelper.click(context)
                                        }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            var hexInput by remember { mutableStateOf("") }
                            OutlinedTextField(
                                value = hexInput,
                                onValueChange = { hexInput = it },
                                label = { Text("Custom hex") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("custom_hex_input")
                            )
                            Button(onClick = {
                                val cleaned = hexInput.trim().removePrefix("#").removePrefix("0x")
                                val parsed = cleaned.toLongOrNull(16)
                                if (parsed != null) {
                                    val argb = if (cleaned.length <= 6) 0xFF000000L or parsed else parsed
                                    ThemeManager.setCustomAccent(context, argb)
                                    HapticHelper.click(context)
                                }
                            }) { Text("Apply") }
                            TextButton(onClick = {
                                ThemeManager.setCustomAccent(context, null)
                                ThemeManager.setCustomSecondary(context, null)
                                HapticHelper.click(context)
                            }) { Text("Reset") }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlassSectionHeader(title = "10 Free Themes & Appearance")
                Spacer(modifier = Modifier.height(10.dp))
                AppleGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = GlassTokens.RadiusCard, elevation = 4.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                                Text(if (isDark) "Dark Glass Mode" else "Light Glass Mode", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                            Switch(
                                checked = isDark,
                                onCheckedChange = {
                                    ThemeManager.setDarkMode(context, it)
                                    HapticHelper.click(context)
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = palette.primaryAccent, checkedTrackColor = palette.primaryAccent.copy(alpha = 0.4f))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeManager.builtInThemes.forEach { spec ->
                                val selected = activeTheme.id == spec.id
                                GlassActionChip(
                                    label = spec.name,
                                    accent = Color(spec.primaryAccentArgb),
                                    selected = selected,
                                    onClick = {
                                        ThemeManager.applyThemeSpec(context, spec)
                                        HapticHelper.click(context)
                                    }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                HapticHelper.click(context)
                                onOpenThemeStudio()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                            shape = RoundedCornerShape(GlassTokens.RadiusPill)
                        ) {
                            val btnInk = if (palette.isDark) Color(0xFF070707) else Color.White
                            Icon(Icons.Default.Palette, contentDescription = null, tint = btnInk, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Theme Studio", color = btnInk, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            }

            // 5. Performance Mode & Physics Controls
            item {
                GlassSectionHeader(title = "Performance & Motion Mode")
                Spacer(modifier = Modifier.height(10.dp))
                AppleGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = GlassTokens.RadiusCard, elevation = 4.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PerformanceMode.entries.forEach { mode ->
                            val selected = perfMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(GlassTokens.RadiusControl))
                                    .background(if (selected) palette.primaryAccent.copy(alpha = 0.18f) else palette.chipSurface)
                                    .border(GlassTokens.Hairline, if (selected) palette.primaryAccent else palette.cardBorder, RoundedCornerShape(GlassTokens.RadiusControl))
                                    .clickable {
                                        ThemeManager.setPerformanceMode(context, mode)
                                        HapticHelper.click(context)
                                    }
                                    .padding(horizontal = 13.dp, vertical = 11.dp)
                                    .testTag("perf_mode_${mode.name.lowercase()}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Speed, contentDescription = null, tint = if (selected) palette.primaryAccent else palette.textSecondary, modifier = Modifier.size(18.dp))
                                    Column {
                                        Text(mode.label, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(mode.description, color = palette.textSecondary, fontSize = 11.sp)
                                    }
                                }
                                if (selected) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 6. Audio, Haptics & Live Features
            item {
                GlassSectionHeader(title = "Audio, Haptics & GlassVibe Live")
                Spacer(modifier = Modifier.height(10.dp))
                AppleGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = GlassTokens.RadiusCard, elevation = 4.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileSwitchRow("Game Sound Effects", soundOn, Icons.AutoMirrored.Filled.VolumeUp, palette) { next ->
                            soundOn = next
                            GameProgressRepository.setSoundEnabled(context, next)
                        }
                        ProfileSwitchRow("Tactile Haptics", hapticsOn, Icons.Default.Vibration, palette) { next ->
                            hapticsOn = next
                            GameProgressRepository.setHapticsEnabled(context, next)
                        }
                        ProfileSwitchRow("Live Notification Updates", liveNotifEnabled && notifGranted, Icons.Default.NotificationsActive, palette) { next ->
                            if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                liveNotifEnabled = next
                                UserPreferencesRepository.setLiveNotificationEnabled(context, next)
                                GlassVibeLiveManager.refresh(context)
                            }
                        }
                        ProfileSwitchRow("Floating Live Overlay Pill (Opt-In)", liveOverlayOptIn && overlayGranted, Icons.Default.Tune, palette) { next ->
                            if (next && !overlayGranted) {
                                showOverlayDisclosure = true
                            } else {
                                liveOverlayOptIn = next
                                UserPreferencesRepository.setLiveOverlayOptIn(context, next)
                                if (!next) GlassVibeOverlayController.dismiss(context)
                                GlassVibeLiveManager.refresh(context)
                            }
                        }
                        val liveIssue = when (val st = overlayStatus) {
                            is OverlayStatus.Error -> "Floating overlay error: ${st.message}"
                            is OverlayStatus.PermissionRequired -> if (liveOverlayOptIn) "Overlay opted in, waiting for Display Over Other Apps permission." else null
                            else -> serviceStartError?.let { "Live background service blocked: $it" }
                        }
                        if (!liveIssue.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(GlassTokens.RadiusControl))
                                    .background(palette.primaryAccent.copy(alpha = 0.14f))
                                    .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(GlassTokens.RadiusControl))
                                    .padding(horizontal = 11.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = liveIssue,
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                TextButton(onClick = { GlassVibeLiveManager.refresh(context) }) {
                                    Text("Retry", color = palette.primaryAccent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                HapticHelper.click(context)
                                showLiveCustomizationSheet = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_customize_live_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                            shape = RoundedCornerShape(GlassTokens.RadiusPill)
                        ) {
                            val liveInk = if (palette.isDark) Color(0xFF070707) else Color.White
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = null,
                                tint = liveInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Customize GlassVibe Live 2.0",
                                color = liveInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }
            }

            // 7. Permissions Center
            item {
                GlassSectionHeader(title = "System Permissions Center")
                Spacer(modifier = Modifier.height(10.dp))
                AppleGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = GlassTokens.RadiusCard, elevation = 4.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PermissionStatusRow("Calendar Events", calendarGranted, palette) {
                            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        }
                        PermissionStatusRow("Physical Activity (Steps)", activityGranted, palette) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            }
                        }
                        PermissionStatusRow("Notifications (Live Pill)", notifGranted, palette) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        PermissionStatusRow("Wellbeing Usage Access", liveSystemData.screenTime.hasPermission, palette) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                        PermissionStatusRow("Floating Overlay Window", overlayGranted, palette) {
                            showOverlayDisclosure = true
                        }
                        PermissionStatusRow("Music Media Session Access", mediaListenerGranted, palette) {
                            showMediaAccessDisclosure = true
                        }
                    }
                }
            }
        }
    }

    if (showOverlayDisclosure) {
        AlertDialog(
            onDismissRequest = { showOverlayDisclosure = false },
            title = { Text("Enable Floating Live Pill?") },
            text = {
                Text(
                    "GlassVibe optionally uses Display Over Other Apps to float your active Focus timer or Stopwatch pill while multitasking. " +
                        "No screen content is read or collected, and you can turn this off anytime."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showOverlayDisclosure = false
                    UserPreferencesRepository.setLiveOverlayOptIn(context, true)
                    liveOverlayOptIn = true
                    if (!Settings.canDrawOverlays(context)) {
                        runCatching {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    } else {
                        GlassVibeLiveManager.refresh(context)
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
            title = { Text("Allow Media Session Access?") },
            text = {
                Text(
                    "Android requires Notification Access so GlassVibe Live 2.0 can read active MediaSession metadata (song title, artist, album art, playback progress, and transport controls). " +
                        "No personal messages or notifications are read or stored."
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
                    Text("Not Now")
                }
            }
        )
    }

    deniedPermPrompt?.let { (title, message) ->
        AlertDialog(
            onDismissRequest = { deniedPermPrompt = null },
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                Button(onClick = {
                    deniedPermPrompt = null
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
                TextButton(onClick = { deniedPermPrompt = null }) {
                    Text("Dismiss")
                }
            }
        )
    }

    if (showLiveCustomizationSheet) {
        GlassVibeLiveCustomizationSheet(
            onDismiss = { showLiveCustomizationSheet = false }
        )
    }
}

@Composable
private fun ProfileStatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val palette = rememberGlassUiPalette()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(GlassTokens.RadiusTile))
            .background(palette.chipSurface)
            .border(GlassTokens.Hairline, accent.copy(alpha = 0.28f), RoundedCornerShape(GlassTokens.RadiusTile))
            .padding(vertical = 11.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = accent, style = LocalTextStyle.current.tabular(), fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(label, color = palette.textSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProfileSwitchRow(
    title: String,
    checked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    palette: GlassUiPalette,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(18.dp))
            Text(title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = palette.primaryAccent, checkedTrackColor = palette.primaryAccent.copy(alpha = 0.4f))
        )
    }
}

@Composable
private fun PermissionStatusRow(
    label: String,
    granted: Boolean,
    palette: GlassUiPalette,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GlassTokens.RadiusControl))
            .background(palette.chipSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.Security, contentDescription = null, tint = if (granted) palette.secondaryAccent else palette.primaryAccent, modifier = Modifier.size(16.dp))
            Text(label, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                .background(if (granted) palette.secondaryAccent.copy(alpha = 0.18f) else palette.primaryAccent.copy(alpha = 0.20f))
                .clickable(enabled = !granted, onClick = onAction)
                .padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (granted) "Granted" else "Enable",
                color = if (granted) palette.secondaryAccent else palette.primaryAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
    }
}
