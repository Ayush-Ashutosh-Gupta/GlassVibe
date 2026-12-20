package com.aagstudios.glassvibe.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.Build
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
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
    val tintColor: Int = 0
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
            tintColor = tintColor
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
                        tintColor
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
    var appStyles by remember { mutableStateOf(GlassIconCustomizer.appStyles(context)) }
    var undoAvailable by remember { mutableStateOf(GlassIconCustomizer.canUndo(context)) }
    var query by rememberSaveable { mutableStateOf("") }
    var statusMessage by rememberSaveable { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) }
    val imageCache = remember { IconImageCache(ICON_IMAGE_CACHE_MAX_BYTES) }
    var iconsReady by remember { mutableStateOf(false) }

    // The app list loads labels only. Let the names draw once, then start icon work on the next frame.
    LaunchedEffect(appsLoaded) {
        if (appsLoaded) {
            withFrameNanos { }
            iconsReady = true
        }
    }

    fun reloadStyleState() {
        appStyles = GlassIconCustomizer.appStyles(context)
        undoAvailable = GlassIconCustomizer.canUndo(context)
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
        val currentPkg = selectedPackage
        if (currentPkg.isBlank() || loaded.none { it.packageName == currentPkg }) {
            val initialPkg = initial?.packageName
            val nextPkg = if (!initialPkg.isNullOrBlank() && loaded.any { it.packageName == initialPkg }) {
                initialPkg
            } else {
                loaded.firstOrNull()?.packageName.orEmpty()
            }
            selectedPackage = nextPkg
            if (perAppStyles) {
                selectedStyle = GlassIconCustomizer.styleForApp(context, nextPkg)
                    ?: GlassIconStyle.CLEAR_CRYSTAL
            }
        }
        reloadStyleState()
    }

    val filteredApps = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    LaunchedEffect(filteredApps, appsLoaded) {
        if (!appsLoaded) return@LaunchedEffect
        if (filteredApps.none { it.packageName == selectedPackage }) {
            val next = filteredApps.firstOrNull() ?: return@LaunchedEffect
            selectedPackage = next.packageName
            if (perAppStyles) {
                selectedStyle = GlassIconCustomizer.styleForApp(context, next.packageName)
                    ?: GlassIconStyle.CLEAR_CRYSTAL
            }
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
            shape = if (perAppStyles) IconShape.SQUIRCLE else selectedShape,
            sizePercent = if (perAppStyles) ShortcutConfig.MAX_SIZE_PERCENT else selectedSizePercent,
            tintColor = if (perAppStyles) 0 else selectedTint,
            showLabel = !perAppStyles && selectedShowLabel,
            labelFont = if (perAppStyles) LabelFont.SYSTEM else selectedLabelFont,
            labelColor = if (perAppStyles) 0 else selectedLabelColor
        )
    }
    val canConfirm = selectedConfig != null && (!perAppStyles || persistedSelectedStyle != null)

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
            } else if (!perAppStyles) {
                WidgetShortcutPreview(
                    packageName = selectedConfig?.packageName,
                    style = selectedStyle,
                    isDark = palette.isDark,
                    shape = selectedShape,
                    sizePercent = selectedSizePercent,
                    tintColor = selectedTint,
                    showLabel = selectedShowLabel,
                    label = selectedConfig?.label.orEmpty(),
                    labelFont = selectedLabelFont,
                    labelColor = selectedLabelColor,
                    size = 84.dp
                )
            } else {
                GlassIconPreview(
                    packageName = selectedConfig?.packageName,
                    style = selectedStyle,
                    isDark = palette.isDark,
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
                                selectedStyle = GlassIconStyle.CLEAR_CRYSTAL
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
                                if (app != null && GlassIconCustomizer.setAppStyle(context, app.packageName, style)) {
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
                    GlassIconPreview(
                        packageName = selectedConfig?.packageName,
                        style = style,
                        isDark = palette.isDark,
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

        if (!perAppStyles) {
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
                    selectedSizePercent = it.roundToInt()
                        .coerceIn(ShortcutConfig.MIN_SIZE_PERCENT, ShortcutConfig.MAX_SIZE_PERCENT)
                },
                valueRange = ShortcutConfig.MIN_SIZE_PERCENT.toFloat()..ShortcutConfig.MAX_SIZE_PERCENT.toFloat(),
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
                            statusMessage = ""
                        }
                    )
                }
            }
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

        if (perAppStyles) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val app = selectedApp
                        if (GlassIconCustomizer.undoAppStyleChange(context)) {
                            val restored = app?.let {
                                GlassIconCustomizer.styleForApp(context, it.packageName)
                            }
                            selectedStyle = restored ?: GlassIconStyle.CLEAR_CRYSTAL
                            reloadStyleState()
                            statusMessage = "Undid the last style change. GlassVibe Launcher shows the previous icons."
                        } else {
                            statusMessage = "Nothing to undo."
                        }
                    },
                    enabled = undoAvailable,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.chipSurface,
                        disabledContainerColor = palette.chipSurface
                    )
                ) {
                    Text(
                        "Undo Last",
                        color = if (undoAvailable) palette.textPrimary else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = {
                        if (GlassIconCustomizer.resetAllAppStyles(context)) {
                            selectedStyle = GlassIconStyle.CLEAR_CRYSTAL
                            reloadStyleState()
                            statusMessage = "All apps are back to normal icons in GlassVibe Launcher. Pinned shortcuts already on the home screen must be removed there."
                        } else {
                            statusMessage = "All apps already use their normal icons."
                        }
                    },
                    enabled = appStyles.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.chipSurface,
                        disabledContainerColor = palette.chipSurface
                    )
                ) {
                    Text(
                        "Normal Icons",
                        color = if (appStyles.isNotEmpty()) palette.textPrimary else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Undo restores normal icons in GlassVibe Launcher. Pinned shortcuts stay on the home screen until you remove them.",
                color = palette.textSecondary,
                fontSize = 10.sp
            )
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
                        statusMessage = if (GlassIconCustomizer.applyLauncherIcon(context, selectedStyle)) {
                            "GlassVibe icon switched to ${selectedStyle.label}. Check your home screen; it may need a moment to refresh."
                        } else {
                            "Could not switch the GlassVibe icon on this device."
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent)
                ) {
                    Text(
                        "GlassVibe Icon",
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
                Text(
                    text = "Icon: ${GlassIconCustomizer.selectedIconStyle(context).label}\n" +
                        "This app: ${persistedSelectedStyle?.label ?: if (perAppStyles) "Normal" else selectedStyle.label}",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    modifier = Modifier.weight(1f)
                )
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
                            selectedPackage = app.packageName
                            statusMessage = ""
                            if (perAppStyles) {
                                selectedStyle = appStyles[app.packageName] ?: GlassIconStyle.CLEAR_CRYSTAL
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                        text = if (query.isBlank()) "No installed apps found." else "No app matches \"$query\".",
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
                .height(50.dp),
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
            headerSubtitle = "A glass style for each app, with undo",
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
        val saved = GlassIconCustomizer.setAppStyle(appContext, config.packageName, config.style)
        if (!saved) {
            return@withContext "Could not save the style for ${config.label}."
        }
        val pinned = GlassIconCustomizer.pinRemadeShortcut(
            context = appContext,
            packageName = config.packageName,
            label = config.label,
            style = config.style
        )
        if (pinned) {
            "Confirm adding the ${config.label} shortcut. It opens the real app. ${config.label} uses ${config.style.label} in GlassVibe Launcher."
        } else {
            "This launcher does not support pinned shortcuts. Use GlassVibe Launcher to show ${config.label} with the ${config.style.label} icon."
        }
    }
}
