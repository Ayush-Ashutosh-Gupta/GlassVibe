package com.aagstudios.glassvibe.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.app.ActivityManager
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.launcher.AppIconConfig
import com.aagstudios.glassvibe.launcher.GlassHomeActivity
import com.aagstudios.glassvibe.launcher.GlassIconCustomizer
import com.aagstudios.glassvibe.widgets.shared.ios.GlassIconStyle
import com.aagstudios.glassvibe.widgets.shared.ios.IconShape
import com.aagstudios.glassvibe.widgets.shared.ios.IosGlassIconRenderer
import com.aagstudios.glassvibe.widgets.shared.ios.IosKit
import com.aagstudios.glassvibe.widgets.shared.ios.LabelFont
import com.aagstudios.glassvibe.widgets.shared.ios.ShortcutConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val ICON_IMAGE_CACHE_MAX_BYTES = 6 * 1024 * 1024

private enum class AppSortMode(val label: String) {
    NAME("A-Z"),
    UNSTYLED_FIRST("Not styled first"),
    STYLED_FIRST("Styled first")
}

private val TINT_SWATCHES = listOf(
    0,
    0xFF4FC3F7.toInt(),
    0xFF7C4DFF.toInt(),
    0xFFFF6EC7.toInt(),
    0xFF4CAF50.toInt(),
    0xFFFFA726.toInt(),
    0xFFFF5252.toInt()
)

private val LABEL_SWATCHES = listOf(
    0,
    0xFFFFFFFF.toInt(),
    0xFF15122E.toInt(),
    0xFF4FC3F7.toInt(),
    0xFFFF6EC7.toInt(),
    0xFFFFD54F.toInt()
)

