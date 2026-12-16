package com.aagstudios.glassvibe.live

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.aagstudios.glassvibe.games.GameDefinition
import com.aagstudios.glassvibe.model.PomodoroState
import com.aagstudios.glassvibe.model.StopwatchState
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.utils.BatteryInfo
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Pure Kotlin state resolver for GlassVibe Live 2.0.
 * Deterministic and unit-testable across Focus, Stopwatch, Games, Music, Charging,
 * multi-activity switching, presentation modes (Minimal / Compact / Expanded),
 * and user visibility preferences.
 */
object LiveActivityResolver {

    const val FOCUS_COMPLETED_BANNER_MS = 8_000L
    const val MEDIA_PAUSE_GRACE_MS = 90_000L

    fun resolve(
        prefs: LivePreferences,
        pomodoro: PomodoroState,
        focusCompletedAtWallMs: Long,
        stopwatch: StopwatchState,
        activeGame: ActiveGameSession?,
        media: LiveMediaMetadata,
        lastMediaPlayingElapsedMs: Long,
        battery: BatteryInfo,
        chargeEtaMinutes: Int?,
        selectedKindOverride: LiveActivityKind?,
        manualPresentationOverride: LivePresentationMode?,
        transientAutoExpandUntilElapsedMs: Long,
        eventBannerText: String?,
        lastEventEpochMs: Long,
        nowWallMs: Long,
        nowElapsedMs: Long
    ): LiveActivityState {
        val totalFocusSec = (pomodoro.durationMinutes * 60).coerceAtLeast(1)
        val focusJustCompleted = !pomodoro.isRunning &&
            focusCompletedAtWallMs > 0L &&
            (nowWallMs - focusCompletedAtWallMs) in 0L..FOCUS_COMPLETED_BANNER_MS
        val focusPausedMidway = !pomodoro.isRunning &&
            !focusJustCompleted &&
            pomodoro.remainingSeconds in 1 until totalFocusSec
        val focusActive = prefs.showFocus && (pomodoro.isRunning || focusPausedMidway || focusJustCompleted)

        val swElapsed = stopwatch.currentElapsedMs(nowElapsedMs)
        val stopwatchActive = prefs.showStopwatch &&
            (stopwatch.isRunning || stopwatch.accumulatedMs > 0L || stopwatch.lapsMs.isNotEmpty())

        val gameActive = prefs.showGames && activeGame != null

        val mediaRecentlyPaused = media.hasSessionMetadata &&
            lastMediaPlayingElapsedMs > 0L &&
            (nowElapsedMs - lastMediaPlayingElapsedMs) in 0L..MEDIA_PAUSE_GRACE_MS
        val mediaActive = prefs.showMusic && (media.isPlaying || mediaRecentlyPaused)

        val chargingActive = prefs.showCharging && battery.isCharging

        val activeKinds = buildList {
            if (gameActive) add(LiveActivityKind.GAME)
            if (focusActive) add(LiveActivityKind.FOCUS)
            if (stopwatchActive) add(LiveActivityKind.STOPWATCH)
            if (mediaActive) add(LiveActivityKind.MUSIC)
            if (chargingActive) add(LiveActivityKind.CHARGING)
        }

        val chosenKind = when {
            selectedKindOverride != null && selectedKindOverride in activeKinds -> selectedKindOverride
            focusJustCompleted && focusActive -> LiveActivityKind.FOCUS
            gameActive && activeGame?.isPaused == false -> LiveActivityKind.GAME
            focusActive && pomodoro.isRunning -> LiveActivityKind.FOCUS
            stopwatchActive && stopwatch.isRunning -> LiveActivityKind.STOPWATCH
            mediaActive && media.isPlaying -> LiveActivityKind.MUSIC
            gameActive -> LiveActivityKind.GAME
            focusActive -> LiveActivityKind.FOCUS
            stopwatchActive -> LiveActivityKind.STOPWATCH
            mediaActive -> LiveActivityKind.MUSIC
            chargingActive -> LiveActivityKind.CHARGING
            else -> LiveActivityKind.IDLE
        }

        val focusProgress = ((totalFocusSec - pomodoro.remainingSeconds).toFloat() / totalFocusSec)
            .coerceIn(0f, 1f)
        val mediaPosMs = media.estimatedPositionMs(nowElapsedMs)
        val mediaProg = if (media.hasPlaybackProgress && media.durationMs > 0L) {
            (mediaPosMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
        } else null
        val gameElapsed = activeGame?.elapsedSessionMs(nowElapsedMs) ?: 0L

        val baseState = when (chosenKind) {
            LiveActivityKind.FOCUS -> {
                val mins = pomodoro.remainingSeconds / 60
                val secs = pomodoro.remainingSeconds % 60
                val timeStr = String.format(Locale.US, "%02d:%02d", mins, secs)
                when {
                    focusJustCompleted -> LiveActivityState(
                        kind = LiveActivityKind.FOCUS,
                        badge = "DONE",
                        title = "Focus Complete!",
                        subtitle = "${pomodoro.completedSessionsToday} session(s) today",
                        progress = 1f,
                        actionLabel = "Start Next",
                        secondaryLabel = "Dismiss",
                        isActiveSession = true
                    )
                    pomodoro.isRunning -> LiveActivityState(
                        kind = LiveActivityKind.FOCUS,
                        badge = timeStr,
                        title = "Focus Sprint",
                        subtitle = "${pomodoro.completedSessionsToday} done today • Running",
                        progress = focusProgress,
                        actionLabel = "Pause",
                        secondaryLabel = "Reset",
                        isActiveSession = true
                    )
                    else -> LiveActivityState(
                        kind = LiveActivityKind.FOCUS,
                        badge = timeStr,
                        title = "Focus Paused",
                        subtitle = "$timeStr remaining • ${pomodoro.completedSessionsToday} done",
                        progress = focusProgress,
                        actionLabel = "Resume",
                        secondaryLabel = "Reset",
                        isActiveSession = false
                    )
                }
            }

            LiveActivityKind.STOPWATCH -> {
                val formatted = GlassVibeLiveManager.formatDuration(swElapsed)
                val lapNote = if (stopwatch.lapsMs.isNotEmpty()) " • ${stopwatch.lapsMs.size} lap(s)" else ""
                LiveActivityState(
                    kind = LiveActivityKind.STOPWATCH,
                    badge = formatted,
                    title = if (stopwatch.isRunning) "Stopwatch" else "Stopwatch Paused",
                    subtitle = if (stopwatch.isRunning) "Elapsed $formatted$lapNote" else "Paused at $formatted$lapNote",
                    progress = ((swElapsed % 60_000L) / 60_000f).coerceIn(0f, 1f),
                    actionLabel = if (stopwatch.isRunning) "Pause" else "Resume",
                    secondaryLabel = "Reset",
                    isActiveSession = stopwatch.isRunning
                )
            }

            LiveActivityKind.GAME -> {
                val g = activeGame
                if (g == null) {
                    LiveActivityState(kind = LiveActivityKind.IDLE)
                } else {
                val elapsedStr = GlassVibeLiveManager.formatDuration(gameElapsed)
                LiveActivityState(
                    kind = LiveActivityKind.GAME,
                    badge = if (g.isPaused) "PAUSED" else elapsedStr,
                    title = g.title,
                    subtitle = buildString {
                        append(g.categoryBadge)
                        if (g.score > 0) append(" • Score ${g.score}")
                        if (g.isPaused) append(" • Paused")
                    },
                    progress = null,
                    actionLabel = if (g.isPaused) "Resume" else "Return",
                    secondaryLabel = "End",
                    gameId = g.gameId,
                    isActiveSession = !g.isPaused
                )
                }
            }

            LiveActivityKind.MUSIC -> {
                val title = when {
                    media.hasSessionMetadata && media.title.isNotBlank() -> media.title
                    media.isPlaying -> "Audio Active"
                    else -> "Media Paused"
                }
                val sub = when {
                    media.hasSessionMetadata && media.artist.isNotBlank() ->
                        "${media.artist} • ${media.outputDeviceName}"
                    else -> "${media.outputDeviceName} • Vol ${media.volumePercent}%"
                }
                LiveActivityState(
                    kind = LiveActivityKind.MUSIC,
                    badge = if (media.isPlaying) "PLAY" else "PAUSED",
                    title = title,
                    subtitle = sub,
                    progress = mediaProg ?: (media.volumePercent / 100f).coerceIn(0f, 1f),
                    actionLabel = if (media.isPlaying) "Pause" else "Play",
                    secondaryLabel = "Next",
                    isActiveSession = media.isPlaying
                )
            }

            LiveActivityKind.CHARGING -> {
                val etaStr = if (chargeEtaMinutes != null && chargeEtaMinutes > 0 && battery.levelPercent < 100) {
                    " • ~${chargeEtaMinutes}m left"
                } else ""
                LiveActivityState(
                    kind = LiveActivityKind.CHARGING,
                    badge = "${battery.levelPercent}%",
                    title = if (battery.levelPercent >= 100) "Battery Full" else "Charging • ${battery.powerSource}",
                    subtitle = "${battery.levelPercent}% • ${battery.temperatureC.toInt()}°C$etaStr",
                    progress = (battery.levelPercent / 100f).coerceIn(0f, 1f),
                    actionLabel = "Ambient",
                    isActiveSession = false
                )
            }

            LiveActivityKind.IDLE -> LiveActivityState(
                kind = LiveActivityKind.IDLE,
                badge = "${battery.levelPercent}%",
                title = "GlassVibe Live",
                subtitle = "Start Focus, Stopwatch, or Ambient Mode",
                progress = null,
                actionLabel = "Focus",
                secondaryLabel = "Stopwatch",
                isActiveSession = false
            )
        }

        val autoExpanding = prefs.autoExpandOnEvents && nowElapsedMs < transientAutoExpandUntilElapsedMs
        val presentation = when {
            manualPresentationOverride == LivePresentationMode.EXPANDED -> LivePresentationMode.EXPANDED
            autoExpanding && chosenKind != LiveActivityKind.IDLE -> LivePresentationMode.EXPANDED
            manualPresentationOverride != null -> manualPresentationOverride
            else -> when (prefs.presentationPref) {
                LivePresentationPref.ALWAYS_COMPACT -> LivePresentationMode.COMPACT
                LivePresentationPref.MINIMAL_FIRST -> LivePresentationMode.MINIMAL
                LivePresentationPref.AUTO -> {
                    if (chosenKind == LiveActivityKind.IDLE) LivePresentationMode.MINIMAL
                    else if (baseState.isActiveSession || focusJustCompleted) LivePresentationMode.COMPACT
                    else LivePresentationMode.MINIMAL
                }
            }
        }

        val validBanner = if (nowWallMs - lastEventEpochMs in 0L..5_000L) eventBannerText else null

        return baseState.copy(
            presentationMode = presentation,
            focusRemainingSec = pomodoro.remainingSeconds,
            focusTotalSec = totalFocusSec,
            focusRunning = pomodoro.isRunning,
            focusJustCompleted = focusJustCompleted,
            focusEndTimestampMs = pomodoro.endTimestampMs,
            focusCompletedToday = pomodoro.completedSessionsToday,
            stopwatchElapsedMs = swElapsed,
            stopwatchRunning = stopwatch.isRunning,
            stopwatchStartedAtElapsedMs = stopwatch.startedAtElapsedMs,
            stopwatchAccumulatedMs = stopwatch.accumulatedMs,
            stopwatchLapsMs = stopwatch.lapsMs,
            gameScore = activeGame?.score ?: 0,
            gameBestScore = activeGame?.bestScore ?: 0,
            gameElapsedMs = gameElapsed,
            gamePaused = activeGame?.isPaused ?: false,
            mediaTitle = media.title,
            mediaArtist = media.artist,
            mediaOutput = media.outputDeviceName,
            mediaPlaying = media.isPlaying,
            mediaProgress = mediaProg,
            mediaPositionMs = mediaPosMs,
            mediaDurationMs = media.durationMs,
            mediaVolumePercent = media.volumePercent,
            mediaHasTrackInfo = media.hasSessionMetadata,
            mediaAlbumArt = media.albumArt,
            batteryPercent = battery.levelPercent,
            batteryCharging = battery.isCharging,
            batteryPowerSource = battery.powerSource,
            batteryTempC = battery.temperatureC,
            batteryCurrentMa = battery.currentMa,
            chargeEtaMinutes = chargeEtaMinutes,
            activeKinds = activeKinds,
            selectedKindOverride = selectedKindOverride?.takeIf { it in activeKinds },
            eventBannerText = validBanner,
            lastEventEpochMs = lastEventEpochMs,
            isPillEnabled = prefs.livePillEnabled
        )
    }
}

object GlassVibeLiveManager {

