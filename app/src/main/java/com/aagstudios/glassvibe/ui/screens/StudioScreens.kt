package com.aagstudios.glassvibe.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import com.aagstudios.glassvibe.ui.theme.icons.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import com.aagstudios.glassvibe.ui.theme.icons.ContentCopy
import com.aagstudios.glassvibe.ui.theme.icons.DarkMode
import androidx.compose.material.icons.filled.Edit
import com.aagstudios.glassvibe.ui.theme.icons.LightMode
import com.aagstudios.glassvibe.ui.theme.icons.NightsStay
import com.aagstudios.glassvibe.ui.theme.icons.Palette
import com.aagstudios.glassvibe.ui.theme.icons.Science
import com.aagstudios.glassvibe.ui.theme.icons.Tune
import com.aagstudios.glassvibe.ui.theme.icons.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.model.CustomThemeSpec
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.IconStyleOption
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetInstanceConfig
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.components.AppleGlassCard
import com.aagstudios.glassvibe.ui.components.GlassActionChip
import com.aagstudios.glassvibe.ui.components.GlassIconButton
import com.aagstudios.glassvibe.ui.components.GlassSectionHeader
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.tabular
import com.aagstudios.glassvibe.ui.theme.FontStyleOption
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import kotlinx.coroutines.launch

private val ThemeBgPalettes: List<Triple<Long, Long, Long>> = listOf(
    Triple(0xFF070707, 0xFF171717, 0xFF282828),
    Triple(0xFF151515, 0xFF222222, 0xFF171717),
    Triple(0xFF0E0E0E, 0xFF212121, 0xFF171717),
    Triple(0xFF1E1E1E, 0xFF363636, 0xFF070707),
    Triple(0xFF0E0E0E, 0xFF1D1D1D, 0xFF171717),
    Triple(0xFFEEEEEE, 0xFFF4F4F4, 0xFFE7E7E7),
    Triple(0xFFF6F6F6, 0xFFEEEEEE, 0xFFEEEEEE)
)

private val ThemeAccentSwatches = listOf(
    0xFF9C9C9CL, 0xFFA1A1A1L, 0xFF9D9D9DL, 0xFFA0A0A0L,
    0xFFA1A1A1L, 0xFFA7A7A7L, 0xFFA9A9A9L, 0xFF656565L
)

