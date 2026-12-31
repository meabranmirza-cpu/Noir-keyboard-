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

    /**
     * Returns the matching closing token when auto-pair brackets/quotes is enabled.
     * Callers place the cursor between the opening and closing characters.
     */
    fun autoPairClosing(opening: String, textBeforeCursor: String, enabled: Boolean): String? {
        if (!enabled) return null
        return when (opening) {
            "(" -> ")"
            "[" -> "]"
            "{" -> "}"
            "\"" -> "\""
            "“" -> "”"
            else -> {
                if (opening == "'") {
                    val prev = textBeforeCursor.lastOrNull()
                    if (prev == null || prev.isWhitespace() || prev in listOf('(', '[', '{', '\n')) "'" else null
                } else null
            }
        }
    }

    /**
     * Detects immediately repeated adjacent words (e.g. "the the" or "ami ami") at the end
     * of textBeforeCursor. Never mutates text silently — used to offer a one-tap cleanup chip.
     */
    fun detectDuplicateWord(textBeforeCursor: String, enabled: Boolean): String? {
        if (!enabled) return null
        val trimmed = textBeforeCursor.trimEnd()
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split(Regex("""\s+"""))
        if (parts.size < 2) return null
        val last = parts.last().trim('.', ',', '!', '?', ';', ':')
        val prev = parts[parts.size - 2].trim('.', ',', '!', '?', ';', ':')
        if (last.length < 2 || prev.length < 2) return null
        if (!last.equals(prev, ignoreCase = true)) return null
        if (last.all { it.isDigit() }) return null
        return last
    }
}