    private val _liveState = MutableStateFlow(LiveActivityState())
    val liveState: StateFlow<LiveActivityState> = _liveState.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var selectedKindOverride: LiveActivityKind? = null

    @Volatile
    private var manualPresentationOverride: LivePresentationMode? = null

    @Volatile
    private var transientAutoExpandUntilElapsedMs: Long = 0L

    @Volatile
    private var lastMediaPlayingElapsedMs: Long = 0L

    @Volatile
    private var lastEventBannerText: String? = null

    @Volatile
    private var lastEventEpochMs: Long = 0L

    @Volatile
    private var hasSeenInitialSnapshot = false

    @Volatile
    private var prevFocusRunning = false

    @Volatile
    private var prevFocusCompleted = false

    @Volatile
    private var prevStopwatchRunning = false

    @Volatile
    private var prevMediaPlaying = false

    @Volatile
    private var prevMediaTitle = ""

    @Volatile
    private var prevCharging = false

    @Volatile
    private var prevGameId: String? = null

    fun setPresentationMode(context: Context, mode: LivePresentationMode) {
        manualPresentationOverride = mode
        transientAutoExpandUntilElapsedMs = 0L
        refresh(context)
    }

    fun toggleExpanded(context: Context) {
        val current = _liveState.value.presentationMode
        manualPresentationOverride = if (current == LivePresentationMode.EXPANDED) {
            null
        } else {
            LivePresentationMode.EXPANDED
        }
        transientAutoExpandUntilElapsedMs = 0L
        refresh(context)
    }

