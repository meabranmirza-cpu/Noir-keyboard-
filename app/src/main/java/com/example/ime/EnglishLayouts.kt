package com.example.ime

import com.example.data.InputFieldType
import com.example.data.ReturnAction
import com.example.data.ShiftState

object EnglishLayouts {

    private val letterAlternates = mapOf(
        "a" to listOf("à", "á", "â", "ä", "æ", "ã", "å", "ā"),
        "c" to listOf("ç", "ć", "č"),
        "d" to listOf("ď", "đ"),
        "e" to listOf("è", "é", "ê", "ë", "ē", "ė", "ę"),
        "g" to listOf("ğ", "ģ"),
        "i" to listOf("ì", "í", "î", "ï", "ī", "į"),
        "l" to listOf("ł", "ľ"),
        "n" to listOf("ñ", "ń", "ň"),
        "o" to listOf("ò", "ó", "ô", "ö", "œ", "ø", "õ", "ō"),
        "r" to listOf("ř", "ŕ"),
        "s" to listOf("ß", "ś", "š", "ş"),
        "t" to listOf("ť", "ţ"),
        "u" to listOf("ù", "ú", "û", "ü", "ū", "ů"),
        "y" to listOf("ÿ", "ý"),
        "z" to listOf("ž", "ź", "ż")
    )

    private val symbolAlternates = mapOf(
        "-" to listOf("–", "—", "•", "−"),
        "/" to listOf("\\", "÷"),
        "$" to listOf("€", "£", "¥", "₹", "৳", "¢", "₩", "₿"),
        "&" to listOf("§", "¶"),
        "\"" to listOf("“", "”", "„", "«", "»"),
        "." to listOf("…", ".com", ".org", ".net", ".bd"),
        "?" to listOf("¿"),
        "!" to listOf("¡"),
        "'" to listOf("‘", "’", "`", "′"),
        "%" to listOf("‰"),
        "=" to listOf("≠", "≈", "±", "≡"),
        "<" to listOf("≤", "«", "‹"),
        ">" to listOf("≥", "»", "›"),
        "*" to listOf("×", "★", "•"),
        "+" to listOf("±", "∞"),
        "0" to listOf("°", "∅"),
        "1" to listOf("¹", "½", "⅓", "¼", "⅛"),
        "2" to listOf("²", "⅔"),
        "3" to listOf("³", "¾", "⅜"),
        "4" to listOf("⁴"),
        "5" to listOf("⅝"),
        "7" to listOf("⅞")
    )

    fun alphaRows(
        shiftState: ShiftState,
        fieldType: InputFieldType,
        returnAction: ReturnAction,
        showEmojiKey: Boolean,
        showGlobeKey: Boolean = false,
        passwordNumberRowEnabled: Boolean = true,
        dedicatedNumberRowEnabled: Boolean = false
    ): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        fun letter(ch: String): KeySpec {
            val out = if (upper) ch.uppercase() else ch
            val alts = letterAlternates[ch].orEmpty().map { if (upper) it.uppercase() else it }
            return KeySpec(id = "en_$ch", label = out, output = out, alternates = alts)
        }

        val isPassword = fieldType == InputFieldType.PASSWORD || fieldType == InputFieldType.VISIBLE_PASSWORD
        val showTopNumbers = dedicatedNumberRowEnabled || (isPassword && passwordNumberRowEnabled)
        val pwdRow = if (showTopNumbers) {
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { d ->
                KeySpec(id = "pwd_num_$d", label = d, output = d)
            }
        } else null

        val row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map(::letter)
        val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map(::letter)
        val row3 = buildList {
            add(KeySpec(id = "shift", label = "", type = KeyType.SHIFT, weight = 1.38f, isDarkKey = true))
            addAll(listOf("z", "x", "c", "v", "b", "n", "m").map(::letter))
            add(KeySpec(id = "backspace", label = "", type = KeyType.BACKSPACE, weight = 1.38f, isDarkKey = true))
        }

        val row4 = bottomRow(
            fieldType = fieldType,
            returnAction = returnAction,
            leftSwitchLabel = "123",
            leftSwitchTarget = "NUMBERS",
            spaceLabel = "space",
            showEmojiKey = showEmojiKey,
            showGlobeKey = showGlobeKey
        )

