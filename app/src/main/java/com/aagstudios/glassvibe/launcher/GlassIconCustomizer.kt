package com.aagstudios.glassvibe.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.aagstudios.glassvibe.widgets.shared.ios.GlassIconStyle
import com.aagstudios.glassvibe.widgets.shared.ios.IconShape
import com.aagstudios.glassvibe.widgets.shared.ios.IosGlassIconRenderer
import com.aagstudios.glassvibe.widgets.shared.ios.ShortcutConfig
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

/** Full per-app glass icon customisation: style, shape, size, tint and corner radius. */
data class AppIconConfig(
    val style: GlassIconStyle = GlassIconStyle.CLEAR_CRYSTAL,
    val shape: IconShape = IconShape.SQUIRCLE,
    val sizePercent: Int = ShortcutConfig.MAX_SIZE_PERCENT,
    val tintColor: Int = 0,
    val cornerRadiusPercent: Int = 0
) {
    fun normalized(): AppIconConfig = copy(
        sizePercent = sizePercent.coerceIn(ShortcutConfig.MIN_SIZE_PERCENT, ShortcutConfig.MAX_SIZE_PERCENT),
        cornerRadiusPercent = cornerRadiusPercent.coerceIn(0, 100),
        tintColor = if ((tintColor ushr 24) and 0xFF == 0) 0 else (tintColor and 0x00FFFFFF) or 0xFF000000.toInt()
    )

    fun toShortcutConfig(packageName: String, label: String): ShortcutConfig = ShortcutConfig(
        packageName = packageName,
        label = label,
        style = style,
        shape = shape,
        sizePercent = sizePercent,
        tintColor = tintColor,
        cornerRadiusPercent = cornerRadiusPercent
    )
}

/**
 * Real app-icon features that Android allows without root:
 * 1. GlassVibe's own launcher icon aliases stay available for tests and legacy callers.
 * 2. Other apps get pinned home-screen shortcuts with the full remade icon.
 * 3. GlassVibe Launcher shows installed apps with the remade icons and opens the real apps.
 * 4. Per-app configs support undo, redo, history, reset, icon packs and uninstall cleanup.
 */
object GlassIconCustomizer {

    private const val PREFS = "glassvibe_icon_customizer"
    private const val KEY_STYLE = "launcher_icon_style"
    private const val KEY_HOME_STYLE = "home_style"
    private const val KEY_CACHE_BUST = "alias_switch_stamp"
    private const val KEY_APP_STYLES = "app_styles"
    private const val KEY_APP_CONFIGS = "app_configs"
    private const val KEY_UNDO_STACK = "app_style_undo"
    private const val KEY_REDO_STACK = "app_style_redo"
    private const val KEY_HISTORY = "app_style_history"
    private const val FIELD_SEP = "|"
    private const val ENTRY_SEP = ";"
    private const val CONFIG_FIELD_SEP = "|"
    private const val UNDO_SEP = "~"
    private const val HISTORY_SEP = "\u001E"
    private const val EMPTY_SNAPSHOT = "-"
    private const val MAX_UNDO = 20
    private const val MAX_HISTORY = 30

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
     * disabling the other six. Kept for legacy callers and tests; the icon UI never calls it
     * because GlassVibe's own launcher icon must stay unchanged.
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

    // Per-app configs. A package with no saved config shows its normal app icon.
    // Every change stores the previous map for undo and the next one for redo.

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

    private fun encodeConfigs(configs: Map<String, AppIconConfig>): String {
        if (configs.isEmpty()) return EMPTY_SNAPSHOT
        return configs.entries.joinToString(ENTRY_SEP) { (pkg, cfg) ->
            val c = cfg.normalized()
            listOf(
                pkg,
                c.style.id,
                c.shape.id,
                c.sizePercent.toString(),
                c.tintColor.toString(),
                c.cornerRadiusPercent.toString()
            ).joinToString(CONFIG_FIELD_SEP)
        }
    }

