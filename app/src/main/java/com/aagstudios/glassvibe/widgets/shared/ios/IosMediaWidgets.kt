package com.aagstudios.glassvibe.widgets.shared.ios

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.SystemClock
import android.text.TextPaint
import com.aagstudios.glassvibe.model.WidgetCustomization
import com.aagstudios.glassvibe.utils.MediaStatusInfo
import com.aagstudios.glassvibe.utils.RealSystemDataState
import com.aagstudios.glassvibe.widgets.shared.SharedGlyph
import com.aagstudios.glassvibe.widgets.shared.WidgetVisualTokens
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * Phase 4 iOS-style media and music widgets.
 * All values come from the live media session snapshot in [RealSystemDataState.media].
 * Button actions are real RemoteViews buttons added by HybridWidgetRemoteViewsBinder.
 */
object IosMediaWidgets {

    val DRAW_IDS = setOf(
        "music_now_playing",
        "music_album_art",
        "music_controls",
        "music_minimal",
        "music_large",
        "music_visualizer",
        "music_cassette",
        "music_audio_output",
        "music_playlist_shortcut",
        "music_app_launch"
    )

    // ---- Pure helpers (used by drawing and tests) ----

    fun hasSession(media: MediaStatusInfo): Boolean =
        media.hasSessionMetadata || media.title.isNotBlank() || media.artist.isNotBlank()

    fun trackTitle(media: MediaStatusInfo): String =
        if (!hasSession(media)) "Nothing playing"
        else IosKit.sanitizeLabel(media.title, "Unknown track")

    fun trackArtist(media: MediaStatusInfo): String =
        if (!hasSession(media)) "Open music to start"
        else IosKit.sanitizeLabel(media.artist.ifBlank { media.album }, "Unknown artist")

    /** Real playback position with forward extrapolation while playing. */
    fun livePositionMs(media: MediaStatusInfo, nowElapsedMs: Long): Long {
        val duration = media.durationMs.coerceAtLeast(0L)
        val base = media.positionMs.coerceAtLeast(0L)
        if (!media.isPlaying || duration <= 0L || media.lastUpdateElapsedMs <= 0L) {
            return if (duration > 0L) base.coerceAtMost(duration) else base
        }
        val delta = (nowElapsedMs - media.lastUpdateElapsedMs).coerceAtLeast(0L)
        val speed = media.playbackSpeed.coerceAtLeast(0f)
        val pos = base + (delta * speed).toLong()
        return pos.coerceIn(0L, duration)
    }

    /** Returns null when the track duration is unknown, so the UI shows no fake progress. */
    fun progressFraction(media: MediaStatusInfo, nowElapsedMs: Long): Float? {
        if (media.durationMs <= 0L) return null
        return (livePositionMs(media, nowElapsedMs).toFloat() / media.durationMs.toFloat())
            .coerceIn(0f, 1f)
    }

    fun formatMillis(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%d:%02d", m, s)
    }

    fun timeLabel(media: MediaStatusInfo, nowElapsedMs: Long): String {
        if (!hasSession(media)) return "No session"
        val pos = formatMillis(livePositionMs(media, nowElapsedMs))
        return if (media.durationMs > 0L) "$pos / ${formatMillis(media.durationMs)}" else pos
    }

    fun stateLabel(media: MediaStatusInfo): String = when {
        !hasSession(media) -> "NO SESSION"
        media.isPlaying -> "PLAYING"
        else -> "PAUSED"
    }

    fun launchAppLabel(state: RealSystemDataState): String {
        val shortcuts = state.productivity.shortcuts
        val match = shortcuts.firstOrNull {
            val p = it.packageName.lowercase(Locale.US)
            val l = it.label.lowercase(Locale.US)
            p.contains("music") || p.contains("spotify") || p.contains("audio") || l.contains("music")
        }
        return IosKit.sanitizeLabel(match?.label, "Music")
    }

    fun volumeFraction(media: MediaStatusInfo): Float =
        if (media.volumePercent in 0..100) media.volumePercent / 100f else 0.5f

    // ---- Dispatch ----