    fun collapse(context: Context) {
        manualPresentationOverride = null
        transientAutoExpandUntilElapsedMs = 0L
        refresh(context)
    }

    fun selectActivityKind(context: Context, kind: LiveActivityKind) {
        selectedKindOverride = kind
        refresh(context)
    }

    fun startGameSession(context: Context, game: GameDefinition, bestScore: Int = 0) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val existing = UserPreferencesRepository.getActiveGameSession(context)
        val session = if (existing != null && existing.gameId == game.id) {
            existing.copy(
                startedAtElapsedMs = nowElapsed,
                isPaused = false,
                bestScore = maxOf(existing.bestScore, bestScore),
                lastUpdatedWallMs = System.currentTimeMillis()
            )
        } else {
            ActiveGameSession(
                gameId = game.id,
                title = game.title,
                categoryBadge = game.categoryBadge,
                startedAtElapsedMs = nowElapsed,
                accumulatedPausedMs = 0L,
                isPaused = false,
                score = 0,
                bestScore = bestScore,
                lastUpdatedWallMs = System.currentTimeMillis()
            )
        }
        UserPreferencesRepository.saveActiveGameSession(context, session)
        selectedKindOverride = LiveActivityKind.GAME
        GlassVibeLiveNotificationManager.clearDismissedFlag()
        triggerTransientBanner(context, "Playing ${game.title}", autoExpandMs = 3_000L)
        refresh(context)
    }

