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

    suspend fun recordClipboardText(rawText: String, maxItems: Int) {
        val text = rawText.trim()
        if (text.isEmpty() || text.length > 4000) return
        dao.insertClipboardItem(
            ClipboardItemEntity(
                content = text,
                isPinned = false,
                createdAt = System.currentTimeMillis()
            )
        )
        dao.trimClipboardItems(maxItems)
    }

    suspend fun toggleClipboardPin(id: Int, currentlyPinned: Boolean) =
        dao.setClipboardPinned(id, !currentlyPinned)

    suspend fun deleteClipboardItem(id: Int) = dao.deleteClipboardItemById(id)
    suspend fun clearUnpinnedClipboard() = dao.clearUnpinnedClipboardItems()
    suspend fun clearAllClipboard() = dao.clearAllClipboardItems()

    suspend fun incrementLearnedWord(word: String, languageCode: String) {
        val normalized = word.trim()
        if (normalized.length < 2 || normalized.length > 32) return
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

    suspend fun clearLearnedWords() = dao.clearLearnedWords()

    suspend fun resetAllPreferences() {
        prefs.resetAll()
    }

    suspend fun clearAllLocalData() {
        dao.clearAllClipboardItems()
        dao.clearLearnedWords()
        dao.clearPersonalWords()
        dao.clearTextReplacements()
        prefs.resetAll()
    }

    companion object {
        @Volatile
        private var INSTANCE: KeyflowRepository? = null

        fun getInstance(context: Context): KeyflowRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: KeyflowRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
