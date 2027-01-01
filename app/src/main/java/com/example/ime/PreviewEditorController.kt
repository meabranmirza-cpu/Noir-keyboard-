package com.example.ime

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.data.BanglaLayer
import com.example.data.ClipboardItemEntity
import com.example.data.EditorContext
import com.example.data.InputFieldType
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardSettings
import com.example.data.LearnedWordEntity
import com.example.data.PersonalWordEntity
import com.example.data.ReturnAction
import com.example.data.ShiftState
import com.example.data.TextReplacementEntity
import com.example.data.UserPatternEntity
import com.example.data.WritingContextKey
import com.example.ime.ui.TextEditAction

/**
 * Dedicated local input controller for the interactive keyboard preview text editor.
 * Mirrors KeyboardController behaviour exactly using a real TextFieldValue (cursor, selection,
 * undo/redo stack, copy/cut/paste, QuickPath swipe, Bangla conjuncts, smart punctuation,
 * autocorrect with undo, double-space period, text replacement) WITHOUT ever touching any
 * external app's InputConnection.
 */
class PreviewEditorController(
    initialFieldType: InputFieldType = InputFieldType.TEXT
) {
    private val predictionEngine = PredictionEngine()

    var textValue by mutableStateOf(TextFieldValue(""))
        private set

    var fieldType by mutableStateOf(initialFieldType)
        private set

    var layoutMode by mutableStateOf(
        when (initialFieldType) {
            InputFieldType.PHONE,
            InputFieldType.NUMBER,
            InputFieldType.DECIMAL,
            InputFieldType.PIN,
            InputFieldType.DATE_TIME -> KeyboardLayoutMode.NUMBER_PAD
            else -> KeyboardLayoutMode.ALPHA
        }
    )
        private set

    var shiftState by mutableStateOf(ShiftState.SHIFTED)
        private set

    var banglaLayer by mutableStateOf(BanglaLayer.PRIMARY)
        private set

    var activeLanguage by mutableStateOf(KeyboardLanguage.ENGLISH)
        private set

    var undoCorrection by mutableStateOf<UndoCorrection?>(null)
        private set

    var isSelectingText by mutableStateOf(false)
        private set

    var isCursorDragActive by mutableStateOf(false)
        private set

    var showLanguageMenu by mutableStateOf(false)
        private set

    var suggestions by mutableStateOf(listOf("I", "The", "How"))
        private set

    var leftSuggestion by mutableStateOf("I")
        private set

    var middleSuggestion by mutableStateOf("The")
        private set

    var emojiSuggestions by mutableStateOf(listOf("😊", "✨", "👍"))
        private set

    var threeTypeEmojiSuggestions by mutableStateOf(ThreeTypeEmojiSuggestions.DEFAULT)
        private set

    var suggestedEmojiCombos by mutableStateOf(EmojiSenseEngine.defaultCombinations.take(8))
        private set

    var pasteSuggestion by mutableStateOf<ClipboardItemEntity?>(null)
        private set

    var inlineHint by mutableStateOf<String?>(null)
        private set

    var duplicateWord by mutableStateOf<String?>(null)
        private set

    private var pendingAutoCorrection: String? = null
    private var lastShiftTapTime = 0L
    private var lastSpaceTapTime = 0L
    private var lastSwipedLength = 0
    private var cursorDragRemainder = 0f

    private val undoHistory = ArrayDeque<TextFieldValue>()
    private val redoHistory = ArrayDeque<TextFieldValue>()

    private var localClipboardBuffer: String = ""
    private var currentSettings: KeyboardSettings = KeyboardSettings()
    private var personalWords: List<PersonalWordEntity> = emptyList()
    private var replacements: List<TextReplacementEntity> = emptyList()
    private var learnedWords: List<LearnedWordEntity> = emptyList()
    private var personalPatterns: List<UserPatternEntity> = emptyList()

    fun syncConfig(
        settings: KeyboardSettings,
        personalWords: List<PersonalWordEntity> = emptyList(),
        replacements: List<TextReplacementEntity> = emptyList(),
        learnedWords: List<LearnedWordEntity> = emptyList(),
        personalPatterns: List<UserPatternEntity> = emptyList()
    ) {
        this.currentSettings = settings
        this.personalWords = personalWords
        this.replacements = replacements
        this.learnedWords = learnedWords
        this.personalPatterns = personalPatterns
        if (activeLanguage !in settings.enabledLanguages) {
            activeLanguage = settings.enabledLanguages.firstOrNull() ?: KeyboardLanguage.ENGLISH
        }
        refreshSuggestions()
    }

    fun updateFieldValueFromEditor(newValue: TextFieldValue) {
        textValue = newValue
        lastSwipedLength = 0
        updateAutoCap()
        refreshSuggestions()
    }

    fun setEditorFieldType(type: InputFieldType) {
        fieldType = type
        layoutMode = when (type) {
            InputFieldType.NUMBER,
            InputFieldType.PHONE,
            InputFieldType.DECIMAL,
            InputFieldType.PIN,
            InputFieldType.DATE_TIME -> KeyboardLayoutMode.NUMBER_PAD
            else -> KeyboardLayoutMode.ALPHA
        }
        undoCorrection = null
        lastSwipedLength = 0
        updateAutoCap()
        refreshSuggestions()
    }

    fun clearText() {
        pushUndoSnapshot()
        textValue = TextFieldValue("")
        undoCorrection = null
        lastSwipedLength = 0
        updateAutoCap()
        refreshSuggestions()
    }

    fun toUiState(
        settings: KeyboardSettings,
        clipboardItems: List<ClipboardItemEntity>
    ): KeyboardUiState {
        val isSensitive = fieldType == InputFieldType.PASSWORD ||
            fieldType == InputFieldType.VISIBLE_PASSWORD ||
            fieldType == InputFieldType.PIN
        val ctx = EditorContext(
            fieldType = fieldType,
            returnAction = when (fieldType) {
                InputFieldType.EMAIL -> ReturnAction.NEXT
                InputFieldType.URL -> ReturnAction.GO
                InputFieldType.SEARCH, InputFieldType.WEB_SEARCH -> ReturnAction.SEARCH
                InputFieldType.PHONE -> ReturnAction.DIAL
                else -> ReturnAction.RETURN
            },
            isPasswordOrSensitive = isSensitive,
            allowSuggestions = !isSensitive && fieldType in setOf(InputFieldType.TEXT, InputFieldType.MULTI_LINE, InputFieldType.SEARCH, InputFieldType.WEB_SEARCH),
            allowAutoCapitalize = !isSensitive && fieldType in setOf(InputFieldType.TEXT, InputFieldType.MULTI_LINE, InputFieldType.PERSON_NAME),
            autoCapitalizeWords = fieldType == InputFieldType.PERSON_NAME,
            allowAutoCorrect = !isSensitive && fieldType in setOf(InputFieldType.TEXT, InputFieldType.MULTI_LINE),
            allowPersonalizedLearning = false,
            writingContext = when (fieldType) {
                InputFieldType.EMAIL -> WritingContextKey.EMAIL
                InputFieldType.SEARCH, InputFieldType.WEB_SEARCH -> WritingContextKey.SEARCH
                InputFieldType.MULTI_LINE -> WritingContextKey.NOTE
                else -> WritingContextKey.GENERAL
            }
        )
        return KeyboardUiState(
            settings = settings.copy(activeLanguage = activeLanguage),
            editorContext = ctx,
            layoutMode = layoutMode,
            shiftState = shiftState,
            banglaLayer = banglaLayer,
            suggestions = suggestions,
            leftSuggestion = leftSuggestion,
            middleSuggestion = middleSuggestion,
            emojiSuggestions = emojiSuggestions,
            threeTypeEmojiSuggestions = threeTypeEmojiSuggestions,
            suggestedEmojiCombos = suggestedEmojiCombos,
            pasteSuggestion = if (isSensitive) null else pasteSuggestion,
            inlineHint = inlineHint,
            pendingAutoCorrection = pendingAutoCorrection,
            undoCorrection = undoCorrection,
            duplicateWord = duplicateWord,
            currentWord = currentWordBeforeCursor(),
            clipboardItems = clipboardItems,
            personalPatterns = personalPatterns,
            isCursorDragActive = isCursorDragActive,
            isSelectingText = isSelectingText,
            showLanguageMenu = showLanguageMenu
        )
    }

    fun onKeyPress(key: KeySpec) {
        when (key.type) {
            KeyType.SHIFT -> handleShiftTap()
            KeyType.BANGLA_LAYER_SWITCH -> {
                banglaLayer = if (banglaLayer == BanglaLayer.PRIMARY) BanglaLayer.SHIFTED else BanglaLayer.PRIMARY
            }
            KeyType.BACKSPACE -> handleBackspace()
            KeyType.SPACE -> handleSpace()
            KeyType.RETURN -> {
                lastSwipedLength = 0
                undoCorrection = null
                insertAtCursor("\n")
                updateAutoCap()
                refreshSuggestions()
            }
            KeyType.MODE_SWITCH -> {
                lastSwipedLength = 0
                layoutMode = when (key.targetMode) {
                    "NUMBERS" -> KeyboardLayoutMode.NUMBERS
                    "SYMBOLS" -> KeyboardLayoutMode.SYMBOLS
                    else -> KeyboardLayoutMode.ALPHA
                }
                showLanguageMenu = false
            }
            KeyType.GLOBE -> cycleLanguage()
            KeyType.EMOJI -> toggleEmoji()
            KeyType.DOT_COM -> {
                lastSwipedLength = 0
                insertAtCursor(key.output)
            }
            KeyType.BANGLA_HASANTA -> {
                lastSwipedLength = 0
                handleBanglaChar(key.output)
            }
            KeyType.CHAR -> {
                lastSwipedLength = 0
                if (activeLanguage == KeyboardLanguage.BANGLA && layoutMode == KeyboardLayoutMode.ALPHA) {
                    handleBanglaChar(key.output)
                } else {
                    handleStandardChar(key.output)
                }
            }
            KeyType.MIC -> Unit
        }
    }

    fun onAlternateSelected(text: String) {
        lastSwipedLength = 0
        if (activeLanguage == KeyboardLanguage.BANGLA && layoutMode == KeyboardLayoutMode.ALPHA) {
            handleBanglaChar(text)
        } else {
            handleStandardChar(text)
        }
    }

    fun onSwipeTrailCompleted(points: List<NormalizedPoint>) {
        if (!currentSettings.swipeTypingEnabled || activeLanguage != KeyboardLanguage.ENGLISH || layoutMode != KeyboardLayoutMode.ALPHA) return
        val matches = QuickPathEngine.decode(points, personalWords, learnedWords)
        val raw = matches.firstOrNull() ?: return
        val word = when (shiftState) {
            ShiftState.CAPS_LOCK -> raw.uppercase()
            ShiftState.SHIFTED -> raw.replaceFirstChar { it.uppercaseChar() }
            ShiftState.OFF -> raw
        }
        val before = textBeforeCursor()
        val needsSpace = before.isNotEmpty() && !before.last().isWhitespace()
        val commit = if (needsSpace) " $word " else "$word "
        insertAtCursor(commit)
        lastSwipedLength = commit.length
        if (shiftState == ShiftState.SHIFTED) shiftState = ShiftState.OFF
        suggestions = matches.take(3)
        leftSuggestion = matches.getOrNull(0).orEmpty()
        middleSuggestion = matches.getOrNull(1).orEmpty()
        undoCorrection = null
    }

    fun onSuggestionSelected(suggestion: String) {
        lastSwipedLength = 0
        val current = currentWordBeforeCursor()
        val isEmoji = suggestion.any { Character.getType(it) == Character.OTHER_SYMBOL.toInt() || Character.isSurrogate(it) }
        if (isEmoji) {
            insertAtCursor("$suggestion ")
        } else {
            replaceBeforeCursor(current.length, "$suggestion ")
        }
        undoCorrection = null
        updateAutoCap()
        refreshSuggestions()
    }

    fun onUndoAutoCorrection() {
        val undo = undoCorrection ?: return
        val before = textBeforeCursor()
        val trailing = when {
            before.endsWith("${undo.corrected} ") -> " "
            before.endsWith("${undo.corrected}.") -> "."
            before.endsWith("${undo.corrected},") -> ","
            before.endsWith("${undo.corrected}!") -> "!"
            before.endsWith("${undo.corrected}?") -> "?"
            before.endsWith(undo.corrected) -> ""
            else -> {
                undoCorrection = null
                return
            }
        }
        replaceBeforeCursor(undo.corrected.length + trailing.length, "${undo.original}$trailing")
        undoCorrection = null
        updateAutoCap()
        refreshSuggestions()
    }

    fun onEmojiSelected(emoji: String) {
        lastSwipedLength = 0
        insertAtCursor(emoji)
    }

    fun onClipboardPaste(item: ClipboardItemEntity) {
        if (isSensitiveField()) return
        lastSwipedLength = 0
        insertAtCursor(item.content)
        pasteSuggestion = null
        layoutMode = KeyboardLayoutMode.ALPHA
    }

    fun onDismissPasteSuggestion() {
        pasteSuggestion = null
    }

    fun setDetectedClipboardPreview(item: ClipboardItemEntity?) {
        if (isSensitiveField()) {
            pasteSuggestion = null
            return
        }
        pasteSuggestion = item
    }

    private fun isSensitiveField(): Boolean {
        return fieldType == InputFieldType.PASSWORD ||
            fieldType == InputFieldType.VISIBLE_PASSWORD ||
            fieldType == InputFieldType.PIN
    }

    fun onTextEditAction(
        action: TextEditAction,
        systemClipboardText: String? = null,
        onWriteClipboard: (String) -> Unit = {}
    ) {
        val t = textValue.text
        val start = textValue.selection.min.coerceIn(0, t.length)
        val end = textValue.selection.max.coerceIn(0, t.length)

        when (action) {
            TextEditAction.UNDO -> if (undoHistory.isNotEmpty()) {
                redoHistory.addLast(textValue)
                textValue = undoHistory.removeLast()
                refreshSuggestions()
            }
            TextEditAction.REDO -> if (redoHistory.isNotEmpty()) {
                undoHistory.addLast(textValue)
                textValue = redoHistory.removeLast()
                refreshSuggestions()
            }
            TextEditAction.SELECT_ALL -> textValue = textValue.copy(selection = TextRange(0, t.length))
            TextEditAction.COPY -> {
                if (end > start && !isSensitiveField()) {
                    val copied = t.substring(start, end)
                    localClipboardBuffer = copied
                    onWriteClipboard(copied)
                }
            }
            TextEditAction.CUT -> {
                if (end > start && !isSensitiveField()) {
                    val cut = t.substring(start, end)
                    localClipboardBuffer = cut
                    onWriteClipboard(cut)
                    insertAtCursor("")
                }
            }
            TextEditAction.PASTE -> {
                if (!isSensitiveField()) {
                    val pasteText = systemClipboardText?.takeIf { it.isNotEmpty() } ?: localClipboardBuffer
                    if (pasteText.isNotEmpty()) insertAtCursor(pasteText)
                }
            }
            TextEditAction.TOGGLE_SELECT -> isSelectingText = !isSelectingText
            TextEditAction.MOVE_LEFT -> moveCursorGrapheme(-1)
            TextEditAction.MOVE_RIGHT -> moveCursorGrapheme(1)
            TextEditAction.MOVE_START -> {
                val newSel = if (isSelectingText) TextRange(textValue.selection.start, 0) else TextRange(0)
                textValue = textValue.copy(selection = newSel)
            }
            TextEditAction.MOVE_END -> {
                val newSel = if (isSelectingText) TextRange(textValue.selection.start, t.length) else TextRange(t.length)
                textValue = textValue.copy(selection = newSel)
            }
            TextEditAction.MOVE_UP, TextEditAction.MOVE_DOWN -> Unit
        }
    }

    fun toggleEmoji() {
        layoutMode = if (layoutMode == KeyboardLayoutMode.EMOJI) KeyboardLayoutMode.ALPHA else KeyboardLayoutMode.EMOJI
        showLanguageMenu = false
    }

    fun toggleClipboard() {
        layoutMode = if (layoutMode == KeyboardLayoutMode.CLIPBOARD) KeyboardLayoutMode.ALPHA else KeyboardLayoutMode.CLIPBOARD
        showLanguageMenu = false
    }

    fun toggleTextEdit() {
        layoutMode = if (layoutMode == KeyboardLayoutMode.TEXT_EDIT) KeyboardLayoutMode.ALPHA else KeyboardLayoutMode.TEXT_EDIT
        isSelectingText = false
        showLanguageMenu = false
    }

    fun toggleQuickSettings() {
        layoutMode = if (layoutMode == KeyboardLayoutMode.QUICK_SETTINGS) KeyboardLayoutMode.ALPHA else KeyboardLayoutMode.QUICK_SETTINGS
        showLanguageMenu = false
    }

    fun onRemoveDuplicateWord() {
        val dup = duplicateWord ?: return
        val before = textBeforeCursor()
        val trailingSpaces = before.takeLastWhile { it.isWhitespace() }.length
        val trimmed = before.dropLast(trailingSpaces)
        if (!trimmed.endsWith(dup, ignoreCase = true)) {
            duplicateWord = null
            return
        }
        val beforeDup = trimmed.dropLast(dup.length)
        val spacesBetween = beforeDup.takeLastWhile { it.isWhitespace() }.length
        val deleteLen = dup.length + spacesBetween + trailingSpaces
        if (deleteLen > 0) {
            replaceBeforeCursor(deleteLen, if (trailingSpaces > 0) " " else "")
        }
        duplicateWord = null
        refreshSuggestions()
    }

    fun onBackspaceSwipeDeleteWord() {
        if (!currentSettings.backspaceSwipeDeleteEnabled) return
        val before = textBeforeCursor()
        if (before.isEmpty()) return
        val trailingSpaces = before.takeLastWhile { it.isWhitespace() }.length
        val core = before.dropLast(trailingSpaces)
        val wordLen = core.takeLastWhile { it.isLetterOrDigit() || it == '\'' || it in '\u0980'..'\u09FF' }.length
        val delLen = if (wordLen > 0) trailingSpaces + wordLen else trailingSpaces.coerceAtLeast(1)
        replaceBeforeCursor(delLen, "")
        undoCorrection = null
        duplicateWord = null
        refreshSuggestions()
    }

    fun closeOverlay() {
        layoutMode = KeyboardLayoutMode.ALPHA
        isSelectingText = false
        showLanguageMenu = false
    }

    fun setLanguageMenuVisible(visible: Boolean) {
        showLanguageMenu = visible
    }

    fun selectLanguage(lang: KeyboardLanguage) {
        activeLanguage = lang
        layoutMode = KeyboardLayoutMode.ALPHA
        banglaLayer = BanglaLayer.PRIMARY
        showLanguageMenu = false
        undoCorrection = null
        updateAutoCap()
        refreshSuggestions()
    }

    fun cycleLanguage() {
        val enabled = currentSettings.enabledLanguages
        if (enabled.size > 1) {
            val idx = enabled.indexOf(activeLanguage)
            selectLanguage(enabled[(idx + 1) % enabled.size])
        } else {
            showLanguageMenu = true
        }
    }

    fun onSpaceDragStart() {
        cursorDragRemainder = 0f
        isCursorDragActive = true
    }

    fun onSpaceDragDelta(deltaPx: Float, stepPx: Float = 22f) {
        cursorDragRemainder += deltaPx
        val steps = (cursorDragRemainder / stepPx).toInt()
        if (steps != 0) {
            cursorDragRemainder -= steps * stepPx
            moveCursorGrapheme(steps.coerceIn(-6, 6))
        }
    }

    fun onSpaceDragEnd() {
        cursorDragRemainder = 0f
        isCursorDragActive = false
        updateAutoCap()
        refreshSuggestions()
    }

    private fun handleShiftTap() {
        val now = System.currentTimeMillis()
        shiftState = when {
            shiftState == ShiftState.CAPS_LOCK -> ShiftState.OFF
            currentSettings.capsLockEnabled && now - lastShiftTapTime < 340L && shiftState == ShiftState.SHIFTED -> ShiftState.CAPS_LOCK
            shiftState == ShiftState.SHIFTED -> ShiftState.OFF
            else -> ShiftState.SHIFTED
        }
        lastShiftTapTime = now
    }

    private fun handleStandardChar(output: String) {
        val before = textBeforeCursor()
        val allowSmartText = !isSensitiveField() &&
            fieldType != InputFieldType.EMAIL &&
            fieldType != InputFieldType.URL
        val (trimCount, smartOut) = SmartPunctuation.transform(
            input = output,
            textBeforeCursor = before,
            enabled = currentSettings.smartPunctuationEnabled && allowSmartText
        )
        val isBoundary = smartOut in listOf(".", ",", "!", "?", ";", ":")
        if (isBoundary) {
            if (trimCount > 0) {
                replaceBeforeCursor(trimCount, smartOut)
            } else {
                finalizeWordAndInsert(smartOut)
            }
            if (shiftState == ShiftState.SHIFTED) shiftState = ShiftState.OFF
            if (smartOut in listOf(".", "!", "?")) updateAutoCap()
        } else {
            val closingPair = SmartPunctuation.autoPairClosing(
                opening = output,
                textBeforeCursor = before,
                enabled = currentSettings.autoPairBracketsEnabled && allowSmartText
            )
            if (closingPair != null && trimCount == 0 && output in listOf("(", "[", "{", "\"")) {
                val pairOpen = if (currentSettings.smartPunctuationEnabled && output == "\"") "“" else output
                val pairClose = if (pairOpen == "“") "”" else closingPair
                insertAtCursor("$pairOpen$pairClose")
                moveCursorGrapheme(-1)
            } else {
                replaceBeforeCursor(trimCount, smartOut)
            }
            if (shiftState == ShiftState.SHIFTED) shiftState = ShiftState.OFF
            undoCorrection = null
        }
        refreshSuggestions()
    }

    private fun handleBanglaChar(output: String) {
        val before = textBeforeCursor()
        val (del, commit) = BanglaConjunctEngine.resolveCommit(before.lastOrNull(), output)
        if (del == 0 && commit.isEmpty()) return
        replaceBeforeCursor(del, commit)
        undoCorrection = null
        refreshSuggestions()
    }

    private fun handleSpace() {
        val now = System.currentTimeMillis()
        val before = textBeforeCursor()
        lastSwipedLength = 0

        val canDoubleSpace = currentSettings.doubleSpacePeriodEnabled &&
            !isSensitiveField() &&
            fieldType != InputFieldType.EMAIL &&
            fieldType != InputFieldType.URL &&
            (now - lastSpaceTapTime) < 420L &&
            before.length >= 2 &&
            before.endsWith(" ") &&
            before[before.length - 2].isLetterOrDigit()

        if (canDoubleSpace) {
            val period = if (activeLanguage == KeyboardLanguage.BANGLA) BanglaConjunctEngine.DARI else "."
            replaceBeforeCursor(1, "$period ")
            lastSpaceTapTime = 0L
            updateAutoCap()
            refreshSuggestions()
            return
        }

        lastSpaceTapTime = now
        finalizeWordAndInsert(" ")
        updateAutoCap()
        refreshSuggestions()
    }

    private fun finalizeWordAndInsert(suffix: String) {
        val current = currentWordBeforeCursor()
        if (current.isEmpty()) {
            insertAtCursor(suffix)
            return
        }
        val expanded = predictionEngine.checkReplacement(current, replacements)
        if (expanded != null && !isSensitiveField()) {
            replaceBeforeCursor(current.length, "$expanded$suffix")
            undoCorrection = UndoCorrection(current, expanded)
            return
        }
        val corr = pendingAutoCorrection
        if (currentSettings.autoCorrectionEnabled &&
            (fieldType == InputFieldType.TEXT || fieldType == InputFieldType.MULTI_LINE) &&
            corr != null && !corr.equals(current, ignoreCase = false)
        ) {
            replaceBeforeCursor(current.length, "$corr$suffix")
            undoCorrection = UndoCorrection(current, corr)
            pendingAutoCorrection = null
            return
        }
        insertAtCursor(suffix)
        undoCorrection = null
        pendingAutoCorrection = null
    }

    private fun handleBackspace() {
        val sel = textValue.selection
        if (!sel.collapsed) {
            insertAtCursor("")
            lastSwipedLength = 0
        } else if (lastSwipedLength > 0) {
            replaceBeforeCursor(lastSwipedLength, "")
            lastSwipedLength = 0
        } else {
            val before = textBeforeCursor()
            val del = BanglaConjunctEngine.deleteLength(before)
            if (del > 0) replaceBeforeCursor(del, "")
        }
        undoCorrection = null
        updateAutoCap()
        refreshSuggestions()
    }

    private fun insertAtCursor(str: String) {
        pushUndoSnapshot()
        val t = textValue.text
        val start = textValue.selection.min.coerceIn(0, t.length)
        val end = textValue.selection.max.coerceIn(0, t.length)
        val next = t.substring(0, start) + str + t.substring(end)
        val newCursor = start + str.length
        textValue = TextFieldValue(text = next, selection = TextRange(newCursor))
    }

    private fun replaceBeforeCursor(deleteCount: Int, replacement: String) {
        pushUndoSnapshot()
        val t = textValue.text
        val cursor = textValue.selection.min.coerceIn(0, t.length)
        val end = textValue.selection.max.coerceIn(0, t.length)
        val safeStart = (cursor - deleteCount).coerceIn(0, cursor)
        val next = t.substring(0, safeStart) + replacement + t.substring(end)
        val newCursor = safeStart + replacement.length
        textValue = TextFieldValue(text = next, selection = TextRange(newCursor))
    }

    private fun moveCursorGrapheme(deltaSteps: Int) {
        val t = textValue.text
        var pos = textValue.selection.end.coerceIn(0, t.length)
        repeat(kotlin.math.abs(deltaSteps)) {
            pos = if (deltaSteps < 0) {
                val del = BanglaConjunctEngine.deleteLength(t.substring(0, pos))
                (pos - del).coerceAtLeast(0)
            } else {
                val fwd = BanglaConjunctEngine.nextGraphemeLength(t.substring(pos))
                (pos + fwd).coerceAtMost(t.length)
            }
        }
        val newSel = if (isSelectingText) TextRange(textValue.selection.start, pos) else TextRange(pos)
        textValue = textValue.copy(selection = newSel)
    }

    private fun textBeforeCursor(): String {
        val end = textValue.selection.min.coerceIn(0, textValue.text.length)
        return textValue.text.substring(0, end)
    }

    private fun currentWordBeforeCursor(): String {
        return textBeforeCursor().takeLastWhile { it.isLetterOrDigit() || it == '\'' || it in '\u0980'..'\u09FF' }
    }

    private fun previousWordBeforeCursor(current: String): String {
        return textBeforeCursor().dropLast(current.length).trimEnd()
            .takeLastWhile { it.isLetterOrDigit() || it == '\'' || it in '\u0980'..'\u09FF' }
    }

    private fun previousTwoWordsBeforeCursor(current: String): String {
        val beforeCurrent = textBeforeCursor().dropLast(current.length).trimEnd()
        if (beforeCurrent.isEmpty()) return ""
        val last = beforeCurrent.takeLastWhile { it.isLetterOrDigit() || it == '\'' || it in '\u0980'..'\u09FF' }
        if (last.isEmpty()) return ""
        val beforeLast = beforeCurrent.dropLast(last.length).trimEnd()
        if (beforeLast.isEmpty()) return ""
        val secondLast = beforeLast.takeLastWhile { it.isLetterOrDigit() || it == '\'' || it in '\u0980'..'\u09FF' }
        if (secondLast.isEmpty()) return ""
        return "$secondLast $last"
    }

    private fun updateAutoCap() {
        if (shiftState == ShiftState.CAPS_LOCK) return
        if (activeLanguage != KeyboardLanguage.ENGLISH || !currentSettings.autoCapitalizationEnabled) {
            shiftState = ShiftState.OFF
            return
        }
        if (isSensitiveField() || fieldType == InputFieldType.EMAIL || fieldType == InputFieldType.URL) {
            shiftState = ShiftState.OFF
            return
        }
        val before = textBeforeCursor()
        val shouldCap = before.isEmpty() || before.endsWith("\n") || Regex("""[.!?]\s+$""").containsMatchIn(before)
        shiftState = if (shouldCap) ShiftState.SHIFTED else ShiftState.OFF
    }

    private fun refreshSuggestions() {
        val allowsSug = !isSensitiveField() && fieldType in setOf(
            InputFieldType.TEXT, InputFieldType.MULTI_LINE, InputFieldType.SEARCH, InputFieldType.WEB_SEARCH
        )
        if (!currentSettings.predictiveTextEnabled || !allowsSug) {
            suggestions = emptyList()
            leftSuggestion = ""
            middleSuggestion = ""
            emojiSuggestions = emptyList()
            pendingAutoCorrection = null
            duplicateWord = null
            inlineHint = null
            return
        }
        val before = textBeforeCursor()
        duplicateWord = if (!isSensitiveField() && currentSettings.duplicateWordDetectionEnabled) {
            SmartPunctuation.detectDuplicateWord(before, enabled = true)
        } else null
        val curr = currentWordBeforeCursor()
        val prev = previousWordBeforeCursor(curr)
        val prevTwo = previousTwoWordsBeforeCursor(curr)
        val ctxKey = when (fieldType) {
            InputFieldType.EMAIL -> WritingContextKey.EMAIL
            InputFieldType.SEARCH, InputFieldType.WEB_SEARCH -> WritingContextKey.SEARCH
            InputFieldType.MULTI_LINE -> WritingContextKey.NOTE
            else -> WritingContextKey.GENERAL
        }
        val res = predictionEngine.predict(
            language = activeLanguage,
            currentWord = curr,
            previousWord = prev,
            personalWords = personalWords,
            replacements = replacements,
            learnedWords = learnedWords,
            enableAutoCorrect = currentSettings.autoCorrectionEnabled &&
                (fieldType == InputFieldType.TEXT || fieldType == InputFieldType.MULTI_LINE),
            enableEmojiSuggestion = currentSettings.emojiSuggestionsEnabled,
            previousTwoWords = prevTwo,
            writingContext = ctxKey,
            personalPatterns = personalPatterns,
            sentenceBeforeCursor = before
        )
        suggestions = res.suggestions
        leftSuggestion = res.leftSuggestion
        middleSuggestion = res.middleSuggestion
        emojiSuggestions = res.emojiSuggestions
        val parsedEmoji = ThreeTypeEmojiEngine.parseContext(
            sentenceBeforeCursor = before,
            currentWord = curr,
            isBanglaContext = activeLanguage == KeyboardLanguage.BANGLA
        )
        threeTypeEmojiSuggestions = if (currentSettings.emojiSuggestionsEnabled && !isSensitiveField()) {
            ThreeTypeEmojiEngine.analyzeParsed(parsedEmoji, currentSettings)
        } else ThreeTypeEmojiSuggestions.DEFAULT
        suggestedEmojiCombos = EmojiSenseEngine.suggestCombinations(
            sentenceBeforeCursor = before,
            currentWord = curr,
            learnedCombos = currentSettings.frequentCombos(8),
            isBanglaContext = parsedEmoji.isBangla
        )
        pendingAutoCorrection = res.autoCorrection
        val candidateHint = listOf(res.leftSuggestion, res.middleSuggestion).firstOrNull {
            it.isNotBlank() && it.lowercase().startsWith(curr.lowercase()) && !it.equals(curr, ignoreCase = true)
        }
        inlineHint = if (currentSettings.inlinePredictionsEnabled && curr.length >= 2) candidateHint else null
    }

    private fun pushUndoSnapshot() {
        if (undoHistory.size >= 40) undoHistory.removeFirst()
        undoHistory.addLast(textValue)
        redoHistory.clear()
    }
}
