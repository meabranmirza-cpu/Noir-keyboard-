package com.example.ime

import com.example.data.BanglaLayer
import com.example.data.InputFieldType
import com.example.data.ReturnAction

/**
 * Structured native Bengali Unicode keyboard layout following the Probhat (প্রভাত) alphabet
 * arrangement: 3 alphabet rows (12, 9, and 9 keys) with exact shifted counterparts, smart
 * conjunct alternates, optional password 0-9 row, and clean NOIR Keyboard key sizing.
 */
object BanglaLayouts {

    private val primaryAlternates = mapOf(
        // Row 1
        "দ" to (BanglaConjunctEngine.commonConjuncts["দ"].orEmpty() + listOf("ধ")),
        "ূ" to listOf("ঊ"),
        "ী" to listOf("ঈ"),
        "র" to (listOf("ড়") + BanglaConjunctEngine.commonConjuncts["র"].orEmpty() + listOf("ৃ")),
        "ট" to (listOf("ঠ") + BanglaConjunctEngine.commonConjuncts["ট"].orEmpty()),
        "এ" to listOf("ঐ", "ে", "ৈ"),
        "ু" to listOf("উ"),
        "ি" to listOf("ই"),
        "ও" to listOf("ঔ", "ো", "ৌ"),
        "প" to (listOf("ফ") + BanglaConjunctEngine.commonConjuncts["প"].orEmpty()),
        "ে" to listOf("ৈ", "এ", "ঐ"),
        "ো" to listOf("ৌ", "ও", "ঔ"),
        // Row 2
        "া" to listOf("অ", "আ"),
        "স" to (listOf("ষ", "শ") + BanglaConjunctEngine.commonConjuncts["স"].orEmpty()),
        "ড" to (listOf("ঢ", "ড়", "ঢ়") + BanglaConjunctEngine.commonConjuncts["ড"].orEmpty()),
        "ত" to (listOf("থ", "ৎ") + BanglaConjunctEngine.commonConjuncts["ত"].orEmpty()),
        "গ" to (listOf("ঘ") + BanglaConjunctEngine.commonConjuncts["গ"].orEmpty()),
        "হ" to (listOf("ঃ") + BanglaConjunctEngine.commonConjuncts["হ"].orEmpty()),
        "জ" to (listOf("ঝ") + BanglaConjunctEngine.commonConjuncts["জ"].orEmpty()),
        "ক" to (listOf("খ") + BanglaConjunctEngine.commonConjuncts["ক"].orEmpty()),
        "ল" to (listOf("ং") + BanglaConjunctEngine.commonConjuncts["ল"].orEmpty()),
        // Row 3
        "য়" to listOf("য", "্য"),
        "শ" to (listOf("ঢ়", "ষ") + BanglaConjunctEngine.commonConjuncts["শ"].orEmpty()),
        "চ" to (listOf("ছ", "ঞ") + BanglaConjunctEngine.commonConjuncts["চ"].orEmpty()),
        "আ" to listOf("ঋ", "া"),
        "ব" to (listOf("ভ") + BanglaConjunctEngine.commonConjuncts["ব"].orEmpty()),
        "ন" to (listOf("ণ", "ঞ") + BanglaConjunctEngine.commonConjuncts["ন"].orEmpty()),
        "ম" to (listOf("ঙ") + BanglaConjunctEngine.commonConjuncts["ম"].orEmpty()),
        "ৃ" to listOf("ৎ", "ঞ", "ঋ"),
        "্" to listOf("ঁ", "ৎ", "্র", "্য", "র্", "ঃ"),
        // Punctuation
        "।" to listOf(".", "!", "?", ",")
    )

    private val shiftedAlternates = mapOf(
        "ধ" to BanglaConjunctEngine.commonConjuncts["দ"].orEmpty(),
        "ড়" to listOf("র", "ঢ়"),
        "ঠ" to listOf("ট"),
        "ঐ" to listOf("এ", "ৈ"),
        "ঔ" to listOf("ও", "ৌ"),
        "ফ" to listOf("প"),
        "অ" to listOf("আ", "া"),
        "ষ" to BanglaConjunctEngine.commonConjuncts["ষ"].orEmpty(),
        "ঢ" to listOf("ড", "ঢ়"),
        "থ" to listOf("ত", "ৎ"),
        "ঘ" to listOf("গ"),
        "ঝ" to listOf("জ"),
        "খ" to BanglaConjunctEngine.commonConjuncts["খ"].orEmpty(),
        "ং" to listOf("ঃ", "ঁ"),
        "য" to listOf("্য", "য়"),
        "ঢ়" to listOf("ড়", "শ"),
        "ছ" to listOf("চ", "ঞ"),
        "ঋ" to listOf("ৃ", "আ"),
        "ভ" to listOf("ব"),
        "ণ" to (listOf("ন", "ঞ") + BanglaConjunctEngine.commonConjuncts["ণ"].orEmpty()),
        "ঙ" to BanglaConjunctEngine.commonConjuncts["ঙ"].orEmpty(),
        "ৎ" to listOf("ত", "ঞ", "ৃ"),
        "ঁ" to listOf("্", "ৎ", "ৗ")
    )

