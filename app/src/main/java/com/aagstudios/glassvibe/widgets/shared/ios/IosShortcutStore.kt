package com.aagstudios.glassvibe.widgets.shared.ios

import android.content.Context
import java.util.concurrent.atomic.AtomicLong

/** The seven glass finishes available for every app shortcut icon. */
enum class GlassIconStyle(
    val id: String,
    val label: String
) {
    CLEAR_CRYSTAL("clear_crystal", "Clear Crystal"),
    FROSTED("frosted", "Frosted"),
    DARK_CRYSTAL("dark_crystal", "Dark Crystal"),
    TINTED("tinted", "Tinted"),
    OUTLINE("outline", "Outline"),
    NEON_GLOW("neon_glow", "Neon Glow"),
    COLOURED_GLASS("coloured_glass", "Coloured Glass");

    companion object {
        fun fromId(id: String?): GlassIconStyle? = entries.firstOrNull { it.id == id }
    }
}

/** Silhouette used to clip the real app icon on the home screen. */
enum class IconShape(
    val id: String,
    val label: String
) {
    CIRCLE("circle", "Circle"),
    SQUIRCLE("squircle", "Squircle"),
    ROUNDED_SQUARE("rounded_square", "Rounded Square");

    companion object {
        fun fromId(id: String?): IconShape? = entries.firstOrNull { it.id == id }
    }
}

