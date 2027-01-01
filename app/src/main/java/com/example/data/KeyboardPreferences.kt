package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.keyboardDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "keyflow_preferences"
)

class KeyboardPreferences(private val context: Context) {

    private object Keys {
        val APPEARANCE = stringPreferencesKey("appearance_mode")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val ACTIVE_CUSTOM_THEME_ID = stringPreferencesKey("active_custom_theme_id")
        val SAVED_CUSTOM_THEMES = stringPreferencesKey("saved_custom_themes")
        val CUSTOM_GRADIENT_INDEX = intPreferencesKey("custom_gradient_index")
        val GLASS_STYLE = stringPreferencesKey("glass_style")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val GLASS_TRANSPARENCY = floatPreferencesKey("glass_transparency")
        val KEY_SURFACE_OPACITY = floatPreferencesKey("key_surface_opacity")
        val BACKGROUND_OPACITY = floatPreferencesKey("background_opacity")
        val BG_VISIBILITY_LEVEL = floatPreferencesKey("bg_visibility_level")
        val GLASS_TINT_STRENGTH = floatPreferencesKey("glass_tint_strength")
        val GLASS_BLUR = floatPreferencesKey("glass_blur_intensity")
        val GLASS_REFLECTION = floatPreferencesKey("glass_reflection_intensity")
        val GLASS_SHADOW = floatPreferencesKey("glass_shadow_depth")
        val GLASS_HIGHLIGHT = floatPreferencesKey("glass_highlight_intensity")
        val CONTOUR_GLOW_ENABLED = booleanPreferencesKey("contour_glow_enabled")
        val CONTOUR_GLOW_INTENSITY = floatPreferencesKey("contour_glow_intensity")
        val LIVING_FLOW_ENABLED = booleanPreferencesKey("living_flow_enabled")
        val DYNAMIC_LIGHT_TRAIL = booleanPreferencesKey("dynamic_light_trail")
        val PER_APP_GLASS_PROFILES = stringPreferencesKey("per_app_glass_profiles")
        val CORNER_RADIUS_DP = floatPreferencesKey("corner_radius_dp")
        val ANIM_INTENSITY = floatPreferencesKey("animation_intensity")
        val ANIMATION_MODE = stringPreferencesKey("animation_mode")
        val REDUCE_TRANSPARENCY = booleanPreferencesKey("reduce_transparency")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val ENABLED_LANGUAGES = stringPreferencesKey("enabled_languages")
        val ACTIVE_LANGUAGE = stringPreferencesKey("active_language")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_STRENGTH = floatPreferencesKey("haptic_strength")
        val SPECIAL_KEY_FEEDBACK = booleanPreferencesKey("special_key_feedback")
        val AUTO_CORRECTION = booleanPreferencesKey("auto_correction")
        val AUTO_CAP = booleanPreferencesKey("auto_capitalization")
        val CAPS_LOCK = booleanPreferencesKey("caps_lock_enabled")
        val DOUBLE_SPACE_PERIOD = booleanPreferencesKey("double_space_period")
        val SMART_PUNCTUATION = booleanPreferencesKey("smart_punctuation")
        val SWIPE_TYPING = booleanPreferencesKey("swipe_typing")
        val PREDICTIVE_TEXT = booleanPreferencesKey("predictive_text")
        val INLINE_PREDICTIONS = booleanPreferencesKey("inline_predictions")
        val PERSONALIZED_LEARNING = booleanPreferencesKey("personalized_learning")
        val CHAR_PREVIEW = booleanPreferencesKey("char_preview")
        val LONG_PRESS_ALTS = booleanPreferencesKey("long_press_alts")
        val PASSWORD_NUMBER_ROW = booleanPreferencesKey("password_number_row")
        val DEDICATED_NUMBER_ROW = booleanPreferencesKey("dedicated_number_row")
        val BACKSPACE_SWIPE_DELETE = booleanPreferencesKey("backspace_swipe_delete")
        val AUTO_PAIR_BRACKETS = booleanPreferencesKey("auto_pair_brackets")
        val DUPLICATE_WORD_DETECTION = booleanPreferencesKey("duplicate_word_detection")
        val STATS_KEYSTROKES = longPreferencesKey("stats_keystrokes")
        val STATS_WORDS = longPreferencesKey("stats_words_typed")
        val STATS_CORRECTIONS = longPreferencesKey("stats_corrections_applied")
        val STATS_SNIPPETS = longPreferencesKey("stats_snippets_expanded")
        val HEIGHT_SCALE = floatPreferencesKey("height_scale")
        val ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode")
        val TABLET_LAYOUT_MODE = stringPreferencesKey("tablet_layout_mode")
        val SHOW_EMOJI_KEY = booleanPreferencesKey("show_emoji_key")
        val SHOW_SKIN_TONE_HINTS = booleanPreferencesKey("show_skin_tone_hints")
        val EMOJI_SUGGESTIONS = booleanPreferencesKey("emoji_suggestions")
        val CLIPBOARD_ENABLED = booleanPreferencesKey("clipboard_enabled")
        val CLIPBOARD_MAX_ITEMS = intPreferencesKey("clipboard_max_items")
        val CLIPBOARD_RETENTION_HOURS = intPreferencesKey("clipboard_retention_hours")
        val VOICE_TYPING = booleanPreferencesKey("voice_typing")
        val SHOW_TOOLBAR = booleanPreferencesKey("show_toolbar")
        val RECENT_EMOJIS = stringPreferencesKey("recent_emojis")
        val FAVORITE_EMOJIS = stringPreferencesKey("favorite_emojis")
        val EMOJI_USAGE_COUNTS = stringPreferencesKey("emoji_usage_counts")
        val EMOJI_SIZE_SCALE = floatPreferencesKey("emoji_size_scale")
        val EMOJI_DENSITY_MODE = stringPreferencesKey("emoji_density_mode")
        val EMOJI_SPACING_DP = floatPreferencesKey("emoji_spacing_dp")
        val PREFERRED_SKIN_TONE = stringPreferencesKey("preferred_skin_tone")
        val RECENT_EMOJI_SEARCHES = stringPreferencesKey("recent_emoji_searches")
        val EMOJI_COMBO_COUNTS = stringPreferencesKey("emoji_combo_counts")
        val KEY_SIZE_SCALE = floatPreferencesKey("key_size_scale")
        val KEY_SPACING_DP = floatPreferencesKey("key_spacing_dp")
        val HAPTIC_KEYPRESS = booleanPreferencesKey("haptic_keypress")
        val HAPTIC_LONG_PRESS = booleanPreferencesKey("haptic_long_press")
        val HAPTIC_SPACEBAR = booleanPreferencesKey("haptic_spacebar")
        val HAPTIC_BACKSPACE = booleanPreferencesKey("haptic_backspace")
        val HAPTIC_EMOJI = booleanPreferencesKey("haptic_emoji")
        val HAPTIC_TOOLBAR = booleanPreferencesKey("haptic_toolbar")
        val HAPTIC_PROFILE = stringPreferencesKey("haptic_profile")
        val THREE_TYPE_EMOJI_BAR = booleanPreferencesKey("three_type_emoji_bar")
        val PERSONAL_EMOJI_LEARNING = booleanPreferencesKey("personal_emoji_learning")
        val EMOJI_STYLE_PREF = stringPreferencesKey("emoji_style_pref")
        val LAST_EMOJI_CATEGORY = stringPreferencesKey("last_emoji_category")
        val EMOJI_IGNORED_COUNTS = stringPreferencesKey("emoji_ignored_counts")
        val EMOJI_CONTEXT_PREFS = stringPreferencesKey("emoji_context_prefs")
    }

