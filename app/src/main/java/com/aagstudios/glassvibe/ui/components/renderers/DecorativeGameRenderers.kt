package com.aagstudios.glassvibe.ui.components.renderers

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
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
import com.aagstudios.glassvibe.ui.theme.icons.AutoAwesome
import com.aagstudios.glassvibe.ui.theme.icons.Palette
import com.aagstudios.glassvibe.ui.theme.icons.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import com.aagstudios.glassvibe.ui.theme.icons.SportsEsports
import com.aagstudios.glassvibe.ui.theme.icons.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.games.GameSection
import com.aagstudios.glassvibe.repository.GameProgressRepository
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.utils.HapticHelper
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RenderDecorativeWidget(p: WidgetRenderParams) {
    val context = LocalContext.current
    val pal = p.palette
    val cust = p.customization
    val c = p.sys.clock
    val cal = p.sys.calendar
    val align = cust.contentAlignment.toHorizontalAlignment()

    when (p.widgetId) {
        "deco_aurora_glass" -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val ribbon1 = Path().apply {
                        moveTo(0f, h * 0.65f)
                        cubicTo(w * 0.25f, h * 0.20f, w * 0.55f, h * 0.85f, w, h * 0.30f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    val ribbon2 = Path().apply {
                        moveTo(0f, h * 0.42f)
                        cubicTo(w * 0.35f, h * 0.78f, w * 0.70f, h * 0.12f, w, h * 0.52f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        ribbon1,
                        brush = Brush.horizontalGradient(
                            listOf(pal.primary.copy(alpha = 0.45f), pal.accent.copy(alpha = 0.55f))
                        )
                    )
                    drawPath(
                        ribbon2,
                        brush = Brush.horizontalGradient(
                            listOf(pal.accent.copy(alpha = 0.32f), Color(0xFFA0A0A0).copy(alpha = 0.42f))
                        )
                    )
                }
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = align
                ) {
                    if (cust.showHeader) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("AURORA GLASS", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            if (cust.showBadge) GlassBadgePill("PRISM", pal)
                        }
                    }
                    Column(horizontalAlignment = align) {
                        Text(
                            text = "Northern Light",
                            color = pal.fg,
                            fontFamily = pal.fontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = (20f * pal.scale).sp
                        )
                        if (cust.showSubtitle) {
                            Text(
                                text = "${c.localTime} • ${c.localDate}",
                                color = pal.fgMuted,
                                fontSize = (11f * pal.scale).sp,
                                style = TabularStyle
                            )
                        }
                    }
                }
            }
        }

        "deco_crystal_clock" -> {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize(0.88f)) {
                    val r = size.minDimension / 2f
                    val ctr = center
                    // Faceted octagon bezel
                    val poly = Path().apply {
                        for (i in 0 until 8) {
                            val a = Math.toRadians((i * 45 + 22.5))
                            val px = ctr.x + cos(a).toFloat() * r
                            val py = ctr.y + sin(a).toFloat() * r
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(poly, color = pal.accent.copy(alpha = 0.35f), style = Stroke(width = 3f))
                    drawCircle(color = pal.fg.copy(alpha = 0.14f), radius = r * 0.78f, center = ctr)
                    val hr = Math.toRadians(c.hourAngle.toDouble())
                    val mr = Math.toRadians(c.minuteAngle.toDouble())
                    drawLine(pal.fg, ctr, Offset(ctr.x + sin(hr).toFloat() * r * 0.45f, ctr.y - cos(hr).toFloat() * r * 0.45f), 5f, StrokeCap.Round)
                    drawLine(pal.accent, ctr, Offset(ctr.x + sin(mr).toFloat() * r * 0.68f, ctr.y - cos(mr).toFloat() * r * 0.68f), 3f, StrokeCap.Round)
                    drawCircle(pal.fg, radius = 4f, center = ctr)
                }
                if (cust.showSubtitle) {
                    Text(
                        text = c.localTime,
                        color = pal.fgMuted,
                        fontFamily = pal.fontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        style = TabularStyle,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        "deco_liquid_glass_card" -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = align
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    GlassStyledIcon(Icons.Default.WaterDrop, null, pal, cust.iconStyle, 16.dp)
                    if (cust.showBadge) GlassBadgePill("FLUID ART", pal)
                }
                Column(horizontalAlignment = align) {
                    Text(
                        text = "Liquid Form",
                        color = pal.fg,
                        fontFamily = pal.fontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (20f * pal.scale).sp
                    )
                    if (cust.showSubtitle) {
                        Text(
                            text = "${cust.viscosity.label} • ${p.physicsState.tiltAngleDeg.toInt()}°",
                            color = pal.fgMuted,
                            fontSize = 11.sp,
                            style = TabularStyle
                        )
                    }
                }
            }
        }

        "deco_gradient_typo" -> {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = align
            ) {
                if (cust.showHeader) {
                    Text("GLASSVIBE EDITION", color = pal.accent, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
                }
                Text(
                    text = "DREAM\nIN GLASS",
                    color = pal.fg,
                    fontFamily = pal.fontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = (25f * pal.scale).sp,
                    lineHeight = (27f * pal.scale).sp
                )
                if (cust.showSubtitle) {
                    Text("${cal.dayOfWeek} • ${c.localDate}", color = pal.fgMuted, fontSize = 11.sp)
                }
            }
        }

        "deco_minimal_quote" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = align) {
                    Text(
                        text = "Simplicity is pure clarity.",
                        color = pal.fg,
                        fontFamily = pal.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (14f * pal.scale).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (cust.showSubtitle) {
                        Text("Daily Aesthetic Plinth", color = pal.accent, fontSize = 10.sp)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassStyledIcon(Icons.Default.AutoAwesome, null, pal, cust.iconStyle, 18.dp)
            }
        }

        "deco_abstract_art" -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(pal.primary.copy(alpha = 0.42f), radius = size.minDimension * 0.34f, center = Offset(size.width * 0.34f, size.height * 0.42f))
                    drawCircle(pal.accent.copy(alpha = 0.38f), radius = size.minDimension * 0.28f, center = Offset(size.width * 0.66f, size.height * 0.56f))
                    drawArc(
                        color = pal.fg.copy(alpha = 0.45f),
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.16f, size.height * 0.16f),
                        size = Size(size.width * 0.68f, size.height * 0.68f),
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                    )
                }
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (cust.showBadge) GlassBadgePill("BAUHAUS", pal)
                    Text(
                        text = "Geometric",
                        color = pal.fg,
                        fontFamily = pal.fontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (16f * pal.scale).sp
                    )
                }
            }
        }

        "deco_digital_art" -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val horizonY = h * 0.54f
                    drawCircle(
                        brush = Brush.verticalGradient(listOf(pal.accent.copy(alpha = 0.72f), pal.primary.copy(alpha = 0.22f))),
                        radius = h * 0.24f,
                        center = Offset(w * 0.72f, horizonY - h * 0.08f)
                    )
                    for (i in 0..4) {
                        val y = horizonY + (h - horizonY) * (i / 4f)
                        drawLine(pal.accent.copy(alpha = 0.4f), Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
                    }
                    for (i in -3..3) {
                        val topX = w * 0.5f + i * w * 0.09f
                        val botX = w * 0.5f + i * w * 0.26f
                        drawLine(pal.primary.copy(alpha = 0.42f), Offset(topX, horizonY), Offset(botX, h), strokeWidth = 1.5f)
                    }
                }
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("CYBER HORIZON", color = pal.accent, fontFamily = pal.fontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Column {
                        Text(c.localTime, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (24f * pal.scale).sp, style = TabularStyle)
                        Text("Synthwave Grid", color = pal.fgMuted, fontSize = 10.5.sp)
                    }
                }
            }
        }

        "deco_transparent_photo" -> {
            val dataVer = p.sys.productivity.waterMl + p.sys.productivity.quickNote.hashCode()
            val photoBitmap = remember(dataVer) {
                val file = UserPreferencesRepository.getCustomPhotoFile(context)
                if (file != null && file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
            }
            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(pal.surfacePill)
                        .border(0.85.dp, pal.fg.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                ) {
                    if (photoBitmap != null) {
                        Image(
                            bitmap = photoBitmap,
                            contentDescription = "Frosted Polaroid Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            GlassStyledIcon(Icons.Default.PhotoCamera, null, pal, cust.iconStyle, 28.dp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Frosted Polaroid", color = pal.fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Pick image in Studio", color = pal.fgMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        "deco_ambient_color" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = align) {
                    Text(p.tint.name, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (16f * pal.scale).sp)
                    Text("${cust.glassStyle.label} Ambient", color = pal.fgMuted, fontSize = 10.5.sp)
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(pal.accent, pal.primary)))
                        .border(1.dp, pal.fg.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.Default.Palette, null, tint = Color.White, modifier = Modifier.size(16.dp).align(Alignment.Center))
                }
            }
        }

        else -> { // deco_elegant_date
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = align
            ) {
                Text(cal.monthTitle.uppercase(), color = pal.accent, fontFamily = pal.fontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("${cal.dayOfMonth}", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (40f * pal.scale).sp, style = TabularStyle)
                Text(cal.dayOfWeek, color = pal.fgMuted, fontFamily = pal.fontFamily, fontSize = (12f * pal.scale).sp)
            }
        }
    }
}