        return if (pwdRow != null) {
            listOf(pwdRow, row1, row2, row3, row4)
        } else {
            listOf(row1, row2, row3, row4)
        }
    }

    fun numbersRows(
        fieldType: InputFieldType,
        returnAction: ReturnAction,
        showEmojiKey: Boolean,
        showGlobeKey: Boolean
    ): List<List<KeySpec>> {
        val row1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { ch ->
            KeySpec(id = "num_$ch", label = ch, output = ch, alternates = symbolAlternates[ch].orEmpty())
        }
        val row2 = listOf("-", "/", ":", ";", "(", ")", "$", "&", "@", "\"").map { ch ->
            KeySpec(id = "num2_$ch", label = ch, output = ch, alternates = symbolAlternates[ch].orEmpty())
        }
        val row3 = buildList {
            add(
                KeySpec(
                    id = "to_symbols",
                    label = "#+=",
                    type = KeyType.MODE_SWITCH,
                    targetMode = "SYMBOLS",
                    weight = 1.48f,
                    isDarkKey = true
                )
            )
            addAll(
                listOf(".", ",", "?", "!", "'").map { ch ->
                    KeySpec(
                        id = "num3_$ch",
                        label = ch,
                        output = ch,
                        weight = 1.15f,
                        alternates = symbolAlternates[ch].orEmpty()
                    )
                }
            )
            add(KeySpec(id = "backspace", label = "", type = KeyType.BACKSPACE, weight = 1.48f, isDarkKey = true))
        }
        val row4 = bottomRow(
            fieldType = fieldType,
            returnAction = returnAction,
            leftSwitchLabel = "ABC",
            leftSwitchTarget = "ALPHA",
            spaceLabel = "space",
            showEmojiKey = showEmojiKey,
            showGlobeKey = showGlobeKey
        )
        return listOf(row1, row2, row3, row4)
    }

    fun symbolsRows(
        fieldType: InputFieldType,
        returnAction: ReturnAction,
        showEmojiKey: Boolean,
        showGlobeKey: Boolean
    ): List<List<KeySpec>> {
        val row1 = listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "=").map { ch ->
            KeySpec(id = "sym1_$ch", label = ch, output = ch, alternates = symbolAlternates[ch].orEmpty())
        }
        val row2 = listOf("_", "\\", "|", "~", "<", ">", "€", "£", "¥", "•").map { ch ->
            KeySpec(id = "sym2_$ch", label = ch, output = ch, alternates = symbolAlternates[ch].orEmpty())
        }
        val row3 = buildList {
            add(
                KeySpec(
                    id = "to_numbers",
                    label = "123",
                    type = KeyType.MODE_SWITCH,
                    targetMode = "NUMBERS",
                    weight = 1.48f,
                    isDarkKey = true
                )
            )
            addAll(
                listOf(".", ",", "?", "!", "'").map { ch ->
                    KeySpec(
                        id = "sym3_$ch",
                        label = ch,
                        output = ch,
                        weight = 1.15f,
                        alternates = symbolAlternates[ch].orEmpty()
                    )
                }
            )
            add(KeySpec(id = "backspace", label = "", type = KeyType.BACKSPACE, weight = 1.48f, isDarkKey = true))
        }
        val row4 = bottomRow(
            fieldType = fieldType,
            returnAction = returnAction,
            leftSwitchLabel = "ABC",
            leftSwitchTarget = "ALPHA",
            spaceLabel = "space",
            showEmojiKey = showEmojiKey,
            showGlobeKey = showGlobeKey
        )
        return listOf(row1, row2, row3, row4)
    }

    fun numberPadRows(
        isPhone: Boolean,
        isDecimal: Boolean,
        isDateTime: Boolean = false
    ): List<List<KeySpec>> {
        val bottomLeft = when {
            isPhone -> KeySpec(id = "pad_star", label = "+", output = "+", weight = 1f, isDarkKey = false, alternates = listOf("*", "#", ";"))
            isDecimal -> KeySpec(id = "pad_dot", label = ".", output = ".", weight = 1f, isDarkKey = false)
            isDateTime -> KeySpec(id = "pad_sep", label = "/", output = "/", weight = 1f, isDarkKey = false, alternates = listOf(":", "-", "."))
            else -> KeySpec(id = "pad_dash", label = "-", output = "-", weight = 1f, isDarkKey = false)
        }
        return listOf(
            listOf(
                KeySpec("pad_1", "1", "1"),
                KeySpec("pad_2", "2", "2"),
                KeySpec("pad_3", "3", "3")
            ),
            listOf(
                KeySpec("pad_4", "4", "4"),
                KeySpec("pad_5", "5", "5"),
                KeySpec("pad_6", "6", "6")
            ),
            listOf(
                KeySpec("pad_7", "7", "7"),
                KeySpec("pad_8", "8", "8"),
                KeySpec("pad_9", "9", "9")
            ),
            listOf(
                bottomLeft,
                KeySpec("pad_0", "0", "0"),
                KeySpec("backspace", "", type = KeyType.BACKSPACE, weight = 1f, isDarkKey = true)
            )
        )
    }

    fun bottomRow(
        fieldType: InputFieldType,
        returnAction: ReturnAction,
        leftSwitchLabel: String,
        leftSwitchTarget: String,
        spaceLabel: String,
        showEmojiKey: Boolean,
        @Suppress("UNUSED_PARAMETER") showGlobeKey: Boolean = false
    ): List<KeySpec> = buildList {
        // Bottom row order: [123] [EMOJI] [SPACEBAR] [EXISTING RIGHT-SIDE KEYS]
        // Language switching is strictly via Spacebar long press (no separate Globe key beside Spacebar).
        add(
            KeySpec(
                id = "mode_left",
                label = leftSwitchLabel,
                type = KeyType.MODE_SWITCH,
                targetMode = leftSwitchTarget,
                weight = 1.24f,
                isDarkKey = true
            )
        )
        if (showEmojiKey) {
            add(KeySpec(id = "emoji", label = "", type = KeyType.EMOJI, weight = 0.92f, isDarkKey = true))
        }

        when (fieldType) {
            InputFieldType.PASSWORD, InputFieldType.VISIBLE_PASSWORD -> {
                add(
                    KeySpec(
                        id = "space",
                        label = spaceLabel,
                        output = " ",
                        type = KeyType.SPACE,
                        weight = if (showEmojiKey) 3.45f else 4.25f
                    )
                )
                add(
                    KeySpec(
                        id = "at_pwd",
                        label = "@",
                        output = "@",
                        weight = 0.90f,
                        alternates = listOf("#", "$", "%", "&", "*", "!", "?", "_", "-", "+", "=", ".")
                    )
                )
            }
            InputFieldType.EMAIL -> {
                add(
                    KeySpec(
                        id = "space",
                        label = spaceLabel,
                        output = " ",
                        type = KeyType.SPACE,
                        weight = if (showEmojiKey) 2.65f else 3.40f
                    )
                )
                add(KeySpec(id = "at", label = "@", output = "@", weight = 0.85f))
                add(KeySpec(id = "dot_email", label = ".", output = ".", weight = 0.85f, alternates = listOf(".com", ".org", ".net", ".edu")))
            }
            InputFieldType.URL -> {
                add(KeySpec(id = "dot_url", label = ".", output = ".", weight = 0.92f, alternates = listOf(".com", ".org", ".net", ".bd")))
                add(KeySpec(id = "slash_url", label = "/", output = "/", weight = 0.86f, alternates = listOf(":", "https://", "www.", "-")))
                add(
                    KeySpec(
                        id = "dotcom",
                        label = ".com",
                        output = ".com",
                        type = KeyType.DOT_COM,
                        weight = if (showEmojiKey) 1.55f else 2.0f,
                        alternates = listOf(".org", ".net", ".edu", ".bd", ".io")
                    )
                )
            }
            else -> {
                val spaceWeight = if (showEmojiKey) 4.45f else 5.2f
                add(KeySpec(id = "space", label = spaceLabel, output = " ", type = KeyType.SPACE, weight = spaceWeight))
            }
        }

        add(
            KeySpec(
                id = "return",
                label = returnAction.label,
                type = KeyType.RETURN,
                weight = 1.82f,
                isDarkKey = !returnAction.isPrimaryBlue
            )
        )
    }
}
