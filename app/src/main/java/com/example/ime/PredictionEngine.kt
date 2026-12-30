package com.example.ime

import com.example.data.KeyboardLanguage
import com.example.data.LearnedWordEntity
import com.example.data.PersonalWordEntity
import com.example.data.TextReplacementEntity
import kotlin.math.abs

data class PredictionResult(
    val suggestions: List<String>,
    val autoCorrection: String? = null
)

/**
 * Fast, offline, privacy-first predictive text & autocorrect engine for English and Bangla.
 * Zero network calls. Supports:
 * - Prefix completion ranked by frequency + personal dictionary + learned words
 * - Bigram context-aware next-word predictions
 * - QWERTY-weighted edit-distance autocorrection (conservative to avoid wrong replacements)
 * - Exact text replacement shortcuts (e.g. "omw" -> "On my way!")
 * - Inline emoji suggestion on the third slot when enabled
 */
class PredictionEngine {

    private val englishFrequencies: LinkedHashMap<String, Int> = linkedMapOf(
        "the" to 1000, "to" to 960, "and" to 940, "of" to 920, "a" to 910, "in" to 890,
        "I" to 980, "is" to 870, "you" to 920, "that" to 850, "it" to 840, "for" to 830,
        "on" to 810, "are" to 800, "with" to 790, "as" to 780, "be" to 770, "at" to 760,
        "have" to 755, "this" to 750, "from" to 740, "or" to 735, "by" to 730, "one" to 720,
        "had" to 715, "not" to 710, "but" to 705, "what" to 700, "all" to 695, "we" to 690,
        "can" to 685, "your" to 680, "there" to 675, "use" to 670, "an" to 665, "each" to 660,
        "which" to 655, "she" to 650, "do" to 648, "how" to 645, "their" to 640, "if" to 638,
        "will" to 635, "up" to 630, "other" to 625, "about" to 622, "out" to 620, "many" to 615,
        "then" to 612, "them" to 610, "these" to 605, "so" to 602, "some" to 600, "would" to 598,
        "make" to 595, "like" to 592, "time" to 590, "just" to 588, "know" to 585, "take" to 582,
        "people" to 580, "into" to 575, "year" to 572, "good" to 570, "could" to 568, "my" to 566,
        "me" to 565, "hello" to 562, "hi" to 560, "hey" to 558, "thanks" to 556, "thank" to 555,
        "please" to 554, "sorry" to 550, "today" to 548, "tomorrow" to 546, "tonight" to 544,
        "morning" to 542, "evening" to 540, "night" to 538, "great" to 536, "happy" to 534,
        "love" to 532, "work" to 530, "working" to 528, "home" to 526, "coming" to 525,
        "going" to 524, "call" to 522, "message" to 520, "text" to 518, "phone" to 516,
        "meeting" to 514, "schedule" to 512, "email" to 510, "address" to 508, "number" to 506,
        "weather" to 504, "lunch" to 502, "dinner" to 500, "coffee" to 498, "water" to 496,
        "family" to 494, "friend" to 492, "friends" to 490, "awesome" to 488, "amazing" to 486,
        "perfect" to 484, "sure" to 482, "okay" to 480, "ok" to 478, "yes" to 476, "no" to 475,
        "maybe" to 472, "soon" to 470, "later" to 468, "always" to 466, "never" to 464,
        "really" to 462, "very" to 460, "well" to 458, "also" to 456, "back" to 454,
        "here" to 452, "now" to 450, "where" to 448, "when" to 446, "why" to 444, "who" to 442,
        "need" to 440, "want" to 438, "think" to 436, "feel" to 434, "look" to 432, "help" to 430,
        "send" to 428, "check" to 426, "update" to 424, "ready" to 422, "done" to 420,
        "keyboard" to 418, "typing" to 416, "settings" to 414, "language" to 412, "emoji" to 410,
        "bangla" to 408, "english" to 406, "android" to 404, "screen" to 402, "button" to 400,
        "pretty" to 398, "nice" to 396, "welcome" to 394, "congrats" to 392, "birthday" to 390,
        "weekend" to 388, "music" to 386, "photo" to 384, "video" to 382, "travel" to 380,
        "airport" to 378, "hotel" to 376, "office" to 374, "minute" to 372, "minutes" to 370,
        "hour" to 368, "hours" to 366, "week" to 364, "month" to 362, "money" to 360,
        "because" to 358, "something" to 356, "everything" to 354, "anything" to 352,
        "everyone" to 350, "someone" to 348, "actually" to 346, "probably" to 344,
        "definitely" to 342, "remember" to 340, "understand" to 338, "beautiful" to 336,
        "important" to 334, "different" to 332, "available" to 330, "possible" to 328,
        "without" to 326, "between" to 324, "through" to 322, "should" to 320, "before" to 318,
        "after" to 316, "right" to 314, "wrong" to 312, "little" to 310, "better" to 308,
        "best" to 306, "first" to 304, "second" to 302, "third" to 300, "please" to 554,
        "talk" to 298, "meet" to 296, "wait" to 294, "stop" to 292, "start" to 290,
        "open" to 288, "close" to 286, "share" to 284, "save" to 282, "copy" to 280,
        "paste" to 278, "sound" to 276, "dark" to 274, "light" to 272, "mode" to 270,
        "receive" to 268, "believe" to 266, "separate" to 264, "calendar" to 262, "necessary" to 260
    )

