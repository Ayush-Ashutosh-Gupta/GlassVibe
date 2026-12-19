package com.aagstudios.glassvibe.utils

import android.Manifest
import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.content.pm.PackageManager
import android.database.Cursor
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.os.SystemClock
import android.provider.CalendarContract
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aagstudios.glassvibe.model.BirthdayTarget
import com.aagstudios.glassvibe.model.CountdownTimerState
import com.aagstudios.glassvibe.model.FinanceSnapshot
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.model.ProductivitySnapshot
import com.aagstudios.glassvibe.model.RealCryptoInfo
import com.aagstudios.glassvibe.model.RealWeatherInfo
import com.aagstudios.glassvibe.model.StopwatchState
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class BatteryInfo(
    val levelPercent: Int = 0,
    val isCharging: Boolean = false,
    val chargeStatusText: String = "Unknown",
    val temperatureC: Float = 0f,
    val voltageMv: Int = 0,
    val health: String = "Unknown",
    val powerSource: String = "Battery",
    val technology: String = "Li-ion",
    val currentMa: Int? = null
)

data class ScreenTimeInfo(
    val totalMinutesToday: Int = 0,
    val formattedTime: String = "Access needed",
    val topAppName: String = "Grant Usage Access",
    val hasPermission: Boolean = false
)

data class CalendarDayEvent(
    val title: String,
    val timeText: String,
    val location: String,
    val startsInMinutes: Int,
    val startMs: Long = 0L,
    val endMs: Long = 0L,
    val dayOfMonth: Int = 0,
    val isToday: Boolean = false
)

data class CalendarEventInfo(
    val title: String = "Calendar access needed",
    val timeRange: String = "Tap to grant permission",
    val locationOrMeet: String = "System Calendar",
    val startsInMinutes: Int = 0,
    val dayOfWeek: String = "",
    val fullDateStr: String = "",
    val dayOfMonth: Int = 1,
    val monthTitle: String = "",
    val daysInMonth: Int = 30,
    val firstDayOffset: Int = 0,
    val upcomingEvents: List<CalendarDayEvent> = emptyList(),
    val hasPermission: Boolean = false,
    val todayEvents: List<CalendarDayEvent> = emptyList(),
    val monthEventDays: Set<Int> = emptySet()
)

data class SystemHardwareInfo(
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val ramPercent: Int = 0,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val storagePercent: Int = 0,
    val cpuCores: Int = 1,
    val primaryAbi: String = "arm64",
    val deviceModel: String = "Android Device",
    val androidVersion: String = "Android",
    val uptimeFormatted: String = "0h 0m",
    val networkType: String = "Offline",
    val transportKind: String = "None",
    val linkDownKbps: Int = 0,
    val isOnline: Boolean = false,
    val ipAddress: String? = null,
    val signalBars: Int? = null,
    val externalStorageUsedGb: Float? = null,
    val externalStorageTotalGb: Float? = null,
    val cpuUsagePercent: Int? = null,
    val brightnessPercent: Int? = null,
    val dataUsedMb: Long? = null,
    val appSizeMb: Float? = null
)

data class LiveClockInfo(
    val localTime: String = "00:00",
    val localSeconds: String = "00",
    val amPm: String = "",
    val localDate: String = "",
    val tokyoTime: String = "00:00",
    val londonTime: String = "00:00",
    val newYorkTime: String = "00:00",
    val sfTime: String = "00:00",
    val hourAngle: Float = 0f,
    val minuteAngle: Float = 0f,
    val secondAngle: Float = 0f
)

data class MediaStatusInfo(
    val isMusicActive: Boolean = false,
    val volumePercent: Int = 50,
    val outputDeviceName: String = "Phone Speaker",
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val packageName: String = "",
    val albumArt: Bitmap? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val lastUpdateElapsedMs: Long = 0L,
    val hasSessionMetadata: Boolean = false,
    val hasPlaybackProgress: Boolean = false
)

