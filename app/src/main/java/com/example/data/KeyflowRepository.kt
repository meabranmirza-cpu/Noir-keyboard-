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
    suspend fun updatePerAppGlassOverride(packageName: String, opacity: Float?) =
        prefs.updatePerAppGlassOverride(packageName, opacity)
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
    suspend fun updateClipboardRetentionHours(hours: Int) {
        prefs.updateClipboardRetentionHours(hours)
        purgeExpiredClipboard()
    }

    suspend fun pushRecentEmoji(emoji: String) = prefs.pushRecentEmoji(emoji)
    suspend fun toggleFavoriteEmoji(emoji: String) = prefs.toggleFavoriteEmoji(emoji)
    suspend fun clearRecentEmojis() = prefs.clearRecentEmojis()
    suspend fun clearEmojiPersonalization(includeFavorites: Boolean = false) = prefs.clearEmojiPersonalization(includeFavorites)
    suspend fun updateEmojiDensityMode(mode: EmojiDensityMode) = prefs.updateEmojiDensityMode(mode)
    suspend fun setPreferredSkinTone(suffix: String) = prefs.setPreferredSkinTone(suffix)
    suspend fun pushEmojiSearch(query: String) = prefs.pushEmojiSearch(query)
    suspend fun clearEmojiSearches() = prefs.clearEmojiSearches()
    suspend fun recordEmojiCombo(combo: String) = prefs.recordEmojiCombo(combo)
    suspend fun updateHapticProfile(profile: HapticProfile) = prefs.updateHapticProfile(profile)
    suspend fun updateEmojiStylePreference(style: EmojiStylePreference) = prefs.updateEmojiStylePreference(style)
    suspend fun updateLastEmojiCategory(categoryId: String) = prefs.updateLastEmojiCategory(categoryId)
    suspend fun recordEmojiContextSelection(emoji: String, contextKey: String, ignoredEmojis: List<String> = emptyList()) =
        prefs.recordEmojiContextSelection(emoji, contextKey, ignoredEmojis)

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

    // Safe, pin-preserving clipboard persistence with configurable expiration & deduplication
    suspend fun recordClipboardText(
        rawText: String,
        maxItems: Int,
        retentionHours: Int = ClipboardRetention.DEFAULT_HOURS,
        allowRefreshTimestampIfDuplicate: Boolean = false
    ): Boolean {
        val text = rawText.trim()
        if (text.isEmpty() || text.length > 8000) return false
        val now = System.currentTimeMillis()
        val expiresAt = ClipboardRetention.expiresAtFor(now, retentionHours)
        val contentType = classifyClipboardContent(text)
        return runCatching {
            val existing = dao.getClipboardByContent(text)
            if (existing != null && !allowRefreshTimestampIfDuplicate) {
                // Avoid resetting the expiration timer when Android re-fires the same clip on resume/focus
                if (!existing.isPinned && ClipboardRetention.isExpired(existing, now)) {
                    dao.upsertClipboardPreservePin(
                        content = text,
                        contentType = contentType,
                        now = now,
                        expiresAtMillis = expiresAt,
                        keepUnpinnedCount = maxItems.coerceIn(5, 200)
                    )
                    return@runCatching true
                }
                return@runCatching false
            }
            dao.upsertClipboardPreservePin(
                content = text,
                contentType = contentType,
                now = now,
                expiresAtMillis = expiresAt,
                keepUnpinnedCount = maxItems.coerceIn(5, 200)
            )
            true
        }.getOrDefault(false)
    }

    suspend fun purgeExpiredClipboard(now: Long = System.currentTimeMillis()): Int {
        return runCatching { dao.deleteExpiredClipboardItems(now) }.getOrDefault(0)
    }

    suspend fun markClipboardUsed(id: Int) {
        runCatching { dao.markClipboardUsed(id, System.currentTimeMillis()) }
    }

    suspend fun toggleClipboardPin(
        id: Int,
        currentlyPinned: Boolean,
        retentionHours: Int = ClipboardRetention.DEFAULT_HOURS
    ) {
        val nextPinned = !currentlyPinned
        val now = System.currentTimeMillis()
        val nextExpires = if (nextPinned) 0L else ClipboardRetention.expiresAtFor(now, retentionHours)
        dao.setClipboardPinned(id, nextPinned, if (nextPinned) now else 0L, nextExpires)
    }

    suspend fun setClipboardPinnedBatch(
        ids: List<Int>,
        pinned: Boolean,
        retentionHours: Int = ClipboardRetention.DEFAULT_HOURS
    ) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        val nextExpires = if (pinned) 0L else ClipboardRetention.expiresAtFor(now, retentionHours)
        dao.setClipboardPinnedBatch(ids, pinned, if (pinned) now else 0L, nextExpires)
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
                Regex("""^[+]?[\d\s\-()]{7,20}$""").matches(trimmed) &&
                    trimmed.count { it.isDigit() } >= 7 -> "PHONE"
                Regex("""^[+]?[\d\s\-()./]{4,24}$""").matches(trimmed) -> "NUMBER"
                trimmed.contains('\n') -> "MULTILINE"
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
