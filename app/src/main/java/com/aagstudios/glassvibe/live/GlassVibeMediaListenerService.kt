package com.aagstudios.glassvibe.live

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import com.aagstudios.glassvibe.utils.RealSystemDataProvider

/**
 * Opt-in NotificationListenerService used exclusively to bind MediaSessionManager
 * so GlassVibe Live can display authentic currently-playing track metadata, album art,
 * playback position, and transport controls without reading private notifications.
 */
class GlassVibeMediaListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private val trackedControllers = mutableListOf<MediaController>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            GlassVibeLiveManager.onExternalMediaChanged(applicationContext)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            GlassVibeLiveManager.onExternalMediaChanged(applicationContext)
        }

        override fun onSessionDestroyed() {
            rebindActiveControllers()
            GlassVibeLiveManager.onExternalMediaChanged(applicationContext)
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        updateTrackedControllers(controllers.orEmpty())
        GlassVibeLiveManager.onExternalMediaChanged(applicationContext)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            sessionManager = mgr
            val component = ComponentName(this, GlassVibeMediaListenerService::class.java)
            mgr?.addOnActiveSessionsChangedListener(sessionsListener, component, mainHandler)
            updateTrackedControllers(mgr?.getActiveSessions(component).orEmpty())
            GlassVibeLiveManager.onExternalMediaChanged(applicationContext)
        }
    }

    override fun onListenerDisconnected() {
        clearTrackedControllers()
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        sessionManager = null
        super.onListenerDisconnected()
    }

    private fun rebindActiveControllers() {
        runCatching {
            val component = ComponentName(this, GlassVibeMediaListenerService::class.java)
            val list = sessionManager?.getActiveSessions(component).orEmpty()
            updateTrackedControllers(list)
        }
    }

    private fun updateTrackedControllers(controllers: List<MediaController>) {
        clearTrackedControllers()
        controllers.forEach { controller ->
            runCatching {
                controller.registerCallback(controllerCallback, mainHandler)
                trackedControllers.add(controller)
            }
        }
    }

    private fun clearTrackedControllers() {
        trackedControllers.forEach { c ->
            runCatching { c.unregisterCallback(controllerCallback) }
        }
        trackedControllers.clear()
    }

    companion object {

        fun hasNotificationListenerAccess(context: Context): Boolean {
            return runCatching {
                NotificationManagerCompat
                    .getEnabledListenerPackages(context.applicationContext)
                    .contains(context.packageName)
            }.getOrDefault(false)
        }

        fun getCurrentMediaMetadata(context: Context): LiveMediaMetadata =
            getCurrentMediaMetadata(context, RealSystemDataProvider.getAudioMediaStatus(context))

        fun getCurrentMediaMetadata(
            context: Context,
            audioStatus: com.aagstudios.glassvibe.utils.MediaStatusInfo
        ): LiveMediaMetadata {
            val appCtx = context.applicationContext ?: context

            if (hasNotificationListenerAccess(appCtx)) {
                val controller = findPrimaryController(appCtx)
                if (controller != null) {
                    val pb = controller.playbackState
                    val meta = controller.metadata
                    val stateCode = pb?.state ?: PlaybackState.STATE_NONE
                    val isPlaying = stateCode == PlaybackState.STATE_PLAYING ||
                        stateCode == PlaybackState.STATE_BUFFERING
                    val title = meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                        ?: meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                        ?: ""
                    val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                        ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                        ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                        ?: ""
                    val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
                    val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
                    val positionMs = pb?.position?.coerceAtLeast(0L) ?: 0L
                    val speed = pb?.playbackSpeed ?: 1f
                    val updateElapsed = pb?.lastPositionUpdateTime ?: 0L
                    val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                    val scaledArt = rawArt?.let { scaleArtwork(it) }
                    val hasProgress = durationMs > 0L && pb != null && stateCode != PlaybackState.STATE_NONE
                    val hasTrack = title.isNotBlank() || artist.isNotBlank() || scaledArt != null

                    if (hasTrack || isPlaying || stateCode == PlaybackState.STATE_PAUSED) {
                        return LiveMediaMetadata(
                            isPlaying = isPlaying || audioStatus.isMusicActive,
                            title = title.ifBlank { if (isPlaying) "Playing Media" else "Media Paused" },
                            artist = artist.ifBlank { audioStatus.outputDeviceName },
                            album = album,
                            packageName = controller.packageName ?: "",
                            albumArt = scaledArt,
                            durationMs = durationMs,
                            positionMs = positionMs,
                            playbackSpeed = speed,
                            lastUpdateElapsedMs = updateElapsed,
                            volumePercent = audioStatus.volumePercent,
                            outputDeviceName = audioStatus.outputDeviceName,
                            hasSessionMetadata = hasTrack,
                            hasPlaybackProgress = hasProgress
                        )
                    }
                }
            }

            return LiveMediaMetadata(
                isPlaying = audioStatus.isMusicActive,
                title = if (audioStatus.isMusicActive) "Audio Active" else "",
                artist = audioStatus.outputDeviceName,
                volumePercent = audioStatus.volumePercent,
                outputDeviceName = audioStatus.outputDeviceName,
                hasSessionMetadata = false,
                hasPlaybackProgress = false
            )
        }

        fun sendPlayPause(context: Context) {
            val controller = findPrimaryController(context)
            if (controller != null) {
                val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                runCatching {
                    if (playing) controller.transportControls.pause()
                    else controller.transportControls.play()
                    return
                }
            }
            RealSystemDataProvider.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }

        fun sendNext(context: Context) {
            val controller = findPrimaryController(context)
            if (controller != null) {
                runCatching {
                    controller.transportControls.skipToNext()
                    return
                }
            }
            RealSystemDataProvider.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
        }

        fun sendPrevious(context: Context) {
            val controller = findPrimaryController(context)
            if (controller != null) {
                runCatching {
                    controller.transportControls.skipToPrevious()
                    return
                }
            }
            RealSystemDataProvider.dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }

        private fun findPrimaryController(context: Context): MediaController? {
            val appCtx = context.applicationContext ?: context
            if (!hasNotificationListenerAccess(appCtx)) return null
            return runCatching {
                val mgr = appCtx.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                    ?: return null
                val component = ComponentName(appCtx, GlassVibeMediaListenerService::class.java)
                val sessions = mgr.getActiveSessions(component)
                sessions.firstOrNull {
                    val s = it.playbackState?.state
                    s == PlaybackState.STATE_PLAYING || s == PlaybackState.STATE_BUFFERING
                } ?: sessions.firstOrNull {
                    it.playbackState?.state == PlaybackState.STATE_PAUSED
                } ?: sessions.firstOrNull()
            }.getOrNull()
        }

        private fun scaleArtwork(src: Bitmap): Bitmap {
            val maxDim = 144
            if (src.width <= maxDim && src.height <= maxDim) return src
            val ratio = minOf(maxDim.toFloat() / src.width.coerceAtLeast(1), maxDim.toFloat() / src.height.coerceAtLeast(1))
            val w = (src.width * ratio).toInt().coerceAtLeast(1)
            val h = (src.height * ratio).toInt().coerceAtLeast(1)
            return runCatching { Bitmap.createScaledBitmap(src, w, h, true) }.getOrDefault(src)
        }
    }
}
