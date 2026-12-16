package com.aagstudios.glassvibe.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.physics.LiquidPhysicsState
import com.aagstudios.glassvibe.physics.LiquidPhysicsStateHolder
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.components.renderers.WidgetRenderActions
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.GlassWidgetBitmapRenderer
import com.aagstudios.glassvibe.widgets.shared.SharedRenderMode
import com.aagstudios.glassvibe.widgets.shared.SharedWidgetContentRenderer
import com.aagstudios.glassvibe.widgets.shared.SharedWidgetShellRenderer
import kotlin.math.roundToInt

/**
 * Unified Compose Widget Renderer:
 * Invokes [SharedWidgetShellRenderer] and [SharedWidgetContentRenderer] directly on the Canvas
 * draw pass so in-app previews and Studio canvases are 100% visually aligned with Home-Screen
 * AppWidgets, while layering the live 60 FPS [LiquidPhysicsCanvas] inside liquid widgets.
 */
@Composable
fun WidgetRenderer(
    widget: WidgetItem,
    customization: WidgetCustomization,
    physicsState: LiquidPhysicsState = LiquidPhysicsState(),
    stateHolder: LiquidPhysicsStateHolder? = null,
    modifier: Modifier = Modifier,
    isInteractive: Boolean = false,
    realSystemData: RealSystemDataState = RealSystemDataState(),
    actions: WidgetRenderActions = WidgetRenderActions(),
    appWidgetId: Int = 0
) {
    val context = LocalContext.current
    val dataVersion = UserPreferencesRepository.dataVersion.value

    val photoFile = remember(widget.id, dataVersion) {
        if (widget.id in setOf("life_photo_frame", "life_photo_spotlight", "deco_transparent_photo")) {
            UserPreferencesRepository.getCustomPhotoFile(context)
        } else null
    }

    val liquidLevel = remember(
        widget.id,
        realSystemData.battery.levelPercent,
        realSystemData.screenTime.totalMinutesToday,
        realSystemData.productivity.waterMl,
        realSystemData.productivity.pomodoroSecondsLeft,
        customization.manualLiquidLevel
    ) {
        GlassWidgetBitmapRenderer.resolveLiquidLevel(widget, customization, realSystemData)
    }

    val cardShape = RoundedCornerShape(customization.cornerRadiusDp.dp)
    val baseMod = modifier
        .fillMaxSize()
        .clip(cardShape)
        .let { m ->
            val gameId = widget.gameId
            if (isInteractive && gameId != null && !widget.isLiquid && widget.category == WidgetCategory.GAMES) {
                m.clickable { actions.onOpenGame(gameId) }
            } else {
                m
            }
        }

    Box(modifier = baseMod) {
        // 1. Shared Glass Shell Background (Zero per-frame bitmap allocations)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawIntoCanvas { canvas ->
                SharedWidgetShellRenderer.drawBackgroundShell(
                    canvas = canvas.nativeCanvas,
                    width = w,
                    height = h,
                    customization = customization,
                    photoFile = photoFile,
                    includeOuterShadowMargin = true
                )
            }
        }

        // 2. Live 60 FPS Fluid Physics inside Liquid Glass Vessels
        if (widget.isLiquid || widget.category == WidgetCategory.LIQUID) {
            LiquidPhysicsCanvas(
                customization = customization,
                stateHolder = stateHolder,
                physicsState = physicsState,
                fillLevel = liquidLevel,
                enableTouchPhysics = isInteractive,
                onSplash = actions.onSplash,
                onDragDelta = actions.onDragDelta,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 3. Shared Content + Specular Glass Sheen & Rim Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width.roundToInt().coerceAtLeast(1)
            val h = size.height.roundToInt().coerceAtLeast(1)
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                SharedWidgetContentRenderer.drawContent(
                    context = context,
                    canvas = nc,
                    width = w,
                    height = h,
                    appWidgetId = appWidgetId,
                    widget = widget,
                    customization = customization,
                    sysData = realSystemData,
                    mode = SharedRenderMode.PREVIEW_FULL
                )
                SharedWidgetShellRenderer.drawForegroundOverlay(
                    canvas = nc,
                    width = size.width,
                    height = size.height,
                    customization = customization,
                    includeOuterShadowMargin = true
                )
            }
        }
    }
}
