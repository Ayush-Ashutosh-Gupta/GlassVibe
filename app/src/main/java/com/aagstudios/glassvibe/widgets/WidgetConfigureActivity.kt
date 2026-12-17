package com.aagstudios.glassvibe.widgets

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aagstudios.glassvibe.model.CustomizationPresets
import com.aagstudios.glassvibe.model.GlassTintPalettes
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.components.WidgetRenderer
import com.aagstudios.glassvibe.ui.screens.GlassIconsConfigureHost
import com.aagstudios.glassvibe.ui.screens.rememberGlassUiPalette
import com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore
import com.aagstudios.glassvibe.ui.theme.MyApplicationTheme
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.utils.rememberLiveSystemData

/**
 * Official AppWidget configuration & reconfiguration activity.
 * Runs when adding a widget from the launcher's widget drawer or tapping "Configure"
 * on an already-pinned widget, binding the selected design strictly to its appWidgetId.
 */
class WidgetConfigureActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ThemeManager.initialize(applicationContext)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            GlassWidgetLogger.error(this, "WidgetConfigureActivity", "Launched without valid EXTRA_APPWIDGET_ID; finishing CANCELED")
            finish()
            return
        }

        val mgr = AppWidgetManager.getInstance(this)
        val info = try { mgr?.getAppWidgetInfo(appWidgetId) } catch (_: Exception) { null }
        val providerSimple = info?.provider?.className?.substringAfterLast('.') ?: "GlassClockWidgetProvider"
        val defaultCategory = AppWidgetPinHelper.getCategoryForProviderName(providerSimple)

        GlassWidgetLogger.info(
            this,
            "WidgetConfigureActivity",
            "Opened configure screen provider=$providerSimple defaultCat=$defaultCategory",
            appWidgetId
        )

        val existing = GlassWidgetStore.getInstanceOrNull(this, appWidgetId)
        val draft = if (existing == null) GlassWidgetStore.peekDraftForProvider(this, providerSimple) else null

        val initialWidget: WidgetItem = when {
            existing != null -> WidgetCatalogRepository.findById(existing.widgetId)
            draft != null -> WidgetCatalogRepository.findById(draft.first)
            else -> null
        } ?: WidgetCatalogRepository.getWidgetsByCategory(defaultCategory).firstOrNull()
            ?: WidgetCatalogRepository.allWidgets.first()

        val initialCustom: WidgetCustomization = WidgetThemeResolver.stamp(
            this,
            existing?.customization
                ?: draft?.second
                ?: initialWidget.defaultCustomization
        )

        setContent {
            val activeTheme by ThemeManager.activeTheme.collectAsStateWithLifecycle()
            val isDarkMode by ThemeManager.isDarkMode.collectAsStateWithLifecycle()
            MyApplicationTheme(
                darkTheme = isDarkMode,
                primaryAccent = Color(activeTheme.primaryAccentArgb),
                secondaryAccent = Color(activeTheme.secondaryAccentArgb),
                displayFont = activeTheme.displayFont,
                bodyFont = activeTheme.bodyFont
            ) {
                val palette = rememberGlassUiPalette()
                var selectedCategory by remember { mutableStateOf(initialWidget.category) }
                var selectedWidget by remember { mutableStateOf(initialWidget) }
                var customization by remember { mutableStateOf(initialCustom) }
                var errorMessage by remember { mutableStateOf<String?>(null) }
                val liveData by rememberLiveSystemData()

                val categoryWidgets = remember(selectedCategory) {
                    WidgetCatalogRepository.getWidgetsByCategory(selectedCategory)
                }

                if (providerSimple == GlassIconsWidgetProvider::class.java.simpleName) {
                    val initialShortcut = remember {
                        IosShortcutStore.load(this@WidgetConfigureActivity, appWidgetId)
                            ?: IosShortcutStore.peekDraft(this@WidgetConfigureActivity, providerSimple)
                    }
                    GlassIconsConfigureHost(
                        palette = palette,
                        initial = initialShortcut,
                        onCancel = { finish() },
                        onConfirm = { config ->
                            IosShortcutStore.save(this@WidgetConfigureActivity, appWidgetId, config)
                            val shortcutItem = WidgetCatalogRepository.findById(GlassIconsWidgetProvider.WIDGET_ID)
                                ?: initialWidget
                            val stamped = WidgetThemeResolver.stamp(
                                this@WidgetConfigureActivity,
                                shortcutItem.defaultCustomization
                            )
                            applyAndFinish(shortcutItem, stamped, providerSimple)
                        }
                    )
                } else {
                Surface(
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
                        ),
                    color = Color.Transparent
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Configure Widget #$appWidgetId",
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = "Each widget saves independently",
                                    color = palette.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            IconButton(onClick = { finish() }) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel", tint = palette.textPrimary)
                            }
                        }

                        if (errorMessage != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.chipSurface)
                                    .border(1.dp, palette.secondaryAccent, RoundedCornerShape(12.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Live Preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (palette.isDark) Color.Black.copy(alpha = 0.35f) else palette.cardSurface)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            WidgetRenderer(
                                widget = selectedWidget,
                                customization = customization,
                                physicsState = LiquidPhysicsState(),
                                isInteractive = false,
                                realSystemData = liveData
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Style Presets Strip
                        Text("QUICK GLASS PRESET", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CustomizationPresets.all.forEach { preset ->
                                val isSel = customization.presetName == preset.name
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSel) palette.primaryAccent.copy(alpha = 0.4f) else palette.chipSurface)
                                        .border(1.dp, if (isSel) palette.primaryAccent else palette.cardBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            customization = preset.customization.copy(
                                                sizeOverride = customization.sizeOverride,
                                                manualLiquidLevel = customization.manualLiquidLevel
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(preset.name, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Accent Tint Swatches
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassTintPalettes.tints.forEachIndexed { idx, tint ->
                                val selected = customization.tintIndex == idx && customization.customAccentArgb == null
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(tint.liquidColor)
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) palette.textPrimary else Color.Transparent, CircleShape)
                                        .clickable {
                                            customization = customization.copy(tintIndex = idx, customAccentArgb = null)
                                        }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Category Filter Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WidgetCategory.entries.forEach { cat ->
                                val active = selectedCategory == cat
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) palette.primaryAccent else palette.chipSurface)
                                        .clickable { selectedCategory = cat }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(cat.shortTitle, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Design picker list
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(categoryWidgets, key = { it.id }) { item ->
                                val active = selectedWidget.id == item.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (active) palette.primaryAccent.copy(alpha = 0.25f) else palette.cardSurface)
                                        .border(1.dp, if (active) palette.primaryAccent else palette.cardBorder, RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedWidget = item
                                            customization = item.defaultCustomization.copy(
                                                presetName = customization.presetName,
                                                tintIndex = customization.tintIndex,
                                                glassStyle = customization.glassStyle,
                                                isDarkGlass = customization.isDarkGlass
                                            )
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(item.description, color = palette.textSecondary, fontSize = 11.sp, maxLines = 1)
                                    }
                                    if (active) {
                                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = palette.primaryAccent)
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val failure = applyAndFinish(selectedWidget, customization, providerSimple)
                                if (failure != null) {
                                    errorMessage = failure
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Save & Place Widget", color = if (palette.isDark) Color(0xFF070707) else Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
                }
            }
        }
    }

    private fun applyAndFinish(
        widget: WidgetItem,
        customization: WidgetCustomization,
        providerSimple: String
    ): String? {
        val mgr = AppWidgetManager.getInstance(this)
        if (mgr == null) {
            GlassWidgetLogger.error(this, "WidgetConfigureActivity", "AppWidgetManager unavailable on Save", appWidgetId = appWidgetId)
            return "Android AppWidgetManager is unavailable on this device."
        }

        val options = try { mgr.getAppWidgetOptions(appWidgetId) } catch (_: Exception) { null }
        val defaultW = widget.sizeType.targetCols * 74
        val defaultH = widget.sizeType.targetRows * 74
        val (slotW, slotH) = BaseGlassWidgetProvider.resolveSlotSizeDp(
            context = this,
            options = options,
            fallbackW = defaultW,
            fallbackH = defaultH
        )

        val savedOk = GlassWidgetStore.saveInstance(
            context = this,
            appWidgetId = appWidgetId,
            widgetId = widget.id,
            customization = customization,
            widthDp = slotW,
            heightDp = slotH,
            sync = true
        )
        if (!savedOk) {
            GlassWidgetLogger.error(this, "WidgetConfigureActivity", "Failed to persist configuration", appWidgetId = appWidgetId)
            return "Could not save widget configuration. Please retry."
        }

        val updateOk = BaseGlassWidgetProvider.updateInstance(
            context = this,
            appWidgetManager = mgr,
            appWidgetId = appWidgetId,
            providerSimpleName = providerSimple,
            fallbackCategory = widget.category,
            bypassCache = true
        )
        if (!updateOk) {
            GlassWidgetLogger.error(this, "WidgetConfigureActivity", "RemoteViews update failed during Save & Place", appWidgetId = appWidgetId)
            return "Widget saved, but launcher RemoteViews rendering failed. Please retry or choose a simpler widget."
        }

        if (providerSimple != GlassIconsWidgetProvider::class.java.simpleName) {
            GlassWidgetFlowTicker.ensureRefreshJobScheduled(this)
            WidgetMotionService.ensureRunning(this)
        }
        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_OK, resultValue)
        GlassWidgetLogger.info(this, "WidgetConfigureActivity", "Completed RESULT_OK for widget='${widget.id}'", appWidgetId)
        finish()
        return null
    }
}
