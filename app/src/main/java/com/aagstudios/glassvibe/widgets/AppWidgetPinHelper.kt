package com.aagstudios.glassvibe.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

sealed class PinRequestResult {
    data class AwaitingConfirmation(
        val widget: WidgetItem,
        val providerName: String
    ) : PinRequestResult()

    data class UnsupportedLauncher(
        val widget: WidgetItem,
        val providerLabel: String,
        val reason: String
    ) : PinRequestResult()

    data class Error(val message: String) : PinRequestResult()
}

data class PinOutcome(
    val appWidgetId: Int,
    val widgetId: String,
    val providerName: String,
    val success: Boolean = true,
    val errorMessage: String? = null
)

object WidgetPinEventBus {
    private val _events = MutableSharedFlow<PinOutcome>(extraBufferCapacity = 16)
    val events: SharedFlow<PinOutcome> = _events.asSharedFlow()

    private val lock = Any()
    private val pendingQueue = ArrayDeque<PinOutcome>()

    private val _pendingOutcome = MutableStateFlow<PinOutcome?>(null)
    val pendingOutcome: StateFlow<PinOutcome?> = _pendingOutcome.asStateFlow()

    fun emit(outcome: PinOutcome) {
        synchronized(lock) {
            if (pendingQueue.size >= 16) {
                pendingQueue.removeFirst()
            }
            pendingQueue.addLast(outcome)
            _pendingOutcome.value = pendingQueue.firstOrNull()
        }
        _events.tryEmit(outcome)
    }

    fun consumePendingOutcome(): PinOutcome? = synchronized(lock) {
        val next = pendingQueue.removeFirstOrNull()
        _pendingOutcome.value = pendingQueue.firstOrNull()
        next
    }

    fun consumePendingOutcomes(): List<PinOutcome> = synchronized(lock) {
        if (pendingQueue.isEmpty()) return emptyList()
        val list = pendingQueue.toList()
        pendingQueue.clear()
        _pendingOutcome.value = null
        list
    }

    fun markConsumed(outcome: PinOutcome): Boolean = synchronized(lock) {
        val removed = pendingQueue.remove(outcome)
        _pendingOutcome.value = pendingQueue.firstOrNull()
        removed
    }

    fun pendingCount(): Int = synchronized(lock) { pendingQueue.size }

    fun clearForTests() {
        synchronized(lock) {
            pendingQueue.clear()
            _pendingOutcome.value = null
        }
    }
}

object AppWidgetPinHelper {

    val allProviderClasses: List<Class<*>> = listOf(
        GlassClockWidgetProvider::class.java,
        GlassWeatherWidgetProvider::class.java,
        GlassLiquidBatteryWidgetProvider::class.java,
        GlassSystemStatsWidgetProvider::class.java,
        GlassCalendarWidgetProvider::class.java,
        GlassMusicWidgetProvider::class.java,
        GlassScreenTimeWidgetProvider::class.java,
        GlassQuickLauncherWidgetProvider::class.java,
        GlassDecorativeWidgetProvider::class.java,
        GlassGamesWidgetProvider::class.java,
        GlassIconsWidgetProvider::class.java
    )

    fun getProviderClassForCategory(category: WidgetCategory): Class<*> {
        return when (category) {
            WidgetCategory.CLOCKS -> GlassClockWidgetProvider::class.java
            WidgetCategory.WEATHER -> GlassWeatherWidgetProvider::class.java
            WidgetCategory.BATTERY -> GlassLiquidBatteryWidgetProvider::class.java
            WidgetCategory.SYSTEM -> GlassSystemStatsWidgetProvider::class.java
            WidgetCategory.CALENDAR -> GlassCalendarWidgetProvider::class.java
            WidgetCategory.MUSIC -> GlassMusicWidgetProvider::class.java
            WidgetCategory.LIQUID -> GlassScreenTimeWidgetProvider::class.java
            WidgetCategory.LIFESTYLE -> GlassQuickLauncherWidgetProvider::class.java
            WidgetCategory.DECORATIVE -> GlassDecorativeWidgetProvider::class.java
            WidgetCategory.GAMES -> GlassGamesWidgetProvider::class.java
        }
    }

