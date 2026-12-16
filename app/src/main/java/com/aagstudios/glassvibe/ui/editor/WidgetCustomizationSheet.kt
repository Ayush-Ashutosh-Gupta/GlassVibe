package com.aagstudios.glassvibe.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Add
import com.aagstudios.glassvibe.ui.theme.icons.AddHome
import com.aagstudios.glassvibe.ui.theme.icons.Bookmark
import com.aagstudios.glassvibe.ui.theme.icons.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import com.aagstudios.glassvibe.ui.theme.icons.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import com.aagstudios.glassvibe.ui.theme.icons.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.model.ContentAlignmentOption
import com.aagstudios.glassvibe.model.CustomizationPresets
import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.GlassTintPalettes
import com.aagstudios.glassvibe.model.IconStyleOption
import com.aagstudios.glassvibe.model.WallpaperPresets
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.physics.LiquidPhysicsStateHolder
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.components.GlassActionChip
import com.aagstudios.glassvibe.ui.components.GlassIconButton
import com.aagstudios.glassvibe.ui.components.GlassSegmentedControl
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.WidgetRenderer
import com.aagstudios.glassvibe.ui.components.appleGlassSurface
import com.aagstudios.glassvibe.ui.components.renderers.WidgetRenderActions
import com.aagstudios.glassvibe.ui.components.tabular
import com.aagstudios.glassvibe.ui.screens.rememberGlassUiPalette
import com.aagstudios.glassvibe.ui.theme.FontStyleOption
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.WidgetCapabilitySpec
import java.util.Locale

