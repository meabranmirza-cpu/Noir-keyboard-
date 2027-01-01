package com.example.ime

import android.content.ContentResolver
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View

class FeedbackController(context: Context) {

    private val contentResolver: ContentResolver? = context.contentResolver
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var lastSoundMs = 0L
    private var lastHapticMs = 0L
    private var lastSystemSettingCheckMs = 0L
    private var systemHapticsEnabled = true

    enum class KeySound {
        STANDARD,
        DELETE,
        SPACE,
        RETURN,
        SHIFT,
        SPECIAL
    }

    fun playKeyFeedback(
        view: View?,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        hapticStrength: Float,
        sound: KeySound = KeySound.STANDARD,
        soundVolume: Float = 0.45f,
        specialKeyFeedback: Boolean = true,
        hapticCategory: HapticCategory? = null
    ) {
        val now = SystemClock.elapsedRealtime()
        val isSpecial = sound != KeySound.STANDARD

        if (soundEnabled && (!isSpecial || specialKeyFeedback)) {
            val ringerAllowsSound = runCatching {
                audioManager?.ringerMode == AudioManager.RINGER_MODE_NORMAL
            }.getOrDefault(true)
            if (ringerAllowsSound && now - lastSoundMs >= MIN_SOUND_GAP_MS) {
                lastSoundMs = now
                val effect = when (sound) {
                    KeySound.STANDARD -> AudioManager.FX_KEYPRESS_STANDARD
                    KeySound.DELETE -> AudioManager.FX_KEYPRESS_DELETE
                    KeySound.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                    KeySound.RETURN -> AudioManager.FX_KEYPRESS_RETURN
                    KeySound.SHIFT, KeySound.SPECIAL -> AudioManager.FX_KEY_CLICK
                }
                val volScale = when (sound) {
                    KeySound.RETURN -> 1.0f
                    KeySound.DELETE -> 0.94f
                    KeySound.SPACE -> 0.96f
                    KeySound.SHIFT, KeySound.SPECIAL -> 0.88f
                    KeySound.STANDARD -> 1.0f
                }
                val vol = (soundVolume.coerceIn(0.1f, 1.0f) * volScale)
                runCatching { audioManager?.playSoundEffect(effect, vol) }
            }
        }

        if (hapticsEnabled) {
            if (now - lastSystemSettingCheckMs > SYSTEM_SETTING_CACHE_MS) {
                lastSystemSettingCheckMs = now
                systemHapticsEnabled = runCatching {
                    val cr = contentResolver ?: return@runCatching true
                    Settings.System.getInt(cr, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
                }.getOrDefault(true)
            }
            if (systemHapticsEnabled && now - lastHapticMs >= MIN_HAPTIC_GAP_MS) {
                lastHapticMs = now
                val strengthMultiplier = when {
                    hapticCategory != null -> hapticCategory.strengthMultiplier
                    !specialKeyFeedback || !isSpecial -> 1.0f
                    sound == KeySound.RETURN -> 1.32f
                    sound == KeySound.DELETE -> 1.24f
                    sound == KeySound.SPACE -> 1.18f
                    sound == KeySound.SHIFT -> 1.16f
                    else -> 1.15f
                }
                val durationMs = when {
                    hapticCategory != null -> hapticCategory.durationMs
                    !specialKeyFeedback || !isSpecial -> 8L
                    sound == KeySound.RETURN -> 14L
                    sound == KeySound.DELETE -> 12L
                    sound == KeySound.SPACE -> 11L
                    else -> 10L
                }
                runCatching {
                    val v = vibrator
                    if (v != null && v.hasVibrator()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val amp = (hapticStrength.coerceIn(0.1f, 1.0f) * 135 * strengthMultiplier)
                                .toInt()
                                .coerceIn(18, 215)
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
        private const val MIN_SOUND_GAP_MS = 18L
        private const val MIN_HAPTIC_GAP_MS = 16L
        private const val SYSTEM_SETTING_CACHE_MS = 1500L
    }
}
