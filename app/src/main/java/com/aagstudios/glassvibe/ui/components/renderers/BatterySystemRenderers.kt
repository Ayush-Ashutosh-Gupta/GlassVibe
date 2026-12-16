package com.aagstudios.glassvibe.ui.components.renderers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.BatteryChargingFull
import com.aagstudios.glassvibe.ui.theme.icons.BatteryStd
import com.aagstudios.glassvibe.ui.theme.icons.Memory
import com.aagstudios.glassvibe.ui.theme.icons.PhoneAndroid
import com.aagstudios.glassvibe.ui.theme.icons.SignalCellularAlt
import com.aagstudios.glassvibe.ui.theme.icons.Storage
import com.aagstudios.glassvibe.ui.theme.icons.Wifi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun RenderBatteryWidget(p: WidgetRenderParams) {
    val bat = p.sys.battery
    val pal = p.palette
    val cust = p.customization

    when (p.widgetId) {
        "battery_circular" -> {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(98.dp)) {
                    val stroke = Stroke(width = 12f, cap = StrokeCap.Round)
                    drawArc(pal.surfacePill, 0f, 360f, false, style = stroke)
                    drawArc(pal.accent, -90f, 3.6f * bat.levelPercent, false, style = stroke)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${bat.levelPercent}%", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (20f * pal.scale).sp, style = TabularStyle)
                    if (cust.showSubtitle) {
                        Text(bat.powerSource, color = pal.accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        "battery_minimal" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${bat.levelPercent}%", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (24f * pal.scale).sp, style = TabularStyle)
                    GlassProgressBar(bat.levelPercent / 100f, pal, height = 5.dp)
                }
                Spacer(modifier = Modifier.width(10.dp))
                GlassStyledIcon(
                    if (bat.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                    null, pal, cust.iconStyle, 22.dp
                )
            }
        }

        "battery_health" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("BATTERY HEALTH", color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    GlassBadgePill(bat.health, pal)
                }
                Column {
                    Text("${String.format(Locale.US, "%.1f", bat.temperatureC)}°C", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (26f * pal.scale).sp, style = TabularStyle)
                    Text("${bat.voltageMv} mV • ${bat.technology}", color = pal.accent, fontFamily = pal.fontFamily, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, style = TabularStyle)
                }
                Text(bat.chargeStatusText, color = pal.fgMuted, fontSize = 10.sp, maxLines = 1)
            }
        }

        "battery_stats" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${bat.levelPercent}%", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (28f * pal.scale).sp, style = TabularStyle)
                    GlassBadgePill(bat.chargeStatusText, pal)
                }
                GlassProgressBar(bat.levelPercent / 100f, pal, height = 8.dp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${String.format(Locale.US, "%.1f", bat.temperatureC)}°C", color = pal.fgMuted, fontSize = 11.sp, style = TabularStyle)
                    Text("${bat.voltageMv} mV", color = pal.fgMuted, fontSize = 11.sp, style = TabularStyle)
                    Text(bat.currentMa?.let { "${it} mA" } ?: bat.health, color = pal.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, style = TabularStyle)
                }
            }
        }

        else -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (cust.showHeader) Text("POWER CELL", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (cust.showBadge) GlassBadgePill(if (bat.isCharging) "CHARGING" else "ACTIVE", pal)
                }
                Column {
                    Text("${bat.levelPercent}%", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (32f * pal.scale).sp, style = TabularStyle)
                    Text(bat.chargeStatusText, color = pal.fgMuted, fontSize = 11.sp, maxLines = 1)
                }
                if (cust.showSecondaryMetric) {
                    Text("${String.format(Locale.US, "%.1f", bat.temperatureC)}°C • ${bat.voltageMv}mV", color = pal.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, style = TabularStyle)
                }
            }
        }
    }
}