    fun updateGameSession(context: Context, gameId: String, score: Int, bestScore: Int, isPaused: Boolean) {
        val existing = UserPreferencesRepository.getActiveGameSession(context) ?: return
        if (existing.gameId != gameId) return
        val nowElapsed = SystemClock.elapsedRealtime()
        val updated = if (isPaused && !existing.isPaused) {
            existing.copy(
                accumulatedPausedMs = existing.elapsedSessionMs(nowElapsed),
                startedAtElapsedMs = 0L,
                isPaused = true,
                score = score,
                bestScore = maxOf(existing.bestScore, bestScore, score),
                lastUpdatedWallMs = System.currentTimeMillis()
            )
        } else if (!isPaused && existing.isPaused) {
            existing.copy(
                startedAtElapsedMs = nowElapsed,
                isPaused = false,
                score = score,
                bestScore = maxOf(existing.bestScore, bestScore, score),
                lastUpdatedWallMs = System.currentTimeMillis()
            )
        } else {
            existing.copy(
                score = score,
                bestScore = maxOf(existing.bestScore, bestScore, score),
                lastUpdatedWallMs = System.currentTimeMillis()
            )
        }
        UserPreferencesRepository.saveActiveGameSession(context, updated)
        refresh(context)
    }

    fun endGameSession(context: Context? = null) {
        if (context != null) {
            UserPreferencesRepository.clearActiveGameSession(context)
            if (selectedKindOverride == LiveActivityKind.GAME) selectedKindOverride = null
            if (manualPresentationOverride == LivePresentationMode.EXPANDED &&
                _liveState.value.kind == LiveActivityKind.GAME
            ) {
                manualPresentationOverride = null
            }
            refresh(context)
        } else {
            _liveState.value = LiveActivityState()
        }
    }