    fun draw(
        canvas: Canvas,
        frame: IosFrame,
        widgetId: String,
        customization: WidgetCustomization,
        sysData: RealSystemDataState
    ) {
        when (widgetId) {
            "music_now_playing" -> drawNowPlaying(canvas, frame, customization, sysData)
            "music_album_art" -> drawAlbumArt(canvas, frame, sysData)
            "music_controls" -> drawControls(canvas, frame, customization, sysData)
            "music_minimal" -> drawMinimal(canvas, frame, customization, sysData)
            "music_large" -> drawLarge(canvas, frame, customization, sysData)
            "music_visualizer" -> drawVisualizer(canvas, frame, customization, sysData)
            "music_cassette" -> drawCassette(canvas, frame, customization, sysData)
            "music_audio_output" -> drawAudioOutput(canvas, frame, customization, sysData)
            "music_playlist_shortcut" -> drawPlaylistShortcut(canvas, frame, customization, sysData)
            "music_app_launch" -> drawMusicAppLaunch(canvas, frame, customization, sysData)
        }
    }

    // ---- Shared drawing helpers ----

    private fun tp(
        f: IosFrame,
        rawSize: Float,
        color: Int,
        bold: Boolean = true,
        align: Paint.Align = Paint.Align.LEFT,
        spacing: Float = 0f,
        min: Float = 6.5f,
        max: Float = 120f
    ): TextPaint {
        val tokens = f.tokens
        return IosKit.paint(
            size = f.size(rawSize, min, max),
            color = color,
            typeface = if (bold) tokens.boldTypeface else tokens.regularTypeface,
            align = align,
            letterSpacing = spacing
        )
    }

    private fun header(canvas: Canvas, f: IosFrame, text: String, color: Int) {
        val p = tp(f, f.ch * 0.10f, color, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 13f)
        IosKit.text(canvas, text.uppercase(Locale.US), f.left, f.top + p.textSize, f.cw * 0.72f, p)
    }

