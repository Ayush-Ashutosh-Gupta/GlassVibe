package com.aagstudios.glassvibe.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.VisibleForTesting
import com.aagstudios.glassvibe.model.ContentAlignmentOption
import com.aagstudios.glassvibe.model.FluidViscosity
import com.aagstudios.glassvibe.model.GlassStyle
import com.aagstudios.glassvibe.model.IconStyleOption
import com.aagstudios.glassvibe.model.WidgetCategory
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.model.WidgetInstanceConfig
import com.aagstudios.glassvibe.model.WidgetItem
import com.aagstudios.glassvibe.model.WidgetSizeType
import com.aagstudios.glassvibe.repository.WidgetCatalogRepository
import com.aagstudios.glassvibe.ui.theme.FontStyleOption
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure Kotlin pending-pin entry & queue matcher (verifiable on pure JVM without Android stubs).
 */
data class PendingPinRecord(
    val pinToken: String,
    val providerSimpleName: String,
    val widgetId: String,
    val customization: WidgetCustomization,
    val createdAtMs: Long
)

data class ProcessedPinRecord(
    val token: String,
    val appWidgetId: Int,
    val processedAtMs: Long
)

object PendingPinQueueMatcher {
    fun popMatching(
        queue: List<PendingPinRecord>,
        providerSimpleName: String,
        pinToken: String?,
        nowMs: Long,
        ttlMs: Long
    ): Pair<PendingPinRecord?, List<PendingPinRecord>> {
        val valid = queue.filter { nowMs - it.createdAtMs <= ttlMs && nowMs >= it.createdAtMs - 60_000L }
        val matchIdx = if (!pinToken.isNullOrBlank()) {
            valid.indexOfFirst {
                it.pinToken == pinToken &&
                    (providerSimpleName.isBlank() || it.providerSimpleName == providerSimpleName)
            }
        } else {
            valid.indexOfFirst { it.providerSimpleName == providerSimpleName }
        }
        if (matchIdx < 0) return null to valid
        val matched = valid[matchIdx]
        val remaining = valid.filterIndexed { index, _ -> index != matchIdx }
        return matched to remaining
    }
}

object ProcessedPinRegistry {
    fun prune(
        records: List<ProcessedPinRecord>,
        nowMs: Long,
        ttlMs: Long,
        maxEntries: Int
    ): List<ProcessedPinRecord> {
        val valid = records.filter {
            it.token.isNotBlank() &&
                nowMs - it.processedAtMs <= ttlMs &&
                nowMs >= it.processedAtMs - 60_000L
        }
        return if (valid.size > maxEntries) valid.takeLast(maxEntries) else valid
    }

    fun record(
        records: List<ProcessedPinRecord>,
        pinToken: String,
        appWidgetId: Int,
        nowMs: Long,
        ttlMs: Long,
        maxEntries: Int
    ): List<ProcessedPinRecord> {
        val valid = prune(records, nowMs, ttlMs, maxEntries)
            .filterNot { it.token == pinToken }
            .toMutableList()
        valid.add(ProcessedPinRecord(token = pinToken, appWidgetId = appWidgetId, processedAtMs = nowMs))
        return if (valid.size > maxEntries) valid.takeLast(maxEntries) else valid
    }
}

/**
 * Per-appWidgetId persistent storage & lifecycle manager.
 * Guarantees each placed widget instance retains completely independent
 * widget design, visual customization, size dimensions, and cleanup on deletion.
 */
object GlassWidgetStore {

    private const val PREFS_NAME = "glass_widget_instances_v2"
    private const val KEY_ACTIVE_IDS = "active_widget_ids"
    private const val KEY_PENDING_PIN_QUEUE = "pending_pin_queue"
    private const val KEY_PROCESSED_PIN_TOKENS = "processed_pin_tokens"
    private const val KEY_PREFIX_INSTANCE = "inst_"
    private const val KEY_PREFIX_DRAFT = "draft_"

