package com.example.ime

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

class FeedbackController(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var lastSoundMs = 0L
    private var lastHapticMs = 0L

    enum class KeySound {
        STANDARD,
        DELETE,
        SPACE,
        RETURN,
        SPECIAL
    }

    fun playKeyFeedback(
        view: View?,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        hapticStrength: Float,
        sound: KeySound = KeySound.STANDARD,
        soundVolume: Float = 0.45f,
        specialKeyFeedback: Boolean = true
    ) {
        val now = SystemClock.elapsedRealtime()
        val isSpecial = sound != KeySound.STANDARD

        if (soundEnabled && (!isSpecial || specialKeyFeedback || sound == KeySound.STANDARD)) {
            if (now - lastSoundMs >= MIN_SOUND_GAP_MS) {
                lastSoundMs = now
                val effect = when (sound) {
                    KeySound.STANDARD -> AudioManager.FX_KEYPRESS_STANDARD
                    KeySound.DELETE -> AudioManager.FX_KEYPRESS_DELETE
                    KeySound.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                    KeySound.RETURN -> AudioManager.FX_KEYPRESS_RETURN
                    KeySound.SPECIAL -> AudioManager.FX_KEY_CLICK
                }
                val vol = (soundVolume.coerceIn(0.1f, 1.0f) * if (isSpecial) 0.92f else 1.0f)
                runCatching { audioManager?.playSoundEffect(effect, vol) }
            }
        }

        if (hapticsEnabled) {
            if (now - lastHapticMs >= MIN_HAPTIC_GAP_MS) {
                lastHapticMs = now
                val strengthMultiplier = if (isSpecial && specialKeyFeedback) 1.25f else 1.0f
                val durationMs = if (isSpecial && specialKeyFeedback) 13L else 9L
                runCatching {
                    val v = vibrator
                    if (v != null && v.hasVibrator()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val amp = (hapticStrength.coerceIn(0.1f, 1.0f) * 135 * strengthMultiplier)
                                .toInt()
                                .coerceIn(18, 210)
                            v.vibrate(VibrationEffect.createOneShot(durationMs, amp))
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val amp = (hapticStrength.coerceIn(0.1f, 1.0f) * 105 * strengthMultiplier)
                                .toInt()
                                .coerceIn(15, 180)
                            v.vibrate(VibrationEffect.createOneShot(durationMs, amp))
                        } else {
                            view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    } else {
                        view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                }
            }
        }
    }

    companion object {
        private const val MIN_SOUND_GAP_MS = 28L
        private const val MIN_HAPTIC_GAP_MS = 22L
    }
}
