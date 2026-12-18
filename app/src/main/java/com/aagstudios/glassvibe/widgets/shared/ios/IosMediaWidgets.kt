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

    // Per-thread scratch objects: no Paint/RectF/Path allocation during draw.
    private val scratchRect = ThreadLocal.withInitial { RectF() }
    private val scratchRect2 = ThreadLocal.withInitial { RectF() }
    private val scratchRect3 = ThreadLocal.withInitial { RectF() }
    private val scratchPath = ThreadLocal.withInitial { Path() }
    private val scratchSrc = ThreadLocal.withInitial { Rect() }
    private val artPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    private val rimPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val knobPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val shapePaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val barPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val barSoftPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val reelPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val spokePaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val hubPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }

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
        return IosKit.paint(
            size = f.size(rawSize, min, max),
            color = color,
            typeface = if (bold) f.tokens.boldTypeface else f.tokens.regularTypeface,
            align = align,
            letterSpacing = spacing
        )
    }

    private fun header(
        canvas: Canvas,
        f: IosFrame,
        text: String,
        maxWidth: Float = f.cw * 0.72f
    ) {
        val p = tp(f, f.ch * 0.10f, f.tokens.fgSecondary, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 13f)
        IosKit.text(canvas, text.uppercase(Locale.US), f.left, f.top + p.textSize, maxWidth, p)
    }

    private fun chipPaint(f: IosFrame, active: Boolean): TextPaint =
        tp(
            f,
            f.ch * 0.095f,
            if (active) IosKit.accentText(f.tokens) else f.tokens.fgSecondary,
            true,
            Paint.Align.RIGHT,
            0.10f,
            min = 7f,
            max = 11f
        )

    private fun drawArtwork(
        canvas: Canvas,
        rect: RectF,
        media: MediaStatusInfo,
        tokens: WidgetVisualTokens
    ) {
        if (rect.width() <= 2f || rect.height() <= 2f) return
        val radius = (min(rect.width(), rect.height()) * 0.22f).coerceIn(4f, 28f)
        val path = scratchPath.get()!!
        path.reset()
        path.addRoundRect(rect, radius, radius, Path.Direction.CW)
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
            val src = scratchSrc.get()!!
            src.set(
                sx.toInt().coerceIn(0, bmp.width - 1),
                sy.toInt().coerceIn(0, bmp.height - 1),
                (sx + sw).toInt().coerceIn(1, bmp.width),
                (sy + sh).toInt().coerceIn(1, bmp.height)
            )
            val ap = artPaint.get()!!
            ap.reset()
            ap.isAntiAlias = true
            ap.isFilterBitmap = true
            canvas.drawBitmap(bmp, src, rect, ap)
            canvas.restore()
        } else {
            IosKit.panel(canvas, rect, tokens, radius, tokens.glowTint, 0.92f)
            IosKit.glyph(
                canvas, SharedGlyph.MUSIC, rect.centerX(), rect.centerY(),
                min(rect.width(), rect.height()) * 0.30f, tokens
            )
        }
        val rim = rimPaint.get()!!
        rim.reset()
        rim.isAntiAlias = true
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = (min(rect.width(), rect.height()) * 0.035f).coerceIn(1f, 3f)
        rim.color = WidgetVisualTokens.withAlpha(Color.WHITE, if (tokens.isDark) 112 else 175)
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
            val knob = knobPaint.get()!!
            knob.reset()
            knob.isAntiAlias = true
            knob.style = Paint.Style.FILL
            knob.color = tokens.fgPrimary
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
        IosKit.text(canvas, label, right, baseline, maxWidth, chipPaint(f, active))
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
            val art = scratchRect.get()!!
            art.set(f.left, f.cy - artSide * 0.5f, f.left + artSide, f.cy + artSide * 0.5f)
            IosKit.glowDisc(canvas, art.centerX(), art.centerY(), artSide * 0.62f, tokens.glowTint, 0.14f)
            drawArtwork(canvas, art, media, tokens)

            val x = art.right + f.cw * 0.04f
            val w = (f.right - x).coerceAtLeast(10f)

            val chipText = stateLabel(media)
            val chipP = chipPaint(f, media.isPlaying)
            val chipW = min(IosKit.measure(chipText, chipP), w * 0.5f)
            val topBaseline = f.top + chipP.textSize
            if (c.showHeader) {
                val headP = tp(f, f.ch * 0.10f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 13f)
                IosKit.text(canvas, "NOW PLAYING", x, topBaseline, w - chipW - 6f, headP)
            }
            IosKit.text(canvas, chipText, x + w, topBaseline, chipW + 1f, chipP)

            val titleP = tp(f, f.ch * 0.20f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.01f, min = 11f, max = 26f)
            val titleBaseline = f.top + f.ch * 0.44f
            IosKit.text(canvas, title, x, titleBaseline, w, titleP)
            val artistP = tp(f, f.ch * 0.135f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 17f)
            val artistBaseline = titleBaseline + titleP.textSize * 0.30f + artistP.textSize
            IosKit.text(canvas, artist, x, artistBaseline, w, artistP)

            val barH = (f.ch * 0.045f).coerceIn(3f, 7f)
            val timeP = tp(f, f.ch * 0.105f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 12f)
            val timeBaseline = f.bottom
            val barBottom = (timeBaseline - timeP.textSize - 4f).coerceAtMost(f.bottom)
            val barTop = (artistBaseline + artistP.textSize * 0.30f + f.ch * 0.045f)
                .coerceAtMost(barBottom - barH)
                .coerceAtLeast(artistBaseline + 1f)
            val bar = scratchRect2.get()!!
            bar.set(x, barTop, x + w, barTop + barH)
            drawProgress(canvas, bar, media, now, tokens)
            IosKit.text(canvas, timeLabel(media, now), x, timeBaseline, w, timeP)
        } else {
            val artSide = min(f.cw * 0.92f, f.ch * 0.50f)
            val art = scratchRect.get()!!
            art.set(f.cx - artSide * 0.5f, f.top, f.cx + artSide * 0.5f, f.top + artSide)
            IosKit.glowDisc(canvas, art.centerX(), art.centerY(), artSide * 0.62f, tokens.glowTint, 0.14f)
            drawArtwork(canvas, art, media, tokens)
            val titleP = tp(f, f.ch * 0.13f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 10f, max = 20f)
            val artistP = tp(f, f.ch * 0.095f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 15f)
            val barH = (f.ch * 0.032f).coerceIn(3f, 6f)
            val titleBaseline = art.bottom + f.ch * 0.06f + titleP.textSize
            IosKit.text(canvas, title, f.left, titleBaseline, f.cw, titleP)
            val artistBaseline = titleBaseline + artistP.textSize * 1.20f
            IosKit.text(canvas, artist, f.left, artistBaseline, f.cw, artistP)
            val barTop = (artistBaseline + f.ch * 0.04f).coerceAtMost(f.bottom - barH)
            val bar = scratchRect2.get()!!
            bar.set(f.left, barTop, f.right, barTop + barH)
            drawProgress(canvas, bar, media, now, tokens)
        }
    }

    // 2. SMALL — album art glass frame fills the tile, caption strip at the bottom.
    private fun drawAlbumArt(canvas: Canvas, f: IosFrame, sys: RealSystemDataState) {
        val tokens = f.tokens
        val media = sys.media
        val side = min(f.cw, f.ch)
        val art = scratchRect.get()!!
        art.set(f.cx - side * 0.5f, f.cy - side * 0.5f, f.cx + side * 0.5f, f.cy + side * 0.5f)
        IosKit.glowDisc(canvas, art.centerX(), art.centerY(), side * 0.60f, tokens.glowTint, 0.16f)
        drawArtwork(canvas, art, media, tokens)

        val stripH = (side * 0.26f).coerceAtLeast(24f)
        val strip = scratchRect2.get()!!
        strip.set(
            art.left + side * 0.05f,
            art.bottom - stripH - side * 0.05f,
            art.right - side * 0.05f,
            art.bottom - side * 0.05f
        )
        IosKit.panel(canvas, strip, tokens, strip.height() * 0.34f, tokens.glowTint, 0.88f)
        val titleP = tp(f, stripH * 0.36f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 8f, max = 16f)
        IosKit.text(
            canvas, trackTitle(media), strip.left + strip.width() * 0.07f,
            strip.top + strip.height() * 0.46f, strip.width() * 0.86f, titleP
        )
        val artistP = tp(f, stripH * 0.26f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 12f)
        IosKit.text(
            canvas, trackArtist(media), strip.left + strip.width() * 0.07f,
            strip.top + strip.height() * 0.80f, strip.width() * 0.86f, artistP
        )
    }

    // 3. WIDE — controls: thumbnail, title/state row, artist/time row, live progress line.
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
        val art = scratchRect.get()!!
        art.set(f.left, f.cy - side * 0.5f, f.left + side, f.cy + side * 0.5f)
        IosKit.glowDisc(canvas, art.centerX(), art.centerY(), side * 0.62f, tokens.glowTint, 0.14f)
        drawArtwork(canvas, art, media, tokens)

        val x = art.right + f.cw * 0.04f
        val w = (f.right - x).coerceAtLeast(10f)
        val showHeader = c.showHeader && f.ch >= 60f
        val chipText = stateLabel(media)
        val chipP = chipPaint(f, media.isPlaying)
        if (showHeader) {
            val headP = tp(f, f.ch * 0.10f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 13f)
            val hb = f.top + headP.textSize
            val chipW = min(IosKit.measure(chipText, chipP), w * 0.35f)
            IosKit.text(canvas, "MEDIA", x, hb, w - chipW - 6f, headP)
            IosKit.text(canvas, chipText, x + w, hb, chipW + 1f, chipP)
        }

        val barH = (f.ch * 0.075f).coerceIn(3f, 6f)
        val bar = scratchRect2.get()!!
        bar.set(x, f.bottom - barH, x + w, f.bottom)

        val artistP = tp(f, f.ch * 0.16f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 14f)
        val artistBaseline = bar.top - 3.5f
        val titleP = tp(f, f.ch * 0.24f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 10f, max = 20f)
        val titleBaseline = artistBaseline - artistP.textSize - 2.5f

        val timeText = timeLabel(media, now)
        val timeP = tp(f, f.ch * 0.14f, tokens.fgSecondary, true, Paint.Align.RIGHT, min = 8f, max = 11f)
        val timeW = min(IosKit.measure(timeText, timeP), w * 0.42f)
        val artistMax = (w - timeW - 6f).coerceAtLeast(w * 0.35f)
        IosKit.text(canvas, trackArtist(media), x, artistBaseline, artistMax, artistP)
        IosKit.text(canvas, timeText, x + w, artistBaseline, timeW + 1f, timeP)

        val titleMax = if (showHeader) {
            w
        } else {
            val chipW = min(IosKit.measure(chipText, chipP), w * 0.35f)
            IosKit.text(canvas, chipText, x + w, titleBaseline, chipW + 1f, chipP)
            (w - chipW - 6f).coerceAtLeast(w * 0.35f)
        }
        IosKit.text(canvas, trackTitle(media), x, titleBaseline, titleMax, titleP)
        drawProgress(canvas, bar, media, now, tokens)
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
            val disc = scratchRect.get()!!
            disc.set(f.left, f.cy - discR, f.left + discR * 2f, f.cy + discR)
            IosKit.panel(canvas, disc, tokens, discR, tokens.glowTint, 0.9f)
            IosKit.glyph(canvas, SharedGlyph.MUSIC, disc.centerX(), disc.centerY(), discR * 0.56f, tokens)
            val x = disc.right + f.cw * 0.04f
            val w = (f.right - x).coerceAtLeast(10f)
            val titleP = tp(f, f.ch * 0.24f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 10f, max = 20f)
            val titleBaseline = f.cy - f.ch * 0.02f
            IosKit.text(canvas, trackTitle(media), x, titleBaseline, w, titleP)
            val subP = tp(f, f.ch * 0.16f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 13f)
            val subBaseline = titleBaseline + titleP.textSize * 0.30f + subP.textSize
            IosKit.text(canvas, trackArtist(media), x, subBaseline, w, subP)
            if (c.showBadge) {
                val dotR = (f.ch * 0.045f).coerceIn(2f, 4f)
                val dot = shapePaint.get()!!
                dot.reset()
                dot.isAntiAlias = true
                dot.style = Paint.Style.FILL
                dot.color = if (media.isPlaying) tokens.glowTint else tokens.fgSecondary
                canvas.drawCircle(f.right - dotR, f.top + dotR * 1.6f, dotR, dot)
            }
        } else {
            val disc = scratchRect.get()!!
            disc.set(f.cx - discR, f.top + f.ch * 0.08f, f.cx + discR, f.top + f.ch * 0.08f + discR * 2f)
            IosKit.panel(canvas, disc, tokens, discR, tokens.glowTint, 0.9f)
            IosKit.glyph(canvas, SharedGlyph.MUSIC, disc.centerX(), disc.centerY(), discR * 0.56f, tokens)
            val titleP = tp(f, f.ch * 0.13f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 9f, max = 16f)
            val titleBaseline = (disc.bottom + titleP.textSize * 1.15f).coerceAtMost(f.bottom - titleP.textSize)
            IosKit.text(canvas, trackTitle(media), f.left, titleBaseline, f.cw, titleP)
            val subP = tp(f, f.ch * 0.095f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 12f)
            val subBaseline = (titleBaseline + subP.textSize * 1.20f).coerceAtMost(f.bottom)
            IosKit.text(canvas, trackArtist(media), f.left, subBaseline, f.cw, subP)
        }
    }

    // 5. LARGE — full player: header, big album art, title, artist, progress line.
    private fun drawLarge(
        canvas: Canvas,
        f: IosFrame,
        c: WidgetCustomization,
        sys: RealSystemDataState
    ) {
        val tokens = f.tokens
        val media = sys.media
        val now = SystemClock.elapsedRealtime()
        val chipText = stateLabel(media)
        val chipP = chipPaint(f, media.isPlaying)
        var cursor = f.top
        if (c.showHeader) {
            val headP = tp(f, f.ch * 0.10f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 13f)
            val hb = f.top + headP.textSize
            val chipW = min(IosKit.measure(chipText, chipP), f.cw * 0.45f)
            IosKit.text(canvas, "NOW PLAYING", f.left, hb, f.cw - chipW - 8f, headP)
            IosKit.text(canvas, chipText, f.right, hb, chipW + 1f, chipP)
            cursor = hb + 5f
        } else {
            val hb = f.top + chipP.textSize
            IosKit.text(canvas, chipText, f.right, hb, f.cw * 0.45f, chipP)
            cursor = hb + 5f
        }

        val titleP = tp(f, f.ch * 0.075f, tokens.fgPrimary, true, Paint.Align.LEFT, -0.01f, min = 11f, max = 22f)
        val artistP = tp(f, f.ch * 0.046f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 15f)
        val timeP = tp(f, f.ch * 0.042f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 12f)
        val barH = (f.ch * 0.016f).coerceIn(3f, 6f)

        val timeBaseline = f.bottom
        val barBottom = timeBaseline - timeP.textSize - 3.5f
        val barTop = barBottom - barH
        val artistBaseline = barTop - 4.5f
        val titleBaseline = artistBaseline - artistP.textSize - 3.5f
        val textTop = titleBaseline - titleP.textSize

        val available = (textTop - 5f - cursor).coerceAtLeast(12f)
        val side = min(f.cw * 0.94f, available)
        val art = scratchRect.get()!!
        art.set(f.cx - side * 0.5f, cursor, f.cx + side * 0.5f, cursor + side)
        IosKit.glowDisc(canvas, art.centerX(), art.centerY(), side * 0.58f, tokens.glowTint, 0.18f)
        drawArtwork(canvas, art, media, tokens)

        IosKit.text(canvas, trackTitle(media), f.left, titleBaseline, f.cw, titleP)
        IosKit.text(canvas, trackArtist(media), f.left, artistBaseline, f.cw, artistP)
        val bar = scratchRect2.get()!!
        bar.set(f.left, barTop, f.right, barBottom)
        drawProgress(canvas, bar, media, now, tokens)
        IosKit.text(canvas, timeLabel(media, now), f.left, timeBaseline, f.cw, timeP)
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

        var cursor = f.top
        if (c.showHeader) {
            val headP = tp(f, f.ch * 0.10f, tokens.fgSecondary, true, Paint.Align.LEFT, 0.14f, min = 7f, max = 13f)
            IosKit.text(canvas, "VISUALIZER", f.left, cursor + headP.textSize, f.cw * 0.6f, headP)
            cursor += headP.textSize + 4f
        }
        val titleP = tp(f, f.ch * 0.14f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 9f, max = 18f)
        val titleBaseline = cursor + titleP.textSize
        IosKit.text(canvas, title, f.left, titleBaseline, f.cw * 0.66f, titleP)
        val artistP = tp(f, f.ch * 0.10f, tokens.fgSecondary, true, Paint.Align.RIGHT, min = 8f, max = 13f)
        IosKit.text(canvas, artist, f.right, titleBaseline, f.cw * 0.32f, artistP)

        val barsTop = (titleBaseline + titleP.textSize * 0.25f + 4f)
        val badgeOn = c.showBadge
        val chipP = chipPaint(f, media.isPlaying)
        val barsBottom = if (badgeOn) f.bottom - chipP.textSize - 3f else f.bottom
        val maxH = (barsBottom - barsTop).coerceAtLeast(6f)
        val gap = (f.cw / barCount) * 0.28f
        val barW = ((f.cw - gap * (barCount - 1)) / barCount).coerceAtLeast(1.5f)
        val playing = media.isPlaying && hasSession(media)
        val phase = if (playing) livePositionMs(media, now) / 1000.0 else 0.0
        val active = barPaint.get()!!
        active.reset()
        active.isAntiAlias = true
        active.style = Paint.Style.FILL
        active.color = tokens.glowTint
        val soft = barSoftPaint.get()!!
        soft.reset()
        soft.isAntiAlias = true
        soft.style = Paint.Style.FILL
        soft.color = tokens.primaryTint
        val barRect = scratchRect.get()!!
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
            barRect.set(x, barsBottom - h, x + barW, barsBottom)
            val r = barW * 0.5f
            canvas.drawRoundRect(barRect, r, r, if (i % 2 == 0) active else soft)
        }
        if (badgeOn) {
            drawStateChip(canvas, f, stateLabel(media), f.right, f.bottom, f.cw * 0.4f, media.isPlaying)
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
        val body = scratchRect.get()!!
        body.set(f.left, f.top + (f.ch - bodyH) * 0.5f, f.right, f.top + (f.ch - bodyH) * 0.5f + bodyH)
        IosKit.glowDisc(canvas, f.cx, body.centerY(), body.width() * 0.42f, tokens.glowTint, 0.12f)
        IosKit.panel(canvas, body, tokens, body.height() * 0.16f, tokens.glowTint, 0.92f)

        val window = scratchRect2.get()!!
        window.set(
            body.left + body.width() * 0.12f,
            body.top + body.height() * 0.14f,
            body.right - body.width() * 0.12f,
            body.top + body.height() * 0.63f
        )
        val windowFill = shapePaint.get()!!
        windowFill.reset()
        windowFill.isAntiAlias = true
        windowFill.style = Paint.Style.FILL
        windowFill.color = WidgetVisualTokens.withAlpha(tokens.cardInnerSurface, if (tokens.isDark) 190 else 150)
        val wr = window.height() * 0.18f
        canvas.drawRoundRect(window, wr, wr, windowFill)

        val reelR = window.height() * 0.34f
        val reelY = window.centerY()
        val leftX = window.left + window.width() * 0.27f
        val rightX = window.right - window.width() * 0.27f
        val spin = if (playing) (livePositionMs(media, now) / 1000.0 * 140.0).toFloat() else 0f
        val ring = reelPaint.get()!!
        ring.reset()
        ring.isAntiAlias = true
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = (reelR * 0.20f).coerceIn(1.2f, 3f)
        ring.color = tokens.fgPrimary
        val spokes = spokePaint.get()!!
        spokes.reset()
        spokes.isAntiAlias = true
        spokes.style = Paint.Style.STROKE
        spokes.strokeWidth = (reelR * 0.16f).coerceIn(1f, 2.5f)
        spokes.strokeCap = Paint.Cap.ROUND
        spokes.color = tokens.glowTint
        val hub = hubPaint.get()!!
        hub.reset()
        hub.isAntiAlias = true
        hub.style = Paint.Style.FILL
        hub.color = tokens.fgPrimary
        val reel = scratchRect3.get()!!
        for (idx in 0..1) {
            val cx = if (idx == 0) leftX else rightX
            reel.set(cx - reelR, reelY - reelR, cx + reelR, reelY + reelR)
            canvas.drawOval(reel, ring)
            for (s in 0 until 3) {
                val a = Math.toRadians((spin * (if (idx == 0) 1f else 0.8f) + s * 120f).toDouble())
                val dx = (reelR * 0.62f * Math.cos(a)).toFloat()
                val dy = (reelR * 0.62f * Math.sin(a)).toFloat()
                canvas.drawLine(cx, reelY, cx + dx, reelY + dy, spokes)
            }
            canvas.drawCircle(cx, reelY, reelR * 0.22f, hub)
        }
        // tape bridge between reels
        IosKit.line(
            canvas,
            leftX + reelR * 1.08f, reelY + reelR * 0.55f,
            rightX - reelR * 1.08f, reelY + reelR * 0.55f,
            WidgetVisualTokens.withAlpha(tokens.fgSecondary, 120),
            (reelR * 0.18f).coerceIn(1f, 3f)
        )

        val labelP = tp(f, body.height() * 0.15f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 9f, max = 16f)
        val labelY = body.bottom - body.height() * 0.12f
        val labelX = body.left + body.width() * 0.10f
        val stateText = if (playing) "PLAY" else if (hasSession(media)) "PAUSE" else "IDLE"
        val chipP = chipPaint(f, playing)
        val chipW = min(IosKit.measure(stateText, chipP), body.width() * 0.28f)
        val chipped = c.showBadge
        val titleMax = if (chipped) {
            (body.right - body.width() * 0.08f - chipW - 8f - labelX).coerceAtLeast(body.width() * 0.30f)
        } else {
            body.width() * 0.80f
        }
        IosKit.text(canvas, trackTitle(media), labelX, labelY, titleMax, labelP)
        if (chipped) {
            IosKit.text(canvas, stateText, body.right - body.width() * 0.08f, labelY, chipW + 1f, chipP)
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
        val nameP = tp(f, f.ch * 0.115f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 9f, max = 16f)
        val volP = tp(f, f.ch * 0.09f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 12f)
        val barH = (f.ch * 0.035f).coerceIn(3f, 6f)
        val headerPad = if (c.showHeader) f.ch * 0.06f else 0f
        val blockH = headerPad + discR * 2f + nameP.textSize * 1.35f + volP.textSize * 1.35f + f.ch * 0.045f + barH
        val start = f.top + ((f.ch - blockH) * 0.5f).coerceAtLeast(0f)
        val discCx = f.left + discR
        val discCy = start + headerPad + discR
        IosKit.glowDisc(canvas, discCx, discCy, discR * 1.5f, tokens.glowTint, 0.16f)
        val disc = scratchRect.get()!!
        disc.set(discCx - discR, discCy - discR, discCx + discR, discCy + discR)
        IosKit.panel(canvas, disc, tokens, discR, tokens.glowTint, 0.9f)
        IosKit.glyph(canvas, SharedGlyph.SPEAKER, discCx, discCy, discR * 0.54f, tokens)
        if (c.showHeader) {
            val hp = tp(
                f, f.ch * 0.10f,
                if (media.isPlaying) IosKit.accentText(tokens) else tokens.fgSecondary,
                true, Paint.Align.RIGHT, 0.12f, min = 7f, max = 12f
            )
            IosKit.text(canvas, stateLabel(media), f.right, discCy + hp.textSize * 0.35f, f.cw * 0.48f, hp)
        }
        val nameY = discCy + discR + nameP.textSize * 1.35f
        IosKit.text(canvas, device, f.left, nameY, f.cw, nameP)
        val volY = nameY + volP.textSize * 1.35f
        IosKit.text(canvas, "Volume ${media.volumePercent.coerceIn(0, 100)}%", f.left, volY, f.cw, volP)
        val barTop = (volY + f.ch * 0.045f).coerceAtMost(f.bottom - barH)
        val bar = scratchRect2.get()!!
        bar.set(f.left, barTop, f.right, barTop + barH)
        IosMetricDraw.bar(canvas, bar, volumeFraction(media), tokens)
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
        if (c.showHeader) header(canvas, f, "PLAYLIST", f.cw * 0.5f)
        val tileSide = min(f.ch * 0.76f, f.cw * 0.30f)
        val tile = scratchRect.get()!!
        tile.set(f.left, f.cy - tileSide * 0.5f, f.left + tileSide, f.cy + tileSide * 0.5f)
        IosKit.glowDisc(canvas, tile.centerX(), tile.centerY(), tileSide * 0.62f, tokens.glowTint, 0.16f)
        IosKit.panel(canvas, tile, tokens, tileSide * 0.28f, tokens.glowTint, 0.95f)
        IosKit.glyph(canvas, SharedGlyph.MUSIC, tile.centerX(), tile.centerY(), tileSide * 0.30f, tokens)
        val x = tile.right + f.cw * 0.045f
        val w = (f.right - x).coerceAtLeast(10f)
        val headP = tp(f, f.ch * 0.12f, tokens.fgPrimary, true, Paint.Align.LEFT, min = 10f, max = 18f)
        val subText = if (hasSession(media)) trackTitle(media) else "Choose your playlist"
        val subP = tp(f, f.ch * 0.095f, tokens.fgSecondary, true, Paint.Align.LEFT, min = 8f, max = 13f)
        val gap = f.ch * 0.03f
        val blockH = headP.textSize * 0.95f + gap + subP.textSize * 0.95f
        val top = f.cy - blockH * 0.5f
        val headBaseline = top + headP.textSize * 0.95f
        val subBaseline = headBaseline + gap + subP.textSize * 0.95f
        IosKit.text(canvas, "Open Music", x, headBaseline, w, headP)
        IosKit.text(canvas, subText, x, subBaseline, w, subP)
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
        val labelP = tp(f, f.ch * 0.105f, tokens.fgPrimary, true, Paint.Align.CENTER, min = 9f, max = 16f)
        val subP = tp(f, f.ch * 0.078f, tokens.fgSecondary, true, Paint.Align.CENTER, 0.12f, min = 7f, max = 11f)
        val gap = tileSide * 0.08f
        val subGap = if (c.showSubtitle) subP.textSize * 0.35f else 0f
        val blockH = tileSide + gap + labelP.textSize * 0.92f +
            (if (c.showSubtitle) subGap + subP.textSize * 0.95f else 0f)
        val top = f.top + ((f.ch - blockH) * 0.5f).coerceAtLeast(0f)
        val tile = scratchRect.get()!!
        tile.set(f.cx - tileSide * 0.5f, top, f.cx + tileSide * 0.5f, top + tileSide)
        IosKit.glowDisc(canvas, tile.centerX(), tile.centerY(), tileSide * 0.72f, tokens.glowTint, 0.18f)
        IosKit.panel(canvas, tile, tokens, tileSide * 0.27f, tokens.glowTint, 0.95f)
        IosKit.glyph(canvas, SharedGlyph.MUSIC, tile.centerX(), tile.centerY(), tileSide * 0.30f, tokens)
        val labelY = tile.bottom + gap + labelP.textSize * 0.92f
        IosKit.text(canvas, label, f.cx, labelY, f.cw, labelP)
        if (c.showSubtitle) {
            val subY = labelY + subGap + subP.textSize * 0.95f
            IosKit.text(canvas, "OPEN APP", f.cx, subY, f.cw, subP)
        }
    }
}