@Composable
private fun WidgetOptionLabel(text: String, palette: GlassUiPalette) {
    Text(
        text = text,
        color = palette.textSecondary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun OptionChip(
    text: String,
    selected: Boolean,
    palette: GlassUiPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.primaryAccent.copy(alpha = 0.28f) else palette.chipSurface)
            .border(
                1.dp,
                if (selected) palette.primaryAccent else palette.cardBorder,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = palette.textPrimary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun ColorSwatch(
    argb: Int,
    label: String,
    selected: Boolean,
    palette: GlassUiPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (argb != 0) Color(argb) else palette.chipSurface)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) palette.primaryAccent else palette.cardBorder,
                RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (argb == 0) {
            Text(
                text = if (label == "None") "None" else "Auto",
                color = palette.textSecondary,
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

private data class IconImageKey(
    val packageName: String?,
    val style: GlassIconStyle?,
    val isDark: Boolean,
    val sizePx: Int,
    val shape: IconShape = IconShape.SQUIRCLE,
    val tintColor: Int = 0,
    val cornerRadiusPercent: Int = 0
)

/** Bounded LRU cache of ready-to-draw icons for this screen, so scroll re-entry needs no work. */
private class IconImageCache(private val maxBytes: Int) {
    private class Entry(val bitmap: Bitmap, val image: ImageBitmap, val bytes: Int)

    private val entries = LinkedHashMap<IconImageKey, Entry>(16, 0.75f, true)
    private var totalBytes = 0

    @Synchronized
    fun get(key: IconImageKey): ImageBitmap? {
        val entry = entries[key] ?: return null
        if (entry.bitmap.isRecycled) {
            entries.remove(key)
            totalBytes -= entry.bytes
            return null
        }
        return entry.image
    }

    @Synchronized
    fun put(key: IconImageKey, bitmap: Bitmap): ImageBitmap {
        val bytes = try {
            bitmap.byteCount
        } catch (_: Exception) {
            0
        }
        if (bytes <= 0 || bytes > maxBytes) return bitmap.asImageBitmap()
        entries.remove(key)?.let { totalBytes -= it.bytes }
        val image = bitmap.asImageBitmap()
        entries[key] = Entry(bitmap, image, bytes)
        totalBytes += bytes
        val it = entries.entries.iterator()
        while (totalBytes > maxBytes && it.hasNext()) {
            val entry = it.next()
            if (entry.key == key) continue
            totalBytes -= entry.value.bytes
            it.remove()
        }
        return image
    }
}

private val LocalGlassIconImageCache = staticCompositionLocalOf<IconImageCache?> { null }
private val LocalGlassIconLoadingEnabled = compositionLocalOf { true }

/**
 * Returns a cached icon right away when one exists. Otherwise it loads asynchronously and
 * shows the call site's placeholder until the bitmap is ready.
 */
@Composable
private fun rememberGlassIconImage(
    key: IconImageKey,
    load: suspend () -> Bitmap?
): ImageBitmap? {
    val cache = LocalGlassIconImageCache.current
    val loadingEnabled = LocalGlassIconLoadingEnabled.current
    val cached = cache?.get(key)
    val image by produceState<ImageBitmap?>(initialValue = cached, key, loadingEnabled) {
        if (!loadingEnabled) return@produceState
        if (value != null) return@produceState
        val loaded = try {
            load()
        } catch (_: Exception) {
            null
        }
        value = if (loaded != null && !loaded.isRecycled) {
            cache?.put(key, loaded) ?: loaded.asImageBitmap()
        } else {
            null
        }
    }
    return image
}

/** Draws one real app icon remade as glass at [size] dp. */
@Composable
fun GlassIconPreview(
    packageName: String?,
    style: GlassIconStyle,
    isDark: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(16)
    val image = rememberGlassIconImage(
        key = IconImageKey(packageName, style, isDark, px),
        load = {
            withContext(Dispatchers.Default) {
                try {
                    IosGlassIconRenderer.renderToBitmap(
                        context.applicationContext,
                        packageName,
                        style,
                        isDark,
                        px
                    )
                } catch (_: Exception) {
                    null
                }
            }
        }
    )
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = "${style.label} glass icon",
            modifier = modifier.size(size)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape((size.value * 0.2237f).dp))
                .background(Color(0x22FFFFFF))
        )
    }
}

/** Home-screen widget preview: real app icon clipped to shape at the chosen size, plus label. */
@Composable
private fun WidgetShortcutPreview(
    packageName: String?,
    style: GlassIconStyle,
    isDark: Boolean,
    shape: IconShape,
    sizePercent: Int,
    tintColor: Int,
    cornerRadiusPercent: Int = 0,
    showLabel: Boolean,
    label: String,
    labelFont: LabelFont,
    labelColor: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(32)
    val image = rememberGlassIconImage(
        key = IconImageKey(
            packageName = packageName,
            style = style,
            isDark = isDark,
            sizePx = px,
            shape = shape,
            tintColor = tintColor,
            cornerRadiusPercent = cornerRadiusPercent
        ),
        load = {
            withContext(Dispatchers.Default) {
                try {
                    IosGlassIconRenderer.renderWidgetToBitmap(
                        context.applicationContext,
                        packageName,
                        style,
                        isDark,
                        shape,
                        px,
                        tintColor,
                        cornerRadiusPercent
                    )
                } catch (_: Exception) {
                    null
                }
            }
        }
    )
    val pct = sizePercent.coerceIn(ShortcutConfig.MIN_SIZE_PERCENT, ShortcutConfig.MAX_SIZE_PERCENT)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = "Widget icon preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(size * (pct / 100f))
                )
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            val textColor = when {
                ((labelColor ushr 24) and 0xFF) != 0 -> Color(labelColor or 0xFF000000.toInt())
                isDark -> Color.White
                else -> Color(0xFF15122E)
            }
            val family = when (labelFont) {
                LabelFont.SYSTEM, LabelFont.BOLD -> FontFamily.Default
                LabelFont.SERIF -> FontFamily.Serif
                LabelFont.MONO -> FontFamily.Monospace
            }
            Text(
                text = label.ifBlank { "Glass Icon" },
                color = textColor,
                fontFamily = family,
                fontWeight = if (labelFont == LabelFont.BOLD) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Draws the installed app's real launcher icon, with no glass restyle. */
@Composable
private fun RealAppIcon(
    packageName: String?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(16)
    val image = rememberGlassIconImage(
        key = IconImageKey(packageName, null, false, px),
        load = {
            if (packageName.isNullOrBlank()) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    try {
                        IosGlassIconRenderer.loadAppIcon(context.applicationContext, packageName, px)
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        }
    )
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = "Real app icon",
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape((size.value * 0.22f).dp))
                .background(Color(0x22FFFFFF))
        )
    }
}

/**
 * Shared UI for installed launchable apps with search, selected app preview,
 * and the seven glass style tiles rendered with the real icon artwork.
 *
 * When [perAppStyles] is true, styles are saved per package and can be undone.
 * The app list reloads on resume and when packages are installed or removed.
 */