private val CustomAccentSwatches = listOf(
    0xFF8B5CF6L, 0xFF38BDF8L, 0xFFF472B6L, 0xFFFBBF24L,
    0xFF34D399L, 0xFF60A5FAL, 0xFFFB7185L, 0xFFFFFFFFL
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetCustomizationSheet(
    widget: WidgetItem,
    customization: WidgetCustomization,
    physicsState: LiquidPhysicsState,
    stateHolder: LiquidPhysicsStateHolder? = null,
    realSystemData: RealSystemDataState = RealSystemDataState(),
    editingAppWidgetId: Int? = null,
    onCustomizationChange: (WidgetCustomization) -> Unit,
    onDismiss: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPinWidget: (WidgetItem, WidgetCustomization) -> Unit,
    onSaveInstance: ((Int, WidgetItem, WidgetCustomization) -> Boolean)? = null,
    actions: WidgetRenderActions = WidgetRenderActions()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    var studioTab by remember { mutableIntStateOf(0) } // 0: Presets & Glass, 1: Typography & Layout, 2: Liquid & Content
    var saveFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val capability = remember(widget.id) { WidgetCapabilitySpec.forWidget(widget) }
    val wallpapers = WallpaperPresets.wallpapers
    val effectiveSize = customization.sizeOverride ?: widget.sizeType

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.isDark) GlassTokens.ObsidianBase else GlassTokens.AlabasterBase,
        dragHandle = null,
        modifier = Modifier.testTag("customization_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = GlassTokens.SpaceLg, vertical = GlassTokens.SpaceMd),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .appleGlassSurface(
                                cornerRadius = GlassTokens.RadiusTile,
                                isDark = palette.isDark,
                                accentTint = palette.primaryAccent,
                                elevation = 2.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editingAppWidgetId != null) "${widget.title} (#$editingAppWidgetId)" else widget.title,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = LocalTextStyle.current.tabular()
                        )
                        Text(
                            text = "${widget.category.title} • ${effectiveSize.label} • ${customization.presetName}",
                            color = palette.textSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassIconButton(
                        icon = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save Favorite",
                        accent = if (isFavorite) palette.primaryAccent else palette.textSecondary,
                        onClick = {
                            onToggleFavorite()
                            HapticHelper.click(context)
                        },
                        size = 48.dp,
                        modifier = Modifier.testTag("favorite_button")
                    )
                    GlassIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Close",
                        accent = palette.textPrimary,
                        onClick = onDismiss,
                        size = 48.dp,
                        modifier = Modifier.testTag("close_sheet_button")
                    )
                }
            }

            // Live Interactive Preview Stage
            val activeWallpaper = wallpapers.getOrElse(customization.wallpaperIndex) { wallpapers[0] }
            val previewHeight = when (effectiveSize) {
                WidgetSizeType.LARGE_4x4 -> 215.dp
                WidgetSizeType.MEDIUM_4x2 -> 165.dp
                WidgetSizeType.SMALL_2x2 -> 175.dp
                WidgetSizeType.WIDE_4x1 -> 125.dp
                WidgetSizeType.PILL_2x1 -> 125.dp
            }
            val previewWidthFraction = when (effectiveSize) {
                WidgetSizeType.SMALL_2x2 -> 0.54f
                WidgetSizeType.PILL_2x1 -> 0.56f
                else -> 0.90f
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
                    .padding(horizontal = GlassTokens.SpaceLg)
                    .appleGlassSurface(
                        cornerRadius = GlassTokens.RadiusHero,
                        isDark = palette.isDark,
                        accentTint = palette.primaryAccent,
                        elevation = 10.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (activeWallpaper.resId != null) {
                    Image(
                        painter = painterResource(activeWallpaper.resId),
                        contentDescription = "Wallpaper Backdrop",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(activeWallpaper.gradientColors))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.24f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.20f)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                        .background(Color.Black.copy(alpha = 0.44f))
                        .border(GlassTokens.Hairline, Color.White.copy(alpha = 0.28f), RoundedCornerShape(GlassTokens.RadiusPill))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${effectiveSize.label} • ${customization.glassStyle.label}",
                        color = Color.White,
                        style = LocalTextStyle.current.tabular(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(modifier = Modifier.fillMaxWidth(previewWidthFraction).height(previewHeight)) {
                    WidgetRenderer(
                        widget = widget,
                        customization = customization,
                        physicsState = physicsState,
                        stateHolder = stateHolder,
                        isInteractive = true,
                        realSystemData = realSystemData,
                        actions = actions
                    )
                }
            }

            // Studio Sub-Tabs
            Spacer(modifier = Modifier.height(GlassTokens.SpaceMd))
            GlassSegmentedControl(
                options = listOf("Glass & Presets", "Type & Layout", "Physics & Data"),
                selectedIndex = studioTab,
                onSelect = {
                    studioTab = it
                    HapticHelper.tick(context)
                },
                accent = palette.primaryAccent,
                modifier = Modifier.padding(horizontal = GlassTokens.SpaceLg),
                testTagPrefix = "studio_tab"
            )

            // Scrollable Controls
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = GlassTokens.SpaceLg, vertical = GlassTokens.SpaceMd),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (studioTab) {
                    0 -> GlassStyleAndPresetsTab(customization, wallpapers.size, onCustomizationChange)
                    1 -> TypographyAndLayoutTab(capability, customization, onCustomizationChange)
                    else -> PhysicsAndDataTab(widget, capability, customization, onCustomizationChange)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            saveFeedback?.let { (isOk, msg) ->
                val bannerAccent = if (isOk) palette.secondaryAccent else palette.primaryAccent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = GlassTokens.SpaceLg, vertical = 6.dp)
                        .clip(RoundedCornerShape(GlassTokens.RadiusControl))
                        .background(bannerAccent.copy(alpha = 0.16f))
                        .border(GlassTokens.ThinStroke, bannerAccent.copy(alpha = 0.55f), RoundedCornerShape(GlassTokens.RadiusControl))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg,
                        color = palette.textPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss status",
                        tint = palette.textSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { saveFeedback = null }
                    )
                }
            }

            // Bottom Action Bar
            val dockShape = RoundedCornerShape(
                topStart = GlassTokens.RadiusShell,
                topEnd = GlassTokens.RadiusShell
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .appleGlassSurface(
                        cornerRadius = GlassTokens.RadiusShell,
                        isDark = palette.isDark,
                        elevation = 8.dp,
                        shape = dockShape
                    )
                    .padding(GlassTokens.SpaceLg),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        saveFeedback = null
                        onCustomizationChange(widget.defaultCustomization)
                        HapticHelper.click(context)
                    },
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(GlassTokens.RadiusControl),
                    border = BorderStroke(GlassTokens.ThinStroke, palette.cardBorder)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                if (editingAppWidgetId != null && onSaveInstance != null) {
                    Button(
                        onClick = {
                            val ok = onSaveInstance(editingAppWidgetId, widget, customization)
                            if (ok) {
                                HapticHelper.splash(context)
                                onDismiss()
                            } else {
                                HapticHelper.click(context)
                                saveFeedback = false to "Unable to push changes to home widget #$editingAppWidgetId. Verify launcher placement and retry."
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_instance_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                        shape = RoundedCornerShape(GlassTokens.RadiusControl)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = if (palette.isDark) Color.Black else Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Update Widget #$editingAppWidgetId",
                            color = if (palette.isDark) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            style = LocalTextStyle.current.tabular()
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            onPinWidget(widget, customization)
                            HapticHelper.splash(context)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pin_widget_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                        shape = RoundedCornerShape(GlassTokens.RadiusControl)
                    ) {
                        val btnInk = if (palette.isDark) Color(0xFF070707) else Color.White
                        Icon(Icons.Default.AddHome, contentDescription = null, tint = btnInk, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add to Home Screen", color = btnInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassStyleAndPresetsTab(
    c: WidgetCustomization,
    wallpaperCount: Int,
    onChange: (WidgetCustomization) -> Unit
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val dataVersion by UserPreferencesRepository.dataVersion.collectAsStateWithLifecycle()
    val customPresets = remember(dataVersion) { UserPreferencesRepository.getCustomPresets(context) }
    val allPresets = remember(customPresets) { CustomizationPresets.all + customPresets }
    var showSaveDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }
    var renameSourceName by remember { mutableStateOf<String?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var renameError by remember { mutableStateOf<String?>(null) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionLabel("ONE-TAP STUDIO PRESETS")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassActionChip(
                label = "Duplicate",
                icon = Icons.Default.ContentCopy,
                accent = palette.primaryAccent,
                selected = false,
                onClick = {
                    val duplicated = UserPreferencesRepository.duplicateCustomPreset(context, c.presetName)
                    if (duplicated != null) {
                        onChange(c.copy(presetName = duplicated.name))
                    } else {
                        val fallbackName = "${c.presetName.ifBlank { "Studio" }.take(20)} Copy"
                        UserPreferencesRepository.saveCustomPreset(
                            context = context,
                            name = fallbackName,
                            description = "Duplicated in Studio (${c.glassStyle.label})",
                            customization = c
                        )
                        onChange(c.copy(presetName = fallbackName))
                    }
                    HapticHelper.click(context)
                }
            )
            GlassActionChip(
                label = "Save",
                icon = Icons.Default.Add,
                accent = palette.primaryAccent,
                selected = true,
                onClick = {
                    newPresetName = ""
                    showSaveDialog = true
                    HapticHelper.click(context)
                }
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        allPresets.forEach { preset ->
            val selected = c.presetName == preset.name
            val applyPreset = {
                onChange(
                    preset.customization.copy(
                        sizeOverride = c.sizeOverride,
                        manualLiquidLevel = c.manualLiquidLevel,
                        useSensorPhysics = c.useSensorPhysics,
                        contentAlignment = c.contentAlignment
                    )
                )
                HapticHelper.click(context)
            }
            if (!preset.isCustomUserPreset) {
                GlassActionChip(
                    label = preset.name,
                    accent = palette.primaryAccent,
                    selected = selected,
                    onClick = applyPreset
                )
            } else {
                val bg = if (selected) {
                    palette.primaryAccent.copy(alpha = if (palette.isDark) 0.22f else 0.16f)
                } else {
                    palette.chipSurface
                }
                val stroke = if (selected) palette.primaryAccent.copy(alpha = 0.58f) else palette.cardBorder
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 38.dp)
                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                        .background(bg)
                        .border(GlassTokens.ThinStroke, stroke, RoundedCornerShape(GlassTokens.RadiusPill))
                        .clickable(onClick = applyPreset)
                        .padding(start = 13.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = preset.name,
                        color = palette.textPrimary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable {
                                renameSourceName = preset.name
                                renameInput = preset.name
                                renameError = null
                                HapticHelper.tick(context)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Rename preset ${preset.name}",
                            tint = palette.primaryAccent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable {
                                UserPreferencesRepository.deleteCustomPreset(context, preset.name)
                                if (c.presetName.equals(preset.name, ignoreCase = true)) {
                                    onChange(c.copy(presetName = "Custom"))
                                }
                                HapticHelper.tick(context)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Delete preset ${preset.name}",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = if (palette.isDark) GlassTokens.ObsidianElevated else GlassTokens.AlabasterElevated,
            title = {
                Text(
                    "Save Custom Glass Preset",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it },
                    label = { Text("Preset Name", fontSize = 12.sp) },
                    placeholder = { Text("e.g. Obsidian Mint", color = palette.textSecondary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primaryAccent,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedLabelColor = palette.primaryAccent,
                        unfocusedLabelColor = palette.textSecondary,
                        cursorColor = palette.primaryAccent
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = newPresetName.trim()
                        if (name.isNotEmpty()) {
                            UserPreferencesRepository.saveCustomPreset(
                                context = context,
                                name = name,
                                description = "Saved in Studio (${c.glassStyle.label})",
                                customization = c
                            )
                            onChange(c.copy(presetName = name))
                            showSaveDialog = false
                            HapticHelper.splash(context)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                ) { Text("Save", color = if (palette.isDark) Color.Black else Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    renameSourceName?.let { oldName ->
        AlertDialog(
            onDismissRequest = { renameSourceName = null },
            containerColor = if (palette.isDark) GlassTokens.ObsidianElevated else GlassTokens.AlabasterElevated,
            title = {
                Text(
                    "Rename Preset",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it; renameError = null },
                        label = { Text("New Preset Name", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primaryAccent,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            focusedLabelColor = palette.primaryAccent,
                            unfocusedLabelColor = palette.textSecondary,
                            cursorColor = palette.primaryAccent
                        )
                    )
                    renameError?.let { err ->
                        Text(err, color = palette.primaryAccent, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameInput.trim()
                        val renamed = UserPreferencesRepository.renameCustomPreset(context, oldName, trimmed)
                        if (renamed) {
                            if (c.presetName.equals(oldName, ignoreCase = true)) {
                                onChange(c.copy(presetName = trimmed))
                            }
                            renameSourceName = null
                            HapticHelper.splash(context)
                        } else {
                            renameError = "Enter a unique preset name."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                ) { Text("Rename", color = if (palette.isDark) Color.Black else Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renameSourceName = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    SectionLabel("GLASS MATERIAL STYLE")
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassStyle.entries.forEach { style ->
            ChipPill(style.label, c.glassStyle == style) {
                onChange(c.copy(glassStyle = style))
                HapticHelper.tick(context)
            }
        }
    }

    StudioToggleRow("Dark Smoked Glass", "Switch between dark smoked & light frosted crystal", c.isDarkGlass) {
        onChange(c.copy(isDarkGlass = it))
    }

    SectionLabel("TINT PALETTE & CUSTOM ACCENT")
    val selectedSwatchRing = if (palette.isDark) Color.White else Color(0xFF171717)
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassTintPalettes.tints.forEachIndexed { idx, tint ->
            val sel = c.tintIndex == idx && c.customAccentArgb == null
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.liquidColor)
                    .border(if (sel) 2.5.dp else 1.dp, if (sel) selectedSwatchRing else palette.cardBorder, CircleShape)
                    .clickable { onChange(c.copy(tintIndex = idx, customAccentArgb = null)); HapticHelper.tick(context) },
                contentAlignment = Alignment.Center
            ) {
                if (sel) {
                    Icon(Icons.Default.Check, contentDescription = "Selected tint", tint = Color.Black.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
                }
            }
        }
        CustomAccentSwatches.forEach { argb ->
            val sel = c.customAccentArgb == argb
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(argb))
                    .border(if (sel) 2.5.dp else 1.dp, if (sel) selectedSwatchRing else palette.cardBorder, RoundedCornerShape(11.dp))
                    .clickable { onChange(c.copy(customAccentArgb = argb)); HapticHelper.tick(context) },
                contentAlignment = Alignment.Center
            ) {
                if (sel) {
                    Icon(Icons.Default.Check, contentDescription = "Selected accent", tint = Color.Black.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .appleGlassSurface(
                cornerRadius = GlassTokens.RadiusCard,
                isDark = palette.isDark,
                elevation = 2.dp
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SectionLabel("OPTICS & SURFACE GEOMETRY")
        StudioSlider("Glass Opacity", "${(c.glassAlpha * 100).toInt()}%", c.glassAlpha, 0.08f..0.80f) { onChange(c.copy(glassAlpha = it)) }
        StudioSlider("Gradient Angle", "${c.gradientAngleDeg.toInt()}°", c.gradientAngleDeg, 0f..360f) { onChange(c.copy(gradientAngleDeg = it)) }
        StudioSlider("Border Opacity", "${(c.borderOpacity * 100).toInt()}%", c.borderOpacity, 0.1f..0.95f) { onChange(c.copy(borderOpacity = it)) }
        StudioSlider("Border Width", String.format(Locale.US, "%.1fdp", c.borderWidthDp), c.borderWidthDp, 0.5f..4.0f) { onChange(c.copy(borderWidthDp = it)) }
        StudioSlider("Corner Radius", "${c.cornerRadiusDp}dp", c.cornerRadiusDp.toFloat(), 8f..40f) { onChange(c.copy(cornerRadiusDp = it.toInt())) }
        StudioSlider("Shadow Intensity", "${(c.shadowIntensity * 100).toInt()}%", c.shadowIntensity, 0f..1f) { onChange(c.copy(shadowIntensity = it)) }
        StudioSlider("Glow Intensity", "${(c.glowIntensity * 100).toInt()}%", c.glowIntensity, 0f..1f) { onChange(c.copy(glowIntensity = it)) }
    }

    SectionLabel("STUDIO PREVIEW BACKDROP (IN-APP ONLY)")
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WallpaperPresets.wallpapers.take(wallpaperCount).forEachIndexed { idx, wp ->
            ChipPill(wp.name, c.wallpaperIndex == idx) {
                onChange(c.copy(wallpaperIndex = idx))
            }
        }
    }
}

@Composable
private fun TypographyAndLayoutTab(
    cap: WidgetCapabilitySpec,
    c: WidgetCustomization,
    onChange: (WidgetCustomization) -> Unit
) {
    val palette = rememberGlassUiPalette()
    SectionLabel("FONT FAMILY")
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FontStyleOption.entries.forEach { font ->
            ChipPill(font.label, c.fontStyle == font) {
                onChange(c.copy(fontStyle = font))
            }
        }
    }

    StudioSlider("Text Size Scale", "${(c.textScale * 100).toInt()}%", c.textScale, 0.80f..1.35f) {
        onChange(c.copy(textScale = it))
    }

    if (cap.supportsIconStyle) {
        SectionLabel("ICON STYLE")
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconStyleOption.entries.forEach { style ->
                ChipPill(style.label, c.iconStyle == style) {
                    onChange(c.copy(iconStyle = style))
                }
            }
        }
    }

    SectionLabel("CONTENT ALIGNMENT")
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ContentAlignmentOption.entries.forEach { alignOpt ->
            ChipPill(alignOpt.label, c.contentAlignment == alignOpt) {
                onChange(c.copy(contentAlignment = alignOpt))
            }
        }
    }

    SectionLabel("PREVIEW LAYOUT SIZE")
    Text(
        text = "Previews grid proportions; home screen widgets adapt automatically when drag-resized.",
        color = palette.textSecondary,
        fontSize = 11.sp
    )
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChipPill("Default", c.sizeOverride == null) { onChange(c.copy(sizeOverride = null)) }
        WidgetSizeType.entries.forEach { sz ->
            ChipPill(sz.label, c.sizeOverride == sz) { onChange(c.copy(sizeOverride = sz)) }
        }
    }

    if (cap.supportsHeaderToggle || cap.supportsSubtitleToggle || cap.supportsBadgeToggle || cap.supportsSecondaryMetric) {
        SectionLabel("VISIBLE ELEMENTS")
        if (cap.supportsHeaderToggle) {
            StudioToggleRow("Show Header Label", "Category / widget title header", c.showHeader) { onChange(c.copy(showHeader = it)) }
        }
        if (cap.supportsSubtitleToggle) {
            StudioToggleRow("Show Subtitle & Date", "Secondary description line", c.showSubtitle) { onChange(c.copy(showSubtitle = it)) }
        }
        if (cap.supportsBadgeToggle) {
            StudioToggleRow("Show Status Badge", "Status pills and counters", c.showBadge) { onChange(c.copy(showBadge = it)) }
        }
        if (cap.supportsSecondaryMetric) {
            StudioToggleRow("Show Secondary Metrics", "Extra details like wind/temp/voltage", c.showSecondaryMetric) { onChange(c.copy(showSecondaryMetric = it)) }
        }
    }
}

@Composable
private fun PhysicsAndDataTab(
    widget: WidgetItem,
    cap: WidgetCapabilitySpec,
    c: WidgetCustomization,
    onChange: (WidgetCustomization) -> Unit
) {
    if (cap.supportsLiquidPhysics) {
        SectionLabel("LIQUID PHYSICS TUNING")
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FluidViscosity.entries.forEach { v ->
                ChipPill(v.label, c.viscosity == v) { onChange(c.copy(viscosity = v)) }
            }
        }
        StudioToggleRow("Hardware Motion Sensors", "Tilt & invert phone to slosh", c.useSensorPhysics) {
            onChange(c.copy(useSensorPhysics = it))
        }
        StudioSlider("Fluid Fill Level", "${(c.manualLiquidLevel * 100).toInt()}%", c.manualLiquidLevel, 0.10f..0.92f) {
            onChange(c.copy(manualLiquidLevel = it))
        }
        if (!c.useSensorPhysics) {
            StudioSlider("Manual Tilt Angle", "${c.manualTiltAngleDeg.toInt()}°", c.manualTiltAngleDeg, -180f..180f) {
                onChange(c.copy(manualTiltAngleDeg = it))
            }
        }
    }
    WidgetContextualDataEditor(widget = widget)
}

@Composable
private fun SectionLabel(text: String) {
    val palette = rememberGlassUiPalette()
    Text(
        text = text,
        color = palette.textSecondary,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.9.sp
    )
}

@Composable
private fun ChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = rememberGlassUiPalette()
    GlassActionChip(
        label = label,
        accent = palette.primaryAccent,
        selected = selected,
        onClick = onClick
    )
}

@Composable
private fun StudioSlider(label: String, valueLabel: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val palette = rememberGlassUiPalette()
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(
                text = valueLabel,
                color = palette.primaryAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                style = LocalTextStyle.current.tabular()
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.primaryAccent,
                activeTrackColor = palette.primaryAccent,
                inactiveTrackColor = palette.cardBorder
            )
        )
    }
}

@Composable
private fun StudioToggleRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val palette = rememberGlassUiPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleGlassSurface(
                cornerRadius = GlassTokens.RadiusTile,
                isDark = palette.isDark,
                accentTint = if (checked) palette.primaryAccent else Color.Transparent,
                elevation = 2.dp
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = palette.textSecondary, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.primaryAccent
            )
        )
    }
}