@Composable
fun RenderSystemWidget(p: WidgetRenderParams) {
    val hw = p.sys.systemHardware
    val pal = p.palette
    val cust = p.customization

    when (p.widgetId) {
        "sys_ram" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("RAM", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassStyledIcon(Icons.Default.Memory, null, pal, cust.iconStyle, 16.dp)
                }
                Column {
                    Text("${hw.ramPercent}%", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (28f * pal.scale).sp, style = TabularStyle)
                    Text("${hw.ramUsedGb} / ${hw.ramTotalGb} GB", color = pal.accent, fontFamily = pal.fontFamily, fontSize = 11.sp, style = TabularStyle)
                }
                GlassProgressBar(hw.ramPercent / 100f, pal)
            }
        }

        "sys_storage" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("STORAGE", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassStyledIcon(Icons.Default.Storage, null, pal, cust.iconStyle, 16.dp)
                }
                Column {
                    Text("${hw.storagePercent}%", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (28f * pal.scale).sp, style = TabularStyle)
                    Text("${hw.storageUsedGb} / ${hw.storageTotalGb} GB", color = pal.accent, fontFamily = pal.fontFamily, fontSize = 11.sp, style = TabularStyle)
                }
                GlassProgressBar(hw.storagePercent / 100f, pal)
            }
        }

        "sys_cpu" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CPU SPEC", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassBadgePill(hw.primaryAbi.uppercase(Locale.getDefault()), pal)
                }
                Column {
                    Text("${hw.cpuCores}", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (32f * pal.scale).sp, style = TabularStyle)
                    Text("Active CPU Cores", color = pal.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Text("Up: ${hw.uptimeFormatted}", color = pal.fgMuted, fontSize = 10.sp, style = TabularStyle)
            }
        }

        "sys_network", "sys_wifi", "sys_mobile_data" -> {
            val icon = if (p.widgetId == "sys_mobile_data") Icons.Default.SignalCellularAlt else Icons.Default.Wifi
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(hw.transportKind.uppercase(Locale.getDefault()), color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassStyledIcon(icon, null, pal, cust.iconStyle, 18.dp)
                }
                Column {
                    Text(
                        text = if (hw.linkDownKbps > 0) "${hw.linkDownKbps / 1000} Mbps" else hw.transportKind,
                        color = pal.fg,
                        fontFamily = pal.fontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (20f * pal.scale).sp,
                        style = TabularStyle
                    )
                    Text(hw.networkType, color = pal.accent, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        "sys_device_info" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(hw.deviceModel, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (15f * pal.scale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(hw.androidVersion, color = pal.accent, fontSize = 11.sp)
                    }
                    GlassStyledIcon(Icons.Default.PhoneAndroid, null, pal, cust.iconStyle, 22.dp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SysMetricBox("CORES", "${hw.cpuCores}", pal)
                    SysMetricBox("RAM", "${hw.ramPercent}%", pal)
                    SysMetricBox("UPTIME", hw.uptimeFormatted, pal)
                }
            }
        }

        else -> {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("SYSTEM MONITOR", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(hw.deviceModel, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (16f * pal.scale).sp, maxLines = 1)
                    }
                    GlassBadgePill(hw.transportKind, pal)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("RAM ${hw.ramUsedGb} / ${hw.ramTotalGb} GB (${hw.ramPercent}%)", color = pal.fg, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, style = TabularStyle)
                    GlassProgressBar(hw.ramPercent / 100f, pal, height = 7.dp)
                    Text("Storage ${hw.storageUsedGb} / ${hw.storageTotalGb} GB (${hw.storagePercent}%)", color = pal.fg, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, style = TabularStyle)
                    GlassProgressBar(hw.storagePercent / 100f, pal, height = 7.dp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SysMetricBox("CPU", "${hw.cpuCores} Cores", pal)
                    SysMetricBox("THERMAL", "${String.format(Locale.US, "%.1f", p.sys.battery.temperatureC)}°C", pal)
                    SysMetricBox("UPTIME", hw.uptimeFormatted, pal)
                }
            }
        }
    }
}

@Composable
private fun SysMetricBox(label: String, value: String, pal: RendererPalette) {
    val boxShape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .clip(boxShape)
            .background(pal.surfacePill)
            .border(0.75.dp, pal.fg.copy(alpha = 0.14f), boxShape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, color = pal.fgMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (12f * pal.scale).sp, style = TabularStyle)
    }
}
