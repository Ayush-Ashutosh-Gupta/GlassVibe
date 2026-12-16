package com.aagstudios.glassvibe.games

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.aagstudios.glassvibe.repository.GameProgressRepository
import java.util.EnumMap

object GameAudioHaptics {

    @Volatile
    private var toneGenerator: ToneGenerator? = null

    private val lastSoundMs = EnumMap<GameSoundEffect, Long>(GameSoundEffect::class.java)
    private val lastHapticMs = EnumMap<GameHapticType, Long>(GameHapticType::class.java)
    private val lock = Any()

    private fun getToneGen(): ToneGenerator? {
        if (toneGenerator != null) return toneGenerator
        return try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 42).also { toneGenerator = it }
        } catch (_: Throwable) {
            null
        }
    }

    fun playSound(context: Context, effect: GameSoundEffect) {
        if (!GameProgressRepository.isSoundEnabled(context)) return
        val now = SystemClock.uptimeMillis()
        val cooldown = when (effect) {
            GameSoundEffect.SPLASH, GameSoundEffect.TAP -> 48L
            GameSoundEffect.MERGE -> 65L
            GameSoundEffect.FAIL, GameSoundEffect.SUCCESS -> 110L
        }
        synchronized(lock) {
            val prev = lastSoundMs[effect] ?: 0L
            if (now - prev < cooldown) return
            lastSoundMs[effect] = now
        }
        try {
            val tone = when (effect) {
                GameSoundEffect.TAP -> ToneGenerator.TONE_PROP_BEEP
                GameSoundEffect.MERGE -> ToneGenerator.TONE_PROP_ACK
                GameSoundEffect.SUCCESS -> ToneGenerator.TONE_PROP_BEEP2
                GameSoundEffect.SPLASH -> ToneGenerator.TONE_SUP_PIP
                GameSoundEffect.FAIL -> ToneGenerator.TONE_PROP_NACK
            }
            val dur = when (effect) {
                GameSoundEffect.TAP -> 35
                GameSoundEffect.MERGE -> 70
                GameSoundEffect.SUCCESS -> 140
                GameSoundEffect.SPLASH -> 50
                GameSoundEffect.FAIL -> 170
            }
            getToneGen()?.startTone(tone, dur)
        } catch (_: Throwable) {
        }
    }

    fun triggerHaptic(context: Context, type: GameHapticType) {
        if (!GameProgressRepository.isHapticsEnabled(context)) return
        val now = SystemClock.uptimeMillis()
        val cooldown = if (type == GameHapticType.LIGHT_TAP) 30L else 55L
        synchronized(lock) {
            val prev = lastHapticMs[type] ?: 0L
            if (now - prev < cooldown) return
            lastHapticMs[type] = now
        }
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            val ms = when (type) {
                GameHapticType.LIGHT_TAP -> 12L
                GameHapticType.MEDIUM_IMPACT -> 24L
                GameHapticType.SUCCESS_PULSE -> 42L
                GameHapticType.ERROR_BUZZ -> 60L
            }
            val amp = when (type) {
                GameHapticType.LIGHT_TAP -> 75
                GameHapticType.MEDIUM_IMPACT -> 140
                GameHapticType.SUCCESS_PULSE -> 210
                GameHapticType.ERROR_BUZZ -> 180
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        } catch (_: Throwable) {
        }
    }
}
