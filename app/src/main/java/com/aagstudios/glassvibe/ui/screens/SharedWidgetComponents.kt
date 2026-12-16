package com.aagstudios.glassvibe.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.AddHome
import com.aagstudios.glassvibe.ui.theme.icons.Bookmark
import com.aagstudios.glassvibe.ui.theme.icons.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import com.aagstudios.glassvibe.ui.theme.icons.HourglassTop
import androidx.compose.material.icons.filled.Info
import com.aagstudios.glassvibe.ui.theme.icons.Tune
import com.aagstudios.glassvibe.ui.theme.icons.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.model.WidgetInstanceConfig
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.physics.LiquidPhysicsStateHolder
import com.aagstudios.glassvibe.physics.LiquidViewModel
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.components.AppleGlassCard
import com.aagstudios.glassvibe.ui.components.CrystalEmptyState
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.WidgetRenderer
import com.aagstudios.glassvibe.ui.components.appleGlassSurface
import com.aagstudios.glassvibe.ui.components.renderers.WidgetRenderActions
import com.aagstudios.glassvibe.ui.components.tabular
import com.aagstudios.glassvibe.ui.theme.ColourPalettes
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.GlassWidgetLogger
import kotlin.math.roundToInt

data class GlassUiPalette(
    val isDark: Boolean,
    val textPrimary: Color,
    val textSecondary: Color,
    val cardSurface: Color,
    val chipSurface: Color,
    val cardBorder: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color
)

@Composable
fun rememberGlassUiPalette(): GlassUiPalette {
    val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
    val isDark by ThemeManager.isDarkMode.collectAsStateWithLifecycle()
    val roles by ThemeManager.activeRoles.collectAsStateWithLifecycle()
    val customAccent by ThemeManager.customAccentArgb.collectAsStateWithLifecycle()
    val customSecondary by ThemeManager.customSecondaryArgb.collectAsStateWithLifecycle()
    val ladderRoles = ColourPalettes.forId(roles.paletteId, isDark)
    val target = remember(activeTheme, isDark, ladderRoles, customAccent, customSecondary) {
        GlassUiPalette(
            isDark = ladderRoles.isDark,
            textPrimary = ladderRoles.textPrimary,
            textSecondary = ladderRoles.textSecondary,
            cardSurface = ladderRoles.surface.copy(alpha = if (ladderRoles.isDark) 0.84f else 0.92f),
            chipSurface = ladderRoles.surfaceVariant.copy(alpha = if (ladderRoles.isDark) 0.86f else 0.92f),
            cardBorder = ladderRoles.outline.copy(alpha = if (ladderRoles.isDark) 0.60f else 0.55f),
            primaryAccent = customAccent?.let { androidx.compose.ui.graphics.Color(it) } ?: ladderRoles.accent,
            secondaryAccent = customSecondary?.let { androidx.compose.ui.graphics.Color(it) } ?: ladderRoles.accentBright
        )
    }
    // Ease between palettes so a theme switch blends instead of flashing.
    val blend = tween<Color>(durationMillis = 280)
    val textPrimary by animateColorAsState(target.textPrimary, blend, label = "uiTextPrimary")
    val textSecondary by animateColorAsState(target.textSecondary, blend, label = "uiTextSecondary")
    val cardSurface by animateColorAsState(target.cardSurface, blend, label = "uiCardSurface")
    val chipSurface by animateColorAsState(target.chipSurface, blend, label = "uiChipSurface")
    val cardBorder by animateColorAsState(target.cardBorder, blend, label = "uiCardBorder")
    val primaryAccent by animateColorAsState(target.primaryAccent, blend, label = "uiPrimaryAccent")
    val secondaryAccent by animateColorAsState(target.secondaryAccent, blend, label = "uiSecondaryAccent")
    return GlassUiPalette(
        isDark = target.isDark,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        cardSurface = cardSurface,
        chipSurface = chipSurface,
        cardBorder = cardBorder,
        primaryAccent = primaryAccent,
        secondaryAccent = secondaryAccent
    )
}

