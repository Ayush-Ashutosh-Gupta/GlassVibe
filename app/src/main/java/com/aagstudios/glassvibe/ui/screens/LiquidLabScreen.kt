package com.aagstudios.glassvibe.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import com.aagstudios.glassvibe.ui.theme.icons.Sensors
import com.aagstudios.glassvibe.ui.theme.icons.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.GlassTintPalettes
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.physics.LiquidViewModel
import com.aagstudios.glassvibe.ui.components.AppleGlassCard
import com.aagstudios.glassvibe.ui.components.GlassActionChip
import com.aagstudios.glassvibe.ui.components.GlassCard
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.LiquidPhysicsCanvas
import com.aagstudios.glassvibe.ui.components.appleGlassSurface
import com.aagstudios.glassvibe.ui.components.tabular
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.HapticHelper
import kotlin.math.roundToInt

@Composable
fun LiquidLabScreen(
    liquidViewModel: LiquidViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val currentPreset by ThemeManager.currentPreset.collectAsStateWithLifecycle()
    // Kept as a State (not read here): only the small tank/badge composables
    // below read it, so ~12 Hz label updates no longer recompose the sliders.
    val physicsState = liquidViewModel.physicsState.collectAsStateWithLifecycle()
    val useSensor by liquidViewModel.useSensor.collectAsStateWithLifecycle()
    val manualTilt by liquidViewModel.manualTiltDeg.collectAsStateWithLifecycle()
    val viscosity by liquidViewModel.viscosity.collectAsStateWithLifecycle()

    var selectedVesselIndex by remember { mutableIntStateOf(0) }
    var selectedTintIndex by remember { mutableIntStateOf(currentPreset.tintIndex) }
    var fillLevel by remember { mutableFloatStateOf(0.62f) }

    val vessels = listOf(
        "Lab Beaker" to "Tapered crystal vessel with shallow-water wave tank",
        "Power Cell" to "Cylindrical energy cell storing luminous fluid",
        "Hydro Flask" to "Hydration chamber with buoyant micro-bubbles",
        "Elixir Orb" to "Spherical glass orb with low-drag surface tension"
    )

    val currentCustomization = remember(
        selectedTintIndex,
        selectedVesselIndex,
        fillLevel,
        manualTilt,
        useSensor,
        viscosity,
        currentPreset
    ) {
        WidgetCustomization(
            tintIndex = selectedTintIndex,
            glassAlpha = currentPreset.glassAlpha,
            borderOpacity = currentPreset.borderOpacity,
            borderWidthDp = 1.8f,
            cornerRadiusDp = if (selectedVesselIndex == 3) 44 else 26,
            manualLiquidLevel = fillLevel,
            manualTiltAngleDeg = manualTilt,
            useSensorPhysics = useSensor,
            viscosity = viscosity,
            glowIntensity = currentPreset.glowIntensity
        )
    }

    val currentTint = GlassTintPalettes.tints.getOrElse(selectedTintIndex) { GlassTintPalettes.tints[0] }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(currentPreset.backgroundGradient))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("liquid_lab_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top Navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .appleGlassSurface(
                                cornerRadius = GlassTokens.RadiusPill,
                                isDark = true,
                                elevation = 3.dp
                            )
                            .clickable(onClick = onBack)
                            .testTag("lab_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Liquid Physics Lab", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text("60 FPS Fixed-Timestep Sensor Fusion", color = palette.textSecondary, fontSize = 11.sp)
                    }
                }

                LiquidLabTiltBadge(physicsState = physicsState)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                // Interactive Fluid Tank
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.22f)
                        .heightIn(min = 220.dp, max = 330.dp)
                        .appleGlassSurface(
                            cornerRadius = GlassTokens.RadiusHero,
                            isDark = true,
                            accentTint = currentTint.glowColor,
                            surfaceAlpha = 0.70f,
                            elevation = 10.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .fillMaxHeight(0.86f),
                        customization = currentCustomization
                    ) {
                        LiquidPhysicsCanvas(
                            customization = currentCustomization,
                            stateHolder = liquidViewModel.stateHolder,
                            physicsState = remember { LiquidPhysicsState() },
                            fillLevel = fillLevel,
                            enableTouchPhysics = true,
                            preferSimulatorWhenManual = true,
                            onSplash = { mag, nx -> liquidViewModel.injectSplash(mag, nx) },
                            onDragDelta = { delta, velX, nx -> liquidViewModel.injectDragDelta(delta, velX, nx) }
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(vessels[selectedVesselIndex].first, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Icon(Icons.Default.WaterDrop, contentDescription = null, tint = currentTint.glowColor, modifier = Modifier.size(18.dp))
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "${(fillLevel * 100).roundToInt()}%",
                                    color = Color.White,
                                    style = LocalTextStyle.current.tabular(),
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (useSensor) "ROTATION VECTOR + GYRO ACTIVE" else "MANUAL TEST MODE",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                val livePhysics = physicsState.value
                                Text(
                                    "Wave: ±${livePhysics.waveSloshAmplitude.roundToInt()}px • ${viscosity.label}",
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = LocalTextStyle.current.tabular(),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = if (livePhysics.isUpsideDown) "Gravity: INVERTED" else "Gravity: NORMAL",
                                    color = if (livePhysics.isUpsideDown) palette.textSecondary else currentTint.glowColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Fluid Controls
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassActionChip("Splash Wave", accent = currentTint.glowColor, onClick = {
                        HapticHelper.splash(context)
                        liquidViewModel.injectSplash(18f, 0.5f)
                    })
                    GlassActionChip("Invert 180°", accent = palette.secondaryAccent, onClick = {
                        HapticHelper.splash(context)
                        liquidViewModel.setSensorPhysicsEnabled(false)
                        liquidViewModel.setManualTilt(if (kotlin.math.abs(manualTilt) > 90f) 0f else 180f)
                    })
                    GlassActionChip("Tilt -35°", accent = palette.primaryAccent, onClick = {
                        HapticHelper.click(context)
                        liquidViewModel.setSensorPhysicsEnabled(false)
                        liquidViewModel.setManualTilt(-35f)
                    })
                    GlassActionChip("Tilt +35°", accent = palette.primaryAccent, onClick = {
                        HapticHelper.click(context)
                        liquidViewModel.setSensorPhysicsEnabled(false)
                        liquidViewModel.setManualTilt(35f)
                    })
                    GlassActionChip("Reset Equilibrium", accent = palette.textSecondary, onClick = {
                        HapticHelper.click(context)
                        liquidViewModel.resetEquilibrium()
                        fillLevel = 0.62f
                    })
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Fluid Viscosity Selector
                Text("FLUID VISCOSITY", color = palette.textSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FluidViscosity.entries.forEach { v ->
                        GlassActionChip(
                            label = v.label,
                            accent = currentTint.glowColor,
                            selected = viscosity == v,
                            onClick = {
                                liquidViewModel.setViscosity(v)
                                HapticHelper.click(context)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Theme Presets Row
                Text("THEME PRESET", color = palette.textSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeManager.presets.forEach { preset ->
                        GlassActionChip(
                            label = preset.name,
                            accent = preset.specularRimColor,
                            selected = currentPreset.id == preset.id,
                            onClick = {
                                HapticHelper.click(context)
                                ThemeManager.setPreset(preset.id)
                                selectedTintIndex = preset.tintIndex
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Vessel & Palette Selectors
                Text("VESSEL SHAPE", color = palette.textSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    vessels.forEachIndexed { idx, (title, _) ->
                        GlassActionChip(
                            label = title,
                            accent = currentTint.glowColor,
                            selected = selectedVesselIndex == idx,
                            onClick = { selectedVesselIndex = idx; HapticHelper.click(context) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassTintPalettes.tints.forEachIndexed { idx, tint ->
                        val sel = selectedTintIndex == idx
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(tint.liquidColor)
                                .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.28f), CircleShape)
                                .clickable { selectedTintIndex = idx; HapticHelper.click(context) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (sel) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Sensor vs Manual Card
                AppleGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = GlassTokens.RadiusCard,
                    accentTint = palette.secondaryAccent,
                    elevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Sensors, contentDescription = null, tint = palette.secondaryAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Hardware Sensor Fusion", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("Rotation Vector + Gyro + Linear Accel", color = palette.textSecondary, fontSize = 11.sp)
                                }
                            }
                            Switch(
                                checked = useSensor,
                                onCheckedChange = {
                                    liquidViewModel.setSensorPhysicsEnabled(it)
                                    HapticHelper.click(context)
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = palette.secondaryAccent, checkedTrackColor = palette.primaryAccent.copy(alpha = 0.5f))
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Fluid Fill Level", color = palette.textPrimary.copy(alpha = 0.85f), fontSize = 12.sp)
                            Text("${(fillLevel * 100).roundToInt()}%", color = currentTint.glowColor, style = LocalTextStyle.current.tabular(), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = fillLevel,
                            onValueChange = { fillLevel = it },
                            valueRange = 0.10f..0.92f,
                            colors = SliderDefaults.colors(thumbColor = currentTint.glowColor, activeTrackColor = currentTint.primaryColor)
                        )

                        AnimatedVisibility(visible = !useSensor) {
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Manual Gravity Angle (-180° to +180°)", color = palette.textPrimary.copy(alpha = 0.85f), fontSize = 12.sp)
                                    Text("${manualTilt.roundToInt()}°", color = currentTint.glowColor, style = LocalTextStyle.current.tabular(), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = manualTilt,
                                    onValueChange = { liquidViewModel.setManualTilt(it) },
                                    valueRange = -180f..180f,
                                    colors = SliderDefaults.colors(thumbColor = currentTint.glowColor, activeTrackColor = currentTint.primaryColor)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun LiquidLabTiltBadge(physicsState: androidx.compose.runtime.State<LiquidPhysicsState>) {
    val palette = rememberGlassUiPalette()
    val live = physicsState.value
    val tiltBadgeColor = if (live.isUpsideDown) palette.secondaryAccent else palette.primaryAccent
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(GlassTokens.RadiusPill))
            .background(tiltBadgeColor.copy(alpha = 0.16f))
            .border(GlassTokens.Hairline, tiltBadgeColor.copy(alpha = 0.42f), RoundedCornerShape(GlassTokens.RadiusPill))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = if (live.isUpsideDown) "INVERTED 180°" else "${live.tiltAngleDeg.roundToInt()}° TILT",
            color = tiltBadgeColor,
            style = LocalTextStyle.current.tabular(),
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}
