package com.example.ime

import com.example.data.KeyboardSettings

/**
 * Per-category tactile haptic feedback profiles.
 * Every category can be individually enabled or disabled while always respecting
 * the master toggle and the Android system haptic feedback setting.
 */
enum class HapticCategory(
    val label: String,
    val strengthMultiplier: Float,
    val durationMs: Long
) {
    KEYPRESS("Normal Keypress", 1.0f, 8L),
    LONG_PRESS("Long Press & Alternates", 1.18f, 11L),
    SPACEBAR("Spacebar & Trackpad", 1.14f, 10L),
    BACKSPACE("Backspace & Delete", 1.24f, 12L),
    EMOJI("Emoji Selection", 0.96f, 8L),
    TOOLBAR("Toolbar & Controls", 1.06f, 9L);

    fun isEnabledIn(settings: KeyboardSettings): Boolean {
        if (!settings.hapticsEnabled) return false
        return when (this) {
            KEYPRESS -> settings.hapticKeypress
            LONG_PRESS -> settings.hapticLongPress
            SPACEBAR -> settings.hapticSpacebar
            BACKSPACE -> settings.hapticBackspace
            EMOJI -> settings.hapticEmoji
            TOOLBAR -> settings.hapticToolbar
        }
    }

    fun toKeySound(): FeedbackController.KeySound = when (this) {
        KEYPRESS -> FeedbackController.KeySound.STANDARD
        LONG_PRESS -> FeedbackController.KeySound.SPECIAL
        SPACEBAR -> FeedbackController.KeySound.SPACE
        BACKSPACE -> FeedbackController.KeySound.DELETE
        EMOJI -> FeedbackController.KeySound.SPECIAL
        TOOLBAR -> FeedbackController.KeySound.SPECIAL
    }
}
