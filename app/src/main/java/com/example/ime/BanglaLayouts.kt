package com.example.ime

import com.example.data.BanglaLayer
import com.example.data.InputFieldType
import com.example.data.ReturnAction

/**
 * Structured native Bengali Unicode keyboard layout inspired by standard iOS-style key sizing
 * and Bengali mobile ergonomics (consonants, vowel signs/kars, independent vowels, hasanta conjunct key,
 * Bengali digits and dari punctuation).
 */
object BanglaLayouts {

    private val primaryAlternates = mapOf(
        "া" to listOf("আ"),
        "ি" to listOf("ই"),
        "ী" to listOf("ঈ"),
        "ু" to listOf("উ"),
        "ূ" to listOf("ঊ"),
        "ে" to listOf("এ", "ৈ", "ঐ"),
        "ো" to listOf("ও", "ৌ", "ঔ"),
        "ত" to listOf("ৎ", "ত্ত", "ত্র", "ত্ব", "ত্ম"),
        "ন" to listOf("ণ", "ন্ত", "ন্দ", "ন্ধ", "ন্ন"),
        "স" to listOf("শ", "ষ", "স্ত", "স্থ", "স্প", "স্ক"),
        "ড" to listOf("ড়", "ঢ", "ঢ়", "ড্ড"),
        "য" to listOf("য়", "্য"),
        "র" to listOf("ঋ", "ৃ", "্র", "র্ক", "র্ম"),
        "ক" to BanglaConjunctEngine.commonConjuncts["ক"].orEmpty(),
        "গ" to BanglaConjunctEngine.commonConjuncts["গ"].orEmpty(),
        "জ" to BanglaConjunctEngine.commonConjuncts["জ"].orEmpty(),
        "দ" to BanglaConjunctEngine.commonConjuncts["দ"].orEmpty(),
        "প" to BanglaConjunctEngine.commonConjuncts["প"].orEmpty(),
        "ব" to BanglaConjunctEngine.commonConjuncts["ব"].orEmpty(),
        "ম" to BanglaConjunctEngine.commonConjuncts["ম"].orEmpty(),
        "ল" to BanglaConjunctEngine.commonConjuncts["ল"].orEmpty(),
        "হ" to BanglaConjunctEngine.commonConjuncts["হ"].orEmpty(),
        "।" to listOf(".", "!", "?", ",")
    )

