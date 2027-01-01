package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardLayoutMode
import com.example.data.KeyboardSettings
import com.example.data.ShiftState
import com.example.ime.PreviewEditorController
import com.example.ime.ui.KeyboardSurface
import com.example.ui.theme.KeyflowTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeyflowPreviewUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setPreviewContent(
        controller: PreviewEditorController,
        settings: KeyboardSettings = KeyboardSettings()
    ) {
        composeRule.setContent {
            LaunchedEffect(settings) { controller.syncConfig(settings) }
            KeyflowTheme {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BasicTextField(
                        value = controller.textValue,
                        onValueChange = controller::updateFieldValueFromEditor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preview_text_field")
                    )
                    KeyboardSurface(
                        state = controller.toUiState(settings, emptyList()),
                        onKeyPress = controller::onKeyPress,
                        onAlternateSelected = controller::onAlternateSelected,
                        onSwipeTrailCompleted = controller::onSwipeTrailCompleted,
                        onSuggestionSelected = controller::onSuggestionSelected,
                        onRemoveDuplicateWord = controller::onRemoveDuplicateWord,
                        onUndoCorrection = controller::onUndoAutoCorrection,
                        onEmojiSelected = controller::onEmojiSelected,
                        onToggleEmoji = controller::toggleEmoji,
                        onToggleClipboard = controller::toggleClipboard,
                        onToggleTextEdit = controller::toggleTextEdit,
                        onToggleQuickSettings = controller::toggleQuickSettings,
                        onTextEditAction = { controller.onTextEditAction(it) },
                        onCloseOverlay = controller::closeOverlay,
                        onClipboardPaste = controller::onClipboardPaste,
                        onClipboardPin = {},
                        onClipboardDelete = {},
                        onClipboardClear = {},
                        onVoiceClick = {},
                        onToggleOneHanded = {},
                        onSetOneHanded = {},
                        onOpenSettings = {},
                        onSwitchLanguageLongPress = { controller.setLanguageMenuVisible(true) },
                        onSelectLanguage = controller::selectLanguage,
                        onDismissLanguageMenu = { controller.setLanguageMenuVisible(false) },
                        onSpaceDragStart = controller::onSpaceDragStart,
                        onSpaceDragDelta = controller::onSpaceDragDelta,
                        onSpaceDragEnd = controller::onSpaceDragEnd,
                        applyNavigationBarInsets = false
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun touchTappingAllCoreKeysInsertsAndDeletesTextInPreview() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)

        // Real pointer down/up touch injection directly tests the unified KeyboardGrid dispatcher
        listOf("en_h", "en_e", "en_l", "en_l", "en_o").forEach { id ->
            composeRule.onNodeWithTag("key_$id").performTouchInput { click() }
        }
        composeRule.waitForIdle()
        assertEquals("Hello", controller.textValue.text)

        // Space + Shift + letter + Backspace
        composeRule.onNodeWithTag("key_space").performTouchInput { click() }
        composeRule.onNodeWithTag("key_shift").performTouchInput { click() }
        assertEquals(ShiftState.SHIFTED, controller.shiftState)
        composeRule.onNodeWithTag("key_en_w").performTouchInput { click() }
        composeRule.onNodeWithTag("key_en_o").performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals("Hello Wo", controller.textValue.text)

        composeRule.onNodeWithTag("key_backspace").performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals("Hello W", controller.textValue.text)

        // Enter inserts newline and re-enables auto-cap
        composeRule.onNodeWithTag("key_return").performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals("Hello W\n", controller.textValue.text)
        assertEquals(ShiftState.SHIFTED, controller.shiftState)

        // Numbers & Symbols switch via touch
        composeRule.onNodeWithTag("key_mode_left").performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals(KeyboardLayoutMode.NUMBERS, controller.layoutMode)
        composeRule.onNodeWithTag("key_num_5").performTouchInput { click() }

        composeRule.onNodeWithTag("key_to_symbols").performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals(KeyboardLayoutMode.SYMBOLS, controller.layoutMode)
        composeRule.onNodeWithTag("key_sym1_[").performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals("Hello W\n5[", controller.textValue.text)

        // Return to Alpha and switch to Bangla via Spacebar long-press (no Globe key)
        composeRule.onNodeWithTag("key_mode_left").performTouchInput { click() }
        composeRule.onNodeWithTag("key_globe").assertDoesNotExist()
        composeRule.onNodeWithTag("bottom_globe_button").assertDoesNotExist()
        composeRule.onNodeWithTag("key_space").performTouchInput {
            longClick(durationMillis = 520L)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("space_lang_option_bn_BD").performClick()
        composeRule.waitForIdle()
        assertEquals(KeyboardLanguage.BANGLA, controller.activeLanguage)
        composeRule.onNodeWithTag("key_bn_ক").performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals("Hello W\n5[ক", controller.textValue.text)
    }

    @Test
    fun everyEnglishLetterKeyRespondsToTouchInput() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)
        // Turn off auto-cap so all 26 keys emit predictable lowercase letters
        composeRule.onNodeWithTag("key_shift").performTouchInput { click() }
        val alphabet = ('a'..'z').toList()
        alphabet.forEach { ch ->
            composeRule.onNodeWithTag("key_en_$ch").performTouchInput { click() }
        }
        composeRule.waitForIdle()
        assertEquals(alphabet.joinToString(""), controller.textValue.text)
    }

    @Test
    fun accessibilityClickAndLongPressAlternatesWork() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)

        // TalkBack / semantics click path
        composeRule.onNodeWithTag("key_en_a").performClick()
        composeRule.onNodeWithTag("key_en_b").performClick()
        composeRule.waitForIdle()
        assertEquals("Ab", controller.textValue.text)

        // Long-press on 'e' opens alternates and releases first alternate ('è')
        composeRule.onNodeWithTag("key_en_e").performTouchInput {
            longClick(durationMillis = 650L)
        }
        composeRule.waitForIdle()
        assertTrue("Expected accented 'è' in '${controller.textValue.text}'", controller.textValue.text.endsWith("è"))
    }

    @Test
    fun keyboardRemainsInteractiveAcrossCustomGradientAndAmoledThemes() {
        val controller = PreviewEditorController()
        val settings = KeyboardSettings(
            activeThemePreset = com.example.data.KeyboardThemePreset.CUSTOM_GRADIENT,
            customGradientIndex = 2,
            cornerRadiusDp = 12f
        )
        setPreviewContent(controller, settings)
        composeRule.onNodeWithTag("key_en_k").performTouchInput { click() }
        composeRule.onNodeWithTag("key_en_e").performTouchInput { click() }
        composeRule.onNodeWithTag("key_en_y").performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals("Key", controller.textValue.text)
    }

    @Test
    fun spacebarLongPressOpensLanguagePopupWithoutInsertingSpace() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)

        // Type some text first to confirm switching language never loses typed text
        composeRule.onNodeWithTag("key_en_h").performTouchInput { click() }
        composeRule.onNodeWithTag("key_en_i").performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals("Hi", controller.textValue.text)

        // Long-press spacebar (>= 400ms) -> opens language selector popup without adding a space
        composeRule.onNodeWithTag("key_space").performTouchInput {
            longClick(durationMillis = 520L)
        }
        composeRule.waitForIdle()
        assertEquals("Hi", controller.textValue.text)
        composeRule.onNodeWithTag("spacebar_language_popup").assertExists()

        // Tap Bangla option inside popup -> switches language and preserves text
        composeRule.onNodeWithTag("space_lang_option_bn_BD").performClick()
        composeRule.waitForIdle()
        assertEquals(KeyboardLanguage.BANGLA, controller.activeLanguage)
        assertEquals("Hi", controller.textValue.text)
    }

    @Test
    fun bottomRowEmojiButtonOpensEmojiPanelAndReturnsToAlpha() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)

        composeRule.onNodeWithTag("key_emoji").performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals(KeyboardLayoutMode.EMOJI, controller.layoutMode)
        composeRule.onNodeWithTag("emoji_panel").assertExists()

        composeRule.onNodeWithTag("emoji_abc_button").performClick()
        composeRule.waitForIdle()
        assertEquals(KeyboardLayoutMode.ALPHA, controller.layoutMode)
    }

    @Test
    fun bottomUtilityClipboardButtonOpensClipboardPanel() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)

        composeRule.onNodeWithTag("toolbar_clipboard_button").performClick()
        composeRule.waitForIdle()
        assertEquals(KeyboardLayoutMode.CLIPBOARD, controller.layoutMode)
        composeRule.onNodeWithTag("clipboard_panel").assertExists()
    }

    @Test
    fun rapidConsecutiveKeyTapsPreserveExactOrder() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)
        // Turn off auto-cap so every letter is predictable lowercase
        composeRule.onNodeWithTag("key_shift").performTouchInput { click() }
        val word = "keyboardfast"
        word.forEach { ch ->
            composeRule.onNodeWithTag("key_en_$ch").performTouchInput { click() }
        }
        composeRule.waitForIdle()
        assertEquals(word, controller.textValue.text)
    }

    @Test
    fun passwordFieldShowsNumberRowAndAtKeyWhileBlockingSuggestions() {
        val controller = PreviewEditorController()
        controller.setEditorFieldType(com.example.data.InputFieldType.PASSWORD)
        setPreviewContent(controller)

        composeRule.onNodeWithTag("key_pwd_num_1").performTouchInput { click() }
        composeRule.onNodeWithTag("key_pwd_num_0").performTouchInput { click() }
        composeRule.onNodeWithTag("key_at_pwd").performTouchInput { click() }
        composeRule.onNodeWithTag("key_en_a").performTouchInput { click() }
        composeRule.waitForIdle()

        assertEquals("10@a", controller.textValue.text)
        assertTrue(controller.suggestions.isEmpty())
    }

    @Test
    fun quickSettingsButtonOpensPanelAndClosesToAlpha() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)

        composeRule.onNodeWithTag("bottom_quick_settings_button").performClick()
        composeRule.waitForIdle()
        assertEquals(KeyboardLayoutMode.QUICK_SETTINGS, controller.layoutMode)
        composeRule.onNodeWithTag("quick_settings_panel").assertExists()

        composeRule.onNodeWithTag("bottom_quick_settings_button").performClick()
        composeRule.waitForIdle()
        assertEquals(KeyboardLayoutMode.ALPHA, controller.layoutMode)
    }

    @Test
    fun duplicateWordChipRemovesOnlyRepeatedWord() {
        val controller = PreviewEditorController()
        setPreviewContent(
            controller,
            KeyboardSettings(
                autoCorrectionEnabled = false,
                duplicateWordDetectionEnabled = true
            )
        )
        "the the ".forEach { ch ->
            controller.onKeyPress(com.example.ime.KeySpec("k_$ch", ch.toString(), ch.toString(), com.example.ime.KeyType.CHAR))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("remove_duplicate_word_chip").assertExists().performClick()
        composeRule.waitForIdle()
        assertEquals("the ", controller.textValue.text)
        assertEquals(null, controller.duplicateWord)
    }

    @Test
    fun smartPasteChipPastesAndDismissesWithoutHidingThreeSlots() {
        val controller = PreviewEditorController()
        val now = System.currentTimeMillis()
        val clip = com.example.data.ClipboardItemEntity(
            id = 42,
            content = "hello@noir.app",
            createdAt = now,
            contentType = "EMAIL",
            expiresAtMillis = now + 3L * 3600L * 1000L
        )
        controller.setDetectedClipboardPreview(clip)
        composeRule.setContent {
            val settings = KeyboardSettings()
            LaunchedEffect(settings) { controller.syncConfig(settings) }
            KeyflowTheme {
                KeyboardSurface(
                    state = controller.toUiState(settings, listOf(clip)),
                    onKeyPress = controller::onKeyPress,
                    onAlternateSelected = controller::onAlternateSelected,
                    onSuggestionSelected = controller::onSuggestionSelected,
                    onPasteSuggestionClick = controller::onClipboardPaste,
                    onDismissPasteSuggestion = controller::onDismissPasteSuggestion,
                    onUndoCorrection = controller::onUndoAutoCorrection,
                    onEmojiSelected = controller::onEmojiSelected,
                    onToggleEmoji = controller::toggleEmoji,
                    onToggleClipboard = controller::toggleClipboard,
                    onCloseOverlay = controller::closeOverlay,
                    onClipboardPaste = controller::onClipboardPaste,
                    onClipboardPin = {},
                    onClipboardDelete = {},
                    onClipboardClear = {},
                    onVoiceClick = {},
                    onToggleOneHanded = {},
                    onSetOneHanded = {},
                    onOpenSettings = {},
                    onSwitchLanguageLongPress = {},
                    onSpaceDragStart = {},
                    onSpaceDragDelta = {},
                    onSpaceDragEnd = {},
                    applyNavigationBarInsets = false
                )
            }
        }
        composeRule.waitForIdle()

        // All 3 strict suggestion slots remain present alongside the Smart Paste chip
        composeRule.onNodeWithTag("suggestion_slot_0").assertExists()
        composeRule.onNodeWithTag("suggestion_slot_1").assertExists()
        composeRule.onNodeWithTag("suggestion_slot_2").assertExists()
        composeRule.onNodeWithTag("smart_paste_chip").assertExists().performClick()
        composeRule.waitForIdle()
        assertEquals("hello@noir.app", controller.textValue.text)
        composeRule.onNodeWithTag("smart_paste_chip").assertDoesNotExist()

        // Dismiss removes the chip cleanly without inserting text
        controller.setDetectedClipboardPreview(clip)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("smart_paste_dismiss").assertExists().performClick()
        composeRule.waitForIdle()
        assertEquals("hello@noir.app", controller.textValue.text)
        composeRule.onNodeWithTag("smart_paste_chip").assertDoesNotExist()
    }

    @Test
    fun redesignedEmojiPanelSupportsSearchCombosAndCategorySwitching() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)

        composeRule.onNodeWithTag("key_emoji").performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("emoji_panel").assertExists()
        composeRule.onNodeWithTag("emoji_search_input").assertExists()
        composeRule.onNodeWithTag("emoji_combos_strip").assertExists()
        composeRule.onNodeWithTag("emoji_cat_recent").assertExists()
        composeRule.onNodeWithTag("emoji_cat_smileys").assertExists()
        composeRule.onNodeWithTag("emoji_cat_people").assertExists()
        composeRule.onNodeWithTag("emoji_backspace_button").assertExists()

        // Search updates results and exposes clear button
        composeRule.onNodeWithTag("emoji_search_input").performTextInput("love")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emoji_search_clear").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emoji_search_clear").assertDoesNotExist()

        // Switch categories cleanly and return to ABC
        composeRule.onNodeWithTag("emoji_cat_people").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emoji_abc_button").performClick()
        composeRule.waitForIdle()
        assertEquals(KeyboardLayoutMode.ALPHA, controller.layoutMode)
    }

    @Test
    fun emojiPageReclaimsTopBarShowsIntegratedMenuAndThreeTypeStrip() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)

        composeRule.onNodeWithTag("key_emoji").performTouchInput { click() }
        composeRule.waitForIdle()

        // CandidateBar is hidden in EMOJI mode so top area is fully reclaimed for Search + Menu
        composeRule.onNodeWithTag("suggestion_slot_0").assertDoesNotExist()
        composeRule.onNodeWithTag("toggle_three_type_emoji_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("emoji_search_input").assertExists()
        composeRule.onNodeWithTag("emoji_menu_button").assertExists()
        composeRule.onNodeWithTag("emoji_three_type_strip").assertExists()
        composeRule.onNodeWithTag("emoji_combos_strip").assertExists()

        // Open integrated menu popover, verify contents, then switch collection cleanly
        composeRule.onNodeWithTag("emoji_search_input").performTextInput("heart")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emoji_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emoji_menu_popup").assertExists()

        // Dismiss by tapping menu button again; existing search query stays intact
        composeRule.onNodeWithTag("emoji_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emoji_search_clear").assertExists()

        // Return cleanly to ABC
        composeRule.onNodeWithTag("emoji_abc_button").performClick()
        composeRule.waitForIdle()
        assertEquals(KeyboardLayoutMode.ALPHA, controller.layoutMode)
    }

    @Test
    fun candidateBarTogglesThreeTypeEmojiModeAndBackToWords() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)

        // Type text so CandidateBar smart slots + 3-type toggle button appear
        composeRule.onNodeWithTag("key_en_h").performTouchInput { click() }
        composeRule.onNodeWithTag("key_en_i").performTouchInput { click() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("toggle_three_type_emoji_bar").assertExists().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("candidate_tier_text_0").assertExists()
        composeRule.onNodeWithTag("candidate_tier_feeling_0").assertExists()
        composeRule.onNodeWithTag("candidate_tier_aesthetic_0").assertExists()

        val beforeLen = controller.textValue.text.length
        composeRule.onNodeWithTag("candidate_tier_text_0").performClick()
        composeRule.waitForIdle()
        assertTrue("Expected tapped 3-type emoji to insert", controller.textValue.text.length > beforeLen)

        // Toggle back to word suggestions
        composeRule.onNodeWithTag("toggle_three_type_emoji_bar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("candidate_tier_text_0").assertDoesNotExist()
        composeRule.onNodeWithTag("suggestion_slot_0").assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w393dp-h851dp-xxhdpi")
    fun emojiPageDisplaysSingleSuggestionRowAndFourCompleteGridRows() {
        val controller = PreviewEditorController()
        setPreviewContent(controller)

        composeRule.onNodeWithTag("key_emoji").performTouchInput { click() }
        composeRule.waitForIdle()

        // 1. Suggestion area must remain strictly ONE compact horizontal row
        val rowBounds = composeRule.onNodeWithTag("emoji_unified_suggestion_row").getUnclippedBoundsInRoot()
        val rowHeight = rowBounds.bottom - rowBounds.top
        assertTrue("Expected single-row suggestion bar <= 40dp, got $rowHeight", rowHeight <= 40.dp)

        // Both individual emojis and combinations live on the exact same vertical centerline
        val indivBounds = composeRule.onNodeWithTag("emoji_three_type_strip").getUnclippedBoundsInRoot()
        val combosBounds = composeRule.onNodeWithTag("emoji_combos_strip").getUnclippedBoundsInRoot()
        val indivCenterY = (indivBounds.top + indivBounds.bottom) / 2f
        val combosCenterY = (combosBounds.top + combosBounds.bottom) / 2f
        assertTrue(
            "Expected individuals and combos on the same single row (indivY=$indivCenterY, combosY=$combosCenterY)",
            abs(indivCenterY.value - combosCenterY.value) <= 4f
        )

        // 2. Main emoji grid must fit at least 4 COMPLETE visible rows simultaneously
        val gridBounds = composeRule.onNodeWithTag("emoji_grid").getUnclippedBoundsInRoot()
        val gridNode = composeRule.onNodeWithTag("emoji_grid").fetchSemanticsNode()
        val childRowBottoms = gridNode.children
            .map { it.boundsInRoot }
            .filter { it.bottom <= gridBounds.bottom.value * 4f + 1000f } // keep all laid-out children
        val distinctRowTops = childRowBottoms
            .map { kotlin.math.round(it.top / 12f).toInt() }
            .distinct()
            .sorted()
        val completeVisibleRows = childRowBottoms
            .filter { it.height > 0f && it.bottom <= gridNode.boundsInRoot.bottom + 2f }
            .map { kotlin.math.round(it.top / 12f).toInt() }
            .distinct()
            .size
        assertTrue(
            "Expected at least 4 complete visible emoji rows, got $completeVisibleRows (laidOutRows=${distinctRowTops.size}, gridH=${gridBounds.bottom - gridBounds.top})",
            completeVisibleRows >= 4
        )

        // 3. Switching categories must NOT jump/shift the grid vertically
        composeRule.onNodeWithTag("emoji_cat_people").performClick()
        composeRule.waitForIdle()
        val gridBoundsAfter = composeRule.onNodeWithTag("emoji_grid").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected zero vertical layout jump on category switch (${gridBounds.top} vs ${gridBoundsAfter.top})",
            abs(gridBounds.top.value - gridBoundsAfter.top.value) <= 1f
        )
    }
}


