package com.example.ime

/**
 * iOS-inspired Smart Punctuation helper:
 * - Converts straight double/single quotes to curly typographic quotes (“ ” and ’)
 * - Converts double hyphen "--" to em-dash "—"
 * - Trims accidental trailing space before closing punctuation (.,!?;:)
 */
object SmartPunctuation {

    fun transform(input: String, textBeforeCursor: String, enabled: Boolean): Pair<Int, String> {
        if (!enabled) return 0 to input

        val prev = textBeforeCursor.lastOrNull()
        return when (input) {
            "\"" -> {
                val openQuote = prev == null || prev.isWhitespace() || prev in listOf('(', '[', '{', '—', '\n')
                0 to if (openQuote) "“" else "”"
            }
            "'" -> {
                val openSingle = prev == null || prev.isWhitespace() || prev in listOf('(', '[', '{', '\n')
                0 to if (openSingle) "‘" else "’"
            }
            "-" -> {
                if (prev == '-') 1 to "—" else 0 to "-"
            }
            ".", ",", "!", "?", ";", ":" -> {
                // Remove accidental extra space inserted before punctuation (e.g. after suggestion accept)
                val trimSpace = if (textBeforeCursor.endsWith(" ") && textBeforeCursor.length >= 2 &&
                    textBeforeCursor[textBeforeCursor.length - 2].isLetterOrDigit()
                ) 1 else 0
                trimSpace to input
            }
            else -> 0 to input
        }
    }
}
