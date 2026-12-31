package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class KeyflowRepository private constructor(context: Context) {

    private val prefs = KeyboardPreferences(context.applicationContext)
    private val dao = AppDatabase.getInstance(context.applicationContext).keyflowDao()

    val settings: Flow<KeyboardSettings> = prefs.settingsFlow
    val personalWords: Flow<List<PersonalWordEntity>> = dao.observePersonalWords()
    val textReplacements: Flow<List<TextReplacementEntity>> = dao.observeTextReplacements()
    val clipboardItems: Flow<List<ClipboardItemEntity>> = dao.observeClipboardItems()
    val learnedWords: Flow<List<LearnedWordEntity>> = dao.observeLearnedWords()
    val personalPatterns: Flow<List<UserPatternEntity>> = dao.observePersonalPatterns()

    suspend fun ensureDefaultReplacements() {
        val existing = dao.observeTextReplacements().first()
        if (existing.isEmpty()) {
            dao.insertTextReplacement(
                TextReplacementEntity(shortcut = "omw", phrase = "On my way!")
            )
            dao.insertTextReplacement(
                TextReplacementEntity(shortcut = "brb", phrase = "Be right back")
            )
            dao.insertTextReplacement(
                TextReplacementEntity(shortcut = "ty", phrase = "Thank you!")
            )
        }
    }

    suspend fun updateAppearance(mode: AppearanceMode) = prefs.updateAppearance(mode)
    suspend fun updateGlassStyle(style: GlassStyle) = prefs.updateGlassStyle(style)
    suspend fun applyThemePreset(preset: KeyboardThemePreset) = prefs.applyThemePreset(preset)
    suspend fun updateCustomGradientIndex(index: Int) = prefs.updateCustomGradientIndex(index)
    suspend fun saveCustomThemes(themes: List<CustomThemeRecord>, activeId: String?) = prefs.saveCustomThemes(themes, activeId)
    suspend fun applyCustomTheme(theme: CustomThemeRecord) = prefs.applyCustomTheme(theme)
    suspend fun updateFloat(key: String, value: Float) = prefs.updateFloat(key, value)
    suspend fun updateEnabledLanguages(languages: List<KeyboardLanguage>) = prefs.updateEnabledLanguages(languages)
    suspend fun updateActiveLanguage(language: KeyboardLanguage) = prefs.updateActiveLanguage(language)
    suspend fun setToggle(key: String, value: Boolean) = prefs.setBoolean(key, value)
    suspend fun updateAnimationMode(mode: AnimationMode) = prefs.updateAnimationMode(mode)
    suspend fun updateHapticStrength(value: Float) = prefs.updateHapticStrength(value)
    suspend fun updateHeightScale(scale: Float) = prefs.updateHeightScale(scale)
    suspend fun updateOneHandedMode(mode: OneHandedMode) = prefs.updateOneHandedMode(mode)
    suspend fun updateTabletLayoutMode(mode: TabletLayoutMode) = prefs.updateTabletLayoutMode(mode)
    suspend fun updateClipboardMaxItems(maxItems: Int) {
        prefs.updateClipboardMaxItems(maxItems)
        dao.trimClipboardItems(maxItems)
    }

    suspend fun pushRecentEmoji(emoji: String) = prefs.pushRecentEmoji(emoji)
    suspend fun toggleFavoriteEmoji(emoji: String) = prefs.toggleFavoriteEmoji(emoji)
    suspend fun clearRecentEmojis() = prefs.clearRecentEmojis()

    suspend fun addPersonalWord(word: String, languageCode: String = "en_US", shortcut: String = "") {
        val cleaned = word.trim()
        if (cleaned.isNotEmpty()) {
            dao.insertPersonalWord(
                PersonalWordEntity(
                    word = cleaned,
                    languageCode = languageCode,
                    shortcut = shortcut.trim()
                )
            )
        }
    }

    suspend fun deletePersonalWord(id: Int) = dao.deletePersonalWordById(id)

    suspend fun addTextReplacement(shortcut: String, phrase: String) {
        val cleanShortcut = shortcut.trim().lowercase()
        val cleanPhrase = phrase.trim()
        if (cleanShortcut.isNotEmpty() && cleanPhrase.isNotEmpty()) {
            dao.insertTextReplacement(
                TextReplacementEntity(shortcut = cleanShortcut, phrase = cleanPhrase)
            )
        }
    }

    suspend fun deleteTextReplacement(id: Int) = dao.deleteTextReplacementById(id)

    // Safe, pin-preserving clipboard persistence
    suspend fun recordClipboardText(rawText: String, maxItems: Int) {
        val text = rawText.trim()
        if (text.isEmpty() || text.length > 8000) return
        val contentType = classifyClipboardContent(text)
        runCatching {
            dao.upsertClipboardPreservePin(
                content = text,
                contentType = contentType,
                now = System.currentTimeMillis(),
                keepUnpinnedCount = maxItems.coerceIn(5, 200)
            )
        }
    }

    suspend fun markClipboardUsed(id: Int) {
        runCatching { dao.markClipboardUsed(id, System.currentTimeMillis()) }
    }

    suspend fun toggleClipboardPin(id: Int, currentlyPinned: Boolean) {
        val nextPinned = !currentlyPinned
        dao.setClipboardPinned(id, nextPinned, if (nextPinned) System.currentTimeMillis() else 0L)
    }

    suspend fun setClipboardPinnedBatch(ids: List<Int>, pinned: Boolean) {
        if (ids.isEmpty()) return
        dao.setClipboardPinnedBatch(ids, pinned, if (pinned) System.currentTimeMillis() else 0L)
    }

    suspend fun deleteClipboardItem(id: Int) = dao.deleteClipboardItemById(id)
    suspend fun deleteClipboardItems(ids: List<Int>) {
        if (ids.isEmpty()) return
        dao.deleteClipboardItemsByIds(ids)
    }
    suspend fun clearUnpinnedClipboard() = dao.clearUnpinnedClipboardItems()
    suspend fun clearAllClipboard() = dao.clearAllClipboardItems()

    suspend fun incrementLearnedWord(word: String, languageCode: String) {
        val normalized = word.trim()
        if (normalized.length < 2 || normalized.length > 36) return
        val existing = dao.getLearnedWord(normalized, languageCode)
        dao.insertLearnedWord(
            LearnedWordEntity(
                id = existing?.id ?: 0,
                word = normalized,
                languageCode = languageCode,
                frequency = (existing?.frequency ?: 0) + 1,
                lastUsedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordPersonalPattern(
        contextKey: String,
        patternType: String,
        triggerKey: String,
        suggestion: String,
        languageTag: String,
        acceptedDelta: Int = 1,
        rejectedDelta: Int = 0
    ) {
        val cleanTrigger = triggerKey.trim().lowercase()
        val cleanSug = suggestion.trim()
        if (cleanSug.isEmpty() || cleanSug.length > 80) return
        runCatching {
            dao.recordPersonalPattern(
                contextKey = contextKey,
                patternType = patternType,
                triggerKey = cleanTrigger,
                suggestion = cleanSug,
                languageTag = languageTag,
                acceptedDelta = acceptedDelta,
                rejectedDelta = rejectedDelta,
                now = System.currentTimeMillis()
            )
        }
    }

    suspend fun deletePersonalPattern(id: Int) = dao.deletePersonalPatternById(id)

    suspend fun clearLearnedWords() {
        dao.clearLearnedWords()
        dao.clearPersonalPatterns()
    }

    suspend fun incrementTypingStats(
        keystrokes: Long = 0L,
        words: Long = 0L,
        corrections: Long = 0L,
        snippets: Long = 0L
    ) = prefs.incrementStats(keystrokes, words, corrections, snippets)

    suspend fun resetTypingStats() = prefs.resetStats()

    suspend fun resetAllPreferences() {
        prefs.resetAll()
    }

    suspend fun clearAllLocalData() {
        dao.clearAllClipboardItems()
        dao.clearLearnedWords()
        dao.clearPersonalPatterns()
        dao.clearPersonalWords()
        dao.clearTextReplacements()
        prefs.resetAll()
    }

    companion object {
        @Volatile
        private var INSTANCE: KeyflowRepository? = null

        fun classifyClipboardContent(text: String): String {
            val trimmed = text.trim()
            return when {
                trimmed.startsWith("http://", true) ||
                    trimmed.startsWith("https://", true) ||
                    trimmed.startsWith("www.", true) -> "URL"
                Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""").matches(trimmed) -> "EMAIL"
                Regex("""^[+]?[\d\s\-()./]{4,24}$""").matches(trimmed) -> "NUMBER"
                else -> "TEXT"
            }
        }

        fun getInstance(context: Context): KeyflowRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: KeyflowRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
