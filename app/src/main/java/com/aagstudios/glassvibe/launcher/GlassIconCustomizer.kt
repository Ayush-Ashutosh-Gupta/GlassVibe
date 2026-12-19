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
    private const val KEY_APP_STYLES = "app_styles"
    private const val KEY_UNDO_STACK = "app_style_undo"
    private const val FIELD_SEP = "|"
    private const val ENTRY_SEP = ";"
    private const val UNDO_SEP = "~"
    private const val EMPTY_SNAPSHOT = "-"
    private const val MAX_UNDO = 20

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

    // Per-app glass styles. A package with no saved style shows its normal app icon.
    // Every change stores the previous map so the user can undo back to normal icons.

    private fun encodeStyles(styles: Map<String, GlassIconStyle>): String {
        if (styles.isEmpty()) return EMPTY_SNAPSHOT
        return styles.entries.joinToString(ENTRY_SEP) { (pkg, style) -> pkg + FIELD_SEP + style.id }
    }

    private fun decodeStyles(raw: String?): Map<String, GlassIconStyle> {
        if (raw.isNullOrBlank() || raw == EMPTY_SNAPSHOT) return emptyMap()
        val result = LinkedHashMap<String, GlassIconStyle>()
        for (entry in raw.split(ENTRY_SEP)) {
            val cut = entry.indexOf(FIELD_SEP)
            if (cut <= 0) continue
            val pkg = entry.substring(0, cut)
            val style = GlassIconStyle.fromId(entry.substring(cut + FIELD_SEP.length))
            if (pkg.isNotEmpty() && style != null) result[pkg] = style
        }
        return result
    }

    private fun readUndoStack(prefs: android.content.SharedPreferences): List<String> {
        val raw = prefs.getString(KEY_UNDO_STACK, null) ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        return raw.split(UNDO_SEP)
    }

    private fun writeStyles(
        prefs: android.content.SharedPreferences,
        styles: Map<String, GlassIconStyle>,
        undoStack: List<String>
    ) {
        prefs.edit()
            .putString(KEY_APP_STYLES, encodeStyles(styles))
            .putString(KEY_UNDO_STACK, undoStack.takeLast(MAX_UNDO).joinToString(UNDO_SEP))
            .commit()
    }

    /** Saved per-app glass styles. Missing packages use their normal app icon. */
    fun appStyles(context: Context): Map<String, GlassIconStyle> =
        decodeStyles(prefs(context).getString(KEY_APP_STYLES, null))

    /** Glass style saved for one app, or null when that app uses its normal icon. */
    fun styleForApp(context: Context, packageName: String): GlassIconStyle? =
        appStyles(context)[packageName]

    fun setAppStyle(context: Context, packageName: String, style: GlassIconStyle): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return false
        val p = prefs(context)
        val current = decodeStyles(p.getString(KEY_APP_STYLES, null))
        if (current[pkg] == style) return true
        val updated = LinkedHashMap(current).apply { put(pkg, style) }
        writeStyles(p, updated, readUndoStack(p) + encodeStyles(current))
        return true
    }

    /** Restores one app to its normal icon in GlassVibe Launcher. */
    fun clearAppStyle(context: Context, packageName: String): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return false
        val p = prefs(context)
        val current = decodeStyles(p.getString(KEY_APP_STYLES, null))
        if (!current.containsKey(pkg)) return false
        val updated = LinkedHashMap(current).apply { remove(pkg) }
        writeStyles(p, updated, readUndoStack(p) + encodeStyles(current))
        return true
    }

    /** Applies one glass style to all supplied apps as one undoable change. */
    fun applyStyleToAllApps(
        context: Context,
        packageNames: List<String>,
        style: GlassIconStyle
    ): Boolean {
        val packages = packageNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (packages.isEmpty()) return false
        val p = prefs(context)
        val current = decodeStyles(p.getString(KEY_APP_STYLES, null))
        val updated = LinkedHashMap(current)
        for (pkg in packages) updated[pkg] = style
        if (updated == current) return true
        writeStyles(p, updated, readUndoStack(p) + encodeStyles(current))
        return true
    }

    /** Restores every app to its normal icon in GlassVibe Launcher as one undoable change. */
    fun resetAllAppStyles(context: Context): Boolean {
        val p = prefs(context)
        val current = decodeStyles(p.getString(KEY_APP_STYLES, null))
        if (current.isEmpty()) return false
        writeStyles(p, emptyMap(), readUndoStack(p) + encodeStyles(current))
        return true
    }

    fun canUndo(context: Context): Boolean = readUndoStack(prefs(context)).isNotEmpty()

    /** Undoes the last per-app style change and restores its previous styles. */
    fun undoAppStyleChange(context: Context): Boolean {
        val p = prefs(context)
        val stack = readUndoStack(p)
        if (stack.isEmpty()) return false
        val previous = stack.last()
        val updated = decodeStyles(previous)
        writeStyles(p, updated, stack.dropLast(1))
        return true
    }

    /** Launch intent for a real installed app, or null when it has no launcher activity. */
    fun launchIntentFor(context: Context, packageName: String): Intent? {
        if (packageName.isBlank()) return null
        return try {
            context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
        } catch (_: Exception) {
            null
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
                context = context.applicationContext,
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