    private fun drawArtwork(
        canvas: Canvas,
        rect: RectF,
        media: MediaStatusInfo,
        tokens: WidgetVisualTokens
    ) {
        if (rect.width() <= 2f || rect.height() <= 2f) return
        val radius = (min(rect.width(), rect.height()) * 0.22f).coerceIn(4f, 28f)
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        val bmp: Bitmap? = media.albumArt
        if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
            canvas.save()
            canvas.clipPath(path)
            val bw = bmp.width.toFloat()
            val bh = bmp.height.toFloat()
            val targetRatio = rect.width() / rect.height()
            var sw = bw
            var sh = bh
            if (bw / bh > targetRatio) sw = bh * targetRatio else sh = bw / targetRatio
            val sx = (bw - sw) * 0.5f
            val sy = (bh - sh) * 0.5f
            val src = Rect(
                sx.toInt().coerceIn(0, bmp.width - 1),
                sy.toInt().coerceIn(0, bmp.height - 1),
                (sx + sw).toInt().coerceIn(1, bmp.width),
                (sy + sh).toInt().coerceIn(1, bmp.height)
            )
            canvas.drawBitmap(
                bmp, src, rect,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restore()
        } else {
            IosKit.panel(canvas, rect, tokens, radius, tokens.glowTint, 0.92f)
            IosKit.glyph(
                canvas, SharedGlyph.MUSIC, rect.centerX(), rect.centerY(),
                min(rect.width(), rect.height()) * 0.30f, tokens
            )
        }
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (min(rect.width(), rect.height()) * 0.035f).coerceIn(1f, 3f)
            color = WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 112 else 175)
        }
        canvas.drawRoundRect(rect, radius, radius, rim)
    }

    private fun drawProgress(
        canvas: Canvas,
        rect: RectF,
        media: MediaStatusInfo,
        nowElapsedMs: Long,
        tokens: WidgetVisualTokens
    ) {
        if (rect.width() <= 2f || rect.height() <= 0.5f) return
        val fraction = progressFraction(media, nowElapsedMs)
        IosMetricDraw.bar(canvas, rect, fraction ?: 0f, tokens)
        if (fraction != null && fraction > 0.001f) {
            val knobR = rect.height() * 0.9f
            val knobX = (rect.left + rect.width() * fraction).coerceIn(rect.left + knobR, rect.right - knobR)
            val knob = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = tokens.fgPrimary
            }
            canvas.drawCircle(knobX, rect.centerY(), knobR, knob)
        }
    }

    private fun drawStateChip(
        canvas: Canvas,
        f: IosFrame,
        label: String,
        right: Float,
        baseline: Float,
        maxWidth: Float,
        active: Boolean
    ) {
        val p = tp(f, f.ch * 0.09f, f.tokens.glowTint, true, Paint.Align.RIGHT, 0.10f, min = 7f, max = 12f)
        if (!active) p.color = f.tokens.fgMuted
        IosKit.text(canvas, label, right, baseline, maxWidth, p)
    }

    // 1. MEDIUM — now playing card: artwork, title, artist, progress line (play/pause overlay button).
    private fun drawNowPlaying(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        sys: RealSystemDataState
    ) {
        val tokens = f.tokens
        val media = sys.media
        val now = SystemClock.elapsedRealtime()
        val title = trackTitle(media)
        val artist = trackArtist(media)

        if (f.isWide || f.cw > f.ch * 1.25f) {
            val artSide = min(f.ch * 0.92f, f.cw * 0.36f)
            val art = RectF(f.left, f.cy - artSide * 0.5f, f.left + artSide, f.cy + artSide * 0.5f)
            IosKit.glowDisc(canvas, art.centerX(), art.centerY(), artSide * 0.62f, tokens.glowTint, 0.14f)
            drawArtwork(canvas, art, media, tokens)

            val x = art.right + f.cw * 0.04f
            val w = (f.right - x).coerceAtLeast(10f)
            if (c.showHeader) header(canvas, f, "NOW PLAYING", tokens.fgMuted)
            val titleP = tp(f, f.ch * 0.20f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.01f, min = 11f, max = 26f)
            IosKit.text(canvas, title, x, f.top + f.ch * 0.40f, w, titleP)
            val artistP = tp(f, f.ch * 0.135f, tokens.fgSecondary, false, Paint.Align.LEFT, min = 8f, max = 17f)
            IosKit.text(canvas, artist, x, f.top + f.ch * 0.58f, w, artistP)
            val barTop = f.top + f.ch * 0.70f
            val barH = (f.ch * 0.045f).coerceIn(3f, 7f)
            val barRect = RectF(x, barTop, x + w, barTop + barH)
            drawProgress(canvas, barRect, media, now, tokens)
            val timeP = tp(f, f.ch * 0.105f, tokens.fgMuted, false, Paint.Align.LEFT, min = 7f, max = 12f)
            IosKit.text(canvas, timeLabel(media, now), x, barRect.bottom + timeP.textSize + f.ch * 0.035f, w, timeP)
            drawStateChip(canvas, f, stateLabel(media), x + w, f.top + f.ch * 0.14f, w * 0.5f, media.isPlaying)
        } else {
            val artSide = min(f.cw * 0.92f, f.ch * 0.56f)
            val art = RectF(f.cx - artSide * 0.5f, f.top, f.cx + artSide * 0.5f, f.top + artSide)
            IosKit.glowDisc(canvas, art.centerX(), art.centerY(), artSide * 0.62f, tokens.glowTint, 0.14f)
            drawArtwork(canvas, art, media, tokens)
            val y = art.bottom + f.ch * 0.10f
            val titleP = tp(f, f.ch * 0.13f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 10f, max = 20f)
            IosKit.text(canvas, title, f.left, y, f.cw, titleP)
            val artistP = tp(f, f.ch * 0.095f, tokens.fgSecondary, false, Paint.Align.LEFT, min = 8f, max = 15f)
            IosKit.text(canvas, artist, f.left, y + artistP.textSize * 1.25f, f.cw, artistP)
            val barTop = (y + artistP.textSize * 2.4f).coerceAtMost(f.bottom - 10f)
            val barH = (f.ch * 0.032f).coerceIn(3f, 6f)
            drawProgress(canvas, RectF(f.left, barTop, f.right, barTop + barH), media, now, tokens)
        }
    }

    // 2. SMALL — album art glass frame fills the tile, caption strip at the bottom.
    private fun drawAlbumArt(canvas: Canvas, f: IosFrame, sys: RealSystemDataState) {
        val tokens = f.tokens
        val media = sys.media
        val side = min(f.cw, f.ch)
        val art = RectF(f.cx - side * 0.5f, f.cy - side * 0.5f, f.cx + side * 0.5f, f.cy + side * 0.5f)
        IosKit.glowDisc(canvas, art.centerX(), art.centerY(), side * 0.60f, tokens.glowTint, 0.16f)
        drawArtwork(canvas, art, media, tokens)

        val stripH = (side * 0.26f).coerceAtLeast(24f)
        val strip = RectF(art.left + side * 0.05f, art.bottom - stripH - side * 0.05f, art.right - side * 0.05f, art.bottom - side * 0.05f)
        IosKit.panel(canvas, strip, tokens, strip.height() * 0.34f, tokens.glowTint, 0.88f)
        val titleP = tp(f, stripH * 0.36f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 8f, max = 16f)
        IosKit.text(canvas, trackTitle(media), strip.left + strip.width() * 0.07f, strip.top + strip.height() * 0.46f, strip.width() * 0.86f, titleP)
        val artistP = tp(f, stripH * 0.26f, tokens.fgSecondary, false, Paint.Align.LEFT, min = 7f, max = 12f)
        IosKit.text(canvas, trackArtist(media), strip.left + strip.width() * 0.07f, strip.top + strip.height() * 0.80f, strip.width() * 0.86f, artistP)
    }

    // 3. WIDE — controls: thumbnail, title, artist, live progress line.
    private fun drawControls(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        sys: RealSystemDataState
    ) {
        val tokens = f.tokens
        val media = sys.media
        val now = SystemClock.elapsedRealtime()
        val side = min(f.ch, f.cw * 0.24f)
        val art = RectF(f.left, f.cy - side * 0.5f, f.left + side, f.cy + side * 0.5f)
        IosKit.glowDisc(canvas, art.centerX(), art.centerY(), side * 0.62f, tokens.glowTint, 0.14f)
        drawArtwork(canvas, art, media, tokens)
        val x = art.right + f.cw * 0.04f
        val w = (f.right - x).coerceAtLeast(10f)
        if (c.showHeader) header(canvas, f, "MEDIA", tokens.fgMuted)
        val titleP = tp(f, f.ch * 0.24f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 10f, max = 20f)
        IosKit.text(canvas, trackTitle(media), x, f.top + f.ch * 0.36f, w, titleP)
        val artistP = tp(f, f.ch * 0.16f, tokens.fgSecondary, false, Paint.Align.LEFT, min = 8f, max = 14f)
        IosKit.text(canvas, trackArtist(media), x, f.top + f.ch * 0.57f, w, artistP)
        val barTop = f.top + f.ch * 0.72f
        val barH = (f.ch * 0.07f).coerceIn(3f, 6f)
        val barRect = RectF(x, barTop, x + w, barTop + barH)
        drawProgress(canvas, barRect, media, now, tokens)
        val timeP = tp(f, f.ch * 0.14f, tokens.fgMuted, false, Paint.Align.LEFT, min = 7f, max = 11f)
        IosKit.text(canvas, timeLabel(media, now), x, (f.bottom - f.ch * 0.01f).coerceAtLeast(barRect.bottom + timeP.textSize * 0.8f), w * 0.8f, timeP)
        drawStateChip(canvas, f, stateLabel(media), f.right, f.top + f.ch * 0.20f, f.cw * 0.28f, media.isPlaying)
    }

    // 4. PILL — minimal: glass glyph disc + title/artist.
    private fun drawMinimal(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        sys: RealSystemDataState
    ) {
        val tokens = f.tokens
        val media = sys.media
        val discR = min(f.ch * 0.40f, f.cw * 0.18f)
        if (f.isWide || f.cw > f.ch * 1.25f) {
            val disc = RectF(f.left, f.cy - discR, f.left + discR * 2f, f.cy + discR)
            IosKit.panel(canvas, disc, tokens, discR, tokens.glowTint, 0.9f)
            IosKit.glyph(canvas, SharedGlyph.MUSIC, disc.centerX(), disc.centerY(), discR * 0.56f, tokens)
            val x = disc.right + f.cw * 0.04f
            val w = (f.right - x).coerceAtLeast(10f)
            val titleP = tp(f, f.ch * 0.24f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 10f, max = 20f)
            IosKit.text(canvas, trackTitle(media), x, f.cy - f.ch * 0.02f, w, titleP)
            val subP = tp(f, f.ch * 0.16f, tokens.fgSecondary, false, Paint.Align.LEFT, min = 8f, max = 13f)
            IosKit.text(canvas, trackArtist(media), x, f.cy + subP.textSize * 1.05f, w, subP)
            if (c.showBadge) {
                val dotR = (f.ch * 0.045f).coerceIn(2f, 4f)
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (media.isPlaying) tokens.glowTint else tokens.fgMuted
                }
                canvas.drawCircle(f.right - dotR, f.top + dotR * 1.6f, dotR, dot)
            }
        } else {
            val disc = RectF(f.cx - discR, f.top + f.ch * 0.08f, f.cx + discR, f.top + f.ch * 0.08f + discR * 2f)
            IosKit.panel(canvas, disc, tokens, discR, tokens.glowTint, 0.9f)
            IosKit.glyph(canvas, SharedGlyph.MUSIC, disc.centerX(), disc.centerY(), discR * 0.56f, tokens)
            val titleP = tp(f, f.ch * 0.13f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 9f, max = 16f)
            IosKit.text(canvas, trackTitle(media), f.left, disc.bottom + titleP.textSize * 1.2f, f.cw, titleP)
            val subP = tp(f, f.ch * 0.095f, tokens.fgSecondary, false, Paint.Align.LEFT, min = 8f, max = 12f)
            IosKit.text(canvas, trackArtist(media), f.left, disc.bottom + titleP.textSize * 1.2f + subP.textSize * 1.2f, f.cw, subP)
        }
    }

    // 5. LARGE — full player: big album art glass frame, title, artist, progress line.
    private fun drawLarge(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        sys: RealSystemDataState
    ) {
        val tokens = f.tokens
        val media = sys.media
        val now = SystemClock.elapsedRealtime()
        if (c.showHeader) header(canvas, f, "NOW PLAYING", tokens.fgMuted)
        drawStateChip(canvas, f, stateLabel(media), f.right, f.top + f.ch * 0.035f + tp(f, 10f, tokens.fgMuted).textSize, f.cw * 0.45f, media.isPlaying)

        val topOffset = if (c.showHeader) f.ch * 0.08f else 0f
        val reserved = f.ch * 0.30f
        val side = min(f.cw * 0.94f, (f.ch - topOffset - reserved).coerceAtLeast(f.ch * 0.25f))
        val art = RectF(f.cx - side * 0.5f, f.top + topOffset, f.cx + side * 0.5f, f.top + topOffset + side)
        IosKit.glowDisc(canvas, art.centerX(), art.centerY(), side * 0.58f, tokens.glowTint, 0.18f)
        drawArtwork(canvas, art, media, tokens)

        val titleP = tp(f, f.ch * 0.062f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.01f, min = 11f, max = 26f)
        val titleY = art.bottom + titleP.textSize * 1.35f
        IosKit.text(canvas, trackTitle(media), f.left, titleY, f.cw, titleP)
        val artistP = tp(f, f.ch * 0.043f, tokens.fgSecondary, false, Paint.Align.LEFT, min = 8f, max = 16f)
        IosKit.text(canvas, trackArtist(media), f.left, titleY + artistP.textSize * 1.35f, f.cw, artistP)
        val barH = (f.ch * 0.014f).coerceIn(3f, 6f)
        val barTop = titleY + artistP.textSize * 1.35f + f.ch * 0.018f
        val barRect = RectF(f.left, barTop, f.right, barTop + barH)
        drawProgress(canvas, barRect, media, now, tokens)
        val timeP = tp(f, f.ch * 0.034f, tokens.fgMuted, false, Paint.Align.LEFT, min = 7f, max = 12f)
        IosKit.text(canvas, timeLabel(media, now), f.left, barRect.bottom + timeP.textSize + f.ch * 0.008f, f.cw, timeP)
    }

    // 6. MEDIUM — visualizer: bars driven by the real playback clock.
    private fun drawVisualizer(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        sys: RealSystemDataState
    ) {
        val tokens = f.tokens
        val media = sys.media
        val now = SystemClock.elapsedRealtime()
        val title = trackTitle(media)
        val artist = trackArtist(media)
        val barCount = 16
        val barsTop = f.top + f.ch * (if (c.showHeader) 0.34f else 0.24f)
        val barsBottom = f.bottom - f.ch * 0.10f
        val maxH = (barsBottom - barsTop).coerceAtLeast(6f)
        val gap = (f.cw / barCount) * 0.28f
        val barW = ((f.cw - gap * (barCount - 1)) / barCount).coerceAtLeast(1.5f)
        val playing = media.isPlaying && hasSession(media)
        val phase = if (playing) livePositionMs(media, now) / 1000.0 else 0.0
        val active = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.glowTint }
        val soft = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.primaryTint }
        for (i in 0 until barCount) {
            val x = f.left + i * (barW + gap)
            val factor = if (playing) {
                val wave = abs(sin(phase * 2.4 + i * 0.82).toFloat())
                val wave2 = abs(sin(phase * 1.15 + i * 1.7 + 0.6).toFloat())
                (0.18f + 0.62f * wave + 0.20f * wave2).coerceIn(0.12f, 1f)
            } else {
                0.10f + 0.05f * abs(sin(i * 0.9).toFloat())
            }
            val h = (maxH * factor).coerceAtLeast(2f)
            val rect = RectF(x, barsBottom - h, x + barW, barsBottom)
            canvas.drawRoundRect(rect, barW * 0.5f, barW * 0.5f, if (i % 2 == 0) active else soft)
        }
        if (c.showHeader) header(canvas, f, "VISUALIZER", tokens.fgMuted)
        val titleP = tp(f, f.ch * 0.16f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 9f, max = 22f)
        IosKit.text(canvas, title, f.left, barsTop - f.ch * 0.02f, f.cw * 0.68f, titleP)
        val artistP = tp(f, f.ch * 0.105f, tokens.fgSecondary, false, Paint.Align.RIGHT, min = 8f, max = 14f)
        IosKit.text(canvas, artist, f.right, barsTop - f.ch * 0.02f, f.cw * 0.30f, artistP)
        if (c.showBadge) {
            drawStateChip(canvas, f, stateLabel(media), f.right, barsBottom + f.ch * 0.10f, f.cw * 0.4f, media.isPlaying)
        }
    }

    // 7. MEDIUM — cassette: glass cassette body with reels that turn with playback position.
    private fun drawCassette(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        sys: RealSystemDataState
    ) {
        val tokens = f.tokens
        val media = sys.media
        val now = SystemClock.elapsedRealtime()
        val playing = media.isPlaying && hasSession(media)
        val bodyH = f.ch * 0.66f
        val body = RectF(f.left, f.top + (f.ch - bodyH) * 0.45f, f.right, f.top + (f.ch - bodyH) * 0.45f + bodyH)
        IosKit.glowDisc(canvas, f.cx, body.centerY(), body.width() * 0.42f, tokens.glowTint, 0.12f)
        IosKit.panel(canvas, body, tokens, body.height() * 0.16f, tokens.glowTint, 0.92f)

        val window = RectF(
            body.left + body.width() * 0.12f,
            body.top + body.height() * 0.14f,
            body.right - body.width() * 0.12f,
            body.top + body.height() * 0.63f
        )
        val windowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WidgetVisualTokens.withAlpha(tokens.cardInnerSurface, if (tokens.isDark) 190 else 150)
        }
        canvas.drawRoundRect(window, window.height() * 0.18f, window.height() * 0.18f, windowFill)

        val reelR = window.height() * 0.34f
        val reelY = window.centerY()
        val leftX = window.left + window.width() * 0.27f
        val rightX = window.right - window.width() * 0.27f
        val spin = if (playing) (livePositionMs(media, now) / 1000.0 * 140.0).toFloat() else 0f
        val reelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (reelR * 0.20f).coerceIn(1.2f, 3f)
            color = tokens.fgPrimary
        }
        val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = (reelR * 0.16f).coerceIn(1f, 2.5f)
            color = tokens.glowTint
            strokeCap = Paint.Cap.ROUND
        }
        for ((idx, cx) in listOf(leftX, rightX).withIndex()) {
            val reel = RectF(cx - reelR, reelY - reelR, cx + reelR, reelY + reelR)
            canvas.drawOval(reel, reelPaint)
            for (s in 0 until 3) {
                val a = Math.toRadians((spin * (if (idx == 0) 1f else 0.8f) + s * 120f).toDouble())
                val dx = (reelR * 0.62f * Math.cos(a)).toFloat()
                val dy = (reelR * 0.62f * Math.sin(a)).toFloat()
                canvas.drawLine(cx, reelY, cx + dx, reelY + dy, spokePaint)
            }
            val hub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tokens.fgPrimary }
            canvas.drawCircle(cx, reelY, reelR * 0.22f, hub)
        }
        // tape bridge between reels
        IosKit.line(
            canvas,
            leftX + reelR * 1.08f, reelY + reelR * 0.55f,
            rightX - reelR * 1.08f, reelY + reelR * 0.55f,
            WidgetVisualTokens.withAlpha(tokens.fgMuted, 120),
            (reelR * 0.18f).coerceIn(1f, 3f)
        )

        val labelP = tp(f, body.height() * 0.15f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 9f, max = 16f)
        val labelY = body.bottom - body.height() * 0.12f
        IosKit.text(canvas, trackTitle(media), body.left + body.width() * 0.10f, labelY, body.width() * 0.62f, labelP)
        if (c.showBadge) {
            drawStateChip(
                canvas, f, if (playing) "PLAY" else if (hasSession(media)) "PAUSE" else "IDLE",
                body.right - body.width() * 0.08f, labelY, body.width() * 0.28f, playing
            )
        }
    }

    // 8. SMALL — audio output: device name + real volume level.
    private fun drawAudioOutput(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        sys: RealSystemDataState
    ) {
        val tokens = f.tokens
        val media = sys.media
        val device = IosKit.sanitizeLabel(media.outputDeviceName, "Phone Speaker")
        val discR = min(f.cw, f.ch) * 0.17f
        val discCx = f.left + discR
        val discCy = f.top + discR + (if (c.showHeader) f.ch * 0.06f else 0f)
        IosKit.glowDisc(canvas, discCx, discCy, discR * 1.5f, tokens.glowTint, 0.16f)
        IosKit.panel(canvas, RectF(discCx - discR, discCy - discR, discCx + discR, discCy + discR), tokens, discR, tokens.glowTint, 0.9f)
        IosKit.glyph(canvas, SharedGlyph.SPEAKER, discCx, discCy, discR * 0.54f, tokens)
        if (c.showHeader) {
            val hp = tp(f, f.ch * 0.11f, tokens.fgMuted, true, Paint.Align.RIGHT, 0.12f, min = 7f, max = 12f)
            IosKit.text(canvas, stateLabel(media), f.right, discCy, f.cw * 0.48f, hp)
        }
        val nameP = tp(f, f.ch * 0.115f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 9f, max = 16f)
        val nameY = discCy + discR + nameP.textSize * 1.35f
        IosKit.text(canvas, device, f.left, nameY, f.cw, nameP)
        val volP = tp(f, f.ch * 0.09f, tokens.fgSecondary, false, Paint.Align.LEFT, min = 8f, max = 12f)
        IosKit.text(canvas, "Volume ${media.volumePercent.coerceIn(0, 100)}%", f.left, nameY + volP.textSize * 1.35f, f.cw, volP)
        val barH = (f.ch * 0.035f).coerceIn(3f, 6f)
        val barTop = (nameY + volP.textSize * 1.35f + f.ch * 0.045f).coerceAtMost(f.bottom - barH)
        IosMetricDraw.bar(canvas, RectF(f.left, barTop, f.right, barTop + barH), volumeFraction(media), tokens)
    }

    // 9. MEDIUM — playlist shortcut: open music, with current track context.
    private fun drawPlaylistShortcut(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        sys: RealSystemDataState
    ) {
        val tokens = f.tokens
        val media = sys.media
        if (c.showHeader) header(canvas, f, "PLAYLIST", tokens.fgMuted)
        val tileSide = min(f.ch * 0.76f, f.cw * 0.30f)
        val tile = RectF(f.left, f.cy - tileSide * 0.5f + f.ch * 0.04f, f.left + tileSide, f.cy + tileSide * 0.5f + f.ch * 0.04f)
        IosKit.glowDisc(canvas, tile.centerX(), tile.centerY(), tileSide * 0.62f, tokens.glowTint, 0.16f)
        IosKit.panel(canvas, tile, tokens, tileSide * 0.28f, tokens.glowTint, 0.95f)
        IosKit.glyph(canvas, SharedGlyph.MUSIC, tile.centerX(), tile.centerY(), tileSide * 0.30f, tokens)
        val x = tile.right + f.cw * 0.045f
        val w = (f.right - x).coerceAtLeast(10f)
        val headP = tp(f, f.ch * 0.12f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 10f, max = 18f)
        IosKit.text(canvas, "Open Music", x, f.cy - f.ch * 0.02f, w, headP)
        val subText = if (hasSession(media)) trackTitle(media) else "Choose your playlist"
        val subP = tp(f, f.ch * 0.095f, tokens.fgSecondary, false, Paint.Align.LEFT, min = 8f, max = 13f)
        IosKit.text(canvas, subText, x, f.cy + subP.textSize * 1.15f, w, subP)
        drawStateChip(canvas, f, "TAP TO OPEN", f.right, f.bottom, w, false)
    }

    // 10. SMALL — app launch tile for the installed music player.
    private fun drawMusicAppLaunch(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        sys: RealSystemDataState
    ) {
        val tokens = f.tokens
        val label = launchAppLabel(sys)
        val tileSide = min(f.cw, f.ch) * 0.46f
        val tile = RectF(f.cx - tileSide * 0.5f, f.top + f.ch * 0.06f, f.cx + tileSide * 0.5f, f.top + f.ch * 0.06f + tileSide)
        IosKit.glowDisc(canvas, tile.centerX(), tile.centerY(), tileSide * 0.72f, tokens.glowTint, 0.18f)
        IosKit.panel(canvas, tile, tokens, tileSide * 0.27f, tokens.glowTint, 0.95f)
        IosKit.glyph(canvas, SharedGlyph.MUSIC, tile.centerX(), tile.centerY(), tileSide * 0.30f, tokens)
        val labelP = tp(f, f.ch * 0.105f, tokens.fgPrimary, true, Paint.Align.CENTER, min = 9f, max = 16f)
        val labelY = (tile.bottom + labelP.textSize * 1.15f).coerceAtMost(f.bottom - f.ch * 0.10f)
        IosKit.text(canvas, label, f.cx, labelY, f.cw, labelP)
        if (c.showSubtitle) {
            val subP = tp(f, f.ch * 0.078f, tokens.fgMuted, true, Paint.Align.CENTER, 0.12f, min = 7f, max = 11f)
            val subY = (labelY + subP.textSize * 1.3f).coerceAtMost(f.bottom - f.ch * 0.01f)
            IosKit.text(canvas, "OPEN APP", f.cx, subY, f.cw, subP)
        }
    }
}