@Composable
fun StudioScreen(
    installedInstances: List<WidgetInstanceConfig>,
    widgetCustomizations: MutableMap<String, WidgetCustomization>,
    onOpenWidgetEditor: (WidgetItem, Int?, WidgetCustomization?) -> Unit,
    onOpenInstalledManager: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenLiquidLab: () -> Unit,
    onOpenAmbient: () -> Unit = {},
    onOpenAiRemix: () -> Unit = {}
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
    val dataVersion by UserPreferencesRepository.dataVersion.collectAsStateWithLifecycle()
    val customPresets = remember(dataVersion) { UserPreferencesRepository.getCustomPresets(context) }

    var templateSearch by remember { mutableStateOf("") }
    val filteredTemplates = remember(templateSearch) {
        if (templateSearch.isBlank()) {
            WidgetCatalogRepository.getPopularWidgets().take(12)
        } else {
            WidgetCatalogRepository.searchWidgets(templateSearch).take(20)
        }
    }

    val liveState by GlassVibeLiveManager.liveState.collectAsStateWithLifecycle()
    val topClearance = if (liveState.isPillEnabled) 52.dp else 10.dp

    Box(modifier = Modifier.fillMaxSize().testTag("studio_screen")) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        "Customization Studio",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        letterSpacing = (-0.4).sp
                    )
                    Text(
                        "Style widgets, build glass themes, and inspect live physics.",
                        color = palette.primaryAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // 1. Theme Studio Hero Card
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    palette.primaryAccent.copy(alpha = 0.28f),
                                                    palette.secondaryAccent.copy(alpha = 0.18f)
                                                )
                                            )
                                        )
                                        .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Palette, contentDescription = null, tint = palette.primaryAccent)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Theme Studio", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 17.5.sp)
                                    Text("${activeTheme.name} • ${if (palette.isDark) "Dark" else "Light"} Mode", color = palette.textSecondary, fontSize = 12.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                        listOf(
                                            Color(activeTheme.backgroundTopArgb),
                                            Color(activeTheme.backgroundMidArgb),
                                            Color(activeTheme.primaryAccentArgb),
                                            Color(activeTheme.secondaryAccentArgb)
                                        ).forEach { dot ->
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(dot)
                                                    .border(0.6.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                            )
                                        }
                                        Text(
                                            activeTheme.glassStyle.label,
                                            color = palette.primaryAccent,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            GlassIconButton(
                                icon = if (palette.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Dark or Light Mode",
                                accent = palette.primaryAccent,
                                size = 44.dp,
                                onClick = {
                                    ThemeManager.setDarkMode(context, !palette.isDark)
                                    HapticHelper.click(context)
                                }
                            )
                        }

                        Button(
                            onClick = {
                                HapticHelper.click(context)
                                onOpenThemeStudio()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_theme_studio_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                            shape = RoundedCornerShape(GlassTokens.RadiusPill)
                        ) {
                            Text(
                                "Open Theme Studio & Color Builder",
                                color = if (palette.isDark) Color(0xFF070707) else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // 1b. AI Vibe Remix Studio Card
            item {
                AppleGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_ai_remix_card"),
                    cornerRadius = GlassTokens.RadiusCard,
                    accentTint = palette.secondaryAccent,
                    elevation = 6.dp,
                    onClick = {
                        HapticHelper.click(context)
                        onOpenAiRemix()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.secondaryAccent.copy(alpha = 0.18f))
                                    .border(GlassTokens.Hairline, palette.secondaryAccent.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.secondaryAccent)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("AI Vibe Remix Studio", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                                Text("Preview sample glass themes & widget copy", color = palette.textSecondary, fontSize = 11.5.sp)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                .background(palette.secondaryAccent.copy(alpha = 0.18f))
                                .border(GlassTokens.Hairline, palette.secondaryAccent.copy(alpha = 0.36f), RoundedCornerShape(GlassTokens.RadiusPill))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Remix", color = palette.secondaryAccent, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                    }
                }
            }

            // 2. Liquid Lab Shortcut + Installed Widgets Manager + Ambient
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppleGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = GlassTokens.RadiusCard,
                        accentTint = Color(0xFFA1A1A1),
                        elevation = 5.dp,
                        onClick = {
                            HapticHelper.click(context)
                            onOpenLiquidLab()
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFA1A1A1).copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Science, contentDescription = null, tint = Color(0xFFA1A1A1), modifier = Modifier.size(19.dp))
                            }
                            Text("Liquid Lab", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text("60 FPS tank", color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }

                    AppleGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("installed_widgets_button"),
                        cornerRadius = GlassTokens.RadiusCard,
                        accentTint = palette.primaryAccent,
                        elevation = 5.dp,
                        onClick = {
                            HapticHelper.click(context)
                            onOpenInstalledManager()
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Widgets, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(19.dp))
                            }
                            Text(
                                "Installed (${installedInstances.size})",
                                color = palette.textPrimary,
                                style = LocalTextStyle.current.tabular(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                            Text("Home widgets", color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }

                    AppleGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = GlassTokens.RadiusCard,
                        accentTint = Color(0xFFA0A0A0),
                        elevation = 5.dp,
                        onClick = {
                            HapticHelper.click(context)
                            onOpenAmbient()
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFA0A0A0).copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.NightsStay, contentDescription = null, tint = Color(0xFFA0A0A0), modifier = Modifier.size(19.dp))
                            }
                            Text("Ambient", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text("Standby clock", color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }

            // 3. Active Placed Widgets Quick List
            if (installedInstances.isNotEmpty()) {
                item {
                    GlassSectionHeader(title = "Active Home-Screen Widgets")
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        installedInstances.take(6).forEach { inst ->
                            val item = WidgetCatalogRepository.findById(inst.widgetId)
                            AppleGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = GlassTokens.RadiusTile,
                                elevation = 3.dp,
                                onClick = {
                                    if (item != null) onOpenWidgetEditor(item, inst.appWidgetId, inst.customization)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${item?.title ?: inst.widgetId} (#${inst.appWidgetId})",
                                            color = palette.textPrimary,
                                            style = LocalTextStyle.current.tabular(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        )
                                        Text(
                                            "${inst.customization.presetName} • ${inst.customization.glassStyle.label}",
                                            color = palette.primaryAccent,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Icon(Icons.Default.Tune, contentDescription = "Edit Widget #${inst.appWidgetId}", tint = palette.primaryAccent)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Custom Saved Presets Manager
            item {
                GlassSectionHeader(title = "Saved Glass Presets (${customPresets.size})")
                Spacer(modifier = Modifier.height(8.dp))
                if (customPresets.isEmpty()) {
                    AppleGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = GlassTokens.RadiusTile, elevation = 2.dp) {
                        Text(
                            "Tap \"Save Preset\" inside any widget's Customization Sheet to save your own reusable glass recipes.",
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
                        customPresets.forEach { preset ->
                            AppleGlassCard(
                                cornerRadius = GlassTokens.RadiusTile,
                                accentTint = palette.primaryAccent,
                                elevation = 3.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column {
                                        Text(preset.name, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(preset.customization.glassStyle.label, color = palette.textSecondary, fontSize = 10.sp)
                                    }
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Delete ${preset.name}",
                                        tint = Color(0xFF999999),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                UserPreferencesRepository.deleteCustomPreset(context, preset.name)
                                                HapticHelper.tick(context)
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Widget Customization Picker
            item {
                GlassSectionHeader(title = "Customize Any Widget Template")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = templateSearch,
                    onValueChange = { templateSearch = it },
                    placeholder = { Text("Pick from all ${WidgetCatalogRepository.allWidgets.size} widgets...", color = palette.textSecondary, fontSize = 12.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(GlassTokens.RadiusShell),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primaryAccent.copy(alpha = 0.70f),
                        unfocusedBorderColor = palette.cardBorder,
                        focusedContainerColor = palette.cardSurface,
                        unfocusedContainerColor = palette.cardSurface,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    )
                )
            }

            items(filteredTemplates, key = { it.id }) { widget ->
                AppleGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = GlassTokens.RadiusTile,
                    elevation = 3.dp,
                    onClick = {
                        onOpenWidgetEditor(widget, null, widgetCustomizations[widget.id])
                        HapticHelper.click(context)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(widget.title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${widget.category.shortTitle} • ${widget.sizeType.label} • ${widget.description}", color = palette.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                .background(palette.primaryAccent.copy(alpha = 0.16f))
                                .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.30f), RoundedCornerShape(GlassTokens.RadiusPill))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Customize", color = palette.primaryAccent, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeStudioScreen(
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = rememberGlassUiPalette()
    val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
    val customThemes by ThemeManager.customThemes.collectAsStateWithLifecycle()
    val isDark by ThemeManager.isDarkMode.collectAsStateWithLifecycle()

    var draftName by remember(activeTheme.id) { mutableStateOf("${activeTheme.name} Remix") }
    var draftDark by remember(activeTheme.id) { mutableStateOf(activeTheme.isDarkTheme) }
    var draftBgTriple by remember(activeTheme.id) {
        mutableStateOf(Triple(activeTheme.backgroundTopArgb, activeTheme.backgroundMidArgb, activeTheme.backgroundBottomArgb))
    }
    var draftPrimary by remember(activeTheme.id) { mutableStateOf(activeTheme.primaryAccentArgb) }
    var draftSecondary by remember(activeTheme.id) { mutableStateOf(activeTheme.secondaryAccentArgb) }
    var draftStyle by remember(activeTheme.id) { mutableStateOf(activeTheme.glassStyle) }
    var draftAlpha by remember(activeTheme.id) { mutableFloatStateOf(activeTheme.glassAlpha) }
    var draftRadius by remember(activeTheme.id) { mutableIntStateOf(activeTheme.cornerRadiusDp) }
    var draftDisplayFont by remember(activeTheme.id) { mutableStateOf(activeTheme.displayFont) }
    var draftBodyFont by remember(activeTheme.id) { mutableStateOf(activeTheme.bodyFont) }
    var draftIconStyle by remember(activeTheme.id) { mutableStateOf(activeTheme.iconStyle) }
    var statusMessage by remember { mutableStateOf("") }
    var renameTargetTheme by remember { mutableStateOf<CustomThemeSpec?>(null) }
    var renameInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("theme_studio_screen")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Column {
                    Text("Theme Studio", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("Light, Dark, Fonts & Custom Glass Themes", color = palette.primaryAccent, fontSize = 11.sp)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isDark) "Dark" else "Light", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = isDark,
                    onCheckedChange = {
                        ThemeManager.setDarkMode(context, it)
                        HapticHelper.click(context)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = palette.primaryAccent, checkedTrackColor = palette.primaryAccent.copy(alpha = 0.4f))
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 880.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Spatial Theme Preview Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(GlassTokens.RadiusHero))
                    .background(Brush.linearGradient(listOf(Color(draftBgTriple.first), Color(draftBgTriple.second), Color(draftBgTriple.third))))
                    .border(GlassTokens.ThinStroke, Color(draftPrimary).copy(alpha = 0.55f), RoundedCornerShape(GlassTokens.RadiusHero))
                    .padding(16.dp)
            ) {
                val previewText = if (draftDark) Color.White else Color(0xFF171717)
                val innerGlassFill = if (draftDark) {
                    Color.White.copy(alpha = (draftAlpha * 0.24f).coerceIn(0.06f, 0.22f))
                } else {
                    Color.White.copy(alpha = (0.45f + draftAlpha * 0.45f).coerceIn(0.55f, 0.90f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "LIVE THEME PREVIEW • ${draftStyle.label.uppercase()}",
                            color = Color(draftPrimary),
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            if (draftDark) "Dark" else "Light",
                            color = previewText.copy(alpha = 0.72f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Mini simulated glass widget inside the theme backdrop
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(draftRadius.dp))
                            .background(innerGlassFill)
                            .border(GlassTokens.ThinStroke, Color(draftPrimary).copy(alpha = 0.45f), RoundedCornerShape(draftRadius.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            draftName.ifBlank { "Custom GlassVibe" },
                            color = previewText,
                            fontFamily = draftDisplayFont.toComposeFontFamily(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp
                        )
                        Text(
                            "Opacity ${(draftAlpha * 100).toInt()}% • ${draftDisplayFont.label} + ${draftBodyFont.label} • ${draftRadius}dp",
                            color = previewText.copy(alpha = 0.78f),
                            style = LocalTextStyle.current.tabular(),
                            fontFamily = draftBodyFont.toComposeFontFamily(),
                            fontSize = 11.5.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                    .background(Color(draftPrimary))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) { Text("Primary", color = if (draftDark) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                    .background(Color(draftSecondary))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) { Text("Secondary", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            // Built-in (10 Free) & Custom Theme Gallery
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("10 FREE & CUSTOM THEMES", color = palette.textSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.8.sp)
                GlassActionChip(
                    label = "Duplicate",
                    icon = Icons.Default.ContentCopy,
                    accent = palette.primaryAccent,
                    onClick = {
                        val dup = ThemeManager.duplicateTheme(context, activeTheme)
                        statusMessage = "Duplicated as \"${dup.name}\"!"
                        HapticHelper.click(context)
                    }
                )
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (ThemeManager.builtInThemes + customThemes).forEach { spec ->
                    val selected = activeTheme.id == spec.id
                    Column(
                        modifier = Modifier
                            .width(156.dp)
                            .clip(RoundedCornerShape(GlassTokens.RadiusCard))
                            .background(Brush.linearGradient(listOf(Color(spec.backgroundTopArgb), Color(spec.backgroundMidArgb))))
                            .border(if (selected) 2.dp else 1.dp, if (selected) Color(spec.primaryAccentArgb) else palette.cardBorder, RoundedCornerShape(GlassTokens.RadiusCard))
                            .clickable {
                                ThemeManager.applyThemeSpec(context, spec)
                                HapticHelper.click(context)
                            }
                            .padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val titleColor = if (spec.isDarkTheme) Color.White else Color(0xFF171717)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(spec.primaryAccentArgb)))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!spec.isBuiltIn) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Rename ${spec.name}",
                                        tint = titleColor.copy(alpha = 0.8f),
                                        modifier = Modifier.size(14.dp).clickable {
                                            renameTargetTheme = spec
                                            renameInput = spec.name
                                        }
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Default.Check, contentDescription = "Active Theme", tint = Color(spec.primaryAccentArgb), modifier = Modifier.size(16.dp))
                                } else if (!spec.isBuiltIn) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Delete ${spec.name}",
                                        tint = Color(0xFF999999),
                                        modifier = Modifier.size(15.dp).clickable {
                                            ThemeManager.deleteCustomTheme(context, spec.id)
                                        }
                                    )
                                }
                            }
                        }
                        Text(spec.name, color = titleColor, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (spec.isDarkTheme) "Dark • ${spec.glassStyle.label}" else "Light • ${spec.glassStyle.label}", color = titleColor.copy(alpha = 0.72f), fontSize = 10.5.sp)
                    }
                }
            }

            // Custom Theme Builder
            Text("CUSTOM THEME BUILDER", color = palette.textSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.8.sp)
            OutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it },
                label = { Text("Theme Name", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(GlassTokens.RadiusControl),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primaryAccent,
                    unfocusedBorderColor = palette.cardBorder,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Dark Base Surface", color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Switch(checked = draftDark, onCheckedChange = { draftDark = it })
            }

            Text("Background Gradient", color = palette.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeBgPalettes.forEach { bg ->
                    val sel = draftBgTriple == bg
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(Color(bg.first), Color(bg.second), Color(bg.third))))
                            .border(if (sel) 2.dp else 1.dp, if (sel) palette.primaryAccent else palette.cardBorder, RoundedCornerShape(10.dp))
                            .clickable { draftBgTriple = bg }
                    )
                }
            }

            Text("Primary & Secondary Accent", color = palette.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            val ringInk = if (palette.isDark) Color.White else Color(0xFF171717)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeAccentSwatches.forEach { argb ->
                    val sel = draftPrimary == argb
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(if (sel) 2.5.dp else 1.dp, if (sel) ringInk else palette.cardBorder, CircleShape)
                            .clickable { draftPrimary = argb },
                        contentAlignment = Alignment.Center
                    ) {
                        if (sel) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black.copy(alpha = 0.78f), modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeAccentSwatches.forEach { argb ->
                    val sel = draftSecondary == argb
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(argb))
                            .border(if (sel) 2.5.dp else 1.dp, if (sel) ringInk else palette.cardBorder, RoundedCornerShape(10.dp))
                            .clickable { draftSecondary = argb },
                        contentAlignment = Alignment.Center
                    ) {
                        if (sel) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black.copy(alpha = 0.78f), modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            Text("Glass Style & Fonts", color = palette.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassStyle.entries.forEach { st ->
                    GlassActionChip(st.label, accent = palette.primaryAccent, selected = draftStyle == st, onClick = { draftStyle = st })
                }
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontStyleOption.entries.forEach { f ->
                    GlassActionChip("Title: ${f.label}", accent = palette.primaryAccent, selected = draftDisplayFont == f, onClick = { draftDisplayFont = f })
                }
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontStyleOption.entries.forEach { f ->
                    GlassActionChip("Body: ${f.label}", accent = palette.primaryAccent, selected = draftBodyFont == f, onClick = { draftBodyFont = f })
                }
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconStyleOption.entries.forEach { ic ->
                    GlassActionChip("Icons: ${ic.label}", accent = palette.primaryAccent, selected = draftIconStyle == ic, onClick = { draftIconStyle = ic })
                }
            }

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Glass Opacity", color = palette.textPrimary, fontSize = 12.sp)
                    Text("${(draftAlpha * 100).toInt()}%", color = palette.primaryAccent, style = LocalTextStyle.current.tabular(), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Slider(
                    value = draftAlpha,
                    onValueChange = { draftAlpha = it },
                    valueRange = 0.10f..0.70f,
                    colors = SliderDefaults.colors(thumbColor = palette.primaryAccent, activeTrackColor = palette.primaryAccent)
                )
            }
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Corner Radius", color = palette.textPrimary, fontSize = 12.sp)
                    Text("${draftRadius}dp", color = palette.primaryAccent, style = LocalTextStyle.current.tabular(), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Slider(
                    value = draftRadius.toFloat(),
                    onValueChange = { draftRadius = it.toInt() },
                    valueRange = 12f..36f,
                    colors = SliderDefaults.colors(thumbColor = palette.primaryAccent, activeTrackColor = palette.primaryAccent)
                )
            }

            if (statusMessage.isNotBlank()) {
                Text(statusMessage, color = Color(0xFF808080), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val spec = CustomThemeSpec(
                            id = "custom_${System.currentTimeMillis()}",
                            name = draftName.trim().ifBlank { "Custom Theme" },
                            description = "Created in Theme Studio",
                            isDarkTheme = draftDark,
                            backgroundTopArgb = draftBgTriple.first,
                            backgroundMidArgb = draftBgTriple.second,
                            backgroundBottomArgb = draftBgTriple.third,
                            primaryAccentArgb = draftPrimary,
                            secondaryAccentArgb = draftSecondary,
                            glassStyle = draftStyle,
                            glassAlpha = draftAlpha,
                            displayFont = draftDisplayFont,
                            bodyFont = draftBodyFont,
                            iconStyle = draftIconStyle,
                            cornerRadiusDp = draftRadius,
                            isBuiltIn = false
                        )
                        ThemeManager.saveCustomTheme(context, spec, applyImmediately = true)
                        statusMessage = "Saved and activated \"${spec.name}\"!"
                        HapticHelper.splash(context)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                    shape = RoundedCornerShape(GlassTokens.RadiusPill)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = if (palette.isDark) Color.Black else Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save & Apply", color = if (palette.isDark) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }

                Button(
                    onClick = {
                        scope.launch {
                            val updated = GlassWidgetStore.applyCustomizationToAllWidgets(context) { _, current ->
                                ThemeManager.toWidgetCustomization(activeTheme, current)
                            }
                            GlassWidgetFlowTicker.updateAllWidgetsNow(context)
                            statusMessage = "Applied ${activeTheme.name} to $updated installed widget(s)!"
                            HapticHelper.splash(context)
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("apply_theme_to_widgets_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF666666)),
                    shape = RoundedCornerShape(GlassTokens.RadiusPill)
                ) {
                    Text("Sync to Widgets", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    renameTargetTheme?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTargetTheme = null },
            title = { Text("Rename Custom Theme") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    label = { Text("Theme Name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (ThemeManager.renameCustomTheme(context, target.id, renameInput)) {
                        statusMessage = "Renamed to \"${renameInput.trim()}\"!"
                    }
                    renameTargetTheme = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTargetTheme = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
