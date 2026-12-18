package com.aagstudios.glassvibe.launcher

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.aagstudios.glassvibe.widgets.shared.ios.GlassIconStyle
import com.aagstudios.glassvibe.widgets.shared.ios.IosGlassIconRenderer
import java.util.concurrent.atomic.AtomicLong

/**
 * Real app-icon features that Android allows without root:
 * 1. GlassVibe's own launcher icon changes through one activity alias per style.
 * 2. Other apps get pinned home-screen shortcuts with the full remade icon.
 * 3. GlassVibe Launcher shows installed apps with the remade icons and opens the real apps.
 */
object GlassIconCustomizer {

    private const val PREFS = "glassvibe_icon_customizer"
    private const val KEY_STYLE = "launcher_icon_style"
    private const val KEY_HOME_STYLE = "home_style"
    private const val KEY_CACHE_BUST = "alias_switch_stamp"

    private val aliases: Map<GlassIconStyle, String> = mapOf(
        GlassIconStyle.CLEAR_CRYSTAL to "com.aagstudios.glassvibe.IconStyleClearCrystal",
        GlassIconStyle.FROSTED to "com.aagstudios.glassvibe.IconStyleFrosted",
        GlassIconStyle.DARK_CRYSTAL to "com.aagstudios.glassvibe.IconStyleDarkCrystal",
        GlassIconStyle.TINTED to "com.aagstudios.glassvibe.IconStyleTinted",
        GlassIconStyle.OUTLINE to "com.aagstudios.glassvibe.IconStyleOutline",
        GlassIconStyle.NEON_GLOW to "com.aagstudios.glassvibe.IconStyleNeonGlow",
        GlassIconStyle.COLOURED_GLASS to "com.aagstudios.glassvibe.IconStyleColouredGlass"
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The style currently used for GlassVibe's real launcher icon. */
    fun selectedIconStyle(context: Context): GlassIconStyle =
        GlassIconStyle.fromId(prefs(context).getString(KEY_STYLE, null)) ?: GlassIconStyle.CLEAR_CRYSTAL

    fun aliasComponent(style: GlassIconStyle): ComponentName =
        ComponentName(
            "com.aagstudios.glassvibe",
            aliases[style] ?: aliases.getValue(GlassIconStyle.CLEAR_CRYSTAL)
        )

    fun aliasName(style: GlassIconStyle): String =
        aliases[style] ?: aliases.getValue(GlassIconStyle.CLEAR_CRYSTAL)

    /**
     * Switches GlassVibe's real home-screen icon by enabling the alias for [style] and
     * disabling the other six. [Activity] is finished because most launchers refresh an
     * app icon shortly after its launcher component changes.
     */
    fun applyLauncherIcon(context: Context, style: GlassIconStyle): Boolean {
        val pm = context.packageManager
        return try {
            val wanted = aliasComponent(style)
            for (s in GlassIconStyle.entries) {
                val cn = aliasComponent(s)
                if (cn == wanted) continue
                val state = pm.getComponentEnabledSetting(cn)
                if (state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(
                        cn,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            pm.setComponentEnabledSetting(
                wanted,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            prefs(context).edit()
                .putString(KEY_STYLE, style.id)
                .putLong(KEY_CACHE_BUST, System.currentTimeMillis())
                .commit()
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Style chosen inside GlassVibe Launcher. */
    fun homeStyle(context: Context): GlassIconStyle =
        GlassIconStyle.fromId(prefs(context).getString(KEY_HOME_STYLE, null))
            ?: selectedIconStyle(context)

    fun setHomeStyle(context: Context, style: GlassIconStyle) {
        prefs(context).edit().putString(KEY_HOME_STYLE, style.id).apply()
    }

    /** Launch intent for a real installed app, or null when it has no launcher activity. */
    fun launchIntentFor(context: Context, packageName: String): Intent? {
        if (packageName.isBlank()) return null
        return context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
    }

    /** Intent that opens the system "Default home app" chooser so the user can switch back. */
    fun homeSettingsIntent(): Intent =
        Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private val shortcutCounter = AtomicLong(0L)

    /**
     * Pins a real home-screen shortcut whose icon is the full detailed remade icon and
     * whose intent opens [packageName]. Uses the platform pinned-shortcut API through
     * the AndroidX compatibility layer; launchers that do not support pinning return false.
     */
    fun pinRemadeShortcut(
        context: Context,
        packageName: String,
        label: String,
        style: GlassIconStyle
    ): Boolean {
        val target = launchIntentFor(context, packageName) ?: return false
        return try {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
            val icon = IosGlassIconRenderer.renderToBitmap(
                context = context,
                packageName = packageName,
                style = style,
                isDark = true,
                sizePx = 256
            )
            val id = "glassvibe_icon_" + packageName.hashCode().toUInt().toString(16) + "_" +
                style.id + "_" + shortcutCounter.incrementAndGet()
            val info = ShortcutInfoCompat.Builder(context, id)
                .setShortLabel(label.take(40).ifBlank { packageName })
                .setLongLabel(label.take(60).ifBlank { packageName })
                .setIcon(IconCompat.createWithBitmap(icon))
                .setIntent(target)
                .build()
            ShortcutManagerCompat.requestPinShortcut(context, info, null)
        } catch (_: Exception) {
            false
        }
    }
}