    fun toggleFocus(context: Context) {
        val next = UserPreferencesRepository.togglePomodoro(context)
        selectedKindOverride = LiveActivityKind.FOCUS
        GlassVibeLiveNotificationManager.clearDismissedFlag()
        if (next.isRunning && next.endTimestampMs > 0L) {
            scheduleFocusAlarm(context, next.endTimestampMs)
            triggerTransientBanner(context, "Focus Sprint Started", autoExpandMs = 3_200L)
        } else {
            cancelFocusAlarm(context)
            triggerTransientBanner(context, "Focus Paused", autoExpandMs = 0L)
        }
        refresh(context)
    }

    fun resetFocus(context: Context) {
        UserPreferencesRepository.resetPomodoro(context)
        cancelFocusAlarm(context)
        if (selectedKindOverride == LiveActivityKind.FOCUS) selectedKindOverride = null
        refresh(context)
    }

    fun dismissFocusCompletion(context: Context) {
        UserPreferencesRepository.clearFocusCompletedTimestamp(context)
        if (manualPresentationOverride == LivePresentationMode.EXPANDED &&
            _liveState.value.focusJustCompleted
        ) {
            manualPresentationOverride = null
        }
        transientAutoExpandUntilElapsedMs = 0L
        refresh(context)
    }

    fun onFocusAlarmFired(context: Context) {
        val appCtx = context.applicationContext ?: context
        // Calling getPomodoroState evaluates endTimestampMs <= nowWallMs and records completion
        UserPreferencesRepository.getPomodoroState(appCtx)
        GlassVibeLiveNotificationManager.clearDismissedFlag()
        triggerTransientBanner(appCtx, "Focus Complete!", autoExpandMs = 6_000L, splashHaptic = true)
        refresh(appCtx)
    }

    fun toggleStopwatch(context: Context) {
        val next = UserPreferencesRepository.toggleStopwatch(context)
        selectedKindOverride = LiveActivityKind.STOPWATCH
        GlassVibeLiveNotificationManager.clearDismissedFlag()
        if (next.isRunning) {
            triggerTransientBanner(context, "Stopwatch Running", autoExpandMs = 2_400L)
        }
        refresh(context)
    }

    fun lapStopwatch(context: Context) {
        val next = UserPreferencesRepository.lapStopwatch(context)
        triggerTransientBanner(context, "Lap ${next.lapsMs.size} Recorded", autoExpandMs = 0L)
        refresh(context)
    }

    fun resetStopwatch(context: Context) {
        UserPreferencesRepository.resetStopwatch(context)
        if (selectedKindOverride == LiveActivityKind.STOPWATCH) selectedKindOverride = null
        refresh(context)
    }

    fun mediaPlayPause(context: Context) {
        val appCtx = context.applicationContext ?: context
        GlassVibeMediaListenerService.sendPlayPause(appCtx)
        refresh(appCtx)
        mainHandler.postDelayed({ onExternalMediaChanged(appCtx) }, 150L)
    }

    fun mediaNext(context: Context) {
        val appCtx = context.applicationContext ?: context
        GlassVibeMediaListenerService.sendNext(appCtx)
        refresh(appCtx)
        mainHandler.postDelayed({ onExternalMediaChanged(appCtx) }, 150L)
    }