    /** Maps a catalog item to its provider, including the Phase 7 shortcut provider. */
    fun providerClassForWidget(widget: com.aagstudios.glassvibe.model.WidgetItem): Class<*> {
        return if (widget.id == GlassIconsWidgetProvider.WIDGET_ID) {
            GlassIconsWidgetProvider::class.java
        } else {
            getProviderClassForCategory(widget.category)
        }
    }

    fun getCategoryForProviderName(providerSimpleName: String): WidgetCategory {
        return when (providerSimpleName) {
            "GlassClockWidgetProvider" -> WidgetCategory.CLOCKS
            "GlassWeatherWidgetProvider" -> WidgetCategory.WEATHER
            "GlassLiquidBatteryWidgetProvider" -> WidgetCategory.BATTERY
            "GlassSystemStatsWidgetProvider" -> WidgetCategory.SYSTEM
            "GlassCalendarWidgetProvider" -> WidgetCategory.CALENDAR
            "GlassMusicWidgetProvider" -> WidgetCategory.MUSIC
            "GlassScreenTimeWidgetProvider" -> WidgetCategory.LIQUID
            "GlassQuickLauncherWidgetProvider" -> WidgetCategory.LIFESTYLE
            "GlassDecorativeWidgetProvider" -> WidgetCategory.DECORATIVE
            "GlassGamesWidgetProvider" -> WidgetCategory.GAMES
            "GlassIconsWidgetProvider" -> WidgetCategory.LIFESTYLE
            else -> WidgetCategory.CLOCKS
        }
    }

    fun getLauncherPickerLabel(category: WidgetCategory): String {
        return when (category) {
            WidgetCategory.CLOCKS -> "GlassVibe Clocks & Time"
            WidgetCategory.WEATHER -> "GlassVibe Weather"
            WidgetCategory.BATTERY -> "GlassVibe Battery & Liquid Power"
            WidgetCategory.SYSTEM -> "GlassVibe System & Network"
            WidgetCategory.CALENDAR -> "GlassVibe Calendar & Tasks"
            WidgetCategory.MUSIC -> "GlassVibe Music & Media"
            WidgetCategory.LIQUID -> "GlassVibe Liquid Physics"
            WidgetCategory.LIFESTYLE -> "GlassVibe Lifestyle & Shortcuts"
            WidgetCategory.DECORATIVE -> "GlassVibe Decorative Glass"
            WidgetCategory.GAMES -> "GlassVibe Game Launchers"
        }
    }