    val settingsFlow: Flow<KeyboardSettings> = context.keyboardDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences())
            else throw e
        }
        .map { prefs ->
            val appearance = prefs[Keys.APPEARANCE]
                ?.let { runCatching { AppearanceMode.valueOf(it) }.getOrNull() }
                ?: AppearanceMode.AUTOMATIC

            val glassStyle = prefs[Keys.GLASS_STYLE]
                ?.let { runCatching { GlassStyle.valueOf(it) }.getOrNull() }
                ?: GlassStyle.LIQUID_GLASS

            val enabledLangs = prefs[Keys.ENABLED_LANGUAGES]
                ?.split(",")
                ?.mapNotNull { code -> KeyboardLanguage.entries.firstOrNull { it.name == code } }
                ?.takeIf { it.isNotEmpty() }
                ?: listOf(KeyboardLanguage.ENGLISH, KeyboardLanguage.BANGLA)

            val activeLang = prefs[Keys.ACTIVE_LANGUAGE]
                ?.let { code -> KeyboardLanguage.entries.firstOrNull { it.name == code } }
                ?.takeIf { it in enabledLangs }
                ?: enabledLangs.first()

            val oneHanded = prefs[Keys.ONE_HANDED_MODE]
                ?.let { runCatching { OneHandedMode.valueOf(it) }.getOrNull() }
                ?: OneHandedMode.OFF

            val tabletMode = prefs[Keys.TABLET_LAYOUT_MODE]
                ?.let { runCatching { TabletLayoutMode.valueOf(it) }.getOrNull() }
                ?: TabletLayoutMode.STANDARD

            val recentEmojis = prefs[Keys.RECENT_EMOJIS]
                ?.split("\u001F")
                ?.filter { it.isNotBlank() }
                ?.takeIf { it.isNotEmpty() }
                ?: KeyboardSettings().recentEmojis

            val favoriteEmojis = prefs[Keys.FAVORITE_EMOJIS]
                ?.split("\u001F")
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?: emptyList()

            val emojiUsageCounts = decodeEmojiCounts(prefs[Keys.EMOJI_USAGE_COUNTS].orEmpty())
            val emojiComboCounts = decodeEmojiCounts(prefs[Keys.EMOJI_COMBO_COUNTS].orEmpty())
            val recentEmojiSearches = prefs[Keys.RECENT_EMOJI_SEARCHES]
                ?.split("\u001F")
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?.take(8)
                ?: emptyList()
            val emojiDensity = prefs[Keys.EMOJI_DENSITY_MODE]
                ?.let { runCatching { EmojiDensityMode.valueOf(it) }.getOrNull() }
                ?: EmojiDensityMode.COMFORTABLE

            val hapticProfile = prefs[Keys.HAPTIC_PROFILE]
                ?.let { runCatching { HapticProfile.valueOf(it) }.getOrNull() }
                ?: HapticProfile.MEDIUM

            val emojiStylePref = prefs[Keys.EMOJI_STYLE_PREF]
                ?.let { runCatching { EmojiStylePreference.valueOf(it) }.getOrNull() }
                ?: EmojiStylePreference.AUTO

            val emojiIgnoredCounts = decodeEmojiCounts(prefs[Keys.EMOJI_IGNORED_COUNTS].orEmpty())
            val emojiContextPrefs = decodeStringMap(prefs[Keys.EMOJI_CONTEXT_PREFS].orEmpty())

            val themePreset = prefs[Keys.THEME_PRESET]
                ?.let { runCatching { KeyboardThemePreset.valueOf(it) }.getOrNull() }
                ?: KeyboardThemePreset.LIQUID_GLASS

            val savedCustomThemes = decodeCustomThemes(prefs[Keys.SAVED_CUSTOM_THEMES].orEmpty())

            val reduceMotionVal = prefs[Keys.REDUCE_MOTION] ?: false
            val animMode = prefs[Keys.ANIMATION_MODE]
                ?.let { runCatching { AnimationMode.valueOf(it) }.getOrNull() }
                ?: if (reduceMotionVal) AnimationMode.REDUCE_MOTION else AnimationMode.ANIMATION_BOOST

            KeyboardSettings(
                appearanceMode = appearance,
                activeThemePreset = themePreset,
                activeCustomThemeId = prefs[Keys.ACTIVE_CUSTOM_THEME_ID]?.takeIf { it.isNotBlank() },
                savedCustomThemes = savedCustomThemes,
                customGradientIndex = (prefs[Keys.CUSTOM_GRADIENT_INDEX] ?: 0).coerceIn(0, GradientPalette.entries.lastIndex),
                glassStyle = glassStyle,
                glassIntensity = (prefs[Keys.GLASS_INTENSITY] ?: 0.76f).coerceIn(0f, 1f),
                glassTransparency = (prefs[Keys.GLASS_TRANSPARENCY] ?: 0.64f).coerceIn(0f, 1f),
                keySurfaceOpacity = (prefs[Keys.KEY_SURFACE_OPACITY] ?: 0.78f).coerceIn(0.40f, 1.0f),
                backgroundOpacity = (prefs[Keys.BACKGROUND_OPACITY] ?: 0.54f).coerceIn(0.25f, 1.0f),
                backgroundVisibilityLevel = (prefs[Keys.BG_VISIBILITY_LEVEL] ?: 0.64f).coerceIn(0f, 1f),
                glassTintStrength = (prefs[Keys.GLASS_TINT_STRENGTH] ?: 0.36f).coerceIn(0f, 1f),
                glassBlurIntensity = (prefs[Keys.GLASS_BLUR] ?: 0.58f).coerceIn(0f, 1f),
                glassReflectionIntensity = (prefs[Keys.GLASS_REFLECTION] ?: 0.72f).coerceIn(0f, 1f),
                glassShadowDepth = (prefs[Keys.GLASS_SHADOW] ?: 0.56f).coerceIn(0f, 1f),
                glassHighlightIntensity = (prefs[Keys.GLASS_HIGHLIGHT] ?: 0.76f).coerceIn(0f, 1f),
                contourGlowEnabled = prefs[Keys.CONTOUR_GLOW_ENABLED] ?: true,
                contourGlowIntensity = (prefs[Keys.CONTOUR_GLOW_INTENSITY] ?: 0.54f).coerceIn(0f, 1f),
                livingFlowEnabled = prefs[Keys.LIVING_FLOW_ENABLED] ?: true,
                dynamicLightTrailEnabled = prefs[Keys.DYNAMIC_LIGHT_TRAIL] ?: false,
                perAppGlassProfiles = decodeFloatMap(prefs[Keys.PER_APP_GLASS_PROFILES].orEmpty()),
                cornerRadiusDp = (prefs[Keys.CORNER_RADIUS_DP] ?: 7.5f).coerceIn(4f, 14f),
                animationIntensity = (prefs[Keys.ANIM_INTENSITY] ?: 0.95f).coerceIn(0f, 1f),
                animationMode = animMode,
                reduceTransparency = prefs[Keys.REDUCE_TRANSPARENCY] ?: false,
                reduceMotion = reduceMotionVal || animMode == AnimationMode.REDUCE_MOTION,
                highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
                enabledLanguages = enabledLangs,
                activeLanguage = activeLang,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 0.45f).coerceIn(0.1f, 1.0f),
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                hapticStrength = (prefs[Keys.HAPTIC_STRENGTH] ?: 0.5f).coerceIn(0.1f, 1.0f),
                hapticProfile = hapticProfile,
                specialKeyFeedback = prefs[Keys.SPECIAL_KEY_FEEDBACK] ?: true,
                hapticKeypress = prefs[Keys.HAPTIC_KEYPRESS] ?: true,
                hapticLongPress = prefs[Keys.HAPTIC_LONG_PRESS] ?: true,
                hapticSpacebar = prefs[Keys.HAPTIC_SPACEBAR] ?: true,
                hapticBackspace = prefs[Keys.HAPTIC_BACKSPACE] ?: true,
                hapticEmoji = prefs[Keys.HAPTIC_EMOJI] ?: true,
                hapticToolbar = prefs[Keys.HAPTIC_TOOLBAR] ?: true,
                autoCorrectionEnabled = prefs[Keys.AUTO_CORRECTION] ?: true,
                autoCapitalizationEnabled = prefs[Keys.AUTO_CAP] ?: true,
                capsLockEnabled = prefs[Keys.CAPS_LOCK] ?: true,
                doubleSpacePeriodEnabled = prefs[Keys.DOUBLE_SPACE_PERIOD] ?: true,
                smartPunctuationEnabled = prefs[Keys.SMART_PUNCTUATION] ?: true,
                swipeTypingEnabled = prefs[Keys.SWIPE_TYPING] ?: true,
                predictiveTextEnabled = prefs[Keys.PREDICTIVE_TEXT] ?: true,
                inlinePredictionsEnabled = prefs[Keys.INLINE_PREDICTIONS] ?: true,
                personalizedLearningEnabled = prefs[Keys.PERSONALIZED_LEARNING] ?: true,
                characterPreviewEnabled = prefs[Keys.CHAR_PREVIEW] ?: true,
                longPressAlternatesEnabled = prefs[Keys.LONG_PRESS_ALTS] ?: true,
                passwordNumberRowEnabled = prefs[Keys.PASSWORD_NUMBER_ROW] ?: true,
                dedicatedNumberRowEnabled = prefs[Keys.DEDICATED_NUMBER_ROW] ?: false,
                backspaceSwipeDeleteEnabled = prefs[Keys.BACKSPACE_SWIPE_DELETE] ?: true,
                autoPairBracketsEnabled = prefs[Keys.AUTO_PAIR_BRACKETS] ?: false,
                duplicateWordDetectionEnabled = prefs[Keys.DUPLICATE_WORD_DETECTION] ?: true,
                statsKeystrokes = (prefs[Keys.STATS_KEYSTROKES] ?: 0L).coerceAtLeast(0L),
                statsWordsTyped = (prefs[Keys.STATS_WORDS] ?: 0L).coerceAtLeast(0L),
                statsCorrectionsApplied = (prefs[Keys.STATS_CORRECTIONS] ?: 0L).coerceAtLeast(0L),
                statsSnippetsExpanded = (prefs[Keys.STATS_SNIPPETS] ?: 0L).coerceAtLeast(0L),
                keyboardHeightScale = (prefs[Keys.HEIGHT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
                keySizeScale = (prefs[Keys.KEY_SIZE_SCALE] ?: 1.0f).coerceIn(0.88f, 1.15f),
                keySpacingDp = (prefs[Keys.KEY_SPACING_DP] ?: 5.5f).coerceIn(3.0f, 9.0f),
                oneHandedMode = oneHanded,
                tabletLayoutMode = tabletMode,
                showEmojiKey = prefs[Keys.SHOW_EMOJI_KEY] ?: true,
                showSkinToneHints = prefs[Keys.SHOW_SKIN_TONE_HINTS] ?: true,
                emojiSuggestionsEnabled = prefs[Keys.EMOJI_SUGGESTIONS] ?: true,
                threeTypeEmojiBarEnabled = prefs[Keys.THREE_TYPE_EMOJI_BAR] ?: true,
                personalEmojiLearningEnabled = prefs[Keys.PERSONAL_EMOJI_LEARNING] ?: true,
                emojiStylePreference = emojiStylePref,
                emojiSizeScale = (prefs[Keys.EMOJI_SIZE_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
                emojiDensityMode = emojiDensity,
                emojiSpacingDp = (prefs[Keys.EMOJI_SPACING_DP] ?: 4.0f).coerceIn(2.0f, 10.0f),
                preferredSkinToneSuffix = prefs[Keys.PREFERRED_SKIN_TONE].orEmpty(),
                lastEmojiCategory = prefs[Keys.LAST_EMOJI_CATEGORY].orEmpty().ifBlank { "smileys" },
                recentEmojiSearches = recentEmojiSearches,
                emojiComboCounts = emojiComboCounts,
                emojiIgnoredCounts = emojiIgnoredCounts,
                emojiContextPrefs = emojiContextPrefs,
                clipboardHistoryEnabled = prefs[Keys.CLIPBOARD_ENABLED] ?: true,
                clipboardMaxItems = (prefs[Keys.CLIPBOARD_MAX_ITEMS] ?: 20).coerceIn(5, 50),
                clipboardRetentionHours = ClipboardRetention.normalizeHours(
                    prefs[Keys.CLIPBOARD_RETENTION_HOURS] ?: ClipboardRetention.DEFAULT_HOURS
                ),
                voiceTypingEnabled = prefs[Keys.VOICE_TYPING] ?: true,
                showToolbar = prefs[Keys.SHOW_TOOLBAR] ?: true,
                recentEmojis = recentEmojis,
                favoriteEmojis = favoriteEmojis,
                emojiUsageCounts = emojiUsageCounts
            )
        }

    suspend fun updateAppearance(mode: AppearanceMode) {
        context.keyboardDataStore.edit { it[Keys.APPEARANCE] = mode.name }
    }

    suspend fun updateGlassStyle(style: GlassStyle) {
        context.keyboardDataStore.edit { it[Keys.GLASS_STYLE] = style.name }
    }

    suspend fun applyThemePreset(preset: KeyboardThemePreset) {
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = preset.name
            prefs[Keys.ACTIVE_CUSTOM_THEME_ID] = ""
            prefs[Keys.GLASS_STYLE] = preset.recommendedGlass.name
            when (preset) {
                KeyboardThemePreset.LIQUID_GLASS -> {
                    prefs[Keys.GLASS_INTENSITY] = 0.78f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.64f
                    prefs[Keys.KEY_SURFACE_OPACITY] = 0.78f
                    prefs[Keys.BACKGROUND_OPACITY] = 0.52f
                    prefs[Keys.BG_VISIBILITY_LEVEL] = 0.64f
                    prefs[Keys.GLASS_TINT_STRENGTH] = 0.36f
                    prefs[Keys.GLASS_BLUR] = 0.58f
                    prefs[Keys.GLASS_REFLECTION] = 0.74f
                    prefs[Keys.GLASS_HIGHLIGHT] = 0.78f
                    prefs[Keys.GLASS_SHADOW] = 0.56f
                    prefs[Keys.CONTOUR_GLOW_ENABLED] = true
                    prefs[Keys.CONTOUR_GLOW_INTENSITY] = 0.54f
                    prefs[Keys.CORNER_RADIUS_DP] = 7.5f
                }
                KeyboardThemePreset.CLASSIC_LIGHT -> {
                    prefs[Keys.APPEARANCE] = AppearanceMode.LIGHT.name
                    prefs[Keys.GLASS_INTENSITY] = 0f
                    prefs[Keys.KEY_SURFACE_OPACITY] = 1.0f
                    prefs[Keys.BACKGROUND_OPACITY] = 1.0f
                    prefs[Keys.GLASS_SHADOW] = 0.50f
                    prefs[Keys.CORNER_RADIUS_DP] = 6.0f
                }
                KeyboardThemePreset.CLASSIC_DARK -> {
                    prefs[Keys.APPEARANCE] = AppearanceMode.DARK.name
                    prefs[Keys.GLASS_INTENSITY] = 0f
                    prefs[Keys.KEY_SURFACE_OPACITY] = 1.0f
                    prefs[Keys.BACKGROUND_OPACITY] = 1.0f
                    prefs[Keys.GLASS_SHADOW] = 0.62f
                    prefs[Keys.CORNER_RADIUS_DP] = 6.0f
                }
                KeyboardThemePreset.CRYSTAL_GLASS -> {
                    prefs[Keys.GLASS_INTENSITY] = 0.95f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.80f
                    prefs[Keys.KEY_SURFACE_OPACITY] = 0.68f
                    prefs[Keys.BACKGROUND_OPACITY] = 0.42f
                    prefs[Keys.BG_VISIBILITY_LEVEL] = 0.78f
                    prefs[Keys.GLASS_TINT_STRENGTH] = 0.28f
                    prefs[Keys.GLASS_BLUR] = 0.46f
                    prefs[Keys.GLASS_REFLECTION] = 0.94f
                    prefs[Keys.GLASS_HIGHLIGHT] = 0.92f
                    prefs[Keys.GLASS_SHADOW] = 0.48f
                    prefs[Keys.CONTOUR_GLOW_ENABLED] = true
                    prefs[Keys.CONTOUR_GLOW_INTENSITY] = 0.68f
                    prefs[Keys.CORNER_RADIUS_DP] = 9.0f
                }
                KeyboardThemePreset.FROSTED_GLASS -> {
                    prefs[Keys.GLASS_INTENSITY] = 0.62f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.50f
                    prefs[Keys.KEY_SURFACE_OPACITY] = 0.82f
                    prefs[Keys.BACKGROUND_OPACITY] = 0.64f
                    prefs[Keys.BG_VISIBILITY_LEVEL] = 0.48f
                    prefs[Keys.GLASS_TINT_STRENGTH] = 0.48f
                    prefs[Keys.GLASS_BLUR] = 0.86f
                    prefs[Keys.GLASS_REFLECTION] = 0.48f
                    prefs[Keys.GLASS_HIGHLIGHT] = 0.56f
                    prefs[Keys.GLASS_SHADOW] = 0.46f
                    prefs[Keys.CONTOUR_GLOW_ENABLED] = true
                    prefs[Keys.CONTOUR_GLOW_INTENSITY] = 0.44f
                    prefs[Keys.CORNER_RADIUS_DP] = 8.0f
                }
                KeyboardThemePreset.SOFT_TRANSLUCENT -> {
                    prefs[Keys.GLASS_INTENSITY] = 0.54f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.66f
                    prefs[Keys.KEY_SURFACE_OPACITY] = 0.72f
                    prefs[Keys.BACKGROUND_OPACITY] = 0.48f
                    prefs[Keys.BG_VISIBILITY_LEVEL] = 0.70f
                    prefs[Keys.GLASS_TINT_STRENGTH] = 0.34f
                    prefs[Keys.GLASS_BLUR] = 0.52f
                    prefs[Keys.GLASS_REFLECTION] = 0.44f
                    prefs[Keys.GLASS_HIGHLIGHT] = 0.54f
                    prefs[Keys.GLASS_SHADOW] = 0.40f
                    prefs[Keys.CONTOUR_GLOW_ENABLED] = true
                    prefs[Keys.CONTOUR_GLOW_INTENSITY] = 0.46f
                    prefs[Keys.CORNER_RADIUS_DP] = 10.0f
                }
                KeyboardThemePreset.MINIMAL_MONOCHROME -> {
                    prefs[Keys.GLASS_INTENSITY] = 0.0f
                    prefs[Keys.KEY_SURFACE_OPACITY] = 1.0f
                    prefs[Keys.BACKGROUND_OPACITY] = 1.0f
                    prefs[Keys.GLASS_SHADOW] = 0.25f
                    prefs[Keys.CORNER_RADIUS_DP] = 5.5f
                }
                KeyboardThemePreset.DEEP_AMOLED -> {
                    prefs[Keys.APPEARANCE] = AppearanceMode.DARK.name
                    prefs[Keys.GLASS_INTENSITY] = 0.20f
                    prefs[Keys.KEY_SURFACE_OPACITY] = 1.0f
                    prefs[Keys.BACKGROUND_OPACITY] = 1.0f
                    prefs[Keys.GLASS_REFLECTION] = 0.35f
                    prefs[Keys.GLASS_SHADOW] = 0.72f
                    prefs[Keys.CORNER_RADIUS_DP] = 7.0f
                }
                KeyboardThemePreset.SOFT_NEUTRAL -> {
                    prefs[Keys.APPEARANCE] = AppearanceMode.LIGHT.name
                    prefs[Keys.GLASS_INTENSITY] = 0.44f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.42f
                    prefs[Keys.KEY_SURFACE_OPACITY] = 0.84f
                    prefs[Keys.BACKGROUND_OPACITY] = 0.68f
                    prefs[Keys.BG_VISIBILITY_LEVEL] = 0.45f
                    prefs[Keys.GLASS_TINT_STRENGTH] = 0.52f
                    prefs[Keys.GLASS_SHADOW] = 0.42f
                    prefs[Keys.CONTOUR_GLOW_ENABLED] = true
                    prefs[Keys.CONTOUR_GLOW_INTENSITY] = 0.36f
                    prefs[Keys.CORNER_RADIUS_DP] = 8.5f
                }
                KeyboardThemePreset.CUSTOM_GRADIENT -> {
                    prefs[Keys.GLASS_INTENSITY] = 0.84f
                    prefs[Keys.GLASS_TRANSPARENCY] = 0.68f
                    prefs[Keys.KEY_SURFACE_OPACITY] = 0.74f
                    prefs[Keys.BACKGROUND_OPACITY] = 0.56f
                    prefs[Keys.BG_VISIBILITY_LEVEL] = 0.58f
                    prefs[Keys.GLASS_TINT_STRENGTH] = 0.56f
                    prefs[Keys.GLASS_REFLECTION] = 0.80f
                    prefs[Keys.GLASS_HIGHLIGHT] = 0.80f
                    prefs[Keys.GLASS_SHADOW] = 0.56f
                    prefs[Keys.CONTOUR_GLOW_ENABLED] = true
                    prefs[Keys.CONTOUR_GLOW_INTENSITY] = 0.62f
                    prefs[Keys.CORNER_RADIUS_DP] = 8.5f
                }
            }
        }
    }

    suspend fun updateCustomGradientIndex(index: Int) {
        context.keyboardDataStore.edit {
            it[Keys.CUSTOM_GRADIENT_INDEX] = index.coerceIn(0, GradientPalette.entries.lastIndex)
            it[Keys.THEME_PRESET] = KeyboardThemePreset.CUSTOM_GRADIENT.name
        }
    }

    suspend fun saveCustomThemes(themes: List<CustomThemeRecord>, activeId: String?) {
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.SAVED_CUSTOM_THEMES] = encodeCustomThemes(themes)
            if (activeId != null) prefs[Keys.ACTIVE_CUSTOM_THEME_ID] = activeId
        }
    }

    suspend fun applyCustomTheme(theme: CustomThemeRecord) {
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_CUSTOM_THEME_ID] = theme.id
            prefs[Keys.THEME_PRESET] = theme.basePreset.name
            prefs[Keys.APPEARANCE] = theme.appearanceMode.name
            prefs[Keys.GLASS_STYLE] = theme.glassStyle.name
            prefs[Keys.GLASS_INTENSITY] = theme.glassIntensity.coerceIn(0f, 1f)
            prefs[Keys.GLASS_TRANSPARENCY] = theme.glassTransparency.coerceIn(0f, 1f)
            prefs[Keys.KEY_SURFACE_OPACITY] = theme.keySurfaceOpacity.coerceIn(0.40f, 1.0f)
            prefs[Keys.BACKGROUND_OPACITY] = theme.backgroundOpacity.coerceIn(0.25f, 1.0f)
            prefs[Keys.GLASS_BLUR] = theme.glassBlurIntensity.coerceIn(0f, 1f)
            prefs[Keys.GLASS_REFLECTION] = theme.glassReflectionIntensity.coerceIn(0f, 1f)
            prefs[Keys.GLASS_SHADOW] = theme.glassShadowDepth.coerceIn(0f, 1f)
            prefs[Keys.GLASS_HIGHLIGHT] = theme.glassHighlightIntensity.coerceIn(0f, 1f)
            prefs[Keys.CORNER_RADIUS_DP] = theme.cornerRadiusDp.coerceIn(4f, 14f)
            prefs[Keys.CUSTOM_GRADIENT_INDEX] = theme.customGradientIndex.coerceIn(0, GradientPalette.entries.lastIndex)
        }
    }

    suspend fun updateFloat(keyName: String, value: Float) {
        val v = value.coerceIn(0f, 1f)
        context.keyboardDataStore.edit { prefs ->
            when (keyName) {
                "glass_intensity" -> prefs[Keys.GLASS_INTENSITY] = v
                "glass_transparency" -> prefs[Keys.GLASS_TRANSPARENCY] = v
                "key_opacity" -> prefs[Keys.KEY_SURFACE_OPACITY] = value.coerceIn(0.40f, 1.0f)
                "bg_opacity" -> prefs[Keys.BACKGROUND_OPACITY] = value.coerceIn(0.25f, 1.0f)
                "bg_visibility" -> prefs[Keys.BG_VISIBILITY_LEVEL] = v
                "glass_tint" -> prefs[Keys.GLASS_TINT_STRENGTH] = v
                "glass_blur" -> prefs[Keys.GLASS_BLUR] = v
                "glass_reflection" -> prefs[Keys.GLASS_REFLECTION] = v
                "glass_shadow" -> prefs[Keys.GLASS_SHADOW] = v
                "glass_highlight" -> prefs[Keys.GLASS_HIGHLIGHT] = v
                "contour_glow_intensity" -> prefs[Keys.CONTOUR_GLOW_INTENSITY] = v
                "corner_radius" -> prefs[Keys.CORNER_RADIUS_DP] = value.coerceIn(4f, 14f)
                "anim_intensity" -> prefs[Keys.ANIM_INTENSITY] = v
                "sound_volume" -> prefs[Keys.SOUND_VOLUME] = value.coerceIn(0.1f, 1.0f)
                "haptic_strength" -> prefs[Keys.HAPTIC_STRENGTH] = value.coerceIn(0.1f, 1.0f)
                "height_scale" -> prefs[Keys.HEIGHT_SCALE] = value.coerceIn(0.85f, 1.25f)
                "key_size_scale" -> prefs[Keys.KEY_SIZE_SCALE] = value.coerceIn(0.88f, 1.15f)
                "key_spacing_dp" -> prefs[Keys.KEY_SPACING_DP] = value.coerceIn(3.0f, 9.0f)
                "emoji_size_scale" -> prefs[Keys.EMOJI_SIZE_SCALE] = value.coerceIn(0.85f, 1.25f)
                "emoji_spacing_dp" -> prefs[Keys.EMOJI_SPACING_DP] = value.coerceIn(2.0f, 10.0f)
            }
        }
    }

    suspend fun updatePerAppGlassOverride(packageName: String, opacity: Float?) {
        val pkg = packageName.trim().lowercase()
        if (pkg.isEmpty()) return
        context.keyboardDataStore.edit { prefs ->
            val current = decodeFloatMap(prefs[Keys.PER_APP_GLASS_PROFILES].orEmpty()).toMutableMap()
            if (opacity == null) {
                current.remove(pkg)
            } else {
                current[pkg] = opacity.coerceIn(0.25f, 1.0f)
            }
            val trimmed = if (current.size > 32) {
                current.entries.toList().takeLast(32).associate { it.key to it.value }
            } else current
            prefs[Keys.PER_APP_GLASS_PROFILES] = encodeFloatMap(trimmed)
        }
    }

    suspend fun updateEnabledLanguages(languages: List<KeyboardLanguage>) {
        val safeList = languages.distinct().ifEmpty { listOf(KeyboardLanguage.ENGLISH) }
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.ENABLED_LANGUAGES] = safeList.joinToString(",") { it.name }
            val currentActive = prefs[Keys.ACTIVE_LANGUAGE]
                ?.let { code -> KeyboardLanguage.entries.firstOrNull { it.name == code } }
            if (currentActive == null || currentActive !in safeList) {
                prefs[Keys.ACTIVE_LANGUAGE] = safeList.first().name
            }
        }
    }

    suspend fun updateActiveLanguage(language: KeyboardLanguage) {
        context.keyboardDataStore.edit { it[Keys.ACTIVE_LANGUAGE] = language.name }
    }

    suspend fun setBoolean(keyName: String, value: Boolean) {
        context.keyboardDataStore.edit { prefs ->
            when (keyName) {
                "sound" -> prefs[Keys.SOUND_ENABLED] = value
                "haptics" -> prefs[Keys.HAPTICS_ENABLED] = value
                "auto_correct" -> prefs[Keys.AUTO_CORRECTION] = value
                "auto_cap" -> prefs[Keys.AUTO_CAP] = value
                "caps_lock" -> prefs[Keys.CAPS_LOCK] = value
                "double_space" -> prefs[Keys.DOUBLE_SPACE_PERIOD] = value
                "smart_punctuation" -> prefs[Keys.SMART_PUNCTUATION] = value
                "swipe_typing" -> prefs[Keys.SWIPE_TYPING] = value
                "predictive" -> prefs[Keys.PREDICTIVE_TEXT] = value
                "inline_predictions" -> prefs[Keys.INLINE_PREDICTIONS] = value
                "personalized_learning" -> prefs[Keys.PERSONALIZED_LEARNING] = value
                "preview" -> prefs[Keys.CHAR_PREVIEW] = value
                "long_press_alts" -> prefs[Keys.LONG_PRESS_ALTS] = value
                "password_number_row" -> prefs[Keys.PASSWORD_NUMBER_ROW] = value
                "dedicated_number_row" -> prefs[Keys.DEDICATED_NUMBER_ROW] = value
                "backspace_swipe_delete" -> prefs[Keys.BACKSPACE_SWIPE_DELETE] = value
                "auto_pair_brackets" -> prefs[Keys.AUTO_PAIR_BRACKETS] = value
                "duplicate_word_detection" -> prefs[Keys.DUPLICATE_WORD_DETECTION] = value
                "reduce_transparency" -> prefs[Keys.REDUCE_TRANSPARENCY] = value
                "reduce_motion" -> {
                    prefs[Keys.REDUCE_MOTION] = value
                    prefs[Keys.ANIMATION_MODE] = if (value) AnimationMode.REDUCE_MOTION.name else AnimationMode.ANIMATION_BOOST.name
                }
                "high_contrast" -> prefs[Keys.HIGH_CONTRAST] = value
                "emoji_key" -> prefs[Keys.SHOW_EMOJI_KEY] = value
                "skin_tone" -> prefs[Keys.SHOW_SKIN_TONE_HINTS] = value
                "emoji_suggestions" -> prefs[Keys.EMOJI_SUGGESTIONS] = value
                "clipboard" -> prefs[Keys.CLIPBOARD_ENABLED] = value
                "voice" -> prefs[Keys.VOICE_TYPING] = value
                "toolbar" -> prefs[Keys.SHOW_TOOLBAR] = value
                "special_key_feedback" -> prefs[Keys.SPECIAL_KEY_FEEDBACK] = value
                "haptic_keypress" -> prefs[Keys.HAPTIC_KEYPRESS] = value
                "haptic_long_press" -> prefs[Keys.HAPTIC_LONG_PRESS] = value
                "haptic_spacebar" -> prefs[Keys.HAPTIC_SPACEBAR] = value
                "haptic_backspace" -> prefs[Keys.HAPTIC_BACKSPACE] = value
                "haptic_emoji" -> prefs[Keys.HAPTIC_EMOJI] = value
                "haptic_toolbar" -> prefs[Keys.HAPTIC_TOOLBAR] = value
                "three_type_emoji_bar" -> prefs[Keys.THREE_TYPE_EMOJI_BAR] = value
                "personal_emoji_learning" -> prefs[Keys.PERSONAL_EMOJI_LEARNING] = value
                "contour_glow" -> prefs[Keys.CONTOUR_GLOW_ENABLED] = value
                "living_flow" -> prefs[Keys.LIVING_FLOW_ENABLED] = value
                "dynamic_light_trail" -> prefs[Keys.DYNAMIC_LIGHT_TRAIL] = value
            }
        }
    }

    suspend fun updateAnimationMode(mode: AnimationMode) {
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.ANIMATION_MODE] = mode.name
            prefs[Keys.REDUCE_MOTION] = mode == AnimationMode.REDUCE_MOTION
            when (mode) {
                AnimationMode.ANIMATION_BOOST -> prefs[Keys.ANIM_INTENSITY] = 1.0f
                AnimationMode.BALANCED -> prefs[Keys.ANIM_INTENSITY] = 0.72f
                AnimationMode.LIGHTWEIGHT -> prefs[Keys.ANIM_INTENSITY] = 0.35f
                AnimationMode.REDUCE_MOTION -> prefs[Keys.ANIM_INTENSITY] = 0.0f
            }
        }
    }

    suspend fun updateHapticStrength(value: Float) = updateFloat("haptic_strength", value)
    suspend fun updateHeightScale(scale: Float) = updateFloat("height_scale", scale)

    suspend fun updateOneHandedMode(mode: OneHandedMode) {
        context.keyboardDataStore.edit { it[Keys.ONE_HANDED_MODE] = mode.name }
    }

    suspend fun updateTabletLayoutMode(mode: TabletLayoutMode) {
        context.keyboardDataStore.edit { it[Keys.TABLET_LAYOUT_MODE] = mode.name }
    }

    suspend fun updateClipboardMaxItems(maxItems: Int) {
        context.keyboardDataStore.edit { it[Keys.CLIPBOARD_MAX_ITEMS] = maxItems.coerceIn(5, 50) }
    }

    suspend fun updateClipboardRetentionHours(hours: Int) {
        val safe = ClipboardRetention.normalizeHours(hours)
        context.keyboardDataStore.edit { it[Keys.CLIPBOARD_RETENTION_HOURS] = safe }
    }

    suspend fun pushRecentEmoji(emoji: String) {
        context.keyboardDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_EMOJIS]
                ?.split("\u001F")
                ?.filter { it.isNotBlank() }
                ?: KeyboardSettings().recentEmojis
            val updated = (listOf(emoji) + current.filterNot { it == emoji }).take(36)
            prefs[Keys.RECENT_EMOJIS] = updated.joinToString("\u001F")

            val counts = decodeEmojiCounts(prefs[Keys.EMOJI_USAGE_COUNTS].orEmpty()).toMutableMap()
            counts[emoji] = (counts[emoji] ?: 0) + 1
            val trimmedCounts = counts.entries
                .sortedByDescending { it.value }
                .take(80)
                .associate { it.key to it.value }
            prefs[Keys.EMOJI_USAGE_COUNTS] = encodeEmojiCounts(trimmedCounts)
        }
    }

    suspend fun toggleFavoriteEmoji(emoji: String) {
        context.keyboardDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_EMOJIS]
                ?.split("\u001F")
                ?.filter { it.isNotBlank() }
                ?.toMutableList()
                ?: mutableListOf()
            if (emoji in current) {
                current.remove(emoji)
            } else {
                current.add(0, emoji)
            }
            prefs[Keys.FAVORITE_EMOJIS] = current.take(48).joinToString("\u001F")
        }
    }

    suspend fun clearRecentEmojis() {
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.RECENT_EMOJIS] = ""
            prefs[Keys.EMOJI_USAGE_COUNTS] = ""
            prefs[Keys.EMOJI_COMBO_COUNTS] = ""
            prefs[Keys.RECENT_EMOJI_SEARCHES] = ""
        }
    }

    suspend fun clearEmojiPersonalization(includeFavorites: Boolean = false) {
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.RECENT_EMOJIS] = ""
            prefs[Keys.EMOJI_USAGE_COUNTS] = ""
            prefs[Keys.EMOJI_COMBO_COUNTS] = ""
            prefs[Keys.RECENT_EMOJI_SEARCHES] = ""
            prefs[Keys.PREFERRED_SKIN_TONE] = ""
            prefs[Keys.EMOJI_IGNORED_COUNTS] = ""
            prefs[Keys.EMOJI_CONTEXT_PREFS] = ""
            prefs[Keys.EMOJI_STYLE_PREF] = EmojiStylePreference.AUTO.name
            if (includeFavorites) {
                prefs[Keys.FAVORITE_EMOJIS] = ""
            }
        }
    }

    suspend fun updateHapticProfile(profile: HapticProfile) {
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.HAPTIC_PROFILE] = profile.name
            prefs[Keys.HAPTIC_STRENGTH] = profile.presetStrength
        }
    }

    suspend fun updateEmojiStylePreference(style: EmojiStylePreference) {
        context.keyboardDataStore.edit { it[Keys.EMOJI_STYLE_PREF] = style.name }
    }

    suspend fun updateLastEmojiCategory(categoryId: String) {
        context.keyboardDataStore.edit { it[Keys.LAST_EMOJI_CATEGORY] = categoryId.take(24) }
    }

    suspend fun recordEmojiContextSelection(emoji: String, contextKey: String, ignoredEmojis: List<String> = emptyList()) {
        val cleanCtx = contextKey.trim().lowercase().take(28)
        context.keyboardDataStore.edit { prefs ->
            if (cleanCtx.isNotEmpty()) {
                val map = decodeStringMap(prefs[Keys.EMOJI_CONTEXT_PREFS].orEmpty()).toMutableMap()
                val existing = map[cleanCtx]
                    ?.split(",")
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
                val updated = (listOf(emoji) + existing.filterNot { it == emoji }).take(4)
                map[cleanCtx] = updated.joinToString(",")
                val trimmed = if (map.size > 64) {
                    map.entries.toList().takeLast(64).associate { it.key to it.value }
                } else map
                prefs[Keys.EMOJI_CONTEXT_PREFS] = encodeStringMap(trimmed)
            }
            if (ignoredEmojis.isNotEmpty()) {
                val ignored = decodeEmojiCounts(prefs[Keys.EMOJI_IGNORED_COUNTS].orEmpty()).toMutableMap()
                ignoredEmojis.take(6).forEach { cand ->
                    if (cand.isNotBlank() && cand != emoji) {
                        ignored[cand] = (ignored[cand] ?: 0) + 1
                    }
                }
                ignored.remove(emoji)
                val trimmedIgnored = ignored.entries
                    .sortedByDescending { it.value }
                    .take(80)
                    .associate { it.key to it.value }
                prefs[Keys.EMOJI_IGNORED_COUNTS] = encodeEmojiCounts(trimmedIgnored)
            }
        }
    }

    suspend fun updateEmojiDensityMode(mode: EmojiDensityMode) {
        context.keyboardDataStore.edit { it[Keys.EMOJI_DENSITY_MODE] = mode.name }
    }

    suspend fun setPreferredSkinTone(suffix: String) {
        context.keyboardDataStore.edit { it[Keys.PREFERRED_SKIN_TONE] = suffix }
    }

    suspend fun pushEmojiSearch(query: String) {
        val cleaned = query.trim().take(32)
        if (cleaned.length < 2) return
        context.keyboardDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_EMOJI_SEARCHES]
                ?.split("\u001F")
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            val updated = (listOf(cleaned) + current.filterNot { it.equals(cleaned, ignoreCase = true) }).take(8)
            prefs[Keys.RECENT_EMOJI_SEARCHES] = updated.joinToString("\u001F")
        }
    }

    suspend fun clearEmojiSearches() {
        context.keyboardDataStore.edit { it[Keys.RECENT_EMOJI_SEARCHES] = "" }
    }

    suspend fun recordEmojiCombo(combo: String) {
        val cleaned = combo.trim()
        if (cleaned.isEmpty()) return
        context.keyboardDataStore.edit { prefs ->
            val counts = decodeEmojiCounts(prefs[Keys.EMOJI_COMBO_COUNTS].orEmpty()).toMutableMap()
            counts[cleaned] = (counts[cleaned] ?: 0) + 1
            val trimmed = counts.entries
                .sortedByDescending { it.value }
                .take(24)
                .associate { it.key to it.value }
            prefs[Keys.EMOJI_COMBO_COUNTS] = encodeEmojiCounts(trimmed)
        }
    }

    suspend fun incrementStats(
        keystrokes: Long = 0L,
        words: Long = 0L,
        corrections: Long = 0L,
        snippets: Long = 0L
    ) {
        if (keystrokes == 0L && words == 0L && corrections == 0L && snippets == 0L) return
        context.keyboardDataStore.edit { prefs ->
            if (keystrokes > 0L) prefs[Keys.STATS_KEYSTROKES] = (prefs[Keys.STATS_KEYSTROKES] ?: 0L) + keystrokes
            if (words > 0L) prefs[Keys.STATS_WORDS] = (prefs[Keys.STATS_WORDS] ?: 0L) + words
            if (corrections > 0L) prefs[Keys.STATS_CORRECTIONS] = (prefs[Keys.STATS_CORRECTIONS] ?: 0L) + corrections
            if (snippets > 0L) prefs[Keys.STATS_SNIPPETS] = (prefs[Keys.STATS_SNIPPETS] ?: 0L) + snippets
        }
    }

    suspend fun resetStats() {
        context.keyboardDataStore.edit { prefs ->
            prefs[Keys.STATS_KEYSTROKES] = 0L
            prefs[Keys.STATS_WORDS] = 0L
            prefs[Keys.STATS_CORRECTIONS] = 0L
            prefs[Keys.STATS_SNIPPETS] = 0L
        }
    }

    suspend fun resetAll() {
        context.keyboardDataStore.edit { it.clear() }
    }

    companion object {
        private const val REC_SEP = "\u001E"
        private const val FIELD_SEP = "\u001F"

        fun encodeCustomThemes(list: List<CustomThemeRecord>): String =
            list.joinToString(REC_SEP) { t ->
                val safeName = t.name.replace(REC_SEP, " ").replace(FIELD_SEP, " ").trim().take(36)
                listOf(
                    t.id,
                    safeName,
                    t.basePreset.name,
                    t.appearanceMode.name,
                    t.glassStyle.name,
                    t.glassIntensity,
                    t.glassTransparency,
                    t.keySurfaceOpacity,
                    t.backgroundOpacity,
                    t.glassBlurIntensity,
                    t.glassReflectionIntensity,
                    t.glassShadowDepth,
                    t.glassHighlightIntensity,
                    t.cornerRadiusDp,
                    t.customGradientIndex
                ).joinToString(FIELD_SEP)
            }

        fun decodeCustomThemes(raw: String): List<CustomThemeRecord> {
            if (raw.isBlank()) return emptyList()
            return raw.split(REC_SEP).mapNotNull { entry ->
                val p = entry.split(FIELD_SEP)
                if (p.size < 15) return@mapNotNull null
                runCatching {
                    CustomThemeRecord(
                        id = p[0],
                        name = p[1].ifBlank { "Custom Theme" },
                        basePreset = KeyboardThemePreset.valueOf(p[2]),
                        appearanceMode = AppearanceMode.valueOf(p[3]),
                        glassStyle = GlassStyle.valueOf(p[4]),
                        glassIntensity = p[5].toFloat().coerceIn(0f, 1f),
                        glassTransparency = p[6].toFloat().coerceIn(0f, 1f),
                        keySurfaceOpacity = p[7].toFloat().coerceIn(0.40f, 1.0f),
                        backgroundOpacity = p[8].toFloat().coerceIn(0.25f, 1.0f),
                        glassBlurIntensity = p[9].toFloat().coerceIn(0f, 1f),
                        glassReflectionIntensity = p[10].toFloat().coerceIn(0f, 1f),
                        glassShadowDepth = p[11].toFloat().coerceIn(0f, 1f),
                        glassHighlightIntensity = p[12].toFloat().coerceIn(0f, 1f),
                        cornerRadiusDp = p[13].toFloat().coerceIn(4f, 14f),
                        customGradientIndex = p[14].toInt().coerceIn(0, GradientPalette.entries.lastIndex)
                    )
                }.getOrNull()
            }
        }

        private fun encodeEmojiCounts(map: Map<String, Int>): String =
            map.entries.joinToString(REC_SEP) { "${it.key}$FIELD_SEP${it.value}" }

        private fun decodeEmojiCounts(raw: String): Map<String, Int> {
            if (raw.isBlank()) return emptyMap()
            val out = LinkedHashMap<String, Int>()
            raw.split(REC_SEP).forEach { entry ->
                val parts = entry.split(FIELD_SEP)
                if (parts.size == 2 && parts[0].isNotBlank()) {
                    parts[1].toIntOrNull()?.takeIf { it > 0 }?.let { out[parts[0]] = it }
                }
            }
            return out
        }

        private fun encodeStringMap(map: Map<String, String>): String =
            map.entries.joinToString(REC_SEP) { "${it.key}$FIELD_SEP${it.value}" }

        private fun decodeStringMap(raw: String): Map<String, String> {
            if (raw.isBlank()) return emptyMap()
            val out = LinkedHashMap<String, String>()
            raw.split(REC_SEP).forEach { entry ->
                val parts = entry.split(FIELD_SEP)
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    out[parts[0]] = parts[1]
                }
            }
            return out
        }

        private fun encodeFloatMap(map: Map<String, Float>): String =
            map.entries.joinToString(REC_SEP) { "${it.key}$FIELD_SEP${it.value}" }

        private fun decodeFloatMap(raw: String): Map<String, Float> {
            if (raw.isBlank()) return emptyMap()
            val out = LinkedHashMap<String, Float>()
            raw.split(REC_SEP).forEach { entry ->
                val parts = entry.split(FIELD_SEP)
                if (parts.size == 2 && parts[0].isNotBlank()) {
                    parts[1].toFloatOrNull()?.let { out[parts[0]] = it.coerceIn(0.25f, 1.0f) }
                }
            }
            return out
        }
    }
}
