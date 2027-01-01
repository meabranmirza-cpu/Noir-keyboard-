package com.example.app

import android.app.Application
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppearanceMode
import com.example.data.ClipboardItemEntity
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardSettings
import com.example.data.KeyflowRepository
import com.example.data.OneHandedMode
import com.example.data.PersonalWordEntity
import com.example.data.TextReplacementEntity
import com.example.data.UserPatternEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ImeStatus(
    val isEnabled: Boolean = false,
    val isSelected: Boolean = false
)

class KeyflowViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = KeyflowRepository.getInstance(application)

    val settings: StateFlow<KeyboardSettings> = repo.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KeyboardSettings()
    )

    val personalWords: StateFlow<List<PersonalWordEntity>> = repo.personalWords.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val textReplacements: StateFlow<List<TextReplacementEntity>> = repo.textReplacements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val clipboardItems: StateFlow<List<ClipboardItemEntity>> = repo.clipboardItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val personalPatterns: StateFlow<List<UserPatternEntity>> = repo.personalPatterns.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureDefaultReplacements()
            repo.purgeExpiredClipboard()
        }
        refreshImeStatus()
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val pkg = ctx.packageName
        val enabled = runCatching {
            imm?.enabledInputMethodList?.any { it.packageName == pkg } == true
        }.getOrDefault(false)

        val defaultIme = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        }.getOrDefault("")
        val selected = defaultIme.startsWith("$pkg/")

        _imeStatus.value = ImeStatus(isEnabled = enabled, isSelected = selected)
    }

    fun setAppearance(mode: AppearanceMode) = viewModelScope.launch { repo.updateAppearance(mode) }
    fun setGlassStyle(style: com.example.data.GlassStyle) = viewModelScope.launch { repo.updateGlassStyle(style) }
    fun applyThemePreset(preset: com.example.data.KeyboardThemePreset) = viewModelScope.launch { repo.applyThemePreset(preset) }
    fun setCustomGradientIndex(index: Int) = viewModelScope.launch { repo.updateCustomGradientIndex(index) }
    fun setFloat(key: String, value: Float) = viewModelScope.launch { repo.updateFloat(key, value) }
    fun setPerAppGlassOverride(packageName: String, opacity: Float?) =
        viewModelScope.launch { repo.updatePerAppGlassOverride(packageName, opacity) }

    fun saveCurrentAsCustomTheme(name: String) = viewModelScope.launch {
        val s = settings.value
        val cleaned = name.trim().ifEmpty { "My Theme ${s.savedCustomThemes.size + 1}" }.take(32)
        val id = "custom_${System.currentTimeMillis()}"
        val record = com.example.data.CustomThemeRecord(
            id = id,
            name = cleaned,
            basePreset = s.activeThemePreset,
            appearanceMode = s.appearanceMode,
            glassStyle = s.glassStyle,
            glassIntensity = s.glassIntensity,
            glassTransparency = s.glassTransparency,
            keySurfaceOpacity = s.keySurfaceOpacity,
            backgroundOpacity = s.backgroundOpacity,
            glassBlurIntensity = s.glassBlurIntensity,
            glassReflectionIntensity = s.glassReflectionIntensity,
            glassShadowDepth = s.glassShadowDepth,
            glassHighlightIntensity = s.glassHighlightIntensity,
            cornerRadiusDp = s.cornerRadiusDp,
            customGradientIndex = s.customGradientIndex
        )
        repo.saveCustomThemes(s.savedCustomThemes + record, id)
    }

    fun overwriteCustomTheme(id: String) = viewModelScope.launch {
        val s = settings.value
        val updated = s.savedCustomThemes.map { t ->
            if (t.id == id) {
                t.copy(
                    basePreset = s.activeThemePreset,
                    appearanceMode = s.appearanceMode,
                    glassStyle = s.glassStyle,
                    glassIntensity = s.glassIntensity,
                    glassTransparency = s.glassTransparency,
                    keySurfaceOpacity = s.keySurfaceOpacity,
                    backgroundOpacity = s.backgroundOpacity,
                    glassBlurIntensity = s.glassBlurIntensity,
                    glassReflectionIntensity = s.glassReflectionIntensity,
                    glassShadowDepth = s.glassShadowDepth,
                    glassHighlightIntensity = s.glassHighlightIntensity,
                    cornerRadiusDp = s.cornerRadiusDp,
                    customGradientIndex = s.customGradientIndex
                )
            } else t
        }
        repo.saveCustomThemes(updated, id)
    }

    fun applyCustomTheme(theme: com.example.data.CustomThemeRecord) = viewModelScope.launch {
        repo.applyCustomTheme(theme)
    }

    fun renameCustomTheme(id: String, newName: String) = viewModelScope.launch {
        val cleaned = newName.trim().take(32)
        if (cleaned.isEmpty()) return@launch
        val updated = settings.value.savedCustomThemes.map { if (it.id == id) it.copy(name = cleaned) else it }
        repo.saveCustomThemes(updated, settings.value.activeCustomThemeId)
    }

    fun duplicateCustomTheme(theme: com.example.data.CustomThemeRecord) = viewModelScope.launch {
        val copy = theme.copy(
            id = "custom_${System.currentTimeMillis()}",
            name = "${theme.name} Copy".take(32)
        )
        repo.saveCustomThemes(settings.value.savedCustomThemes + copy, copy.id)
        repo.applyCustomTheme(copy)
    }

    fun deleteCustomTheme(id: String) = viewModelScope.launch {
        val s = settings.value
        val updated = s.savedCustomThemes.filterNot { it.id == id }
        val nextActive = if (s.activeCustomThemeId == id) "" else s.activeCustomThemeId
        repo.saveCustomThemes(updated, nextActive)
    }

    fun toggleLanguage(lang: KeyboardLanguage) = viewModelScope.launch {
        val current = settings.value.enabledLanguages
        val updated = if (lang in current) {
            if (current.size > 1) current - lang else current
        } else {
            current + lang
        }
        repo.updateEnabledLanguages(updated)
    }

    fun setActiveLanguage(lang: KeyboardLanguage) = viewModelScope.launch {
        repo.updateActiveLanguage(lang)
    }

    fun setToggle(key: String, value: Boolean) = viewModelScope.launch {
        repo.setToggle(key, value)
    }

    fun setAnimationMode(mode: com.example.data.AnimationMode) = viewModelScope.launch {
        repo.updateAnimationMode(mode)
    }

    fun setHapticStrength(value: Float) = viewModelScope.launch {
        repo.updateHapticStrength(value)
    }

    fun setHeightScale(value: Float) = viewModelScope.launch {
        repo.updateHeightScale(value)
    }

    fun setOneHandedMode(mode: OneHandedMode) = viewModelScope.launch {
        repo.updateOneHandedMode(mode)
    }

    fun setTabletLayoutMode(mode: com.example.data.TabletLayoutMode) = viewModelScope.launch {
        repo.updateTabletLayoutMode(mode)
    }

    fun recordEmojiUsage(emoji: String) = viewModelScope.launch {
        repo.pushRecentEmoji(emoji)
    }

    fun toggleFavoriteEmoji(emoji: String) = viewModelScope.launch {
        repo.toggleFavoriteEmoji(emoji)
    }

    fun clearRecentEmojis() = viewModelScope.launch {
        repo.clearRecentEmojis()
    }

    fun clearEmojiPersonalization(includeFavorites: Boolean = false) = viewModelScope.launch {
        repo.clearEmojiPersonalization(includeFavorites)
    }

    fun setEmojiDensityMode(mode: com.example.data.EmojiDensityMode) = viewModelScope.launch {
        repo.updateEmojiDensityMode(mode)
    }

    fun setPreferredSkinTone(suffix: String) = viewModelScope.launch {
        repo.setPreferredSkinTone(suffix)
    }

    fun recordEmojiSearch(query: String) = viewModelScope.launch {
        repo.pushEmojiSearch(query)
    }

    fun clearEmojiSearches() = viewModelScope.launch {
        repo.clearEmojiSearches()
    }

    fun recordEmojiCombo(combo: String) = viewModelScope.launch {
        repo.recordEmojiCombo(combo)
    }

    fun setHapticProfile(profile: com.example.data.HapticProfile) = viewModelScope.launch {
        repo.updateHapticProfile(profile)
    }

    fun setEmojiStylePreference(style: com.example.data.EmojiStylePreference) = viewModelScope.launch {
        repo.updateEmojiStylePreference(style)
    }

    fun setLastEmojiCategory(categoryId: String) = viewModelScope.launch {
        repo.updateLastEmojiCategory(categoryId)
    }

    fun recordEmojiContextSelection(emoji: String, contextKey: String, ignoredEmojis: List<String> = emptyList()) =
        viewModelScope.launch {
            if (settings.value.personalEmojiLearningEnabled) {
                repo.recordEmojiContextSelection(emoji, contextKey, ignoredEmojis)
            }
        }

    fun resetDictionary() = viewModelScope.launch {
        repo.clearLearnedWords()
    }

    fun setClipboardMaxItems(max: Int) = viewModelScope.launch {
        repo.updateClipboardMaxItems(max)
    }

    fun setClipboardRetentionHours(hours: Int) = viewModelScope.launch {
        repo.updateClipboardRetentionHours(hours)
    }

    fun purgeExpiredClipboard() = viewModelScope.launch {
        repo.purgeExpiredClipboard()
    }

    fun addPersonalWord(word: String, lang: KeyboardLanguage) = viewModelScope.launch {
        repo.addPersonalWord(word, lang.code)
    }

    fun deletePersonalWord(id: Int) = viewModelScope.launch {
        repo.deletePersonalWord(id)
    }

    fun addTextReplacement(shortcut: String, phrase: String) = viewModelScope.launch {
        repo.addTextReplacement(shortcut, phrase)
    }

    fun deleteTextReplacement(id: Int) = viewModelScope.launch {
        repo.deleteTextReplacement(id)
    }

    fun toggleClipboardPin(item: ClipboardItemEntity) = viewModelScope.launch {
        repo.toggleClipboardPin(item.id, item.isPinned, settings.value.clipboardRetentionHours)
    }

    fun setClipboardPinnedBatch(ids: List<Int>, pinned: Boolean) = viewModelScope.launch {
        repo.setClipboardPinnedBatch(ids, pinned, settings.value.clipboardRetentionHours)
    }

    fun importClipboardText(text: String) = viewModelScope.launch {
        val s = settings.value
        if (!s.clipboardHistoryEnabled) return@launch
        repo.recordClipboardText(
            rawText = text,
            maxItems = s.clipboardMaxItems,
            retentionHours = s.clipboardRetentionHours,
            allowRefreshTimestampIfDuplicate = false
        )
    }

    fun deleteClipboardItem(id: Int) = viewModelScope.launch {
        repo.deleteClipboardItem(id)
    }

    fun deleteClipboardItems(ids: List<Int>) = viewModelScope.launch {
        repo.deleteClipboardItems(ids)
    }

    fun deletePersonalPattern(id: Int) = viewModelScope.launch {
        repo.deletePersonalPattern(id)
    }

    fun clearUnpinnedClipboard() = viewModelScope.launch {
        repo.clearUnpinnedClipboard()
    }

    fun clearAllClipboard() = viewModelScope.launch {
        repo.clearAllClipboard()
    }

    fun resetTypingStats() = viewModelScope.launch {
        repo.resetTypingStats()
    }

    fun resetPreferences() = viewModelScope.launch {
        repo.resetAllPreferences()
    }

    fun clearAllData() = viewModelScope.launch {
        repo.clearAllLocalData()
        repo.ensureDefaultReplacements()
    }
}