    private fun decodeConfigs(raw: String?): Map<String, AppIconConfig> {
        if (raw.isNullOrBlank() || raw == EMPTY_SNAPSHOT) return emptyMap()
        val result = LinkedHashMap<String, AppIconConfig>()
        for (entry in raw.split(ENTRY_SEP)) {
            val parts = entry.split(CONFIG_FIELD_SEP)
            if (parts.size < 2) continue
            val pkg = parts[0]
            val style = GlassIconStyle.fromId(parts[1]) ?: continue
            if (pkg.isEmpty()) continue
            val shape = parts.getOrNull(2)?.let { IconShape.fromId(it) } ?: IconShape.SQUIRCLE
            val size = parts.getOrNull(3)?.toIntOrNull() ?: ShortcutConfig.MAX_SIZE_PERCENT
            val tint = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val radius = parts.getOrNull(5)?.toIntOrNull() ?: 0
            result[pkg] = AppIconConfig(style, shape, size, tint, radius).normalized()
        }
        return result
    }

    private fun readList(prefs: android.content.SharedPreferences, key: String, sep: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        return raw.split(sep).filter { it.isNotEmpty() }
    }

    private fun writeUndoRedo(
        prefs: android.content.SharedPreferences,
        undoStack: List<String>,
        redoStack: List<String>
    ) {
        prefs.edit()
            .putString(KEY_UNDO_STACK, undoStack.takeLast(MAX_UNDO).joinToString(UNDO_SEP))
            .putString(KEY_REDO_STACK, redoStack.takeLast(MAX_UNDO).joinToString(UNDO_SEP))
            .commit()
    }

    private fun writeConfigs(
        prefs: android.content.SharedPreferences,
        configs: Map<String, AppIconConfig>,
        undoStack: List<String>,
        redoStack: List<String>
    ) {
        prefs.edit()
            .putString(KEY_APP_CONFIGS, encodeConfigs(configs))
            .putString(KEY_APP_STYLES, encodeStyles(configs.mapValues { it.value.style }))
            .putString(KEY_UNDO_STACK, undoStack.takeLast(MAX_UNDO).joinToString(UNDO_SEP))
            .putString(KEY_REDO_STACK, redoStack.takeLast(MAX_UNDO).joinToString(UNDO_SEP))
            .commit()
    }