    fun alphaRows(
        layer: BanglaLayer,
        fieldType: InputFieldType,
        returnAction: ReturnAction,
        showEmojiKey: Boolean,
        showGlobeKey: Boolean
    ): List<List<KeySpec>> {
        return if (layer == BanglaLayer.PRIMARY) {
            val row1 = listOf("া", "ি", "ু", "ে", "ো", "ক", "গ", "চ", "জ", "ট").map { ch ->
                KeySpec("bn_$ch", ch, ch, alternates = primaryAlternates[ch].orEmpty())
            }
            val row2 = listOf("ত", "দ", "ন", "প", "ব", "ম", "য", "র", "ল", "স").map { ch ->
                KeySpec("bn2_$ch", ch, ch, alternates = primaryAlternates[ch].orEmpty())
            }
            val row3 = buildList {
                add(
                    KeySpec(
                        id = "bn_shift",
                        label = "⇧",
                        type = KeyType.BANGLA_LAYER_SWITCH,
                        weight = 1.32f,
                        isDarkKey = true
                    )
                )
                addAll(
                    listOf("হ", "শ", "ষ", "ণ", "ড়", "ং", "্").map { ch ->
                        if (ch == "্") {
                            KeySpec(
                                id = "bn_hasanta",
                                label = "্",
                                output = BanglaConjunctEngine.HASANTA.toString(),
                                type = KeyType.BANGLA_HASANTA,
                                alternates = listOf("্র", "্য", "র্", "ঁ", "ঃ")
                            )
                        } else {
                            KeySpec("bn3_$ch", ch, ch, alternates = primaryAlternates[ch].orEmpty())
                        }
                    }
                )
                add(KeySpec(id = "backspace", label = "", type = KeyType.BACKSPACE, weight = 1.32f, isDarkKey = true))
            }
            val row4 = EnglishLayouts.bottomRow(
                fieldType = fieldType,
                returnAction = returnAction,
                leftSwitchLabel = "১২৩",
                leftSwitchTarget = "NUMBERS",
                spaceLabel = "স্পেস",
                showEmojiKey = showEmojiKey,
                showGlobeKey = showGlobeKey
            )
            listOf(row1, row2, row3, row4)
        } else {
            // Shifted Bangla layer: aspirated consonants + independent vowels + extra signs
            val row1 = listOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "ঋ", "এ", "ঐ", "ও").map { ch ->
                KeySpec("bns1_$ch", ch, ch, alternates = if (ch == "ও") listOf("ঔ") else emptyList())
            }
            val row2 = listOf("খ", "ঘ", "ঙ", "ছ", "ঝ", "ঞ", "ঠ", "ঢ", "থ", "ধ").map { ch ->
                KeySpec("bns2_$ch", ch, ch)
            }
            val row3 = buildList {
                add(
                    KeySpec(
                        id = "bn_shift_back",
                        label = "⇧",
                        type = KeyType.BANGLA_LAYER_SWITCH,
                        weight = 1.32f,
                        isDarkKey = true
                    )
                )
                addAll(
                    listOf("ফ", "ভ", "ঢ়", "য়", "ৎ", "ঁ", "ঃ").map { ch ->
                        KeySpec("bns3_$ch", ch, ch, alternates = if (ch == "ঁ") listOf("ী", "ূ", "ৃ", "ৈ", "ৌ", "ঔ") else emptyList())
                    }
                )
                add(KeySpec(id = "backspace", label = "", type = KeyType.BACKSPACE, weight = 1.32f, isDarkKey = true))
            }
            val row4 = EnglishLayouts.bottomRow(
                fieldType = fieldType,
                returnAction = returnAction,
                leftSwitchLabel = "১২৩",
                leftSwitchTarget = "NUMBERS",
                spaceLabel = "স্পেস",
                showEmojiKey = showEmojiKey,
                showGlobeKey = showGlobeKey
            )
            listOf(row1, row2, row3, row4)
        }
    }

    fun numbersRows(
        fieldType: InputFieldType,
        returnAction: ReturnAction,
        showEmojiKey: Boolean,
        showGlobeKey: Boolean
    ): List<List<KeySpec>> {
        val row1 = listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০").mapIndexed { idx, bnDigit ->
            val ascii = ((idx + 1) % 10).toString()
            KeySpec("bnn1_$bnDigit", bnDigit, bnDigit, alternates = listOf(ascii))
        }
        val row2 = listOf("।", "া", "ী", "ূ", "ৃ", "ৈ", "ৌ", "৳", "@", "-").map { ch ->
            KeySpec("bnn2_$ch", ch, ch, alternates = if (ch == "৳") listOf("$", "₹", "€", "£") else emptyList())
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
                listOf("।", ",", "?", "!", "'").map { ch ->
                    KeySpec("bnn3_$ch", ch, ch, weight = 1.15f, alternates = primaryAlternates[ch].orEmpty())
                }
            )
            add(KeySpec(id = "backspace", label = "", type = KeyType.BACKSPACE, weight = 1.48f, isDarkKey = true))
        }
        val row4 = EnglishLayouts.bottomRow(
            fieldType = fieldType,
            returnAction = returnAction,
            leftSwitchLabel = "কখগ",
            leftSwitchTarget = "ALPHA",
            spaceLabel = "স্পেস",
            showEmojiKey = showEmojiKey,
            showGlobeKey = showGlobeKey
        )
        return listOf(row1, row2, row3, row4)
    }
}
