package com.aagstudios.glassvibe

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.aagstudios.glassvibe.ui.theme.icons.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import com.aagstudios.glassvibe.ui.theme.icons.SportsEsports
import com.aagstudios.glassvibe.ui.theme.icons.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.ContextCompat
import com.aagstudios.glassvibe.games.GameDefinition
import com.aagstudios.glassvibe.games.GameRegistry
import com.aagstudios.glassvibe.games.GameSessionHost
import com.aagstudios.glassvibe.live.GlassVibeLiveActionReceiver
import com.aagstudios.glassvibe.live.GlassVibeLiveManager
import com.aagstudios.glassvibe.live.LiveActivityKind
import com.aagstudios.glassvibe.model.PerformanceMode
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.physics.LiquidViewModel
import com.aagstudios.glassvibe.repository.NetworkDataRepository
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.components.GlassTokens
import com.aagstudios.glassvibe.ui.components.GlassVibeLivePill
import com.aagstudios.glassvibe.ui.components.appleGlassSurface
import com.aagstudios.glassvibe.ui.components.renderers.WidgetRenderActions
import com.aagstudios.glassvibe.ui.editor.WidgetCustomizationSheet
import com.aagstudios.glassvibe.ui.screens.AiRemixStudioScreen
import com.aagstudios.glassvibe.ui.screens.AmbientScreen
import com.aagstudios.glassvibe.ui.screens.ArcadeHubSectionFilter
import com.aagstudios.glassvibe.ui.screens.ArcadeHubScreen
import com.aagstudios.glassvibe.ui.screens.GlassIconsScreen
import com.aagstudios.glassvibe.ui.screens.HomeScreen
import com.aagstudios.glassvibe.ui.screens.InstalledWidgetsModalSheet
import com.aagstudios.glassvibe.ui.screens.PinDialogState
import com.aagstudios.glassvibe.ui.screens.PinStatusAlertDialog
import com.aagstudios.glassvibe.ui.screens.ProfileScreen
import com.aagstudios.glassvibe.ui.screens.QuickToolsScreen
import com.aagstudios.glassvibe.ui.screens.StudioScreen
import com.aagstudios.glassvibe.ui.screens.ThemeStudioScreen
import com.aagstudios.glassvibe.ui.screens.WidgetsLibraryScreen
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.HapticHelper
import com.aagstudios.glassvibe.utils.rememberLiveSystemData
import com.aagstudios.glassvibe.widgets.AppWidgetPinHelper
import com.aagstudios.glassvibe.widgets.BaseGlassWidgetProvider
import com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker
import com.aagstudios.glassvibe.widgets.GlassWidgetStore
import com.aagstudios.glassvibe.widgets.PinRequestResult
import com.aagstudios.glassvibe.widgets.WidgetPinEventBus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class MainNavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    DISCOVER("Discover", Icons.Default.Explore),
    ARCADE("Arcade", Icons.Default.SportsEsports),
    STUDIO("Studio", Icons.Default.Tune),
    PROFILE("Profile", Icons.Default.Person)
}

sealed class AppOverlayDestination {
    data object None : AppOverlayDestination()
    data object LiquidLab : AppOverlayDestination()
    data object ThemeStudio : AppOverlayDestination()
    data object Ambient : AppOverlayDestination()
    data class QuickTools(val tool: String) : AppOverlayDestination()
    data object AiRemix : AppOverlayDestination()
    data object GlassIcons : AppOverlayDestination()
    data class ActiveGame(val game: GameDefinition) : AppOverlayDestination()
}

/** Generic enum saver for one nullable enum stored by name ("" = null).
 *  rememberSaveable savers operate on the MutableState holder. */
private inline fun <reified T : Enum<T>> enumSaver(): Saver<androidx.compose.runtime.MutableState<T?>, String> =
    Saver(
        save = { state: androidx.compose.runtime.MutableState<T?> -> state.value?.name ?: "" },
        restore = { name: String ->
            androidx.compose.runtime.mutableStateOf(
                if (name.isEmpty()) null else enumValues<T>().firstOrNull { it.name == name }
            )
        }
    )

