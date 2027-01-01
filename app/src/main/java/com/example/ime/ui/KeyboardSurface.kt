package com.example.ime.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.AppearanceMode
import com.example.data.BanglaLayer
import com.example.data.ClipboardItemEntity
import com.example.data.InputFieldType
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardLayoutMode
import com.example.data.OneHandedMode
import com.example.data.TabletLayoutMode
import com.example.ime.BanglaLayouts
import com.example.ime.EnglishLayouts
import com.example.ime.KeySpec
import com.example.ime.KeyType
import com.example.ime.KeyboardUiState
import com.example.ime.NormalizedPoint
import com.example.ui.theme.InterFontFamily
import kotlin.math.roundToInt

@Composable
fun KeyboardSurface(
    state: KeyboardUiState,
    onKeyPress: (KeySpec) -> Unit,
    onAlternateSelected: (String) -> Unit,
    onSwipeTrailCompleted: (List<NormalizedPoint>) -> Unit = {},
    onSuggestionSelected: (String) -> Unit,
    onPasteSuggestionClick: (ClipboardItemEntity) -> Unit = {},
    onDismissPasteSuggestion: () -> Unit = {},
    onRemoveDuplicateWord: () -> Unit = {},
    onUndoCorrection: () -> Unit,
    onEmojiSelected: (String) -> Unit,
    onEmojiWithContextSelected: (String, String, List<String>) -> Unit = { g, _, _ -> onEmojiSelected(g) },
    onEmojiComboSelected: (String) -> Unit = onEmojiSelected,
    onToggleFavoriteEmoji: (String) -> Unit = {},
    onSetPreferredSkinTone: (String) -> Unit = {},
    onEmojiCategoryChanged: (String) -> Unit = {},
    onRecordEmojiSearch: (String) -> Unit = {},
    onClearEmojiSearches: () -> Unit = {},
    onClearRecentEmojis: () -> Unit = {},
    onResetEmojiPersonalization: () -> Unit = onClearRecentEmojis,
    onToggleEmoji: () -> Unit,
    onToggleClipboard: () -> Unit,
    onToggleTextEdit: () -> Unit = {},
    onToggleQuickSettings: () -> Unit = {},
    onTextEditAction: (TextEditAction) -> Unit = {},
    onCloseOverlay: () -> Unit,
    onClipboardPaste: (ClipboardItemEntity) -> Unit,
    onClipboardPin: (ClipboardItemEntity) -> Unit,
    onClipboardPinBatch: (List<Int>, Boolean) -> Unit = { _, _ -> },
    onClipboardDelete: (ClipboardItemEntity) -> Unit,
    onClipboardDeleteBatch: (List<Int>) -> Unit = {},
    onClipboardClear: () -> Unit,
    onClearExpiredClipboard: () -> Unit = {},
    onClipboardCopyAgain: (String) -> Unit = {},
    onImportSystemClipboard: () -> Boolean = { false },
    onVoiceClick: () -> Unit,
    onToggleOneHanded: () -> Unit,
    onSetOneHanded: (OneHandedMode) -> Unit,
    onSetTabletLayout: (TabletLayoutMode) -> Unit = {},
    onQuickToggle: (String, Boolean) -> Unit = { _, _ -> },
    onQuickHeightScale: (Float) -> Unit = {},
    onQuickAnimationMode: (com.example.data.AnimationMode) -> Unit = {},
    onQuickCycleTheme: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onSwitchLanguageLongPress: () -> Unit,
    onSelectLanguage: (KeyboardLanguage) -> Unit = {},
    onDismissLanguageMenu: () -> Unit = {},
    onSpaceDragStart: () -> Unit,
    onSpaceDragDelta: (Float) -> Unit,
    onSpaceDragEnd: () -> Unit,
    onBackspaceSwipeDeleteWord: () -> Unit = {},
    applyNavigationBarInsets: Boolean,
    modifier: Modifier = Modifier
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = remember(state.settings.appearanceMode, systemDark) {
        when (state.settings.appearanceMode) {
            AppearanceMode.LIGHT -> false
            AppearanceMode.DARK -> true
            AppearanceMode.AUTOMATIC -> systemDark
        }
    }
    val glass = remember(
        state.settings,
        isDark,
        state.liveBlurSupported,
        state.performanceTier,
        state.hostPackageName
    ) {
        resolveGlassMaterial(
            settings = state.settings,
            isDark = isDark,
            liveBlurActive = state.liveBlurSupported,
            performanceTier = state.performanceTier,
            hostPackageName = state.hostPackageName
        )
    }
    val rawColors = remember(glass) {
        resolveKeyboardColors(glass)
    }
    val motion = remember(
        state.settings.animationMode,
        state.settings.reduceMotion,
        state.settings.animationIntensity,
        state.performanceTier
    ) {
        KeyboardMotionSpec.from(state.settings, state.performanceTier)
    }
    val colors = rememberAnimatedKeyboardColors(rawColors, motion)

    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = config.screenWidthDp >= 600
    val isFloating = isTablet && state.settings.tabletLayoutMode == TabletLayoutMode.FLOATING
    val isSplit = isTablet && state.settings.tabletLayoutMode == TabletLayoutMode.SPLIT

    var floatOffsetX by remember { mutableFloatStateOf(0f) }
    var floatOffsetY by remember { mutableFloatStateOf(0f) }
    var floatScale by remember { mutableFloatStateOf(1f) }

    val baseKeyHeight = if (isLandscape) 38.dp else 46.dp
    val keyHeight = (baseKeyHeight * state.settings.keyboardHeightScale.coerceIn(0.85f, 1.25f) *
        state.settings.keySizeScale.coerceIn(0.88f, 1.15f)) *
        if (isFloating) floatScale.coerceIn(0.82f, 1.15f) else 1f
    val rowSpacing = if (isLandscape) 6.dp else 10.dp
    val panelHeight = (keyHeight * 4) + (rowSpacing * 3) + 12.dp

    val showGlobeKey = false
    val showEmojiKey = state.settings.showEmojiKey
    val isPasswordField = state.editorContext.fieldType == InputFieldType.PASSWORD ||
        state.editorContext.fieldType == InputFieldType.VISIBLE_PASSWORD
    val hasTopNumberRow = state.settings.dedicatedNumberRowEnabled ||
        (isPasswordField && state.settings.passwordNumberRowEnabled)

    val fastPopupState = remember { FastKeyPopupState() }
    var surfaceCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val trayShape = remember { RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp) }

    val containerModifier = modifier
        .then(
            if (isFloating) {
                Modifier
                    .offset { IntOffset(floatOffsetX.roundToInt(), floatOffsetY.roundToInt()) }
                    .widthIn(max = 390.dp)
                    .liquidGlassCard(glass, RoundedCornerShape(18.dp), elevation = 12.dp)
            } else {
                Modifier
                    .fillMaxWidth()
                    .clip(trayShape)
                    .background(glass.trayGradient)
            }
        )
        .then(
            if (applyNavigationBarInsets && !isFloating) {
                Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            } else Modifier
        )

    CompositionLocalProvider(LocalGlassMaterial provides glass) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { surfaceCoordinates = it },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(modifier = containerModifier) {
            if (!isFloating) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (glass.contourGlowAlpha > 0.08f) 1.2.dp else 0.8.dp)
                        .background(
                            if (glass.contourGlowAlpha > 0.08f) {
                                glass.contourGlowBrush
                            } else if (glass.isDark) {
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    listOf(
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = if (glass.isGlassActive) 0.16f else 0.08f),
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = if (glass.isGlassActive) 0.34f else 0.10f),
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = if (glass.isGlassActive) 0.16f else 0.08f)
                                    )
                                )
                            } else {
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    listOf(
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = if (glass.isGlassActive) 0.45f else 0.25f),
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = if (glass.isGlassActive) 0.92f else 0.40f),
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = if (glass.isGlassActive) 0.45f else 0.25f)
                                    )
                                )
                            }
                        )
                )
            }
            // Optional draggable header bar for Tablet Floating mode
            if (isFloating) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                floatOffsetX = (floatOffsetX + pan.x).coerceIn(-260f, 260f)
                                floatOffsetY = (floatOffsetY + pan.y).coerceIn(-220f, 40f)
                                floatScale = (floatScale * zoom).coerceIn(0.82f, 1.15f)
                            }
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Floating",
                        color = colors.secondaryText,
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp
                    )
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Drag floating keyboard",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Dock",
                        color = colors.accent,
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onSetTabletLayout(TabletLayoutMode.STANDARD) }
                    )
                }
            }

            val candidateBarHeight = 46.dp
            val utilityStripHeight = 42.dp
            val emojiReclaimedHeight = panelHeight + candidateBarHeight + utilityStripHeight

            if (state.layoutMode != KeyboardLayoutMode.NUMBER_PAD && state.layoutMode != KeyboardLayoutMode.EMOJI) {
                val allowSug = state.settings.predictiveTextEnabled && state.editorContext.allowSuggestions
                CandidateBar(
                    colors = colors,
                    glass = glass,
                    motion = motion,
                    suggestions = if (allowSug) state.suggestions else emptyList(),
                    leftSuggestion = if (allowSug) state.leftSuggestion else "",
                    middleSuggestion = if (allowSug) state.middleSuggestion else "",
                    emojiSuggestions = if (allowSug && state.settings.emojiSuggestionsEnabled) state.emojiSuggestions else emptyList(),
                    threeTypeEmojiSuggestions = state.threeTypeEmojiSuggestions,
                    threeTypeEmojiBarEnabled = allowSug && state.settings.emojiSuggestionsEnabled && state.settings.threeTypeEmojiBarEnabled,
                    pasteSuggestion = if (state.settings.clipboardHistoryEnabled && !state.editorContext.isPasswordOrSensitive) {
                        state.pasteSuggestion
                    } else null,
                    currentWord = state.currentWord,
                    duplicateWord = state.duplicateWord,
                    inlineHint = state.inlineHint,
                    language = state.settings.activeLanguage,
                    layoutMode = state.layoutMode,
                    undoCorrection = state.undoCorrection,
                    voiceState = state.voiceState,
                    showToolbar = state.settings.showToolbar,
                    showEmojiAction = state.settings.showEmojiKey,
                    showClipboardAction = state.settings.clipboardHistoryEnabled,
                    showVoiceAction = state.settings.voiceTypingEnabled,
                    isPasswordField = state.editorContext.isPasswordOrSensitive,
                    isCursorDragActive = state.isCursorDragActive,
                    onSuggestionClick = onSuggestionSelected,
                    onThreeTypeEmojiClick = { glyph ->
                        onEmojiWithContextSelected(
                            glyph,
                            state.threeTypeEmojiSuggestions.contextKey,
                            state.threeTypeEmojiSuggestions.allDisplayed()
                        )
                    },
                    onPasteSuggestionClick = onPasteSuggestionClick,
                    onDismissPasteSuggestion = onDismissPasteSuggestion,
                    onRemoveDuplicateClick = onRemoveDuplicateWord,
                    onUndoClick = onUndoCorrection,
                    onEmojiClick = onToggleEmoji,
                    onClipboardClick = onToggleClipboard,
                    onTextEditClick = onToggleTextEdit,
                    onQuickSettingsClick = onToggleQuickSettings,
                    onVoiceClick = onVoiceClick,
                    onOneHandedClick = onToggleOneHanded,
                    onSettingsClick = onOpenSettings
                )
            }

            val effectiveOneHanded = if (isLandscape || isTablet) OneHandedMode.OFF else state.settings.oneHandedMode

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (effectiveOneHanded == OneHandedMode.RIGHT) {
                    OneHandedSideRail(
                        colors = colors,
                        glass = glass,
                        isOnLeft = true,
                        onExpand = { onSetOneHanded(OneHandedMode.OFF) },
                        onFlipSide = { onSetOneHanded(OneHandedMode.LEFT) }
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = Triple(
                            state.layoutMode,
                            state.settings.activeLanguage,
                            state.banglaLayer
                        ),
                        transitionSpec = {
                            when {
                                !motion.isActive || motion.isLightweight ->
                                    fadeIn(motion.layoutTween()) togetherWith fadeOut(motion.layoutTween())
                                motion.isBoost ->
                                    (fadeIn(motion.layoutTween()) +
                                        slideInVertically(motion.layoutTween()) { it / 12 } +
                                        scaleIn(motion.layoutTween(), initialScale = 0.965f))
                                        .togetherWith(fadeOut(motion.layoutTween()))
                                else ->
                                    (fadeIn(motion.layoutTween()) + slideInVertically(motion.layoutTween()) { it / 16 })
                                        .togetherWith(fadeOut(motion.layoutTween()))
                            }
                        },
                        label = "keyboard_layout_switch"
                    ) { (mode, language, bnLayer) ->
                        when (mode) {
                            KeyboardLayoutMode.EMOJI -> EmojiPanel(
                                colors = colors,
                                motion = motion,
                                recentEmojis = state.settings.recentEmojis,
                                frequentEmojis = state.settings.frequentEmojis(),
                                favoriteEmojis = state.settings.favoriteEmojis,
                                suggestedCombos = state.suggestedEmojiCombos,
                                threeTypeSuggestions = state.threeTypeEmojiSuggestions,
                                threeTypeBarEnabled = state.settings.threeTypeEmojiBarEnabled && !state.editorContext.isPasswordOrSensitive,
                                personalLearningEnabled = state.settings.personalEmojiLearningEnabled,
                                recentSearches = state.settings.recentEmojiSearches,
                                preferredSkinToneSuffix = state.settings.preferredSkinToneSuffix,
                                initialCategoryId = state.settings.lastEmojiCategory,
                                emojiSizeScale = state.settings.emojiSizeScale,
                                emojiDensityMode = state.settings.emojiDensityMode,
                                emojiSpacingDp = state.settings.emojiSpacingDp,
                                showSkinToneHints = state.settings.showSkinToneHints,
                                panelHeight = emojiReclaimedHeight,
                                onEmojiSelected = onEmojiSelected,
                                onEmojiWithContextSelected = onEmojiWithContextSelected,
                                onComboSelected = onEmojiComboSelected,
                                onToggleFavorite = onToggleFavoriteEmoji,
                                onPreferredSkinToneSelected = onSetPreferredSkinTone,
                                onCategoryChanged = onEmojiCategoryChanged,
                                onTogglePersonalLearning = { enabled -> onQuickToggle("personal_emoji_learning", enabled) },
                                onSetDensityMode = { mode -> onQuickToggle("emoji_density_compact", mode == com.example.data.EmojiDensityMode.COMPACT) },
                                onSearchCommitted = onRecordEmojiSearch,
                                onClearSearches = onClearEmojiSearches,
                                onClearRecentEmojis = onClearRecentEmojis,
                                onResetEmojiPersonalization = onResetEmojiPersonalization,
                                onOpenSettings = onOpenSettings,
                                onBackspace = {
                                    onKeyPress(KeySpec("backspace", "", type = KeyType.BACKSPACE, isDarkKey = true))
                                },
                                onCloseToAlpha = onCloseOverlay
                            )

                            KeyboardLayoutMode.CLIPBOARD -> ClipboardPanel(
                                colors = colors,
                                motion = motion,
                                items = state.clipboardItems,
                                isEnabled = state.settings.clipboardHistoryEnabled,
                                isPasswordField = state.editorContext.isPasswordOrSensitive,
                                panelHeight = panelHeight,
                                onPaste = onClipboardPaste,
                                onTogglePin = onClipboardPin,
                                onPinBatch = onClipboardPinBatch,
                                onDelete = onClipboardDelete,
                                onDeleteBatch = onClipboardDeleteBatch,
                                onClearUnpinned = onClipboardClear,
                                onClearExpired = onClearExpiredClipboard,
                                onCopyAgain = onClipboardCopyAgain,
                                onImportSystemClipboard = onImportSystemClipboard,
                                onCloseToAlpha = onCloseOverlay
                            )

                            KeyboardLayoutMode.TEXT_EDIT -> TextEditPanel(
                                colors = colors,
                                glass = glass,
                                isSelecting = state.isSelectingText,
                                isPasswordField = state.editorContext.isPasswordOrSensitive,
                                panelHeight = panelHeight,
                                onAction = onTextEditAction,
                                onClose = onCloseOverlay
                            )

                            KeyboardLayoutMode.QUICK_SETTINGS -> QuickSettingsPanel(
                                colors = colors,
                                settings = state.settings,
                                panelHeight = panelHeight,
                                onSetToggle = onQuickToggle,
                                onSetHeightScale = onQuickHeightScale,
                                onSetAnimationMode = onQuickAnimationMode,
                                onSetOneHanded = onSetOneHanded,
                                onCycleTheme = onQuickCycleTheme,
                                onOpenFullSettings = onOpenSettings,
                                onClose = onCloseOverlay
                            )

                            KeyboardLayoutMode.NUMBER_PAD -> {
                                val padRows = remember(state.editorContext.fieldType) {
                                    EnglishLayouts.numberPadRows(
                                        isPhone = state.editorContext.fieldType == InputFieldType.PHONE,
                                        isDecimal = state.editorContext.fieldType == InputFieldType.DECIMAL,
                                        isDateTime = state.editorContext.fieldType == InputFieldType.DATE_TIME
                                    )
                                }
                                KeyboardGrid(
                                    rows = padRows,
                                    colors = colors,
                                    glass = glass,
                                    motion = motion,
                                    language = KeyboardLanguage.ENGLISH,
                                    enabledLanguages = state.settings.enabledLanguages,
                                    shiftState = state.shiftState,
                                    banglaShifted = false,
                                    characterPreviewEnabled = false,
                                    longPressAlternatesEnabled = state.settings.longPressAlternatesEnabled,
                                    swipeTypingEnabled = false,
                                    keyHeight = keyHeight + 4.dp,
                                    rowSpacing = 6.dp,
                                    isIndentedSecondRow = false,
                                    isNumberPad = true,
                                    popupState = fastPopupState,
                                    surfaceCoordsProvider = { surfaceCoordinates },
                                    onKeyPress = onKeyPress,
                                    onAlternateSelected = onAlternateSelected,
                                    onSwipeTrailCompleted = {},
                                    onGlobeLongPress = onSwitchLanguageLongPress,
                                    onSelectLanguage = onSelectLanguage,
                                    onSpaceDragStart = onSpaceDragStart,
                                    onSpaceDragDelta = onSpaceDragDelta,
                                    onSpaceDragEnd = onSpaceDragEnd
                                )
                            }

                            KeyboardLayoutMode.NUMBERS -> {
                                val rows = remember(language, state.editorContext, showEmojiKey, showGlobeKey) {
                                    if (language == KeyboardLanguage.BANGLA) {
                                        BanglaLayouts.numbersRows(
                                            state.editorContext.fieldType,
                                            state.editorContext.returnAction,
                                            showEmojiKey,
                                            showGlobeKey
                                        )
                                    } else {
                                        EnglishLayouts.numbersRows(
                                            state.editorContext.fieldType,
                                            state.editorContext.returnAction,
                                            showEmojiKey,
                                            showGlobeKey
                                        )
                                    }
                                }
                                KeyboardGrid(
                                    rows = rows,
                                    colors = colors,
                                    glass = glass,
                                    motion = motion,
                                    language = language,
                                    enabledLanguages = state.settings.enabledLanguages,
                                    shiftState = state.shiftState,
                                    banglaShifted = false,
                                    characterPreviewEnabled = state.settings.characterPreviewEnabled,
                                    longPressAlternatesEnabled = state.settings.longPressAlternatesEnabled,
                                    swipeTypingEnabled = false,
                                    backspaceSwipeDeleteEnabled = state.settings.backspaceSwipeDeleteEnabled,
                                    keyHeight = keyHeight,
                                    rowSpacing = rowSpacing,
                                    isIndentedSecondRow = false,
                                    isSplitTablet = isSplit,
                                    popupState = fastPopupState,
                                    surfaceCoordsProvider = { surfaceCoordinates },
                                    onKeyPress = onKeyPress,
                                    onAlternateSelected = onAlternateSelected,
                                    onSwipeTrailCompleted = {},
                                    onGlobeLongPress = onSwitchLanguageLongPress,
                                    onSelectLanguage = onSelectLanguage,
                                    onSpaceDragStart = onSpaceDragStart,
                                    onSpaceDragDelta = onSpaceDragDelta,
                                    onSpaceDragEnd = onSpaceDragEnd,
                                    onBackspaceSwipeDeleteWord = onBackspaceSwipeDeleteWord
                                )
                            }

                            KeyboardLayoutMode.SYMBOLS -> {
                                val rows = remember(state.editorContext, showEmojiKey, showGlobeKey) {
                                    EnglishLayouts.symbolsRows(
                                        state.editorContext.fieldType,
                                        state.editorContext.returnAction,
                                        showEmojiKey,
                                        showGlobeKey
                                    )
                                }
                                KeyboardGrid(
                                    rows = rows,
                                    colors = colors,
                                    glass = glass,
                                    motion = motion,
                                    language = KeyboardLanguage.ENGLISH,
                                    enabledLanguages = state.settings.enabledLanguages,
                                    shiftState = state.shiftState,
                                    banglaShifted = false,
                                    characterPreviewEnabled = state.settings.characterPreviewEnabled,
                                    longPressAlternatesEnabled = state.settings.longPressAlternatesEnabled,
                                    swipeTypingEnabled = false,
                                    backspaceSwipeDeleteEnabled = state.settings.backspaceSwipeDeleteEnabled,
                                    keyHeight = keyHeight,
                                    rowSpacing = rowSpacing,
                                    isIndentedSecondRow = false,
                                    isSplitTablet = isSplit,
                                    popupState = fastPopupState,
                                    surfaceCoordsProvider = { surfaceCoordinates },
                                    onKeyPress = onKeyPress,
                                    onAlternateSelected = onAlternateSelected,
                                    onSwipeTrailCompleted = {},
                                    onGlobeLongPress = onSwitchLanguageLongPress,
                                    onSelectLanguage = onSelectLanguage,
                                    onSpaceDragStart = onSpaceDragStart,
                                    onSpaceDragDelta = onSpaceDragDelta,
                                    onSpaceDragEnd = onSpaceDragEnd,
                                    onBackspaceSwipeDeleteWord = onBackspaceSwipeDeleteWord
                                )
                            }

                            KeyboardLayoutMode.ALPHA -> {
                                val rows = remember(
                                    language,
                                    bnLayer,
                                    state.shiftState,
                                    state.editorContext,
                                    showEmojiKey,
                                    showGlobeKey,
                                    hasTopNumberRow,
                                    state.settings.dedicatedNumberRowEnabled,
                                    state.settings.passwordNumberRowEnabled
                                ) {
                                    if (language == KeyboardLanguage.BANGLA) {
                                        BanglaLayouts.alphaRows(
                                            bnLayer,
                                            state.editorContext.fieldType,
                                            state.editorContext.returnAction,
                                            showEmojiKey,
                                            showGlobeKey,
                                            passwordNumberRowEnabled = state.settings.passwordNumberRowEnabled,
                                            dedicatedNumberRowEnabled = state.settings.dedicatedNumberRowEnabled
                                        )
                                    } else {
                                        EnglishLayouts.alphaRows(
                                            state.shiftState,
                                            state.editorContext.fieldType,
                                            state.editorContext.returnAction,
                                            showEmojiKey,
                                            showGlobeKey,
                                            passwordNumberRowEnabled = state.settings.passwordNumberRowEnabled,
                                            dedicatedNumberRowEnabled = state.settings.dedicatedNumberRowEnabled
                                        )
                                    }
                                }
                                val alphaKeyHeight = if (rows.size >= 5) keyHeight * 0.84f else keyHeight
                                val alphaRowSpacing = if (rows.size >= 5) rowSpacing * 0.62f else rowSpacing
                                val indentRowIdx = when {
                                    language != KeyboardLanguage.ENGLISH || isSplit -> -1
                                    rows.size >= 5 -> 2
                                    else -> 1
                                }
                                KeyboardGrid(
                                    rows = rows,
                                    colors = colors,
                                    glass = glass,
                                    motion = motion,
                                    language = language,
                                    enabledLanguages = state.settings.enabledLanguages,
                                    shiftState = state.shiftState,
                                    banglaShifted = bnLayer == BanglaLayer.SHIFTED,
                                    characterPreviewEnabled = state.settings.characterPreviewEnabled,
                                    longPressAlternatesEnabled = state.settings.longPressAlternatesEnabled,
                                    swipeTypingEnabled = state.settings.swipeTypingEnabled && !isPasswordField,
                                    backspaceSwipeDeleteEnabled = state.settings.backspaceSwipeDeleteEnabled,
                                    keyHeight = alphaKeyHeight,
                                    rowSpacing = alphaRowSpacing,
                                    keySpacingDp = state.settings.keySpacingDp,
                                    isIndentedSecondRow = indentRowIdx == 1,
                                    indentedRowIndex = indentRowIdx,
                                    isSplitTablet = isSplit,
                                    popupState = fastPopupState,
                                    surfaceCoordsProvider = { surfaceCoordinates },
                                    onKeyPress = onKeyPress,
                                    onAlternateSelected = onAlternateSelected,
                                    onSwipeTrailCompleted = onSwipeTrailCompleted,
                                    onGlobeLongPress = onSwitchLanguageLongPress,
                                    onSelectLanguage = onSelectLanguage,
                                    onSpaceDragStart = onSpaceDragStart,
                                    onSpaceDragDelta = onSpaceDragDelta,
                                    onSpaceDragEnd = onSpaceDragEnd,
                                    onBackspaceSwipeDeleteWord = onBackspaceSwipeDeleteWord
                                )
                            }
                        }
                    }
                }

                if (effectiveOneHanded == OneHandedMode.LEFT) {
                    OneHandedSideRail(
                        colors = colors,
                        glass = glass,
                        isOnLeft = false,
                        onExpand = { onSetOneHanded(OneHandedMode.OFF) },
                        onFlipSide = { onSetOneHanded(OneHandedMode.RIGHT) }
                    )
                }
            }

            // Minimal Pearl bottom utility strip — floating circular optical glass orbs echoing the reference
            if (state.layoutMode != KeyboardLayoutMode.EMOJI) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (state.settings.clipboardHistoryEnabled && !state.editorContext.isPasswordOrSensitive) {
                        val isClipOpen = state.layoutMode == KeyboardLayoutMode.CLIPBOARD
                        val clipScale by animateFloatAsState(
                            targetValue = if (isClipOpen && motion.isActive) 1.08f else 1f,
                            animationSpec = motion.keySpring(),
                            label = "util_clip_scale"
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .graphicsLayer {
                                    scaleX = clipScale
                                    scaleY = clipScale
                                }
                                .liquidGlassCircle(glass, elevation = if (isClipOpen) 6.dp else 4.dp)
                                .clickable(onClick = onToggleClipboard)
                                .testTag("toolbar_clipboard_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = "Clipboard",
                                tint = if (isClipOpen) colors.accent else colors.keyText.copy(alpha = 0.84f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(40.dp))
                    }

                    // Subtle circular glass Quick Settings orb (always 1-tap reachable even when suggestions are active)
                    val isQuickOpen = state.layoutMode == KeyboardLayoutMode.QUICK_SETTINGS
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .liquidGlassCircle(glass, elevation = if (isQuickOpen) 5.dp else 3.dp)
                            .clickable(onClick = onToggleQuickSettings)
                            .testTag("bottom_quick_settings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Quick settings",
                            tint = if (isQuickOpen) colors.accent else colors.secondaryText.copy(alpha = 0.82f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (state.settings.voiceTypingEnabled && !state.editorContext.isPasswordOrSensitive) {
                        val isListening = state.voiceState is com.example.ime.VoiceState.Listening
                        val micScale by animateFloatAsState(
                            targetValue = if (isListening && motion.isActive) 1.10f else 1f,
                            animationSpec = motion.keySpring(),
                            label = "util_mic_scale"
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .graphicsLayer {
                                    scaleX = micScale
                                    scaleY = micScale
                                }
                                .liquidGlassCircle(glass, elevation = if (isListening) 6.dp else 4.dp)
                                .clickable(onClick = onVoiceClick)
                                .testTag("bottom_mic_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Voice typing",
                                tint = if (isListening) colors.accent else colors.keyText.copy(alpha = 0.90f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(40.dp))
                    }
                }
            }
        }

        // Ultra-fast zero-IPC translucent Liquid Glass × Living Flow key preview popup
        FastKeyPopupOverlay(
            state = fastPopupState,
            isDark = colors.isDark,
            cornerRadiusDp = (glass.cornerRadiusDp + 5f).coerceAtMost(16f).dp,
            glassAlpha = glass.popupAlpha,
            contourGlowAlpha = glass.contourGlowAlpha,
            accentColor = glass.accentColor,
            modifier = Modifier.matchParentSize()
        )

        // Globe Key Language Switcher Popup
        if (state.showLanguageMenu) {
            Popup(
                alignment = Alignment.BottomStart,
                offset = IntOffset(36, -150),
                onDismissRequest = onDismissLanguageMenu,
                properties = PopupProperties(focusable = true)
            ) {
                Box(
                    modifier = Modifier
                        .width(220.dp)
                        .liquidGlassCard(glass, RoundedCornerShape(16.dp), elevation = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        state.settings.enabledLanguages.forEach { lang ->
                            val active = lang == state.settings.activeLanguage
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectLanguage(lang) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${lang.displayName} (${lang.nativeName})",
                                    color = colors.popupText,
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                )
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Active",
                                        tint = colors.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = colors.candidateDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenSettings)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = colors.secondaryText, modifier = Modifier.size(16.dp))
                            Text("Keyboard Settings", color = colors.popupText, fontFamily = InterFontFamily, fontSize = 13.sp)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onSwitchLanguageLongPress)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = colors.secondaryText, modifier = Modifier.size(16.dp))
                            Text("System Keyboards", color = colors.popupText, fontFamily = InterFontFamily, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun OneHandedSideRail(
    colors: IosKeyboardColors,
    glass: GlassMaterialSpec,
    isOnLeft: Boolean,
    onExpand: () -> Unit,
    onFlipSide: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(50.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .liquidGlassCard(glass, RoundedCornerShape(20.dp), elevation = 2.dp)
                .clickable(onClick = onExpand),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.OpenInFull,
                contentDescription = "Expand keyboard",
                tint = colors.specialKeyText,
                modifier = Modifier.size(18.dp)
            )
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .liquidGlassCard(glass, RoundedCornerShape(20.dp), elevation = 2.dp)
                .clickable(onClick = onFlipSide),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isOnLeft) {
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft
                } else {
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight
                },
                contentDescription = "Switch one-handed side",
                tint = colors.specialKeyText,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = "1H",
            color = colors.secondaryText,
            fontFamily = InterFontFamily,
            fontSize = 11.sp
        )
    }
}