    fun mediaPrevious(context: Context) {
        val appCtx = context.applicationContext ?: context
        GlassVibeMediaListenerService.sendPrevious(appCtx)
        refresh(appCtx)
        mainHandler.postDelayed({ onExternalMediaChanged(appCtx) }, 150L)
    }

    fun onExternalMediaChanged(context: Context) {
        refresh(context)
    }

    fun onPowerChanged(context: Context, connected: Boolean) {
        val appCtx = context.applicationContext ?: context
        GlassVibeLiveNotificationManager.clearDismissedFlag()
        if (connected) {
            triggerTransientBanner(appCtx, "Charger Connected", autoExpandMs = 3_400L)
        } else if (selectedKindOverride == LiveActivityKind.CHARGING) {
            selectedKindOverride = null
        }
        refresh(appCtx)
    }

    fun refresh(
        context: Context,
        triggerServiceSync: Boolean = true,
        nowWallMs: Long = System.currentTimeMillis(),
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): LiveActivityState {
        val appContext = context.applicationContext ?: context
        val prefs = UserPreferencesRepository.getLivePreferences(appContext)
        val pomo = UserPreferencesRepository.getPomodoroState(appContext, nowWallMs)
        val focusCompletedAt = UserPreferencesRepository.getFocusCompletedTimestampMs(appContext)
        val stopwatch = UserPreferencesRepository.getStopwatchState(appContext)
        val activeGame = UserPreferencesRepository.getActiveGameSession(appContext, nowWallMs)
        val battery = RealSystemDataProvider.getBatteryInfo(appContext)
        val chargeEtaMin = getReliableChargeEtaMinutes(appContext, battery.isCharging)
        val media = GlassVibeMediaListenerService.getCurrentMediaMetadata(appContext)

        if (media.isPlaying) {
            lastMediaPlayingElapsedMs = nowElapsedMs
        }

        detectAutomaticEvents(
            context = appContext,
            prefs = prefs,
            pomo = pomo,
            focusCompletedAt = focusCompletedAt,
            stopwatch = stopwatch,
            activeGame = activeGame,
            media = media,
            battery = battery,
            nowWallMs = nowWallMs,
            nowElapsedMs = nowElapsedMs
        )

        val next = LiveActivityResolver.resolve(
            prefs = prefs,
            pomodoro = pomo,
            focusCompletedAtWallMs = focusCompletedAt,
            stopwatch = stopwatch,
            activeGame = activeGame,
            media = media,
            lastMediaPlayingElapsedMs = lastMediaPlayingElapsedMs,
            battery = battery,
            chargeEtaMinutes = chargeEtaMin,
            selectedKindOverride = selectedKindOverride,
            manualPresentationOverride = manualPresentationOverride,
            transientAutoExpandUntilElapsedMs = transientAutoExpandUntilElapsedMs,
            eventBannerText = lastEventBannerText,
            lastEventEpochMs = lastEventEpochMs,
            nowWallMs = nowWallMs,
            nowElapsedMs = nowElapsedMs
        )

        if (pomo.isRunning && pomo.endTimestampMs > nowWallMs) {
            scheduleFocusAlarm(appContext, pomo.endTimestampMs)
        } else {
            cancelFocusAlarm(appContext)
        }

        _liveState.value = next
        GlassVibeLiveNotificationManager.sync(appContext, next)
        GlassVibeOverlayController.syncIfEnabled(appContext, next)
        if (triggerServiceSync) {
            GlassVibeLiveService.sync(appContext, next, prefs)
        }
        return next
    }

