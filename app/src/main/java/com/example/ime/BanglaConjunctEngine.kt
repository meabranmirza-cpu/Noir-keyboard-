package com.example.ime

import java.text.BreakIterator

/**
 * Authentic Bengali Unicode composition & grapheme-cluster safety engine.
 * Handles proper consonant + hasanta (্) conjuncts (যুক্তাক্ষর), smart vowel/kar conversion,
 * and BreakIterator-based grapheme deletion so emojis (flags, skin tones, ZWJ family sequences),
 * combining diacritics, and Bengali nukta/conjuncts never break or leave stray marks.
 */
object BanglaConjunctEngine {

    const val HASANTA: Char = '\u09CD' // ্
    const val DARI: String = "\u0964"  // ।
    const val ZWNJ: Char = '\u200C'
    const val ZWJ: Char = '\u200D'

    // Independent vowel -> dependent vowel sign (কার)
    private val vowelToKar = mapOf(
        "আ" to "া",
        "ই" to "ি",
        "ঈ" to "ী",
        "উ" to "ু",
        "ঊ" to "ূ",
        "ঋ" to "ৃ",
        "এ" to "ে",
        "ঐ" to "ৈ",
        "ও" to "ো",
        "ঔ" to "ৌ"
    )

    // Dependent vowel signs
    private val kars = setOf('া', 'ি', 'ী', 'ু', 'ূ', 'ৃ', 'ে', 'ৈ', 'ো', 'ৌ')

    // Bengali consonants (ব্যঞ্জনবর্ণ)
    private val consonants = setOf(
        'ক', 'খ', 'গ', 'ঘ', 'ঙ',
        'চ', 'ছ', 'জ', 'ঝ', 'ঞ',
        'ট', 'ঠ', 'ড', 'ঢ', 'ণ',
        'ত', 'থ', 'দ', 'ধ', 'ন',
        'প', 'ফ', 'ব', 'ভ', 'ম',
        'য', 'র', 'ল', 'শ', 'ষ',
        'স', 'হ', '\u09DC', '\u09DD', '\u09DF', '\u09BC'
    )

    val commonConjuncts = mapOf(
        "ক" to listOf("ক্ত", "ক্র", "ক্ল", "ক্ষ", "ক্ব", "ক্ক"),
        "খ" to listOf("খ্য", "খ্র"),
        "গ" to listOf("গ্র", "গ্ধ", "গ্ন", "গ্ল", "গ্গ"),
        "ঙ" to listOf("ঙ্গ", "ঙ্ক", "ঙ্খ", "ঙ্ঘ"),
        "চ" to listOf("চ্চ", "চ্ছ", "চ্য"),
        "জ" to listOf("জ্ঞ", "জ্ব", "জ্জ", "জ্র"),
        "ঞ" to listOf("ঞ্চ", "ঞ্ছ", "ঞ্জ", "ঞ্ঝ"),
        "ট" to listOf("ট্ট", "ট্র"),
        "ড" to listOf("ড্ড", "ড্র"),
        "ণ" to listOf("ণ্ট", "ণ্ঠ", "ণ্ড", "ণ্ণ"),
        "ত" to listOf("ত্ত", "ত্র", "ত্ব", "ত্ম", "ত্য"),
        "দ" to listOf("দ্দ", "দ্ধ", "দ্ব", "দ্র", "দ্ম", "দ্য"),
        "ন" to listOf("ন্ত", "ন্দ", "ন্ধ", "ন্ন", "ন্ম", "ন্স", "ন্তু", "ন্ত্র"),
        "প" to listOf("প্ত", "প্র", "প্ল", "প্প", "প্য"),
        "ব" to listOf("ব্দ", "ব্ধ", "ব্র", "ব্ল", "ব্ব"),
        "ম" to listOf("ম্প", "ম্ব", "ম্ভ", "ম্ম", "ম্র", "ম্ল"),
        "র" to listOf("র্ক", "র্গ", "র্ত", "র্দ", "র্ন", "র্ম", "র্শ", "র্ষ", "র্স"),
        "ল" to listOf("ল্ক", "ল্প", "ল্ল", "ল্ব", "ল্য"),
        "শ" to listOf("শ্চ", "শ্র", "শ্ল", "শ্ব", "শ্য"),
        "ষ" to listOf("ষ্ট", "ষ্ঠ", "ষ্ক", "ষ্প", "ষ্ণ"),
        "স" to listOf("স্ত", "স্থ", "স্প", "স্ক", "স্ন", "স্ম", "স্র", "স্ব"),
        "হ" to listOf("হ্ম", "হ্র", "হ্ল", "হ্ণ", "হ্ন")
    )

    fun isConsonant(ch: Char?): Boolean = ch != null && ch in consonants

    fun isKar(ch: Char?): Boolean = ch != null && ch in kars

    fun resolveCommit(
        charBeforeCursor: Char?,
        input: String
    ): Pair<Int, String> {
        if (input.isEmpty()) return 0 to ""
        if (input.length > 1) return 0 to input

        val ch = input[0]

        if (ch == HASANTA) {
            return if (isConsonant(charBeforeCursor)) 0 to HASANTA.toString() else 0 to ""
        }

        if (isKar(ch) && charBeforeCursor == ch) {
            return 0 to ""
        }

        if (charBeforeCursor == 'ে' && ch == 'া') {
            return 1 to "ো"
        }

        if (isConsonant(charBeforeCursor) && input in vowelToKar) {
            return 0 to vowelToKar.getValue(input)
        }

        if (charBeforeCursor == 'অ') {
            val combined = when (ch) {
                'া' -> "আ"
                'ি' -> "ই"
                'ী' -> "ঈ"
                'ু' -> "উ"
                'ূ' -> "ঊ"
                'ৃ' -> "ঋ"
                'ে' -> "এ"
                'ৈ' -> "ঐ"
                'ো' -> "ও"
                'ৌ' -> "ঔ"
                else -> null
            }
            if (combined != null) return 1 to combined
        }

        return 0 to input
    }

    /**
     * Returns the UTF-16 code unit length of the last grapheme cluster immediately before cursor.
     * Correctly handles:
     * - Standard ASCII / BMP characters (1)
     * - Surrogate pair emojis (2)
     * - Country flags (4), skin-tone emojis (4), ZWJ family sequences (up to 11+)
     * - Combining diacritics (e.g. e + \u0301)
     * - Bengali nukta decomposed sequences (ড + \u09BC)
     */
    fun deleteLength(textBeforeCursor: String): Int {
        if (textBeforeCursor.isEmpty()) return 0
        if (textBeforeCursor.length == 1) return 1

        // Nukta decomposed sequence fast path
        val last = textBeforeCursor.last()
        if (last == '\u09BC' && textBeforeCursor.length >= 2) {
            return 2
        }

        // BreakIterator accurately detects ZWJ emoji sequences, flags, skin tones & combining marks
        val iter = BreakIterator.getCharacterInstance()
        iter.setText(textBeforeCursor)
        val end = iter.last()
        val prev = iter.previous()
        val len = if (prev != BreakIterator.DONE && end > prev) end - prev else 1
        return len.coerceIn(1, textBeforeCursor.length)
    }

    fun nextGraphemeLength(textAfterCursor: String): Int {
        if (textAfterCursor.isEmpty()) return 0
        val iter = BreakIterator.getCharacterInstance()
        iter.setText(textAfterCursor)
        val start = iter.first()
        val next = iter.next()
        return if (next != BreakIterator.DONE && next > start) next - start else 1
    }
}
