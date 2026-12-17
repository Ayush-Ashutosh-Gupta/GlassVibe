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

/** Package, label and glass style for one shortcut widget slot. */
data class ShortcutConfig(
    val packageName: String,
    val label: String,
    val style: GlassIconStyle
)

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

    fun encode(config: ShortcutConfig): String =
        config.packageName.replace(SEP, " ") + SEP +
            config.label.replace(SEP, " ") + SEP +
            config.style.id

    fun decode(raw: String?): ShortcutConfig? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(SEP)
        if (parts.size < 3) return null
        val pkg = parts[0].trim()
        if (pkg.isEmpty()) return null
        val style = GlassIconStyle.fromId(parts[2].trim()) ?: return null
        return ShortcutConfig(packageName = pkg, label = parts[1].trim().ifEmpty { pkg }, style = style)
    }

    fun load(context: Context, appWidgetId: Int): ShortcutConfig? =
        decode(prefs(context).getString(key(appWidgetId), null))

    fun save(context: Context, appWidgetId: Int, config: ShortcutConfig) {
        prefs(context).edit().putString(key(appWidgetId), encode(config)).commit()
        version.incrementAndGet()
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
