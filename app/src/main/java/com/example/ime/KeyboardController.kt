package com.example.ime

import android.content.Context
import android.os.Build
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.example.data.BanglaLayer
import com.example.data.ClipboardItemEntity
import com.example.data.EditorContext
import com.example.data.InputFieldType
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardSettings
import com.example.data.KeyflowRepository
import com.example.data.LearnedWordEntity
import com.example.data.OneHandedMode
import com.example.data.PersonalWordEntity
import com.example.data.ReturnAction
import com.example.data.ShiftState
import com.example.data.TabletLayoutMode
import com.example.data.TextReplacementEntity
import com.example.data.UserPatternEntity
import com.example.ime.ui.TextEditAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UndoCorrection(
    val original: String,
    val corrected: String
)

data class KeyboardUiState(
    val settings: KeyboardSettings = KeyboardSettings(),
    val editorContext: EditorContext = EditorContext(),
    val layoutMode: KeyboardLayoutMode = KeyboardLayoutMode.ALPHA,
    val shiftState: ShiftState = ShiftState.OFF,
    val banglaLayer: BanglaLayer = BanglaLayer.PRIMARY,
    val suggestions: List<String> = listOf("I", "The", "😊"),
    val leftSuggestion: String = "I",
    val middleSuggestion: String = "The",
    val emojiSuggestions: List<String> = listOf("😊", "👍", "✨"),
    val threeTypeEmojiSuggestions: ThreeTypeEmojiSuggestions = ThreeTypeEmojiSuggestions.DEFAULT,
    val suggestedEmojiCombos: List<String> = EmojiSenseEngine.defaultCombinations.take(8),
    val pasteSuggestion: ClipboardItemEntity? = null,
    val inlineHint: String? = null,
    val pendingAutoCorrection: String? = null,
    val undoCorrection: UndoCorrection? = null,
    val currentWord: String = "",
    val duplicateWord: String? = null,
    val clipboardItems: List<ClipboardItemEntity> = emptyList(),
    val personalPatterns: List<UserPatternEntity> = emptyList(),
    val voiceState: VoiceState = VoiceState.Idle,
    val isCursorDragActive: Boolean = false,
    val isSelectingText: Boolean = false,
    val showLanguageMenu: Boolean = false,
    val performanceTier: PerformanceTier = PerformanceTier.NORMAL,
    val hostPackageName: String? = null,
    val liveBlurSupported: Boolean = false
)