    const val PENDING_PIN_TTL_MS = 180_000L
    const val PROCESSED_PIN_TTL_MS = 24 * 60 * 60 * 1000L
    const val MAX_PROCESSED_PIN_TOKENS = 128

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun saveInstance(
        context: Context,
        appWidgetId: Int,
        widgetId: String,
        customization: WidgetCustomization,
        widthDp: Int? = null,
        heightDp: Int? = null,
        sync: Boolean = false
    ): Boolean {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            GlassWidgetLogger.error(context, "GlassWidgetStore", "Refused saveInstance with INVALID_APPWIDGET_ID")
            return false
        }
        val existing = getInstanceOrNull(context, appWidgetId)
        val widgetItem = WidgetCatalogRepository.findById(widgetId)
        val defaultW = widthDp ?: existing?.widthDp ?: ((widgetItem?.sizeType?.targetCols ?: 4) * 70)
        val defaultH = heightDp ?: existing?.heightDp ?: ((widgetItem?.sizeType?.targetRows ?: 2) * 70)

        val config = WidgetInstanceConfig(
            appWidgetId = appWidgetId,
            widgetId = widgetId,
            customization = customization,
            widthDp = defaultW.coerceIn(90, 620),
            heightDp = defaultH.coerceIn(70, 620),
            updatedAtMs = System.currentTimeMillis()
        )

        val p = prefs(context)
        val activeSet = p.getStringSet(KEY_ACTIVE_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        activeSet.add(appWidgetId.toString())

        val editor = p.edit()
            .putString("$KEY_PREFIX_INSTANCE$appWidgetId", serializeInstance(config).toString())
            .putStringSet(KEY_ACTIVE_IDS, activeSet)

        val committed = if (sync) {
            editor.commit()
        } else {
            editor.apply()
            true
        }

        WidgetBitmapCache.invalidateWidget(appWidgetId)
        GlassWidgetLogger.info(
            context,
            "GlassWidgetStore",
            "Saved instance widget='$widgetId' size=${config.widthDp}x${config.heightDp}dp sync=$sync ok=$committed",
            appWidgetId
        )
        return committed
    }

    @Synchronized
    fun updateInstanceSize(context: Context, appWidgetId: Int, widthDp: Int, heightDp: Int) {
        val existing = getInstanceOrNull(context, appWidgetId) ?: return
        val clampedW = widthDp.coerceIn(90, 620)
        val clampedH = heightDp.coerceIn(70, 620)
        if (existing.widthDp == clampedW && existing.heightDp == clampedH) return

        val updated = existing.copy(
            widthDp = clampedW,
            heightDp = clampedH,
            updatedAtMs = System.currentTimeMillis()
        )
        prefs(context).edit()
            .putString("$KEY_PREFIX_INSTANCE$appWidgetId", serializeInstance(updated).toString())
            .apply()
        WidgetBitmapCache.invalidateWidget(appWidgetId)
        GlassWidgetLogger.info(
            context,
            "GlassWidgetStore",
            "Updated size to ${clampedW}x${clampedH}dp",
            appWidgetId
        )
    }

