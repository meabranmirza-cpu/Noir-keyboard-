package com.example.app.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.app.components.IosGlassDialog
import com.example.app.components.IosGroupedCard
import com.example.app.components.IosNavigationRow
import com.example.app.components.IosRowDivider
import com.example.app.components.IosSearchField
import com.example.app.components.IosSectionFooter
import com.example.app.components.IosSectionHeader
import com.example.app.components.IosSegmentedPicker
import com.example.app.components.IosSliderRow
import com.example.app.components.IosToggleRow
import com.example.app.components.noirAmbientBackdrop
import com.example.data.AnimationMode
import com.example.data.EmojiStylePreference
import com.example.data.HapticProfile
import com.example.data.KeyboardSettings
import com.example.data.TabletLayoutMode
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: KeyboardSettings,
    personalWordCount: Int,
    replacementCount: Int,
    clipboardCount: Int,
    onSetToggle: (String, Boolean) -> Unit,
    onSetAnimationMode: (AnimationMode) -> Unit = {},
    onSetFloat: (String, Float) -> Unit,
    onSetHapticStrength: (Float) -> Unit,
    onSetHapticProfile: (HapticProfile) -> Unit = {},
    onSetHeightScale: (Float) -> Unit,
    onSetTabletLayout: (TabletLayoutMode) -> Unit,
    onClearRecentEmojis: () -> Unit,
    onClearEmojiPersonalization: (Boolean) -> Unit = { onClearRecentEmojis() },
    onSetEmojiDensityMode: (com.example.data.EmojiDensityMode) -> Unit = {},
    onSetEmojiStylePreference: (EmojiStylePreference) -> Unit = {},
    onResetDictionary: () -> Unit,
    onNavigateLiquidGlass: () -> Unit,
    onNavigateAppearance: () -> Unit,
    onNavigateLanguages: () -> Unit,
    onNavigateDictionary: () -> Unit,
    onNavigateReplacements: () -> Unit,
    onNavigateClipboard: () -> Unit,
    onNavigatePrivacy: () -> Unit,
    onResetPreferences: () -> Unit,
    onResetTypingStats: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showResetDialog by remember { mutableStateOf(false) }
    var showResetDictDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val q = searchQuery.trim().lowercase()
    fun matches(vararg terms: String): Boolean = q.isEmpty() || terms.any { it.contains(q, ignoreCase = true) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        onSetToggle("voice", granted)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .noirAmbientBackdrop()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp)
            )
            IosSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search settings…",
                tag = "settings_search_input",
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        // A. General
        if (matches("general", "language", "bangla", "english", "theme", "liquid", "glass", "appearance", "layout", "height", "size", "one-handed", "tablet", "floating", "split")) {
        item {
            IosSectionHeader("General")
            IosGroupedCard {
                IosNavigationRow(
                    title = "Languages",
                    value = "${settings.enabledLanguages.size}",
                    icon = Icons.Rounded.Language,
                    iconBg = Color(0xFF34C759),
                    tag = "nav_languages",
                    onClick = onNavigateLanguages
                )
                IosRowDivider()
                IosNavigationRow(
                    title = "Themes & Liquid Glass",
                    value = settings.activeThemePreset.label,
                    icon = Icons.Rounded.AutoAwesome,
                    iconBg = Color(0xFF5AC8FA),
                    tag = "nav_liquid_glass",
                    onClick = onNavigateLiquidGlass
                )
                IosRowDivider()
                IosNavigationRow(
                    title = "Appearance & Layout",
                    value = settings.appearanceMode.label,
                    icon = Icons.Rounded.Palette,
                    iconBg = Color(0xFF007AFF),
                    tag = "nav_appearance",
                    onClick = onNavigateAppearance
                )
                IosRowDivider()
                IosSliderRow(
                    title = "Keyboard Height",
                    valueLabel = "${(settings.keyboardHeightScale * 100).roundToInt()}%",
                    value = settings.keyboardHeightScale,
                    valueRange = 0.85f..1.25f,
                    onValueChange = onSetHeightScale
                )
                IosRowDivider()
                IosSliderRow(
                    title = "Key Size",
                    valueLabel = "${(settings.keySizeScale * 100).roundToInt()}%",
                    value = settings.keySizeScale,
                    valueRange = 0.88f..1.15f,
                    onValueChange = { onSetFloat("key_size_scale", it) }
                )
                IosRowDivider()
                IosSliderRow(
                    title = "Key Spacing",
                    valueLabel = "${settings.keySpacingDp.roundToInt()} dp",
                    value = settings.keySpacingDp,
                    valueRange = 3.0f..9.0f,
                    onValueChange = { onSetFloat("key_spacing_dp", it) }
                )
                IosRowDivider()
                IosNavigationRow(
                    title = "One-Handed Mode",
                    value = settings.oneHandedMode.label,
                    icon = Icons.Rounded.Smartphone,
                    iconBg = Color(0xFF30B0C7),
                    onClick = onNavigateAppearance
                )
                IosRowDivider()
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Tablet Layout",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val tModes = TabletLayoutMode.entries
                    IosSegmentedPicker(
                        options = tModes.map { it.label },
                        selectedIndex = tModes.indexOf(settings.tabletLayoutMode).coerceAtLeast(0),
                        onSelected = { onSetTabletLayout(tModes[it]) }
                    )
                }
            }
            IosSectionFooter("Floating (draggable & pinch-to-resize) and Split layouts activate automatically on tablet-width screens.")
        }
        }

        // B. Typing
        if (matches("typing", "swipe", "quickpath", "auto", "correct", "predictive", "suggestion", "inline", "capital", "caps", "double", "period", "punctuation", "long-press", "password", "number", "row", "backspace", "delete", "pair", "bracket", "duplicate")) {
        item {
            IosSectionHeader("Typing")
            IosGroupedCard {
                IosToggleRow(
                    title = "QuickPath Swipe Typing",
                    subtitle = "Slide continuously across English keys to type words",
                    checked = settings.swipeTypingEnabled,
                    icon = Icons.Rounded.Gesture,
                    iconBg = Color(0xFF0A84FF),
                    tag = "toggle_swipe",
                    onCheckedChange = { onSetToggle("swipe_typing", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Auto-Correction",
                    subtitle = "Fix common English typos on space",
                    checked = settings.autoCorrectionEnabled,
                    icon = Icons.Rounded.AutoFixHigh,
                    iconBg = Color(0xFF007AFF),
                    tag = "toggle_autocorrect",
                    onCheckedChange = { onSetToggle("auto_correct", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Predictive Text",
                    subtitle = "3-word suggestion bar above keys",
                    checked = settings.predictiveTextEnabled,
                    icon = Icons.Rounded.Spellcheck,
                    iconBg = Color(0xFF30D158),
                    tag = "toggle_predictive",
                    onCheckedChange = { onSetToggle("predictive", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Inline Predictions",
                    subtitle = "Highlight top completion match as you type",
                    checked = settings.inlinePredictionsEnabled,
                    onCheckedChange = { onSetToggle("inline_predictions", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Auto-Capitalization",
                    checked = settings.autoCapitalizationEnabled,
                    icon = Icons.Rounded.TextFields,
                    iconBg = Color(0xFF5856D6),
                    onCheckedChange = { onSetToggle("auto_cap", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Enable Caps Lock",
                    subtitle = "Double-tap Shift to lock uppercase",
                    checked = settings.capsLockEnabled,
                    onCheckedChange = { onSetToggle("caps_lock", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "“.” Shortcut",
                    subtitle = "Double-tap spacebar for period or dari",
                    checked = settings.doubleSpacePeriodEnabled,
                    onCheckedChange = { onSetToggle("double_space", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Smart Punctuation",
                    subtitle = "Curly quotes, em-dash (--), and spacing cleanup",
                    checked = settings.smartPunctuationEnabled,
                    onCheckedChange = { onSetToggle("smart_punctuation", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Long-Press Alternates",
                    subtitle = "Accented letters, symbols, and conjuncts",
                    checked = settings.longPressAlternatesEnabled,
                    onCheckedChange = { onSetToggle("long_press_alts", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Password Number Row",
                    subtitle = "Show 0–9 row and @ key inside password fields",
                    checked = settings.passwordNumberRowEnabled,
                    tag = "toggle_password_number_row",
                    onCheckedChange = { onSetToggle("password_number_row", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Dedicated Number Row",
                    subtitle = "Always show 0–9 row above letters in English & Bangla",
                    checked = settings.dedicatedNumberRowEnabled,
                    tag = "toggle_dedicated_number_row",
                    onCheckedChange = { onSetToggle("dedicated_number_row", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Backspace Swipe-to-Delete",
                    subtitle = "Swipe left across Delete to remove a whole word",
                    checked = settings.backspaceSwipeDeleteEnabled,
                    tag = "toggle_backspace_swipe_delete",
                    onCheckedChange = { onSetToggle("backspace_swipe_delete", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Auto-Pair Brackets & Quotes",
                    subtitle = "Insert matching closing pair in non-sensitive fields",
                    checked = settings.autoPairBracketsEnabled,
                    tag = "toggle_auto_pair_brackets",
                    onCheckedChange = { onSetToggle("auto_pair_brackets", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Duplicate Word Alerts",
                    subtitle = "Show one-tap cleanup chip for repeated adjacent words",
                    checked = settings.duplicateWordDetectionEnabled,
                    tag = "toggle_duplicate_word_detection",
                    onCheckedChange = { onSetToggle("duplicate_word_detection", it) }
                )
            }
        }
        }

        // C. Feedback & Motion
        if (matches("feedback", "motion", "sound", "volume", "haptic", "vibrat", "profile", "light", "medium", "strong", "special", "preview", "toolbar", "animation", "visual", "balanced", "performance", "reduce", "intensity")) {
        item {
            IosSectionHeader("Feedback & Motion")
            IosGroupedCard {
                IosToggleRow(
                    title = "Keypress Sound",
                    checked = settings.soundEnabled,
                    icon = Icons.Rounded.GraphicEq,
                    iconBg = Color(0xFFFF2D55),
                    tag = "toggle_sound",
                    onCheckedChange = { onSetToggle("sound", it) }
                )
                if (settings.soundEnabled) {
                    IosRowDivider()
                    IosSliderRow(
                        title = "Sound Volume",
                        valueLabel = "${(settings.soundVolume * 100).roundToInt()}%",
                        value = settings.soundVolume,
                        valueRange = 0.1f..1.0f,
                        onValueChange = { onSetFloat("sound_volume", it) }
                    )
                }
                IosRowDivider()
                IosToggleRow(
                    title = "Haptic Feedback",
                    checked = settings.hapticsEnabled,
                    icon = Icons.Rounded.Vibration,
                    iconBg = Color(0xFFFF9500),
                    tag = "toggle_haptics",
                    onCheckedChange = { onSetToggle("haptics", it) }
                )
                if (settings.hapticsEnabled) {
                    IosRowDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Haptic Profile",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val hProfiles = HapticProfile.entries
                        IosSegmentedPicker(
                            options = hProfiles.map { it.label },
                            selectedIndex = hProfiles.indexOf(settings.hapticProfile).coerceAtLeast(0),
                            onSelected = { onSetHapticProfile(hProfiles[it]) }
                        )
                    }
                    IosRowDivider()
                    IosSliderRow(
                        title = "Haptic Strength",
                        valueLabel = "${(settings.hapticStrength * 100).roundToInt()}%",
                        value = settings.hapticStrength,
                        valueRange = 0.1f..1.0f,
                        onValueChange = onSetHapticStrength
                    )
                    IosRowDivider()
                    IosToggleRow(
                        title = "Keypress Haptics",
                        checked = settings.hapticKeypress,
                        onCheckedChange = { onSetToggle("haptic_keypress", it) }
                    )
                    IosRowDivider()
                    IosToggleRow(
                        title = "Long-Press Haptics",
                        checked = settings.hapticLongPress,
                        onCheckedChange = { onSetToggle("haptic_long_press", it) }
                    )
                    IosRowDivider()
                    IosToggleRow(
                        title = "Spacebar & Trackpad Haptics",
                        checked = settings.hapticSpacebar,
                        onCheckedChange = { onSetToggle("haptic_spacebar", it) }
                    )
                    IosRowDivider()
                    IosToggleRow(
                        title = "Backspace Haptics",
                        checked = settings.hapticBackspace,
                        onCheckedChange = { onSetToggle("haptic_backspace", it) }
                    )
                    IosRowDivider()
                    IosToggleRow(
                        title = "Emoji Selection Haptics",
                        checked = settings.hapticEmoji,
                        onCheckedChange = { onSetToggle("haptic_emoji", it) }
                    )
                    IosRowDivider()
                    IosToggleRow(
                        title = "Toolbar Action Haptics",
                        checked = settings.hapticToolbar,
                        onCheckedChange = { onSetToggle("haptic_toolbar", it) }
                    )
                }
                IosRowDivider()
                IosToggleRow(
                    title = "Special-Key Feedback",
                    subtitle = "Distinct tactile feel for Shift, Delete, Return & Space",
                    checked = settings.specialKeyFeedback,
                    onCheckedChange = { onSetToggle("special_key_feedback", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Character Preview",
                    subtitle = "Pop up pressed letter above keycap",
                    checked = settings.characterPreviewEnabled,
                    icon = Icons.Rounded.Visibility,
                    iconBg = Color(0xFF64D2FF),
                    onCheckedChange = { onSetToggle("preview", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Suggestion Toolbar",
                    checked = settings.showToolbar,
                    onCheckedChange = { onSetToggle("toolbar", it) }
                )
                IosRowDivider()
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Animation Mode",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val animModes = AnimationMode.entries
                    IosSegmentedPicker(
                        options = animModes.map { it.shortLabel },
                        selectedIndex = animModes.indexOf(settings.animationMode).coerceAtLeast(0),
                        onSelected = { onSetAnimationMode(animModes[it]) }
                    )
                    Text(
                        text = settings.animationMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IosRowDivider()
                IosSliderRow(
                    title = "Animation Intensity",
                    valueLabel = "${(settings.animationIntensity * 100).roundToInt()}%",
                    value = settings.animationIntensity,
                    valueRange = 0f..1f,
                    onValueChange = { onSetFloat("anim_intensity", it) }
                )
            }
        }
        }

        // D. Emoji, Clipboard & Dictation
        if (matches("emoji", "skin", "recent", "grid", "density", "spacing", "size", "compact", "comfortable", "combo", "three-type", "style", "learning", "personal", "intelligent", "clipboard", "paste", "history", "retention", "expire", "voice", "dictation", "mic", "speech", "translate")) {
        item {
            IosSectionHeader("Emoji, Clipboard & Dictation")
            IosGroupedCard {
                IosToggleRow(
                    title = "Emoji Key & Button",
                    checked = settings.showEmojiKey,
                    icon = Icons.Rounded.EmojiEmotions,
                    iconBg = Color(0xFFFFCC00),
                    onCheckedChange = { onSetToggle("emoji_key", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Emoji Suggestions",
                    checked = settings.emojiSuggestionsEnabled,
                    onCheckedChange = { onSetToggle("emoji_suggestions", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Three-Type Emoji Bar",
                    subtitle = "Show Text Match, Feeling & Aesthetic groups in parallel",
                    checked = settings.threeTypeEmojiBarEnabled,
                    tag = "toggle_three_type_emoji_bar",
                    onCheckedChange = { onSetToggle("three_type_emoji_bar", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Personal Emoji Learning",
                    subtitle = "Adapt ranking locally from usage (off in password fields)",
                    checked = settings.personalEmojiLearningEnabled,
                    tag = "toggle_personal_emoji_learning",
                    onCheckedChange = { onSetToggle("personal_emoji_learning", it) }
                )
                IosRowDivider()
                Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Emoji Style Preference",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(EmojiStylePreference.entries) { stylePref ->
                            FilterChip(
                                selected = settings.emojiStylePreference == stylePref,
                                onClick = { onSetEmojiStylePreference(stylePref) },
                                label = { Text(stylePref.label) },
                                modifier = Modifier.testTag("emoji_style_${stylePref.name.lowercase()}")
                            )
                        }
                    }
                }
                IosRowDivider()
                IosToggleRow(
                    title = "Skin-Tone Variations",
                    subtitle = "Remembers your preferred tone for people emojis",
                    checked = settings.showSkinToneHints,
                    onCheckedChange = { onSetToggle("skin_tone", it) }
                )
                IosRowDivider()
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Emoji Grid Density",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val densities = com.example.data.EmojiDensityMode.entries
                    IosSegmentedPicker(
                        options = densities.map { it.label },
                        selectedIndex = densities.indexOf(settings.emojiDensityMode).coerceAtLeast(0),
                        onSelected = { onSetEmojiDensityMode(densities[it]) }
                    )
                }
                IosRowDivider()
                IosSliderRow(
                    title = "Emoji Size",
                    valueLabel = "${(settings.emojiSizeScale * 100).roundToInt()}%",
                    value = settings.emojiSizeScale,
                    valueRange = 0.85f..1.25f,
                    onValueChange = { onSetFloat("emoji_size_scale", it) }
                )
                IosRowDivider()
                IosSliderRow(
                    title = "Emoji Spacing",
                    valueLabel = "${settings.emojiSpacingDp.roundToInt()} dp",
                    value = settings.emojiSpacingDp,
                    valueRange = 2.0f..10.0f,
                    onValueChange = { onSetFloat("emoji_spacing_dp", it) }
                )
                IosRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClearRecentEmojis() }
                        .testTag("clear_recent_emojis_button")
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Text(
                        text = "Clear Emoji History & Searches",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IosRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClearEmojiPersonalization(true) }
                        .testTag("clear_emoji_personalization_button")
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Text(
                        text = "Reset All Emoji Personalization",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                IosRowDivider()
                IosNavigationRow(
                    title = "Clipboard History",
                    value = if (settings.clipboardHistoryEnabled) "$clipboardCount saved" else "Off",
                    icon = Icons.Rounded.ContentPaste,
                    iconBg = Color(0xFF00C7BE),
                    tag = "nav_clipboard",
                    onClick = onNavigateClipboard
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Voice Dictation",
                    subtitle = if (hasMicPermission) "Uses device speech engine (offline pack if installed)" else "Tap to grant microphone permission",
                    checked = settings.voiceTypingEnabled && hasMicPermission,
                    icon = Icons.Rounded.Mic,
                    iconBg = Color(0xFFFF3B30),
                    onCheckedChange = { enabled ->
                        if (enabled && !hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            onSetToggle("voice", enabled)
                        }
                    }
                )
            }
            IosSectionFooter("NOIR keeps zero INTERNET permission: emoji moods, combinations, and suggestions run 100% locally. Cloud live translation is omitted by design to protect privacy; voice dictation requires an on-device speech pack if offline.")
        }
        }

        // E. Personalization
        if (matches("personal", "dictionary", "word", "replacement", "shortcut", "snippet", "learn", "stats", "typing stats", "keystroke")) {
        item {
            IosSectionHeader("Personalization")
            IosGroupedCard {
                IosNavigationRow(
                    title = "Personal Dictionary",
                    value = "$personalWordCount words",
                    icon = Icons.Rounded.Book,
                    iconBg = Color(0xFFAF52DE),
                    tag = "nav_dictionary",
                    onClick = onNavigateDictionary
                )
                IosRowDivider()
                IosNavigationRow(
                    title = "Text Replacement",
                    value = "$replacementCount",
                    icon = Icons.Rounded.Shortcut,
                    iconBg = Color(0xFFFF9500),
                    tag = "nav_replacements",
                    onClick = onNavigateReplacements
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Learn New Words Locally",
                    subtitle = "Disabled automatically inside password & private fields",
                    checked = settings.personalizedLearningEnabled,
                    icon = Icons.Rounded.Psychology,
                    iconBg = Color(0xFF5856D6),
                    onCheckedChange = { onSetToggle("personalized_learning", it) }
                )
                IosRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showResetDictDialog = true }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Text(
                        text = "Reset Learned Dictionary",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            IosSectionHeader("Local Typing Stats")
            IosGroupedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = "Local typing stats",
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "On-device summary (paused in password fields)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TypingStatChip("Keystrokes", settings.statsKeystrokes.toString(), Modifier.weight(1f))
                        TypingStatChip("Words", settings.statsWordsTyped.toString(), Modifier.weight(1f))
                        TypingStatChip("Fixes", settings.statsCorrectionsApplied.toString(), Modifier.weight(1f))
                        TypingStatChip("Snippets", settings.statsSnippetsExpanded.toString(), Modifier.weight(1f))
                    }
                }
                IosRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onResetTypingStats() }
                        .testTag("reset_typing_stats_button")
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Text(
                        text = "Reset Local Typing Stats",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            IosSectionFooter("Counts stay strictly on this device and are never recorded in password, PIN, or visible-password fields.")
        }
        }

        // F. Accessibility
        if (matches("accessibility", "reduce", "motion", "transparency", "contrast", "talkback")) {
        item {
            IosSectionHeader("Accessibility")
            IosGroupedCard {
                IosToggleRow(
                    title = "Reduce Motion",
                    subtitle = "Replace springs and slides with instant transitions",
                    checked = settings.reduceMotion,
                    icon = Icons.Rounded.MotionPhotosOff,
                    iconBg = Color(0xFF636366),
                    onCheckedChange = { onSetToggle("reduce_motion", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "Reduce Transparency",
                    subtitle = "Use solid surfaces instead of Liquid Glass",
                    checked = settings.reduceTransparency,
                    icon = Icons.Rounded.AccessibilityNew,
                    iconBg = Color(0xFF007AFF),
                    onCheckedChange = { onSetToggle("reduce_transparency", it) }
                )
                IosRowDivider()
                IosToggleRow(
                    title = "High Contrast",
                    subtitle = "Stronger key borders and text separation",
                    checked = settings.highContrast,
                    icon = Icons.Rounded.Contrast,
                    iconBg = Color(0xFF1C1C1E),
                    onCheckedChange = { onSetToggle("high_contrast", it) }
                )
            }
            IosSectionFooter("All keys include TalkBack roles and clear accessibility labels.")
        }
        }

        // G. About & Privacy
        if (matches("about", "version", "noir", "privacy", "permission", "internet", "offline", "reset", "local")) {
        item {
            IosSectionHeader("About & Privacy")
            IosGroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.noir_logo),
                        contentDescription = "NOIR Keyboard logo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(11.dp))
                    )
                    Column {
                        Text(
                            text = "NOIR Keyboard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Version 1.1.0 • Liquid Glass Edition",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IosRowDivider()
                IosNavigationRow(
                    title = "Privacy & Permissions",
                    value = "On-device",
                    icon = Icons.Rounded.Security,
                    iconBg = Color(0xFF5856D6),
                    onClick = onNavigatePrivacy
                )
                IosRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showResetDialog = true }
                        .testTag("reset_preferences_button")
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "Reset Keyboard Preferences",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            IosSectionFooter("NOIR Keyboard has no INTERNET permission and never transmits typed text, passwords, or clipboard data.")
        }
        }
    }

    if (showResetDialog) {
        IosGlassDialog(
            onDismissRequest = { showResetDialog = false },
            title = "Reset Preferences?",
            body = {
                Text("Restores Liquid Glass, appearance, height, feedback, and typing toggles to defaults. Your personal dictionary stays intact.")
            },
            confirmText = "Reset",
            isDestructive = true,
            onConfirm = {
                onResetPreferences()
                showResetDialog = false
            }
        )
    }

    if (showResetDictDialog) {
        IosGlassDialog(
            onDismissRequest = { showResetDictDialog = false },
            title = "Reset Learned Dictionary?",
            body = {
                Text("Clears locally learned word frequencies. Manually added Personal Dictionary entries are preserved.")
            },
            confirmText = "Clear",
            isDestructive = true,
            onConfirm = {
                onResetDictionary()
                showResetDictDialog = false
            }
        )
    }
}

@Composable
private fun TypingStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(end = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