class KeyboardController(
    context: Context,
    private val repository: KeyflowRepository,
    private val inputConnectionProvider: () -> InputConnection?,
    private val rootViewProvider: () -> View?,
    private val onSwitchSystemIme: () -> Unit,
    private val onOpenSettings: () -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val predictionEngine = PredictionEngine()
    private val feedback = FeedbackController(context)
    val voiceController = VoiceInputController(context) { spokenText ->
        commitDirectText(spokenText)
    }

    private val _uiState = MutableStateFlow(KeyboardUiState())
    val uiState: StateFlow<KeyboardUiState> = _uiState.asStateFlow()

    private var personalWords: List<PersonalWordEntity> = emptyList()
    private var replacements: List<TextReplacementEntity> = emptyList()
    private var learnedWords: List<LearnedWordEntity> = emptyList()
    private var personalPatterns: List<UserPatternEntity> = emptyList()

    private data class AcceptedSuggestionTrack(
        val suggestion: String,
        val previousWord: String,
        val previousTwo: String,
        val contextKey: String,
        val languageTag: String
    )
    private var lastAcceptedSuggestion: AcceptedSuggestionTrack? = null

    private var lastShiftTapTime = 0L
    private var lastSpaceTapTime = 0L
    private var cursorDragRemainder = 0f
    private var lastSwipedWordLength: Int = 0
    private var pendingKeystrokesStat = 0L
    private var pendingWordsStat = 0L
    private var pendingCorrectionsStat = 0L
    private var pendingSnippetsStat = 0L
    private var lastStatsFlushMs = 0L
    private var dismissedPasteContent: String? = null
    private val predictionGeneration = java.util.concurrent.atomic.AtomicLong(0L)

    init {
        scope.launch {
            repository.ensureDefaultReplacements()
            repository.purgeExpiredClipboard()
        }
        scope.launch {
            repository.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                refreshSuggestions()
            }
        }
        scope.launch {
            repository.personalWords.collect { list ->
                personalWords = list
                refreshSuggestions()
            }
        }
        scope.launch {
            repository.textReplacements.collect { list ->
                replacements = list
                refreshSuggestions()
            }
        }
        scope.launch {
            repository.learnedWords.collect { list ->
                learnedWords = list
                refreshSuggestions()
            }
        }
        scope.launch {
            repository.clipboardItems.collect { list ->
                _uiState.update { it.copy(clipboardItems = list) }
            }
        }
        scope.launch {
            repository.personalPatterns.collect { list ->
                personalPatterns = list
                _uiState.update { it.copy(personalPatterns = list) }
                refreshSuggestions()
            }
        }
        scope.launch {
            voiceController.state.collect { vState ->
                _uiState.update { it.copy(voiceState = vState) }
            }
        }
    }

    fun onStartInput(editorInfo: EditorInfo?) {
        val analyzed = InputTypeAnalyzer.analyze(editorInfo)
        val initialLayout = when (analyzed.fieldType) {
            InputFieldType.NUMBER,
            InputFieldType.PHONE,
            InputFieldType.DECIMAL,
            InputFieldType.PIN,
            InputFieldType.DATE_TIME -> KeyboardLayoutMode.NUMBER_PAD
            else -> KeyboardLayoutMode.ALPHA
        }
        lastSwipedWordLength = 0
        lastAcceptedSuggestion = null
        _uiState.update {
            it.copy(
                editorContext = analyzed,
                layoutMode = initialLayout,
                banglaLayer = BanglaLayer.PRIMARY,
                undoCorrection = null,
                pendingAutoCorrection = null,
                currentWord = "",
                inlineHint = null,
                isSelectingText = false,
                showLanguageMenu = false,
                hostPackageName = editorInfo?.packageName?.takeIf { it.isNotBlank() }
            )
        }
        updateAutoCapitalization()
        scope.launch { repository.purgeExpiredClipboard() }
        refreshSuggestions()
    }

    fun onSelectionChanged() {
        val state = _uiState.value
        if (state.layoutMode == KeyboardLayoutMode.ALPHA && !state.isCursorDragActive) {
            updateAutoCapitalization()
            refreshSuggestions()
        }
    }

    fun onFinishInput() {
        flushStatsIfNeeded(force = true)
        voiceController.stopListening()
        lastSwipedWordLength = 0
        _uiState.update {
            it.copy(
                undoCorrection = null,
                duplicateWord = null,
                isCursorDragActive = false,
                isSelectingText = false,
                showLanguageMenu = false
            )
        }
    }

    fun onKeyPress(key: KeySpec) {
        val state = _uiState.value
        voiceController.clearError()

        when (key.type) {
            KeyType.SHIFT -> handleShiftTap()
            KeyType.BANGLA_LAYER_SWITCH -> {
                _uiState.update {
                    it.copy(
                        banglaLayer = if (it.banglaLayer == BanglaLayer.PRIMARY) BanglaLayer.SHIFTED else BanglaLayer.PRIMARY
                    )
                }
            }
            KeyType.BACKSPACE -> handleBackspace()
            KeyType.SPACE -> handleSpace()
            KeyType.RETURN -> handleReturn()
            KeyType.MODE_SWITCH -> {
                lastSwipedWordLength = 0
                val target = when (key.targetMode) {
                    "NUMBERS" -> KeyboardLayoutMode.NUMBERS
                    "SYMBOLS" -> KeyboardLayoutMode.SYMBOLS
                    else -> KeyboardLayoutMode.ALPHA
                }
                _uiState.update { it.copy(layoutMode = target, showLanguageMenu = false) }
            }
            KeyType.GLOBE -> cycleLanguageOrIme()
            KeyType.EMOJI -> toggleEmojiPanel()
            KeyType.MIC -> triggerVoiceTyping()
            KeyType.DOT_COM -> {
                lastSwipedWordLength = 0
                commitDirectText(key.output)
            }
            KeyType.BANGLA_HASANTA -> {
                lastSwipedWordLength = 0
                handleBanglaCharacter(key.output)
            }
            KeyType.CHAR -> {
                lastSwipedWordLength = 0
                if (state.settings.activeLanguage == KeyboardLanguage.BANGLA &&
                    state.layoutMode == KeyboardLayoutMode.ALPHA
                ) {
                    handleBanglaCharacter(key.output)
                } else {
                    handleStandardCharacter(key.output)
                }
            }
        }

        val hapticCat = when (key.type) {
            KeyType.BACKSPACE -> HapticCategory.BACKSPACE
            KeyType.SPACE -> HapticCategory.SPACEBAR
            KeyType.EMOJI -> HapticCategory.EMOJI
            KeyType.RETURN, KeyType.SHIFT, KeyType.BANGLA_LAYER_SWITCH,
            KeyType.MODE_SWITCH, KeyType.GLOBE, KeyType.MIC -> HapticCategory.TOOLBAR
            else -> HapticCategory.KEYPRESS
        }
        val soundType = when (key.type) {
            KeyType.BACKSPACE -> FeedbackController.KeySound.DELETE
            KeyType.SPACE -> FeedbackController.KeySound.SPACE
            KeyType.RETURN -> FeedbackController.KeySound.RETURN
            KeyType.SHIFT, KeyType.BANGLA_LAYER_SWITCH -> FeedbackController.KeySound.SHIFT
            KeyType.MODE_SWITCH, KeyType.GLOBE, KeyType.EMOJI, KeyType.MIC ->
                FeedbackController.KeySound.SPECIAL
            else -> FeedbackController.KeySound.STANDARD
        }
        feedback.playKeyFeedback(
            view = rootViewProvider(),
            soundEnabled = state.settings.soundEnabled,
            hapticsEnabled = hapticCat.isEnabledIn(state.settings),
            hapticStrength = state.settings.hapticStrength,
            sound = soundType,
            soundVolume = state.settings.soundVolume,
            specialKeyFeedback = state.settings.specialKeyFeedback,
            hapticCategory = hapticCat
        )
    }

    fun onSwipeTrailCompleted(points: List<NormalizedPoint>) {
        val state = _uiState.value
        if (!state.settings.swipeTypingEnabled) return
        if (state.settings.activeLanguage != KeyboardLanguage.ENGLISH) return
        if (state.layoutMode != KeyboardLayoutMode.ALPHA) return
        val ic = inputConnectionProvider() ?: return

        val matches = QuickPathEngine.decode(
            points = points,
            personalWords = personalWords,
            learnedWords = learnedWords
        )
        val rawWord = matches.firstOrNull() ?: return

        val word = when (state.shiftState) {
            ShiftState.CAPS_LOCK -> rawWord.uppercase()
            ShiftState.SHIFTED -> rawWord.replaceFirstChar { it.uppercaseChar() }
            ShiftState.OFF -> rawWord
        }

        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
        val needsLeadingSpace = before.isNotEmpty() && !before.last().isWhitespace() && before.last() != '\n'
        val toCommit = if (needsLeadingSpace) " $word " else "$word "

        ic.beginBatchEdit()
        ic.commitText(toCommit, 1)
        ic.endBatchEdit()

        lastSwipedWordLength = toCommit.length
        feedback.playKeyFeedback(
            view = rootViewProvider(),
            soundEnabled = state.settings.soundEnabled,
            hapticsEnabled = state.settings.hapticsEnabled,
            hapticStrength = state.settings.hapticStrength
        )
        learnWordIfAllowed(word)

        _uiState.update {
            val nextShift = if (it.shiftState == ShiftState.SHIFTED) ShiftState.OFF else it.shiftState
            it.copy(
                shiftState = nextShift,
                suggestions = matches.take(3),
                undoCorrection = null,
                pendingAutoCorrection = null,
                currentWord = ""
            )
        }
    }

    fun onAlternateSelected(text: String) {
        val state = _uiState.value
        lastSwipedWordLength = 0
        feedback.playKeyFeedback(
            view = rootViewProvider(),
            soundEnabled = state.settings.soundEnabled,
            hapticsEnabled = HapticCategory.LONG_PRESS.isEnabledIn(state.settings),
            hapticStrength = state.settings.hapticStrength,
            sound = FeedbackController.KeySound.SPECIAL,
            soundVolume = state.settings.soundVolume,
            specialKeyFeedback = state.settings.specialKeyFeedback,
            hapticCategory = HapticCategory.LONG_PRESS
        )
        if (state.settings.activeLanguage == KeyboardLanguage.BANGLA &&
            state.layoutMode == KeyboardLayoutMode.ALPHA
        ) {
            handleBanglaCharacter(text)
        } else {
            handleStandardCharacter(text)
        }
    }

    fun onSuggestionSelected(suggestion: String) {
        val ic = inputConnectionProvider() ?: return
        val state = _uiState.value
        lastSwipedWordLength = 0
        feedback.playKeyFeedback(
            view = rootViewProvider(),
            soundEnabled = state.settings.soundEnabled,
            hapticsEnabled = state.settings.hapticsEnabled,
            hapticStrength = state.settings.hapticStrength
        )

        val currentWord = extractWordBeforeCursor(ic)
        val prevWord = extractPreviousWord(ic, currentWord)
        val prevTwo = extractPreviousTwoWords(ic, currentWord)
        ic.beginBatchEdit()
        if (isEmojiString(suggestion)) {
            ic.commitText("$suggestion ", 1)
            lastAcceptedSuggestion = null
        } else {
            if (currentWord.isNotEmpty()) {
                ic.deleteSurroundingText(currentWord.length, 0)
            }
            ic.commitText("$suggestion ", 1)
            learnWordIfAllowed(suggestion)
            recordPatternIfAllowed(
                word = suggestion,
                previousWord = prevWord,
                previousTwo = prevTwo,
                acceptedDelta = 1,
                rejectedDelta = 0
            )
            lastAcceptedSuggestion = AcceptedSuggestionTrack(
                suggestion = suggestion,
                previousWord = prevWord,
                previousTwo = prevTwo,
                contextKey = state.editorContext.writingContext.name,
                languageTag = PersonalIntelligenceEngine.detectLanguageTag(suggestion, prevWord)
            )
        }
        ic.endBatchEdit()

        _uiState.update { it.copy(undoCorrection = null, pendingAutoCorrection = null, currentWord = "", inlineHint = null) }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    fun acceptInlineHint() {
        val hint = _uiState.value.inlineHint ?: return
        onSuggestionSelected(hint)
    }

    fun onUndoAutoCorrection() {
        val ic = inputConnectionProvider() ?: return
        val undo = _uiState.value.undoCorrection ?: return
        val before = ic.getTextBeforeCursor(undo.corrected.length + 2, 0)?.toString().orEmpty()
        val trailing = when {
            before.endsWith("${undo.corrected} ") -> " "
            before.endsWith("${undo.corrected}.") -> "."
            before.endsWith("${undo.corrected},") -> ","
            before.endsWith("${undo.corrected}!") -> "!"
            before.endsWith("${undo.corrected}?") -> "?"
            before.endsWith(undo.corrected) -> ""
            else -> {
                _uiState.update { it.copy(undoCorrection = null) }
                return
            }
        }
        val deleteCount = undo.corrected.length + trailing.length
        ic.beginBatchEdit()
        ic.deleteSurroundingText(deleteCount, 0)
        ic.commitText("${undo.original}$trailing", 1)
        ic.endBatchEdit()
        val prevWord = extractPreviousWord(ic, undo.original)
        val prevTwo = extractPreviousTwoWords(ic, undo.original)
        recordPatternIfAllowed(undo.corrected, prevWord, prevTwo, acceptedDelta = 0, rejectedDelta = 1)
        recordPatternIfAllowed(undo.original, prevWord, prevTwo, acceptedDelta = 1, rejectedDelta = 0)
        _uiState.update { it.copy(undoCorrection = null) }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    fun onTextEditAction(action: TextEditAction) {
        val ic = inputConnectionProvider() ?: return
        val state = _uiState.value
        feedback.playKeyFeedback(
            view = rootViewProvider(),
            soundEnabled = state.settings.soundEnabled,
            hapticsEnabled = state.settings.hapticsEnabled,
            hapticStrength = state.settings.hapticStrength
        )

        fun sendNav(keyCode: Int) {
            if (state.isSelectingText) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT))
            } else {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            }
        }

        when (action) {
            TextEditAction.UNDO -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    ic.performContextMenuAction(android.R.id.undo)
                }
            }
            TextEditAction.REDO -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    ic.performContextMenuAction(android.R.id.redo)
                }
            }
            TextEditAction.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
            TextEditAction.COPY -> if (!state.editorContext.isPasswordOrSensitive) ic.performContextMenuAction(android.R.id.copy)
            TextEditAction.CUT -> if (!state.editorContext.isPasswordOrSensitive) ic.performContextMenuAction(android.R.id.cut)
            TextEditAction.PASTE -> if (!state.editorContext.isPasswordOrSensitive) ic.performContextMenuAction(android.R.id.paste)
            TextEditAction.MOVE_LEFT -> sendNav(KeyEvent.KEYCODE_DPAD_LEFT)
            TextEditAction.MOVE_RIGHT -> sendNav(KeyEvent.KEYCODE_DPAD_RIGHT)
            TextEditAction.MOVE_UP -> sendNav(KeyEvent.KEYCODE_DPAD_UP)
            TextEditAction.MOVE_DOWN -> sendNav(KeyEvent.KEYCODE_DPAD_DOWN)
            TextEditAction.MOVE_START -> sendNav(KeyEvent.KEYCODE_MOVE_HOME)
            TextEditAction.MOVE_END -> sendNav(KeyEvent.KEYCODE_MOVE_END)
            TextEditAction.TOGGLE_SELECT -> _uiState.update { it.copy(isSelectingText = !it.isSelectingText) }
        }
    }

    fun onEmojiSelected(emoji: String) {
        val state = _uiState.value
        lastSwipedWordLength = 0
        feedback.playKeyFeedback(
            view = rootViewProvider(),
            soundEnabled = state.settings.soundEnabled,
            hapticsEnabled = HapticCategory.EMOJI.isEnabledIn(state.settings),
            hapticStrength = state.settings.hapticStrength,
            sound = FeedbackController.KeySound.SPECIAL,
            soundVolume = state.settings.soundVolume,
            specialKeyFeedback = state.settings.specialKeyFeedback,
            hapticCategory = HapticCategory.EMOJI
        )
        commitDirectText(emoji)
        if (!state.editorContext.isPasswordOrSensitive) {
            scope.launch { repository.pushRecentEmoji(emoji) }
        }
    }

    fun onEmojiComboSelected(combo: String) {
        val state = _uiState.value
        lastSwipedWordLength = 0
        feedback.playKeyFeedback(
            view = rootViewProvider(),
            soundEnabled = state.settings.soundEnabled,
            hapticsEnabled = HapticCategory.EMOJI.isEnabledIn(state.settings),
            hapticStrength = state.settings.hapticStrength,
            sound = FeedbackController.KeySound.SPECIAL,
            soundVolume = state.settings.soundVolume,
            specialKeyFeedback = state.settings.specialKeyFeedback,
            hapticCategory = HapticCategory.EMOJI
        )
        commitDirectText(combo)
        if (!state.editorContext.isPasswordOrSensitive) {
            scope.launch { repository.recordEmojiCombo(combo) }
        }
    }

    fun setPreferredSkinTone(suffix: String) {
        scope.launch { repository.setPreferredSkinTone(suffix) }
    }

    fun recordEmojiSearch(query: String) {
        if (!_uiState.value.editorContext.isPasswordOrSensitive) {
            scope.launch { repository.pushEmojiSearch(query) }
        }
    }

    fun clearEmojiSearches() {
        scope.launch { repository.clearEmojiSearches() }
    }

    fun onEmojiWithContextSelected(emoji: String, contextKey: String, displayedList: List<String>) {
        val state = _uiState.value
        onEmojiSelected(emoji)
        if (!state.editorContext.isPasswordOrSensitive && state.settings.personalEmojiLearningEnabled) {
            scope.launch {
                repository.recordEmojiContextSelection(emoji, contextKey, displayedList)
            }
        }
    }

    fun setEmojiCategory(categoryId: String) {
        scope.launch { repository.updateLastEmojiCategory(categoryId) }
    }

    fun clearRecentEmojis() {
        ThreeTypeEmojiEngine.clearCache()
        scope.launch { repository.clearRecentEmojis() }
    }

    fun resetEmojiPersonalization() {
        ThreeTypeEmojiEngine.clearCache()
        scope.launch { repository.clearEmojiPersonalization(includeFavorites = false) }
    }

    fun setPerformanceTier(tier: PerformanceTier) {
        _uiState.update { if (it.performanceTier == tier) it else it.copy(performanceTier = tier) }
    }

    fun setLiveBlurSupported(supported: Boolean) {
        _uiState.update { if (it.liveBlurSupported == supported) it else it.copy(liveBlurSupported = supported) }
    }

    fun pauseBackgroundWork() {
        predictionGeneration.incrementAndGet()
        flushStatsIfNeeded(force = true)
    }

    fun toggleFavoriteEmoji(emoji: String) {
        scope.launch { repository.toggleFavoriteEmoji(emoji) }
    }

    fun onClipboardItemPaste(item: ClipboardItemEntity) {
        if (_uiState.value.editorContext.isPasswordOrSensitive) return
        lastSwipedWordLength = 0
        feedback.playKeyFeedback(
            view = rootViewProvider(),
            soundEnabled = _uiState.value.settings.soundEnabled,
            hapticsEnabled = _uiState.value.settings.hapticsEnabled,
            hapticStrength = _uiState.value.settings.hapticStrength
        )
        commitDirectText(item.content)
        scope.launch { repository.markClipboardUsed(item.id) }
        _uiState.update { it.copy(layoutMode = KeyboardLayoutMode.ALPHA) }
    }

    fun toggleClipboardPanel() {
        scope.launch { repository.purgeExpiredClipboard() }
        _uiState.update {
            val next = if (it.layoutMode == KeyboardLayoutMode.CLIPBOARD) KeyboardLayoutMode.ALPHA else KeyboardLayoutMode.CLIPBOARD
            it.copy(layoutMode = next, showLanguageMenu = false)
        }
    }

    fun onPasteSuggestionClick(item: ClipboardItemEntity) {
        if (_uiState.value.editorContext.isPasswordOrSensitive) return
        onClipboardItemPaste(item)
        dismissedPasteContent = item.content
        _uiState.update { it.copy(pasteSuggestion = null) }
    }

    fun onDismissPasteSuggestion() {
        dismissedPasteContent = _uiState.value.pasteSuggestion?.content
        _uiState.update { it.copy(pasteSuggestion = null) }
    }

    fun purgeExpiredClipboard() {
        scope.launch { repository.purgeExpiredClipboard() }
    }

    fun toggleTextEditPanel() {
        _uiState.update {
            val next = if (it.layoutMode == KeyboardLayoutMode.TEXT_EDIT) KeyboardLayoutMode.ALPHA else KeyboardLayoutMode.TEXT_EDIT
            it.copy(layoutMode = next, isSelectingText = false, showLanguageMenu = false)
        }
    }

    fun toggleEmojiPanel() {
        _uiState.update {
            val next = if (it.layoutMode == KeyboardLayoutMode.EMOJI) KeyboardLayoutMode.ALPHA else KeyboardLayoutMode.EMOJI
            it.copy(layoutMode = next, showLanguageMenu = false)
        }
    }

    fun toggleQuickSettingsPanel() {
        _uiState.update {
            val next = if (it.layoutMode == KeyboardLayoutMode.QUICK_SETTINGS) KeyboardLayoutMode.ALPHA else KeyboardLayoutMode.QUICK_SETTINGS
            it.copy(layoutMode = next, showLanguageMenu = false)
        }
    }

    fun setQuickToggle(key: String, value: Boolean) {
        scope.launch {
            if (key == "emoji_density_compact") {
                repository.updateEmojiDensityMode(
                    if (value) com.example.data.EmojiDensityMode.COMPACT
                    else com.example.data.EmojiDensityMode.COMFORTABLE
                )
            } else {
                repository.setToggle(key, value)
            }
        }
    }

    fun setQuickHeightScale(scale: Float) {
        scope.launch { repository.updateHeightScale(scale.coerceIn(0.85f, 1.25f)) }
    }

    fun setQuickAnimationMode(mode: com.example.data.AnimationMode) {
        scope.launch { repository.updateAnimationMode(mode) }
    }

    fun cycleThemePreset() {
        val presets = com.example.data.KeyboardThemePreset.entries
        val cur = _uiState.value.settings.activeThemePreset
        val next = presets[(presets.indexOf(cur) + 1) % presets.size]
        scope.launch { repository.applyThemePreset(next) }
    }

    fun onRemoveDuplicateWord() {
        val ic = inputConnectionProvider() ?: return
        val dup = _uiState.value.duplicateWord ?: return
        val before = ic.getTextBeforeCursor(96, 0)?.toString().orEmpty()
        val trailingSpaces = before.takeLastWhile { it.isWhitespace() }.length
        val trimmed = before.dropLast(trailingSpaces)
        if (!trimmed.endsWith(dup, ignoreCase = true)) {
            _uiState.update { it.copy(duplicateWord = null) }
            return
        }
        val beforeDup = trimmed.dropLast(dup.length)
        val spacesBetween = beforeDup.takeLastWhile { it.isWhitespace() }.length
        val deleteLen = dup.length + spacesBetween + trailingSpaces
        if (deleteLen > 0) {
            ic.beginBatchEdit()
            ic.deleteSurroundingText(deleteLen, 0)
            if (trailingSpaces > 0) ic.commitText(" ", 1)
            ic.endBatchEdit()
        }
        _uiState.update { it.copy(duplicateWord = null) }
        refreshSuggestions()
    }

    fun onBackspaceSwipeDeleteWord() {
        val ic = inputConnectionProvider() ?: return
        val state = _uiState.value
        if (!state.settings.backspaceSwipeDeleteEnabled) return
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        val trailingSpaces = before.takeLastWhile { it.isWhitespace() }.length
        val core = before.dropLast(trailingSpaces)
        val wordLen = core.takeLastWhile { isWordChar(it) }.length
        val delLen = if (wordLen > 0) trailingSpaces + wordLen else trailingSpaces.coerceAtLeast(1)
        ic.deleteSurroundingText(delLen, 0)
        feedback.playKeyFeedback(
            view = rootViewProvider(),
            soundEnabled = state.settings.soundEnabled,
            hapticsEnabled = HapticCategory.BACKSPACE.isEnabledIn(state.settings),
            hapticStrength = state.settings.hapticStrength,
            sound = FeedbackController.KeySound.DELETE,
            soundVolume = state.settings.soundVolume,
            specialKeyFeedback = state.settings.specialKeyFeedback,
            hapticCategory = HapticCategory.BACKSPACE
        )
        _uiState.update { it.copy(undoCorrection = null, duplicateWord = null) }
        refreshSuggestions(before.dropLast(delLen))
    }

    fun closeOverlayToAlpha() {
        _uiState.update { it.copy(layoutMode = KeyboardLayoutMode.ALPHA, isSelectingText = false, showLanguageMenu = false) }
    }

    fun toggleLanguageMenu(show: Boolean) {
        _uiState.update { it.copy(showLanguageMenu = show) }
    }

    fun selectLanguage(language: KeyboardLanguage) {
        scope.launch { repository.updateActiveLanguage(language) }
        _uiState.update {
            it.copy(
                layoutMode = KeyboardLayoutMode.ALPHA,
                banglaLayer = BanglaLayer.PRIMARY,
                shiftState = ShiftState.OFF,
                undoCorrection = null,
                showLanguageMenu = false
            )
        }
        updateAutoCapitalization()
    }

    fun triggerVoiceTyping() {
        if (!_uiState.value.settings.voiceTypingEnabled) return
        voiceController.toggleListening(_uiState.value.settings.activeLanguage)
    }

    fun cycleLanguageOrIme() {
        val enabled = _uiState.value.settings.enabledLanguages
        if (enabled.size > 1) {
            val idx = enabled.indexOf(_uiState.value.settings.activeLanguage)
            selectLanguage(enabled[(idx + 1) % enabled.size])
        } else {
            onSwitchSystemIme()
        }
    }

    fun switchToSystemIme() {
        _uiState.update { it.copy(showLanguageMenu = false) }
        onSwitchSystemIme()
    }

    fun openSettings() {
        _uiState.update { it.copy(showLanguageMenu = false) }
        onOpenSettings()
    }

    fun setOneHandedMode(mode: OneHandedMode) {
        scope.launch { repository.updateOneHandedMode(mode) }
    }

    fun setTabletLayoutMode(mode: TabletLayoutMode) {
        scope.launch { repository.updateTabletLayoutMode(mode) }
    }

    fun toggleOneHandedMode() {
        val next = when (_uiState.value.settings.oneHandedMode) {
            OneHandedMode.OFF -> OneHandedMode.RIGHT
            OneHandedMode.RIGHT -> OneHandedMode.LEFT
            OneHandedMode.LEFT -> OneHandedMode.OFF
        }
        setOneHandedMode(next)
    }

    fun toggleClipboardPin(item: ClipboardItemEntity) {
        scope.launch { repository.toggleClipboardPin(item.id, item.isPinned) }
    }

    fun setClipboardPinnedBatch(ids: List<Int>, pinned: Boolean) {
        scope.launch { repository.setClipboardPinnedBatch(ids, pinned) }
    }

    fun deleteClipboardItem(item: ClipboardItemEntity) {
        scope.launch { repository.deleteClipboardItem(item.id) }
    }

    fun deleteClipboardItems(ids: List<Int>) {
        scope.launch { repository.deleteClipboardItems(ids) }
    }

    fun clearUnpinnedClipboard() {
        scope.launch { repository.clearUnpinnedClipboard() }
    }

    fun deletePersonalPattern(id: Int) {
        scope.launch { repository.deletePersonalPattern(id) }
    }

    fun onSpaceDragStart() {
        cursorDragRemainder = 0f
        val state = _uiState.value
        feedback.playKeyFeedback(
            view = rootViewProvider(),
            soundEnabled = false,
            hapticsEnabled = HapticCategory.SPACEBAR.isEnabledIn(state.settings),
            hapticStrength = state.settings.hapticStrength * 0.72f,
            hapticCategory = HapticCategory.SPACEBAR
        )
        _uiState.update { it.copy(isCursorDragActive = true) }
    }

    fun onSpaceDragDelta(deltaPx: Float, stepPx: Float = 22f) {
        val ic = inputConnectionProvider() ?: return
        cursorDragRemainder += deltaPx
        val steps = (cursorDragRemainder / stepPx).toInt()
        if (steps != 0) {
            cursorDragRemainder -= steps * stepPx
            val keyCode = if (steps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
            repeat(kotlin.math.abs(steps).coerceAtMost(8)) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            }
        }
    }

    fun onSpaceDragEnd() {
        cursorDragRemainder = 0f
        _uiState.update { it.copy(isCursorDragActive = false) }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    fun onSystemClipboardChanged(text: String) {
        val state = _uiState.value
        if (!state.settings.clipboardHistoryEnabled) return
        if (state.editorContext.isPasswordOrSensitive) return
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > 8000) return
        scope.launch {
            repository.purgeExpiredClipboard()
            val added = repository.recordClipboardText(
                rawText = trimmed,
                maxItems = state.settings.clipboardMaxItems,
                retentionHours = state.settings.clipboardRetentionHours,
                allowRefreshTimestampIfDuplicate = false
            )
            val now = System.currentTimeMillis()
            val matching = _uiState.value.clipboardItems.firstOrNull { it.content == trimmed }
            if ((added || (matching != null && !com.example.data.ClipboardRetention.isExpired(matching, now))) &&
                trimmed != dismissedPasteContent
            ) {
                val previewItem = matching ?: ClipboardItemEntity(
                    content = trimmed,
                    isPinned = false,
                    createdAt = now,
                    lastUsedAt = now,
                    contentType = KeyflowRepository.classifyClipboardContent(trimmed),
                    expiresAtMillis = com.example.data.ClipboardRetention.expiresAtFor(now, state.settings.clipboardRetentionHours)
                )
                _uiState.update { cur ->
                    if (cur.editorContext.isPasswordOrSensitive) cur else cur.copy(pasteSuggestion = previewItem)
                }
            }
        }
    }

    fun release() {
        flushStatsIfNeeded(force = true)
        voiceController.stopListening()
        scope.cancel()
    }

    private fun handleShiftTap() {
        val now = System.currentTimeMillis()
        val current = _uiState.value.shiftState
        val allowCaps = _uiState.value.settings.capsLockEnabled
        val next = when {
            current == ShiftState.CAPS_LOCK -> ShiftState.OFF
            allowCaps && now - lastShiftTapTime < 340L && current == ShiftState.SHIFTED -> ShiftState.CAPS_LOCK
            current == ShiftState.SHIFTED -> ShiftState.OFF
            else -> ShiftState.SHIFTED
        }
        lastShiftTapTime = now
        _uiState.update { it.copy(shiftState = next) }
    }

    private fun handleStandardCharacter(output: String) {
        val ic = inputConnectionProvider() ?: return
        val state = _uiState.value
        val before = ic.getTextBeforeCursor(4, 0)?.toString().orEmpty()

        val allowSmartText = !state.editorContext.isPasswordOrSensitive &&
            state.editorContext.fieldType != InputFieldType.EMAIL &&
            state.editorContext.fieldType != InputFieldType.URL

        val (trimCount, smartOut) = SmartPunctuation.transform(
            input = output,
            textBeforeCursor = before,
            enabled = state.settings.smartPunctuationEnabled && allowSmartText
        )

        recordStatsIfAllowed(keystrokes = 1L)

        val isWordBoundaryPunct = smartOut in listOf(".", ",", "!", "?", ";", ":")
        if (isWordBoundaryPunct) {
            if (trimCount > 0) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(trimCount, 0)
                ic.commitText(smartOut, 1)
                ic.endBatchEdit()
            } else {
                maybeApplyWordFinalization(ic, smartOut)
            }
            _uiState.update {
                if (it.shiftState == ShiftState.SHIFTED) it.copy(shiftState = ShiftState.OFF) else it
            }
            if (smartOut in listOf(".", "!", "?")) {
                updateAutoCapitalization()
            }
            refreshSuggestions()
            return
        }

        val closingPair = SmartPunctuation.autoPairClosing(
            opening = output,
            textBeforeCursor = before,
            enabled = state.settings.autoPairBracketsEnabled && allowSmartText
        )
        if (closingPair != null && trimCount == 0 && output in listOf("(", "[", "{", "\"")) {
            val pairOpen = if (state.settings.smartPunctuationEnabled && output == "\"") "“" else output
            val pairClose = if (pairOpen == "“") "”" else closingPair
            ic.beginBatchEdit()
            ic.commitText("$pairOpen$pairClose", 1)
            ic.endBatchEdit()
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT))
            _uiState.update {
                val nextShift = if (it.shiftState == ShiftState.SHIFTED) ShiftState.OFF else it.shiftState
                it.copy(shiftState = nextShift, undoCorrection = null)
            }
            refreshSuggestions()
            return
        }

        ic.beginBatchEdit()
        if (trimCount > 0) ic.deleteSurroundingText(trimCount, 0)
        ic.commitText(smartOut, 1)
        ic.endBatchEdit()
        _uiState.update {
            val nextShift = if (it.shiftState == ShiftState.SHIFTED) ShiftState.OFF else it.shiftState
            it.copy(shiftState = nextShift, undoCorrection = null)
        }
        refreshSuggestions()
    }

    private fun handleBanglaCharacter(output: String) {
        val ic = inputConnectionProvider() ?: return
        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
        val lastChar = before.lastOrNull()
        val (deleteCount, toCommit) = BanglaConjunctEngine.resolveCommit(lastChar, output)
        if (toCommit.isEmpty() && deleteCount == 0) return

        ic.beginBatchEdit()
        if (deleteCount > 0) ic.deleteSurroundingText(deleteCount, 0)
        ic.commitText(toCommit, 1)
        ic.endBatchEdit()

        recordStatsIfAllowed(keystrokes = 1L)
        _uiState.update { it.copy(undoCorrection = null) }
        refreshSuggestions()
    }

    private fun handleSpace() {
        val ic = inputConnectionProvider() ?: return
        val state = _uiState.value
        val now = System.currentTimeMillis()
        val before = ic.getTextBeforeCursor(3, 0)?.toString().orEmpty()
        lastSwipedWordLength = 0

        val canDoubleSpace = state.settings.doubleSpacePeriodEnabled &&
            !state.editorContext.isPasswordOrSensitive &&
            state.editorContext.fieldType != InputFieldType.EMAIL &&
            state.editorContext.fieldType != InputFieldType.URL &&
            (now - lastSpaceTapTime) < 420L &&
            before.length >= 2 &&
            before.endsWith(" ") &&
            before[before.length - 2].isLetterOrDigit()

        if (canDoubleSpace) {
            val period = if (state.settings.activeLanguage == KeyboardLanguage.BANGLA) BanglaConjunctEngine.DARI else "."
            ic.beginBatchEdit()
            ic.deleteSurroundingText(1, 0)
            ic.commitText("$period ", 1)
            ic.endBatchEdit()
            lastSpaceTapTime = 0L
            updateAutoCapitalization()
            refreshSuggestions()
            return
        }

        lastSpaceTapTime = now
        maybeApplyWordFinalization(ic, " ")
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun maybeApplyWordFinalization(ic: InputConnection, suffix: String) {
        val state = _uiState.value
        val currentWord = extractWordBeforeCursor(ic)
        if (currentWord.isEmpty()) {
            ic.commitText(suffix, 1)
            return
        }

        val expanded = predictionEngine.checkReplacement(currentWord, replacements)
        if (expanded != null && !state.editorContext.isPasswordOrSensitive) {
            ic.beginBatchEdit()
            ic.deleteSurroundingText(currentWord.length, 0)
            ic.commitText("$expanded$suffix", 1)
            ic.endBatchEdit()
            recordStatsIfAllowed(words = 1L, snippets = 1L)
            _uiState.update { it.copy(undoCorrection = UndoCorrection(currentWord, expanded)) }
            return
        }

        val correction = state.pendingAutoCorrection
        val allowAutoCorrect = state.settings.autoCorrectionEnabled && state.editorContext.allowAutoCorrect
        if (allowAutoCorrect && correction != null && !correction.equals(currentWord, ignoreCase = false)) {
            ic.beginBatchEdit()
            ic.deleteSurroundingText(currentWord.length, 0)
            ic.commitText("$correction$suffix", 1)
            ic.endBatchEdit()
            learnWordIfAllowed(correction)
            recordStatsIfAllowed(words = 1L, corrections = 1L)
            _uiState.update {
                it.copy(
                    undoCorrection = UndoCorrection(currentWord, correction),
                    pendingAutoCorrection = null
                )
            }
            return
        }

        ic.commitText(suffix, 1)
        recordStatsIfAllowed(words = 1L)
        val snapshot = ic.getTextBeforeCursor(96, 0)?.toString().orEmpty()
        val prevWord = extractPreviousWordFrom(snapshot.dropLast(suffix.length), currentWord)
        val prevTwo = extractPreviousTwoWordsFrom(snapshot.dropLast(suffix.length), currentWord)
        learnWordIfAllowed(currentWord)
        recordPatternIfAllowed(currentWord, prevWord, prevTwo, acceptedDelta = 1, rejectedDelta = 0)
        lastAcceptedSuggestion = null
        _uiState.update { it.copy(undoCorrection = null, pendingAutoCorrection = null) }
    }

    private fun handleBackspace() {
        val ic = inputConnectionProvider() ?: return
        lastAcceptedSuggestion?.let { track ->
            scope.launch {
                val state = _uiState.value
                if (state.settings.personalizedLearningEnabled &&
                    state.editorContext.allowPersonalizedLearning &&
                    !state.editorContext.isPasswordOrSensitive
                ) {
                    repository.recordPersonalPattern(
                        contextKey = track.contextKey,
                        patternType = if (track.previousTwo.isNotEmpty()) "TRIGRAM" else "BIGRAM",
                        triggerKey = track.previousTwo.ifEmpty { track.previousWord },
                        suggestion = track.suggestion,
                        languageTag = track.languageTag,
                        acceptedDelta = 0,
                        rejectedDelta = 1
                    )
                }
            }
            lastAcceptedSuggestion = null
        }
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            lastSwipedWordLength = 0
        } else if (lastSwipedWordLength > 0) {
            // QuickPath whole-word delete
            ic.deleteSurroundingText(lastSwipedWordLength, 0)
            lastSwipedWordLength = 0
        } else {
            val before = ic.getTextBeforeCursor(32, 0)?.toString().orEmpty()
            val len = BanglaConjunctEngine.deleteLength(before)
            if (len > 0) ic.deleteSurroundingText(len, 0)
        }
        _uiState.update { it.copy(undoCorrection = null) }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun handleReturn() {
        val ic = inputConnectionProvider() ?: return
        val ctx = _uiState.value.editorContext
        val action = ctx.returnAction
        val isMultiLine = ctx.fieldType == InputFieldType.MULTI_LINE
        lastSwipedWordLength = 0

        if (isMultiLine || action == ReturnAction.NEW_LINE || action == ReturnAction.RETURN) {
            ic.commitText("\n", 1)
        } else {
            val handled = ic.performEditorAction(
                when (action) {
                    ReturnAction.GO -> EditorInfo.IME_ACTION_GO
                    ReturnAction.SEARCH -> EditorInfo.IME_ACTION_SEARCH
                    ReturnAction.SEND -> EditorInfo.IME_ACTION_SEND
                    ReturnAction.NEXT -> EditorInfo.IME_ACTION_NEXT
                    ReturnAction.DONE -> EditorInfo.IME_ACTION_DONE
                    ReturnAction.DIAL -> EditorInfo.IME_ACTION_DONE
                    else -> EditorInfo.IME_ACTION_UNSPECIFIED
                }
            )
            if (!handled) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        }
        _uiState.update { it.copy(undoCorrection = null, pendingAutoCorrection = null) }
        updateAutoCapitalization()
        refreshSuggestions()
    }

    private fun commitDirectText(text: String) {
        val ic = inputConnectionProvider() ?: return
        ic.commitText(text, 1)
        refreshSuggestions()
    }

    private fun updateAutoCapitalization() {
        val state = _uiState.value
        if (state.shiftState == ShiftState.CAPS_LOCK) return
        if (state.settings.activeLanguage != KeyboardLanguage.ENGLISH) {
            _uiState.update { it.copy(shiftState = ShiftState.OFF) }
            return
        }
        if (!state.settings.autoCapitalizationEnabled || !state.editorContext.allowAutoCapitalize) {
            _uiState.update { it.copy(shiftState = ShiftState.OFF) }
            return
        }
        val ic = inputConnectionProvider() ?: return
        val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        val shouldCap = before.isEmpty() ||
            before.endsWith("\n") ||
            Regex("""[.!?]\s+$""").containsMatchIn(before) ||
            (state.editorContext.autoCapitalizeWords && before.endsWith(" "))
        _uiState.update {
            it.copy(shiftState = if (shouldCap) ShiftState.SHIFTED else ShiftState.OFF)
        }
    }

    /**
     * Single-IPC snapshot refresh: fetches getTextBeforeCursor(96, 0) ONCE per event
     * instead of 3+ separate binder IPC calls per keystroke.
     */
    private fun refreshSuggestions(preloadedBefore: String? = null) {
        val state = _uiState.value
        if (!state.settings.predictiveTextEnabled || !state.editorContext.allowSuggestions) {
            _uiState.update {
                it.copy(
                    suggestions = emptyList(),
                    leftSuggestion = "",
                    middleSuggestion = "",
                    emojiSuggestions = emptyList(),
                    pendingAutoCorrection = null,
                    currentWord = "",
                    duplicateWord = null,
                    inlineHint = null,
                    pasteSuggestion = if (it.editorContext.isPasswordOrSensitive) null else it.pasteSuggestion
                )
            }
            return
        }
        val before = preloadedBefore ?: inputConnectionProvider()?.getTextBeforeCursor(128, 0)?.toString().orEmpty()
        val currentWord = extractWordFrom(before)
        val previousWord = extractPreviousWordFrom(before, currentWord)
        val previousTwoWords = extractPreviousTwoWordsFrom(before, currentWord)
        val gen = predictionGeneration.incrementAndGet()
        val snapSettings = state.settings
        val snapContext = state.editorContext
        val snapPersonal = personalWords
        val snapReplacements = replacements
        val snapLearned = learnedWords
        val snapPatterns = personalPatterns

        scope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val duplicate = if (!snapContext.isPasswordOrSensitive && snapSettings.duplicateWordDetectionEnabled) {
                SmartPunctuation.detectDuplicateWord(before, enabled = true)
            } else null

            val result = predictionEngine.predict(
                language = snapSettings.activeLanguage,
                currentWord = currentWord,
                previousWord = previousWord,
                personalWords = snapPersonal,
                replacements = snapReplacements,
                learnedWords = snapLearned,
                enableAutoCorrect = snapSettings.autoCorrectionEnabled && snapContext.allowAutoCorrect,
                enableEmojiSuggestion = snapSettings.emojiSuggestionsEnabled,
                previousTwoWords = previousTwoWords,
                writingContext = snapContext.writingContext,
                personalPatterns = snapPatterns,
                sentenceBeforeCursor = before
            )

            val parsedEmojiCtx = ThreeTypeEmojiEngine.parseContext(
                sentenceBeforeCursor = before,
                currentWord = currentWord,
                isBanglaContext = snapSettings.activeLanguage == KeyboardLanguage.BANGLA
            )
            val threeType = if (snapSettings.emojiSuggestionsEnabled && !snapContext.isPasswordOrSensitive) {
                ThreeTypeEmojiEngine.analyzeParsed(parsedEmojiCtx, snapSettings)
            } else ThreeTypeEmojiSuggestions.DEFAULT

            val combos = EmojiSenseEngine.suggestCombinations(
                sentenceBeforeCursor = before,
                currentWord = currentWord,
                learnedCombos = snapSettings.frequentCombos(8),
                isBanglaContext = parsedEmojiCtx.isBangla
            )

            // Discard stale prediction if a newer keystroke arrived while computing
            if (predictionGeneration.get() != gen) return@launch

            val candidateHint = listOf(result.leftSuggestion, result.middleSuggestion).firstOrNull {
                it.isNotBlank() && it.lowercase().startsWith(currentWord.lowercase()) && !it.equals(currentWord, ignoreCase = true)
            }
            val inlineHint = if (snapSettings.inlinePredictionsEnabled && currentWord.length >= 2) {
                candidateHint
            } else null

            _uiState.update {
                if (predictionGeneration.get() != gen) it else it.copy(
                    suggestions = result.suggestions,
                    leftSuggestion = result.leftSuggestion,
                    middleSuggestion = result.middleSuggestion,
                    emojiSuggestions = result.emojiSuggestions,
                    threeTypeEmojiSuggestions = threeType,
                    suggestedEmojiCombos = combos,
                    pendingAutoCorrection = result.autoCorrection,
                    currentWord = currentWord,
                    duplicateWord = duplicate,
                    inlineHint = inlineHint
                )
            }
        }
    }

    private fun extractWordBeforeCursor(ic: InputConnection): String {
        val before = ic.getTextBeforeCursor(48, 0)?.toString().orEmpty()
        return extractWordFrom(before)
    }

    private fun extractWordFrom(before: String): String {
        if (before.isEmpty()) return ""
        var i = before.length - 1
        while (i >= 0 && isWordChar(before[i])) i--
        return before.substring(i + 1)
    }

    private fun extractPreviousWord(ic: InputConnection, currentWord: String): String {
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        return extractPreviousWordFrom(before, currentWord)
    }

    private fun extractPreviousWordFrom(before: String, currentWord: String): String {
        val trimmed = before.dropLast(currentWord.length).trimEnd()
        if (trimmed.isEmpty()) return ""
        var i = trimmed.length - 1
        while (i >= 0 && isWordChar(trimmed[i])) i--
        return trimmed.substring(i + 1)
    }

    private fun extractPreviousTwoWords(ic: InputConnection, currentWord: String): String {
        val before = ic.getTextBeforeCursor(96, 0)?.toString().orEmpty()
        return extractPreviousTwoWordsFrom(before, currentWord)
    }

    private fun extractPreviousTwoWordsFrom(before: String, currentWord: String): String {
        val beforeCurrent = before.dropLast(currentWord.length).trimEnd()
        if (beforeCurrent.isEmpty()) return ""
        val last = beforeCurrent.takeLastWhile { isWordChar(it) }
        if (last.isEmpty()) return ""
        val beforeLast = beforeCurrent.dropLast(last.length).trimEnd()
        if (beforeLast.isEmpty()) return ""
        val secondLast = beforeLast.takeLastWhile { isWordChar(it) }
        if (secondLast.isEmpty()) return ""
        return "$secondLast $last"
    }

    private fun recordStatsIfAllowed(
        keystrokes: Long = 0L,
        words: Long = 0L,
        corrections: Long = 0L,
        snippets: Long = 0L
    ) {
        if (_uiState.value.editorContext.isPasswordOrSensitive) return
        pendingKeystrokesStat += keystrokes
        pendingWordsStat += words
        pendingCorrectionsStat += corrections
        pendingSnippetsStat += snippets
        flushStatsIfNeeded(force = false)
    }

    private fun flushStatsIfNeeded(force: Boolean) {
        val k = pendingKeystrokesStat
        val w = pendingWordsStat
        val c = pendingCorrectionsStat
        val s = pendingSnippetsStat
        if (k == 0L && w == 0L && c == 0L && s == 0L) return
        val now = System.currentTimeMillis()
        if (!force && (k + w + c + s) < 12L && (now - lastStatsFlushMs) < 5000L) return
        pendingKeystrokesStat = 0L
        pendingWordsStat = 0L
        pendingCorrectionsStat = 0L
        pendingSnippetsStat = 0L
        lastStatsFlushMs = now
        scope.launch {
            repository.incrementTypingStats(keystrokes = k, words = w, corrections = c, snippets = s)
        }
    }

    private fun isWordChar(ch: Char): Boolean {
        return ch.isLetterOrDigit() || ch == '\'' || ch in '\u0980'..'\u09FF'
    }

    private fun isEmojiString(s: String): Boolean {
        return s.isNotEmpty() && s.any { Character.getType(it) == Character.OTHER_SYMBOL.toInt() || Character.isSurrogate(it) }
    }

    private fun learnWordIfAllowed(word: String) {
        val state = _uiState.value
        if (!state.settings.personalizedLearningEnabled) return
        if (!state.editorContext.allowPersonalizedLearning) return
        if (state.editorContext.isPasswordOrSensitive) return
        val cleaned = word.trim()
        if (cleaned.length < 2 || cleaned.any { it.isDigit() }) return
        scope.launch {
            repository.incrementLearnedWord(cleaned, state.settings.activeLanguage.code)
        }
    }

    private fun recordPatternIfAllowed(
        word: String,
        previousWord: String,
        previousTwo: String,
        acceptedDelta: Int,
        rejectedDelta: Int
    ) {
        val state = _uiState.value
        if (!state.settings.personalizedLearningEnabled) return
        if (!state.editorContext.allowPersonalizedLearning) return
        if (state.editorContext.isPasswordOrSensitive) return
        val cleaned = word.trim()
        if (cleaned.length < 2 || cleaned.any { it.isDigit() }) return
        val ctxKey = state.editorContext.writingContext.name
        val langTag = PersonalIntelligenceEngine.detectLanguageTag(cleaned, previousWord)
        scope.launch {
            if (cleaned.contains(' ')) {
                repository.recordPersonalPattern(
                    contextKey = ctxKey,
                    patternType = "PHRASE",
                    triggerKey = previousTwo.ifEmpty { previousWord },
                    suggestion = cleaned,
                    languageTag = langTag,
                    acceptedDelta = acceptedDelta,
                    rejectedDelta = rejectedDelta
                )
                return@launch
            }
            repository.recordPersonalPattern(
                contextKey = ctxKey,
                patternType = "UNIGRAM",
                triggerKey = "",
                suggestion = cleaned,
                languageTag = langTag,
                acceptedDelta = acceptedDelta,
                rejectedDelta = rejectedDelta
            )
            if (previousWord.isNotEmpty()) {
                repository.recordPersonalPattern(
                    contextKey = ctxKey,
                    patternType = "BIGRAM",
                    triggerKey = previousWord,
                    suggestion = cleaned,
                    languageTag = langTag,
                    acceptedDelta = acceptedDelta,
                    rejectedDelta = rejectedDelta
                )
            }
            if (previousTwo.isNotEmpty()) {
                repository.recordPersonalPattern(
                    contextKey = ctxKey,
                    patternType = "TRIGRAM",
                    triggerKey = previousTwo,
                    suggestion = cleaned,
                    languageTag = langTag,
                    acceptedDelta = acceptedDelta,
                    rejectedDelta = rejectedDelta
                )
            }
        }
    }
}