/** Saved-state saver: survives rotation and process recreation (Loop 3 fix). */
private val OverlayDestinationSaver: Saver<androidx.compose.runtime.MutableState<AppOverlayDestination>, *> =
    listSaver<androidx.compose.runtime.MutableState<AppOverlayDestination>, String>(
    save = { state: androidx.compose.runtime.MutableState<AppOverlayDestination> ->
        val dest = state.value
        when (dest) {
            is AppOverlayDestination.None -> listOf("none")
            is AppOverlayDestination.LiquidLab -> listOf("liquidLab")
            is AppOverlayDestination.ThemeStudio -> listOf("themeStudio")
            is AppOverlayDestination.Ambient -> listOf("ambient")
            is AppOverlayDestination.QuickTools -> listOf("quick", dest.tool)
            is AppOverlayDestination.AiRemix -> listOf("aiRemix")
            is AppOverlayDestination.GlassIcons -> listOf("glassIcons")
            is AppOverlayDestination.ActiveGame -> listOf("game", dest.game.id)
        }
    },
    restore = { saved: List<String> ->
        androidx.compose.runtime.mutableStateOf(
            when (saved.firstOrNull()) {
                "liquidLab" -> AppOverlayDestination.LiquidLab
                "themeStudio" -> AppOverlayDestination.ThemeStudio
                "ambient" -> AppOverlayDestination.Ambient
                "quick" -> AppOverlayDestination.QuickTools(saved.getOrElse(1) { "calculator" })
                "aiRemix" -> AppOverlayDestination.AiRemix
                "glassIcons" -> AppOverlayDestination.GlassIcons
                "game" -> {
                    val gid: String = saved.getOrElse(1) { "" }
                    GameRegistry.findById(gid)?.let { AppOverlayDestination.ActiveGame(it) }
                        ?: AppOverlayDestination.None
                }
                else -> AppOverlayDestination.None
            }
        )
    }
)

class MainActivity : ComponentActivity() {

    private var deepLinkAppWidgetId by mutableStateOf<Int?>(null)
    private var deepLinkWidgetId by mutableStateOf<String?>(null)
    private var deepLinkGameId by mutableStateOf<String?>(null)
    private var deepLinkOpenAmbient by mutableStateOf(false)
    private var deepLinkQuickTool by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ThemeManager.initialize(applicationContext)
        consumeIntentExtras(intent)

        lifecycleScope.launch {
            NetworkDataRepository.refreshAllIfStale(applicationContext)
        }
        GlassWidgetFlowTicker.ensureRefreshJobScheduled(applicationContext)

        setContent {
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
            val isDarkMode by ThemeManager.isDarkMode.collectAsStateWithLifecycle()
            val currentPreset by ThemeManager.currentPreset.collectAsStateWithLifecycle()
            val paletteRoles by ThemeManager.activeRoles.collectAsStateWithLifecycle()
            val customAccent by ThemeManager.customAccentArgb.collectAsStateWithLifecycle()
            val customSecondary by ThemeManager.customSecondaryArgb.collectAsStateWithLifecycle()
            // Keep the stored roles in step with the phone setting in System mode.
            LaunchedEffect(systemDark, paletteRoles.paletteId) {
                ThemeManager.refreshRoles(systemDark)
            }
            val effectiveRoles = ThemeManager.activeRolesFor(systemDark)
            val effectiveDark = effectiveRoles.isDark

            MyApplicationTheme(
                darkTheme = effectiveDark,
                primaryAccent = customAccent?.let { Color(it) } ?: Color(activeTheme.primaryAccentArgb),
                secondaryAccent = customSecondary?.let { Color(it) } ?: Color(activeTheme.secondaryAccentArgb),
                displayFont = activeTheme.displayFont,
                bodyFont = activeTheme.bodyFont,
                paletteRoles = effectiveRoles
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    effectiveRoles.background,
                                    effectiveRoles.surface,
                                    effectiveRoles.surfaceVariant
                                )
                            )
                        ),
                    color = Color.Transparent
                ) {
                    GlassVibeApp(
                        initialOpenAppWidgetId = deepLinkAppWidgetId,
                        initialOpenWidgetId = deepLinkWidgetId,
                        initialOpenGameId = deepLinkGameId,
                        initialOpenAmbient = deepLinkOpenAmbient,
                        initialOpenQuickTool = deepLinkQuickTool,
                        onClearDeepLink = {
                            deepLinkAppWidgetId = null
                            deepLinkWidgetId = null
                            deepLinkGameId = null
                            deepLinkOpenAmbient = false
                            deepLinkQuickTool = null
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeIntentExtras(intent)
    }

    private fun consumeIntentExtras(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(GlassVibeLiveActionReceiver.EXTRA_OPEN_AMBIENT, false)) {
            deepLinkOpenAmbient = true
        }
        val quickTool = intent.getStringExtra(BaseGlassWidgetProvider.EXTRA_OPEN_QUICK_TOOL)
        if (!quickTool.isNullOrBlank()) {
            deepLinkQuickTool = quickTool
        }
        val gameId = intent.getStringExtra(BaseGlassWidgetProvider.EXTRA_OPEN_GAME_ID)
        if (!gameId.isNullOrBlank()) {
            deepLinkGameId = gameId
        }
        val appWidgetId = intent.getIntExtra(
            BaseGlassWidgetProvider.EXTRA_OPEN_APP_WIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val widgetId = intent.getStringExtra(BaseGlassWidgetProvider.EXTRA_OPEN_WIDGET_ID)
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            deepLinkAppWidgetId = appWidgetId
        }
        if (!widgetId.isNullOrBlank()) {
            deepLinkWidgetId = widgetId
        }
    }
}

