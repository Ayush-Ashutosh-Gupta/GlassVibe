package com.aagstudios.glassvibe.live

import android.graphics.Bitmap

enum class LiveActivityKind(val label: String) {
    FOCUS("Focus"),
    STOPWATCH("Stopwatch"),
    GAME("Game"),
    MUSIC("Music"),
    CHARGING("Charging"),
    IDLE("Ready")
}

enum class LivePresentationMode {
    MINIMAL,
    COMPACT,
    EXPANDED
}

enum class LivePresentationPref(val label: String, val subtitle: String) {
    AUTO("Smart Auto", "Compact during active work, minimal when idle"),
    ALWAYS_COMPACT("Always Compact", "Consistent floating pill with quick telemetry"),
    MINIMAL_FIRST("Minimal Capsule", "Ultra-subtle indicator until tapped or alerted")
}

enum class LivePositionPref(val label: String) {
    TOP_CENTER("Top Center"),
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    CUSTOM("Custom Drag")
}

enum class LiveGlassAppearance(val label: String) {
    OBSIDIAN("Obsidian Dark"),
    FROSTED("Frosted Tint"),
    CRYSTAL("Crystal Clear"),
    ADAPTIVE("Follow Theme")
}

enum class LiveAnimationIntensity(val label: String) {
    FULL("Full Spring"),
    SUBTLE("Subtle"),
    REDUCED("Minimal")
}

data class LivePreferences(
    val livePillEnabled: Boolean = true,
    val liveOverlayOptIn: Boolean = false,
    val liveNotificationEnabled: Boolean = false,
    val presentationPref: LivePresentationPref = LivePresentationPref.AUTO,
    val autoExpandOnEvents: Boolean = true,
    val positionPref: LivePositionPref = LivePositionPref.TOP_CENTER,
    val overlayOffsetX: Int = 0,
    val overlayOffsetY: Int = 0,
    val glassAppearance: LiveGlassAppearance = LiveGlassAppearance.OBSIDIAN,
    val accentArgb: Long? = null,
    val animationIntensity: LiveAnimationIntensity = LiveAnimationIntensity.FULL,
    val hapticsEnabled: Boolean = true,
    val showFocus: Boolean = true,
    val showStopwatch: Boolean = true,
    val showGames: Boolean = true,
    val showMusic: Boolean = true,
    val showCharging: Boolean = true
) {
    fun isKindEnabled(kind: LiveActivityKind): Boolean = when (kind) {
        LiveActivityKind.FOCUS -> showFocus
        LiveActivityKind.STOPWATCH -> showStopwatch
        LiveActivityKind.GAME -> showGames
        LiveActivityKind.MUSIC -> showMusic
        LiveActivityKind.CHARGING -> showCharging
        LiveActivityKind.IDLE -> true
    }
}

data class ActiveGameSession(
    val gameId: String,
    val title: String,
    val categoryBadge: String,
    val startedAtElapsedMs: Long,
    val accumulatedPausedMs: Long = 0L,
    val isPaused: Boolean = false,
    val score: Int = 0,
    val bestScore: Int = 0,
    val lastUpdatedWallMs: Long = System.currentTimeMillis()
) {
    fun elapsedSessionMs(nowElapsedMs: Long): Long {
        if (isPaused || startedAtElapsedMs <= 0L) return accumulatedPausedMs.coerceAtLeast(0L)
        return (accumulatedPausedMs + (nowElapsedMs - startedAtElapsedMs).coerceAtLeast(0L)).coerceAtLeast(0L)
    }
}

data class LiveMediaMetadata(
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
    val volumePercent: Int = 50,
    val outputDeviceName: String = "Phone Speaker",
    val hasSessionMetadata: Boolean = false,
    val hasPlaybackProgress: Boolean = false
) {
    fun estimatedPositionMs(nowElapsedMs: Long): Long {
        if (!hasPlaybackProgress || durationMs <= 0L) return 0L
        val base = positionMs.coerceAtLeast(0L)
        if (!isPlaying || lastUpdateElapsedMs <= 0L) return base.coerceIn(0L, durationMs)
        val delta = ((nowElapsedMs - lastUpdateElapsedMs).coerceAtLeast(0L) * playbackSpeed.coerceIn(0.25f, 3f)).toLong()
        return (base + delta).coerceIn(0L, durationMs)
    }
}

data class LiveActivityState(
    val kind: LiveActivityKind = LiveActivityKind.IDLE,
    val presentationMode: LivePresentationMode = LivePresentationMode.MINIMAL,
    val badge: String = "LIVE",
    val title: String = "GlassVibe Ready",
    val subtitle: String = "Tap for Ambient & Quick Actions",
    val progress: Float? = null,
    val actionLabel: String? = null,
    val secondaryLabel: String? = null,
    val gameId: String? = null,
    val isActiveSession: Boolean = false,
    // Rich activity telemetry
    val focusRemainingSec: Int = 0,
    val focusTotalSec: Int = 25 * 60,
    val focusRunning: Boolean = false,
    val focusJustCompleted: Boolean = false,
    val focusEndTimestampMs: Long = 0L,
    val focusCompletedToday: Int = 0,
    val stopwatchElapsedMs: Long = 0L,
    val stopwatchRunning: Boolean = false,
    val stopwatchStartedAtElapsedMs: Long = 0L,
    val stopwatchAccumulatedMs: Long = 0L,
    val stopwatchLapsMs: List<Long> = emptyList(),
    val gameScore: Int = 0,
    val gameBestScore: Int = 0,
    val gameElapsedMs: Long = 0L,
    val gamePaused: Boolean = false,
    val mediaTitle: String = "",
    val mediaArtist: String = "",
    val mediaOutput: String = "Phone Speaker",
    val mediaPlaying: Boolean = false,
    val mediaProgress: Float? = null,
    val mediaPositionMs: Long = 0L,
    val mediaDurationMs: Long = 0L,
    val mediaVolumePercent: Int = 50,
    val mediaHasTrackInfo: Boolean = false,
    val mediaAlbumArt: Bitmap? = null,
    val batteryPercent: Int = 0,
    val batteryCharging: Boolean = false,
    val batteryPowerSource: String = "Battery",
    val batteryTempC: Float = 0f,
    val batteryCurrentMa: Int? = null,
    val chargeEtaMinutes: Int? = null,
    // Multi-activity coordination & event feedback
    val activeKinds: List<LiveActivityKind> = emptyList(),
    val selectedKindOverride: LiveActivityKind? = null,
    val eventBannerText: String? = null,
    val lastEventEpochMs: Long = 0L,
    val isPillEnabled: Boolean = true
)