@Composable
fun RenderGameLauncherWidget(p: WidgetRenderParams) {
    val context = LocalContext.current
    val pal = p.palette
    val cust = p.customization
    val widget = remember(p.widgetId) { WidgetCatalogRepository.findById(p.widgetId) }
    val gameId = widget?.gameId ?: "game_2048"
    val game = remember(gameId) { GameRegistry.findById(gameId) }
    val progressVer by GameProgressRepository.progressVersion.collectAsState()
    val stats = remember(gameId, progressVer) { GameProgressRepository.getStats(context, gameId) }
    val dailyDone = remember(gameId, progressVer) { GameProgressRepository.isDailyCompletedToday(context, gameId) }

    val isPlayableOnHome = p.widgetId in setOf(
        "game_widget_tictactoe",
        "game_widget_nummerge",
        "game_widget_sudoku",
        "game_widget_daily_puzzle",
        "game_widget_memory",
        "game_widget_water_sort",
        "game_widget_reaction"
    )

    val statLine = when {
        p.widgetId == "game_widget_tictactoe" -> "3×3 Playable Widget • vs AI / 2P"
        p.widgetId == "game_widget_nummerge" -> "Tap Clusters on Home Screen"
        p.widgetId == "game_widget_water_sort" -> "4-Tube Tap-to-Pour Widget"
        p.widgetId == "game_widget_memory" -> "2×4 Flip Pairs on Home Screen"
        p.widgetId == "game_widget_reaction" -> if (stats.bestScore > 0) "Best ${stats.bestScore} pts • Tap Pad" else "Interactive Reflex Pad"
        p.widgetId == "game_widget_sudoku" -> "Interactive 4×4 Sudoku Widget"
        gameId == "game_reaction" && stats.bestScore > 0 -> "Fastest ${stats.bestScore} pts"
        game?.supportsDailyChallenge == true -> if (dailyDone) "Daily Done ✓" else "Daily Challenge Ready"
        game?.supportsLevels == true -> "Lv ${stats.highestLevel} • Best ${stats.bestScore}"
        stats.bestScore > 0 -> "Best ${stats.bestScore} • ${stats.wins} Wins"
        else -> game?.categoryBadge ?: "Offline Ready"
    }

    val modifier = Modifier
        .fillMaxSize()
        .then(
            if (p.isInteractive) {
                Modifier.clickable {
                    HapticHelper.click(context)
                    p.actions.onOpenGame(gameId)
                }
            } else Modifier
        )
        .padding(14.dp)

    if (widget?.sizeType == com.aagstudios.glassvibe.model.WidgetSizeType.PILL_2x1) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game?.title ?: widget.title,
                    color = pal.fg,
                    fontFamily = pal.fontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = (15f * pal.scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(statLine, color = pal.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, style = TabularStyle, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(pal.accent.copy(alpha = 0.25f))
                    .border(0.85.dp, pal.accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, "Play ${game?.title}", tint = pal.fg, modifier = Modifier.size(18.dp))
            }
        }
        return
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            GlassStyledIcon(
                icon = if (game?.section == GameSection.AQUA_ARCADE) Icons.Default.WaterDrop else Icons.Default.SportsEsports,
                contentDescription = null,
                palette = pal,
                iconStyle = cust.iconStyle,
                size = 16.dp
            )
            if (cust.showBadge) {
                GlassBadgePill(
                    text = when {
                        isPlayableOnHome -> "TAP TO PLAY"
                        game?.section == GameSection.AQUA_ARCADE -> "AQUA"
                        else -> "PLAY"
                    },
                    palette = pal
                )
            }
        }
        if (isPlayableOnHome) {
            val previewGlyphs = when (p.widgetId) {
                "game_widget_tictactoe" -> listOf("X", "O", "·", "·", "X", "·")
                "game_widget_nummerge" -> listOf("2", "2", "4", "1", "3", "3")
                "game_widget_water_sort" -> listOf("T1", "T2", "T3", "T4")
                "game_widget_memory" -> listOf("◆", "?", "?", "★", "?", "◆")
                "game_widget_reaction" -> listOf("GO!", "TAP", "--ms")
                else -> listOf("4", "·", "2", "1", "3", "·")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                previewGlyphs.forEach { glyph ->
                    val glyphShape = RoundedCornerShape(8.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(glyphShape)
                            .background(pal.accent.copy(alpha = 0.16f))
                            .border(0.75.dp, pal.accent.copy(alpha = 0.40f), glyphShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = glyph,
                            color = pal.fg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TabularStyle,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Column {
            Text(
                text = widget?.title ?: game?.title ?: "Mini-Game",
                color = pal.fg,
                fontFamily = pal.fontFamily,
                fontWeight = FontWeight.Black,
                fontSize = (16f * pal.scale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (cust.showSubtitle) {
                Text(
                    text = statLine,
                    color = pal.accent,
                    fontFamily = pal.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (10.5f * pal.scale).sp,
                    style = TabularStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