@Composable
fun GlassVibeApp(
    liquidViewModel: LiquidViewModel = viewModel(),
    initialOpenAppWidgetId: Int? = null,
    initialOpenWidgetId: String? = null,
    initialOpenGameId: String? = null,
    initialOpenAmbient: Boolean = false,
    initialOpenQuickTool: String? = null,
    onClearDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
    val isDarkMode by ThemeManager.isDarkMode.collectAsStateWithLifecycle()
    val dataVersion by UserPreferencesRepository.dataVersion.collectAsStateWithLifecycle()

    // Saveable nav state: rotation / process recreation must restore tab, category,
    // arcade section, open overlay (incl. game), editor and sheets (Loop 3).
    var selectedTab by rememberSaveable { mutableStateOf(MainNavTab.HOME) }
    var selectedWidgetCategory by rememberSaveable(
        saver = enumSaver<WidgetCategory>()
    ) { mutableStateOf<WidgetCategory?>(null) }
    var arcadeInitialSection by rememberSaveable(
        saver = Saver<androidx.compose.runtime.MutableState<ArcadeHubSectionFilter>, String>(
            save = { state: androidx.compose.runtime.MutableState<ArcadeHubSectionFilter> -> state.value.name },
            restore = { name: String ->
                androidx.compose.runtime.mutableStateOf(
                    enumValues<ArcadeHubSectionFilter>().firstOrNull { it.name == name } ?: ArcadeHubSectionFilter.ALL
                )
            }
        )
    ) { mutableStateOf(ArcadeHubSectionFilter.ALL) }
    var overlayDestination by rememberSaveable(saver = OverlayDestinationSaver) {
        mutableStateOf<AppOverlayDestination>(AppOverlayDestination.None)
    }
    var isLifecycleStarted by remember { mutableStateOf(false) }

    // Editor identity must survive rotation; the WidgetItem is re-resolved from
    // the catalogue by id. Customization edits are persisted by the store, so
    // the in-progress override is re-read from the saved instance on restore.
    var activeEditingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeEditingInstanceId by rememberSaveable { mutableStateOf<Int?>(null) }
    val activeEditingWidget: WidgetItem? = activeEditingWidgetId?.let { WidgetCatalogRepository.findById(it) }
    var editingCustomizationOverride by remember { mutableStateOf<WidgetCustomization?>(null) }

    val widgetCustomizations = remember { mutableStateMapOf<String, WidgetCustomization>() }
    var favoriteIds by remember(dataVersion) { mutableStateOf(UserPreferencesRepository.getFavoriteIds(context)) }
    var recentIds by remember(dataVersion) { mutableStateOf(UserPreferencesRepository.getRecentIds(context)) }
    var installedInstances by remember { mutableStateOf(GlassWidgetStore.getAllActiveInstances(context)) }
    var showInstalledManager by rememberSaveable { mutableStateOf(false) }
    var pinDialogState by remember { mutableStateOf<PinDialogState?>(null) }

    val liveSystemData by rememberLiveSystemData()

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val renderActions = remember(liquidViewModel) {
        WidgetRenderActions(
            onSplash = { mag, nx -> liquidViewModel.injectSplash(mag, nx) },
            onDragDelta = { delta, velX, nx -> liquidViewModel.injectDragDelta(delta, velX, nx) },
            onRequestCalendarPermission = { calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR) },
            onRequestActivityPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                }
            },
            onRefreshNetwork = {
                scope.launch {
                    NetworkDataRepository.refreshAllIfStale(context, force = true)
                    GlassWidgetFlowTicker.updateAllWidgets(context)
                }
            },
            onOpenGame = { gameId ->
                GameRegistry.findById(gameId)?.let { targetGame ->
                    overlayDestination = AppOverlayDestination.ActiveGame(targetGame)
                }
            }
        )
    }

    fun handlePinOutcome(outcome: com.aagstudios.glassvibe.widgets.PinOutcome) {
        installedInstances = GlassWidgetStore.getAllActiveInstances(context)
        val pinnedWidget = WidgetCatalogRepository.findById(outcome.widgetId)
        if (outcome.success && pinnedWidget != null) {
            pinDialogState = PinDialogState.Confirmed(pinnedWidget, outcome.appWidgetId)
        } else if (!outcome.success) {
            val fallbackWidget = pinnedWidget ?: WidgetCatalogRepository.allWidgets.first()
            pinDialogState = PinDialogState.ManualGuide(
                widget = fallbackWidget,
                providerLabel = AppWidgetPinHelper.getLauncherPickerLabel(fallbackWidget.category),
                reason = outcome.errorMessage ?: "Widget placement failed (#${outcome.appWidgetId})."
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isLifecycleStarted = true
                Lifecycle.Event.ON_RESUME -> {
                    GlassVibeLiveManager.refresh(context)
                    GlassWidgetStore.cleanupExpiredPendingPins(context)
                    installedInstances = GlassWidgetStore.getAllActiveInstances(context)
                    WidgetPinEventBus.consumePendingOutcomes().forEach { outcome ->
                        handlePinOutcome(outcome)
                    }
                }
                Lifecycle.Event.ON_STOP -> isLifecycleStarted = false
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        isLifecycleStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            isLifecycleStarted = false
            liquidViewModel.onAppForegroundChanged(false)
        }
    }

    // Event-driven system observers (charging/power + active audio playback) while app is visible
    DisposableEffect(context, isLifecycleStarted) {
        if (!isLifecycleStarted) {
            onDispose { }
        } else {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    when (intent?.action) {
                        Intent.ACTION_POWER_CONNECTED -> GlassVibeLiveManager.onPowerChanged(context, true)
                        Intent.ACTION_POWER_DISCONNECTED -> GlassVibeLiveManager.onPowerChanged(context, false)
                        Intent.ACTION_BATTERY_CHANGED -> GlassVibeLiveManager.refresh(context)
                    }
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            runCatching {
                ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            }

            var audioCb: AudioManager.AudioPlaybackCallback? = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val cb = object : AudioManager.AudioPlaybackCallback() {
                    override fun onPlaybackConfigChanged(configs: MutableList<android.media.AudioPlaybackConfiguration>?) {
                        GlassVibeLiveManager.onExternalMediaChanged(context)
                    }
                }
                audioCb = cb
                runCatching { am?.registerAudioPlaybackCallback(cb, Handler(Looper.getMainLooper())) }
            }

            onDispose {
                runCatching { context.unregisterReceiver(receiver) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioCb != null) {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    runCatching { am?.unregisterAudioPlaybackCallback(audioCb) }
                }
            }
        }
    }

    val perfMode by ThemeManager.performanceMode.collectAsStateWithLifecycle()

    val needsLivePhysics = when (val overlay = overlayDestination) {
        is AppOverlayDestination.LiquidLab -> true
        is AppOverlayDestination.ThemeStudio -> false
        is AppOverlayDestination.Ambient -> false
        is AppOverlayDestination.QuickTools -> false
        is AppOverlayDestination.AiRemix -> false
        is AppOverlayDestination.GlassIcons -> false
        is AppOverlayDestination.ActiveGame -> overlay.game.usesSensors
        else -> {
            // None (and any restored placeholder) uses the tab/editor rule.
            activeEditingWidget != null || selectedTab == MainNavTab.HOME
        }
    }

    LaunchedEffect(isLifecycleStarted, needsLivePhysics, liquidViewModel) {
        liquidViewModel.onAppForegroundChanged(isLifecycleStarted && needsLivePhysics)
    }

    val liveState by GlassVibeLiveManager.liveState.collectAsStateWithLifecycle()
    val needsLiveTicker = isLifecycleStarted && (
        liveState.focusRunning ||
            liveState.stopwatchRunning ||
            liveState.focusJustCompleted ||
            (liveState.mediaPlaying && liveState.mediaProgress != null) ||
            !liveState.eventBannerText.isNullOrBlank() ||
            liveState.kind == LiveActivityKind.GAME
        )

    LaunchedEffect(isLifecycleStarted, dataVersion) {
        GlassVibeLiveManager.refresh(context)
    }

    LaunchedEffect(needsLiveTicker) {
        while (needsLiveTicker) {
            delay(1000L)
            GlassVibeLiveManager.refresh(context)
        }
    }

    // Deep-link handling for Ambient, home-screen game launchers, and widget instances
    LaunchedEffect(initialOpenAmbient, initialOpenQuickTool, initialOpenGameId, initialOpenAppWidgetId, initialOpenWidgetId) {
        if (initialOpenAmbient) {
            overlayDestination = AppOverlayDestination.Ambient
            onClearDeepLink()
        } else if (!initialOpenQuickTool.isNullOrBlank()) {
            overlayDestination = AppOverlayDestination.QuickTools(initialOpenQuickTool)
            onClearDeepLink()
        } else if (!initialOpenGameId.isNullOrBlank()) {
            GameRegistry.findById(initialOpenGameId)?.let { targetGame ->
                overlayDestination = AppOverlayDestination.ActiveGame(targetGame)
            }
            onClearDeepLink()
        } else if (initialOpenAppWidgetId != null && initialOpenAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val inst = GlassWidgetStore.getInstanceOrNull(context, initialOpenAppWidgetId)
            val targetWidget = inst?.let { WidgetCatalogRepository.findById(it.widgetId) }
                ?: initialOpenWidgetId?.let { WidgetCatalogRepository.findById(it) }
            if (targetWidget != null) {
                selectedTab = MainNavTab.DISCOVER
                overlayDestination = AppOverlayDestination.None
                activeEditingWidgetId = targetWidget.id
                activeEditingInstanceId = initialOpenAppWidgetId
                editingCustomizationOverride = inst?.customization
            }
            onClearDeepLink()
        } else if (!initialOpenWidgetId.isNullOrBlank()) {
            WidgetCatalogRepository.findById(initialOpenWidgetId)?.let { target ->
                selectedTab = MainNavTab.DISCOVER
                overlayDestination = AppOverlayDestination.None
                activeEditingWidgetId = target.id
                activeEditingInstanceId = null
                editingCustomizationOverride = null
            }
            onClearDeepLink()
        }
    }

    // Listen for real home-screen pin confirmations
    LaunchedEffect(Unit) {
        WidgetPinEventBus.events.collect { outcome ->
            WidgetPinEventBus.markConsumed(outcome)
            handlePinOutcome(outcome)
        }
    }

    fun startPinFlow(widget: WidgetItem, custom: WidgetCustomization) {
        UserPreferencesRepository.recordRecentWidget(context, widget.id)
        recentIds = UserPreferencesRepository.getRecentIds(context)
        when (val result = AppWidgetPinHelper.pinWidgetToHomeScreen(context, widget, custom)) {
            is PinRequestResult.AwaitingConfirmation -> {
                pinDialogState = PinDialogState.AwaitingConfirmation(
                    widget = widget,
                    providerLabel = AppWidgetPinHelper.getLauncherPickerLabel(widget.category)
                )
            }
            is PinRequestResult.UnsupportedLauncher -> {
                pinDialogState = PinDialogState.ManualGuide(widget, result.providerLabel, result.reason)
            }
            is PinRequestResult.Error -> {
                pinDialogState = PinDialogState.ManualGuide(
                    widget = widget,
                    providerLabel = AppWidgetPinHelper.getLauncherPickerLabel(widget.category),
                    reason = result.message
                )
            }
        }
    }

    fun openWidgetEditor(
        widget: WidgetItem,
        instanceId: Int? = null,
        overrideCustom: WidgetCustomization? = null
    ) {
        UserPreferencesRepository.recordRecentWidget(context, widget.id)
        recentIds = UserPreferencesRepository.getRecentIds(context)
        activeEditingWidgetId = widget.id
        activeEditingInstanceId = instanceId
        editingCustomizationOverride = overrideCustom
        HapticHelper.click(context)
    }

    fun toggleFavorite(widget: WidgetItem) {
        UserPreferencesRepository.toggleFavorite(context, widget.id)
        favoriteIds = UserPreferencesRepository.getFavoriteIds(context)
        HapticHelper.tick(context)
    }

    @Composable
    fun CurrentTabContent() {
        Crossfade(
            targetState = selectedTab,
            animationSpec = tween(durationMillis = if (perfMode == PerformanceMode.REDUCED_MOTION) 0 else 180),
            label = "main_tab_crossfade"
        ) { tab ->
            when (tab) {
                MainNavTab.HOME -> HomeScreen(
                    liquidViewModel = liquidViewModel,
                    liveSystemData = liveSystemData,
                    widgetCustomizations = widgetCustomizations,
                    favoriteIds = favoriteIds,
                    installedCount = installedInstances.size,
                    renderActions = renderActions,
                    onOpenWidgetEditor = { w -> openWidgetEditor(w) },
                    onToggleFavorite = ::toggleFavorite,
                    onPinWidget = { w, c -> HapticHelper.splash(context); startPinFlow(w, c) },
                    onOpenInstalledWidgets = {
                        installedInstances = GlassWidgetStore.getAllActiveInstances(context)
                        showInstalledManager = true
                    },
                    onOpenWidgetsCategory = { cat ->
                        selectedWidgetCategory = cat
                        selectedTab = MainNavTab.DISCOVER
                    },
                    onOpenThemeStudio = { overlayDestination = AppOverlayDestination.ThemeStudio },
                    onOpenLiquidLab = { overlayDestination = AppOverlayDestination.LiquidLab },
                    onOpenArcade = {
                        arcadeInitialSection = ArcadeHubSectionFilter.ALL
                        selectedTab = MainNavTab.ARCADE
                    },
                    onOpenAquaArcade = {
                        arcadeInitialSection = ArcadeHubSectionFilter.AQUA
                        selectedTab = MainNavTab.ARCADE
                    },
                    onOpenAmbient = { overlayDestination = AppOverlayDestination.Ambient },
                    onOpenAiRemix = { overlayDestination = AppOverlayDestination.AiRemix },
                    onOpenGame = { game -> overlayDestination = AppOverlayDestination.ActiveGame(game) }
                )

                MainNavTab.DISCOVER -> WidgetsLibraryScreen(
                    liquidViewModel = liquidViewModel,
                    liveSystemData = liveSystemData,
                    widgetCustomizations = widgetCustomizations,
                    favoriteIds = favoriteIds,
                    recentIds = recentIds,
                    installedCount = installedInstances.size,
                    selectedCategory = selectedWidgetCategory,
                    onSelectCategory = { selectedWidgetCategory = it },
                    renderActions = renderActions,
                    onOpenWidgetEditor = { w -> openWidgetEditor(w) },
                    onToggleFavorite = ::toggleFavorite,
                    onPinWidget = { w, c -> HapticHelper.splash(context); startPinFlow(w, c) },
                    onOpenInstalledWidgets = {
                        installedInstances = GlassWidgetStore.getAllActiveInstances(context)
                        showInstalledManager = true
                    },
                    onOpenGlassIcons = { overlayDestination = AppOverlayDestination.GlassIcons }
                )

                MainNavTab.ARCADE -> ArcadeHubScreen(
                    initialSectionFilter = arcadeInitialSection,
                    onLaunchGame = { game -> overlayDestination = AppOverlayDestination.ActiveGame(game) },
                    onPinGamesWidget = {
                        selectedWidgetCategory = WidgetCategory.GAMES
                        selectedTab = MainNavTab.DISCOVER
                    }
                )

                MainNavTab.STUDIO -> StudioScreen(
                    installedInstances = installedInstances,
                    widgetCustomizations = widgetCustomizations,
                    onOpenWidgetEditor = { w, instId, override -> openWidgetEditor(w, instId, override) },
                    onOpenInstalledManager = {
                        installedInstances = GlassWidgetStore.getAllActiveInstances(context)
                        showInstalledManager = true
                    },
                    onOpenThemeStudio = { overlayDestination = AppOverlayDestination.ThemeStudio },
                    onOpenLiquidLab = { overlayDestination = AppOverlayDestination.LiquidLab },
                    onOpenAmbient = { overlayDestination = AppOverlayDestination.Ambient },
                    onOpenAiRemix = { overlayDestination = AppOverlayDestination.AiRemix }
                )

                MainNavTab.PROFILE -> ProfileScreen(
                    liveSystemData = liveSystemData,
                    favoriteIds = favoriteIds,
                    installedCount = installedInstances.size,
                    onOpenWidgetEditor = { w -> openWidgetEditor(w) },
                    onOpenThemeStudio = { overlayDestination = AppOverlayDestination.ThemeStudio },
                    onOpenAmbient = { overlayDestination = AppOverlayDestination.Ambient }
                )
            }
        }
    }

    val accent = Color(activeTheme.primaryAccentArgb)
    val secondaryAccent = Color(activeTheme.secondaryAccentArgb)
    val navSelectedText = if (isDarkMode) Color.White else accent
    val navUnselectedText = secondaryAccent.copy(alpha = if (isDarkMode) 0.74f else 0.80f)

    when (val overlay = overlayDestination) {
        AppOverlayDestination.LiquidLab -> {
            BackHandler { overlayDestination = AppOverlayDestination.None }
            LiquidLabScreenBridge(liquidViewModel = liquidViewModel) {
                overlayDestination = AppOverlayDestination.None
            }
        }

        AppOverlayDestination.ThemeStudio -> {
            ThemeStudioScreen(onBack = { overlayDestination = AppOverlayDestination.None })
        }

        AppOverlayDestination.Ambient -> {
            AmbientScreen(
                liveSystemData = liveSystemData,
                onExit = { overlayDestination = AppOverlayDestination.None }
            )
        }

        is AppOverlayDestination.QuickTools -> {
            QuickToolsScreen(
                initialTool = overlay.tool,
                onBack = { overlayDestination = AppOverlayDestination.None }
            )
        }

        AppOverlayDestination.AiRemix -> {
            AiRemixStudioScreen(
                onBack = { overlayDestination = AppOverlayDestination.None },
                onOpenWidgetWithCustomization = { widget, remixedCustom ->
                    widgetCustomizations[widget.id] = remixedCustom
                    overlayDestination = AppOverlayDestination.None
                    openWidgetEditor(widget, null, remixedCustom)
                }
            )
        }

        AppOverlayDestination.GlassIcons -> {
            BackHandler { overlayDestination = AppOverlayDestination.None }
            GlassIconsScreen(onBack = { overlayDestination = AppOverlayDestination.None })
        }

        is AppOverlayDestination.ActiveGame -> {
            val physicsSnapshot by liquidViewModel.physicsState.collectAsStateWithLifecycle()
            GameSessionHost(
                game = overlay.game,
                physicsState = physicsSnapshot,
                onExit = { overlayDestination = AppOverlayDestination.None }
            )
        }

        AppOverlayDestination.None -> {
            if (selectedTab != MainNavTab.HOME) {
                BackHandler { selectedTab = MainNavTab.HOME }
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp
                if (useRail) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(88.dp)
                                .appleGlassSurface(
                                    cornerRadius = GlassTokens.RadiusHero,
                                    isDark = isDarkMode,
                                    accentTint = accent,
                                    elevation = 12.dp
                                )
                                .padding(vertical = 16.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(accent, secondaryAccent))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "GV",
                                    color = if (isDarkMode) Color(0xFF070707) else Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            MainNavTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) accent.copy(alpha = if (isDarkMode) 0.24f else 0.16f) else Color.Transparent,
                                    label = "rail_bg_${tab.name}"
                                )
                                val pillBorder by animateColorAsState(
                                    targetValue = if (selected) accent.copy(alpha = 0.55f) else Color.Transparent,
                                    label = "rail_border_${tab.name}"
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 56.dp)
                                        .clip(RoundedCornerShape(GlassTokens.RadiusTile))
                                        .background(pillBg)
                                        .border(GlassTokens.ThinStroke, pillBorder, RoundedCornerShape(GlassTokens.RadiusTile))
                                        .testTag("nav_tab_${tab.name.lowercase()}")
                                        .clickable(role = Role.Tab) {
                                            selectedTab = tab
                                            HapticHelper.tick(context)
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (selected) accent else navUnselectedText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        tab.label,
                                        color = if (selected) navSelectedText else navUnselectedText,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            CurrentTabContent()
                            GlassVibeLivePill(
                                onOpenAmbient = { overlayDestination = AppOverlayDestination.Ambient },
                                onResumeGame = { gid ->
                                    GameRegistry.findById(gid)?.let {
                                        overlayDestination = AppOverlayDestination.ActiveGame(it)
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 4.dp)
                            )
                        }
                    }
                } else {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 540.dp)
                                        .appleGlassSurface(
                                            cornerRadius = GlassTokens.RadiusPill,
                                            isDark = isDarkMode,
                                            accentTint = accent,
                                            surfaceAlpha = if (isDarkMode) 0.88f else 0.94f,
                                            elevation = 16.dp
                                        )
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MainNavTab.entries.forEach { tab ->
                                        val selected = selectedTab == tab
                                        val itemBg by animateColorAsState(
                                            targetValue = if (selected) {
                                                accent.copy(alpha = if (isDarkMode) 0.24f else 0.15f)
                                            } else Color.Transparent,
                                            label = "dock_bg_${tab.name}"
                                        )
                                        val itemBorder by animateColorAsState(
                                            targetValue = if (selected) accent.copy(alpha = 0.48f) else Color.Transparent,
                                            label = "dock_border_${tab.name}"
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(GlassTokens.RadiusPill))
                                                .background(itemBg)
                                                .border(GlassTokens.Hairline, itemBorder, RoundedCornerShape(GlassTokens.RadiusPill))
                                                .testTag("nav_tab_${tab.name.lowercase()}")
                                                .clickable(role = Role.Tab) {
                                                    selectedTab = tab
                                                    HapticHelper.tick(context)
                                                }
                                                .padding(vertical = 6.dp, horizontal = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (selected) accent else navUnselectedText,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                tab.label,
                                                color = if (selected) navSelectedText else navUnselectedText,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            CurrentTabContent()
                            GlassVibeLivePill(
                                onOpenAmbient = { overlayDestination = AppOverlayDestination.Ambient },
                                onResumeGame = { gid ->
                                    GameRegistry.findById(gid)?.let {
                                        overlayDestination = AppOverlayDestination.ActiveGame(it)
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Shared Customization Studio Sheet
    activeEditingWidget?.let { widget ->
        val instId = activeEditingInstanceId
        val currentCustom = editingCustomizationOverride
            ?: widgetCustomizations[widget.id]
            ?: widget.defaultCustomization
        val physicsSnapshot by liquidViewModel.physicsState.collectAsStateWithLifecycle()

        WidgetCustomizationSheet(
            widget = widget,
            customization = currentCustom,
            physicsState = physicsSnapshot,
            stateHolder = liquidViewModel.stateHolder,
            realSystemData = liveSystemData,
            editingAppWidgetId = instId,
            onCustomizationChange = { updated ->
                if (instId != null) {
                    editingCustomizationOverride = updated
                } else {
                    widgetCustomizations[widget.id] = updated
                }
            },
            onDismiss = {
                activeEditingWidgetId = null
                activeEditingInstanceId = null
                editingCustomizationOverride = null
            },
            isFavorite = widget.id in favoriteIds,
            onToggleFavorite = { toggleFavorite(widget) },
            onPinWidget = { pinnedItem, pinnedCustom ->
                startPinFlow(pinnedItem, pinnedCustom)
            },
            onSaveInstance = { appWidgetId, targetWidget, updatedCustom ->
                val savedOk = GlassWidgetStore.saveInstance(
                    context = context,
                    appWidgetId = appWidgetId,
                    widgetId = targetWidget.id,
                    customization = updatedCustom,
                    sync = true
                )
                val updatedOk = AppWidgetManager.getInstance(context)?.let { mgr ->
                    GlassWidgetFlowTicker.updateSingleWidget(context, mgr, appWidgetId, bypassCache = true)
                } ?: false
                installedInstances = GlassWidgetStore.getAllActiveInstances(context)
                savedOk && updatedOk
            },
            actions = renderActions
        )
    }

    if (showInstalledManager) {
        InstalledWidgetsModalSheet(
            installedInstances = installedInstances,
            onDismiss = { showInstalledManager = false },
            onSelectInstance = { item, inst ->
                showInstalledManager = false
                openWidgetEditor(item, inst.appWidgetId, inst.customization)
            }
        )
    }

    pinDialogState?.let { state ->
        PinStatusAlertDialog(state = state, onDismiss = { pinDialogState = null })
    }
}

@Composable
private fun LiquidLabScreenBridge(
    liquidViewModel: LiquidViewModel,
    onBack: () -> Unit
) {
    com.aagstudios.glassvibe.ui.screens.LiquidLabScreen(
        liquidViewModel = liquidViewModel,
        onBack = onBack
    )
}
