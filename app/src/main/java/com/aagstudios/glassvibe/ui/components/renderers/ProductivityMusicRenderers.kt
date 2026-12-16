package com.aagstudios.glassvibe.ui.components.renderers

import android.content.Intent
import android.provider.Settings
import android.view.KeyEvent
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
import com.aagstudios.glassvibe.ui.theme.icons.Album
import androidx.compose.material.icons.filled.CheckCircle
import com.aagstudios.glassvibe.ui.theme.icons.Headphones
import com.aagstudios.glassvibe.ui.theme.icons.Pause
import androidx.compose.material.icons.filled.PlayArrow
import com.aagstudios.glassvibe.ui.theme.icons.RadioButtonUnchecked
import com.aagstudios.glassvibe.ui.theme.icons.RestartAlt
import com.aagstudios.glassvibe.ui.theme.icons.SkipNext
import com.aagstudios.glassvibe.ui.theme.icons.SkipPrevious
import com.aagstudios.glassvibe.ui.theme.icons.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import java.util.Locale

@Composable
fun RenderCalendarProductivityWidget(p: WidgetRenderParams) {
    val context = LocalContext.current
    val cal = p.sys.calendar
    val prod = p.sys.productivity
    val st = p.sys.screenTime
    val pal = p.palette
    val cust = p.customization

    when (p.widgetId) {
        "cal_month_grid" -> {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(cal.monthTitle, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (16f * pal.scale).sp)
                    GlassBadgePill("DAY ${cal.dayOfMonth}", pal)
                }
                val weekHeaders = listOf("S", "M", "T", "W", "T", "F", "S")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    weekHeaders.forEach { d ->
                        Text(d, color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                val totalSlots = cal.firstDayOffset + cal.daysInMonth
                val rows = (totalSlots + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until minOf(rows, 6)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            for (c in 0 until 7) {
                                val dayNum = r * 7 + c - cal.firstDayOffset + 1
                                val valid = dayNum in 1..cal.daysInMonth
                                val isToday = valid && dayNum == cal.dayOfMonth
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (isToday) pal.accent else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (valid) {
                                        Text(
                                            text = "$dayNum",
                                            color = if (isToday) Color.Black else pal.fg,
                                            fontWeight = if (isToday) FontWeight.Black else FontWeight.Medium,
                                            fontSize = 11.sp,
                                            style = TabularStyle
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(cal.title, color = pal.accent, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        "cal_daily_agenda", "cal_upcoming_events" -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!cal.hasPermission && p.isInteractive) {
                            Modifier.clickable { p.actions.onRequestCalendarPermission() }
                        } else Modifier
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(cal.dayOfWeek.uppercase(Locale.getDefault()), color = pal.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Text(cal.fullDateStr, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (15f * pal.scale).sp)
                    }
                    GlassBadgePill(if (cal.hasPermission) "SYNCED" else "GRANT ACCESS", pal)
                }
                Column {
                    Text(cal.title, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (13.5f * pal.scale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(cal.timeRange, color = pal.fgMuted, fontSize = 11.sp, maxLines = 1)
                }
            }
        }

        "prod_todo" -> {
            val doneCount = prod.todos.count { it.isDone }
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TO-DO CHECKLIST", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassBadgePill("$doneCount/${prod.todos.size}", pal)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    prod.todos.take(3).forEach { todo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (p.isInteractive) Modifier.clickable {
                                        HapticHelper.tick(context)
                                        UserPreferencesRepository.toggleTodo(context, todo.id)
                                    } else Modifier
                                )
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (todo.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (todo.isDone) pal.accent else pal.fgMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = todo.title,
                                color = if (todo.isDone) pal.fgMuted else pal.fg,
                                textDecoration = if (todo.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                fontSize = (11.5f * pal.scale).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        "prod_quick_notes" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("QUICK NOTE", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassBadgePill("PINNED", pal)
                }
                Text(
                    text = prod.quickNote.ifBlank { "Tap Edit to customize your sticky note." },
                    color = pal.fg,
                    fontFamily = pal.fontFamily,
                    fontSize = (12.5f * pal.scale).sp,
                    lineHeight = (16f * pal.scale).sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        "prod_habits" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("HABIT STREAKS", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassBadgePill("${prod.habits.count { it.completedToday }}/${prod.habits.size} TODAY", pal)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    prod.habits.take(3).forEach { habit ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (habit.completedToday) pal.accent.copy(alpha = 0.24f) else pal.surfacePill)
                                .border(0.85.dp, if (habit.completedToday) pal.accent else pal.fg.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                .then(
                                    if (p.isInteractive) Modifier.clickable {
                                        HapticHelper.click(context)
                                        UserPreferencesRepository.toggleHabit(context, habit.id)
                                    } else Modifier
                                )
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(if (habit.completedToday) "✓" else "○", color = pal.accent, fontWeight = FontWeight.Black, fontSize = 14.sp)
                            Text(habit.name, color = pal.fg, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${habit.streakDays}d", color = pal.fgMuted, fontSize = 9.5.sp, style = TabularStyle)
                        }
                    }
                }
            }
        }

        "prod_pomodoro" -> {
            val mins = prod.pomodoroSecondsLeft / 60
            val secs = prod.pomodoroSecondsLeft % 60
            Row(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassStyledIcon(Icons.Default.Timer, null, pal, cust.iconStyle, 15.dp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(if (prod.pomodoroRunning) "FOCUS ACTIVE" else "POMODORO", color = pal.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", mins, secs),
                        color = pal.fg,
                        fontFamily = pal.fontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = (34f * pal.scale).sp,
                        style = TabularStyle
                    )
                    Text("${prod.pomodoroSessionsDone} sessions done", color = pal.fgMuted, fontSize = 10.sp, style = TabularStyle)
                }
                if (p.isInteractive) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(pal.accent.copy(alpha = 0.25f))
                                .border(0.85.dp, pal.accent.copy(alpha = 0.6f), CircleShape)
                                .clickable {
                                    HapticHelper.click(context)
                                    UserPreferencesRepository.togglePomodoro(context)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (prod.pomodoroRunning) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = pal.fg, modifier = Modifier.size(20.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(pal.surfacePill)
                                .border(0.75.dp, pal.fg.copy(alpha = 0.16f), CircleShape)
                                .clickable {
                                    HapticHelper.tick(context)
                                    UserPreferencesRepository.resetPomodoro(context)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.RestartAlt, null, tint = pal.fgMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        "prod_countdown_event" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(prod.countdown.label, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (14f * pal.scale).sp)
                    Text("Target Milestone", color = pal.fgMuted, fontSize = 10.sp)
                }
                Text("${prod.countdown.daysRemaining()} Days", color = pal.accent, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (20f * pal.scale).sp, style = TabularStyle)
            }
        }

        "prod_daily_goals" -> {
            val todoFrac = if (prod.todos.isNotEmpty()) prod.todos.count { it.isDone }.toFloat() / prod.todos.size else 0f
            val habitFrac = if (prod.habits.isNotEmpty()) prod.habits.count { it.completedToday }.toFloat() / prod.habits.size else 0f
            val waterFrac = (prod.waterMl.toFloat() / prod.waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text("DAILY GOALS", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Tasks ${(todoFrac * 100).toInt()}%", color = pal.fg, fontSize = 10.sp, style = TabularStyle)
                    GlassProgressBar(todoFrac, pal, height = 5.dp)
                    Text("Habits ${(habitFrac * 100).toInt()}%", color = pal.fg, fontSize = 10.sp, style = TabularStyle)
                    GlassProgressBar(habitFrac, pal, height = 5.dp)
                    Text("Water ${(waterFrac * 100).toInt()}%", color = pal.fg, fontSize = 10.sp, style = TabularStyle)
                    GlassProgressBar(waterFrac, pal, height = 5.dp)
                }
            }
        }

        "prod_daily_planner" -> {
            val doneTasks = prod.todos.count { it.isDone }
            val nextTodo = prod.todos.firstOrNull { !it.isDone }?.title ?: "All tasks complete!"
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("${cal.dayOfWeek.uppercase()} PLANNER", color = pal.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Text(cal.fullDateStr, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (18f * pal.scale).sp, style = TabularStyle)
                    }
                    GlassBadgePill("$doneTasks/${prod.todos.size} DONE", pal)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(pal.surfacePill)
                        .border(0.75.dp, pal.fg.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text("NEXT AGENDA", color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    Text(cal.title, color = pal.fg, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(cal.timeRange, color = pal.accent, fontSize = 10.5.sp, style = TabularStyle)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(pal.surfacePill)
                        .border(0.75.dp, pal.fg.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text("TOP PRIORITY", color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    Text(nextTodo, color = pal.fg, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        "prod_reminder_card" -> {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (p.isInteractive) Modifier.clickable {
                            HapticHelper.click(context)
                            UserPreferencesRepository.toggleReminder(context)
                        } else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (prod.reminderDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Toggle Reminder",
                        tint = if (prod.reminderDone) pal.accent else pal.fgMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("REMINDER", color = pal.fgMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = prod.reminderTitle,
                            color = if (prod.reminderDone) pal.fgMuted else pal.fg,
                            textDecoration = if (prod.reminderDone) TextDecoration.LineThrough else TextDecoration.None,
                            fontFamily = pal.fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (12.5f * pal.scale).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (cust.showBadge) GlassBadgePill(if (prod.reminderDone) "DONE" else "ACTIVE", pal)
            }
        }

        "prod_focus_timer" -> {
            val mins = prod.pomodoroSecondsLeft / 60
            val secs = prod.pomodoroSecondsLeft % 60
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassStyledIcon(Icons.Default.Timer, null, pal, cust.iconStyle, 18.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(if (prod.pomodoroRunning) "SPRINT ACTIVE" else "DEEP WORK SPRINT", color = pal.accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        Text(String.format(Locale.US, "%02d:%02d", mins, secs), color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (22f * pal.scale).sp, style = TabularStyle)
                    }
                }
                if (p.isInteractive) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(pal.accent.copy(alpha = 0.25f))
                            .border(0.85.dp, pal.accent.copy(alpha = 0.6f), CircleShape)
                            .clickable {
                                HapticHelper.click(context)
                                UserPreferencesRepository.togglePomodoro(context)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(if (prod.pomodoroRunning) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = pal.fg, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        else -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!st.hasPermission && p.isInteractive) {
                            Modifier.clickable {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                } catch (_: Exception) {}
                            }
                        } else Modifier
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("DIGITAL WELLBEING", color = pal.fgMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    GlassBadgePill(if (st.hasPermission) "LIVE" else "SETUP", pal)
                }
                Text(st.formattedTime, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = (28f * pal.scale).sp, style = TabularStyle)
                Text("Top app: ${st.topAppName}", color = pal.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
fun RenderMusicWidget(p: WidgetRenderParams) {
    val context = LocalContext.current
    val m = p.sys.media
    val pal = p.palette
    val cust = p.customization

    @Composable
    fun TransportButtons() {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(pal.surfacePill)
                    .border(0.75.dp, pal.fg.copy(alpha = 0.16f), CircleShape)
                    .then(
                        if (p.isInteractive) Modifier.clickable {
                            HapticHelper.click(context)
                            RealSystemDataProvider.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = pal.fg, modifier = Modifier.size(18.dp))
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(pal.accent.copy(alpha = 0.28f))
                    .border(0.85.dp, pal.accent, CircleShape)
                    .then(
                        if (p.isInteractive) Modifier.clickable {
                            HapticHelper.click(context)
                            RealSystemDataProvider.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(if (m.isMusicActive) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause", tint = pal.fg, modifier = Modifier.size(22.dp))
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(pal.surfacePill)
                    .border(0.75.dp, pal.fg.copy(alpha = 0.16f), CircleShape)
                    .then(
                        if (p.isInteractive) Modifier.clickable {
                            HapticHelper.click(context)
                            RealSystemDataProvider.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = pal.fg, modifier = Modifier.size(18.dp))
            }
        }
    }

    when (p.widgetId) {
        "music_album_art" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(pal.surfacePill)
                        .border(1.5.dp, pal.accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Album, null, tint = pal.accent, modifier = Modifier.size(34.dp))
                }
                Text(if (m.isMusicActive) "Playing" else "Standby", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(m.outputDeviceName, color = pal.fgMuted, fontSize = 10.sp, maxLines = 1)
            }
        }

        "music_controls" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (m.isMusicActive) "Audio Active" else "Media Deck", color = pal.fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("${m.outputDeviceName} • ${m.volumePercent}%", color = pal.fgMuted, fontSize = 10.sp, style = TabularStyle, maxLines = 1)
                }
                TransportButtons()
            }
        }

        "music_minimal" -> {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(if (m.isMusicActive) "Active" else "Idle", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Text("Vol ${m.volumePercent}%", color = pal.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, style = TabularStyle)
                }
                GlassStyledIcon(Icons.Default.Headphones, null, pal, cust.iconStyle, 20.dp)
            }
        }

        "music_large" -> {
            Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    GlassBadgePill(if (m.isMusicActive) "STREAM ACTIVE" else "AUDIO STANDBY", pal)
                    Text("VOL ${m.volumePercent}%", color = pal.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp, style = TabularStyle)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clip(CircleShape)
                            .background(pal.surfacePill)
                            .border(1.5.dp, pal.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Album, null, tint = pal.accent, modifier = Modifier.size(48.dp))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(m.outputDeviceName, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Android Media Key Session", color = pal.fgMuted, fontSize = 11.sp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    GlassProgressBar(m.volumePercent / 100f, pal, height = 6.dp)
                    TransportButtons()
                }
            }
        }

        "music_audio_output" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("OUTPUT ROUTE", color = pal.fgMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    GlassStyledIcon(Icons.Default.Headphones, null, pal, cust.iconStyle, 16.dp)
                }
                Text(m.outputDeviceName, color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (15f * pal.scale).sp, maxLines = 2)
                GlassProgressBar(m.volumePercent / 100f, pal)
            }
        }

        "music_playlist_shortcut" -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("PLAYLIST DECK", color = pal.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    GlassBadgePill(if (m.isMusicActive) "LIVE" else "READY", pal)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Chill Mix", "Focus Lo-Fi", "Night Drive").forEach { mood ->
                        val tileShape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(tileShape)
                                .background(pal.surfacePill)
                                .border(0.75.dp, pal.fg.copy(alpha = 0.14f), tileShape)
                                .then(
                                    if (p.isInteractive) Modifier.clickable {
                                        HapticHelper.click(context)
                                        RealSystemDataProvider.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                    } else Modifier
                                )
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(mood, color = pal.fg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(m.outputDeviceName, color = pal.fgMuted, fontSize = 10.5.sp, maxLines = 1)
                    TransportButtons()
                }
            }
        }

        else -> {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (m.isMusicActive) "Playing Audio" else "Media Ready", color = pal.fg, fontFamily = pal.fontFamily, fontWeight = FontWeight.Bold, fontSize = (14.5f * pal.scale).sp)
                        Text("${m.outputDeviceName} • Vol ${m.volumePercent}%", color = pal.fgMuted, fontSize = 10.5.sp, style = TabularStyle, maxLines = 1)
                    }
                    GlassBadgePill(if (p.widgetId == "music_cassette") "TAPE" else "AUDIO", pal)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    GlassProgressBar(m.volumePercent / 100f, pal, modifier = Modifier.weight(1f).padding(end = 12.dp), height = 5.dp)
                    TransportButtons()
                }
            }
        }
    }
}