sealed class PinDialogState {
    data class AwaitingConfirmation(val widget: WidgetItem, val providerLabel: String) : PinDialogState()
    data class Confirmed(val widget: WidgetItem, val appWidgetId: Int) : PinDialogState()
    data class ManualGuide(val widget: WidgetItem, val providerLabel: String, val reason: String) : PinDialogState()
}

@Composable
fun HeroLiquidShowcaseBanner(
    liquidViewModel: LiquidViewModel,
    liveSystemData: RealSystemDataState,
    actions: WidgetRenderActions,
    onOpenLab: () -> Unit
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val physicsState by liquidViewModel.physicsState.collectAsStateWithLifecycle()

    val heroWidget = remember {
        WidgetCatalogRepository.findById("liquid_prism_chamber")
            ?: WidgetCatalogRepository.getLiquidWidgets().first()
    }
    val heroCustomization = remember(heroWidget) {
        heroWidget.defaultCustomization.copy(useSensorPhysics = true)
    }

    AppleGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_liquid_banner"),
        cornerRadius = GlassTokens.RadiusHero,
        accentTint = palette.primaryAccent,
        elevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                        .background(palette.primaryAccent.copy(alpha = if (palette.isDark) 0.14f else 0.11f))
                        .border(GlassTokens.Hairline, palette.primaryAccent.copy(alpha = 0.28f), RoundedCornerShape(GlassTokens.RadiusPill))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(palette.primaryAccent)
                    )
                    Text(
                        "60 FPS FLUID ENGINE",
                        color = palette.primaryAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.0.sp
                    )
                }
                val tiltAccent = if (physicsState.isUpsideDown) palette.secondaryAccent else palette.primaryAccent
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                        .background(tiltAccent.copy(alpha = 0.14f))
                        .border(GlassTokens.Hairline, tiltAccent.copy(alpha = 0.38f), RoundedCornerShape(GlassTokens.RadiusPill))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (physicsState.isUpsideDown) "INVERTED 180°" else "${physicsState.tiltAngleDeg.roundToInt()}° TILT",
                        color = tiltAccent,
                        style = LocalTextStyle.current.tabular(),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "Sensor-Fusion Liquid Glass",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    letterSpacing = (-0.35).sp
                )
                Text(
                    "Tilt, shake, invert, or tap to ripple real shallow-water physics.",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.35f)
                    .heightIn(min = 126.dp, max = 168.dp)
                    .clip(RoundedCornerShape(GlassTokens.RadiusCard))
                    .background(if (palette.isDark) Color(0xFF090909) else Color(0xFF171717).copy(alpha = 0.06f))
                    .border(
                        GlassTokens.ThinStroke,
                        Color.White.copy(alpha = if (palette.isDark) 0.18f else 0.72f),
                        RoundedCornerShape(GlassTokens.RadiusCard)
                    )
            ) {
                WidgetRenderer(
                    widget = heroWidget,
                    customization = heroCustomization,
                    physicsState = physicsState,
                    stateHolder = liquidViewModel.stateHolder,
                    isInteractive = true,
                    realSystemData = liveSystemData,
                    actions = actions
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Tap vessel to splash • Drag to slosh",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Button(
                    onClick = { HapticHelper.click(context); onOpenLab() },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                    shape = RoundedCornerShape(GlassTokens.RadiusPill),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        "Open Liquid Lab",
                        color = if (palette.isDark) Color(0xFF070707) else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun WidgetGridCard(
    widget: WidgetItem,
    customization: com.aagstudios.glassvibe.model.WidgetCustomization,
    stateHolder: LiquidPhysicsStateHolder,
    liveSystemData: RealSystemDataState,
    actions: WidgetRenderActions,
    isFavorite: Boolean,
    onOpenEditor: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPinDirect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberGlassUiPalette()
    val effectiveSize = customization.sizeOverride ?: widget.sizeType
    val cardBoxModifier = when (effectiveSize) {
        WidgetSizeType.SMALL_2x2 -> Modifier.fillMaxWidth().aspectRatio(1.02f).heightIn(min = 148.dp, max = 198.dp)
        WidgetSizeType.MEDIUM_4x2 -> Modifier.fillMaxWidth().aspectRatio(2.15f).heightIn(min = 138.dp, max = 220.dp)
        WidgetSizeType.LARGE_4x4 -> Modifier.fillMaxWidth().aspectRatio(1.12f).heightIn(min = 240.dp, max = 350.dp)
        WidgetSizeType.WIDE_4x1 -> Modifier.fillMaxWidth().aspectRatio(3.4f).heightIn(min = 88.dp, max = 126.dp)
        WidgetSizeType.PILL_2x1 -> Modifier.fillMaxWidth().aspectRatio(1.95f).heightIn(min = 86.dp, max = 118.dp)
    }

    AppleGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = GlassTokens.RadiusShell,
        accentTint = palette.primaryAccent.copy(alpha = 0.55f),
        elevation = 6.dp,
        onClick = onOpenEditor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = cardBoxModifier
                    .clip(RoundedCornerShape(customization.cornerRadiusDp.dp))
                    .background(
                        if (palette.isDark) Color(0xFF070707).copy(alpha = 0.52f)
                        else Color(0xFF171717).copy(alpha = 0.05f)
                    )
                    .clickable(onClick = onOpenEditor)
            ) {
                WidgetRenderer(
                    widget = widget,
                    customization = customization,
                    stateHolder = stateHolder,
                    isInteractive = false,
                    realSystemData = liveSystemData,
                    actions = actions
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                        .background(Color(0xFF070707).copy(alpha = 0.62f))
                        .border(GlassTokens.Hairline, Color.White.copy(alpha = 0.24f), RoundedCornerShape(GlassTokens.RadiusPill))
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(palette.primaryAccent)
                            .clickable(onClick = onPinDirect),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AddHome,
                            contentDescription = "Add to Home Screen",
                            tint = if (palette.isDark) Color(0xFF070707) else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleFavorite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save Widget",
                            tint = if (isFavorite) palette.primaryAccent else palette.textPrimary.copy(alpha = 0.90f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenEditor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "Customize Widget",
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = widget.title,
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = widget.category.title,
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                        .background(palette.chipSurface)
                        .border(GlassTokens.Hairline, palette.cardBorder, RoundedCornerShape(GlassTokens.RadiusPill))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        effectiveSize.label,
                        color = palette.primaryAccent,
                        style = LocalTextStyle.current.tabular(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstalledWidgetsModalSheet(
    installedInstances: List<WidgetInstanceConfig>,
    onDismiss: () -> Unit,
    onSelectInstance: (WidgetItem, WidgetInstanceConfig) -> Unit
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    var showDiagnostics by remember { mutableStateOf(false) }
    val diagEntries by GlassWidgetLogger.entries.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        GlassWidgetLogger.getLogs(context)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (palette.isDark) GlassTokens.ObsidianElevated else Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Installed Widgets",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        "Each placed widget keeps its own independent configuration.",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
                TextButton(onClick = { showDiagnostics = !showDiagnostics }) {
                    Text(
                        if (showDiagnostics) "Widgets" else "Diagnostics",
                        color = palette.primaryAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (showDiagnostics) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Lifecycle Logs (${diagEntries.size})",
                        color = palette.textSecondary,
                        style = LocalTextStyle.current.tabular(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { GlassWidgetLogger.clear(context) }) {
                        Text("Clear", color = palette.textSecondary, fontSize = 11.sp)
                    }
                }
                if (diagEntries.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No widget lifecycle logs recorded yet.", color = palette.textSecondary, fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(diagEntries) { entry ->
                            val levelColor = when (entry.level) {
                                "ERROR" -> Color(0xFFFB7185)
                                "WARN" -> Color(0xFFFBBF24)
                                else -> palette.secondaryAccent
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .appleGlassSurface(
                                        cornerRadius = GlassTokens.RadiusControl,
                                        isDark = palette.isDark,
                                        elevation = 2.dp
                                    )
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "${entry.formattedTime()} [${entry.level}] ${entry.tag}${entry.appWidgetId?.let { " #$it" } ?: ""}",
                                    color = levelColor,
                                    style = LocalTextStyle.current.tabular(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(entry.message, color = palette.textPrimary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            } else if (installedInstances.isEmpty()) {
                CrystalEmptyState(
                    title = "No widgets pinned yet",
                    subtitle = "Tap + on any widget card to add a widget here, then long-press your home screen to place it.",
                    icon = Icons.Default.Widgets
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(installedInstances, key = { it.appWidgetId }) { inst ->
                        val item = WidgetCatalogRepository.findById(inst.widgetId)
                        AppleGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = GlassTokens.RadiusTile,
                            elevation = 3.dp,
                            onClick = {
                                if (item != null) {
                                    onSelectInstance(item, inst)
                                }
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
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        "${inst.customization.presetName} • ${inst.widthDp}×${inst.heightDp}dp",
                                        color = palette.primaryAccent,
                                        style = LocalTextStyle.current.tabular(),
                                        fontSize = 11.sp
                                    )
                                }
                                Icon(Icons.Default.Tune, contentDescription = "Configure Instance", tint = palette.primaryAccent)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun PinStatusAlertDialog(
    state: PinDialogState,
    onDismiss: () -> Unit
) {
    val palette = rememberGlassUiPalette()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (palette.isDark) GlassTokens.ObsidianElevated else Color.White,
        icon = {
            val (icon, tint) = when (state) {
                is PinDialogState.AwaitingConfirmation -> Icons.Default.HourglassTop to palette.secondaryAccent
                is PinDialogState.Confirmed -> Icons.Default.CheckCircle to palette.primaryAccent
                is PinDialogState.ManualGuide -> Icons.Default.Info to palette.primaryAccent
            }
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(36.dp))
        },
        title = {
            val titleText = when (state) {
                is PinDialogState.AwaitingConfirmation -> "Confirm on Launcher"
                is PinDialogState.Confirmed -> "Widget Added (#${state.appWidgetId})"
                is PinDialogState.ManualGuide -> "Manual Home-Screen Setup"
            }
            Text(titleText, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (state) {
                    is PinDialogState.AwaitingConfirmation -> {
                        Text(
                            "Your launcher has been asked to pin \"${state.widget.title}\". Tap Add on the system dialog to place it.",
                            color = palette.textSecondary, fontSize = 13.sp, lineHeight = 18.sp
                        )
                        Text(
                            "If no prompt appeared, long-press empty home-screen space -> Widgets -> \"${state.providerLabel}\".",
                            color = palette.textSecondary, fontSize = 12.sp, lineHeight = 16.sp
                        )
                    }
                    is PinDialogState.Confirmed -> {
                        Text(
                            "Confirmed! \"${state.widget.title}\" is now active as independent Widget #${state.appWidgetId} on your home screen.",
                            color = palette.textSecondary, fontSize = 13.sp, lineHeight = 18.sp
                        )
                    }
                    is PinDialogState.ManualGuide -> {
                        Text(state.reason, color = palette.textSecondary, fontSize = 13.sp, lineHeight = 18.sp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.chipSurface)
                                .padding(12.dp)
                        ) {
                            Text(
                                "1. Long-press empty home-screen space\n2. Tap Widgets\n3. Choose \"${state.providerLabel}\" — your design is pre-selected!",
                                color = palette.textPrimary, fontSize = 12.sp, lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    "Done",
                    color = if (palette.isDark) Color.Black else Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