    // Exact Probhat alphabet arrangement matching reference image (Rows 1: 12, 2: 9, 3: 9)
    private val primaryRow1 = listOf("দ", "ূ", "ী", "র", "ট", "এ", "ু", "ি", "ও", "প", "ে", "ো")
    private val primaryRow2 = listOf("া", "স", "ড", "ত", "গ", "হ", "জ", "ক", "ল")
    private val primaryRow3 = listOf("য়", "শ", "চ", "আ", "ব", "ন", "ম", "ৃ", "্")

    private val shiftedRow1 = listOf("ধ", "ঊ", "ঈ", "ড়", "ঠ", "ঐ", "উ", "ই", "ঔ", "ফ", "ৈ", "ৌ")
    private val shiftedRow2 = listOf("অ", "ষ", "ঢ", "থ", "ঘ", "ঃ", "ঝ", "খ", "ং")
    private val shiftedRow3 = listOf("য", "ঢ়", "ছ", "ঋ", "ভ", "ণ", "ঙ", "ৎ", "ঁ")

    fun alphaRows(
        layer: BanglaLayer,
        fieldType: InputFieldType,
        returnAction: ReturnAction,
        showEmojiKey: Boolean,
        showGlobeKey: Boolean = false,
        passwordNumberRowEnabled: Boolean = true,
        dedicatedNumberRowEnabled: Boolean = false
    ): List<List<KeySpec>> {
        val isPassword = fieldType == InputFieldType.PASSWORD || fieldType == InputFieldType.VISIBLE_PASSWORD
        val showTopNumbers = dedicatedNumberRowEnabled || (isPassword && passwordNumberRowEnabled)
        val pwdRow = if (showTopNumbers) {
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { d ->
                KeySpec(id = "pwd_num_$d", label = d, output = d)
            }
        } else null

        val rows = if (layer == BanglaLayer.PRIMARY) {
            val row1 = primaryRow1.map { ch ->
                KeySpec("bn_$ch", ch, ch, alternates = primaryAlternates[ch].orEmpty())
            }
            val row2 = primaryRow2.map { ch ->
                KeySpec("bn_$ch", ch, ch, alternates = primaryAlternates[ch].orEmpty())
            }
            val row3 = buildList {
                add(
                    KeySpec(
                        id = "bn_shift",
                        label = "⇧",
                        type = KeyType.BANGLA_LAYER_SWITCH,
                        weight = 1.28f,
                        isDarkKey = true
                    )
                )
                addAll(
                    primaryRow3.map { ch ->
                        if (ch == "্") {
                            KeySpec(
                                id = "bn_hasanta",
                                label = "্",
                                output = BanglaConjunctEngine.HASANTA.toString(),
                                type = KeyType.BANGLA_HASANTA,
                                alternates = primaryAlternates[ch].orEmpty()
                            )
                        } else {
                            KeySpec("bn_$ch", ch, ch, alternates = primaryAlternates[ch].orEmpty())
                        }
                    }
                )
                add(KeySpec(id = "backspace", label = "", type = KeyType.BACKSPACE, weight = 1.28f, isDarkKey = true))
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
            val row1 = shiftedRow1.map { ch ->
                KeySpec("bns_$ch", ch, ch, alternates = shiftedAlternates[ch].orEmpty())
            }
            val row2 = shiftedRow2.map { ch ->
                KeySpec("bns_$ch", ch, ch, alternates = shiftedAlternates[ch].orEmpty())
            }
            val row3 = buildList {
                add(
                    KeySpec(
                        id = "bn_shift_back",
                        label = "⇧",
                        type = KeyType.BANGLA_LAYER_SWITCH,
                        weight = 1.28f,
                        isDarkKey = true
                    )
                )
                addAll(
                    shiftedRow3.map { ch ->
                        KeySpec("bns_$ch", ch, ch, alternates = shiftedAlternates[ch].orEmpty())
                    }
                )
                add(KeySpec(id = "backspace", label = "", type = KeyType.BACKSPACE, weight = 1.28f, isDarkKey = true))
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

        return if (pwdRow != null) listOf(pwdRow) + rows else rows
    }

    fun numbersRows(
        fieldType: InputFieldType,
        returnAction: ReturnAction,
        showEmojiKey: Boolean,
        showGlobeKey: Boolean = false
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