    private fun detectAutomaticEvents(
        context: Context,
        prefs: LivePreferences,
        pomo: PomodoroState,
        focusCompletedAt: Long,
        stopwatch: StopwatchState,
        activeGame: ActiveGameSession?,
        media: LiveMediaMetadata,
        battery: BatteryInfo,
        nowWallMs: Long,
        nowElapsedMs: Long
    ) {
        val nowCompleted = !pomo.isRunning &&
            focusCompletedAt > 0L &&
            (nowWallMs - focusCompletedAt) in 0L..LiveActivityResolver.FOCUS_COMPLETED_BANNER_MS
        val nowGameId = activeGame?.gameId

        if (!hasSeenInitialSnapshot) {
            hasSeenInitialSnapshot = true
            prevFocusRunning = pomo.isRunning
            prevFocusCompleted = nowCompleted
            prevStopwatchRunning = stopwatch.isRunning
            prevMediaPlaying = media.isPlaying
            prevMediaTitle = media.title
            prevCharging = battery.isCharging
            prevGameId = nowGameId
            return
        }

        if (nowCompleted && !prevFocusCompleted && prefs.showFocus) {
            triggerTransientBanner(context, "Focus Complete!", autoExpandMs = 6_000L, splashHaptic = true, nowWallMs = nowWallMs, nowElapsedMs = nowElapsedMs)
        } else if (pomo.isRunning && !prevFocusRunning && prefs.showFocus) {
            triggerTransientBanner(context, "Focus Active", autoExpandMs = 2_800L, nowWallMs = nowWallMs, nowElapsedMs = nowElapsedMs)
        } else if (battery.isCharging && !prevCharging && prefs.showCharging) {
            triggerTransientBanner(context, "Charging • ${battery.powerSource}", autoExpandMs = 3_200L, nowWallMs = nowWallMs, nowElapsedMs = nowElapsedMs)
        } else if (media.isPlaying && (!prevMediaPlaying || (media.title.isNotBlank() && media.title != prevMediaTitle)) && prefs.showMusic) {
            val banner = if (media.title.isNotBlank()) "Now Playing: ${media.title}" else "Audio Playing"
            triggerTransientBanner(context, banner, autoExpandMs = 3_000L, nowWallMs = nowWallMs, nowElapsedMs = nowElapsedMs)
        } else if (nowGameId != null && nowGameId != prevGameId && prefs.showGames) {
            triggerTransientBanner(context, "Playing ${activeGame.title}", autoExpandMs = 2_800L, nowWallMs = nowWallMs, nowElapsedMs = nowElapsedMs)
        } else if (stopwatch.isRunning && !prevStopwatchRunning && prefs.showStopwatch) {
            triggerTransientBanner(context, "Stopwatch Started", autoExpandMs = 2_200L, nowWallMs = nowWallMs, nowElapsedMs = nowElapsedMs)
        }

        prevFocusRunning = pomo.isRunning
        prevFocusCompleted = nowCompleted
        prevStopwatchRunning = stopwatch.isRunning
        prevMediaPlaying = media.isPlaying
        prevMediaTitle = media.title
        prevCharging = battery.isCharging
        prevGameId = nowGameId
    }

    private fun triggerTransientBanner(
        context: Context,
        banner: String,
        autoExpandMs: Long,
        splashHaptic: Boolean = false,
        nowWallMs: Long = System.currentTimeMillis(),
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ) {
        val prefs = UserPreferencesRepository.getLivePreferences(context)
        lastEventBannerText = banner
        lastEventEpochMs = nowWallMs
        if (prefs.autoExpandOnEvents && autoExpandMs > 0L) {
            transientAutoExpandUntilElapsedMs = nowElapsedMs + autoExpandMs
        }
        if (prefs.hapticsEnabled) {
            if (splashHaptic) HapticHelper.splash(context) else HapticHelper.tick(context)
        }
    }

    private fun getReliableChargeEtaMinutes(context: Context, isCharging: Boolean): Int? {
        if (!isCharging || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return runCatching {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return null
            val ms = bm.computeChargeTimeRemaining()
            if (ms > 0L) (ms / 60_000L).toInt().coerceAtLeast(1) else null
        }.getOrNull()
    }

    private fun scheduleFocusAlarm(context: Context, triggerAtWallMs: Long) {
        runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pi = focusAlarmPendingIntent(context)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtWallMs, pi)
        }
    }

    private fun cancelFocusAlarm(context: Context) {
        runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            am.cancel(focusAlarmPendingIntent(context))
        }
    }

    private fun focusAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, GlassVibeLiveActionReceiver::class.java).apply {
            action = GlassVibeLiveActionReceiver.ACTION_FOCUS_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            2680,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun formatDuration(elapsedMs: Long): String {
        val totalSecs = (elapsedMs / 1000L).coerceAtLeast(0L)
        val hours = totalSecs / 3600L
        val mins = (totalSecs % 3600L) / 60L
        val secs = totalSecs % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