    private fun addHistory(prefs: android.content.SharedPreferences, message: String) {
        val entries = readList(prefs, KEY_HISTORY, HISTORY_SEP).takeLast(MAX_HISTORY - 1)
        val stamp = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date())
        prefs.edit()
            .putString(KEY_HISTORY, (entries + "$stamp $message").joinToString(HISTORY_SEP))
            .commit()
    }

    private fun readConfigs(prefs: android.content.SharedPreferences): Map<String, AppIconConfig> {
        val rawConfigs = prefs.getString(KEY_APP_CONFIGS, null)
        if (rawConfigs != null) return decodeConfigs(rawConfigs)
        val legacy = decodeStyles(prefs.getString(KEY_APP_STYLES, null))
        return legacy.mapValues { AppIconConfig(style = it.value) }
    }

    /** Full saved per-app configs. Missing packages use their normal app icon. */
    fun appConfigs(context: Context): Map<String, AppIconConfig> =
        readConfigs(prefs(context))

    /** Full config saved for one app, or null when that app uses its normal icon. */
    fun configForApp(context: Context, packageName: String): AppIconConfig? =
        appConfigs(context)[packageName]

    /** Saved per-app glass styles. Missing packages use their normal app icon. */
    fun appStyles(context: Context): Map<String, GlassIconStyle> =
        appConfigs(context).mapValues { it.value.style }

    /** Glass style saved for one app, or null when that app uses its normal icon. */
    fun styleForApp(context: Context, packageName: String): GlassIconStyle? =
        appConfigs(context)[packageName]?.style

    fun setAppConfig(context: Context, packageName: String, config: AppIconConfig): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return false
        val p = prefs(context)
        val current = readConfigs(p)
        val normalized = config.normalized()
        if (current[pkg] == normalized) return true
        val updated = LinkedHashMap(current).apply { put(pkg, normalized) }
        writeConfigs(p, updated, readList(p, KEY_UNDO_STACK, UNDO_SEP) + encodeConfigs(current), emptyList())
        addHistory(p, "Styled ${pkg.substringAfterLast('.')} with ${normalized.style.label}")
        return true
    }

    fun setAppStyle(context: Context, packageName: String, style: GlassIconStyle): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return false
        val existing = configForApp(context, pkg)
        return setAppConfig(context, pkg, (existing ?: AppIconConfig()).copy(style = style))
    }

    /** Restores one app to its normal icon in GlassVibe Launcher. */
    fun clearAppStyle(context: Context, packageName: String): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return false
        val p = prefs(context)
        val current = readConfigs(p)
        if (!current.containsKey(pkg)) return false
        val updated = LinkedHashMap(current).apply { remove(pkg) }
        writeConfigs(p, updated, readList(p, KEY_UNDO_STACK, UNDO_SEP) + encodeConfigs(current), emptyList())
        addHistory(p, "Reset ${pkg.substringAfterLast('.')} to normal icon")
        return true
    }

    /** Applies one glass style to all supplied apps as one undoable change. */
    fun applyStyleToAllApps(
        context: Context,
        packageNames: List<String>,
        style: GlassIconStyle
    ): Boolean = applyConfigToApps(
        context,
        packageNames,
        AppIconConfig(style = style),
        replace = false
    )

    /** Applies [config] to the supplied apps as one undoable change. */
    fun applyConfigToApps(
        context: Context,
        packageNames: List<String>,
        config: AppIconConfig,
        replace: Boolean = true
    ): Boolean {
        val packages = packageNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (packages.isEmpty()) return false
        val p = prefs(context)
        val current = readConfigs(p)
        val updated = LinkedHashMap(current)
        for (pkg in packages) {
            updated[pkg] = if (replace || !current.containsKey(pkg)) {
                config.normalized()
            } else {
                current.getValue(pkg).copy(style = config.style)
            }
        }
        if (updated == current) return true
        writeConfigs(p, updated, readList(p, KEY_UNDO_STACK, UNDO_SEP) + encodeConfigs(current), emptyList())
        addHistory(p, "Applied ${config.style.label} to ${packages.size} app(s)")
        return true
    }

    /** Restores every app to its normal icon in GlassVibe Launcher as one undoable change. */
    fun resetAllAppStyles(context: Context): Boolean {
        val p = prefs(context)
        val current = readConfigs(p)
        if (current.isEmpty()) return false
        writeConfigs(p, emptyMap(), readList(p, KEY_UNDO_STACK, UNDO_SEP) + encodeConfigs(current), emptyList())
        addHistory(p, "Reset all apps to normal icons")
        return true
    }

    fun canUndo(context: Context): Boolean = readList(prefs(context), KEY_UNDO_STACK, UNDO_SEP).isNotEmpty()

    fun canRedo(context: Context): Boolean = readList(prefs(context), KEY_REDO_STACK, UNDO_SEP).isNotEmpty()

    /** Undoes the last per-app change and restores its previous configs. */
    fun undoAppStyleChange(context: Context): Boolean {
        val p = prefs(context)
        val stack = readList(p, KEY_UNDO_STACK, UNDO_SEP)
        if (stack.isEmpty()) return false
        val current = readConfigs(p)
        val updated = decodeConfigs(stack.last())
        val redo = readList(p, KEY_REDO_STACK, UNDO_SEP) + encodeConfigs(current)
        writeConfigs(p, updated, stack.dropLast(1), redo)
        addHistory(p, "Undo")
        return true
    }

    /** Re-applies the last undone change. */
    fun redoAppStyleChange(context: Context): Boolean {
        val p = prefs(context)
        val redo = readList(p, KEY_REDO_STACK, UNDO_SEP)
        if (redo.isEmpty()) return false
        val current = readConfigs(p)
        val updated = decodeConfigs(redo.last())
        val undo = readList(p, KEY_UNDO_STACK, UNDO_SEP) + encodeConfigs(current)
        writeConfigs(p, updated, undo, redo.dropLast(1))
        addHistory(p, "Redo")
        return true
    }

    /** Simple newest-first change history for the icon screen. */
    fun history(context: Context): List<String> =
        readList(prefs(context), KEY_HISTORY, HISTORY_SEP).reversed().take(MAX_HISTORY)

    /** Removes saved config for an uninstalled package. Returns true when one was removed. */
    fun removeApp(context: Context, packageName: String): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return false
        val p = prefs(context)
        val current = readConfigs(p)
        if (!current.containsKey(pkg)) return false
        val updated = LinkedHashMap(current).apply { remove(pkg) }
        // Uninstall cleanup is not a user edit, so it adds no undo step.
        writeConfigs(p, updated, readList(p, KEY_UNDO_STACK, UNDO_SEP), readList(p, KEY_REDO_STACK, UNDO_SEP))
        addHistory(p, "Removed uninstalled ${pkg.substringAfterLast('.')}")
        return true
    }

    /** Export the current per-app configs as a portable glass icon pack JSON string. */
    fun exportPackJson(context: Context): String {
        val root = JSONObject()
        root.put("format", "glassvibe-icon-pack")
        root.put("version", 1)
        val apps = JSONObject()
        for ((pkg, cfg) in appConfigs(context)) {
            val o = JSONObject()
            val c = cfg.normalized()
            o.put("style", c.style.id)
            o.put("shape", c.shape.id)
            o.put("size", c.sizePercent)
            o.put("tint", c.tintColor)
            o.put("radius", c.cornerRadiusPercent)
            apps.put(pkg, o)
        }
        root.put("apps", apps)
        return root.toString(2)
    }

    /** Applies a glass icon pack to the installed packages it names, as one undoable change. */
    fun applyPackJson(context: Context, json: String, installedPackages: Set<String>): Int {
        return try {
            val root = JSONObject(json)
            if (root.optString("format") != "glassvibe-icon-pack") return 0
            val apps = root.optJSONObject("apps") ?: return 0
            val p = prefs(context)
            val current = readConfigs(p)
            val updated = LinkedHashMap(current)
            var count = 0
            val keys = apps.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                if (installedPackages.isNotEmpty() && pkg !in installedPackages) continue
                val o = apps.optJSONObject(pkg) ?: continue
                val style = GlassIconStyle.fromId(o.optString("style")) ?: continue
                val shape = IconShape.fromId(o.optString("shape")) ?: IconShape.SQUIRCLE
                updated[pkg] = AppIconConfig(
                    style = style,
                    shape = shape,
                    sizePercent = o.optInt("size", ShortcutConfig.MAX_SIZE_PERCENT),
                    tintColor = o.optInt("tint", 0),
                    cornerRadiusPercent = o.optInt("radius", 0)
                ).normalized()
                count++
            }
            if (count > 0 && updated != current) {
                writeConfigs(p, updated, readList(p, KEY_UNDO_STACK, UNDO_SEP) + encodeConfigs(current), emptyList())
                addHistory(p, "Applied icon pack to $count app(s)")
            }
            count
        } catch (_: Exception) {
            0
        }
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
     * whose intent opens [packageName].
     */
    fun pinRemadeShortcut(
        context: Context,
        packageName: String,
        label: String,
        style: GlassIconStyle
    ): Boolean = pinRemadeShortcut(context, packageName, label, AppIconConfig(style = style))

    /** Pins a home-screen shortcut with the complete per-app glass config. */
    fun pinRemadeShortcut(
        context: Context,
        packageName: String,
        label: String,
        config: AppIconConfig
    ): Boolean {
        val target = launchIntentFor(context, packageName) ?: return false
        return try {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
            val c = config.normalized()
            val icon = IosGlassIconRenderer.renderWidgetToBitmap(
                context = context.applicationContext,
                packageName = packageName,
                style = c.style,
                isDark = true,
                shape = c.shape,
                sizePx = 256,
                tintColor = c.tintColor,
                cornerRadiusPercent = c.cornerRadiusPercent
            )
            val id = "glassvibe_icon_" + packageName.hashCode().toUInt().toString(16) + "_" +
                c.style.id + "_" + c.shape.id + "_" + c.cornerRadiusPercent + "_" +
                shortcutCounter.incrementAndGet()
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