    /**
     * Initiates Android's official home-screen pinning flow (API 26+) with a unique pinToken,
     * serialized customization payload, unique PendingIntent data URI, and FLAG_MUTABLE callback
     * so [WidgetPinSuccessReceiver] always receives the real assigned [AppWidgetManager.EXTRA_APPWIDGET_ID].
     */
    fun pinWidgetToHomeScreen(
        context: Context,
        widget: WidgetItem,
        customization: WidgetCustomization? = null,
        shortcutConfig: com.aagstudios.glassvibe.widgets.shared.ios.ShortcutConfig? = null
    ): PinRequestResult {
        var enqueuedPinToken: String? = null
        return try {
            val custom = customization ?: widget.defaultCustomization
            val providerClass = providerClassForWidget(widget)
            val providerName = providerClass.simpleName
            val pickerLabel = getLauncherPickerLabel(widget.category)
            val pinToken = UUID.randomUUID().toString()
            val customJson = GlassWidgetStore.serializeCustomization(custom).toString()

            GlassWidgetLogger.info(
                context,
                "AppWidgetPinHelper",
                "Requesting pin for widget='${widget.id}' provider=$providerName token=$pinToken"
            )

            // Save draft so manual launcher-drawer placement picks up this design cleanly
            GlassWidgetStore.saveDraftForProvider(context, providerName, widget, custom)
            if (shortcutConfig != null) {
                com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore.savePinDraft(context, pinToken, shortcutConfig)
                com.aagstudios.glassvibe.widgets.shared.ios.IosShortcutStore.saveDraft(context, providerName, shortcutConfig)
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                GlassWidgetLogger.warn(context, "AppWidgetPinHelper", "Direct pin unsupported below API 26")
                return PinRequestResult.UnsupportedLauncher(
                    widget = widget,
                    providerLabel = pickerLabel,
                    reason = "Direct pinning requires Android 8.0 (API 26) or newer. Add \"$pickerLabel\" from your home-screen Widgets menu."
                )
            }

            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (appWidgetManager == null) {
                GlassWidgetLogger.error(context, "AppWidgetPinHelper", "AppWidgetManager unavailable")
                return PinRequestResult.Error("AppWidgetManager unavailable on this device.")
            }

            if (!appWidgetManager.isRequestPinAppWidgetSupported) {
                GlassWidgetLogger.warn(context, "AppWidgetPinHelper", "Launcher reports isRequestPinAppWidgetSupported=false")
                return PinRequestResult.UnsupportedLauncher(
                    widget = widget,
                    providerLabel = pickerLabel,
                    reason = "Your current launcher does not support direct widget pinning. Add \"$pickerLabel\" manually from your launcher's Widgets tray."
                )
            }

            GlassWidgetStore.enqueuePendingPin(context, providerName, widget, custom, pinToken = pinToken)
            enqueuedPinToken = pinToken

            val callbackIntent = Intent(context, WidgetPinSuccessReceiver::class.java).apply {
                action = WidgetPinSuccessReceiver.ACTION_WIDGET_PINNED
                data = Uri.parse("glassvibe://pin/$providerName/$pinToken")
                putExtra(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, widget.id)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PROVIDER_NAME, providerName)
                putExtra(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, pinToken)
                putExtra(WidgetPinSuccessReceiver.EXTRA_CUSTOMIZATION_JSON, customJson)
            }

            // Must be FLAG_MUTABLE on API 31+ so Android System/Launcher can populate EXTRA_APPWIDGET_ID!
            val mutableFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }

            val requestCode = pinToken.hashCode() and 0x7FFFFFFF
            val successCallback = PendingIntent.getBroadcast(
                context,
                requestCode,
                callbackIntent,
                mutableFlags
            )

            val pinExtras = Bundle().apply {
                putString(WidgetPinSuccessReceiver.EXTRA_WIDGET_ID, widget.id)
                putString(WidgetPinSuccessReceiver.EXTRA_PIN_TOKEN, pinToken)
            }

            val componentName = ComponentName(context, providerClass)
            val handedOff = appWidgetManager.requestPinAppWidget(componentName, pinExtras, successCallback)
            if (handedOff) {
                GlassWidgetLogger.info(
                    context,
                    "AppWidgetPinHelper",
                    "Launcher accepted pin dialog handoff for token=$pinToken"
                )
                PinRequestResult.AwaitingConfirmation(widget, providerName)
            } else {
                GlassWidgetStore.removePendingPinByToken(context, enqueuedPinToken)
                GlassWidgetLogger.warn(context, "AppWidgetPinHelper", "requestPinAppWidget returned false")
                PinRequestResult.UnsupportedLauncher(
                    widget = widget,
                    providerLabel = pickerLabel,
                    reason = "Your launcher declined the pin dialog. Long-press your home screen -> Widgets -> \"$pickerLabel\" to place it."
                )
            }
        } catch (e: Exception) {
            GlassWidgetStore.removePendingPinByToken(context, enqueuedPinToken)
            GlassWidgetLogger.error(context, "AppWidgetPinHelper", "pinWidgetToHomeScreen failed", e)
            PinRequestResult.Error(e.message ?: "Unable to request widget pin.")
        }
    }
}