/** Label typeface choice for a shortcut widget. */
enum class LabelFont(
    val id: String,
    val label: String
) {
    SYSTEM("system", "System"),
    BOLD("bold", "Bold"),
    SERIF("serif", "Serif"),
    MONO("mono", "Mono");

    companion object {
        fun fromId(id: String?): LabelFont? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Package, label, glass style and optional icon customisation for one shortcut widget slot.
 * The last six fields are optional with defaults so older three-field encodings stay readable.
 */
data class ShortcutConfig(
    val packageName: String,
    val label: String,
    val style: GlassIconStyle,
    val shape: IconShape = IconShape.SQUIRCLE,
    val sizePercent: Int = 100,
    val tintColor: Int = 0,
    val showLabel: Boolean = false,
    val labelFont: LabelFont = LabelFont.SYSTEM,
    val labelColor: Int = 0,
    val cornerRadiusPercent: Int = 0
) {
    companion object {
        const val MIN_SIZE_PERCENT = 55
        const val MAX_SIZE_PERCENT = 100
    }
}

/**
 * Persistent storage for Phase 7 glass app shortcut widgets. One encoded [ShortcutConfig]
 * per appWidgetId in `glassvibe_ios_shortcuts`, plus short-lived pin drafts that bridge
 * requestPinAppWidget confirmation back to the assigned appWidgetId.
 */
object IosShortcutStore {

    private const val PREFS = "glassvibe_ios_shortcuts"
    private const val KEY_PREFIX = "shortcut_"
    private const val PIN_DRAFT_PREFIX = "pin_draft_"
    private const val DRAFT_PREFIX = "draft_"
    private const val SEP = "\u001F"
    private const val DRAFT_TTL_MS = 3_600_000L

    private val version = AtomicLong(0L)

    fun storeVersion(): Long = version.get()

    private fun key(appWidgetId: Int): String = KEY_PREFIX + appWidgetId

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun encode(config: ShortcutConfig): String = listOf(
        config.packageName.replace(SEP, " "),
        config.label.replace(SEP, " "),
        config.style.id,
        config.shape.id,
        config.sizePercent.coerceIn(ShortcutConfig.MIN_SIZE_PERCENT, ShortcutConfig.MAX_SIZE_PERCENT).toString(),
        config.tintColor.toString(),
        if (config.showLabel) "1" else "0",
        config.labelFont.id,
        config.labelColor.toString(),
        config.cornerRadiusPercent.coerceIn(0, 100).toString()
    ).joinToString(SEP)

    fun decode(raw: String?): ShortcutConfig? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(SEP)
        if (parts.size < 3) return null
        val pkg = parts[0].trim()
        if (pkg.isEmpty()) return null
        val style = GlassIconStyle.fromId(parts[2].trim()) ?: return null
        val shape = parts.getOrNull(3)?.trim()?.let { IconShape.fromId(it) } ?: IconShape.SQUIRCLE
        val sizePercent = parts.getOrNull(4)?.trim()?.toIntOrNull()
            ?.coerceIn(ShortcutConfig.MIN_SIZE_PERCENT, ShortcutConfig.MAX_SIZE_PERCENT) ?: 100
        val tintColor = parts.getOrNull(5)?.trim()?.toIntOrNull() ?: 0
        val showLabel = when (parts.getOrNull(6)?.trim()?.lowercase()) {
            "1", "true" -> true
            else -> false
        }
        val labelFont = LabelFont.fromId(parts.getOrNull(7)?.trim()) ?: LabelFont.SYSTEM
        val labelColor = parts.getOrNull(8)?.trim()?.toIntOrNull() ?: 0
        val cornerRadiusPercent = (parts.getOrNull(9)?.trim()?.toIntOrNull() ?: 0).coerceIn(0, 100)
        return ShortcutConfig(
            packageName = pkg,
            label = parts[1].trim().ifEmpty { pkg },
            style = style,
            shape = shape,
            sizePercent = sizePercent,
            tintColor = tintColor,
            showLabel = showLabel,
            labelFont = labelFont,
            labelColor = labelColor,
            cornerRadiusPercent = cornerRadiusPercent
        )
    }

    fun load(context: Context, appWidgetId: Int): ShortcutConfig? =
        decode(prefs(context).getString(key(appWidgetId), null))

    fun save(context: Context, appWidgetId: Int, config: ShortcutConfig) {
        prefs(context).edit().putString(key(appWidgetId), encode(config)).commit()
        version.incrementAndGet()
    }

    /** Removes saved shortcut configs that point to an uninstalled package. */
    fun clearWidgetsForPackage(context: Context, packageName: String): Int {
        if (packageName.isBlank()) return 0
        val p = prefs(context)
        val editor = p.edit()
        var removed = 0
        for (entry in p.all.entries.toList()) {
            val key = entry.key
            if (!key.startsWith(KEY_PREFIX) && !key.startsWith(PIN_DRAFT_PREFIX) && !key.startsWith(DRAFT_PREFIX)) continue
            val raw = entry.value as? String ?: continue
            val config = decode(raw) ?: continue
            if (config.packageName == packageName) {
                editor.remove(key)
                removed++
            }
        }
        if (removed > 0) {
            editor.commit()
            version.incrementAndGet()
        }
        return removed
    }

    fun clearWidget(context: Context, appWidgetId: Int) {
        prefs(context).edit().remove(key(appWidgetId)).commit()
        version.incrementAndGet()
    }

    fun migrateWidget(context: Context, oldAppWidgetId: Int, newAppWidgetId: Int) {
        if (oldAppWidgetId == newAppWidgetId) return
        val p = prefs(context)
        val raw = p.getString(key(oldAppWidgetId), null) ?: return
        p.edit().putString(key(newAppWidgetId), raw).remove(key(oldAppWidgetId)).commit()
        version.incrementAndGet()
    }

    /** Saves the app/style the user picked before requestPinAppWidget confirmation. */
    fun savePinDraft(context: Context, pinToken: String?, config: ShortcutConfig) {
        if (pinToken.isNullOrBlank()) return
        prefs(context).edit().putString(PIN_DRAFT_PREFIX + pinToken, encode(config)).commit()
    }

    fun consumePinDraft(context: Context, pinToken: String?): ShortcutConfig? {
        if (pinToken.isNullOrBlank()) return null
        val p = prefs(context)
        val k = PIN_DRAFT_PREFIX + pinToken
        val config = decode(p.getString(k, null))
        if (config != null) p.edit().remove(k).commit()
        return config
    }

    /** Generic provider draft used when a launcher picker placement must open configured. */
    fun saveDraft(context: Context, providerSimpleName: String, config: ShortcutConfig) {
        prefs(context).edit()
            .putString(DRAFT_PREFIX + providerSimpleName, encode(config))
            .commit()
        version.incrementAndGet()
    }

    fun peekDraft(context: Context, providerSimpleName: String): ShortcutConfig? =
        decode(prefs(context).getString(DRAFT_PREFIX + providerSimpleName, null))

    fun consumeDraft(context: Context, providerSimpleName: String): ShortcutConfig? {
        val p = prefs(context)
        val k = DRAFT_PREFIX + providerSimpleName
        val config = decode(p.getString(k, null))
        if (config != null) p.edit().remove(k).commit()
        return config
    }

    @androidx.annotation.VisibleForTesting
    fun clearAllForTests(context: Context) {
        prefs(context).edit().clear().commit()
        version.incrementAndGet()
    }

    /** Exposed for freshness checks in tests without a Context. */
    fun isFresh(tsMs: Long, nowMs: Long): Boolean = nowMs - tsMs <= DRAFT_TTL_MS
}