data class RealSystemDataState(
    val battery: BatteryInfo = BatteryInfo(),
    val screenTime: ScreenTimeInfo = ScreenTimeInfo(),
    val calendar: CalendarEventInfo = CalendarEventInfo(),
    val systemHardware: SystemHardwareInfo = SystemHardwareInfo(),
    val clock: LiveClockInfo = LiveClockInfo(),
    val media: MediaStatusInfo = MediaStatusInfo(),
    val timer: CountdownTimerState = CountdownTimerState(),
    val stopwatch: StopwatchState = StopwatchState(),
    val weather: RealWeatherInfo = RealWeatherInfo(),
    val crypto: RealCryptoInfo = RealCryptoInfo(),
    val productivity: ProductivitySnapshot = ProductivitySnapshot(),
    val finance: FinanceSnapshot = FinanceSnapshot(),
    val birthday: BirthdayTarget = BirthdayTarget(),
    val torchOn: Boolean = false,
    val torchSupported: Boolean = false
)

object RealSystemDataProvider {

    private const val PREFS_CPU_SAMPLE = "ios_cpu_sample"
    private const val KEY_CPU_LAST_TOTAL = "last_total"
    private const val KEY_CPU_LAST_IDLE = "last_idle"

    fun getBatteryInfo(context: Context): BatteryInfo {
        return try {
            val appCtx = context.applicationContext ?: context
            val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus = appCtx.registerReceiver(null, intentFilter)
            val bm = appCtx.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val currentMicroAmps = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            val currentMa = if (currentMicroAmps != null && currentMicroAmps != Int.MIN_VALUE) {
                currentMicroAmps / 1000
            } else null

            if (batteryStatus != null) {
                val level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val pct = if (level >= 0 && scale > 0) ((level.toFloat() / scale.toFloat()) * 100f).roundToInt() else 0
                val status = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

                val chargePlug = batteryStatus.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
                val powerSource = when (chargePlug) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                    else -> "Battery"
                }

                val statusText = when {
                    status == BatteryManager.BATTERY_STATUS_FULL -> "Full (100%)"
                    isCharging -> "Charging • $powerSource"
                    else -> "Discharging"
                }

                val temp = batteryStatus.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0f
                val voltage = batteryStatus.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                val tech = batteryStatus.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"

                val healthInt = batteryStatus.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
                val health = when (healthInt) {
                    BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                    BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                    BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                    BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                    else -> "Normal"
                }

                BatteryInfo(
                    levelPercent = pct.coerceIn(0, 100),
                    isCharging = isCharging,
                    chargeStatusText = statusText,
                    temperatureC = temp,
                    voltageMv = voltage,
                    health = health,
                    powerSource = powerSource,
                    technology = tech,
                    currentMa = currentMa
                )
            } else {
                BatteryInfo()
            }
        } catch (_: Exception) {
            BatteryInfo()
        }
    }

    fun getScreenTimeInfo(context: Context): ScreenTimeInfo {
        return try {
            val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            val calendar = Calendar.getInstance()
            val endTime = calendar.timeInMillis
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            val startTime = calendar.timeInMillis

            val stats = usageStatsManager?.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startTime,
                endTime
            )

            if (!stats.isNullOrEmpty()) {
                var totalMillis = 0L
                var topApp = "None"
                var topAppTime = 0L

                for (stat in stats) {
                    if (stat.totalTimeInForeground > 0) {
                        totalMillis += stat.totalTimeInForeground
                        if (stat.totalTimeInForeground > topAppTime) {
                            topAppTime = stat.totalTimeInForeground
                            topApp = stat.packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                        }
                    }
                }

                val totalMinutes = (totalMillis / (1000 * 60)).toInt()
                val hours = totalMinutes / 60
                val mins = totalMinutes % 60
                val formatted = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"

                ScreenTimeInfo(
                    totalMinutesToday = totalMinutes,
                    formattedTime = formatted,
                    topAppName = topApp,
                    hasPermission = true
                )
            } else {
                ScreenTimeInfo(
                    totalMinutesToday = 0,
                    formattedTime = "Access needed",
                    topAppName = "Usage Access off",
                    hasPermission = false
                )
            }
        } catch (_: Exception) {
            ScreenTimeInfo()
        }
    }

    fun getCalendarInfo(context: Context): CalendarEventInfo {
        val now = Calendar.getInstance()
        val dayOfWeekStr = SimpleDateFormat("EEEE", Locale.getDefault()).format(now.time)
        val fullDateStr = SimpleDateFormat("MMMM d", Locale.getDefault()).format(now.time)
        val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(now.time)
        val dayOfMonth = now.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH)

        val monthStartCal = (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val monthStartMs = monthStartCal.timeInMillis
        val monthEndMs = (monthStartCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }.timeInMillis
        val todayStartCal = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStartMs = todayStartCal.timeInMillis
        val todayEndMs = (todayStartCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val firstDayOffset = (monthStartCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            try {
                val uri = CalendarContract.Events.CONTENT_URI
                val projection = arrayOf(
                    CalendarContract.Events.TITLE,
                    CalendarContract.Events.DTSTART,
                    CalendarContract.Events.DTEND,
                    CalendarContract.Events.EVENT_LOCATION
                )
                val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DELETED} = 0"
                val selectionArgs = arrayOf(now.timeInMillis.toString())
                val sortOrder = "${CalendarContract.Events.DTSTART} ASC"

                val events = mutableListOf<CalendarDayEvent>()
                val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                val cursor: Cursor? = context.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)
                cursor?.use {
                    while (it.moveToNext() && events.size < 4) {
                        val title = it.getString(it.getColumnIndexOrThrow(CalendarContract.Events.TITLE)) ?: "Event"
                        val startMs = it.getLong(it.getColumnIndexOrThrow(CalendarContract.Events.DTSTART))
                        val endMs = it.getLong(it.getColumnIndexOrThrow(CalendarContract.Events.DTEND))
                        val location = it.getString(it.getColumnIndexOrThrow(CalendarContract.Events.EVENT_LOCATION)) ?: "Calendar"
                        val timeRange = "${timeFormat.format(Date(startMs))} - ${timeFormat.format(Date(endMs))}"
                        val diffMin = ((startMs - now.timeInMillis) / (1000 * 60)).toInt().coerceAtLeast(0)
                        events.add(CalendarDayEvent(title, timeRange, location, diffMin))
                    }
                }

                val todayEvents = mutableListOf<CalendarDayEvent>()
                val monthEventDays = mutableSetOf<Int>()
                try {
                    val monthSelection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} < ? AND ${CalendarContract.Events.DELETED} = 0"
                    val monthArgs = arrayOf(monthStartMs.toString(), monthEndMs.toString())
                    val monthCursor: Cursor? = context.contentResolver.query(uri, projection, monthSelection, monthArgs, sortOrder)
                    monthCursor?.use {
                        var rows = 0
                        val dayCal = Calendar.getInstance()
                        while (it.moveToNext() && rows < 200) {
                            rows++
                            val title = it.getString(it.getColumnIndexOrThrow(CalendarContract.Events.TITLE)) ?: "Event"
                            val startMs = it.getLong(it.getColumnIndexOrThrow(CalendarContract.Events.DTSTART))
                            val endMs = it.getLong(it.getColumnIndexOrThrow(CalendarContract.Events.DTEND))
                            val location = it.getString(it.getColumnIndexOrThrow(CalendarContract.Events.EVENT_LOCATION)) ?: "Calendar"
                            dayCal.timeInMillis = startMs
                            val eventDay = dayCal.get(Calendar.DAY_OF_MONTH)
                            if (startMs in monthStartMs until monthEndMs) {
                                monthEventDays.add(eventDay)
                            }
                            if (startMs in todayStartMs until todayEndMs && todayEvents.size < 8) {
                                val timeRange = "${timeFormat.format(Date(startMs))} - ${timeFormat.format(Date(endMs))}"
                                val diffMin = ((startMs - now.timeInMillis) / (1000 * 60)).toInt().coerceAtLeast(0)
                                todayEvents.add(
                                    CalendarDayEvent(
                                        title = title,
                                        timeText = timeRange,
                                        location = location,
                                        startsInMinutes = diffMin,
                                        startMs = startMs,
                                        endMs = endMs,
                                        dayOfMonth = eventDay,
                                        isToday = true
                                    )
                                )
                            }
                        }
                    }
                } catch (_: Exception) {
                }

                if (events.isNotEmpty()) {
                    val first = events.first()
                    return CalendarEventInfo(
                        title = first.title,
                        timeRange = first.timeText,
                        locationOrMeet = first.location,
                        startsInMinutes = first.startsInMinutes,
                        dayOfWeek = dayOfWeekStr,
                        fullDateStr = fullDateStr,
                        dayOfMonth = dayOfMonth,
                        monthTitle = monthTitle,
                        daysInMonth = daysInMonth,
                        firstDayOffset = firstDayOffset,
                        upcomingEvents = events,
                        hasPermission = true,
                        todayEvents = todayEvents,
                        monthEventDays = monthEventDays
                    )
                }

                return CalendarEventInfo(
                    title = "No upcoming events",
                    timeRange = "Schedule clear today",
                    locationOrMeet = "Calendar synced",
                    startsInMinutes = 0,
                    dayOfWeek = dayOfWeekStr,
                    fullDateStr = fullDateStr,
                    dayOfMonth = dayOfMonth,
                    monthTitle = monthTitle,
                    daysInMonth = daysInMonth,
                    firstDayOffset = firstDayOffset,
                    upcomingEvents = emptyList(),
                    hasPermission = true,
                    todayEvents = todayEvents,
                    monthEventDays = monthEventDays
                )
            } catch (_: Exception) {
            }
        }

        return CalendarEventInfo(
            title = "Grant Calendar access",
            timeRange = "Tap to sync real events",
            locationOrMeet = "Permission required",
            startsInMinutes = 0,
            dayOfWeek = dayOfWeekStr,
            fullDateStr = fullDateStr,
            dayOfMonth = dayOfMonth,
            monthTitle = monthTitle,
            daysInMonth = daysInMonth,
            firstDayOffset = firstDayOffset,
            upcomingEvents = emptyList(),
            hasPermission = hasPermission
        )
    }

    fun getSystemHardwareInfo(context: Context): SystemHardwareInfo {
        return try {
            val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            actManager?.getMemoryInfo(memInfo)

            val totalRamGb = memInfo.totalMem / (1024f * 1024f * 1024f)
            val availRamGb = memInfo.availMem / (1024f * 1024f * 1024f)
            val usedRamGb = (totalRamGb - availRamGb).coerceAtLeast(0f)
            val ramPct = if (totalRamGb > 0f) ((usedRamGb / totalRamGb) * 100f).roundToInt() else 0

            val stat = StatFs(Environment.getDataDirectory().path)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong
            val totalStorageGb = (totalBlocks * blockSize) / (1024f * 1024f * 1024f)
            val freeStorageGb = (availableBlocks * blockSize) / (1024f * 1024f * 1024f)
            val usedStorageGb = (totalStorageGb - freeStorageGb).coerceAtLeast(0f)
            val storagePct = if (totalStorageGb > 0f) ((usedStorageGb / totalStorageGb) * 100f).roundToInt() else 0

            val cores = Runtime.getRuntime().availableProcessors()
            val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"
            val deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
            val androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

            val uptimeMs = SystemClock.elapsedRealtime()
            val uptimeHours = (uptimeMs / (1000 * 60 * 60)).toInt()
            val uptimeMins = ((uptimeMs / (1000 * 60)) % 60).toInt()
            val uptimeFormatted = "${uptimeHours}h ${uptimeMins}m"

            val connManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNetwork = connManager?.activeNetwork
            val caps = connManager?.getNetworkCapabilities(activeNetwork)
            val isOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            val downKbps = caps?.linkDownstreamBandwidthKbps ?: 0
            val transportKind = when {
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular"
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true -> "VPN"
                else -> "Offline"
            }
            val networkType = when {
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi Connected"
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Mobile Data"
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true -> "VPN Tunnel"
                else -> "Offline"
            }

            val external = readExternalStorageInfo()
            SystemHardwareInfo(
                ramUsedGb = (usedRamGb * 10f).roundToInt() / 10.0f,
                ramTotalGb = (totalRamGb * 10f).roundToInt() / 10.0f,
                ramPercent = ramPct.coerceIn(0, 100),
                storageUsedGb = (usedStorageGb * 10f).roundToInt() / 10.0f,
                storageTotalGb = (totalStorageGb * 10f).roundToInt() / 10.0f,
                storagePercent = storagePct.coerceIn(0, 100),
                cpuCores = cores,
                primaryAbi = primaryAbi,
                deviceModel = deviceModel,
                androidVersion = androidVersion,
                uptimeFormatted = uptimeFormatted,
                networkType = networkType,
                transportKind = transportKind,
                linkDownKbps = downKbps,
                isOnline = isOnline,
                ipAddress = readIpAddress(connManager, activeNetwork),
                signalBars = readSignalBars(caps),
                externalStorageUsedGb = external?.first,
                externalStorageTotalGb = external?.second,
                cpuUsagePercent = readCpuUsagePercent(context),
                brightnessPercent = readBrightnessPercent(context),
                dataUsedMb = readDataUsedMb(),
                appSizeMb = readAppSizeMb(context)
            )
        } catch (_: Exception) {
            SystemHardwareInfo()
        }
    }

    private fun readIpAddress(cm: ConnectivityManager?, network: Network?): String? {
        if (cm == null || network == null) return null
        return try {
            val props: LinkProperties = cm.getLinkProperties(network) ?: return null
            val addresses = props.linkAddresses.map { it.address }.filter { !it.isLoopbackAddress && !it.isLinkLocalAddress }
            val v4 = addresses.firstOrNull { it is java.net.Inet4Address }
            val chosen = v4 ?: addresses.firstOrNull()
            chosen?.hostAddress?.substringBefore('%')?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }

    private fun readSignalBars(caps: NetworkCapabilities?): Int? {
        if (caps == null) return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val strength = caps.signalStrength
                if (strength in 0..4) strength else null
            } else null
        } catch (_: Throwable) {
            null
        }
    }

    private fun readExternalStorageInfo(): Pair<Float, Float>? {
        return try {
            if (Environment.getExternalStorageState() != Environment.MEDIA_MOUNTED) return null
            val dir = Environment.getExternalStorageDirectory() ?: return null
            val stat = StatFs(dir.path)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val freeBlocks = stat.availableBlocksLong
            if (blockSize <= 0L || totalBlocks <= 0L) return null
            val totalGb = (totalBlocks * blockSize) / (1024f * 1024f * 1024f)
            val freeGb = (freeBlocks * blockSize) / (1024f * 1024f * 1024f)
            if (totalGb <= 0f) return null
            val usedGb = (totalGb - freeGb).coerceAtLeast(0f)
            val roundedUsed = (usedGb * 10f).roundToInt() / 10.0f
            val roundedTotal = (totalGb * 10f).roundToInt() / 10.0f
            roundedUsed to roundedTotal
        } catch (_: Throwable) {
            null
        }
    }

    /** CPU load from two /proc/stat samples. Returns null on the first sample or when unreadable. */
    private fun readCpuUsagePercent(context: Context): Int? {
        return try {
            val line = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return null
            if (!line.startsWith("cpu")) return null
            val parts = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size < 5) return null
            val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
            val total = parts.take(8).sum()
            if (total <= 0L) return null
            val prefs = context.applicationContext.getSharedPreferences(PREFS_CPU_SAMPLE, Context.MODE_PRIVATE)
            val lastTotal = prefs.getLong(KEY_CPU_LAST_TOTAL, 0L)
            val lastIdle = prefs.getLong(KEY_CPU_LAST_IDLE, 0L)
            prefs.edit().putLong(KEY_CPU_LAST_TOTAL, total).putLong(KEY_CPU_LAST_IDLE, idle).apply()
            if (lastTotal <= 0L || total <= lastTotal) return null
            val totalDelta = total - lastTotal
            val idleDelta = (idle - lastIdle).coerceIn(0L, totalDelta)
            (((totalDelta - idleDelta) * 100L) / totalDelta).toInt().coerceIn(0, 100)
        } catch (_: Throwable) {
            null
        }
    }

    private fun readBrightnessPercent(context: Context): Int? {
        return try {
            val mode = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, -1)
            if (mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC) return null
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, -1)
            if (raw < 0) null else ((raw.coerceAtMost(255) * 100f) / 255f).roundToInt().coerceIn(0, 100)
        } catch (_: Throwable) {
            null
        }
    }

    /** Total bytes moved since boot across all interfaces, in MB. Null when the platform reports no usage. */
    private fun readDataUsedMb(): Long? {
        return try {
            val rx = TrafficStats.getTotalRxBytes()
            val tx = TrafficStats.getTotalTxBytes()
            if (rx == TrafficStats.UNSUPPORTED.toLong() || tx == TrafficStats.UNSUPPORTED.toLong()) return null
            if (rx < 0L || tx < 0L) return null
            (rx + tx) / (1024L * 1024L)
        } catch (_: Throwable) {
            null
        }
    }

    private fun readAppSizeMb(context: Context): Float? {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val path = info.applicationInfo?.sourceDir ?: return null
            val bytes = File(path).length()
            if (bytes <= 0L) null else (bytes / (1024f * 1024f))
        } catch (_: Throwable) {
            null
        }
    }

    fun getLiveClockInfo(): LiveClockInfo {
        val now = Date()
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val secFormat = SimpleDateFormat("ss", Locale.getDefault())
        val amPmFormat = SimpleDateFormat("a", Locale.getDefault())
        val dateFormat = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())

        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)

        val hourAngle = (hour * 30f + minute * 0.5f)
        val minuteAngle = (minute * 6f + second * 0.1f)
        val secondAngle = (second * 6f)

        var tokyoStr = "--:--"
        var londonStr = "--:--"
        var nyStr = "--:--"
        var sfStr = "--:--"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val dtf = DateTimeFormatter.ofPattern("HH:mm")
                val nowInstant = Instant.now()
                tokyoStr = ZonedDateTime.ofInstant(nowInstant, ZoneId.of("Asia/Tokyo")).format(dtf)
                londonStr = ZonedDateTime.ofInstant(nowInstant, ZoneId.of("Europe/London")).format(dtf)
                nyStr = ZonedDateTime.ofInstant(nowInstant, ZoneId.of("America/New_York")).format(dtf)
                sfStr = ZonedDateTime.ofInstant(nowInstant, ZoneId.of("America/Los_Angeles")).format(dtf)
            } catch (_: Exception) {}
        }

        return LiveClockInfo(
            localTime = timeFormat.format(now),
            localSeconds = secFormat.format(now),
            amPm = amPmFormat.format(now),
            localDate = dateFormat.format(now),
            tokyoTime = tokyoStr,
            londonTime = londonStr,
            newYorkTime = nyStr,
            sfTime = sfStr,
            hourAngle = hourAngle,
            minuteAngle = minuteAngle,
            secondAngle = secondAngle
        )
    }

    fun getMediaStatusInfo(context: Context): MediaStatusInfo {
        val base = getAudioMediaStatus(context)
        return try {
            val appCtx = context.applicationContext ?: context
            val live = com.aagstudios.glassvibe.live.GlassVibeMediaListenerService
                .getCurrentMediaMetadata(appCtx, base)
            base.copy(
                isMusicActive = base.isMusicActive || live.isPlaying,
                isPlaying = live.isPlaying,
                title = live.title,
                artist = live.artist,
                album = live.album,
                packageName = live.packageName,
                albumArt = live.albumArt,
                durationMs = live.durationMs,
                positionMs = live.positionMs,
                playbackSpeed = live.playbackSpeed,
                lastUpdateElapsedMs = live.lastUpdateElapsedMs,
                hasSessionMetadata = live.hasSessionMetadata,
                hasPlaybackProgress = live.hasPlaybackProgress
            )
        } catch (_: Throwable) {
            base
        }
    }

    fun getAudioMediaStatus(context: Context): MediaStatusInfo {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return MediaStatusInfo()
            val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val volPct = ((curVol.toFloat() / maxVol) * 100f).roundToInt().coerceIn(0, 100)
            var outputName = "Phone Speaker"
            val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            for (dev in outputs) {
                when (dev.type) {
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET -> {
                        outputName = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
                        break
                    }
                    AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_USB_HEADSET -> {
                        outputName = "Wired Headphones"
                        break
                    }
                }
            }
            MediaStatusInfo(
                isMusicActive = am.isMusicActive,
                volumePercent = volPct,
                outputDeviceName = outputName
            )
        } catch (_: Exception) {
            MediaStatusInfo()
        }
    }

    fun dispatchMediaKey(context: Context, keyCode: Int) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        } catch (_: Exception) {
        }
    }

    fun adjustMediaVolume(context: Context, direction: Int) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        } catch (_: Exception) {
        }
    }

    fun queryInstalledLaunchableApps(
        context: Context,
        includeSelf: Boolean = false
    ): List<InstalledAppShortcut> {
        return try {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            resolveInfos
                .asSequence()
                .mapNotNull { info ->
                    try {
                        val activityInfo = info.activityInfo ?: return@mapNotNull null
                        val pkg = activityInfo.packageName
                        if (pkg.isNullOrBlank()) return@mapNotNull null
                        if (!includeSelf && pkg == context.packageName) return@mapNotNull null
                        InstalledAppShortcut(
                            packageName = pkg,
                            label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
                .toList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun launchAppPackage(context: Context, packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun hasActivityRecognitionPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun snapshotAll(context: Context): RealSystemDataState {
        val hasAct = hasActivityRecognitionPermission(context)
        return RealSystemDataState(
            battery = getBatteryInfo(context),
            screenTime = getScreenTimeInfo(context),
            calendar = getCalendarInfo(context),
            systemHardware = getSystemHardwareInfo(context),
            clock = getLiveClockInfo(),
            media = getMediaStatusInfo(context),
            timer = UserPreferencesRepository.getTimerState(context),
            stopwatch = UserPreferencesRepository.getStopwatchState(context),
            weather = UserPreferencesRepository.getCachedWeather(context),
            crypto = UserPreferencesRepository.getCachedCrypto(context),
            productivity = UserPreferencesRepository.getProductivitySnapshot(context, hasAct),
            finance = UserPreferencesRepository.getFinanceSnapshot(context),
            birthday = UserPreferencesRepository.getBirthdayTarget(context),
            torchOn = UserPreferencesRepository.getTorchOn(context),
            torchSupported = isTorchSupported(context)
        )
    }

    /** True only when the device really exposes a camera flash unit. */
    fun isTorchSupported(context: Context): Boolean {
        return try {
            val appCtx = context.applicationContext ?: context
            if (!appCtx.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) return false
            val cm = appCtx.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
            val ids = cm.cameraIdList
            ids.any { id ->
                val ch = cm.getCameraCharacteristics(id)
                ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    ch.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } || ids.any { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Throwable) {
            false
        }
    }
}

typealias SystemDataProvider = RealSystemDataProvider

/**
 * Lifecycle-aware, battery-friendly system data provider for in-app Compose UI.
 * Pauses completely when the app is backgrounded, ticks clock at 1Hz only while visible,
 * and refreshes heavier system telemetry only every 15s or upon explicit broadcast/user edits.
 */
@Composable
fun rememberLiveSystemData(): State<RealSystemDataState> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val systemDataState = remember {
        mutableStateOf(RealSystemDataProvider.snapshotAll(context))
    }

    DisposableEffect(lifecycleOwner) {
        val handler = Handler(Looper.getMainLooper())
        var isForeground = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        var tickCounter = 0

        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (c != null && isForeground) {
                    systemDataState.value = systemDataState.value.copy(
                        battery = RealSystemDataProvider.getBatteryInfo(c)
                    )
                }
            }
        }

        // Optional single-shot step counter listener when permission granted
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val stepSensor = if (RealSystemDataProvider.hasActivityRecognitionPermission(context)) {
            sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        } else null

        val stepListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val totalSteps = event?.values?.firstOrNull()?.toInt() ?: return
                UserPreferencesRepository.recordHardwareStepTotal(context, totalSteps)
                systemDataState.value = systemDataState.value.copy(
                    productivity = UserPreferencesRepository.getProductivitySnapshot(context, true)
                )
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        var observing = false
        var isFirstStart = true

        val tickRunnable = object : Runnable {
            override fun run() {
                if (!isForeground) return
                tickCounter++
                val current = systemDataState.value
                val clock = RealSystemDataProvider.getLiveClockInfo()
                if (tickCounter % 15 == 0) {
                    systemDataState.value = RealSystemDataProvider.snapshotAll(context).copy(clock = clock)
                } else {
                    systemDataState.value = current.copy(
                        clock = clock,
                        media = RealSystemDataProvider.getMediaStatusInfo(context),
                        weather = UserPreferencesRepository.getCachedWeather(context),
                        crypto = UserPreferencesRepository.getCachedCrypto(context),
                        productivity = UserPreferencesRepository.getProductivitySnapshot(
                            context,
                            RealSystemDataProvider.hasActivityRecognitionPermission(context)
                        ),
                        finance = UserPreferencesRepository.getFinanceSnapshot(context),
                        birthday = UserPreferencesRepository.getBirthdayTarget(context),
                        torchOn = UserPreferencesRepository.getTorchOn(context),
                        torchSupported = RealSystemDataProvider.isTorchSupported(context)
                    )
                }
                handler.postDelayed(this, 1000L)
            }
        }

        fun startObserving(refreshNow: Boolean = true) {
            if (observing) return
            observing = true
            try {
                context.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            } catch (_: Exception) {}
            if (stepSensor != null) {
                sensorManager?.registerListener(stepListener, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
            }
            if (refreshNow) {
                systemDataState.value = RealSystemDataProvider.snapshotAll(context)
            }
            handler.removeCallbacks(tickRunnable)
            handler.post(tickRunnable)
        }

        fun stopObserving() {
            observing = false
            handler.removeCallbacks(tickRunnable)
            try {
                context.unregisterReceiver(batteryReceiver)
            } catch (_: Exception) {}
            try {
                sensorManager?.unregisterListener(stepListener)
            } catch (_: Exception) {}
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isForeground = true
                    // The first snapshot was already taken when state was created.
                    startObserving(refreshNow = !isFirstStart)
                    isFirstStart = false
                }
                Lifecycle.Event.ON_STOP -> {
                    isForeground = false
                    stopObserving()
                }
                else -> {}
            }
        }

        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        if (isForeground) {
            startObserving()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            stopObserving()
        }
    }

    return systemDataState
}
