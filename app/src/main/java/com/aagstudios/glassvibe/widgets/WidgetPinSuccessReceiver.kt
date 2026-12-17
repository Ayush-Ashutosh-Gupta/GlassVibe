package com.aagstudios.glassvibe.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receives real launcher confirmation once requestPinAppWidget places the widget,
 * binds the queued design & customization exclusively to the newly assigned appWidgetId,
 * forces an immediate render, and notifies the UI honestly of success or failure.
 */
class WidgetPinSuccessReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val widgetId = intent.getStringExtra(EXTRA_WIDGET_ID).orEmpty()
        val providerName = intent.getStringExtra(EXTRA_PROVIDER_NAME).orEmpty()
        val pinToken = intent.getStringExtra(EXTRA_PIN_TOKEN)
        val fallbackCustom = GlassWidgetStore.deserializeCustomizationFromJson(
            intent.getStringExtra(EXTRA_CUSTOMIZATION_JSON)
        )

        if (!pinToken.isNullOrBlank() && GlassWidgetStore.isPinTokenProcessed(context, pinToken)) {
            GlassWidgetLogger.info(
                context,
                "WidgetPinSuccessReceiver",
                "Ignoring duplicate pin callback for token=$pinToken",
                appWidgetId
            )
            return
        }

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            GlassWidgetStore.removePendingPinByToken(context, pinToken)
            GlassWidgetStore.markPinTokenProcessed(context, pinToken, AppWidgetManager.INVALID_APPWIDGET_ID)
            GlassWidgetLogger.error(
                context,
                "WidgetPinSuccessReceiver",
                "Pin callback missing valid EXTRA_APPWIDGET_ID (widgetId=$widgetId provider=$providerName)"
            )
            WidgetPinEventBus.emit(
                PinOutcome(
                    appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID,
                    widgetId = widgetId,
                    providerName = providerName,
                    success = false,
                    errorMessage = "Launcher returned an invalid appWidgetId during pin callback."
                )
            )
            return
        }

        if (widgetId.isBlank()) {
            GlassWidgetStore.removePendingPinByToken(context, pinToken)
            GlassWidgetStore.markPinTokenProcessed(context, pinToken, AppWidgetManager.INVALID_APPWIDGET_ID)
            GlassWidgetLogger.error(
                context,
                "WidgetPinSuccessReceiver",
                "Pin callback missing EXTRA_WIDGET_ID",
                appWidgetId = appWidgetId
            )
            WidgetPinEventBus.emit(
                PinOutcome(
                    appWidgetId = appWidgetId,
                    widgetId = "",
                    providerName = providerName,
                    success = false,
                    errorMessage = "Missing widget template ID in pin callback."
                )
            )
            return
        }

        GlassWidgetLogger.info(
            context,
            "WidgetPinSuccessReceiver",
            "Pin callback received: widgetId='$widgetId' provider=$providerName token=${pinToken.orEmpty()}",
            appWidgetId
        )

        val boundConfig = GlassWidgetStore.bindPendingPinIfNeeded(
            context = context,
            appWidgetId = appWidgetId,
            providerSimpleName = providerName,
            fallbackWidgetId = widgetId,
            fallbackCustomization = fallbackCustom,
            pinToken = pinToken
        )

        GlassWidgetStore.markPinTokenProcessed(
            context = context,
            pinToken = pinToken,
            appWidgetId = if (boundConfig != null) appWidgetId else AppWidgetManager.INVALID_APPWIDGET_ID
        )

        if (boundConfig == null) {
            GlassWidgetLogger.error(
                context,
                "WidgetPinSuccessReceiver",
                "Failed to persist bound widget configuration",
                appWidgetId = appWidgetId
            )
            WidgetPinEventBus.emit(
                PinOutcome(
                    appWidgetId = appWidgetId,
                    widgetId = widgetId,
                    providerName = providerName,
                    success = false,
                    errorMessage = "Failed to bind configuration for widget #$appWidgetId."
                )
            )
            return
        }

        val isShortcut = providerName == GlassIconsWidgetProvider::class.java.simpleName
        if (isShortcut) {
            val shortcutDraft = com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore.consumePinDraft(context, pinToken)
                ?: com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore.consumeDraft(context, providerName)
            if (shortcutDraft != null) {
                com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore.save(context, appWidgetId, shortcutDraft)
            }
        }

        val appWidgetManager = AppWidgetManager.getInstance(context)
        val renderOk = if (appWidgetManager != null) {
            GlassWidgetFlowTicker.updateSingleWidget(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = appWidgetId,
                bypassCache = true
            )
        } else {
            GlassWidgetLogger.error(
                context,
                "WidgetPinSuccessReceiver",
                "AppWidgetManager null during post-pin render",
                appWidgetId = appWidgetId
            )
            false
        }

        if (!isShortcut) {
            GlassWidgetFlowTicker.ensureRefreshJobScheduled(context)
            WidgetMotionService.ensureRunning(context)
        }

        WidgetPinEventBus.emit(
            PinOutcome(
                appWidgetId = appWidgetId,
                widgetId = boundConfig.widgetId,
                providerName = providerName,
                success = renderOk,
                errorMessage = if (renderOk) null else "Widget #$appWidgetId bound, but RemoteViews render failed. Check Widget Diagnostics."
            )
        )
    }

    companion object {
        const val ACTION_WIDGET_PINNED = "com.aagstudios.glassvibe.widgets.ACTION_WIDGET_PINNED"
        const val EXTRA_WIDGET_ID = "extra_widget_id"
        const val EXTRA_PROVIDER_NAME = "extra_provider_name"
        const val EXTRA_PIN_TOKEN = "extra_pin_token"
        const val EXTRA_CUSTOMIZATION_JSON = "extra_customization_json"
    }
}
