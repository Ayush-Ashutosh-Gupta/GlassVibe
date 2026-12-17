package com.aagstudios.glassvibe.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.SystemClock
import android.widget.Toast
import android.view.KeyEvent
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.repository.GameProgressRepository
import com.aagstudios.glassvibe.repository.NetworkDataRepository
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameEngine
import com.aagstudios.glassvibe.widgets.shared.ios.IosGameStore
import com.aagstudios.glassvibe.widgets.shared.ios.IosWidgetRouting
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Handles interactive home-screen widget button taps targeting a specific appWidgetId.
 * Uses goAsync() for background/slosh/delayed media re-reads so Android 12+ does not freeze or kill the
 * broadcast process before animations, media state settles, or network refreshes finish.
 */
class GlassWidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val action = intent.action ?: return
        HapticHelper.click(context)
        GlassWidgetLogger.info(context, "GlassWidgetActionReceiver", "Action=$action", appWidgetId)

        when (action) {
            ACTION_SLOSH -> {
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val pendingResult: PendingResult? = goAsync()
                    GlassWidgetFlowTicker.triggerSloshBurst(context, appWidgetId) {
                        runCatching { pendingResult?.finish() }
                    }
                }
            }
            ACTION_WATER_ADD -> {
                UserPreferencesRepository.addWaterMl(context, 250)
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val pendingResult: PendingResult? = goAsync()
                    refreshSharedStateTargets(context, appWidgetId)
                    GlassWidgetFlowTicker.triggerSloshBurst(context, appWidgetId) {
                        runCatching { pendingResult?.finish() }
                    }
                } else {
                    refreshSharedStateTargets(context, appWidgetId)
                }
            }
            ACTION_WATER_SUB -> {
                UserPreferencesRepository.addWaterMl(context, -250)
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_TORCH_TOGGLE -> {
                val wantOn = !UserPreferencesRepository.getTorchOn(context)
                val result = setTorchState(context, wantOn)
                if (result == TorchResult.OK) {
                    UserPreferencesRepository.setTorchOn(context, wantOn)
                    refreshSharedStateTargets(context, appWidgetId)
                } else if (result == TorchResult.UNSUPPORTED) {
                    runCatching {
                        Toast.makeText(context, "Torch is not available on this device", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            ACTION_LIQUID_LEVEL_UP, ACTION_LIQUID_LEVEL_DOWN -> {
                val delta = if (action == ACTION_LIQUID_LEVEL_UP) 0.12f else -0.12f
                val cfg = GlassWidgetStore.getInstanceOrNull(context, appWidgetId)
                if (cfg != null) {
                    val nextLevel = (cfg.customization.manualLiquidLevel + delta).coerceIn(0.14f, 0.90f)
                    GlassWidgetStore.saveInstance(
                        context = context,
                        appWidgetId = appWidgetId,
                        widgetId = cfg.widgetId,
                        customization = cfg.customization.copy(manualLiquidLevel = nextLevel),
                        widthDp = cfg.widthDp,
                        heightDp = cfg.heightDp,
                        sync = true
                    )
                    val pendingResult: PendingResult? = goAsync()
                    refreshTarget(context, appWidgetId)
                    GlassWidgetFlowTicker.triggerSloshBurst(context, appWidgetId) {
                        runCatching { pendingResult?.finish() }
                    }
                }
            }
            ACTION_TOGGLE_TODO_INDEX -> {
                val index = intent.getIntExtra(EXTRA_ITEM_INDEX, -1)
                if (index >= 0) {
                    UserPreferencesRepository.toggleTodo(context, index)
                }
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_TOGGLE_HABIT_INDEX -> {
                val index = intent.getIntExtra(EXTRA_ITEM_INDEX, -1)
                if (index >= 0) {
                    UserPreferencesRepository.toggleHabit(context, index)
                }
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_TODO_NEXT -> {
                if (UserPreferencesRepository.hasSavedTodos(context)) {
                    val todos = UserPreferencesRepository.getTodos(context)
                    val next = todos.firstOrNull { !it.isDone } ?: todos.firstOrNull()
                    if (next != null) {
                        UserPreferencesRepository.toggleTodo(context, next.id)
                    }
                }
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_HABIT_NEXT -> {
                val habits = UserPreferencesRepository.getHabits(context)
                val next = habits.firstOrNull { !it.completedToday } ?: habits.firstOrNull()
                if (next != null) {
                    UserPreferencesRepository.toggleHabit(context, next.id)
                }
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_TIMER_TOGGLE -> {
                UserPreferencesRepository.toggleTimer(context)
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_TIMER_RESET -> {
                UserPreferencesRepository.resetTimer(context)
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_STOPWATCH_TOGGLE -> {
                GlassVibeLiveManager.toggleStopwatch(context)
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_STOPWATCH_LAP -> {
                GlassVibeLiveManager.lapStopwatch(context)
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_STOPWATCH_RESET -> {
                GlassVibeLiveManager.resetStopwatch(context)
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_POMODORO_TOGGLE -> {
                GlassVibeLiveManager.toggleFocus(context)
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_POMODORO_RESET -> {
                GlassVibeLiveManager.resetFocus(context)
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_TOGGLE_REMINDER -> {
                if (UserPreferencesRepository.getReminders(context).isNotEmpty()) {
                    UserPreferencesRepository.toggleReminder(context)
                }
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_MEDIA_PREV, ACTION_MEDIA_PLAY_PAUSE, ACTION_MEDIA_NEXT -> {
                when (action) {
                    ACTION_MEDIA_PREV -> GlassVibeLiveManager.mediaPrevious(context)
                    ACTION_MEDIA_NEXT -> GlassVibeLiveManager.mediaNext(context)
                    else -> GlassVibeLiveManager.mediaPlayPause(context)
                }
                val pendingResult: PendingResult? = goAsync()
                CoroutineScope(Dispatchers.Default).launch {
                    try {
                        // Brief settle pause so AudioManager.isMusicActive / MediaSession reflects target player state
                        delay(140L)
                        GlassVibeLiveManager.onExternalMediaChanged(context)
                        refreshTarget(context, appWidgetId)
                    } finally {
                        runCatching { pendingResult?.finish() }
                    }
                }
            }
            ACTION_VOL_DOWN, ACTION_VOL_UP -> {
                val dir = if (action == ACTION_VOL_UP) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                RealSystemDataProvider.adjustMediaVolume(context, dir)
                refreshSharedStateTargets(context, appWidgetId)
            }
            ACTION_REFRESH_SYSTEM -> {
                refreshTarget(context, appWidgetId)
            }
            ACTION_REFRESH_NETWORK -> {
                val pendingResult: PendingResult? = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        NetworkDataRepository.refreshAllIfStale(context, force = true)
                        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                            refreshTarget(context, appWidgetId)
                        } else {
                            GlassWidgetFlowTicker.updateAllWidgetsNow(context)
                        }
                    } catch (e: Exception) {
                        GlassWidgetLogger.error(context, "GlassWidgetActionReceiver", "ACTION_REFRESH_NETWORK failed", e, appWidgetId)
                    } finally {
                        runCatching { pendingResult?.finish() }
                    }
                }
            }
            ACTION_GAME_CELL_TAP, ACTION_GAME_KEY_TAP, ACTION_GAME_MODE_TOGGLE, ACTION_GAME_RESET -> {
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val widgetId = intent.getStringExtra(EXTRA_WIDGET_ID)
                        ?: GlassWidgetStore.getInstanceOrNull(context, appWidgetId)?.widgetId
                        ?: ""
                    val index = intent.getIntExtra(EXTRA_ITEM_INDEX, -1)
                    handleInteractiveGameAction(context, appWidgetId, widgetId, action, index)
                }
            }
        }
    }

    private fun handleInteractiveGameAction(
        context: Context,
        appWidgetId: Int,
        widgetId: String,
        action: String,
        index: Int
    ) {
        var triggerSlosh = false
        if (IosWidgetRouting.isGame(widgetId)) {
            val cur = IosGameStore.load(context, appWidgetId, widgetId) ?: IosGameEngine.idle(widgetId)
            val now = SystemClock.elapsedRealtime()
            val next = if (action == ACTION_GAME_RESET) {
                val seed = if (cur.seed == 0L) IosGameEngine.seedFor(widgetId, now) else cur.seed + 1
                IosGameEngine.start(widgetId, seed, now, maxOf(cur.best, cur.score))
            } else {
                IosGameEngine.tap(cur, index, now)
            }
            IosGameStore.save(context, appWidgetId, next)
            if (cur.started && cur.status == IosGameEngine.STATUS_PLAYING &&
                next.status != IosGameEngine.STATUS_PLAYING
            ) {
                GameProgressRepository.recordGameResult(
                    context = context,
                    gameId = IosGameEngine.gameIdFor(widgetId),
                    score = next.score,
                    won = next.status == IosGameEngine.STATUS_WON
                )
            }
            triggerSlosh = next.status == IosGameEngine.STATUS_WON &&
                !(cur.started && cur.status == IosGameEngine.STATUS_WON)
            refreshTarget(context, appWidgetId)
            if (triggerSlosh) {
                val pendingResult: PendingResult? = goAsync()
                GlassWidgetFlowTicker.triggerSloshBurst(context, appWidgetId) {
                    runCatching { pendingResult?.finish() }
                }
            }
            return
        }
        when (widgetId) {
            "game_widget_tictactoe" -> {
                val cur = WidgetMiniGameStore.getTicTacToe(context, appWidgetId)
                val next = when (action) {
                    ACTION_GAME_CELL_TAP -> TicTacToeWidgetEngine.tapCell(cur, index)
                    ACTION_GAME_MODE_TOGGLE -> TicTacToeWidgetEngine.toggleMode(cur)
                    ACTION_GAME_RESET -> TicTacToeWidgetEngine.resetRound(cur)
                    else -> cur
                }
                WidgetMiniGameStore.saveTicTacToe(context, appWidgetId, next)
                if (!cur.isFinished && next.isFinished) {
                    GameProgressRepository.recordGameResult(
                        context = context,
                        gameId = "game_tictactoe",
                        score = if (next.winner == "X") 100 else 25,
                        won = next.winner == "X"
                    )
                }
            }
            "game_widget_memory" -> {
                val cur = WidgetMiniGameStore.getMemory(context, appWidgetId)
                val next = when (action) {
                    ACTION_GAME_CELL_TAP -> MemoryWidgetEngine.tapCard(cur, index)
                    ACTION_GAME_RESET -> MemoryWidgetEngine.create(
                        seed = System.currentTimeMillis() + appWidgetId,
                        bestMoves = cur.bestMoves
                    )
                    else -> cur
                }
                WidgetMiniGameStore.saveMemory(context, appWidgetId, next)
                if (!cur.isWon && next.isWon) {
                    GameProgressRepository.recordGameResult(
                        context = context,
                        gameId = "game_memory",
                        score = (400 - next.moves * 20).coerceAtLeast(100),
                        won = true
                    )
                }
            }
            "game_widget_reaction" -> {
                val cur = WidgetMiniGameStore.getReaction(context, appWidgetId)
                val next = when (action) {
                    ACTION_GAME_CELL_TAP -> ReactionWidgetEngine.tapTrigger(cur, SystemClock.elapsedRealtime())
                    ACTION_GAME_RESET -> ReactionWidgetEngine.reset(cur)
                    else -> cur
                }
                WidgetMiniGameStore.saveReaction(context, appWidgetId, next)
                if (cur.phase == ReactionWidgetPhase.ARMED && next.phase == ReactionWidgetPhase.RESULT) {
                    val pts = (1000 - next.lastMs).coerceIn(50, 999)
                    GameProgressRepository.recordGameResult(
                        context = context,
                        gameId = "game_reaction",
                        score = pts,
                        won = true
                    )
                }
            }
            "game_widget_sudoku", "game_widget_daily_puzzle" -> {
                val isDaily = widgetId == "game_widget_daily_puzzle"
                val cur = WidgetMiniGameStore.getSudoku(context, appWidgetId, forceDaily = isDaily)
                val next = when (action) {
                    ACTION_GAME_CELL_TAP -> SudokuWidgetEngine.selectCell(cur, index)
                    ACTION_GAME_KEY_TAP -> SudokuWidgetEngine.enterDigit(cur, index)
                    ACTION_GAME_RESET -> SudokuWidgetEngine.create(
                        seed = System.currentTimeMillis() + appWidgetId,
                        dailyDateKey = GameProgressRepository.todayDateKey(),
                        solvedCount = cur.solvedCount
                    )
                    else -> cur
                }
                WidgetMiniGameStore.saveSudoku(context, appWidgetId, next)
                if (!cur.isWon && next.isWon) {
                    GameProgressRepository.recordGameResult(
                        context = context,
                        gameId = if (isDaily) "game_word" else "game_sudoku",
                        score = (500 - next.moves * 15).coerceAtLeast(150),
                        won = true,
                        isDailyChallenge = isDaily
                    )
                }
            }
            "game_widget_nummerge" -> {
                val cur = WidgetMiniGameStore.getNumMerge(context, appWidgetId)
                val next = when (action) {
                    ACTION_GAME_CELL_TAP -> NumMergeWidgetEngine.tapCell(cur, index)
                    ACTION_GAME_RESET -> NumMergeWidgetEngine.create(
                        seed = System.currentTimeMillis() + appWidgetId,
                        bestScore = cur.bestScore
                    )
                    else -> cur
                }
                WidgetMiniGameStore.saveNumMerge(context, appWidgetId, next)
                if (!cur.isGameOver && next.isGameOver && next.score > 0) {
                    GameProgressRepository.recordGameResult(
                        context = context,
                        gameId = "game_nummerge",
                        score = next.score,
                        won = next.score >= 120
                    )
                }
            }
            "game_widget_water_sort" -> {
                val cur = WidgetMiniGameStore.getAquaSort(context, appWidgetId)
                val next = when (action) {
                    ACTION_GAME_CELL_TAP -> AquaSortWidgetEngine.tapTube(cur, index)
                    ACTION_GAME_RESET -> AquaSortWidgetEngine.create(
                        level = if (cur.isWon) cur.level + 1 else cur.level
                    )
                    else -> cur
                }
                WidgetMiniGameStore.saveAquaSort(context, appWidgetId, next)
                if (!cur.isWon && next.isWon) {
                    triggerSlosh = true
                    GameProgressRepository.recordGameResult(
                        context = context,
                        gameId = "aqua_water_sort",
                        score = (250 + next.level * 50),
                        levelReached = next.level,
                        won = true
                    )
                }
            }
        }
        refreshTarget(context, appWidgetId)
        if (triggerSlosh) {
            val pendingResult: PendingResult? = goAsync()
            GlassWidgetFlowTicker.triggerSloshBurst(context, appWidgetId) {
                runCatching { pendingResult?.finish() }
            }
        }
    }

    private fun refreshTarget(context: Context, appWidgetId: Int) {
        val mgr = AppWidgetManager.getInstance(context) ?: return
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            GlassWidgetFlowTicker.updateSingleWidget(context, mgr, appWidgetId, bypassCache = true)
            IosWidgetUpdateScheduler.rescheduleWidget(context, appWidgetId)
        } else {
            GlassWidgetFlowTicker.updateAllWidgets(context)
        }
        WidgetMotionService.ensureRunning(context)
    }

    private enum class TorchResult { OK, UNSUPPORTED, FAILED }

    private fun setTorchState(context: Context, on: Boolean): TorchResult {
        return runCatching {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return TorchResult.UNSUPPORTED
            val ids = manager.cameraIdList
            var target: String? = null
            var backWithFlash: String? = null
            for (id in ids) {
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                if (!hasFlash) continue
                if (target == null) target = id
                if (chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK) {
                    backWithFlash = id
                    break
                }
            }
            val cameraId = backWithFlash ?: target ?: return TorchResult.UNSUPPORTED
            manager.setTorchMode(cameraId, on)
            TorchResult.OK
        }.getOrElse { if (it is SecurityException) TorchResult.FAILED else TorchResult.FAILED }
    }

    private fun refreshSharedStateTargets(context: Context, appWidgetId: Int) {
        refreshTarget(context, appWidgetId)
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            GlassWidgetFlowTicker.updateAllWidgets(context)
        }
    }

    companion object {
        const val EXTRA_ITEM_INDEX = "extra_item_index"
        const val EXTRA_WIDGET_ID = "extra_widget_id"

        const val ACTION_SLOSH = "com.aagstudios.glassvibe.widgets.ACTION_SLOSH"
        const val ACTION_WATER_ADD = "com.aagstudios.glassvibe.widgets.ACTION_WATER_ADD"
        const val ACTION_WATER_SUB = "com.aagstudios.glassvibe.widgets.ACTION_WATER_SUB"
        const val ACTION_LIQUID_LEVEL_UP = "com.aagstudios.glassvibe.widgets.ACTION_LIQUID_LEVEL_UP"
        const val ACTION_LIQUID_LEVEL_DOWN = "com.aagstudios.glassvibe.widgets.ACTION_LIQUID_LEVEL_DOWN"
        const val ACTION_TOGGLE_TODO_INDEX = "com.aagstudios.glassvibe.widgets.ACTION_TOGGLE_TODO_INDEX"
        const val ACTION_TOGGLE_HABIT_INDEX = "com.aagstudios.glassvibe.widgets.ACTION_TOGGLE_HABIT_INDEX"
        const val ACTION_TODO_NEXT = "com.aagstudios.glassvibe.widgets.ACTION_TODO_NEXT"
        const val ACTION_HABIT_NEXT = "com.aagstudios.glassvibe.widgets.ACTION_HABIT_NEXT"
        const val ACTION_TIMER_TOGGLE = "com.aagstudios.glassvibe.widgets.ACTION_TIMER_TOGGLE"
        const val ACTION_TIMER_RESET = "com.aagstudios.glassvibe.widgets.ACTION_TIMER_RESET"
        const val ACTION_STOPWATCH_TOGGLE = "com.aagstudios.glassvibe.widgets.ACTION_STOPWATCH_TOGGLE"
        const val ACTION_STOPWATCH_LAP = "com.aagstudios.glassvibe.widgets.ACTION_STOPWATCH_LAP"
        const val ACTION_STOPWATCH_RESET = "com.aagstudios.glassvibe.widgets.ACTION_STOPWATCH_RESET"
        const val ACTION_POMODORO_TOGGLE = "com.aagstudios.glassvibe.widgets.ACTION_POMODORO_TOGGLE"
        const val ACTION_POMODORO_RESET = "com.aagstudios.glassvibe.widgets.ACTION_POMODORO_RESET"
        const val ACTION_TORCH_TOGGLE = "com.aagstudios.glassvibe.widgets.ACTION_TORCH_TOGGLE"
        const val ACTION_TOGGLE_REMINDER = "com.aagstudios.glassvibe.widgets.ACTION_TOGGLE_REMINDER"
        const val ACTION_MEDIA_PREV = "com.aagstudios.glassvibe.widgets.ACTION_MEDIA_PREV"
        const val ACTION_MEDIA_PLAY_PAUSE = "com.aagstudios.glassvibe.widgets.ACTION_MEDIA_PLAY_PAUSE"
        const val ACTION_MEDIA_NEXT = "com.aagstudios.glassvibe.widgets.ACTION_MEDIA_NEXT"
        const val ACTION_VOL_DOWN = "com.aagstudios.glassvibe.widgets.ACTION_VOL_DOWN"
        const val ACTION_VOL_UP = "com.aagstudios.glassvibe.widgets.ACTION_VOL_UP"
        const val ACTION_REFRESH_SYSTEM = "com.aagstudios.glassvibe.widgets.ACTION_REFRESH_SYSTEM"
        const val ACTION_REFRESH_NETWORK = "com.aagstudios.glassvibe.widgets.ACTION_REFRESH_NETWORK"
        const val ACTION_GAME_CELL_TAP = "com.aagstudios.glassvibe.widgets.ACTION_GAME_CELL_TAP"
        const val ACTION_GAME_KEY_TAP = "com.aagstudios.glassvibe.widgets.ACTION_GAME_KEY_TAP"
        const val ACTION_GAME_MODE_TOGGLE = "com.aagstudios.glassvibe.widgets.ACTION_GAME_MODE_TOGGLE"
        const val ACTION_GAME_RESET = "com.aagstudios.glassvibe.widgets.ACTION_GAME_RESET"
    }
}
