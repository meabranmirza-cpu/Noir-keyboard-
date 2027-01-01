package com.example.data

enum class AppearanceMode(val label: String) {
    AUTOMATIC("Automatic"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class GlassStyle(val label: String, val description: String) {
    LIQUID_GLASS("Liquid Glass", "Translucent layered glass with specular highlights & depth"),
    SUBTLE_GLASS("Subtle Glass", "Lighter translucency and softer reflections"),
    CLASSIC("Classic", "Solid iOS-style surfaces for maximum contrast & speed")
}

enum class KeyboardThemePreset(
    val label: String,
    val subtitle: String,
    val forcesDark: Boolean?,
    val recommendedGlass: GlassStyle
) {
    LIQUID_GLASS("Liquid Glass", "Adaptive layered iOS translucency", null, GlassStyle.LIQUID_GLASS),
    CLASSIC_LIGHT("Classic Light", "Crisp solid daylight iPhone keys", false, GlassStyle.CLASSIC),
    CLASSIC_DARK("Classic Dark", "Balanced low-glare graphite keys", true, GlassStyle.CLASSIC),
    CRYSTAL_GLASS("Crystal Glass", "Bright crisp rim-lit refractive glass", null, GlassStyle.LIQUID_GLASS),
    FROSTED_GLASS("Frosted Glass", "Diffused velvety translucent matte", null, GlassStyle.SUBTLE_GLASS),
    SOFT_TRANSLUCENT("Soft Translucent", "Airy tinted glass with gentle depth", null, GlassStyle.SUBTLE_GLASS),
    MINIMAL_MONOCHROME("Minimal Mono", "Pure high-precision monochrome", null, GlassStyle.CLASSIC),
    DEEP_AMOLED("Deep AMOLED", "True OLED black with crisp outlines", true, GlassStyle.CLASSIC),
    SOFT_NEUTRAL("Soft Neutral", "Warm stone and sand daylight tone", false, GlassStyle.SUBTLE_GLASS),
    CUSTOM_GRADIENT("Custom Gradient", "Curated multi-stop atmospheric wash", null, GlassStyle.LIQUID_GLASS)
}

enum class GradientPalette(
    val label: String,
    val lightStops: List<Long>,
    val darkStops: List<Long>,
    val accentHex: Long
) {
    AURORA("Aurora", listOf(0xFFE3ECFA, 0xFFD9E3F5, 0xFFCFD8EE), listOf(0xFF1A2540, 0xFF161D33, 0xFF111626), 0xFF0A84FF),
    OCEAN("Ocean", listOf(0xFFDDF1F4, 0xFFCFE8ED, 0xFFC2DDE6), listOf(0xFF112A32, 0xFF0E2128, 0xFF0B181E), 0xFF00A8B5),
    ROSE_DUSK("Rose Dusk", listOf(0xFFF6E6EC, 0xFFEDD9E2, 0xFFE3CBD7), listOf(0xFF331D29, 0xFF281620, 0xFF1E1019), 0xFFFF375F),
    INDIGO("Indigo", listOf(0xFFE6E4F8, 0xFFDAD7F2, 0xFFCCC9E8), listOf(0xFF211E3D, 0xFF191730, 0xFF131124), 0xFF5E5CE6),
    SAGE("Sage", listOf(0xFFE3F0E8, 0xFFD6E6DD, 0xFFC9DCD2), listOf(0xFF182A22, 0xFF13221C, 0xFF0E1914), 0xFF30B350),
    GRAPHITE("Graphite", listOf(0xFFE6E8EC, 0xFFD9DCE2, 0xFFCFD2D9), listOf(0xFF27292E, 0xFF1D1F24, 0xFF15161A), 0xFF8E8E93)
}

data class CustomThemeRecord(
    val id: String,
    val name: String,
    val basePreset: KeyboardThemePreset,
    val appearanceMode: AppearanceMode,
    val glassStyle: GlassStyle,
    val glassIntensity: Float,
    val glassTransparency: Float,
    val keySurfaceOpacity: Float,
    val backgroundOpacity: Float,
    val glassBlurIntensity: Float,
    val glassReflectionIntensity: Float,
    val glassShadowDepth: Float,
    val glassHighlightIntensity: Float,
    val cornerRadiusDp: Float,
    val customGradientIndex: Int
)

enum class TabletLayoutMode(val label: String) {
    STANDARD("Docked"),
    FLOATING("Floating"),
    SPLIT("Split")
}

enum class KeyboardLanguage(val code: String, val displayName: String, val nativeName: String, val spaceLabel: String) {
    ENGLISH("en_US", "English", "English (US)", "space"),
    BANGLA("bn_BD", "Bangla", "বাংলা", "স্পেস")
}

enum class OneHandedMode(val label: String) {
    OFF("Off"),
    LEFT("Left"),
    RIGHT("Right")
}

enum class KeyboardLayoutMode {
    ALPHA,
    NUMBERS,
    SYMBOLS,
    EMOJI,
    CLIPBOARD,
    TEXT_EDIT,
    QUICK_SETTINGS,
    NUMBER_PAD
}

enum class ShiftState {
    OFF,
    SHIFTED,
    CAPS_LOCK
}

enum class BanglaLayer {
    PRIMARY,
    SHIFTED
}

enum class InputFieldType {
    TEXT,
    PASSWORD,
    VISIBLE_PASSWORD,
    PIN,
    EMAIL,
    URL,
    NUMBER,
    PHONE,
    DECIMAL,
    DATE_TIME,
    POSTAL_CODE,
    SEARCH,
    WEB_SEARCH,
    USERNAME,
    PERSON_NAME,
    MULTI_LINE
}

enum class WritingContextKey(val label: String) {
    GENERAL("General"),
    CHAT("Chat"),
    EMAIL("Email"),
    SEARCH("Search"),
    NOTE("Notes")
}

enum class ReturnAction(val label: String, val isPrimaryBlue: Boolean) {
    RETURN("return", false),
    GO("go", true),
    SEARCH("search", true),
    SEND("send", true),
    NEXT("next", true),
    DONE("done", true),
    DIAL("dial", true),
    NEW_LINE("return", false)
}

enum class AnimationMode(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    ANIMATION_BOOST("Visual Mode", "Visual", "Richer Liquid Glass reflections, fluid spring choreography, and enhanced transitions"),
    BALANCED("Balanced Mode", "Balanced", "Smooth polished animations and glass depth tuned for everyday responsiveness"),
    LIGHTWEIGHT("Performance Mode", "Perf", "Maximum typing responsiveness with lightweight transitions and lower GPU overhead"),
    REDUCE_MOTION("Reduce Motion", "Off", "Disable nonessential animations for accessibility")
}

enum class EmojiDensityMode(val label: String) {
    COMFORTABLE("Comfortable"),
    COMPACT("Compact")
}

enum class HapticProfile(val label: String, val presetStrength: Float) {
    LIGHT("Light", 0.30f),
    MEDIUM("Medium", 0.55f),
    STRONG("Strong", 0.85f)
}

enum class EmojiStylePreference(val label: String) {
    AUTO("Auto"),
    MINIMAL("Minimal"),
    CUTE("Cute"),
    FUNNY("Funny"),
    ROMANTIC("Romantic"),
    AESTHETIC("Aesthetic"),
    DRAMATIC("Dramatic"),
    FORMAL("Formal")
}

data class KeyboardSettings(
    // Appearance & Liquid Glass
    val appearanceMode: AppearanceMode = AppearanceMode.AUTOMATIC,
    val activeThemePreset: KeyboardThemePreset = KeyboardThemePreset.LIQUID_GLASS,
    val activeCustomThemeId: String? = null,
    val savedCustomThemes: List<CustomThemeRecord> = emptyList(),
    val customGradientIndex: Int = 0,
    val glassStyle: GlassStyle = GlassStyle.LIQUID_GLASS,
    val glassIntensity: Float = 0.76f,
    val glassTransparency: Float = 0.64f,
    val keySurfaceOpacity: Float = 0.78f,
    val backgroundOpacity: Float = 0.54f,
    val backgroundVisibilityLevel: Float = 0.64f,
    val glassTintStrength: Float = 0.36f,
    val glassBlurIntensity: Float = 0.58f,
    val glassReflectionIntensity: Float = 0.72f,
    val glassShadowDepth: Float = 0.56f,
    val glassHighlightIntensity: Float = 0.76f,
    val contourGlowEnabled: Boolean = true,
    val contourGlowIntensity: Float = 0.54f,
    val livingFlowEnabled: Boolean = true,
    val dynamicLightTrailEnabled: Boolean = false,
    val perAppGlassProfiles: Map<String, Float> = emptyMap(),
    val cornerRadiusDp: Float = 7.5f,
    val animationIntensity: Float = 0.95f,
    val animationMode: AnimationMode = AnimationMode.ANIMATION_BOOST,
    // Accessibility
    val reduceTransparency: Boolean = false,
    val reduceMotion: Boolean = false,
    val highContrast: Boolean = false,
    // Languages
    val enabledLanguages: List<KeyboardLanguage> = listOf(KeyboardLanguage.ENGLISH, KeyboardLanguage.BANGLA),
    val activeLanguage: KeyboardLanguage = KeyboardLanguage.ENGLISH,
    // Feedback & Per-Category Haptics
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.45f,
    val hapticsEnabled: Boolean = true,
    val hapticStrength: Float = 0.5f,
    val hapticProfile: HapticProfile = HapticProfile.MEDIUM,
    val specialKeyFeedback: Boolean = true,
    val hapticKeypress: Boolean = true,
    val hapticLongPress: Boolean = true,
    val hapticSpacebar: Boolean = true,
    val hapticBackspace: Boolean = true,
    val hapticEmoji: Boolean = true,
    val hapticToolbar: Boolean = true,
    // Typing & Smart Features
    val autoCorrectionEnabled: Boolean = true,
    val autoCapitalizationEnabled: Boolean = true,
    val capsLockEnabled: Boolean = true,
    val doubleSpacePeriodEnabled: Boolean = true,
    val smartPunctuationEnabled: Boolean = true,
    val swipeTypingEnabled: Boolean = true,
    val predictiveTextEnabled: Boolean = true,
    val inlinePredictionsEnabled: Boolean = true,
    val personalizedLearningEnabled: Boolean = true,
    val characterPreviewEnabled: Boolean = true,
    val longPressAlternatesEnabled: Boolean = true,
    val passwordNumberRowEnabled: Boolean = true,
    val dedicatedNumberRowEnabled: Boolean = false,
    val backspaceSwipeDeleteEnabled: Boolean = true,
    val autoPairBracketsEnabled: Boolean = false,
    val duplicateWordDetectionEnabled: Boolean = true,
    // Privacy-safe local typing statistics (never recorded in password/sensitive fields)
    val statsKeystrokes: Long = 0L,
    val statsWordsTyped: Long = 0L,
    val statsCorrectionsApplied: Long = 0L,
    val statsSnippetsExpanded: Long = 0L,
    // Layout & Geometry
    val keyboardHeightScale: Float = 1.0f, // 0.85f .. 1.25f
    val keySizeScale: Float = 1.0f, // 0.88f .. 1.15f
    val keySpacingDp: Float = 5.5f, // 3.0f .. 9.0f
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val tabletLayoutMode: TabletLayoutMode = TabletLayoutMode.STANDARD,
    // Emoji, Clipboard & Voice
    val showEmojiKey: Boolean = true,
    val showSkinToneHints: Boolean = true,
    val emojiSuggestionsEnabled: Boolean = true,
    val threeTypeEmojiBarEnabled: Boolean = true,
    val personalEmojiLearningEnabled: Boolean = true,
    val emojiStylePreference: EmojiStylePreference = EmojiStylePreference.AUTO,
    val emojiSizeScale: Float = 1.0f, // 0.85f .. 1.25f
    val emojiDensityMode: EmojiDensityMode = EmojiDensityMode.COMFORTABLE,
    val emojiSpacingDp: Float = 4.0f, // 2.0f .. 10.0f
    val preferredSkinToneSuffix: String = "",
    val lastEmojiCategory: String = "smileys",
    val recentEmojiSearches: List<String> = emptyList(),
    val emojiComboCounts: Map<String, Int> = emptyMap(),
    val emojiIgnoredCounts: Map<String, Int> = emptyMap(),
    val emojiContextPrefs: Map<String, String> = emptyMap(),
    val clipboardHistoryEnabled: Boolean = true,
    val clipboardMaxItems: Int = 20,
    val clipboardRetentionHours: Int = 3,
    val voiceTypingEnabled: Boolean = true,
    val showToolbar: Boolean = true,
    val recentEmojis: List<String> = listOf("😀", "😂", "❤️", "👍", "🙏", "🎉", "🔥", "✨", "😊", "🥰", "👏", "🤝"),
    val favoriteEmojis: List<String> = emptyList(),
    val emojiUsageCounts: Map<String, Int> = emptyMap()
) {
    fun frequentEmojis(limit: Int = 24): List<String> =
        emojiUsageCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(limit)

    fun frequentCombos(limit: Int = 12): List<String> =
        emojiComboCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(limit)
}

data class EditorContext(
    val fieldType: InputFieldType = InputFieldType.TEXT,
    val returnAction: ReturnAction = ReturnAction.RETURN,
    val isPasswordOrSensitive: Boolean = false,
    val allowSuggestions: Boolean = true,
    val allowAutoCapitalize: Boolean = true,
    val autoCapitalizeWords: Boolean = false,
    val allowAutoCorrect: Boolean = true,
    val allowPersonalizedLearning: Boolean = true,
    val writingContext: WritingContextKey = WritingContextKey.GENERAL
)

object ClipboardRetention {
    val allowedHours: List<Int> = listOf(1, 2, 3, 6, 12, 24)
    const val DEFAULT_HOURS: Int = 3
    const val EXPIRING_SOON_THRESHOLD_MS: Long = 30L * 60L * 1000L

    fun normalizeHours(hours: Int): Int {
        return if (hours in allowedHours) hours else DEFAULT_HOURS
    }

    fun expiresAtFor(capturedAtMs: Long, retentionHours: Int): Long {
        return capturedAtMs + normalizeHours(retentionHours) * 3_600_000L
    }

    fun remainingMillis(item: ClipboardItemEntity, now: Long): Long {
        if (item.isPinned || item.expiresAtMillis <= 0L) return Long.MAX_VALUE
        val raw = item.expiresAtMillis - now
        return raw.coerceAtLeast(0L)
    }

    fun isExpired(item: ClipboardItemEntity, now: Long): Boolean {
        if (item.isPinned || item.expiresAtMillis <= 0L) return false
        return now >= item.expiresAtMillis
    }

    fun isExpiringSoon(item: ClipboardItemEntity, now: Long): Boolean {
        if (item.isPinned || item.expiresAtMillis <= 0L) return false
        val rem = item.expiresAtMillis - now
        return rem in 1L..EXPIRING_SOON_THRESHOLD_MS
    }

    fun formatRemaining(item: ClipboardItemEntity, now: Long): String {
        if (item.isPinned || item.expiresAtMillis <= 0L) return "Permanent"
        val rem = (item.expiresAtMillis - now).coerceAtLeast(0L)
        if (rem == 0L) return "Expired"
        val totalMinutes = (rem + 59_999L) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m left"
            hours > 0L -> "${hours}h left"
            else -> "${minutes.coerceAtLeast(1L)}m left"
        }
    }
}
