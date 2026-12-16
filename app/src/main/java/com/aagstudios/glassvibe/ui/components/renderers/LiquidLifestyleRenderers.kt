package com.aagstudios.glassvibe.ui.components.renderers

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import com.aagstudios.glassvibe.ui.theme.icons.Apps
import com.aagstudios.glassvibe.ui.theme.icons.CurrencyBitcoin
import com.aagstudios.glassvibe.ui.theme.icons.FormatQuote
import com.aagstudios.glassvibe.ui.theme.icons.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import com.aagstudios.glassvibe.ui.theme.icons.Remove
import com.aagstudios.glassvibe.ui.theme.icons.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun RenderLiquidShowcaseWidget(p: WidgetRenderParams) {
    val pal = p.palette
    val cust = p.customization
    val bat = p.sys.battery
    val st = p.sys.screenTime
    val prod = p.sys.productivity

    val (headline, subline) = when (p.widgetId) {
        "liquid_battery_cell" -> "${bat.levelPercent}%" to bat.chargeStatusText
        "liquid_screen_time_beaker" -> st.formattedTime to if (st.hasPermission) "Top: ${st.topAppName}" else "Usage Access optional"
        "liquid_hydro_flask" -> "${prod.waterMl}ml" to "Daily goal ${prod.waterGoalMl}ml"
        "liquid_mercury_level" -> "${p.physicsState.tiltAngleDeg.roundToInt()}°" to if (p.physicsState.isUpsideDown) "Inverted 180°" else "Spirit Level"
        "liquid_physics_telemetry" -> "${p.physicsState.tiltAngleDeg.roundToInt()}°" to "Wave ±${p.physicsState.waveSloshAmplitude.roundToInt()}px • ${cust.viscosity.label}"
        "liquid_hourglass" -> {
            val mins = prod.pomodoroSecondsLeft / 60
            "${mins}m" to "Focus Cycle"
        }
        else -> "${(cust.manualLiquidLevel * 100).roundToInt()}%" to "${cust.viscosity.label} • Tap to splash"
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (cust.showHeader) {
                Text(cust.viscosity.label.uppercase(Locale.getDefault()), color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            if (cust.showBadge) {
                GlassBadgePill(
                    text = if (p.physicsState.isUpsideDown) "180° INV" else "${p.physicsState.tiltAngleDeg.roundToInt()}°",
                    palette = pal
                )
            }
        }
        Column {
            Text(
                text = headline,
                color = pal.fg,
                fontFamily = pal.fontFamily,
                fontWeight = FontWeight.Black,
                fontSize = (32f * pal.scale).sp,
                style = TabularStyle
            )
            if (cust.showSubtitle) {
                Text(subline, color = pal.fgMuted, fontSize = (11f * pal.scale).sp, style = TabularStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun RenderLifestyleWidget(p: WidgetRenderParams) {
    val context = LocalContext.current
    val pal = p.palette
    val cust = p.customization
    val prod = p.sys.productivity
    val c = p.sys.crypto

    when (p.widgetId) {
        "life_photo_frame", "life_photo_spotlight" -> {
            val dataVer = prod.waterMl + prod.todos.size + prod.quickNote.hashCode()
            val photoBitmap = remember(dataVer) {
                val file = UserPreferencesRepository.getCustomPhotoFile(context)
                if (file != null && file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                } else null
            }
            Box(modifier = Modifier.fillMaxSize()) {
                if (photoBitmap != null) {
                    Image(
                        bitmap = photoBitmap,
                        contentDescription = "Selected Widget Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (p.widgetId == "life_photo_spotlight") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
                                .padding(12.dp)
                        ) {
                            Text(prod.countdown.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GlassStyledIcon(Icons.Default.PhotoCamera, null, pal, cust.iconStyle, 28.dp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Photo Frame", color = pal.fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Pick image in Studio", color = pal.fgMuted, fontSize = 10.5.sp)
                    }
                }
            }
        }

        "life_daily_quote", "life_motivation" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    GlassStyledIcon(Icons.Default.FormatQuote, null, pal, cust.iconStyle, 18.dp)
                    if (cust.showBadge) GlassBadgePill("DAILY", pal)
                }
                Text(
                    text = prod.dailyQuote,
                    color = pal.fg,
                    fontFamily = pal.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (13f * pal.scale).sp,
                    lineHeight = (18f * pal.scale).sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        "life_water_tracker" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    GlassStyledIcon(Icons.Default.WaterDrop, null, pal, cust.iconStyle, 18.dp)
                    GlassBadgePill("${prod.waterGoalMl}ml", pal)
                }
                Column {
                    Text("${prod.waterMl} ml", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (24f * pal.scale).sp, style = TabularStyle)
                    if (p.isInteractive) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(pal.surfacePill)
                                    .border(0.75.dp, pal.fg.copy(alpha = 0.16f), CircleShape)
                                    .clickable {
                                        HapticHelper.tick(context)
                                        UserPreferencesRepository.addWaterMl(context, -250)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Remove, "Remove 250ml", tint = pal.fg, modifier = Modifier.size(16.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(pal.accent.copy(alpha = 0.28f))
                                    .border(0.75.dp, pal.accent.copy(alpha = 0.55f), CircleShape)
                                    .clickable {
                                        HapticHelper.splash(context)
                                        UserPreferencesRepository.addWaterMl(context, 250)
                                        p.actions.onSplash(14f, 0.5f)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, "Add 250ml", tint = pal.fg, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        "life_step_counter", "life_fitness_rings" -> {
            val stepFrac = (prod.stepsToday.toFloat() / prod.stepsGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!prod.hasActivityPermission && p.isInteractive) {
                            Modifier.clickable { p.actions.onRequestActivityPermission() }
                        } else Modifier
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    GlassStyledIcon(Icons.AutoMirrored.Filled.DirectionsWalk, null, pal, cust.iconStyle, 18.dp)
                    GlassBadgePill(if (prod.hasActivityPermission) "SENSOR ON" else "ENABLE", pal)
                }
                Column {
                    Text(
                        text = if (prod.hasActivityPermission) "${prod.stepsToday}" else "Sensor Off",
                        color = pal.fg,
                        fontFamily = pal.fontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (24f * pal.scale).sp,
                        style = TabularStyle
                    )
                    Text(
                        text = if (prod.hasActivityPermission) "of ${prod.stepsGoal} steps today" else "Tap to allow Activity access",
                        color = pal.fgMuted,
                        fontSize = 10.5.sp,
                        style = TabularStyle
                    )
                }
                GlassProgressBar(stepFrac, pal)
            }
        }

        "life_crypto_btc" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("BTC / USD", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (c.btcUsd > 0) "$${String.format(Locale.US, "%,.0f", c.btcUsd)}" else "Loading...",
                        color = pal.fg,
                        fontFamily = pal.fontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (20f * pal.scale).sp,
                        style = TabularStyle
                    )
                }
                val changeCol = if (c.btcChange24h >= 0) Color(0xFF34D399) else Color(0xFFFB7185)
                Text(
                    text = String.format(Locale.US, "%+.2f%%", c.btcChange24h),
                    color = changeCol,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    style = TabularStyle
                )
            }
        }

        "life_crypto_multi" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassStyledIcon(Icons.Default.CurrencyBitcoin, null, pal, cust.iconStyle, 16.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("MARKET TRACKER", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    if (p.isInteractive) {
                        Icon(Icons.Default.Refresh, null, tint = pal.accent, modifier = Modifier.size(16.dp).clickable { p.actions.onRefreshNetwork() })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CryptoMiniTile("BTC", c.btcUsd, c.btcChange24h, pal, Modifier.weight(1f))
                    CryptoMiniTile("ETH", c.ethUsd, c.ethChange24h, pal, Modifier.weight(1f))
                    CryptoMiniTile("SOL", c.solUsd, c.solChange24h, pal, Modifier.weight(1f))
                }
            }
        }

        "life_app_launcher", "life_quick_shortcuts" -> {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("QUICK LAUNCHER", color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    GlassStyledIcon(Icons.Default.Apps, null, pal, cust.iconStyle, 15.dp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val shortcuts = prod.shortcuts.ifEmpty {
                        listOf(
                            com.aagstudios.glassvibe.model.InstalledAppShortcut("com.android.settings", "Settings"),
                            com.aagstudios.glassvibe.model.InstalledAppShortcut("com.android.deskclock", "Clock"),
                            com.aagstudios.glassvibe.model.InstalledAppShortcut("com.android.calculator2", "Calc")
                        )
                    }
                    shortcuts.take(3).forEach { app ->
                        val tileShape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(tileShape)
                                .background(pal.surfacePill)
                                .border(0.75.dp, pal.fg.copy(alpha = 0.14f), tileShape)
                                .then(
                                    if (p.isInteractive) Modifier.clickable {
                                        HapticHelper.click(context)
                                        RealSystemDataProvider.launchAppPackage(context, app.packageName)
                                    } else Modifier
                                )
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(app.label, color = pal.fg, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        "life_dynamic_bar" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(pal.accent))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            p.sys.battery.isCharging -> "Charging ${p.sys.battery.levelPercent}% • ${p.sys.battery.powerSource}"
                            p.sys.media.isMusicActive -> "Audio Playing • ${p.sys.media.outputDeviceName}"
                            prod.pomodoroRunning -> "Focus ${prod.pomodoroSecondsLeft / 60}m left"
                            else -> "${p.sys.clock.localTime} • ${p.sys.weather.tempCelsius.roundToInt()}° ${p.sys.weather.cityName}"
                        },
                        color = pal.fg,
                        fontFamily = pal.fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (12.5f * pal.scale).sp,
                        style = TabularStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassBadgePill("${p.sys.battery.levelPercent}%", pal)
            }
        }

        "life_breathing_calm" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("CALM BREATH", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(pal.accent.copy(alpha = 0.25f))
                        .border(1.5.dp, pal.accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("4•4•4", color = pal.fg, fontWeight = FontWeight.Black, fontSize = 13.sp, style = TabularStyle)
                }
                Text("Inhale • Hold • Exhale", color = pal.fgMuted, fontSize = 10.sp)
            }
        }

        "life_personal_info" -> {
            val card = prod.personalCard
            val initials = card.displayName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "GV" }
            Row(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(pal.primary.copy(alpha = 0.7f), pal.accent.copy(alpha = 0.7f))))
                            .border(1.dp, pal.fg.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initials, color = Color.White, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(card.displayName, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (16f * pal.scale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(card.roleTitle, color = pal.fgMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (cust.showBadge) GlassBadgePill(card.statusBadge, pal)
            }
        }

        "life_daily_progress" -> {
            val todoFrac = if (prod.todos.isNotEmpty()) prod.todos.count { it.isDone }.toFloat() / prod.todos.size else 0f
            val habitFrac = if (prod.habits.isNotEmpty()) prod.habits.count { it.completedToday }.toFloat() / prod.habits.size else 0f
            val waterFrac = (prod.waterMl.toFloat() / prod.waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
            val totalPct = (((todoFrac + habitFrac + waterFrac) / 3f) * 100f).roundToInt().coerceIn(0, 100)
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("PROGRESS", color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    GlassBadgePill("$totalPct%", pal)
                }
                Text("$totalPct%", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (30f * pal.scale).sp, style = TabularStyle)
                GlassProgressBar(totalPct / 100f, pal, height = 6.dp)
                Text("Tasks • Habits • Water", color = pal.fgMuted, fontSize = 9.5.sp, maxLines = 1)
            }
        }

        else -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text(p.sys.clock.localDate, color = pal.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, style = TabularStyle)
                Text("${p.sys.weather.tempCelsius.roundToInt()}° in ${p.sys.weather.cityName}", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (20f * pal.scale).sp, style = TabularStyle)
                Text("Battery ${p.sys.battery.levelPercent}% • ${p.sys.battery.chargeStatusText}", color = pal.fgMuted, fontSize = 11.sp, style = TabularStyle)
            }
        }
    }
}

@Composable
private fun CryptoMiniTile(symbol: String, price: Double, change: Double, pal: RendererPalette, modifier: Modifier) {
    val tileShape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(tileShape)
            .background(pal.surfacePill)
            .border(0.75.dp, pal.fg.copy(alpha = 0.14f), tileShape)
            .padding(8.dp)
    ) {
        Text(symbol, color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        Text(
            text = if (price >= 1000) "$${String.format(Locale.US, "%,.0f", price)}" else "$${String.format(Locale.US, "%.1f", price)}",
            color = pal.fg,
            fontFamily = pal.fontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            style = TabularStyle,
            maxLines = 1
        )
        Text(
            text = String.format(Locale.US, "%+.1f%%", change),
            color = if (change >= 0) Color(0xFF34D399) else Color(0xFFFB7185),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            style = TabularStyle
        )
    }
}
