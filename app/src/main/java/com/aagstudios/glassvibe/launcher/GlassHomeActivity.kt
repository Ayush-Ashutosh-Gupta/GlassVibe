package com.aagstudios.glassvibe.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.aagstudios.glassvibe.model.InstalledAppShortcut
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.RealSystemDataProvider
import com.aagstudios.glassvibe.widgets.shared.ios.GlassIconStyle
import com.aagstudios.glassvibe.widgets.shared.ios.IosGlassIconRenderer
import com.aagstudios.glassvibe.widgets.shared.ios.IosKit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Optional lightweight home screen. It shows installed apps with their saved glass style,
 * or their normal icon when no style is saved, and opens the real apps when tapped. The user
 * chooses it as default home and can switch back from the top bar or system settings.
 */
class GlassHomeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GlassHomeScreen()
        }
    }
}

@Composable
private fun GlassHomeScreen() {
    val context = LocalContext.current
    val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var appStyles by remember { mutableStateOf(GlassIconCustomizer.appStyles(context)) }
    var apps by remember { mutableStateOf<List<InstalledAppShortcut>>(emptyList()) }
    var query by rememberSaveable { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refresh++
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    DisposableEffect(Unit) {
        val appContext = context.applicationContext
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                refresh++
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

    LaunchedEffect(refresh) {
        apps = withContext(Dispatchers.IO) {
            RealSystemDataProvider.queryInstalledLaunchableApps(context.applicationContext)
        }
        appStyles = GlassIconCustomizer.appStyles(context)
    }

    // A home screen stays put when the user presses Back.
    BackHandler(enabled = true) { }

    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }
    val dockApps = remember(apps) { apps.take(4) }

    val bg = Brush.verticalGradient(
        listOf(
            Color(activeTheme.backgroundTopArgb),
            Color(activeTheme.backgroundMidArgb),
            Color(activeTheme.backgroundBottomArgb)
        )
    )
    val glassCard = Color(0x22FFFFFF)
    val glassBorder = Color(0x44FFFFFF)
    val textPrimary = Color.White
    val textSecondary = Color(0xCCFFFFFF)

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = IosKit.CREDIT_TEXT.take(11),
                    color = textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f)
                )
                GlassPillButton(
                    label = "Default home",
                    textColor = textPrimary,
                    card = glassCard,
                    border = glassBorder
                ) {
                    try { context.startActivity(GlassIconCustomizer.homeSettingsIntent()) } catch (_: Exception) {}
                }
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(glassCard)
                    .border(1.dp, glassBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (query.isEmpty()) {
                    Text("Search apps", color = textSecondary, fontSize = 13.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    cursorBrush = SolidColor(Color.White),
                    textStyle = TextStyle(color = textPrimary, fontSize = 13.sp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val allAppsStyle = if (
                    apps.isNotEmpty() &&
                    apps.all { appStyles[it.packageName] != null } &&
                    apps.map { appStyles[it.packageName] }.distinct().size == 1
                ) {
                    appStyles[apps.first().packageName]
                } else {
                    null
                }
                GlassIconStyle.entries.forEach { s ->
                    val selected = s == allAppsStyle
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0x88FFFFFF) else glassCard)
                            .border(1.dp, if (selected) Color.White else glassBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                if (apps.isNotEmpty() &&
                                    GlassIconCustomizer.applyStyleToAllApps(
                                        context,
                                        apps.map { it.packageName },
                                        s
                                    )
                                ) {
                                    appStyles = GlassIconCustomizer.appStyles(context)
                                }
                            }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = s.label.split(" ").first().take(5),
                            color = textPrimary,
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    AppCell(
                        app = app,
                        style = appStyles[app.packageName],
                        size = 54.dp,
                        textPrimary = textPrimary,
                        isDark = activeTheme.isDarkTheme
                    ) {
                        GlassIconCustomizer.launchIntentFor(context, app.packageName)?.let { intent ->
                            try { context.startActivity(intent) } catch (_: Exception) {}
                        }
                    }
                }
            }

            if (dockApps.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(glassCard)
                        .border(1.dp, glassBorder, RoundedCornerShape(24.dp))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.forEach { app ->
                        AppCell(
                            app = app,
                            style = appStyles[app.packageName],
                            size = 46.dp,
                            textPrimary = textPrimary,
                            isDark = activeTheme.isDarkTheme,
                            showLabel = false,
                            modifier = Modifier.weight(1f)
                        ) {
                            GlassIconCustomizer.launchIntentFor(context, app.packageName)?.let { intent ->
                                try { context.startActivity(intent) } catch (_: Exception) {}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassPillButton(
    label: String,
    textColor: Color,
    card: Color,
    border: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(card)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(label, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AppCell(
    app: InstalledAppShortcut,
    style: GlassIconStyle?,
    size: Dp,
    textPrimary: Color,
    isDark: Boolean,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, app.packageName, style, isDark) {
        value = withContext(Dispatchers.Default) {
            try {
                if (style == null) {
                    IosGlassIconRenderer.loadAppIcon(context.applicationContext, app.packageName)
                } else {
                    IosGlassIconRenderer.renderToBitmap(
                        context = context.applicationContext,
                        packageName = app.packageName,
                        style = style,
                        isDark = isDark,
                        sizePx = 160
                    )
                }
            } catch (_: Exception) {
                null
            }
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            val bmp = bitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape((size.value * 0.22f).dp))
                        .background(Color(0x55FFFFFF))
                )
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = app.label,
                color = textPrimary,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
