package com.example

import com.example.data.BanglaLayer
import com.example.data.InputFieldType
import com.example.data.KeyboardLanguage
import com.example.data.PersonalWordEntity
import com.example.data.ReturnAction
import com.example.data.ShiftState
import com.example.data.TextReplacementEntity
import com.example.ime.BanglaConjunctEngine
import com.example.ime.BanglaLayouts
import com.example.ime.EmojiCatalog
import com.example.ime.EnglishLayouts
import com.example.ime.PredictionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyflowEngineUnitTest {

    private val predictor = PredictionEngine()

    @Test
    fun banglaVowelAfterConsonantConvertsToKar() {
        val (del, commit) = BanglaConjunctEngine.resolveCommit('ক', "আ")
        assertEquals(0, del)
        assertEquals("া", commit)

        val (del2, commit2) = BanglaConjunctEngine.resolveCommit('ম', "ই")
        assertEquals(0, del2)
        assertEquals("ি", commit2)
    }

    @Test
    fun banglaHasantaOnlyAfterConsonantAndFormsConjuncts() {
        val (delInvalid, commitInvalid) = BanglaConjunctEngine.resolveCommit(null, "্")
        assertEquals(0, delInvalid)
        assertEquals("", commitInvalid)

        val (delValid, commitValid) = BanglaConjunctEngine.resolveCommit('ক', "্")
        assertEquals(0, delValid)
        assertEquals("্", commitValid)

        val (delNext, commitNext) = BanglaConjunctEngine.resolveCommit('্', "ষ")
        assertEquals(0, delNext)
        assertEquals("ষ", commitNext)
    }

    @Test
    fun banglaSmartVowelCompositionAndDeletion() {
        val (del, commit) = BanglaConjunctEngine.resolveCommit('ে', "া")
        assertEquals(1, del)
        assertEquals("ো", commit)

        assertEquals(2, BanglaConjunctEngine.deleteLength("😀"))
        assertEquals(1, BanglaConjunctEngine.deleteLength("ক"))
    }

    @Test
    fun englishPredictionAndAutocorrectWork() {
        val res = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "teh",
            previousWord = "",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = false
        )
        assertEquals("the", res.autoCorrection)
        assertTrue(res.suggestions.contains("the"))
    }

    @Test
    fun personalDictionaryBlocksAutocorrect() {
        val res = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "Teh",
            previousWord = "",
            personalWords = listOf(PersonalWordEntity(word = "Teh")),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = false
        )
        assertNull(res.autoCorrection)
    }

    @Test
    fun textReplacementExpandsShortcut() {
        val replacements = listOf(TextReplacementEntity(shortcut = "omw", phrase = "On my way!"))
        assertEquals("On my way!", predictor.checkReplacement("omw", replacements))
        val res = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "omw",
            previousWord = "",
            personalWords = emptyList(),
            replacements = replacements,
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = false
        )
        assertTrue(res.suggestions.contains("On my way!"))
    }

    @Test
    fun banglaPredictionsAndBigramWork() {
        val res = predictor.predict(
            language = KeyboardLanguage.BANGLA,
            currentWord = "",
            previousWord = "আমি",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = false,
            enableEmojiSuggestion = false
        )
        assertTrue(res.suggestions.contains("ভালো"))
    }

    @Test
    fun emojiSearchAndSuggestionsWork() {
        val matches = EmojiCatalog.search("coffee")
        assertTrue(matches.any { it.emoji == "☕" })
        assertEquals("❤️", EmojiCatalog.suggestForWord("love"))
        assertNotNull(EmojiCatalog.byCategory.values.flatten().firstOrNull { it.skinTones.isNotEmpty() })
    }

    @Test
    fun layoutsContainExpectedRowsAndSpecialKeys() {
        val enAlpha = EnglishLayouts.alphaRows(ShiftState.SHIFTED, InputFieldType.EMAIL, ReturnAction.NEXT, false, true)
        assertEquals(4, enAlpha.size)
        assertEquals("Q", enAlpha[0][0].output)
        assertTrue(enAlpha[3].any { it.output == "@" })

        val enUrl = EnglishLayouts.alphaRows(ShiftState.OFF, InputFieldType.URL, ReturnAction.GO, false, true)
        assertTrue(enUrl[3].any { it.output == ".com" })

        val bnAlpha = BanglaLayouts.alphaRows(BanglaLayer.PRIMARY, InputFieldType.TEXT, ReturnAction.RETURN, false, true)
        assertEquals(4, bnAlpha.size)
        assertTrue(bnAlpha[2].any { it.output == "্" })
    }

    @Test
    fun quickPathDecodesSwipeTrailAndIgnoresTinyTap() {
        val tinyTap = listOf(com.example.ime.NormalizedPoint(0.2f, 0.2f), com.example.ime.NormalizedPoint(0.21f, 0.2f))
        assertTrue(com.example.ime.QuickPathEngine.decode(tinyTap).isEmpty())

        // Approximate swipe across t -> h -> e
        val trail = listOf(
            com.example.ime.NormalizedPoint(0.45f, 0.17f), // t
            com.example.ime.NormalizedPoint(0.49f, 0.30f),
            com.example.ime.NormalizedPoint(0.55f, 0.45f),
            com.example.ime.NormalizedPoint(0.60f, 0.50f), // h
            com.example.ime.NormalizedPoint(0.45f, 0.36f),
            com.example.ime.NormalizedPoint(0.32f, 0.25f),
            com.example.ime.NormalizedPoint(0.25f, 0.17f)  // e
        )
        val matches = com.example.ime.QuickPathEngine.decode(trail)
        assertTrue("Expected 'the' in $matches", matches.contains("the"))
    }

    @Test
    fun smartPunctuationHandlesQuotesEmDashAndSpacing() {
        assertEquals(0 to "“", com.example.ime.SmartPunctuation.transform("\"", "", true))
        assertEquals(0 to "”", com.example.ime.SmartPunctuation.transform("\"", "Hello", true))
        assertEquals(0 to "’", com.example.ime.SmartPunctuation.transform("'", "don", true))
        assertEquals(1 to "—", com.example.ime.SmartPunctuation.transform("-", "wait-", true))
        assertEquals(1 to ".", com.example.ime.SmartPunctuation.transform(".", "hello ", true))
        assertEquals(0 to "\"", com.example.ime.SmartPunctuation.transform("\"", "hello", false))
    }

    @Test
    fun expandedEmojiCatalogIncludesFlagsAndSequences() {
        val flags = EmojiCatalog.search("bangladesh")
        assertTrue(flags.any { it.emoji == "🇧🇩" })
        val family = EmojiCatalog.search("family")
        assertTrue(family.isNotEmpty())
        val math = EmojiCatalog.search("infinity")
        assertTrue(math.any { it.emoji == "∞" })
    }

    @Test
    fun liquidGlassAndMotionRespectAccessibilitySettings() {
        val liquid = com.example.ime.ui.resolveGlassMaterial(
            com.example.data.KeyboardSettings(glassStyle = com.example.data.GlassStyle.LIQUID_GLASS),
            isDark = false
        )
        assertTrue(liquid.isGlassActive)

        val reduced = com.example.ime.ui.resolveGlassMaterial(
            com.example.data.KeyboardSettings(
                glassStyle = com.example.data.GlassStyle.LIQUID_GLASS,
                reduceTransparency = true
            ),
            isDark = false
        )
        assertEquals(com.example.data.GlassStyle.CLASSIC, reduced.effectiveStyle)
        assertEquals(1.0f, reduced.surfaceAlpha, 0.001f)

        val motionOff = com.example.ime.ui.KeyboardMotionSpec.from(
            com.example.data.KeyboardSettings(reduceMotion = true)
        )
        assertEquals(0, motionOff.keyPressDurationMs)
        assertEquals(0, motionOff.layoutSwitchDurationMs)
    }

    @Test
    fun breakIteratorHandlesZwjFlagsDiacriticsAndBanglaNukta() {
        val family = "👨‍👩‍👧‍👦"
        assertEquals(family.length, BanglaConjunctEngine.deleteLength("Hi $family"))
        assertEquals(family.length, BanglaConjunctEngine.nextGraphemeLength("${family}x"))

        val flag = "🇧🇩"
        assertEquals(flag.length, BanglaConjunctEngine.deleteLength(flag))
        assertEquals(flag.length, BanglaConjunctEngine.nextGraphemeLength(flag))

        val accented = "e\u0301"
        assertEquals(accented.length, BanglaConjunctEngine.deleteLength("caf$accented"))

        val nukta = "\u09A1\u09BC" // ড় decomposed
        assertEquals(nukta.length, BanglaConjunctEngine.deleteLength(nukta))
        assertEquals(nukta.length, BanglaConjunctEngine.nextGraphemeLength(nukta))
    }

    @Test
    fun previewEditorSupportsFullTypingLifecycleAndEditing() {
        val ctrl = com.example.ime.PreviewEditorController()
        val settings = com.example.data.KeyboardSettings()
        val replacements = listOf(TextReplacementEntity(shortcut = "omw", phrase = "On my way!"))
        ctrl.syncConfig(settings = settings, replacements = replacements)

        // Auto-cap starts SHIFTED -> first letter uppercase, then resets to OFF
        assertEquals(ShiftState.SHIFTED, ctrl.shiftState)
        ctrl.onKeyPress(com.example.ime.KeySpec("en_h", "H", "H"))
        assertEquals("H", ctrl.textValue.text)
        assertEquals(ShiftState.OFF, ctrl.shiftState)

        // Regular lowercase letters
        listOf("e", "l", "l", "o").forEach {
            ctrl.onKeyPress(com.example.ime.KeySpec("en_$it", it, it))
        }
        assertEquals("Hello", ctrl.textValue.text)

        // Backspace deletes single letter
        ctrl.onKeyPress(com.example.ime.KeySpec("backspace", "", type = com.example.ime.KeyType.BACKSPACE))
        assertEquals("Hell", ctrl.textValue.text)

        // Enter inserts newline and re-enables auto-cap
        ctrl.onKeyPress(com.example.ime.KeySpec("return", "return", type = com.example.ime.KeyType.RETURN))
        assertEquals("Hell\n", ctrl.textValue.text)
        assertEquals(ShiftState.SHIFTED, ctrl.shiftState)

        // Space + text replacement expansion
        ctrl.clearText()
        ctrl.onKeyPress(com.example.ime.KeySpec("shift", "", type = com.example.ime.KeyType.SHIFT)) // OFF
        assertEquals(ShiftState.OFF, ctrl.shiftState)
        listOf("o", "m", "w").forEach {
            ctrl.onKeyPress(com.example.ime.KeySpec("en_$it", it, it))
        }
        ctrl.onKeyPress(com.example.ime.KeySpec("space", " ", " ", type = com.example.ime.KeyType.SPACE))
        assertEquals("On my way! ", ctrl.textValue.text)
        assertNotNull(ctrl.undoCorrection)

        // Undo auto-correction / replacement
        ctrl.onUndoAutoCorrection()
        assertEquals("omw ", ctrl.textValue.text)

        // Caps Lock toggle on double-tap Shift
        ctrl.onKeyPress(com.example.ime.KeySpec("shift", "", type = com.example.ime.KeyType.SHIFT))
        ctrl.onKeyPress(com.example.ime.KeySpec("shift", "", type = com.example.ime.KeyType.SHIFT))
        assertEquals(ShiftState.CAPS_LOCK, ctrl.shiftState)
        ctrl.onKeyPress(com.example.ime.KeySpec("shift", "", type = com.example.ime.KeyType.SHIFT))
        assertEquals(ShiftState.OFF, ctrl.shiftState)

        // Numbers & symbols mode switch
        ctrl.onKeyPress(com.example.ime.KeySpec("mode_left", "123", type = com.example.ime.KeyType.MODE_SWITCH, targetMode = "NUMBERS"))
        assertEquals(com.example.data.KeyboardLayoutMode.NUMBERS, ctrl.layoutMode)
        ctrl.onKeyPress(com.example.ime.KeySpec("num_7", "7", "7"))
        ctrl.onKeyPress(com.example.ime.KeySpec("to_symbols", "#+=", type = com.example.ime.KeyType.MODE_SWITCH, targetMode = "SYMBOLS"))
        assertEquals(com.example.data.KeyboardLayoutMode.SYMBOLS, ctrl.layoutMode)
        ctrl.onKeyPress(com.example.ime.KeySpec("sym1_#", "#", "#"))
        assertEquals("omw 7#", ctrl.textValue.text)

        // Double-space period
        ctrl.clearText()
        ctrl.onKeyPress(com.example.ime.KeySpec("shift", "", type = com.example.ime.KeyType.SHIFT))
        listOf("h", "i").forEach { ctrl.onKeyPress(com.example.ime.KeySpec("en_$it", it, it)) }
        ctrl.onKeyPress(com.example.ime.KeySpec("space", " ", " ", type = com.example.ime.KeyType.SPACE))
        ctrl.onKeyPress(com.example.ime.KeySpec("space", " ", " ", type = com.example.ime.KeyType.SPACE))
        assertEquals("hi. ", ctrl.textValue.text)

        // ZWJ emoji delete removes entire family emoji in one press
        ctrl.onEmojiSelected("👨‍👩‍👧‍👦")
        assertEquals("hi. 👨‍👩‍👧‍👦", ctrl.textValue.text)
        ctrl.onKeyPress(com.example.ime.KeySpec("backspace", "", type = com.example.ime.KeyType.BACKSPACE))
        assertEquals("hi. ", ctrl.textValue.text)

        // Autocorrect + undo
        ctrl.clearText()
        ctrl.onKeyPress(com.example.ime.KeySpec("shift", "", type = com.example.ime.KeyType.SHIFT))
        listOf("t", "e", "h").forEach { ctrl.onKeyPress(com.example.ime.KeySpec("en_$it", it, it)) }
        ctrl.onKeyPress(com.example.ime.KeySpec("space", " ", " ", type = com.example.ime.KeyType.SPACE))
        assertEquals("the ", ctrl.textValue.text)
        ctrl.onUndoAutoCorrection()
        assertEquals("teh ", ctrl.textValue.text)

        // QuickPath swipe + whole-word delete (switch back to ALPHA from SYMBOLS first)
        ctrl.onKeyPress(com.example.ime.KeySpec("mode_left", "ABC", type = com.example.ime.KeyType.MODE_SWITCH, targetMode = "ALPHA"))
        ctrl.clearText()
        val trail = listOf(
            com.example.ime.NormalizedPoint(0.45f, 0.17f),
            com.example.ime.NormalizedPoint(0.49f, 0.30f),
            com.example.ime.NormalizedPoint(0.55f, 0.45f),
            com.example.ime.NormalizedPoint(0.60f, 0.50f),
            com.example.ime.NormalizedPoint(0.45f, 0.36f),
            com.example.ime.NormalizedPoint(0.32f, 0.25f),
            com.example.ime.NormalizedPoint(0.25f, 0.17f)
        )
        ctrl.onSwipeTrailCompleted(trail)
        assertTrue(ctrl.textValue.text.isNotEmpty())
        ctrl.onKeyPress(com.example.ime.KeySpec("backspace", "", type = com.example.ime.KeyType.BACKSPACE))
        assertEquals("", ctrl.textValue.text)

        // Edit panel: Select All, Copy, Cut, Paste, Undo, Redo
        ctrl.clearText()
        ctrl.onKeyPress(com.example.ime.KeySpec("en_a", "A", "A"))
        ctrl.onKeyPress(com.example.ime.KeySpec("en_b", "b", "b"))
        var copied = ""
        ctrl.onTextEditAction(com.example.ime.ui.TextEditAction.SELECT_ALL)
        ctrl.onTextEditAction(com.example.ime.ui.TextEditAction.COPY, onWriteClipboard = { copied = it })
        assertEquals("Ab", copied)
        ctrl.onTextEditAction(com.example.ime.ui.TextEditAction.CUT, onWriteClipboard = { copied = it })
        assertEquals("", ctrl.textValue.text)
        ctrl.onTextEditAction(com.example.ime.ui.TextEditAction.PASTE)
        assertEquals("Ab", ctrl.textValue.text)
        ctrl.onTextEditAction(com.example.ime.ui.TextEditAction.UNDO)
        assertEquals("", ctrl.textValue.text)
        ctrl.onTextEditAction(com.example.ime.ui.TextEditAction.REDO)
        assertEquals("Ab", ctrl.textValue.text)

        // Bangla conjunct typing
        ctrl.clearText()
        ctrl.selectLanguage(KeyboardLanguage.BANGLA)
        ctrl.onKeyPress(com.example.ime.KeySpec("bn_ক", "ক", "ক"))
        ctrl.onKeyPress(com.example.ime.KeySpec("bn_hasanta", "্", "্", type = com.example.ime.KeyType.BANGLA_HASANTA))
        ctrl.onKeyPress(com.example.ime.KeySpec("bn_ষ", "ষ", "ষ"))
        assertEquals("ক্ষ", ctrl.textValue.text)

        // Password mode blocks suggestions and clipboard paste
        ctrl.setEditorFieldType(InputFieldType.PASSWORD)
        assertTrue(ctrl.suggestions.isEmpty())
        val beforePwd = ctrl.textValue.text
        ctrl.onClipboardPaste(com.example.data.ClipboardItemEntity(content = "secret", createdAt = 1L))
        assertEquals(beforePwd, ctrl.textValue.text)
    }

    @Test
    fun allTenThemePresetsProduceDistinctAccessibleMaterialsAndPalettes() {
        val presets = com.example.data.KeyboardThemePreset.entries
        assertEquals(10, presets.size)

        val resolvedKeys = presets.map { preset ->
            val settings = com.example.data.KeyboardSettings(
                activeThemePreset = preset,
                glassStyle = preset.recommendedGlass,
                cornerRadiusDp = 10f
            )
            val glass = com.example.ime.ui.resolveGlassMaterial(settings, isDark = false)
            assertEquals(10f, glass.cornerRadiusDp, 0.01f)
            val colors = com.example.ime.ui.resolveKeyboardColors(glass)
            Triple(preset, colors.background, colors.keyBg)
        }

        val amoled = resolvedKeys.first { it.first == com.example.data.KeyboardThemePreset.DEEP_AMOLED }
        assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), amoled.second)

        // Ensure at least 8 distinct background colors across the 10 presets in light context
        val distinctBgs = resolvedKeys.map { it.second }.distinct()
        assertTrue("Expected distinct theme backgrounds, got ${distinctBgs.size}", distinctBgs.size >= 8)

        // High contrast + reduce transparency forces solid classic fallback
        val fallback = com.example.ime.ui.resolveGlassMaterial(
            com.example.data.KeyboardSettings(
                activeThemePreset = com.example.data.KeyboardThemePreset.CRYSTAL_GLASS,
                reduceTransparency = true,
                highContrast = true
            ),
            isDark = true
        )
        assertEquals(com.example.data.GlassStyle.CLASSIC, fallback.effectiveStyle)
        assertEquals(1.0f, fallback.surfaceAlpha, 0.001f)
    }

    @Test
    fun customThemeSerializationRoundTripsSafely() {
        val sample = listOf(
            com.example.data.CustomThemeRecord(
                id = "t1",
                name = "Ocean Night",
                basePreset = com.example.data.KeyboardThemePreset.CUSTOM_GRADIENT,
                appearanceMode = com.example.data.AppearanceMode.DARK,
                glassStyle = com.example.data.GlassStyle.LIQUID_GLASS,
                glassIntensity = 0.8f,
                glassTransparency = 0.65f,
                keySurfaceOpacity = 0.84f,
                backgroundOpacity = 0.91f,
                glassBlurIntensity = 0.7f,
                glassReflectionIntensity = 0.75f,
                glassShadowDepth = 0.6f,
                glassHighlightIntensity = 0.82f,
                cornerRadiusDp = 11.5f,
                customGradientIndex = 1
            )
        )
        val encoded = com.example.data.KeyboardPreferences.encodeCustomThemes(sample)
        val decoded = com.example.data.KeyboardPreferences.decodeCustomThemes(encoded)
        assertEquals(1, decoded.size)
        assertEquals("Ocean Night", decoded[0].name)
        assertEquals(11.5f, decoded[0].cornerRadiusDp, 0.01f)
        assertEquals(1, decoded[0].customGradientIndex)
        assertEquals(com.example.data.KeyboardThemePreset.CUSTOM_GRADIENT, decoded[0].basePreset)
        assertTrue(com.example.data.KeyboardPreferences.decodeCustomThemes("").isEmpty())
    }

    @Test
    fun unifiedMotionSpecScalesProperlyAndHonorsReduceMotion() {
        val full = com.example.ime.ui.KeyboardMotionSpec.from(
            com.example.data.KeyboardSettings(reduceMotion = false, animationIntensity = 1.0f)
        )
        assertTrue(full.isActive)
        assertTrue(full.keyPressDurationMs > 0)
        assertTrue(full.popupDurationMs > 0)
        assertTrue(full.themeTransitionDurationMs > 0)
        assertTrue(full.screenTransitionDurationMs > 0)

        val off = com.example.ime.ui.KeyboardMotionSpec.from(
            com.example.data.KeyboardSettings(reduceMotion = true, animationIntensity = 1.0f)
        )
        assertEquals(0, off.keyPressDurationMs)
        assertEquals(0, off.popupDurationMs)
        assertEquals(0, off.themeTransitionDurationMs)
        assertEquals(0, off.screenTransitionDurationMs)
    }

    @Test
    fun bottomRowPlacesEmojiDirectlyBesideSpacebar() {
        val layouts = listOf(
            "en_alpha" to EnglishLayouts.alphaRows(ShiftState.OFF, InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true, showGlobeKey = true)[3],
            "en_alpha_1lang" to EnglishLayouts.alphaRows(ShiftState.OFF, InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true, showGlobeKey = false)[3],
            "en_numbers" to EnglishLayouts.numbersRows(InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true, showGlobeKey = true)[3],
            "en_symbols" to EnglishLayouts.symbolsRows(InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true, showGlobeKey = true)[3],
            "bn_alpha" to BanglaLayouts.alphaRows(BanglaLayer.PRIMARY, InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true, showGlobeKey = true)[3],
            "bn_numbers" to BanglaLayouts.numbersRows(InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true, showGlobeKey = true)[3]
        )
        layouts.forEach { (name, row) ->
            assertTrue("Globe key must be removed in $name: $row", row.none { it.type == com.example.ime.KeyType.GLOBE })
            val spaceIdx = row.indexOfFirst { it.type == com.example.ime.KeyType.SPACE }
            val emojiIdx = row.indexOfFirst { it.type == com.example.ime.KeyType.EMOJI }
            assertEquals("Emoji must be immediately left of Spacebar in $name", spaceIdx - 1, emojiIdx)
            assertEquals("Emoji must appear once in $name", 1, row.count { it.type == com.example.ime.KeyType.EMOJI })
        }
    }

    @Test
    fun smartPredictionSupportsTrigramsBigramsTypoDistanceAndBanglaMixedScript() {
        // Trigram: "how are" -> "you"
        val howAre = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "",
            previousWord = "are",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = false,
            previousTwoWords = "how are"
        )
        assertTrue("Expected 'you' for 'how are', got ${howAre.suggestions}", howAre.suggestions.contains("you"))

        // Trigram: "i love" -> "you"
        val iLove = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "",
            previousWord = "love",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = false,
            previousTwoWords = "i love"
        )
        assertTrue("Expected 'you' for 'i love', got ${iLove.suggestions}", iLove.suggestions.contains("you"))

        // Prefix completion for unseen dictionary word (not in personal/learned history)
        val prefix = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "keyb",
            previousWord = "",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = false
        )
        assertTrue("Expected 'keyboard' completion, got ${prefix.suggestions}", prefix.suggestions.any { it.equals("keyboard", ignoreCase = true) })

        // Edit distance typo correction
        val typo = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "tommorow",
            previousWord = "",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = false
        )
        assertTrue("Expected 'tomorrow' correction, got $typo", typo.suggestions.any { it.equals("tomorrow", ignoreCase = true) } || typo.autoCorrection.equals("tomorrow", ignoreCase = true))

        // Mixed-script typing: English active language, user types Bangla prefix
        val mixed = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "ধন্য",
            previousWord = "",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = false
        )
        assertTrue("Expected Bangla completion while in English mode, got ${mixed.suggestions}", mixed.suggestions.contains("ধন্যবাদ"))
    }

    @Test
    fun unicodeEmojiCatalogCoversAllNineCategoriesFlagsKeycapsZwjAndBilingualSearch() {
        val official = com.example.ime.EmojiCategory.officialCategories
        assertEquals(9, official.size)
        official.forEach { cat ->
            val items = EmojiCatalog.byCategory[cat].orEmpty()
            assertTrue("Category ${cat.id} should not be empty", items.isNotEmpty())
        }

        // Zero duplicates across the entire catalog
        val all = EmojiCatalog.allItems()
        val unique = all.map { it.emoji }.toSet()
        assertEquals("Catalog must contain zero duplicate emojis", unique.size, all.size)

        // Complete ISO flags + subdivision flags
        val flags = EmojiCatalog.byCategory[com.example.ime.EmojiCategory.FLAGS].orEmpty()
        assertTrue("Expected 245+ flags, found ${flags.size}", flags.size >= 245)
        assertTrue(flags.any { it.emoji == "🇧🇩" })
        assertTrue(flags.any { it.emoji == "🇺🇸" })
        assertTrue(flags.any { it.emoji == "🏴󠁧󠁢󠁥󠁮󠁧󠁿" })
        assertTrue(flags.any { it.emoji == "🏳️‍🌈" })

        // Keycaps & variation selectors & ZWJ family/profession sequences
        assertTrue(all.any { it.emoji == "#️⃣" })
        assertTrue(all.any { it.emoji == "0️⃣" })
        assertTrue(all.any { it.emoji == "👨‍👩‍👧‍👦" })
        assertTrue(all.any { it.emoji == "🧑‍💻" })

        // Skin tone variants generated on gesture emoji
        val wave = all.firstOrNull { it.emoji == "👋" }
        assertNotNull(wave)
        assertEquals(6, wave!!.skinTones.size)

        // Bilingual English + Bangla search
        assertTrue(EmojiCatalog.search("বাংলাদেশ").any { it.emoji == "🇧🇩" })
        assertTrue(EmojiCatalog.search("ভালোবাসা").any { it.emoji == "❤️" })
        assertTrue(EmojiCatalog.search("doctor").any { it.emoji == "🧑‍⚕️" || it.emoji == "👨‍⚕️" || it.emoji == "👩‍⚕️" })
    }

    @Test
    fun personalIntelligenceProtectsBanglishAndRanksContextPatterns() {
        // Banglish words must NOT be aggressively autocorrected to English words
        listOf("ami", "valo", "kivabe", "tumi", "dhonnobad").forEach { word ->
            val res = predictor.predict(
                language = KeyboardLanguage.ENGLISH,
                currentWord = word,
                previousWord = "",
                personalWords = emptyList(),
                replacements = emptyList(),
                learnedWords = emptyList(),
                enableAutoCorrect = true,
                enableEmojiSuggestion = false
            )
            assertNull("Banglish word '$word' should not be autocorrected to '${res.autoCorrection}'", res.autoCorrection)
        }

        // Learned context-separated trigram + rejection demotion
        val patterns = listOf(
            com.example.data.UserPatternEntity(
                contextKey = com.example.data.WritingContextKey.CHAT.name,
                patternType = "TRIGRAM",
                triggerKey = "ami chai",
                suggestion = "ekhon",
                languageTag = "banglish",
                acceptedCount = 8,
                rejectedCount = 0
            ),
            com.example.data.UserPatternEntity(
                contextKey = com.example.data.WritingContextKey.CHAT.name,
                patternType = "TRIGRAM",
                triggerKey = "ami chai",
                suggestion = "rejectedword",
                languageTag = "banglish",
                acceptedCount = 1,
                rejectedCount = 5
            )
        )
        val chatPred = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "",
            previousWord = "chai",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = false,
            previousTwoWords = "ami chai",
            writingContext = com.example.data.WritingContextKey.CHAT,
            personalPatterns = patterns
        )
        assertEquals("ekhon", chatPred.middleSuggestion)
        assertTrue("Rejected pattern should not appear", !chatPred.suggestions.contains("rejectedword"))
    }

    @Test
    fun dateTimePadAndUrlAlternatesExposeSmartKeys() {
        val dtRows = EnglishLayouts.numberPadRows(isPhone = false, isDecimal = false, isDateTime = true)
        val dtLabels = dtRows.flatten().map { it.output }
        assertTrue(dtLabels.contains("/"))
        assertTrue(
            "All non-backspace date/time pad keys should use light keycaps",
            dtRows.flatten().filter { it.type != com.example.ime.KeyType.BACKSPACE }.none { it.isDarkKey }
        )

        val pearlGlass = com.example.ime.ui.resolveGlassMaterial(
            com.example.data.KeyboardSettings(
                activeThemePreset = com.example.data.KeyboardThemePreset.LIQUID_GLASS,
                glassStyle = com.example.data.GlassStyle.LIQUID_GLASS
            ),
            isDark = false
        )
        val pearlColors = com.example.ime.ui.resolveKeyboardColors(pearlGlass)
        assertEquals(pearlColors.keyBg, pearlColors.specialKeyBg)

        val urlRows = EnglishLayouts.alphaRows(ShiftState.OFF, InputFieldType.URL, ReturnAction.GO, false, true)
        val slashKey = urlRows.flatten().firstOrNull { it.output == "/" }
        assertNotNull(slashKey)
        assertTrue(slashKey!!.alternates.contains(":"))
    }

    @Test
    fun banglaProbhatLayoutMatchesReferenceOrderingAndHasNoDuplicates() {
        val primary = BanglaLayouts.alphaRows(BanglaLayer.PRIMARY, InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true)
        val shifted = BanglaLayouts.alphaRows(BanglaLayer.SHIFTED, InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true)

        assertEquals(listOf("দ", "ূ", "ী", "র", "ট", "এ", "ু", "ি", "ও", "প", "ে", "ো"), primary[0].map { it.output })
        assertEquals(listOf("া", "স", "ড", "ত", "গ", "হ", "জ", "ক", "ল"), primary[1].map { it.output })
        val pRow3Chars = primary[2].filter { it.type == com.example.ime.KeyType.CHAR || it.type == com.example.ime.KeyType.BANGLA_HASANTA }.map { it.output }
        assertEquals(listOf("য়", "শ", "চ", "আ", "ব", "ন", "ম", "ৃ", "্"), pRow3Chars)

        assertEquals(listOf("ধ", "ঊ", "ঈ", "ড়", "ঠ", "ঐ", "উ", "ই", "ঔ", "ফ", "ৈ", "ৌ"), shifted[0].map { it.output })
        assertEquals(listOf("অ", "ষ", "ঢ", "থ", "ঘ", "ঃ", "ঝ", "খ", "ং"), shifted[1].map { it.output })
        val sRow3Chars = shifted[2].filter { it.type == com.example.ime.KeyType.CHAR }.map { it.output }
        assertEquals(listOf("য", "ঢ়", "ছ", "ঋ", "ভ", "ণ", "ঙ", "ৎ", "ঁ"), sRow3Chars)

        // Zero duplicate outputs across primary & shifted alpha rows
        val primaryOutputs = (primary[0] + primary[1] + primary[2].filter { it.output.isNotEmpty() }).map { it.output }
        assertEquals(primaryOutputs.toSet().size, primaryOutputs.size)
        val shiftedOutputs = (shifted[0] + shifted[1] + shifted[2].filter { it.output.isNotEmpty() }).map { it.output }
        assertEquals(shiftedOutputs.toSet().size, shiftedOutputs.size)

        // All vowels, kars, and consonants reachable (directly or via alternate)
        val reachable = (primary.flatten() + shifted.flatten()).flatMap { listOf(it.output) + it.alternates }.toSet()
        listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "ঋ", "এ", "ঐ", "ও", "ঔ", "ঞ", "ৎ", "য", "য়", "ড়", "ঢ়", "ৃ", "্").forEach {
            assertTrue("Expected Bengali glyph '$it' to be reachable", it in reachable)
        }
    }

    @Test
    fun passwordModeShowsOptionalNumberRowAndDirectAtKey() {
        val pwdOn = EnglishLayouts.alphaRows(ShiftState.OFF, InputFieldType.PASSWORD, ReturnAction.DONE, showEmojiKey = true, passwordNumberRowEnabled = true)
        assertEquals(5, pwdOn.size)
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), pwdOn[0].map { it.output })
        assertTrue(pwdOn[4].any { it.output == "@" })

        val visPwdOn = EnglishLayouts.alphaRows(ShiftState.OFF, InputFieldType.VISIBLE_PASSWORD, ReturnAction.DONE, showEmojiKey = true, passwordNumberRowEnabled = true)
        assertEquals(5, visPwdOn.size)
        assertTrue(visPwdOn[4].any { it.output == "@" })

        val pwdOff = EnglishLayouts.alphaRows(ShiftState.OFF, InputFieldType.PASSWORD, ReturnAction.DONE, showEmojiKey = true, passwordNumberRowEnabled = false)
        assertEquals(4, pwdOff.size)
        assertTrue(pwdOff[3].any { it.output == "@" })

        val bnPwdOn = BanglaLayouts.alphaRows(BanglaLayer.PRIMARY, InputFieldType.PASSWORD, ReturnAction.DONE, showEmojiKey = true, passwordNumberRowEnabled = true)
        assertEquals(5, bnPwdOn.size)
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), bnPwdOn[0].map { it.output })

        val allSymOutputs = (EnglishLayouts.numbersRows(InputFieldType.PASSWORD, ReturnAction.DONE, true, false) +
            EnglishLayouts.symbolsRows(InputFieldType.PASSWORD, ReturnAction.DONE, true, false))
            .flatten().map { it.output }.toSet()
        listOf("@", "#", "$", "%", "&", "*", "!", "?", "_", "-", "+", "=", ".").forEach {
            assertTrue("Expected symbol '$it' reachable in Numbers/Symbols", it in allSymOutputs)
        }
    }

    @Test
    fun animationModesDefaultToBoostAndScaleProperly() {
        val defaults = com.example.data.KeyboardSettings()
        assertEquals(com.example.data.AnimationMode.ANIMATION_BOOST, defaults.animationMode)

        val boost = com.example.ime.ui.KeyboardMotionSpec.from(
            com.example.data.KeyboardSettings(animationMode = com.example.data.AnimationMode.ANIMATION_BOOST)
        )
        val balanced = com.example.ime.ui.KeyboardMotionSpec.from(
            com.example.data.KeyboardSettings(animationMode = com.example.data.AnimationMode.BALANCED)
        )
        val light = com.example.ime.ui.KeyboardMotionSpec.from(
            com.example.data.KeyboardSettings(animationMode = com.example.data.AnimationMode.LIGHTWEIGHT)
        )
        val off = com.example.ime.ui.KeyboardMotionSpec.from(
            com.example.data.KeyboardSettings(animationMode = com.example.data.AnimationMode.REDUCE_MOTION)
        )

        assertTrue(boost.isBoost && boost.glassSheenMotionEnabled)
        assertTrue(balanced.isBalanced && balanced.glassSheenMotionEnabled)
        assertTrue(light.isLightweight && !light.glassSheenMotionEnabled)
        assertTrue(!off.isActive)
        assertTrue(boost.layoutSwitchDurationMs > balanced.layoutSwitchDurationMs)
        assertTrue(balanced.layoutSwitchDurationMs > light.layoutSwitchDurationMs)
        assertEquals(0, off.layoutSwitchDurationMs)
    }

    @Test
    fun glassPresetsAreTrulyTranslucentWhileClassicAndAccessibilityStaySolid() {
        val opaquePresets = setOf(
            com.example.data.KeyboardThemePreset.CLASSIC_LIGHT,
            com.example.data.KeyboardThemePreset.CLASSIC_DARK,
            com.example.data.KeyboardThemePreset.MINIMAL_MONOCHROME,
            com.example.data.KeyboardThemePreset.DEEP_AMOLED
        )
        com.example.data.KeyboardThemePreset.entries.forEach { preset ->
            val settings = com.example.data.KeyboardSettings(
                activeThemePreset = preset,
                glassStyle = preset.recommendedGlass
            )
            listOf(false, true).forEach { isDark ->
                val glass = com.example.ime.ui.resolveGlassMaterial(settings, isDark, liveBlurActive = true)
                val colors = com.example.ime.ui.resolveKeyboardColors(glass)
                if (preset in opaquePresets) {
                    assertEquals("Opaque preset $preset backgroundAlpha", 1.0f, glass.backgroundAlpha, 0.001f)
                    assertEquals("Opaque preset $preset surfaceAlpha", 1.0f, glass.surfaceAlpha, 0.001f)
                    assertEquals("Opaque preset $preset keyBg.alpha", 1.0f, colors.keyBg.alpha, 0.001f)
                } else {
                    assertTrue(
                        "Glass preset $preset (dark=$isDark) backgroundAlpha=${glass.backgroundAlpha} must show background through",
                        glass.backgroundAlpha < 0.85f
                    )
                    assertTrue(
                        "Glass preset $preset (dark=$isDark) surfaceAlpha=${glass.surfaceAlpha} must remain readable",
                        glass.surfaceAlpha >= 0.54f
                    )
                    assertTrue(
                        "Glass preset $preset (dark=$isDark) popupAlpha=${glass.popupAlpha} must be crispest layer",
                        glass.popupAlpha >= glass.surfaceAlpha
                    )
                    assertTrue(
                        "Glass preset $preset (dark=$isDark) background color alpha must match glass tray",
                        colors.background.alpha < 0.86f
                    )
                }
            }
        }

        // Accessibility overrides must always force solid 1.0f surfaces
        val reduceTrans = com.example.ime.ui.resolveGlassMaterial(
            com.example.data.KeyboardSettings(reduceTransparency = true),
            isDark = false,
            liveBlurActive = true
        )
        assertEquals(1.0f, reduceTrans.backgroundAlpha, 0.001f)
        assertEquals(1.0f, reduceTrans.surfaceAlpha, 0.001f)
        assertEquals(0.0f, reduceTrans.contourGlowAlpha, 0.001f)

        val highContrast = com.example.ime.ui.resolveGlassMaterial(
            com.example.data.KeyboardSettings(highContrast = true),
            isDark = true,
            liveBlurActive = true
        )
        assertEquals(1.0f, highContrast.backgroundAlpha, 0.001f)
        assertEquals(1.0f, highContrast.surfaceAlpha, 0.001f)

        // Per-app glass override adapts tray opacity for target app only
        val perAppSettings = com.example.data.KeyboardSettings(
            backgroundOpacity = 0.54f,
            perAppGlassProfiles = mapOf("com.whatsapp" to 0.34f)
        )
        val waGlass = com.example.ime.ui.resolveGlassMaterial(
            perAppSettings, isDark = false, liveBlurActive = true, hostPackageName = "com.whatsapp"
        )
        val otherGlass = com.example.ime.ui.resolveGlassMaterial(
            perAppSettings, isDark = false, liveBlurActive = true, hostPackageName = "com.android.chrome"
        )
        assertEquals(0.34f, waGlass.backgroundAlpha, 0.001f)
        assertTrue(otherGlass.backgroundAlpha > waGlass.backgroundAlpha + 0.08f)

        // Performance tier CRITICAL disables blur factor and dynamic light trail
        val trailSettings = com.example.data.KeyboardSettings(dynamicLightTrailEnabled = true)
        val normalGlass = com.example.ime.ui.resolveGlassMaterial(trailSettings, false, true, com.example.ime.PerformanceTier.NORMAL)
        val criticalGlass = com.example.ime.ui.resolveGlassMaterial(trailSettings, false, true, com.example.ime.PerformanceTier.CRITICAL)
        assertTrue(normalGlass.dynamicLightTrailActive)
        assertTrue(!criticalGlass.dynamicLightTrailActive)
        assertEquals(0f, criticalGlass.blurFactor, 0.001f)
    }

    @Test
    fun fastKeyPopupShowsFrameZeroProportionalAndClearsImmediately() = kotlinx.coroutines.runBlocking {
        val popup = com.example.ime.ui.FastKeyPopupState()
        val motion = com.example.ime.ui.KeyboardMotionSpec.from(com.example.data.KeyboardSettings())
        popup.show(
            scope = this,
            id = "en_q",
            text = "Q",
            bangla = false,
            xPx = 42f,
            yPx = 12f,
            liftDistancePx = 14f,
            motion = motion,
            popupWidthPx = 110f,
            popupHeightPx = 118f
        )
        assertTrue(popup.isVisible)
        assertEquals(1f, popup.instantAlpha, 0.001f)
        assertEquals(110f, popup.widthPx, 0.001f)
        assertEquals(118f, popup.heightPx, 0.001f)
        assertEquals("Q", popup.label)

        popup.hideImmediately()
        assertTrue(!popup.isVisible)
        assertEquals(0f, popup.instantAlpha, 0.001f)
    }

    @Test
    fun smartPunctuationAutoPairsAndDetectsDuplicateWords() {
        assertEquals(")", com.example.ime.SmartPunctuation.autoPairClosing("(", "", enabled = true))
        assertEquals("]", com.example.ime.SmartPunctuation.autoPairClosing("[", "a", enabled = true))
        assertEquals("}", com.example.ime.SmartPunctuation.autoPairClosing("{", " ", enabled = true))
        assertEquals("\"", com.example.ime.SmartPunctuation.autoPairClosing("\"", " ", enabled = true))
        assertEquals("'", com.example.ime.SmartPunctuation.autoPairClosing("'", " ", enabled = true))
        assertEquals(null, com.example.ime.SmartPunctuation.autoPairClosing("'", "don", enabled = true))
        assertEquals(null, com.example.ime.SmartPunctuation.autoPairClosing("(", "", enabled = false))

        assertEquals("the", com.example.ime.SmartPunctuation.detectDuplicateWord("I saw the the ", enabled = true))
        assertEquals("ami", com.example.ime.SmartPunctuation.detectDuplicateWord("ami ami", enabled = true))
        assertEquals(null, com.example.ime.SmartPunctuation.detectDuplicateWord("I saw the cat", enabled = true))
        assertEquals(null, com.example.ime.SmartPunctuation.detectDuplicateWord("2026 2026", enabled = true))
        assertEquals(null, com.example.ime.SmartPunctuation.detectDuplicateWord("the the ", enabled = false))
    }

    @Test
    fun dedicatedNumberRowAddsTopNumbersInNormalTextForEnglishAndBangla() {
        val enNormal = EnglishLayouts.alphaRows(ShiftState.OFF, InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true, dedicatedNumberRowEnabled = false)
        assertEquals(4, enNormal.size)
        val enWithNumbers = EnglishLayouts.alphaRows(ShiftState.OFF, InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true, dedicatedNumberRowEnabled = true)
        assertEquals(5, enWithNumbers.size)
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), enWithNumbers[0].map { it.output })

        val bnWithNumbers = BanglaLayouts.alphaRows(BanglaLayer.PRIMARY, InputFieldType.TEXT, ReturnAction.RETURN, showEmojiKey = true, dedicatedNumberRowEnabled = true)
        assertEquals(5, bnWithNumbers.size)
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), bnWithNumbers[0].map { it.output })
    }

    @Test
    fun previewControllerGuardsSensitiveFieldsSupportsAutoPairDuplicatesAndSwipeDelete() {
        val preview = com.example.ime.PreviewEditorController()
        val settings = com.example.data.KeyboardSettings(
            autoPairBracketsEnabled = true,
            duplicateWordDetectionEnabled = true,
            backspaceSwipeDeleteEnabled = true,
            autoCorrectionEnabled = false,
            smartPunctuationEnabled = false
        )
        preview.syncConfig(settings)

        // Auto-pair bracket in normal TEXT field
        preview.onKeyPress(com.example.ime.KeySpec("lparen", "(", "(", com.example.ime.KeyType.CHAR))
        assertEquals("()", preview.textValue.text)
        assertEquals(1, preview.textValue.selection.start)

        // Duplicate word detection & one-tap cleanup
        preview.clearText()
        "hello hello ".forEach { ch ->
            preview.onKeyPress(com.example.ime.KeySpec("k_$ch", ch.toString(), ch.toString(), com.example.ime.KeyType.CHAR))
        }
        assertEquals("hello", preview.duplicateWord)
        preview.onRemoveDuplicateWord()
        assertEquals("hello ", preview.textValue.text)
        assertEquals(null, preview.duplicateWord)

        // Backspace swipe-left whole-word delete
        preview.onBackspaceSwipeDeleteWord()
        assertEquals("", preview.textValue.text)

        // PIN and VISIBLE_PASSWORD must disable auto-pair, duplicate detection, and copy/cut/paste
        listOf(InputFieldType.PIN, InputFieldType.VISIBLE_PASSWORD, InputFieldType.PASSWORD).forEach { sensitive ->
            preview.clearText()
            preview.setEditorFieldType(sensitive)
            preview.onKeyPress(com.example.ime.KeySpec("lparen", "(", "(", com.example.ime.KeyType.CHAR))
            assertEquals("Expected no auto-pair in $sensitive", "(", preview.textValue.text)
            assertEquals("Expected no duplicate alert in $sensitive", null, preview.duplicateWord)
            var wroteClip = false
            preview.onTextEditAction(com.example.ime.ui.TextEditAction.SELECT_ALL)
            preview.onTextEditAction(
                com.example.ime.ui.TextEditAction.COPY,
                systemClipboardText = "secret",
                onWriteClipboard = { wroteClip = true }
            )
            assertTrue("Expected COPY blocked in $sensitive", !wroteClip)
        }
    }

    @Test
    fun clipboardRetentionDefaultsToThreeHoursAndProtectsPinnedItems() {
        val retention = com.example.data.ClipboardRetention
        assertEquals(3, retention.DEFAULT_HOURS)
        assertEquals(listOf(1, 2, 3, 6, 12, 24), retention.allowedHours)
        assertEquals(3, retention.normalizeHours(99))
        assertEquals(6, retention.normalizeHours(6))

        val now = 1_700_000_000_000L
        val expires3h = retention.expiresAtFor(capturedAtMs = now, retentionHours = 3)
        assertEquals(now + 3L * 3600L * 1000L, expires3h)

        val pinned = com.example.data.ClipboardItemEntity(content = "pin", createdAt = now, isPinned = true, expiresAtMillis = 0L)
        val fresh = com.example.data.ClipboardItemEntity(content = "fresh", createdAt = now, isPinned = false, expiresAtMillis = expires3h)
        val soon = com.example.data.ClipboardItemEntity(content = "soon", createdAt = now, isPinned = false, expiresAtMillis = now + 20L * 60_000L)
        val subMin = com.example.data.ClipboardItemEntity(content = "submin", createdAt = now, isPinned = false, expiresAtMillis = now + 30_000L)
        val past = com.example.data.ClipboardItemEntity(content = "past", createdAt = now, isPinned = false, expiresAtMillis = now - 1000L)

        assertTrue(!retention.isExpired(pinned, now + 999_999_999L))
        assertTrue(!retention.isExpired(fresh, now))
        assertTrue(retention.isExpired(fresh, expires3h + 1L))

        assertTrue(!retention.isExpiringSoon(fresh, now))
        assertTrue(retention.isExpiringSoon(soon, now))
        assertTrue(!retention.isExpiringSoon(pinned, now))

        assertEquals("Permanent", retention.formatRemaining(pinned, now))
        assertEquals("2h 59m left", retention.formatRemaining(fresh, now + 60_000L))
        assertEquals("20m left", retention.formatRemaining(soon, now))
        assertEquals("1m left", retention.formatRemaining(subMin, now))
        assertEquals("Expired", retention.formatRemaining(past, now))
    }

    @Test
    fun emojiSenseHandlesNegationEmotionAndBanglaBanglishStrictlyAsEmojis() {
        val happy = com.example.ime.EmojiSenseEngine.suggest("I am happy today", "", isBanglaContext = false)
        val notHappy = com.example.ime.EmojiSenseEngine.suggest("I am not happy today", "", isBanglaContext = false)
        assertTrue("Expected happy emojis, got $happy", happy.isNotEmpty())
        assertTrue("Expected sad/negated emojis, got $notHappy", notHappy.isNotEmpty())
        assertTrue("Negated sentence must differ from positive: pos=$happy neg=$notHappy", happy.first() != notHappy.first())

        val miss = com.example.ime.EmojiSenseEngine.suggest("I miss you", "", isBanglaContext = false)
        assertTrue("Expected heart/miss emoji, got $miss", miss.any { it in listOf("🥺", "💔", "❤️", "😢") })

        val dontLike = com.example.ime.EmojiSenseEngine.suggest("I don't like this", "", isBanglaContext = false)
        assertTrue("Expected negative reaction emoji, got $dontLike", dontLike.any { it in listOf("👎", "😕", "😒", "🙅") })

        val bnHappy = com.example.ime.EmojiSenseEngine.suggest("আমি অনেক খুশি", "", isBanglaContext = true)
        val bnSad = com.example.ime.EmojiSenseEngine.suggest("আমার ভালো লাগছে না", "", isBanglaContext = true)
        assertTrue("Expected Bangla happy emoji, got $bnHappy", bnHappy.isNotEmpty())
        assertTrue("Expected Bangla negated sad emoji, got $bnSad", bnSad.isNotEmpty())
        assertTrue("Bangla negation must differ: pos=$bnHappy neg=$bnSad", bnHappy.first() != bnSad.first())

        val banglishSad = com.example.ime.EmojiSenseEngine.suggest("ajke mon kharap", "", isBanglaContext = false)
        assertTrue("Expected Banglish sad emoji, got $banglishSad", banglishSad.isNotEmpty())

        // Every returned candidate must be strictly emoji-only (no letters/digits)
        (happy + notHappy + miss + dontLike + bnHappy + bnSad + banglishSad).forEach { candidate ->
            assertTrue("EmojiSense must return emoji only, got '$candidate'", candidate.none { it.isLetterOrDigit() })
        }
    }

    @Test
    fun smartSenseAndStrictThreeSlotPredictionSeparateResponsibilities() {
        val typoRes = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "definately",
            previousWord = "",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = true,
            sentenceBeforeCursor = "I am definately"
        )
        assertEquals("definitely", typoRes.leftSuggestion.lowercase())
        assertTrue(
            "Right slot must be strictly emoji-only, got ${typoRes.emojiSuggestions}",
            typoRes.emojiSuggestions.isNotEmpty() && typoRes.emojiSuggestions.first().none { it.isLetterOrDigit() }
        )

        val bnNext = predictor.predict(
            language = KeyboardLanguage.BANGLA,
            currentWord = "",
            previousWord = "তোমাকে",
            previousTwoWords = "আমি তোমাকে",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = false,
            enableEmojiSuggestion = true,
            sentenceBeforeCursor = "আমি তোমাকে "
        )
        assertTrue(
            "Expected ভালোবাসি in Bangla smart sense for 'আমি তোমাকে', got left='${bnNext.leftSuggestion}' mid='${bnNext.middleSuggestion}'",
            bnNext.leftSuggestion.contains("ভালোবাসি") || bnNext.middleSuggestion.contains("ভালোবাসি") || bnNext.suggestions.contains("ভালোবাসি")
        )

        val enCtx = predictor.predict(
            language = KeyboardLanguage.ENGLISH,
            currentWord = "becuse",
            previousWord = "",
            personalWords = emptyList(),
            replacements = emptyList(),
            learnedWords = emptyList(),
            enableAutoCorrect = true,
            enableEmojiSuggestion = true,
            sentenceBeforeCursor = "becuse"
        )
        assertEquals("because", enCtx.leftSuggestion.lowercase())
    }

    @Test
    fun emojiMoodIntelligenceCoversAllSeventeenMoodsAndShifts() {
        val cases = listOf(
            "I am so happy today" to com.example.ime.EmojiMood.HAPPINESS,
            "Feeling so sad right now" to com.example.ime.EmojiMood.SADNESS,
            "I love you forever" to com.example.ime.EmojiMood.LOVE,
            "I am furious about this" to com.example.ime.EmojiMood.ANGER,
            "That joke was hilarious haha" to com.example.ime.EmojiMood.HUMOR,
            "Yeah right, oh great" to com.example.ime.EmojiMood.SARCASM,
            "That's amazing!" to com.example.ime.EmojiMood.EXCITEMENT,
            "I am exhausted" to com.example.ime.EmojiMood.DISAPPOINTMENT,
            "Omg I am shocked" to com.example.ime.EmojiMood.SURPRISE,
            "I am scared of the dark" to com.example.ime.EmojiMood.FEAR,
            "Thank you so much" to com.example.ime.EmojiMood.GRATITUDE,
            "Never give up, you got this" to com.example.ime.EmojiMood.MOTIVATION,
            "I feel so alone tonight" to com.example.ime.EmojiMood.LONELINESS,
            "You are my best friend" to com.example.ime.EmojiMood.FRIENDSHIP,
            "Happy birthday!" to com.example.ime.EmojiMood.CELEBRATION,
            "Finally done, time to relax" to com.example.ime.EmojiMood.RELAXATION,
            "I have no idea what happened" to com.example.ime.EmojiMood.CONFUSION
        )
        cases.forEach { (text, expected) ->
            val detected = com.example.ime.EmojiSenseEngine.detectMood(text)
            assertEquals("Expected $expected for '$text'", expected, detected)
        }
        assertEquals(com.example.ime.EmojiMood.SADNESS, com.example.ime.EmojiSenseEngine.detectMood("I am not happy"))
        assertEquals(listOf("😩", "🥱", "😴"), com.example.ime.EmojiSenseEngine.suggest("I am exhausted", "", false))
        assertEquals(listOf("😮‍💨", "🎉", "😌"), com.example.ime.EmojiSenseEngine.suggest("Finally done", "", false))
        assertEquals(listOf("🤩", "✨", "🔥"), com.example.ime.EmojiSenseEngine.suggest("That's amazing", "", false))
    }

    @Test
    fun emojiCombinationsSearchAutocompleteInfoAndSkinToneMemoryWork() {
        val missCombos = com.example.ime.EmojiSenseEngine.suggestCombinations("I miss you", learnedCombos = listOf("☕✨"))
        assertTrue(missCombos.contains("🥺❤️"))
        assertTrue(missCombos.contains("☕✨"))

        val bdayCombos = com.example.ime.EmojiSenseEngine.suggestCombinations("happy birthday")
        assertTrue(bdayCombos.contains("🎂🎉"))

        // Banglish synonym search
        val banglishLove = com.example.ime.EmojiCatalog.search("bhalobasha")
        assertTrue(banglishLove.any { it.emoji == "❤️" })

        // Typo-tolerant fallback search
        val typoHappy = com.example.ime.EmojiCatalog.search("happpy")
        assertTrue("Expected typo-tolerant search for 'happpy' to return smiling/happy emojis", typoHappy.isNotEmpty())

        // Autocomplete combines recent searches & prefix matches
        val ac = com.example.ime.EmojiCatalog.autocompleteQueries("lo", listOf("lovely"))
        assertTrue(ac.firstOrNull() == "lovely")
        assertTrue(ac.contains("love"))

        // EmojiInfo metadata
        val heart = com.example.ime.EmojiCatalog.itemFor("❤️")
        val info = com.example.ime.EmojiCatalog.infoFor(heart)
        assertTrue(info.name.isNotBlank())
        assertTrue(info.meaning.isNotBlank())
        assertTrue(info.keywords.isNotEmpty())

        // Preferred skin tone application
        val wave = com.example.ime.EmojiCatalog.itemFor("👋")
        assertTrue(wave.skinTones.isNotEmpty())
        val medLight = "\uD83C\uDFFC"
        val applied = com.example.ime.EmojiCatalog.applyPreferredSkinTone(wave, medLight)
        assertTrue("Expected preferred tone modifier to be applied", applied.contains(medLight))
        assertEquals(wave.emoji, com.example.ime.EmojiCatalog.applyPreferredSkinTone(wave, ""))
    }

    @Test
    fun adaptivePerformanceTierDowngradesMotionAndHapticsRespectCategoryToggles() {
        val boostSettings = com.example.data.KeyboardSettings(
            animationMode = com.example.data.AnimationMode.ANIMATION_BOOST,
            animationIntensity = 1.0f
        )
        val normal = com.example.ime.ui.KeyboardMotionSpec.from(boostSettings, com.example.ime.PerformanceTier.NORMAL)
        val conservative = com.example.ime.ui.KeyboardMotionSpec.from(boostSettings, com.example.ime.PerformanceTier.CONSERVATIVE)
        val critical = com.example.ime.ui.KeyboardMotionSpec.from(boostSettings, com.example.ime.PerformanceTier.CRITICAL)

        assertEquals(com.example.data.AnimationMode.ANIMATION_BOOST, normal.effectiveMode)
        assertEquals(com.example.data.AnimationMode.BALANCED, conservative.effectiveMode)
        assertEquals(com.example.data.AnimationMode.LIGHTWEIGHT, critical.effectiveMode)
        assertTrue(critical.layoutSwitchDurationMs < normal.layoutSwitchDurationMs)

        val customHaptics = com.example.data.KeyboardSettings(
            hapticsEnabled = true,
            hapticKeypress = true,
            hapticEmoji = false,
            hapticBackspace = true
        )
        assertTrue(com.example.ime.HapticCategory.KEYPRESS.isEnabledIn(customHaptics))
        assertTrue(!com.example.ime.HapticCategory.EMOJI.isEnabledIn(customHaptics))
        assertTrue(com.example.ime.HapticCategory.BACKSPACE.isEnabledIn(customHaptics))

        val masterOff = customHaptics.copy(hapticsEnabled = false)
        assertTrue(!com.example.ime.HapticCategory.KEYPRESS.isEnabledIn(masterOff))
    }

    @Test
    fun threeTypeEmojiEngineSeparatesGroupsAndPreventsDuplicates() {
        com.example.ime.ThreeTypeEmojiEngine.clearCache()
        val settings = com.example.data.KeyboardSettings()
        val sentences = listOf(
            "I am missing you so much",
            "Today was a beautiful day",
            "I am angry with you",
            "I am not happy",
            "আমি তোমাকে ভালোবাসি",
            "mon kharap",
            "yeah right"
        )
        sentences.forEach { sentence ->
            val result = com.example.ime.ThreeTypeEmojiEngine.analyze(sentence, settings = settings)
            assertTrue("Text match missing for '$sentence'", result.textMatch.isNotEmpty())
            assertTrue("Feeling match missing for '$sentence'", result.feelingMatch.isNotEmpty())
            assertTrue("Aesthetic match missing for '$sentence'", result.aestheticMatch.isNotEmpty())
            val all = result.allDisplayed()
            assertEquals("Duplicate emoji found across groups for '$sentence': $all", all.size, all.distinct().size)
        }
        val missing = com.example.ime.ThreeTypeEmojiEngine.analyze("I am missing you so much", settings = settings)
        assertEquals("missing_you", missing.contextKey)
        val notHappy = com.example.ime.ThreeTypeEmojiEngine.analyze("I am not happy", settings = settings)
        assertEquals("not_happy", notHappy.contextKey)
    }

    @Test
    fun personalEmojiEngineEnforcesEvidenceGatingAndIgnoreDecay() {
        val sparseSettings = com.example.data.KeyboardSettings(
            personalEmojiLearningEnabled = true,
            emojiStylePreference = com.example.data.EmojiStylePreference.AUTO,
            emojiUsageCounts = mapOf("😂" to 2)
        )
        val sparseProfile = com.example.ime.PersonalEmojiEngine.buildProfile(sparseSettings)
        assertEquals(com.example.data.EmojiStylePreference.AESTHETIC, sparseProfile.resolvedStyle)

        val funnySettings = com.example.data.KeyboardSettings(
            personalEmojiLearningEnabled = true,
            emojiStylePreference = com.example.data.EmojiStylePreference.AUTO,
            emojiUsageCounts = mapOf("😂" to 5, "🤣" to 4, "💀" to 2)
        )
        val funnyProfile = com.example.ime.PersonalEmojiEngine.buildProfile(funnySettings)
        assertEquals(com.example.data.EmojiStylePreference.FUNNY, funnyProfile.resolvedStyle)

        // Ignore decay demotes repeatedly ignored candidates without dropping valid semantics
        val decaySettings = com.example.data.KeyboardSettings(
            personalEmojiLearningEnabled = true,
            emojiIgnoredCounts = mapOf("A" to 8, "B" to 0, "C" to 0)
        )
        val decayProfile = com.example.ime.PersonalEmojiEngine.buildProfile(decaySettings)
        val ranked = com.example.ime.PersonalEmojiEngine.rankAndFilter(
            baseCandidates = listOf("A", "B", "C"),
            contextKey = "test_ctx",
            profile = decayProfile,
            excluded = emptySet(),
            limit = 3
        )
        assertEquals(listOf("A", "B", "C").toSet(), ranked.toSet())
        // Semantic gap is 100 per step, decay max is 66, so rank preserves semantic primary order
        assertEquals("A", ranked.first())

        // Disabled learning ignores usage counts and context preferences
        val disabledProfile = com.example.ime.PersonalEmojiEngine.buildProfile(
            funnySettings.copy(personalEmojiLearningEnabled = false)
        )
        assertTrue(disabledProfile.usageCounts.isEmpty())
        assertTrue(disabledProfile.contextPrefs.isEmpty())
    }

    @Test
    fun expandedEmojiLibraryHasValidUniqueEntriesAndHonestStats() {
        val stats = com.example.ime.EmojiCatalog.libraryStats()
        println(
            "EMOJI_LIBRARY_STATS: base=${stats.uniqueBaseEmojis} " +
                "variants=${stats.validSequenceAndToneVariants} " +
                "kaomoji=${stats.kaomojiCount} " +
                "emoticons=${stats.textEmoticonCount} " +
                "decorative=${stats.decorativeSymbolCount} " +
                "combos=${stats.combinationCount} " +
                "keywords=${stats.totalSearchableKeywordEntries}"
        )
        assertTrue("Expected positive base emojis", stats.uniqueBaseEmojis > 200)
        assertTrue("Expected positive kaomoji", stats.kaomojiCount > 30)
        assertTrue("Expected positive text emoticons", stats.textEmoticonCount > 20)
        assertTrue("Expected positive decorative symbols", stats.decorativeSymbolCount > 20)
        assertTrue("Expected positive combinations", stats.combinationCount >= 20)
        assertTrue("Expected rich searchable keywords", stats.totalSearchableKeywordEntries > stats.uniqueBaseEmojis)

        com.example.ime.EmojiCollection.entries.forEach { col ->
            val items = com.example.ime.EmojiCatalog.itemsForCollection(col)
            assertTrue("Collection $col should not be empty", items.isNotEmpty())
            assertTrue(
                "Collection $col has invalid item",
                items.all { com.example.ime.EmojiCatalog.isValidDisplayableEntry(it) }
            )
        }
    }

    @Test
    fun hapticProfilesScaleStrictlyLightToStrong() {
        val light = com.example.data.HapticProfile.LIGHT.presetStrength
        val medium = com.example.data.HapticProfile.MEDIUM.presetStrength
        val strong = com.example.data.HapticProfile.STRONG.presetStrength
        assertTrue(light < medium)
        assertTrue(medium < strong)
    }
}