    @Synchronized
    fun getInstanceOrNull(context: Context, appWidgetId: Int): WidgetInstanceConfig? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        val raw = prefs(context).getString("$KEY_PREFIX_INSTANCE$appWidgetId", null) ?: return null
        return deserializeInstance(raw, appWidgetId)
    }

    /**
     * Resolves an installed appWidgetId's configuration. If this ID has never been bound yet
     * (for instance during initial pin callback or launcher widget-picker creation), pops a
     * matching pending pin entry or falls back cleanly and persists synchronously.
     */
    @Synchronized
    fun resolveOrBindInstance(
        context: Context,
        appWidgetId: Int,
        providerSimpleName: String,
        fallbackCategory: WidgetCategory
    ): Pair<WidgetItem, WidgetInstanceConfig> {
        val existing = getInstanceOrNull(context, appWidgetId)
        if (existing != null) {
            val widget = WidgetCatalogRepository.findById(existing.widgetId)
                ?: defaultWidgetForCategory(fallbackCategory)
            return widget to existing
        }

        // 1. Check ONLY un-tokenized pending pin entries so onUpdate never steals a concurrent
        // requestPinAppWidget entry that is awaiting its exact pinToken callback.
        val pending = popUntokenizedPendingPin(context, providerSimpleName)
        if (pending != null) {
            val widget = WidgetCatalogRepository.findById(pending.first)
                ?: defaultWidgetForCategory(fallbackCategory)
            saveInstance(context, appWidgetId, widget.id, pending.second, sync = true)
            val bound = getInstanceOrNull(context, appWidgetId)!!
            GlassWidgetLogger.info(
                context,
                "GlassWidgetStore",
                "Bound from untokenized pending pin queue: widget='${widget.id}' provider=$providerSimpleName",
                appWidgetId
            )
            return widget to bound
        }

        // 2. Check explicit draft for picker if user recently selected one in Studio
        val draft = consumeDraftForProvider(context, providerSimpleName)
        if (draft != null) {
            val widget = WidgetCatalogRepository.findById(draft.first)
                ?: defaultWidgetForCategory(fallbackCategory)
            saveInstance(context, appWidgetId, widget.id, draft.second, sync = true)
            val bound = getInstanceOrNull(context, appWidgetId)!!
            GlassWidgetLogger.info(
                context,
                "GlassWidgetStore",
                "Bound from provider draft: widget='${widget.id}' provider=$providerSimpleName",
                appWidgetId
            )
            return widget to bound
        }

        // 3. Fallback default for category (persisted per appWidgetId so future edits are isolated)
        val fallbackWidget = defaultWidgetForCategory(fallbackCategory)
        saveInstance(context, appWidgetId, fallbackWidget.id, fallbackWidget.defaultCustomization, sync = true)
        val bound = getInstanceOrNull(context, appWidgetId)!!
        GlassWidgetLogger.info(
            context,
            "GlassWidgetStore",
            "Bound fallback category default: widget='${fallbackWidget.id}' provider=$providerSimpleName",
            appWidgetId
        )
        return fallbackWidget to bound
    }

    @Synchronized
    fun deleteInstance(context: Context, appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val p = prefs(context)
        val activeSet = p.getStringSet(KEY_ACTIVE_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        activeSet.remove(appWidgetId.toString())
        p.edit()
            .remove("$KEY_PREFIX_INSTANCE$appWidgetId")
            .putStringSet(KEY_ACTIVE_IDS, activeSet)
            .commit()
        WidgetBitmapCache.invalidateWidget(appWidgetId)
        GlassWidgetBitmapRenderer.clearWidgetState(appWidgetId)
        GlassWidgetLogger.info(context, "GlassWidgetStore", "Deleted instance config", appWidgetId)
    }

    @Synchronized
    fun getAllActiveInstances(context: Context): List<WidgetInstanceConfig> {
        val p = prefs(context)
        val ids = p.getStringSet(KEY_ACTIVE_IDS, emptySet()).orEmpty()
        return ids.mapNotNull { idStr ->
            val id = idStr.toIntOrNull() ?: return@mapNotNull null
            getInstanceOrNull(context, id)
        }.sortedByDescending { it.updatedAtMs }
    }

    fun hasAnyActiveWidgets(context: Context): Boolean {
        return try {
            val mgr = AppWidgetManager.getInstance(context) ?: return false
            AppWidgetPinHelper.allProviderClasses.any { providerClass ->
                val ids = mgr.getAppWidgetIds(ComponentName(context, providerClass))
                ids != null && ids.isNotEmpty()
            }
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun applyCustomizationToAllWidgets(
        context: Context,
        transform: (WidgetItem, WidgetCustomization) -> WidgetCustomization
    ): Int {
        val instances = getAllActiveInstances(context)
        var updatedCount = 0
        instances.forEach { instance ->
            val widget = WidgetCatalogRepository.findById(instance.widgetId) ?: return@forEach
            val nextCustom = transform(widget, instance.customization)
            if (saveInstance(
                    context = context,
                    appWidgetId = instance.appWidgetId,
                    widgetId = instance.widgetId,
                    customization = nextCustom,
                    widthDp = instance.widthDp,
                    heightDp = instance.heightDp,
                    sync = true
                )
            ) {
                updatedCount++
            }
        }
        WidgetBitmapCache.clear()
        return updatedCount
    }

    @Synchronized
    fun enqueuePendingPin(
        context: Context,
        providerSimpleName: String,
        widget: WidgetItem,
        customization: WidgetCustomization,
        pinToken: String = ""
    ) {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val arr = try {
            JSONArray(p.getString(KEY_PENDING_PIN_QUEUE, "[]"))
        } catch (_: Exception) {
            JSONArray()
        }

        val cleaned = JSONArray()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            if (now - item.optLong("ts", 0L) <= PENDING_PIN_TTL_MS) {
                cleaned.put(item)
            }
        }
        cleaned.put(
            JSONObject().apply {
                put("token", pinToken)
                put("provider", providerSimpleName)
                put("widgetId", widget.id)
                put("custom", serializeCustomization(customization))
                put("ts", now)
            }
        )
        p.edit()
            .putString(KEY_PENDING_PIN_QUEUE, cleaned.toString())
            .putString(
                "$KEY_PREFIX_DRAFT$providerSimpleName",
                JSONObject().apply {
                    put("widgetId", widget.id)
                    put("custom", serializeCustomization(customization))
                    put("ts", now)
                }.toString()
            )
            .commit()
        GlassWidgetLogger.info(
            context,
            "GlassWidgetStore",
            "Enqueued pending pin token='$pinToken' widget='${widget.id}' provider=$providerSimpleName"
        )
    }

    @Synchronized
    fun popPendingPin(
        context: Context,
        providerSimpleName: String,
        pinToken: String? = null
    ): Pair<String, WidgetCustomization>? {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val arr = try {
            JSONArray(p.getString(KEY_PENDING_PIN_QUEUE, "[]"))
        } catch (_: Exception) {
            return null
        }

        val records = mutableListOf<PendingPinRecord>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val widgetId = item.optString("widgetId")
            val customObj = item.optJSONObject("custom")
            if (widgetId.isBlank() || customObj == null) continue
            records.add(
                PendingPinRecord(
                    pinToken = item.optString("token", ""),
                    providerSimpleName = item.optString("provider", ""),
                    widgetId = widgetId,
                    customization = deserializeCustomization(customObj),
                    createdAtMs = item.optLong("ts", 0L)
                )
            )
        }

        val (matched, remaining) = PendingPinQueueMatcher.popMatching(
            queue = records,
            providerSimpleName = providerSimpleName,
            pinToken = pinToken,
            nowMs = now,
            ttlMs = PENDING_PIN_TTL_MS
        )

        val remainingArr = JSONArray()
        for (rec in remaining) {
            remainingArr.put(
                JSONObject().apply {
                    put("token", rec.pinToken)
                    put("provider", rec.providerSimpleName)
                    put("widgetId", rec.widgetId)
                    put("custom", serializeCustomization(rec.customization))
                    put("ts", rec.createdAtMs)
                }
            )
        }
        p.edit().putString(KEY_PENDING_PIN_QUEUE, remainingArr.toString()).commit()
        return matched?.let { it.widgetId to it.customization }
    }

    @Synchronized
    fun cleanupExpiredPendingPins(context: Context) {
        val p = prefs(context)
        val raw = p.getString(KEY_PENDING_PIN_QUEUE, null) ?: return
        val now = System.currentTimeMillis()
        val arr = try {
            JSONArray(raw)
        } catch (_: Exception) {
            return
        }
        val valid = JSONArray()
        var changed = false
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            if (now - item.optLong("ts", 0L) <= PENDING_PIN_TTL_MS) {
                valid.put(item)
            } else {
                changed = true
            }
        }
        if (changed) {
            p.edit().putString(KEY_PENDING_PIN_QUEUE, valid.toString()).apply()
        }
    }

    @Synchronized
    private fun popUntokenizedPendingPin(
        context: Context,
        providerSimpleName: String
    ): Pair<String, WidgetCustomization>? {
        val p = prefs(context)
        val now = System.currentTimeMillis()
        val arr = try {
            JSONArray(p.getString(KEY_PENDING_PIN_QUEUE, "[]"))
        } catch (_: Exception) {
            return null
        }
        val remaining = JSONArray()
        var matched: Pair<String, WidgetCustomization>? = null
        var modified = false
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val ts = item.optLong("ts", 0L)
            if (now - ts > PENDING_PIN_TTL_MS) {
                modified = true
                continue
            }
            val token = item.optString("token", "")
            val provider = item.optString("provider", "")
            val widgetId = item.optString("widgetId", "")
            val customObj = item.optJSONObject("custom")
            if (matched == null && token.isBlank() && provider == providerSimpleName && widgetId.isNotBlank() && customObj != null) {
                matched = widgetId to deserializeCustomization(customObj)
                modified = true
            } else {
                remaining.put(item)
            }
        }
        if (modified) {
            p.edit().putString(KEY_PENDING_PIN_QUEUE, remaining.toString()).commit()
        }
        return matched
    }

    @Synchronized
    fun removePendingPinByToken(context: Context, pinToken: String?): Boolean {
        if (pinToken.isNullOrBlank()) return false
        val p = prefs(context)
        val raw = p.getString(KEY_PENDING_PIN_QUEUE, null) ?: return false
        val now = System.currentTimeMillis()
        val arr = try {
            JSONArray(raw)
        } catch (_: Exception) {
            return false
        }
        val remaining = JSONArray()
        var removed = false
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val tok = item.optString("token", "")
            val expired = now - item.optLong("ts", 0L) > PENDING_PIN_TTL_MS
            if (tok == pinToken) {
                removed = true
                continue
            }
            if (!expired) {
                remaining.put(item)
            }
        }
        if (removed) {
            p.edit().putString(KEY_PENDING_PIN_QUEUE, remaining.toString()).commit()
            GlassWidgetLogger.info(context, "GlassWidgetStore", "Removed stale/failed pending pin token='$pinToken'")
        }
        return removed
    }

    @Synchronized
    fun pendingPinCount(context: Context): Int {
        val raw = prefs(context).getString(KEY_PENDING_PIN_QUEUE, null) ?: return 0
        val now = System.currentTimeMillis()
        val arr = try {
            JSONArray(raw)
        } catch (_: Exception) {
            return 0
        }
        var count = 0
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            if (now - item.optLong("ts", 0L) <= PENDING_PIN_TTL_MS) count++
        }
        return count
    }

    private fun loadProcessedPinRecordsLocked(context: Context, nowMs: Long): Pair<List<ProcessedPinRecord>, Boolean> {
        val raw = prefs(context).getString(KEY_PROCESSED_PIN_TOKENS, null) ?: return emptyList<ProcessedPinRecord>() to false
        val arr = try {
            JSONArray(raw)
        } catch (_: Exception) {
            return emptyList<ProcessedPinRecord>() to true
        }
        val parsed = ArrayList<ProcessedPinRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val tok = obj.optString("token", "")
            if (tok.isBlank()) continue
            parsed.add(
                ProcessedPinRecord(
                    token = tok,
                    appWidgetId = obj.optInt("appWidgetId", AppWidgetManager.INVALID_APPWIDGET_ID),
                    processedAtMs = obj.optLong("ts", 0L)
                )
            )
        }
        val pruned = ProcessedPinRegistry.prune(
            records = parsed,
            nowMs = nowMs,
            ttlMs = PROCESSED_PIN_TTL_MS,
            maxEntries = MAX_PROCESSED_PIN_TOKENS
        )
        return pruned to (pruned.size != parsed.size)
    }

    private fun saveProcessedPinRecordsLocked(context: Context, records: List<ProcessedPinRecord>) {
        val arr = JSONArray()
        for (rec in records) {
            arr.put(
                JSONObject().apply {
                    put("token", rec.token)
                    put("appWidgetId", rec.appWidgetId)
                    put("ts", rec.processedAtMs)
                }
            )
        }
        prefs(context).edit()
            .putString(KEY_PROCESSED_PIN_TOKENS, arr.toString())
            .commit()
    }

    @Synchronized
    fun isPinTokenProcessed(
        context: Context,
        pinToken: String?,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (pinToken.isNullOrBlank()) return false
        val (valid, changed) = loadProcessedPinRecordsLocked(context, nowMs)
        if (changed) {
            saveProcessedPinRecordsLocked(context, valid)
        }
        return valid.any { it.token == pinToken }
    }

    @Synchronized
    fun isAppWidgetIdConfirmedByDifferentToken(
        context: Context,
        appWidgetId: Int,
        pinToken: String?,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return false
        val (valid, changed) = loadProcessedPinRecordsLocked(context, nowMs)
        if (changed) {
            saveProcessedPinRecordsLocked(context, valid)
        }
        return valid.any { rec ->
            rec.appWidgetId == appWidgetId && (pinToken.isNullOrBlank() || rec.token != pinToken)
        }
    }

    @Synchronized
    fun markPinTokenProcessed(
        context: Context,
        pinToken: String?,
        appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (pinToken.isNullOrBlank()) return
        val (current, _) = loadProcessedPinRecordsLocked(context, nowMs)
        val updated = ProcessedPinRegistry.record(
            records = current,
            pinToken = pinToken,
            appWidgetId = appWidgetId,
            nowMs = nowMs,
            ttlMs = PROCESSED_PIN_TTL_MS,
            maxEntries = MAX_PROCESSED_PIN_TOKENS
        )
        saveProcessedPinRecordsLocked(context, updated)
    }

    @Synchronized
    fun processedPinCount(context: Context, nowMs: Long = System.currentTimeMillis()): Int {
        val (valid, changed) = loadProcessedPinRecordsLocked(context, nowMs)
        if (changed) {
            saveProcessedPinRecordsLocked(context, valid)
        }
        return valid.size
    }

    @VisibleForTesting
    @Synchronized
    internal fun clearProcessedPinTokensForTests(context: Context) {
        prefs(context).edit().remove(KEY_PROCESSED_PIN_TOKENS).commit()
    }

    @Synchronized
    fun bindPendingPinIfNeeded(
        context: Context,
        appWidgetId: Int,
        providerSimpleName: String,
        fallbackWidgetId: String?,
        fallbackCustomization: WidgetCustomization?,
        pinToken: String? = null
    ): WidgetInstanceConfig? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            removePendingPinByToken(context, pinToken)
            GlassWidgetLogger.error(context, "GlassWidgetStore", "bindPendingPinIfNeeded called with INVALID_APPWIDGET_ID")
            return null
        }

        if (isAppWidgetIdConfirmedByDifferentToken(context, appWidgetId, pinToken)) {
            removePendingPinByToken(context, pinToken)
            GlassWidgetLogger.error(
                context,
                "GlassWidgetStore",
                "Rejected mismatched callback: appWidgetId=#$appWidgetId already confirmed by another pinToken",
                appWidgetId = appWidgetId
            )
            return null
        }

        val existing = getInstanceOrNull(context, appWidgetId)
        val pending = popPendingPin(context, providerSimpleName, pinToken)

        val candidateWidgetId = pending?.first ?: fallbackWidgetId
        if (!candidateWidgetId.isNullOrBlank() && providerSimpleName.isNotBlank()) {
            val catalogWidget = WidgetCatalogRepository.findById(candidateWidgetId)
            if (catalogWidget != null) {
                val expectedProvider = AppWidgetPinHelper.getProviderClassForCategory(catalogWidget.category).simpleName
                if (expectedProvider != providerSimpleName) {
                    GlassWidgetLogger.error(
                        context,
                        "GlassWidgetStore",
                        "Rejected crossed pin binding: widget='$candidateWidgetId' belongs to $expectedProvider, not $providerSimpleName",
                        appWidgetId = appWidgetId
                    )
                    return null
                }
            }
        }

        if (existing != null) {
            if (pending != null && !pinToken.isNullOrBlank()) {
                saveInstance(context, appWidgetId, pending.first, pending.second, sync = true)
                return getInstanceOrNull(context, appWidgetId)
            }
            return existing
        }

        if (pending != null) {
            saveInstance(context, appWidgetId, pending.first, pending.second, sync = true)
            return getInstanceOrNull(context, appWidgetId)
        }
        if (!fallbackWidgetId.isNullOrBlank() && fallbackCustomization != null) {
            saveInstance(context, appWidgetId, fallbackWidgetId, fallbackCustomization, sync = true)
            return getInstanceOrNull(context, appWidgetId)
        }
        if (!fallbackWidgetId.isNullOrBlank()) {
            val catalogDefault = WidgetCatalogRepository.findById(fallbackWidgetId)?.defaultCustomization
                ?: WidgetCustomization()
            saveInstance(context, appWidgetId, fallbackWidgetId, catalogDefault, sync = true)
            return getInstanceOrNull(context, appWidgetId)
        }
        GlassWidgetLogger.warn(
            context,
            "GlassWidgetStore",
            "No pending pin or fallback found during bindPendingPinIfNeeded",
            appWidgetId
        )
        return null
    }

    @Synchronized
    fun saveDraftForProvider(
        context: Context,
        providerSimpleName: String,
        widget: WidgetItem,
        customization: WidgetCustomization
    ) {
        prefs(context).edit()
            .putString(
                "$KEY_PREFIX_DRAFT$providerSimpleName",
                JSONObject().apply {
                    put("widgetId", widget.id)
                    put("custom", serializeCustomization(customization))
                    put("ts", System.currentTimeMillis())
                }.toString()
            )
            .apply()
    }

    @Synchronized
    fun peekDraftForProvider(context: Context, providerSimpleName: String): Pair<String, WidgetCustomization>? {
        val raw = prefs(context).getString("$KEY_PREFIX_DRAFT$providerSimpleName", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val ts = obj.optLong("ts", 0L)
            if (System.currentTimeMillis() - ts > 3_600_000L) return null
            val id = obj.optString("widgetId")
            val custom = obj.optJSONObject("custom")?.let { deserializeCustomization(it) } ?: return null
            if (id.isBlank()) null else id to custom
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    private fun consumeDraftForProvider(context: Context, providerSimpleName: String): Pair<String, WidgetCustomization>? {
        val result = peekDraftForProvider(context, providerSimpleName)
        prefs(context).edit().remove("$KEY_PREFIX_DRAFT$providerSimpleName").apply()
        return result
    }

    private fun defaultWidgetForCategory(category: WidgetCategory): WidgetItem {
        return WidgetCatalogRepository.getWidgetsByCategory(category).firstOrNull()
            ?: WidgetCatalogRepository.allWidgets.first()
    }

    private fun serializeInstance(config: WidgetInstanceConfig): JSONObject = JSONObject().apply {
        put("appWidgetId", config.appWidgetId)
        put("widgetId", config.widgetId)
        put("widthDp", config.widthDp)
        put("heightDp", config.heightDp)
        put("updatedAtMs", config.updatedAtMs)
        put("custom", serializeCustomization(config.customization))
    }

    private fun deserializeInstance(raw: String, appWidgetId: Int): WidgetInstanceConfig? {
        return try {
            val obj = JSONObject(raw)
            val widgetId = obj.optString("widgetId")
            if (widgetId.isBlank()) return null
            val customObj = obj.optJSONObject("custom")
            val custom = if (customObj != null) deserializeCustomization(customObj) else WidgetCustomization()
            WidgetInstanceConfig(
                appWidgetId = appWidgetId,
                widgetId = widgetId,
                customization = custom,
                widthDp = obj.optInt("widthDp", 220),
                heightDp = obj.optInt("heightDp", 110),
                updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
            )
        } catch (_: Exception) {
            null
        }
    }

    fun deserializeCustomizationFromJson(json: String?): WidgetCustomization? {
        if (json.isNullOrBlank()) return null
        return try {
            deserializeCustomization(JSONObject(json))
        } catch (_: Exception) {
            null
        }
    }

    fun serializeCustomization(c: WidgetCustomization): JSONObject = JSONObject().apply {
        put("glassStyle", c.glassStyle.name)
        put("isDarkGlass", c.isDarkGlass)
        put("glassAlpha", c.glassAlpha.toDouble())
        put("tintIndex", c.tintIndex)
        put("paletteId", c.paletteId)
        put("secondaryTintIndex", c.secondaryTintIndex)
        if (c.customAccentArgb != null) put("customAccentArgb", c.customAccentArgb)
        put("gradientAngleDeg", c.gradientAngleDeg.toDouble())
        put("borderOpacity", c.borderOpacity.toDouble())
        put("borderWidthDp", c.borderWidthDp.toDouble())
        put("cornerRadiusDp", c.cornerRadiusDp)
        put("shadowIntensity", c.shadowIntensity.toDouble())
        put("glowIntensity", c.glowIntensity.toDouble())
        put("fontStyle", c.fontStyle.name)
        put("textScale", c.textScale.toDouble())
        put("iconStyle", c.iconStyle.name)
        put("contentAlignment", c.contentAlignment.name)
        put("wallpaperIndex", c.wallpaperIndex)
        put("layoutVariant", c.layoutVariant)
        if (c.sizeOverride != null) put("sizeOverride", c.sizeOverride.name)
        put("showHeader", c.showHeader)
        put("showSubtitle", c.showSubtitle)
        put("showBadge", c.showBadge)
        put("showSecondaryMetric", c.showSecondaryMetric)
        put("manualLiquidLevel", c.manualLiquidLevel.toDouble())
        put("manualTiltAngleDeg", c.manualTiltAngleDeg.toDouble())
        put("useSensorPhysics", c.useSensorPhysics)
        put("viscosity", c.viscosity.name)
        put("presetName", c.presetName)
    }

    fun deserializeCustomization(obj: JSONObject): WidgetCustomization {
        val style = obj.optString("glassStyle").let { name ->
            GlassStyle.entries.find { it.name == name } ?: GlassStyle.FROSTED
        }
        val font = obj.optString("fontStyle").let { name ->
            FontStyleOption.entries.find { it.name == name } ?: FontStyleOption.MODERN_SANS
        }
        val icon = obj.optString("iconStyle").let { name ->
            IconStyleOption.entries.find { it.name == name } ?: IconStyleOption.FILLED
        }
        val alignment = obj.optString("contentAlignment").let { name ->
            ContentAlignmentOption.entries.find { it.name == name } ?: ContentAlignmentOption.START
        }
        val visc = obj.optString("viscosity").let { name ->
            FluidViscosity.entries.find { it.name == name } ?: FluidViscosity.WATER
        }
        val sizeOverride = if (obj.has("sizeOverride")) {
            WidgetSizeType.entries.find { it.name == obj.optString("sizeOverride") }
        } else null
        val customAccent = if (obj.has("customAccentArgb") && !obj.isNull("customAccentArgb")) {
            obj.optLong("customAccentArgb")
        } else null

        return WidgetCustomization(
            glassStyle = style,
            isDarkGlass = obj.optBoolean("isDarkGlass", true),
            glassAlpha = obj.optDouble("glassAlpha", 0.24).toFloat(),
            tintIndex = obj.optInt("tintIndex", 0),
            secondaryTintIndex = obj.optInt("secondaryTintIndex", 4),
            customAccentArgb = customAccent,
            paletteId = obj.optString("paletteId", ""),
            gradientAngleDeg = obj.optDouble("gradientAngleDeg", 135.0).toFloat(),
            borderOpacity = obj.optDouble("borderOpacity", 0.55).toFloat(),
            borderWidthDp = obj.optDouble("borderWidthDp", 1.5).toFloat(),
            cornerRadiusDp = obj.optInt("cornerRadiusDp", 24),
            shadowIntensity = obj.optDouble("shadowIntensity", 0.55).toFloat(),
            glowIntensity = obj.optDouble("glowIntensity", 0.65).toFloat(),
            fontStyle = font,
            textScale = obj.optDouble("textScale", 1.0).toFloat(),
            iconStyle = icon,
            contentAlignment = alignment,
            wallpaperIndex = obj.optInt("wallpaperIndex", 0),
            layoutVariant = obj.optInt("layoutVariant", 0),
            sizeOverride = sizeOverride,
            showHeader = obj.optBoolean("showHeader", true),
            showSubtitle = obj.optBoolean("showSubtitle", true),
            showBadge = obj.optBoolean("showBadge", true),
            showSecondaryMetric = obj.optBoolean("showSecondaryMetric", true),
            manualLiquidLevel = obj.optDouble("manualLiquidLevel", 0.65).toFloat(),
            manualTiltAngleDeg = obj.optDouble("manualTiltAngleDeg", 0.0).toFloat(),
            useSensorPhysics = obj.optBoolean("useSensorPhysics", true),
            viscosity = visc,
            presetName = obj.optString("presetName", "Frosted Glass")
        )
    }
}