@Composable
fun GlassIconsPickerContent(
    palette: GlassUiPalette,
    initial: ShortcutConfig?,
    headerTitle: String,
    headerSubtitle: String,
    confirmLabel: String,
    modifier: Modifier = Modifier,
    showLauncherActions: Boolean = false,
    perAppStyles: Boolean = false,
    onClose: () -> Unit,
    onConfirm: suspend (ShortcutConfig) -> String?
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<InstalledAppShortcut>>(emptyList()) }
    var appsLoaded by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var selectedPackage by rememberSaveable { mutableStateOf(initial?.packageName.orEmpty()) }
    var selectedStyle by rememberSaveable(
        stateSaver = Saver(
            save = { it.id },
            restore = { GlassIconStyle.fromId(it) ?: GlassIconStyle.CLEAR_CRYSTAL }
        )
    ) {
        mutableStateOf(initial?.style ?: GlassIconStyle.CLEAR_CRYSTAL)
    }
    var selectedShape by rememberSaveable(
        stateSaver = Saver(
            save = { it.id },
            restore = { IconShape.fromId(it) ?: IconShape.SQUIRCLE }
        )
    ) {
        mutableStateOf(initial?.shape ?: IconShape.SQUIRCLE)
    }
    var selectedSizePercent by rememberSaveable {
        mutableIntStateOf(
            (initial?.sizePercent ?: ShortcutConfig.MAX_SIZE_PERCENT)
                .coerceIn(ShortcutConfig.MIN_SIZE_PERCENT, ShortcutConfig.MAX_SIZE_PERCENT)
        )
    }
    var selectedTint by rememberSaveable { mutableIntStateOf(initial?.tintColor ?: 0) }
    var selectedCornerRadius by rememberSaveable { mutableIntStateOf(initial?.cornerRadiusPercent ?: 0) }
    var selectedShowLabel by rememberSaveable { mutableStateOf(initial?.showLabel ?: false) }
    var selectedLabelFont by rememberSaveable(
        stateSaver = Saver(
            save = { it.id },
            restore = { LabelFont.fromId(it) ?: LabelFont.SYSTEM }
        )
    ) {
        mutableStateOf(initial?.labelFont ?: LabelFont.SYSTEM)
    }
    var selectedLabelColor by rememberSaveable { mutableIntStateOf(initial?.labelColor ?: 0) }
    var appConfigs by remember { mutableStateOf(GlassIconCustomizer.appConfigs(context)) }
    var appStyles by remember { mutableStateOf(GlassIconCustomizer.appStyles(context)) }
    var undoAvailable by remember { mutableStateOf(GlassIconCustomizer.canUndo(context)) }
    var redoAvailable by remember { mutableStateOf(GlassIconCustomizer.canRedo(context)) }
    var historyEntries by remember { mutableStateOf(GlassIconCustomizer.history(context)) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var onlyNotStyled by rememberSaveable { mutableStateOf(false) }
    var sortModeIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectMode by rememberSaveable { mutableStateOf(false) }
    var selectedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }
    var statusMessage by rememberSaveable { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) }
    val imageCache = remember {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val maxBytes = if (am?.isLowRamDevice == true) {
            ICON_IMAGE_CACHE_MAX_BYTES / 3
        } else {
            ICON_IMAGE_CACHE_MAX_BYTES
        }
        IconImageCache(maxBytes)
    }
    var iconsReady by remember { mutableStateOf(false) }
    val pinButtonScale by animateFloatAsState(if (isConfirming) 0.96f else 1f, label = "pinScale")
    val sortMode = AppSortMode.entries.getOrElse(sortModeIndex) { AppSortMode.NAME }

    // The app list loads labels only. Let the names draw once, then start icon work on the next frame.
    LaunchedEffect(appsLoaded) {
        if (appsLoaded) {
            withFrameNanos { }
            iconsReady = true
        }
    }

    fun reloadStyleState() {
        appConfigs = GlassIconCustomizer.appConfigs(context)
        appStyles = appConfigs.mapValues { it.value.style }
        undoAvailable = GlassIconCustomizer.canUndo(context)
        redoAvailable = GlassIconCustomizer.canRedo(context)
        historyEntries = GlassIconCustomizer.history(context)
    }

    fun loadSelectionFor(packageName: String) {
        val cfg = GlassIconCustomizer.configForApp(context, packageName)
        selectedStyle = cfg?.style ?: GlassIconStyle.CLEAR_CRYSTAL
        selectedShape = cfg?.shape ?: IconShape.SQUIRCLE
        selectedSizePercent = (cfg?.sizePercent ?: ShortcutConfig.MAX_SIZE_PERCENT)
            .coerceIn(ShortcutConfig.MIN_SIZE_PERCENT, ShortcutConfig.MAX_SIZE_PERCENT)
        selectedTint = cfg?.tintColor ?: 0
        selectedCornerRadius = cfg?.cornerRadiusPercent ?: 0
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    DisposableEffect(Unit) {
        val appContext = context.applicationContext
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                refreshTick++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                appContext.registerReceiver(receiver, filter)
            }
        } catch (_: Exception) {
        }
        onDispose {
            try { appContext.unregisterReceiver(receiver) } catch (_: Exception) {}
        }
    }

    LaunchedEffect(refreshTick) {
        val loaded = withContext(Dispatchers.IO) {
            RealSystemDataProvider.queryInstalledLaunchableApps(
                context = context.applicationContext,
                includeSelf = perAppStyles
            )
        }
        apps = loaded
        appsLoaded = true
        if (perAppStyles) {
            val installed = loaded.mapTo(HashSet()) { it.packageName }
            for (pkg in GlassIconCustomizer.appConfigs(context).keys) {
                if (pkg != context.packageName && pkg !in installed) {
                    GlassIconCustomizer.removeApp(context, pkg)
                }
            }
        }
        val currentPkg = selectedPackage
        if (currentPkg.isBlank() || loaded.none { it.packageName == currentPkg }) {
            val initialPkg = initial?.packageName
            val nextPkg = if (!initialPkg.isNullOrBlank() && loaded.any { it.packageName == initialPkg }) {
                initialPkg
            } else {
                loaded.firstOrNull()?.packageName.orEmpty()
            }
            selectedPackage = nextPkg
            if (perAppStyles) loadSelectionFor(nextPkg)
        }
        reloadStyleState()
    }

    val filteredApps = remember(apps, query, onlyNotStyled, sortMode, appConfigs) {
        val q = query.trim().lowercase()
        var list = if (q.isEmpty()) apps else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
        if (onlyNotStyled) list = list.filter { !appConfigs.containsKey(it.packageName) }
        when (sortMode) {
            AppSortMode.NAME -> list.sortedBy { it.label.lowercase() }
            AppSortMode.UNSTYLED_FIRST -> list.sortedWith(
                compareBy<InstalledAppShortcut> { appConfigs.containsKey(it.packageName) }
                    .thenBy { it.label.lowercase() }
            )
            AppSortMode.STYLED_FIRST -> list.sortedWith(
                compareByDescending<InstalledAppShortcut> { appConfigs.containsKey(it.packageName) }
                    .thenBy { it.label.lowercase() }
            )
        }
    }

    LaunchedEffect(filteredApps, appsLoaded, onlyNotStyled, query) {
        if (!appsLoaded) return@LaunchedEffect
        if (filteredApps.none { it.packageName == selectedPackage }) {
            val next = filteredApps.firstOrNull() ?: return@LaunchedEffect
            selectedPackage = next.packageName
            if (perAppStyles) loadSelectionFor(next.packageName)
        }
    }

    val selectedApp: InstalledAppShortcut? = apps.firstOrNull { it.packageName == selectedPackage }
        ?: filteredApps.firstOrNull()
    val persistedSelectedStyle: GlassIconStyle? = selectedApp?.packageName?.let { appStyles[it] }
    val showsNormalIcon = perAppStyles && selectedApp != null && persistedSelectedStyle == null
    val selectedConfig = selectedApp?.let {
        ShortcutConfig(
            packageName = it.packageName,
            label = it.label,
            style = selectedStyle,
            shape = selectedShape,
            sizePercent = selectedSizePercent,
            tintColor = selectedTint,
            showLabel = !perAppStyles && selectedShowLabel,
            labelFont = if (perAppStyles) LabelFont.SYSTEM else selectedLabelFont,
            labelColor = if (perAppStyles) 0 else selectedLabelColor,
            cornerRadiusPercent = selectedCornerRadius
        )
    }
    val canConfirm = selectedConfig != null && (!perAppStyles || persistedSelectedStyle != null)
    val selectedFullConfig = AppIconConfig(
        style = selectedStyle,
        shape = selectedShape,
        sizePercent = selectedSizePercent,
        tintColor = selectedTint,
        cornerRadiusPercent = selectedCornerRadius
    )
    val persistPerApp: (AppIconConfig) -> Unit = { cfg ->
        if (perAppStyles) {
            val app = selectedApp
            if (app != null && GlassIconCustomizer.configForApp(context, app.packageName) != null) {
                GlassIconCustomizer.setAppConfig(context, app.packageName, cfg)
                reloadStyleState()
            }
        }
    }
    val savePerAppConfig: () -> Unit = { persistPerApp(selectedFullConfig) }

    CompositionLocalProvider(
        LocalGlassIconImageCache provides imageCache,
        LocalGlassIconLoadingEnabled provides iconsReady
    ) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary
                    )
                }
                Column {
                    Text(
                        text = headerTitle,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = headerSubtitle,
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textPrimary)
            }
        }

        // Selected icon + style preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(palette.cardSurface)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (showsNormalIcon) {
                RealAppIcon(packageName = selectedApp?.packageName, size = 84.dp)
            } else {
                WidgetShortcutPreview(
                    packageName = selectedConfig?.packageName,
                    style = selectedStyle,
                    isDark = palette.isDark,
                    shape = selectedShape,
                    sizePercent = selectedSizePercent,
                    tintColor = selectedTint,
                    cornerRadiusPercent = selectedCornerRadius,
                    showLabel = !perAppStyles && selectedShowLabel,
                    label = selectedConfig?.label.orEmpty(),
                    labelFont = selectedLabelFont,
                    labelColor = selectedLabelColor,
                    size = 84.dp
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedConfig?.label ?: if (appsLoaded) {
                        "No installed apps found"
                    } else {
                        "Loading installed apps..."
                    },
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (showsNormalIcon) "Normal icon (no glass style)" else selectedStyle.label,
                    color = if (showsNormalIcon) palette.textSecondary else palette.primaryAccent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (perAppStyles) {
                        "Pick a glass style for this app. Pin a shortcut that opens the real app."
                    } else {
                        "Pin as a home screen shortcut with this finished icon. It opens the real app."
                    },
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "GLASS STYLE",
            color = palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (perAppStyles) {
                val isNormalSelected = selectedApp != null && persistedSelectedStyle == null
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isNormalSelected) palette.primaryAccent.copy(alpha = 0.28f) else palette.chipSurface)
                        .border(
                            1.dp,
                            if (isNormalSelected) palette.primaryAccent else palette.cardBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            val app = selectedApp ?: return@clickable
                            selectedPackage = app.packageName
                            selectedStyle = GlassIconStyle.CLEAR_CRYSTAL
                            val cleared = GlassIconCustomizer.clearAppStyle(context, app.packageName)
                            if (cleared) {
                                loadSelectionFor(app.packageName)
                                reloadStyleState()
                                statusMessage = "${app.label} now uses its normal icon in GlassVibe Launcher. Pinned shortcuts stay until you remove them."
                            } else {
                                statusMessage = "${app.label} already uses its normal icon."
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RealAppIcon(packageName = selectedApp?.packageName, size = 46.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Normal",
                        color = palette.textPrimary,
                        fontSize = 10.sp,
                        fontWeight = if (isNormalSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
            GlassIconStyle.entries.forEach { style ->
                val isSel = if (perAppStyles) {
                    persistedSelectedStyle == style
                } else {
                    style == selectedStyle
                }
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSel) palette.primaryAccent.copy(alpha = 0.28f) else palette.chipSurface)
                        .border(
                            1.dp,
                            if (isSel) palette.primaryAccent else palette.cardBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            selectedStyle = style
                            if (perAppStyles) {
                                val app = selectedApp
                                if (app != null) selectedPackage = app.packageName
                                if (app != null && GlassIconCustomizer.setAppConfig(
                                        context,
                                        app.packageName,
                                        AppIconConfig(
                                            style = style,
                                            shape = selectedShape,
                                            sizePercent = selectedSizePercent,
                                            tintColor = selectedTint,
                                            cornerRadiusPercent = selectedCornerRadius
                                        )
                                    )
                                ) {
                                    reloadStyleState()
                                    statusMessage = "${app.label} now uses ${style.label} in GlassVibe Launcher."
                                } else if (app == null) {
                                    statusMessage = "Pick an installed app first."
                                }
                            } else {
                                statusMessage = ""
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WidgetShortcutPreview(
                        packageName = selectedConfig?.packageName,
                        style = style,
                        isDark = palette.isDark,
                        shape = if (perAppStyles && persistedSelectedStyle == null) IconShape.SQUIRCLE else selectedShape,
                        sizePercent = if (perAppStyles && persistedSelectedStyle == null) ShortcutConfig.MAX_SIZE_PERCENT else selectedSizePercent,
                        tintColor = if (perAppStyles && persistedSelectedStyle == null) 0 else selectedTint,
                        cornerRadiusPercent = if (perAppStyles && persistedSelectedStyle == null) 0 else selectedCornerRadius,
                        showLabel = false,
                        label = "",
                        labelFont = LabelFont.SYSTEM,
                        labelColor = 0,
                        size = 46.dp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = style.label,
                        color = palette.textPrimary,
                        fontSize = 10.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        if (!perAppStyles || persistedSelectedStyle != null) {
            Spacer(Modifier.height(10.dp))
            WidgetOptionLabel("SHAPE", palette)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconShape.entries.forEach { shape ->
                    OptionChip(
                        text = shape.label,
                        selected = selectedShape == shape,
                        palette = palette,
                        onClick = {
                            selectedShape = shape
                            persistPerApp(selectedFullConfig.copy(shape = shape))
                            statusMessage = ""
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetOptionLabel("ICON SIZE", palette)
                Text(
                    text = "${selectedSizePercent}%",
                    color = palette.primaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = selectedSizePercent.toFloat(),
                onValueChange = {
                    val next = it.roundToInt()
                        .coerceIn(ShortcutConfig.MIN_SIZE_PERCENT, ShortcutConfig.MAX_SIZE_PERCENT)
                    selectedSizePercent = next
                    persistPerApp(selectedFullConfig.copy(sizePercent = next))
                },
                valueRange = ShortcutConfig.MIN_SIZE_PERCENT.toFloat()..ShortcutConfig.MAX_SIZE_PERCENT.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = palette.primaryAccent,
                    activeTrackColor = palette.primaryAccent,
                    inactiveTrackColor = palette.chipSurface
                ),
                modifier = Modifier.fillMaxWidth().height(30.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetOptionLabel("CORNER RADIUS", palette)
                Text(
                    text = "${selectedCornerRadius}%",
                    color = palette.primaryAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = selectedCornerRadius.toFloat(),
                onValueChange = {
                    val next = it.roundToInt().coerceIn(0, 100)
                    selectedCornerRadius = next
                    persistPerApp(selectedFullConfig.copy(cornerRadiusPercent = next))
                },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.primaryAccent,
                    activeTrackColor = palette.primaryAccent,
                    inactiveTrackColor = palette.chipSurface
                ),
                modifier = Modifier.fillMaxWidth().height(30.dp)
            )
            WidgetOptionLabel("TINT", palette)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TINT_SWATCHES.forEachIndexed { index, tint ->
                    ColorSwatch(
                        argb = tint,
                        label = if (index == 0) "None" else "Tint $index",
                        selected = selectedTint == tint,
                        palette = palette,
                        onClick = {
                            selectedTint = tint
                            persistPerApp(selectedFullConfig.copy(tintColor = tint))
                            statusMessage = ""
                        }
                    )
                }
            }
            if (!perAppStyles) {
            Spacer(Modifier.height(8.dp))
            WidgetOptionLabel("LABEL", palette)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OptionChip(
                    text = if (selectedShowLabel) "Label: On" else "Label: Off",
                    selected = selectedShowLabel,
                    palette = palette,
                    onClick = {
                        selectedShowLabel = !selectedShowLabel
                        statusMessage = ""
                    }
                )
                if (selectedShowLabel) {
                    LabelFont.entries.forEach { font ->
                        OptionChip(
                            text = font.label,
                            selected = selectedLabelFont == font,
                            palette = palette,
                            onClick = { selectedLabelFont = font }
                        )
                    }
                }
            }
            if (selectedShowLabel) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LABEL_SWATCHES.forEachIndexed { index, color ->
                        ColorSwatch(
                            argb = color,
                            label = if (index == 0) "Auto label colour" else "Label colour $index",
                            selected = selectedLabelColor == color,
                            palette = palette,
                            onClick = { selectedLabelColor = color }
                        )
                    }
                }
            }
            }
        }

        if (perAppStyles) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val smallButtonModifier = Modifier.weight(1f)
                Button(
                    onClick = {
                        val app = selectedApp
                        if (GlassIconCustomizer.undoAppStyleChange(context)) {
                            if (app != null) loadSelectionFor(app.packageName)
                            reloadStyleState()
                            statusMessage = "Undid the last icon change."
                        } else {
                            statusMessage = "Nothing to undo."
                        }
                    },
                    enabled = undoAvailable,
                    modifier = smallButtonModifier,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.chipSurface,
                        disabledContainerColor = palette.chipSurface
                    )
                ) {
                    Text(
                        "Undo",
                        color = if (undoAvailable) palette.textPrimary else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = {
                        val app = selectedApp
                        if (GlassIconCustomizer.redoAppStyleChange(context)) {
                            if (app != null) loadSelectionFor(app.packageName)
                            reloadStyleState()
                            statusMessage = "Redid the last icon change."
                        } else {
                            statusMessage = "Nothing to redo."
                        }
                    },
                    enabled = redoAvailable,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.chipSurface,
                        disabledContainerColor = palette.chipSurface
                    )
                ) {
                    Text(
                        "Redo",
                        color = if (redoAvailable) palette.textPrimary else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = {
                        val app = selectedApp
                        if (app != null && GlassIconCustomizer.clearAppStyle(context, app.packageName)) {
                            loadSelectionFor(app.packageName)
                            reloadStyleState()
                            statusMessage = "${app.label} is back to its original icon."
                        } else {
                            statusMessage = "This app already uses its original icon."
                        }
                    },
                    enabled = persistedSelectedStyle != null,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.chipSurface,
                        disabledContainerColor = palette.chipSurface
                    )
                ) {
                    Text(
                        "Reset App",
                        color = if (persistedSelectedStyle != null) palette.textPrimary else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        if (GlassIconCustomizer.resetAllAppStyles(context)) {
                            val app = selectedApp
                            if (app != null) loadSelectionFor(app.packageName)
                            reloadStyleState()
                            statusMessage = "All apps are back to their original icons. Pinned shortcuts stay on the home screen until you remove them."
                        } else {
                            statusMessage = "All apps already use their original icons."
                        }
                    },
                    enabled = appStyles.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.chipSurface,
                        disabledContainerColor = palette.chipSurface
                    )
                ) {
                    Text(
                        "Reset All",
                        color = if (appStyles.isNotEmpty()) palette.textPrimary else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = { showHistory = !showHistory },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showHistory) palette.primaryAccent.copy(alpha = 0.25f) else palette.chipSurface
                    )
                ) {
                    Text(
                        "History (${historyEntries.size})",
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            AnimatedVisibility(visible = showHistory) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.chipSurface)
                        .padding(8.dp)
                        .height(84.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (historyEntries.isEmpty()) {
                        Text("No icon changes yet.", color = palette.textSecondary, fontSize = 10.sp)
                    } else {
                        historyEntries.forEachIndexed { index, entry ->
                            Text(
                                text = entry,
                                color = if (index == 0) palette.textPrimary else palette.textSecondary,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showLauncherActions) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        statusMessage = try {
                            context.startActivity(Intent(context, GlassHomeActivity::class.java))
                            "Opening GlassVibe Launcher. Tap any icon to open the real app."
                        } catch (_: Exception) {
                            "Could not open GlassVibe Launcher."
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.chipSurface)
                ) {
                    Text("Open Launcher", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        val json = GlassIconCustomizer.exportPackJson(context)
                        if (json.isBlank()) {
                            statusMessage = "Style at least one app first, then share the pack."
                        } else {
                            statusMessage = try {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "GlassVibe icon pack")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(share, "Share GlassVibe icon pack"))
                                "Choose an app to send the icon pack. GlassVibe's own icon never changes."
                            } catch (_: Exception) {
                                "Could not open the share sheet on this device."
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                ) {
                    Text(
                        "Share Icon Pack",
                        color = if (palette.isDark) Color(0xFF070707) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        statusMessage = try {
                            context.startActivity(GlassIconCustomizer.homeSettingsIntent())
                            "Choose GlassVibe as your default home app. Switch back any time from here."
                        } catch (_: Exception) {
                            "Open system settings > Home app to choose GlassVibe."
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.chipSurface)
                ) {
                    Text("Default Home App", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        if (text.isBlank()) {
                            statusMessage = "Copy a GlassVibe icon pack text first, then tap Apply Pack."
                        } else {
                            val installed = apps.map { it.packageName }.toSet()
                            val applied = GlassIconCustomizer.applyPackJson(context, text, installed)
                            if (applied > 0) {
                                reloadStyleState()
                                selectedApp?.let { loadSelectionFor(it.packageName) }
                                statusMessage = "Applied the icon pack to $applied ${if (applied == 1) "app" else "apps"}."
                            } else {
                                statusMessage = "No matching apps were found in that icon pack."
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.chipSurface)
                ) {
                    Text("Apply Pack", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.chipSurface)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search apps",
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search installed apps",
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    cursorBrush = SolidColor(palette.primaryAccent),
                    textStyle = TextStyle(color = palette.textPrimary, fontSize = 13.sp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            IconButton(
                onClick = {
                    refreshTick++
                    statusMessage = "Refreshed installed apps."
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh installed apps",
                    tint = palette.primaryAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OptionChip(
                text = if (onlyNotStyled) "Not styled yet: On" else "Not styled yet",
                selected = onlyNotStyled,
                palette = palette,
                onClick = { onlyNotStyled = !onlyNotStyled }
            )
            AppSortMode.entries.forEachIndexed { index, mode ->
                OptionChip(
                    text = mode.label,
                    selected = sortModeIndex == index,
                    palette = palette,
                    onClick = { sortModeIndex = index }
                )
            }
            if (perAppStyles) {
                OptionChip(
                    text = if (selectMode) "Select: On" else "Select multiple",
                    selected = selectMode,
                    palette = palette,
                    onClick = {
                        selectMode = !selectMode
                        if (!selectMode) selectedPackages = emptySet()
                    }
                )
            }
        }

        if (selectMode) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tap apps to select them. Apply uses the current preview: ${selectedStyle.label}.",
                color = palette.textSecondary,
                fontSize = 10.sp
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        val count = selectedPackages.size
                        val applied = GlassIconCustomizer.applyConfigToApps(
                            context,
                            selectedPackages.toList(),
                            selectedFullConfig
                        )
                        selectedPackages = emptySet()
                        selectMode = false
                        reloadStyleState()
                        statusMessage = if (applied) {
                            "Applied ${selectedStyle.label} to $count ${if (count == 1) "app" else "apps"}."
                        } else {
                            "Could not apply the style."
                        }
                    },
                    enabled = selectedPackages.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryAccent,
                        disabledContainerColor = palette.chipSurface
                    )
                ) {
                    Text(
                        "Apply to ${selectedPackages.size} selected",
                        color = if (selectedPackages.isNotEmpty()) {
                            if (palette.isDark) Color(0xFF070707) else Color.White
                        } else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = {
                        val count = apps.size
                        val applied = GlassIconCustomizer.applyConfigToApps(
                            context,
                            apps.map { it.packageName },
                            selectedFullConfig
                        )
                        selectMode = false
                        selectedPackages = emptySet()
                        reloadStyleState()
                        statusMessage = if (applied) {
                            "Applied ${selectedStyle.label} to all $count apps."
                        } else {
                            "Could not apply the style."
                        }
                    },
                    enabled = apps.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.chipSurface,
                        disabledContainerColor = palette.chipSurface
                    )
                ) {
                    Text(
                        "Apply to All Apps",
                        color = if (apps.isNotEmpty()) palette.textPrimary else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = {
                        selectMode = false
                        selectedPackages = emptySet()
                    },
                    modifier = Modifier,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.chipSurface)
                ) {
                    Text("Clear", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(
                items = filteredApps,
                key = { it.packageName },
                contentType = { "installed-app" }
            ) { app ->
                val isSel = app.packageName == selectedApp?.packageName
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSel) palette.primaryAccent.copy(alpha = 0.18f) else palette.cardSurface)
                        .border(
                            1.dp,
                            if (isSel) palette.primaryAccent else palette.cardBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            if (selectMode) {
                                selectedPackages = if (app.packageName in selectedPackages) {
                                    selectedPackages - app.packageName
                                } else {
                                    selectedPackages + app.packageName
                                }
                            } else {
                                selectedPackage = app.packageName
                                statusMessage = ""
                                if (perAppStyles) loadSelectionFor(app.packageName)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectMode) {
                        if (app.packageName in selectedPackages) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                    RealAppIcon(packageName = app.packageName, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.packageName,
                            color = palette.textSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (perAppStyles) {
                        val chosen = appStyles[app.packageName]
                        Text(
                            text = chosen?.label ?: "Normal",
                            color = if (chosen != null) palette.primaryAccent else palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
            if (filteredApps.isEmpty()) {
                item {
                    Text(
                        text = when {
                            query.isNotBlank() -> "No app matches \"$query\"."
                            onlyNotStyled -> "Every installed app is styled. Turn off \"Not styled yet\" to see them all."
                            else -> "No installed apps found."
                        },
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            }
        }

        if (statusMessage.isNotEmpty()) {
            Text(
                text = statusMessage,
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            )
        }

        Text(
            text = IosKit.CREDIT_TEXT,
            color = palette.textSecondary,
            fontSize = 10.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
        )

        Button(
            onClick = {
                if (isConfirming) return@Button
                val cfg = selectedConfig ?: return@Button
                selectedPackage = cfg.packageName
                isConfirming = true
                scope.launch {
                    val message = try {
                        onConfirm(cfg)
                    } catch (_: Exception) {
                        "Could not pin the shortcut. Try again."
                    } finally {
                        isConfirming = false
                    }
                    statusMessage = message.orEmpty()
                    reloadStyleState()
                }
            },
            enabled = canConfirm && !isConfirming,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .height(50.dp)
                .scale(pinButtonScale),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primaryAccent,
                disabledContainerColor = palette.chipSurface,
                disabledContentColor = palette.textSecondary
            ),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Text(
                text = if (isConfirming) "Pinning shortcut..." else confirmLabel,
                color = if (canConfirm) {
                    if (palette.isDark) Color(0xFF070707) else Color.White
                } else {
                    palette.textSecondary
                },
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
    }
}

/** Full-screen host used by the widget configure activity for GlassIconsWidgetProvider. */
@Composable
fun GlassIconsConfigureHost(
    palette: GlassUiPalette,
    initial: ShortcutConfig?,
    onCancel: () -> Unit,
    onConfirm: (ShortcutConfig) -> Unit
) {
    val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(activeTheme.backgroundTopArgb),
                        Color(activeTheme.backgroundMidArgb),
                        Color(activeTheme.backgroundBottomArgb)
                    )
                )
            )
    ) {
        GlassIconsPickerContent(
            palette = palette,
            initial = initial,
            headerTitle = "Glass App Icon",
            headerSubtitle = "Widget: real app icon, shape, size, glass style, tint, label",
            confirmLabel = "Save & Place Widget",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            onClose = onCancel,
            onConfirm = { config ->
                onConfirm(config)
                null
            }
        )
    }
}

/** In-app Glass Icons screen: every installed app, real icons, per-app style, undo, pin shortcut. */
@Composable
fun GlassIconsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val palette = rememberGlassUiPalette()
    val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(activeTheme.backgroundTopArgb),
                        Color(activeTheme.backgroundMidArgb),
                        Color(activeTheme.backgroundBottomArgb)
                    )
                )
            )
    ) {
        GlassIconsPickerContent(
            palette = palette,
            initial = null,
            headerTitle = "Glass Icons",
            headerSubtitle = "Pick an app, pick a glass style, pin it",
            confirmLabel = "Pin Icon Shortcut",
            showLauncherActions = true,
            perAppStyles = true,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            onClose = onBack,
            onConfirm = { config ->
                pinShortcut(context, config)
            }
        )
    }
}

private suspend fun pinShortcut(context: Context, config: ShortcutConfig): String? {
    val appContext = context.applicationContext
    return withContext(Dispatchers.IO) {
        val installed = GlassIconCustomizer.launchIntentFor(appContext, config.packageName) != null
        if (!installed) {
            return@withContext "${config.label} is not installed or has no launchable screen."
        }
        val savedConfig = AppIconConfig(
            style = config.style,
            shape = config.shape,
            sizePercent = config.sizePercent,
            tintColor = config.tintColor,
            cornerRadiusPercent = config.cornerRadiusPercent
        ).normalized()
        val saved = GlassIconCustomizer.setAppConfig(appContext, config.packageName, savedConfig)
        if (!saved) {
            return@withContext "Could not save the style for ${config.label}."
        }
        val pinned = GlassIconCustomizer.pinRemadeShortcut(
            context = appContext,
            packageName = config.packageName,
            label = config.label,
            config = savedConfig
        )
        if (pinned) {
            "Confirm adding the ${config.label} shortcut. It opens the real app. ${config.label} uses ${config.style.label} in GlassVibe Launcher."
        } else {
            "This launcher does not support pinned shortcuts. Use GlassVibe Launcher to show ${config.label} with the ${config.style.label} icon, or add the 1x1 Glass Icon widget."
        }
    }
}
