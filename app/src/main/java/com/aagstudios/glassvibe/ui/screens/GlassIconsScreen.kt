package com.aagstudios.glassvibe.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.launcher.GlassHomeActivity
import com.aagstudios.glassvibe.launcher.GlassIconCustomizer
import com.aagstudios.glassvibe.widgets.GlassIconsWidgetProvider
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.widgets.shared.ios.GlassIconStyle
import com.aagstudios.glassvibe.widgets.shared.ios.IosGlassIconRenderer
import com.aagstudios.glassvibe.widgets.shared.ios.IosKit
import com.aagstudios.glassvibe.widgets.shared.ios.ShortcutConfig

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
    val bitmap = remember(packageName, style, isDark, px) {
        IosGlassIconRenderer.renderToBitmap(context, packageName, style, isDark, px)
    }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "${style.label} glass icon",
        modifier = modifier.size(size)
    )
}

/**
 * Shared UI for Phase 7: installed launchable apps with search, selected app preview,
 * and the seven glass style tiles rendered with the real icon artwork.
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
    onClose: () -> Unit,
    onConfirm: (ShortcutConfig) -> String?
) {
    val context = LocalContext.current
    val apps = remember {
        RealSystemDataProvider.queryInstalledLaunchableApps(context)
    }
    var selectedPackage by remember(initial, apps) {
        mutableStateOf(
            initial?.packageName?.takeIf { pkg -> apps.any { it.packageName == pkg } }
                ?: apps.firstOrNull()?.packageName
                ?: ""
        )
    }
    var selectedStyle by remember(initial) {
        mutableStateOf(initial?.style ?: GlassIconStyle.CLEAR_CRYSTAL)
    }
    var query by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val filteredApps = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }
    val selectedApp: InstalledAppShortcut? = apps.firstOrNull { it.packageName == selectedPackage }
        ?: filteredApps.firstOrNull()
    val selectedConfig = selectedApp?.let {
        ShortcutConfig(packageName = it.packageName, label = it.label, style = selectedStyle)
    }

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
            GlassIconPreview(
                packageName = selectedConfig?.packageName,
                style = selectedStyle,
                isDark = palette.isDark,
                size = 84.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedConfig?.label ?: "No installed apps found",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = selectedStyle.label,
                    color = palette.primaryAccent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Pin as a home screen shortcut with this finished icon. It opens the real app.",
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
            GlassIconStyle.entries.forEach { style ->
                val isSel = style == selectedStyle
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
                            statusMessage = null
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
                    text = "Icon: ${GlassIconCustomizer.selectedIconStyle(context).label}\nStyle: ${selectedStyle.label}",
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
            items(filteredApps, key = { it.packageName }) { app ->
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
                            statusMessage = null
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassIconPreview(
                        packageName = app.packageName,
                        style = selectedStyle,
                        isDark = palette.isDark,
                        size = 40.dp
                    )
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
                }
            }
            if (filteredApps.isEmpty()) {
                item {
                    Text(
                        text = "No app matches \"$query\".",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            }
        }

        if (statusMessage != null) {
            Text(
                text = statusMessage ?: "",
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
                val cfg = selectedConfig ?: return@Button
                statusMessage = onConfirm(cfg)
            },
            enabled = selectedConfig != null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primaryAccent,
                disabledContainerColor = palette.chipSurface
            ),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Text(
                text = confirmLabel,
                color = if (palette.isDark) Color(0xFF070707) else Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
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
            headerSubtitle = "Widget: pick an app and one of 7 glass styles",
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

/** In-app Glass Icons screen: every installed app, 7 styles, pin to home screen. */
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
            headerSubtitle = "Finished app icons in 7 styles, no glass sheet",
            confirmLabel = "Pin Icon Shortcut",
            showLauncherActions = true,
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

private fun pinShortcut(context: Context, config: ShortcutConfig): String? {
    val installed = RealSystemDataProvider.queryInstalledLaunchableApps(context)
        .any { it.packageName == config.packageName } ||
        GlassIconCustomizer.launchIntentFor(context, config.packageName) != null
    if (!installed) {
        return "${config.label} is not installed or has no launchable screen."
    }
    val pinned = GlassIconCustomizer.pinRemadeShortcut(
        context = context,
        packageName = config.packageName,
        label = config.label,
        style = config.style
    )
    return if (pinned) {
        "Confirm adding the ${config.label} shortcut. Its icon is the full ${config.style.label} remake and opens the real app."
    } else {
        "This launcher does not support pinned shortcuts. Use GlassVibe Launcher to show ${config.label} with the remade icon."
    }
}
