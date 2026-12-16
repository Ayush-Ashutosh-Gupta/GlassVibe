package com.aagstudios.glassvibe.ui.components.renderers

import androidx.compose.foundation.Canvas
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
import com.aagstudios.glassvibe.ui.theme.icons.AccessTime
import com.aagstudios.glassvibe.ui.theme.icons.Air
import com.aagstudios.glassvibe.ui.theme.icons.CalendarToday
import com.aagstudios.glassvibe.ui.theme.icons.Public
import androidx.compose.material.icons.filled.Refresh
import com.aagstudios.glassvibe.ui.theme.icons.WbSunny
import com.aagstudios.glassvibe.ui.theme.icons.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RenderClockWidget(p: WidgetRenderParams) {
    val c = p.sys.clock
    val pal = p.palette
    val cust = p.customization
    val parts = c.localTime.split(":")
    val hourStr = parts.getOrElse(0) { "12" }
    val minStr = parts.getOrElse(1) { "00" }

    when (p.widgetId) {
        "clock_minimal_digital" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = c.localTime,
                            color = pal.fg,
                            fontFamily = pal.fontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = (28f * pal.scale).sp,
                            style = TabularStyle
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = c.amPm,
                            color = pal.accent,
                            fontFamily = pal.fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (11f * pal.scale).sp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    if (cust.showSubtitle) {
                        Text(c.localDate, color = pal.fgMuted, fontFamily = pal.fontFamily, fontSize = (10.5f * pal.scale).sp, style = TabularStyle)
                    }
                }
                GlassStyledIcon(Icons.Default.AccessTime, null, pal, cust.iconStyle)
            }
        }

        "clock_large_typo" -> {
            Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Column(modifier = Modifier.align(Alignment.CenterStart)) {
                    Text(
                        text = hourStr,
                        color = pal.fg,
                        fontFamily = pal.fontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (42f * pal.scale).sp,
                        lineHeight = (40f * pal.scale).sp,
                        style = TabularStyle
                    )
                    Text(
                        text = minStr,
                        color = pal.accent,
                        fontFamily = pal.fontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (42f * pal.scale).sp,
                        lineHeight = (40f * pal.scale).sp,
                        style = TabularStyle,
                        modifier = Modifier.padding(start = 18.dp)
                    )
                }
                if (cust.showSubtitle) {
                    Text(
                        text = c.localDate,
                        color = pal.fgMuted,
                        fontFamily = pal.fontFamily,
                        fontSize = (10f * pal.scale).sp,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }
            }
        }

        "clock_analog_glass" -> {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize(0.86f)) {
                    val r = size.minDimension / 2f
                    val ctr = center
                    drawCircle(color = pal.fg.copy(alpha = 0.25f), radius = r, style = Stroke(width = 2.5f))
                    for (i in 0 until 12) {
                        val a = Math.toRadians((i * 30).toDouble())
                        val inner = if (i % 3 == 0) r * 0.78f else r * 0.87f
                        drawLine(
                            color = if (i % 3 == 0) pal.accent else pal.fgMuted,
                            start = Offset(ctr.x + sin(a).toFloat() * inner, ctr.y - cos(a).toFloat() * inner),
                            end = Offset(ctr.x + sin(a).toFloat() * r * 0.94f, ctr.y - cos(a).toFloat() * r * 0.94f),
                            strokeWidth = if (i % 3 == 0) 3.2f else 1.8f,
                            cap = StrokeCap.Round
                        )
                    }
                    val hr = Math.toRadians(c.hourAngle.toDouble())
                    val mr = Math.toRadians(c.minuteAngle.toDouble())
                    val sr = Math.toRadians(c.secondAngle.toDouble())
                    drawLine(pal.fg, ctr, Offset(ctr.x + sin(hr).toFloat() * r * 0.50f, ctr.y - cos(hr).toFloat() * r * 0.50f), 5.5f, StrokeCap.Round)
                    drawLine(pal.fg, ctr, Offset(ctr.x + sin(mr).toFloat() * r * 0.74f, ctr.y - cos(mr).toFloat() * r * 0.74f), 3.6f, StrokeCap.Round)
                    drawLine(pal.accent, ctr, Offset(ctr.x + sin(sr).toFloat() * r * 0.82f, ctr.y - cos(sr).toFloat() * r * 0.82f), 2f, StrokeCap.Round)
                    drawCircle(pal.accent, radius = 4.5f, center = ctr)
                }
            }
        }

        "clock_liquid" -> {
            val align = cust.contentAlignment.toHorizontalAlignment()
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = align
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (cust.showHeader) Text("LIQUID TIME", color = pal.fgMuted, fontFamily = pal.fontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (cust.showBadge) GlassBadgePill("${c.localSeconds}s", pal)
                }
                Text(c.localTime, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (36f * pal.scale).sp, style = TabularStyle)
                if (cust.showSubtitle) Text(c.localDate, color = pal.fgMuted, fontFamily = pal.fontFamily, fontSize = (11f * pal.scale).sp, style = TabularStyle)
            }
        }

        "clock_editorial" -> {
            val align = cust.contentAlignment.toHorizontalAlignment()
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = align
            ) {
                if (cust.showHeader) {
                    Text(
                        text = p.sys.calendar.dayOfWeek.uppercase(),
                        color = pal.accent,
                        fontFamily = pal.fontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }
                Text(
                    text = "${c.localTime} ${c.amPm}".trim(),
                    color = pal.fg,
                    fontFamily = pal.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (34f * pal.scale).sp,
                    style = TabularStyle
                )
                if (cust.showSubtitle) {
                    Text(
                        text = "${p.sys.calendar.monthTitle} ${p.sys.calendar.dayOfMonth}",
                        color = pal.fgMuted,
                        fontFamily = pal.fontFamily,
                        fontSize = (12f * pal.scale).sp,
                        style = TabularStyle
                    )
                }
            }
        }

        "clock_minimal_calendar" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = cust.contentAlignment.toHorizontalAlignment()) {
                    Text(c.localTime, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (24f * pal.scale).sp, style = TabularStyle)
                    if (cust.showSubtitle) {
                        Text(p.sys.calendar.dayOfWeek, color = pal.fgMuted, fontSize = 10.5.sp)
                    }
                }
                GlassBadgePill("${p.sys.calendar.dayOfMonth}", pal)
            }
        }

        "clock_world" -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassStyledIcon(Icons.Default.Public, null, pal, cust.iconStyle, 16.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WORLD CLOCK", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(c.localTime, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (20f * pal.scale).sp, style = TabularStyle)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    WorldCityChip("NYC", c.newYorkTime, pal)
                    WorldCityChip("LON", c.londonTime, pal)
                    WorldCityChip("TYO", c.tokyoTime, pal)
                }
            }
        }

        "clock_multi_tz" -> {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(c.localTime, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (34f * pal.scale).sp, style = TabularStyle)
                    Text("LOCAL • ${c.localDate}", color = pal.accent, fontFamily = pal.fontFamily, fontSize = (11f * pal.scale).sp, fontWeight = FontWeight.Bold, style = TabularStyle)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorldCityCard("New York", "EST", c.newYorkTime, pal, Modifier.weight(1f))
                        WorldCityCard("London", "GMT", c.londonTime, pal, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorldCityCard("Tokyo", "JST", c.tokyoTime, pal, Modifier.weight(1f))
                        WorldCityCard("San Francisco", "PST", c.sfTime, pal, Modifier.weight(1f))
                    }
                }
            }
        }

        "clock_flip" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    FlipTile(hourStr, pal, Modifier.weight(1f))
                    Text(":", color = pal.accent, fontWeight = FontWeight.Black, fontSize = 26.sp)
                    FlipTile(minStr, pal, Modifier.weight(1f))
                }
                if (cust.showSubtitle) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(c.localDate, color = pal.fgMuted, fontFamily = pal.fontFamily, fontSize = (10.5f * pal.scale).sp)
                        Text(c.amPm, color = pal.accent, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                    }
                }
            }
        }

        "clock_neon" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("NEON CHRONO", color = pal.accent, fontFamily = pal.fontFamily, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                    if (cust.showBadge) GlassBadgePill("${c.localSeconds} SEC", pal)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(c.localTime, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (34f * pal.scale).sp, style = TabularStyle)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(c.localSeconds, color = pal.accent, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (16f * pal.scale).sp, style = TabularStyle, modifier = Modifier.padding(bottom = 5.dp))
                }
                Text(c.localDate, color = pal.fgMuted, fontFamily = pal.fontFamily, fontSize = (11f * pal.scale).sp, style = TabularStyle)
            }
        }

        "clock_date_time" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(c.localTime, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (24f * pal.scale).sp, style = TabularStyle)
                    Text(c.localDate, color = pal.fgMuted, fontFamily = pal.fontFamily, fontSize = (10.5f * pal.scale).sp, style = TabularStyle)
                }
                if (cust.showSecondaryMetric) {
                    GlassBadgePill("BAT ${p.sys.battery.levelPercent}%", pal)
                }
            }
        }

        else -> {
            val cd = p.sys.productivity.countdown
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    GlassStyledIcon(Icons.Default.CalendarToday, null, pal, cust.iconStyle, 16.dp)
                    if (cust.showBadge) GlassBadgePill("TARGET", pal)
                }
                Column {
                    Text("${cd.daysRemaining()}d", color = pal.accent, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (32f * pal.scale).sp, style = TabularStyle)
                    Text(cd.label, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (12f * pal.scale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun RenderWeatherWidget(p: WidgetRenderParams) {
    val wx = p.sys.weather
    val pal = p.palette
    val cust = p.customization

    when (p.widgetId) {
        "weather_minimal" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("${wx.tempCelsius.roundToInt()}°", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (26f * pal.scale).sp, style = TabularStyle)
                    Text(wx.cityName, color = pal.fgMuted, fontFamily = pal.fontFamily, fontSize = (10.5f * pal.scale).sp, maxLines = 1)
                }
                Column(horizontalAlignment = Alignment.End) {
                    GlassStyledIcon(Icons.Default.WbSunny, null, pal, cust.iconStyle, 18.dp)
                    Text(wx.conditionText, color = pal.accent, fontSize = (10f * pal.scale).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        "weather_temp_card" -> {
            Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                if (cust.showHeader) {
                    Text(wx.cityName, color = pal.fgMuted, fontFamily = pal.fontFamily, fontSize = (11f * pal.scale).sp, modifier = Modifier.align(Alignment.TopStart))
                }
                Text(
                    text = "${wx.tempCelsius.roundToInt()}°",
                    color = pal.fg,
                    fontFamily = pal.fontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = (46f * pal.scale).sp,
                    style = TabularStyle,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                Column(modifier = Modifier.align(Alignment.BottomStart)) {
                    Text(wx.conditionText, color = pal.accent, fontWeight = FontWeight.Bold, fontSize = (12f * pal.scale).sp)
                    if (cust.showSecondaryMetric) {
                        Text("Feels ${wx.feelsLikeCelsius.roundToInt()}° • H:${wx.highTemp.roundToInt()}° L:${wx.lowTemp.roundToInt()}°", color = pal.fgMuted, fontSize = 10.sp, style = TabularStyle)
                    }
                }
            }
        }

        "weather_hourly" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${wx.cityName} • ${wx.tempCelsius.roundToInt()}°", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (13f * pal.scale).sp, style = TabularStyle)
                    Text(wx.conditionText, color = pal.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    wx.hourly.take(5).forEach { slot ->
                        val slotShape = RoundedCornerShape(12.dp)
                        Column(
                            modifier = Modifier
                                .clip(slotShape)
                                .background(pal.surfacePill)
                                .border(0.75.dp, pal.fg.copy(alpha = 0.14f), slotShape)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(slot.hourLabel, color = pal.fgMuted, fontSize = 9.5.sp, style = TabularStyle)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("${slot.tempCelsius.roundToInt()}°", color = pal.fg, fontWeight = FontWeight.Bold, fontSize = 12.sp, style = TabularStyle)
                        }
                    }
                }
            }
        }

        "weather_weekly" -> {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(wx.cityName, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (16f * pal.scale).sp)
                        Text("${wx.tempCelsius.roundToInt()}°C • ${wx.conditionText}", color = pal.accent, fontSize = 12.sp, style = TabularStyle)
                    }
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Refresh Weather",
                        tint = pal.accent,
                        modifier = Modifier.size(20.dp).clickable { p.actions.onRefreshNetwork() }
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    wx.daily.take(5).forEach { d ->
                        val rowShape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(pal.surfacePill)
                                .border(0.75.dp, pal.fg.copy(alpha = 0.12f), rowShape)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(d.dayLabel, color = pal.fg, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(42.dp))
                            Text(d.condition, color = pal.fgMuted, fontSize = 11.sp, modifier = Modifier.weight(1f), maxLines = 1)
                            Text("${d.minTemp.roundToInt()}° / ${d.maxTemp.roundToInt()}°", color = pal.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp, style = TabularStyle)
                        }
                    }
                }
            }
        }

        "weather_sun_cycle" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("SOLAR CYCLE • ${wx.cityName}", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassStyledIcon(Icons.Default.WbTwilight, null, pal, cust.iconStyle, 18.dp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("SUNRISE", color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        Text(wx.sunriseTime, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (20f * pal.scale).sp, style = TabularStyle)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("SUNSET", color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        Text(wx.sunsetTime, color = pal.accent, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (20f * pal.scale).sp, style = TabularStyle)
                    }
                }
                GlassProgressBar(fraction = 0.62f, palette = pal, height = 5.dp)
            }
        }

        "weather_uv_aqi" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("AIR & UV", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassStyledIcon(Icons.Default.Air, null, pal, cust.iconStyle, 16.dp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("UV", color = pal.fgMuted, fontSize = 10.sp)
                        Text("${(wx.uvIndex ?: 0f).roundToInt()}", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (26f * pal.scale).sp, style = TabularStyle)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("AQI", color = pal.fgMuted, fontSize = 10.sp)
                        Text("${wx.aqiUs ?: "--"}", color = pal.accent, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (26f * pal.scale).sp, style = TabularStyle)
                    }
                }
                GlassBadgePill("${wx.aqiCategory} • ${wx.cityName}", pal)
            }
        }

        "weather_uv_index" -> {
            val uv = (wx.uvIndex ?: 0f).roundToInt()
            val level = when {
                uv <= 2 -> "Low Risk"
                uv <= 5 -> "Moderate"
                uv <= 7 -> "High UV"
                else -> "Very High"
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = cust.contentAlignment.toHorizontalAlignment()
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("UV INDEX", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassStyledIcon(Icons.Default.WbSunny, null, pal, cust.iconStyle, 16.dp)
                }
                Text("$uv", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (34f * pal.scale).sp, style = TabularStyle)
                GlassProgressBar(fraction = (uv / 11f).coerceIn(0.08f, 1f), palette = pal, height = 5.dp)
                Text("$level • ${wx.cityName}", color = pal.accent, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        "weather_air_quality" -> {
            val aqi = wx.aqiUs
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AIR QUALITY", color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    Text(if (aqi != null) "AQI $aqi" else "AQI --", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (20f * pal.scale).sp, style = TabularStyle)
                    Text(wx.aqiCategory, color = pal.accent, fontSize = 10.sp, maxLines = 1)
                }
                GlassStyledIcon(Icons.Default.Air, null, pal, cust.iconStyle, 20.dp)
            }
        }

        else -> { // weather_detailed, weather_animated_cond, weather_conditions
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column {
                        Text(wx.cityName, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (13f * pal.scale).sp)
                        Text(wx.conditionText, color = pal.accent, fontSize = (11f * pal.scale).sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (p.isInteractive) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = pal.accent,
                                modifier = Modifier.size(16.dp).clickable { p.actions.onRefreshNetwork() }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("${wx.tempCelsius.roundToInt()}°", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (28f * pal.scale).sp, style = TabularStyle)
                    }
                }
                if (cust.showSecondaryMetric) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Feels ${wx.feelsLikeCelsius.roundToInt()}°", color = pal.fgMuted, fontSize = 10.5.sp, style = TabularStyle)
                        Text("Hum ${wx.humidityPercent ?: "--"}%", color = pal.fgMuted, fontSize = 10.5.sp, style = TabularStyle)
                        Text(
                            if (p.widgetId == "weather_conditions") "Rain ${wx.precipitationProb ?: 0}%" else "Wind ${wx.windKmh.roundToInt()}km/h",
                            color = pal.fgMuted,
                            fontSize = 10.5.sp,
                            style = TabularStyle
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldCityChip(code: String, time: String, pal: RendererPalette) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .clip(shape)
            .background(pal.surfacePill)
            .border(0.75.dp, pal.fg.copy(alpha = 0.14f), shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(code, color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        Text(time, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (13f * pal.scale).sp, style = TabularStyle)
    }
}

@Composable
private fun WorldCityCard(city: String, tz: String, time: String, pal: RendererPalette, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(pal.surfacePill)
            .border(0.75.dp, pal.fg.copy(alpha = 0.14f), shape)
            .padding(10.dp)
    ) {
        Text("$city ($tz)", color = pal.fgMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(modifier = Modifier.height(4.dp))
        Text(time, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (20f * pal.scale).sp, style = TabularStyle)
    }
}

@Composable
private fun FlipTile(value: String, pal: RendererPalette, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(66.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(pal.surfacePill, pal.surfacePill.copy(alpha = 0.08f))))
            .border(0.85.dp, pal.accent.copy(alpha = 0.42f), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(value, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (32f * pal.scale).sp, style = TabularStyle)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.Black.copy(alpha = 0.35f))
                .align(Alignment.Center)
        )
    }
}
