package com.aagstudios.glassvibe.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.AutoAwesome
import com.aagstudios.glassvibe.ui.theme.icons.BatteryChargingFull
import com.aagstudios.glassvibe.ui.theme.icons.DarkMode
import com.aagstudios.glassvibe.ui.theme.icons.LightMode
import com.aagstudios.glassvibe.ui.theme.icons.Memory
import com.aagstudios.glassvibe.ui.theme.icons.NightsStay
import com.aagstudios.glassvibe.ui.theme.icons.Palette
import com.aagstudios.glassvibe.ui.theme.icons.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import com.aagstudios.glassvibe.ui.theme.icons.Science
import com.aagstudios.glassvibe.ui.theme.icons.SportsEsports
import com.aagstudios.glassvibe.ui.theme.icons.Timer
import com.aagstudios.glassvibe.ui.theme.icons.Tune
import com.aagstudios.glassvibe.ui.theme.icons.WaterDrop
import com.aagstudios.glassvibe.ui.theme.icons.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.R
import com.aagstudios.glassvibe.games.GameDefinition
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.games.GameSection
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.physics.LiquidViewModel
import com.aagstudios.glassvibe.repository.GameProgressRepository
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.components.AppleGlassCard
import com.aagstudios.glassvibe.ui.components.GlassActionChip
import com.aagstudios.glassvibe.ui.components.GlassIconButton
import com.aagstudios.glassvibe.ui.components.GlassSectionHeader
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.appleGlassSurface
import com.aagstudios.glassvibe.ui.components.renderers.WidgetRenderActions
import com.aagstudios.glassvibe.ui.components.tabular
import com.aagstudios.glassvibe.ui.theme.AppThemeChoice
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.RealSystemDataState
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    liquidViewModel: LiquidViewModel,
    liveSystemData: RealSystemDataState,
    widgetCustomizations: Map<String, WidgetCustomization>,
    favoriteIds: Set<String>,
    installedCount: Int,
    renderActions: WidgetRenderActions,
    onOpenWidgetEditor: (WidgetItem) -> Unit,
    onToggleFavorite: (WidgetItem) -> Unit,
    onPinWidget: (WidgetItem, WidgetCustomization) -> Unit,
    onOpenInstalledWidgets: () -> Unit,
    onOpenWidgetsCategory: (WidgetCategory?) -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenLiquidLab: () -> Unit,
    onOpenArcade: () -> Unit,
    onOpenAquaArcade: () -> Unit,
    onOpenAmbient: () -> Unit,
    onOpenAiRemix: () -> Unit = {},
    onOpenGame: (GameDefinition) -> Unit
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
    val dataVersion by UserPreferencesRepository.dataVersion.collectAsStateWithLifecycle()
    val gameVersion by GameProgressRepository.progressVersion.collectAsStateWithLifecycle()

    val featuredWidgets = remember { WidgetCatalogRepository.getPopularWidgets().take(8) }
    val newReleases = remember { WidgetCatalogRepository.getNewReleases().take(8) }
    val recentWidgetIds = remember(dataVersion) { UserPreferencesRepository.getRecentIds(context) }
    val recentWidgets = remember(recentWidgetIds) {
        recentWidgetIds.mapNotNull { WidgetCatalogRepository.findById(it) }.take(6)
    }

    val recentGameIds = remember(gameVersion) { GameProgressRepository.getRecentlyPlayedGameIds(context, 6) }
    val recentGames = remember(recentGameIds) {
        recentGameIds.mapNotNull { GameRegistry.findById(it) }
    }
    val featuredArcade = remember { GameRegistry.arcadeGames.filter { it.isFeatured }.ifEmpty { GameRegistry.arcadeGames.take(3) } }
    val featuredAqua = remember { GameRegistry.aquaGames.filter { it.isFeatured }.ifEmpty { GameRegistry.aquaGames.take(3) } }

    val stopwatchState = remember(dataVersion) { UserPreferencesRepository.getStopwatchState(context) }
    val pomodoroState = remember(dataVersion) { UserPreferencesRepository.getPomodoroState(context) }
    var nowElapsed by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(stopwatchState.isRunning, pomodoroState.isRunning) {
        while (stopwatchState.isRunning || pomodoroState.isRunning) {
            nowElapsed = SystemClock.elapsedRealtime()
            delay(500L)
        }
    }

    val liveState by GlassVibeLiveManager.liveState.collectAsStateWithLifecycle()
    val topClearance = if (liveState.isPillEnabled) 52.dp else 10.dp

    Box(modifier = Modifier.fillMaxSize().testTag("home_screen")) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Editorial Glass Cockpit Brand Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(palette.primaryAccent.copy(alpha = 0.14f))
                                .border(GlassTokens.ThinStroke, palette.primaryAccent.copy(alpha = 0.40f), RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_app_logo),
                                contentDescription = "GlassVibe Logo",
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "GlassVibe",
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp,
                                    letterSpacing = (-0.5).sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                        .background(palette.primaryAccent.copy(alpha = 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        activeTheme.name,
                                        color = palette.primaryAccent,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                "Widgets • Games • Liquid Glass",
                                color = palette.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        GlassIconButton(
                            icon = Icons.Default.NightsStay,
                            contentDescription = "Open Ambient Mode",
                            accent = palette.primaryAccent,
                            size = 44.dp,
                            onClick = {
                                HapticHelper.click(context)
                                onOpenAmbient()
                            },
                            modifier = Modifier.testTag("open_ambient_button")
                        )

                        GlassIconButton(
                            icon = if (palette.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle Light or Dark Theme",
                            accent = palette.primaryAccent,
                            size = 44.dp,
                            onClick = {
                                ThemeManager.setDarkMode(context, !palette.isDark)
                                HapticHelper.click(context)
                            },
                            modifier = Modifier.testTag("theme_mode_toggle_button")
                        )

                        GlassIconButton(
                            icon = Icons.Default.Palette,
                            contentDescription = "Open colour theme picker",
                            accent = palette.primaryAccent,
                            size = 44.dp,
                            onClick = {
                                HapticHelper.click(context)
                                onOpenThemeStudio()
                            },
                            modifier = Modifier.testTag("open_colour_theme_button")
                        )

                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .appleGlassSurface(
                                    cornerRadius = GlassTokens.RadiusPill,
                                    isDark = palette.isDark,
                                    accentTint = palette.primaryAccent,
                                    elevation = 4.dp
                                )
                                .clickable {
                                    onOpenInstalledWidgets()
                                    HapticHelper.click(context)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("installed_widgets_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.Widgets, contentDescription = "Installed Widgets", tint = palette.primaryAccent, modifier = Modifier.size(16.dp))
                            Text(
                                "$installedCount",
                                color = palette.textPrimary,
                                style = LocalTextStyle.current.tabular(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }
            }

            // 2. Quick Action Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassActionChip("AI Remix", Icons.Default.AutoAwesome, palette.primaryAccent, onClick = onOpenAiRemix, modifier = Modifier.testTag("home_ai_remix_chip"))
                    GlassActionChip("${WidgetCatalogRepository.allWidgets.size} Widgets", Icons.Default.Widgets, palette.primaryAccent, onClick = {
                        onOpenWidgetsCategory(null)
                    })
                    GlassActionChip("Theme Studio", Icons.Default.Palette, palette.secondaryAccent, onClick = onOpenThemeStudio)
                    GlassActionChip("Liquid Lab", Icons.Default.Science, palette.secondaryAccent, onClick = onOpenLiquidLab)
                    GlassActionChip("Arcade (12)", Icons.Default.SportsEsports, palette.primaryAccent, onClick = onOpenArcade)
                    GlassActionChip("Aqua (10)", Icons.Default.WaterDrop, palette.secondaryAccent, onClick = onOpenAquaArcade)
                    GlassActionChip("Ambient", Icons.Default.NightsStay, palette.primaryAccent, onClick = onOpenAmbient)
                }
            }

            // 2b. Colour theme picker (reachable from Home)
            item {
                val homePaletteChoice by ThemeManager.paletteChoice.collectAsStateWithLifecycle()
                val homeThemeMode by ThemeManager.themeMode.collectAsStateWithLifecycle()
                Column(
                    modifier = Modifier.fillMaxWidth().testTag("home_palette_picker"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeChoice.entries.forEach { choice ->
                            val roles = com.aagstudios.glassvibe.ui.theme.ColourPalettes.forId(choice.paletteId, palette.isDark)
                            GlassActionChip(
                                label = choice.displayName,
                                accent = roles.accent,
                                selected = homePaletteChoice == choice,
                                onClick = {
                                    ThemeManager.setPaletteChoice(context, choice, isSystemDark = null)
                                    HapticHelper.click(context)
                                },
                                modifier = Modifier.testTag("home_palette_choice_${choice.paletteId}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            com.aagstudios.glassvibe.ui.theme.ThemeModeChoice.SYSTEM,
                            com.aagstudios.glassvibe.ui.theme.ThemeModeChoice.LIGHT,
                            com.aagstudios.glassvibe.ui.theme.ThemeModeChoice.DARK
                        ).forEach { mode ->
                            GlassActionChip(
                                label = mode.displayName,
                                accent = palette.primaryAccent,
                                selected = homeThemeMode == mode,
                                onClick = {
                                    ThemeManager.setThemeMode(context, mode, isSystemDark = null)
                                    HapticHelper.click(context)
                                },
                                modifier = Modifier.testTag("home_theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // 3. Live Liquid Hero
            item {
                HeroLiquidShowcaseBanner(
                    liquidViewModel = liquidViewModel,
                    liveSystemData = liveSystemData,
                    actions = renderActions,
                    onOpenLab = onOpenLiquidLab
                )
            }

            // 4. Bento 2-Up Stopwatch & Focus Deck + Live Device Telemetry Glance
            item {
                val swElapsed = stopwatchState.currentElapsedMs(nowElapsed)
                val pomoRem = if (pomodoroState.isRunning && pomodoroState.endTimestampMs > 0L) {
                    ((pomodoroState.endTimestampMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
                } else pomodoroState.remainingSeconds

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppleGlassCard(
                            modifier = Modifier.weight(1f),
                            cornerRadius = GlassTokens.RadiusCard,
                            accentTint = palette.primaryAccent,
                            elevation = 4.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Timer, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(16.dp))
                                        Text("Stopwatch", color = palette.textSecondary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                                    }
                                    if (stopwatchState.isRunning) {
                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(palette.primaryAccent))
                                    }
                                }
                                Text(
                                    GlassVibeLiveManager.formatDuration(swElapsed),
                                    color = palette.textPrimary,
                                    style = LocalTextStyle.current.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp,
                                    letterSpacing = (-0.5).sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MiniControlChip(
                                        label = if (stopwatchState.isRunning) "Pause" else "Start",
                                        icon = if (stopwatchState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        accent = palette.primaryAccent
                                    ) {
                                        GlassVibeLiveManager.toggleStopwatch(context)
                                        HapticHelper.click(context)
                                    }
                                    MiniControlChip(
                                        label = "Reset",
                                        icon = Icons.Default.Refresh,
                                        accent = palette.secondaryAccent
                                    ) {
                                        GlassVibeLiveManager.resetStopwatch(context)
                                        HapticHelper.tick(context)
                                    }
                                }
                            }
                        }

                        AppleGlassCard(
                            modifier = Modifier.weight(1f),
                            cornerRadius = GlassTokens.RadiusCard,
                            accentTint = palette.secondaryAccent,
                            elevation = 4.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.NightsStay, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(16.dp))
                                        Text("Focus Sprint", color = palette.textSecondary, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                                    }
                                    if (pomodoroState.isRunning) {
                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(palette.secondaryAccent))
                                    }
                                }
                                Text(
                                    String.format(java.util.Locale.US, "%02d:%02d", pomoRem / 60, pomoRem % 60),
                                    color = palette.textPrimary,
                                    style = LocalTextStyle.current.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp,
                                    letterSpacing = (-0.5).sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MiniControlChip(
                                        label = if (pomodoroState.isRunning) "Pause" else "Start",
                                        icon = if (pomodoroState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        accent = palette.secondaryAccent
                                    ) {
                                        GlassVibeLiveManager.toggleFocus(context)
                                        HapticHelper.click(context)
                                    }
                                    MiniControlChip(
                                        label = "Reset",
                                        icon = Icons.Default.Refresh,
                                        accent = palette.textSecondary
                                    ) {
                                        GlassVibeLiveManager.resetFocus(context)
                                        HapticHelper.tick(context)
                                    }
                                }
                            }
                        }
                    }

                    // Live Hardware Telemetry Glance (Battery & RAM with optical indicator tracks)
                    AppleGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = GlassTokens.RadiusTile,
                        accentTint = palette.primaryAccent,
                        elevation = 3.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        Icons.Default.BatteryChargingFull,
                                        contentDescription = null,
                                        tint = if (liveSystemData.battery.isCharging) palette.secondaryAccent else palette.primaryAccent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = "${liveSystemData.battery.levelPercent}% • ${liveSystemData.battery.chargeStatusText}",
                                        color = palette.textPrimary,
                                        style = LocalTextStyle.current.tabular(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Default.Memory, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "RAM ${liveSystemData.systemHardware.ramPercent}%",
                                        color = palette.textSecondary,
                                        style = LocalTextStyle.current.tabular(),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val batFrac = (liveSystemData.battery.levelPercent / 100f).coerceIn(0.04f, 1f)
                                val ramFrac = (liveSystemData.systemHardware.ramPercent / 100f).coerceIn(0.04f, 1f)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(palette.cardBorder.copy(alpha = 0.55f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(batFrac)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(if (liveSystemData.battery.isCharging) palette.secondaryAccent else palette.primaryAccent)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(palette.cardBorder.copy(alpha = 0.55f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ramFrac)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(palette.secondaryAccent)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. 10 Free Themes Quick Switcher
            item {
                GlassSectionHeader(
                    title = "10 Free Glass Themes",
                    actionLabel = "Theme Studio",
                    onAction = onOpenThemeStudio
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeManager.builtInThemes.forEach { spec ->
                        val selected = activeTheme.id == spec.id
                        val specAccent = Color(spec.primaryAccentArgb)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                .background(if (selected) specAccent.copy(alpha = 0.22f) else palette.cardSurface)
                                .border(GlassTokens.ThinStroke, if (selected) specAccent else palette.cardBorder, RoundedCornerShape(GlassTokens.RadiusPill))
                                .clickable {
                                    ThemeManager.applyThemeSpec(context, spec)
                                    HapticHelper.click(context)
                                }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(specAccent)
                            )
                            Text(spec.name, color = palette.textPrimary, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 12.sp)
                        }
                    }
                }
            }

            // 6. Featured Widgets Carousel
            item {
                GlassSectionHeader(
                    title = "Featured Glass Widgets",
                    actionLabel = "Explore All (${WidgetCatalogRepository.allWidgets.size})",
                    onAction = { onOpenWidgetsCategory(null) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(featuredWidgets, key = { it.id }) { widget ->
                        val custom = widgetCustomizations[widget.id] ?: widget.defaultCustomization
                        Box(modifier = Modifier.width(214.dp)) {
                            WidgetGridCard(
                                widget = widget,
                                customization = custom,
                                stateHolder = liquidViewModel.stateHolder,
                                liveSystemData = liveSystemData,
                                actions = renderActions,
                                isFavorite = widget.id in favoriteIds,
                                onOpenEditor = { onOpenWidgetEditor(widget) },
                                onToggleFavorite = { onToggleFavorite(widget) },
                                onPinDirect = { onPinWidget(widget, custom) }
                            )
                        }
                    }
                }
            }

            // 7. Dual Arcade Spotlights
            item {
                GlassSectionHeader(
                    title = "Playable Glass Arcades",
                    actionLabel = "22 Free Games",
                    onAction = onOpenArcade
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ArcadeSpotlightRow(
                        title = "Classic & Brain Arcade",
                        subtitle = "2048, Sudoku Mini, Word Puzzle, Pipe Connect & 8 more",
                        accent = palette.secondaryAccent,
                        games = featuredArcade,
                        onSeeAll = onOpenArcade,
                        onPlay = onOpenGame
                    )
                    ArcadeSpotlightRow(
                        title = "Aqua Arcade • Fluid Games",
                        subtitle = "Water Sort, Fill The Glass, Floating Ball Maze & 7 more",
                        accent = palette.primaryAccent,
                        games = featuredAqua,
                        onSeeAll = onOpenAquaArcade,
                        onPlay = onOpenGame
                    )
                }
            }

            // 8. New Releases Carousel
            if (newReleases.isNotEmpty()) {
                item {
                    GlassSectionHeader(
                        title = "New Decorative & Game Widgets",
                        actionLabel = "Browse New",
                        onAction = { onOpenWidgetsCategory(WidgetCategory.GAMES) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(newReleases, key = { "new_${it.id}" }) { widget ->
                            val custom = widgetCustomizations[widget.id] ?: widget.defaultCustomization
                            Box(modifier = Modifier.width(208.dp)) {
                                WidgetGridCard(
                                    widget = widget,
                                    customization = custom,
                                    stateHolder = liquidViewModel.stateHolder,
                                    liveSystemData = liveSystemData,
                                    actions = renderActions,
                                    isFavorite = widget.id in favoriteIds,
                                    onOpenEditor = { onOpenWidgetEditor(widget) },
                                    onToggleFavorite = { onToggleFavorite(widget) },
                                    onPinDirect = { onPinWidget(widget, custom) }
                                )
                            }
                        }
                    }
                }
            }

            // 9. Recently Played Games
            if (recentGames.isNotEmpty()) {
                item {
                    GlassSectionHeader(
                        title = "Recently Played Games",
                        actionLabel = "Arcade",
                        onAction = onOpenArcade
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        recentGames.forEach { game ->
                            AppleGlassCard(
                                cornerRadius = GlassTokens.RadiusTile,
                                accentTint = game.primaryAccent,
                                elevation = 3.dp,
                                onClick = {
                                    HapticHelper.click(context)
                                    onOpenGame(game)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(game.primaryAccent.copy(alpha = 0.20f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = game.primaryAccent, modifier = Modifier.size(16.dp))
                                    }
                                    Column {
                                        Text(game.title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text(game.categoryBadge, color = palette.textSecondary, fontSize = 10.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 10. Recently Used Widgets + Category Quick Links
            if (recentWidgets.isNotEmpty()) {
                item {
                    GlassSectionHeader(
                        title = "Recently Used Widgets",
                        actionLabel = "Discover",
                        onAction = { onOpenWidgetsCategory(null) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentWidgets.forEach { widget ->
                            GlassActionChip(
                                label = widget.title,
                                icon = Icons.Default.Tune,
                                accent = palette.primaryAccent,
                                onClick = { onOpenWidgetEditor(widget) }
                            )
                        }
                    }
                }
            }

            item {
                GlassSectionHeader(
                    title = "10 Free Widget Categories",
                    actionLabel = "Open Discover",
                    onAction = { onOpenWidgetsCategory(null) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetCategory.entries.forEach { cat ->
                        val count = WidgetCatalogRepository.getWidgetsByCategory(cat).size
                        AppleGlassCard(
                            cornerRadius = GlassTokens.RadiusTile,
                            elevation = 3.dp,
                            onClick = {
                                HapticHelper.click(context)
                                onOpenWidgetsCategory(cat)
                            }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                                Text(cat.shortTitle, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    "$count free",
                                    color = palette.primaryAccent,
                                    style = LocalTextStyle.current.tabular(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniControlChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = rememberGlassUiPalette()
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
            .background(accent.copy(alpha = 0.16f))
            .border(GlassTokens.Hairline, accent.copy(alpha = 0.28f), RoundedCornerShape(GlassTokens.RadiusPill))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(13.dp))
        Text(label, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
    }
}

@Composable
private fun ArcadeSpotlightRow(
    title: String,
    subtitle: String,
    accent: Color,
    games: List<GameDefinition>,
    onSeeAll: () -> Unit,
    onPlay: (GameDefinition) -> Unit
) {
    val palette = rememberGlassUiPalette()
    AppleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = GlassTokens.RadiusCard,
        accentTint = accent,
        elevation = 5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(subtitle, color = palette.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                        .background(accent.copy(alpha = 0.16f))
                        .border(GlassTokens.Hairline, accent.copy(alpha = 0.30f), RoundedCornerShape(GlassTokens.RadiusPill))
                        .clickable(onClick = onSeeAll)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text("Open", color = accent, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                games.forEach { game ->
                    val isAqua = game.section == GameSection.AQUA_ARCADE
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(GlassTokens.RadiusTile))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(game.primaryAccent.copy(alpha = 0.18f), game.secondaryAccent.copy(alpha = 0.10f))
                                )
                            )
                            .border(GlassTokens.ThinStroke, game.primaryAccent.copy(alpha = 0.34f), RoundedCornerShape(GlassTokens.RadiusTile))
                            .clickable { onPlay(game) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            if (isAqua) Icons.Default.WaterDrop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = game.primaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(game.title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(game.categoryBadge, color = palette.textSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}