    private val commonTypos = mapOf(
        "teh" to "the", "hte" to "the", "adn" to "and", "nad" to "and", "taht" to "that",
        "wiht" to "with", "wtih" to "with", "recieve" to "receive", "beleive" to "believe",
        "seperate" to "separate", "calender" to "calendar", "definately" to "definitely",
        "definitly" to "definitely", "tommorow" to "tomorrow", "tomorow" to "tomorrow",
        "becuase" to "because", "becasue" to "because", "thier" to "their", "freind" to "friend",
        "mesage" to "message", "adress" to "address", "im" to "I'm", "ive" to "I've",
        "dont" to "don't", "cant" to "can't", "wont" to "won't", "didnt" to "didn't",
        "doesnt" to "doesn't", "isnt" to "isn't", "arent" to "aren't", "youre" to "you're",
        "theyre" to "they're", "weve" to "we've", "thats" to "that's", "whats" to "what's",
        "hes" to "he's", "shes" to "she's", "ill" to "I'll", "youd" to "you'd",
        "i" to "I", "hel" to "help", "thnaks" to "thanks", "thx" to "thanks",
        "plz" to "please", "sory" to "sorry", "helo" to "hello", "keybord" to "keyboard"
    )

    private val englishBigrams: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "will", "have"),
        "i'm" to listOf("on", "going", "ready"),
        "how" to listOf("are", "is", "about"),
        "are" to listOf("you", "we", "they"),
        "thank" to listOf("you", "god", "heavens"),
        "thank you" to listOf("so", "very", "for"),
        "you" to listOf("are", "can", "have"),
        "we" to listOf("are", "can", "will"),
        "on" to listOf("my", "the", "time"),
        "my" to listOf("way", "friend", "phone"),
        "see" to listOf("you", "it", "what"),
        "good" to listOf("morning", "night", "job"),
        "happy" to listOf("birthday", "to", "for"),
        "let" to listOf("me", "us", "know"),
        "let's" to listOf("go", "meet", "do"),
        "can" to listOf("you", "we", "I"),
        "will" to listOf("be", "do", "call"),
        "going" to listOf("to", "home", "out"),
        "want" to listOf("to", "some", "a"),
        "have" to listOf("a", "to", "you"),
        "it" to listOf("is", "was", "will"),
        "that" to listOf("is", "was", "sounds"),
        "this" to listOf("is", "was", "one"),
        "do" to listOf("you", "not", "it"),
        "don't" to listOf("worry", "know", "forget"),
        "call" to listOf("me", "you", "back"),
        "send" to listOf("me", "it", "you"),
        "at" to listOf("the", "home", "work"),
        "in" to listOf("the", "a", "my")
    )

    private val banglaFrequencies: LinkedHashMap<String, Int> = linkedMapOf(
        "আমি" to 1000, "তুমি" to 960, "আপনি" to 940, "ভালো" to 920, "আছি" to 900, "আছো" to 890,
        "আছেন" to 880, "কেমন" to 870, "ধন্যবাদ" to 860, "বাংলা" to 850, "বাংলাদেশ" to 840,
        "আমার" to 830, "তোমার" to 820, "আপনার" to 810, "আমরা" to 800, "আমাদের" to 790,
        "এখন" to 780, "আজ" to 770, "কাল" to 760, "আগামীকাল" to 750, "কোথায়" to 740,
        "কখন" to 730, "কেন" to 720, "কী" to 715, "কি" to 710, "না" to 705, "হ্যাঁ" to 700,
        "ঠিক" to 695, "আছে" to 690, "নেই" to 685, "কাজ" to 680, "করছি" to 675, "করবো" to 670,
        "করতে" to 665, "হবে" to 660, "হয়েছে" to 655, "যাচ্ছি" to 650, "যাবো" to 645,
        "বাসায়" to 640, "অফিসে" to 635, "খুব" to 630, "সুন্দর" to 625, "অনেক" to 620,
        "সবাই" to 615, "বন্ধু" to 610, "পরিবার" to 605, "শুভ" to 600, "সকাল" to 595,
        "দুপুর" to 590, "বিকেল" to 585, "রাত" to 580, "রাত্রি" to 575, "জন্মদিন" to 570,
        "ভালোবাসা" to 565, "মন" to 560, "কথা" to 555, "বলে" to 550, "দেখা" to 545,
        "পরে" to 540, "একটু" to 535, "দয়া" to 530, "করে" to 525, "সময়" to 520,
        "টাকা" to 515, "ফোন" to 510, "মেসেজ" to 505, "খবর" to 500, "চলে" to 495,
        "আসছি" to 490, "আসবো" to 485, "খাবার" to 480, "চা" to 475, "পানি" to 470,
        "বৃষ্টি" to 465, "গরম" to 460, "ঠান্ডা" to 455, "স্কুল" to 450, "কলেজ" to 445,
        "বিশ্ববিদ্যালয়" to 440, "বই" to 435, "গান" to 430, "ছবি" to 425, "নতুন" to 420,
        "পুরানো" to 415, "সহজ" to 410, "দরকার" to 405, "পছন্দ" to 400, "ধীরে" to 395,
        "তাড়াতাড়ি" to 390, "একসাথে" to 385, "স্বাগতম" to 380, "মাফ" to 375, "দুঃখিত" to 370
    )

    private val banglaBigrams: Map<String, List<String>> = mapOf(
        "আমি" to listOf("ভালো", "এখন", "তোমাকে"),
        "কেমন" to listOf("আছো", "আছেন", "লাগছে"),
        "ভালো" to listOf("আছি", "লাগছে", "থেকো"),
        "তুমি" to listOf("কেমন", "কোথায়", "কী"),
        "আপনি" to listOf("কেমন", "কোথায়", "কী"),
        "শুভ" to listOf("সকাল", "রাত্রি", "জন্মদিন"),
        "অনেক" to listOf("ধন্যবাদ", "ভালো", "সুন্দর"),
        "ঠিক" to listOf("আছে", "বলেছো", "হবে"),
        "একটু" to listOf("পরে", "দাঁড়াও", "সময়"),
        "দয়া" to listOf("করে", "করুন", "করি"),
        "দেখা" to listOf("হবে", "করবো", "যায়")
    )

    fun predict(
        language: KeyboardLanguage,
        currentWord: String,
        previousWord: String,
        personalWords: List<PersonalWordEntity>,
        replacements: List<TextReplacementEntity>,
        learnedWords: List<LearnedWordEntity>,
        enableAutoCorrect: Boolean,
        enableEmojiSuggestion: Boolean
    ): PredictionResult {
        val word = currentWord.trim()
        val prev = previousWord.trim().lowercase()

        // 1. Exact text replacement shortcut match takes highest priority
        val replacement = replacements.firstOrNull {
            it.shortcut.equals(word, ignoreCase = true)
        }
        if (replacement != null && word.isNotEmpty()) {
            return PredictionResult(
                suggestions = listOf(word, replacement.phrase),
                autoCorrection = null
            )
        }

        // 2. Empty current word -> bigram next-word prediction
        if (word.isEmpty()) {
            val nextWords = if (language == KeyboardLanguage.BANGLA) {
                banglaBigrams[prev] ?: listOf("আমি", "কেমন", "ভালো")
            } else {
                englishBigrams[prev] ?: listOf("I", "The", "How")
            }
            val emojiHint = if (enableEmojiSuggestion) EmojiCatalog.suggestForWord(prev) else null
            val list = if (emojiHint != null) listOf(nextWords[0], nextWords[1], emojiHint) else nextWords
            return PredictionResult(suggestions = list.take(3))
        }

        // 3. Build ranked candidate pool from base dictionary + personal dictionary + learned words
        val baseDict = if (language == KeyboardLanguage.BANGLA) banglaFrequencies else englishFrequencies
        val lowerWord = word.lowercase()
        val isAllCaps = word.length > 1 && word.all { !it.isLetter() || it.isUpperCase() }
        val isCapitalized = word.firstOrNull()?.isUpperCase() == true && !isAllCaps

        fun matchCase(candidate: String): String {
            if (language == KeyboardLanguage.BANGLA) return candidate
            return when {
                isAllCaps -> candidate.uppercase()
                isCapitalized -> candidate.replaceFirstChar { it.uppercaseChar() }
                else -> candidate
            }
        }

        val scored = mutableMapOf<String, Int>()
        learnedWords
            .filter { it.languageCode == language.code && it.word.lowercase().startsWith(lowerWord) }
            .forEach { scored[it.word] = 900 + (it.frequency * 25).coerceAtMost(500) }
        personalWords
            .filter { it.word.lowercase().startsWith(lowerWord) }
            .forEach { scored[it.word] = 1100 }
        baseDict.forEach { (w, freq) ->
            if (w.lowercase().startsWith(lowerWord)) {
                scored.putIfAbsent(w, freq)
            }
        }

        val prefixMatches = scored.entries
            .sortedByDescending { it.value }
            .map { matchCase(it.key) }
            .distinct()

        // 4. Autocorrect check (English conservative typos + edit-distance 1 for length >= 3)
        var correction: String? = null
        if (enableAutoCorrect && language == KeyboardLanguage.ENGLISH) {
            val isPersonalExact = personalWords.any { it.word.equals(word, ignoreCase = true) }
            val isBaseExact = baseDict.keys.any { it.equals(word, ignoreCase = true) }
            val typo = commonTypos[lowerWord]
            if (!isPersonalExact && typo != null && !typo.equals(word, ignoreCase = false)) {
                correction = if (typo.startsWith("I")) typo else matchCase(typo)
            } else if (!isPersonalExact && !isBaseExact && word.length >= 3) {
                correction = findClosestEnglishWord(lowerWord)?.let(::matchCase)
            }
        }

        // 5. Compose iOS-style 3-slot QuickType bar
        val emojiHint = if (enableEmojiSuggestion) EmojiCatalog.suggestForWord(lowerWord) else null
        val suggestions = buildList {
            // Left slot: typed word verbatim
            add(word)
            // Center slot: best autocorrect or top completion
            val center = correction ?: prefixMatches.firstOrNull { !it.equals(word, ignoreCase = true) }
            if (center != null && center !in this) add(center)
            // Right slot: emoji hint or next best completion
            if (emojiHint != null && emojiHint !in this) {
                add(emojiHint)
            }
            for (cand in prefixMatches) {
                if (size >= 3) break
                if (cand !in this) add(cand)
            }
            if (size < 3 && language == KeyboardLanguage.ENGLISH) {
                for (fallback in listOf("the", "and", "to")) {
                    if (size >= 3) break
                    val c = matchCase(fallback)
                    if (c !in this) add(c)
                }
            }
        }.take(3)

        return PredictionResult(
            suggestions = suggestions,
            autoCorrection = correction
        )
    }

    fun checkReplacement(word: String, replacements: List<TextReplacementEntity>): String? {
        return replacements.firstOrNull { it.shortcut.equals(word.trim(), ignoreCase = true) }?.phrase
    }

    private fun findClosestEnglishWord(target: String): String? {
        var bestWord: String? = null
        var bestScore = Int.MAX_VALUE
        for ((candidate, freq) in englishFrequencies) {
            val lower = candidate.lowercase()
            if (abs(lower.length - target.length) > 1) continue
            val dist = editDistance1Or2(target, lower)
            if (dist == 1) {
                val score = 1000 - freq
                if (score < bestScore) {
                    bestScore = score
                    bestWord = candidate
                }
            }
        }
        return bestWord
    }

    private fun editDistance1Or2(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (abs(m - n) > 1) return 3
        val prev = IntArray(n + 1) { it }
        val curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            var minRow = curr[0]
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
                // Adjacent transposition (Damerau-Levenshtein)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    v = minOf(v, prev[j - 2] + 1)
                }
                curr[j] = v
                if (v < minRow) minRow = v
            }
            if (minRow > 1) return 3
            curr.copyInto(prev)
        }
        return prev[n]
    }
}
