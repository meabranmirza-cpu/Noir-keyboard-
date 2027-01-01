package com.example.ime

import com.example.data.KeyboardLanguage
import com.example.data.LearnedWordEntity
import com.example.data.PersonalWordEntity
import com.example.data.TextReplacementEntity
import com.example.data.UserPatternEntity
import com.example.data.WritingContextKey
import kotlin.math.abs

data class PredictionResult(
    val suggestions: List<String>,
    val autoCorrection: String? = null,
    val leftSuggestion: String = "",
    val middleSuggestion: String = "",
    val emojiSuggestions: List<String> = emptyList()
)

/**
 * Fast, offline, privacy-first unified Smart Sense engine for English, Bangla, and Banglish.
 * Zero network calls.
 * Strict 3-slot suggestion contract:
 * - LEFT (Correct Word Sense): typo fix, incomplete word completion, or strongest contextual next word
 * - MIDDLE (Personal Writing Style Sense): learned habits/expressions, Banglish variants, or natural alternative
 * - RIGHT (Emoji Sense): strictly emoji-only emotion/intent/negation-aware recommendations
 */
class PredictionEngine {

    private val englishDict = DictionaryData.englishFrequencies
    private val banglaDict = DictionaryData.banglaFrequencies

    // Pre-indexed lowercase lookup sets & first-char prefix buckets for sub-millisecond typing response
    private val englishLowerExact: Map<String, String> = HashMap<String, String>(englishDict.size).apply {
        englishDict.keys.forEach { put(it.lowercase(), it) }
    }
    private val banglaExact: Set<String> = banglaDict.keys

    private val englishBuckets: Map<Char, List<Pair<String, Int>>> =
        englishDict.entries.groupBy(
            keySelector = { it.key.first().lowercaseChar() },
            valueTransform = { it.key to it.value }
        )

    private val banglaBuckets: Map<Char, List<Pair<String, Int>>> =
        banglaDict.entries.groupBy(
            keySelector = { it.key.first() },
            valueTransform = { it.key to it.value }
        )

    private val cacheLock = Any()
    private val predictionCache = object : LinkedHashMap<String, PredictionResult>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PredictionResult>?): Boolean = size > 96
    }

    fun predict(
        language: KeyboardLanguage,
        currentWord: String,
        previousWord: String,
        personalWords: List<PersonalWordEntity>,
        replacements: List<TextReplacementEntity>,
        learnedWords: List<LearnedWordEntity>,
        enableAutoCorrect: Boolean,
        enableEmojiSuggestion: Boolean,
        previousTwoWords: String = "",
        writingContext: WritingContextKey = WritingContextKey.GENERAL,
        personalPatterns: List<UserPatternEntity> = emptyList(),
        sentenceBeforeCursor: String = ""
    ): PredictionResult {
        val word = currentWord.trim()
        val prev = previousWord.trim().lowercase()
        val prevRaw = previousWord.trim()
        val prevPair = previousTwoWords.trim().lowercase()
        val prevPairRaw = previousTwoWords.trim()
        val fullBefore = if (sentenceBeforeCursor.isNotBlank()) sentenceBeforeCursor else listOf(prevPairRaw, word).filter { it.isNotBlank() }.joinToString(" ")
        val prevThreeRaw = extractLastWords(sentenceBeforeCursor, word, 3)

        val isBanglaSentence = language == KeyboardLanguage.BANGLA ||
            word.any { it in '\u0980'..'\u09FF' } ||
            prevRaw.any { it in '\u0980'..'\u09FF' }

        val emojiList = if (enableEmojiSuggestion) {
            EmojiSenseEngine.suggest(fullBefore, word, isBanglaSentence)
        } else {
            emptyList()
        }

        // Fast cache hit only when custom lists are small/static key
        val cacheKey = "${language.code}|$writingContext|$enableAutoCorrect|$enableEmojiSuggestion|$word|$prevPairRaw|${personalWords.size}|${learnedWords.size}|${personalPatterns.size}|${replacements.size}|${fullBefore.takeLast(48)}"
        synchronized(cacheLock) {
            predictionCache[cacheKey]?.let { return it }
        }

        // 1. Exact text replacement shortcut match
        if (word.isNotEmpty()) {
            val replacement = replacements.firstOrNull {
                it.shortcut.equals(word, ignoreCase = true)
            }
            if (replacement != null) {
                val res = PredictionResult(
                    suggestions = listOfNotNull(word, replacement.phrase, emojiList.firstOrNull()),
                    autoCorrection = null,
                    leftSuggestion = word,
                    middleSuggestion = replacement.phrase,
                    emojiSuggestions = emojiList
                )
                return cacheAndReturn(cacheKey, res)
            }
        }

        // 2. Empty current word -> Left: strongest contextual next word, Middle: personal style / alternative, Right: Emoji-only
        if (word.isEmpty()) {
            val (personalNext, personalPhrase) = PersonalIntelligenceEngine.predictNextWords(
                patterns = personalPatterns,
                previousWord = prev,
                previousTwoWords = prevPair,
                contextKey = writingContext
            )
            val intentNext = if (isBanglaSentence) {
                SmartSenseEngine.lookupBanglaIntent(prevRaw, prevPairRaw, prevThreeRaw)
            } else {
                SmartSenseEngine.lookupEnglishIntent(prevPair, prevThreeRaw.lowercase())
            }
            val dictNext = intentNext ?: if (language == KeyboardLanguage.BANGLA) {
                DictionaryData.banglaTrigrams[prevPair]
                    ?: DictionaryData.banglaBigrams[prev]
                    ?: listOf("আমি", "তুমি", "কেমন")
            } else {
                DictionaryData.englishTrigrams[prevPair]
                    ?: DictionaryData.englishBigrams[prev]
                    ?: listOf("I", "The", "How")
            }

            val leftSlot = dictNext.firstOrNull() ?: personalNext.firstOrNull() ?: if (language == KeyboardLanguage.BANGLA) "আমি" else "I"
            val middleCandidates = buildList {
                personalPhrase?.let { if (!it.equals(leftSlot, ignoreCase = true)) add(it) }
                for (w in personalNext) {
                    if (!w.equals(leftSlot, ignoreCase = true) && w !in this) add(w)
                }
                for (w in dictNext) {
                    if (!w.equals(leftSlot, ignoreCase = true) && w !in this) add(w)
                }
            }
            val middleSlot = middleCandidates.firstOrNull()
                ?: if (language == KeyboardLanguage.BANGLA) "ভালো" else "The"

            val merged = buildList {
                add(leftSlot)
                if (middleSlot.isNotBlank() && middleSlot !in this) add(middleSlot)
                emojiList.firstOrNull()?.let { if (it !in this) add(it) }
            }.take(3)

            return cacheAndReturn(
                cacheKey,
                PredictionResult(
                    suggestions = merged,
                    autoCorrection = null,
                    leftSuggestion = leftSlot,
                    middleSuggestion = middleSlot,
                    emojiSuggestions = emojiList
                )
            )
        }

        // 3. Detect script of current word so mixed Bangla-English typing stays accurate without junk
        val hasBanglaChars = word.any { it in '\u0980'..'\u09FF' }
        val hasLatinChars = word.any { it in 'a'..'z' || it in 'A'..'Z' }
        val effectiveLanguage = when {
            hasBanglaChars && !hasLatinChars -> KeyboardLanguage.BANGLA
            hasLatinChars && !hasBanglaChars -> KeyboardLanguage.ENGLISH
            else -> language
        }

        val lowerWord = word.lowercase()
        val isAllCaps = effectiveLanguage == KeyboardLanguage.ENGLISH &&
            word.length > 1 && word.all { !it.isLetter() || it.isUpperCase() }
        val isCapitalized = effectiveLanguage == KeyboardLanguage.ENGLISH &&
            word.firstOrNull()?.isUpperCase() == true && !isAllCaps

        fun matchCase(candidate: String): String {
            if (effectiveLanguage == KeyboardLanguage.BANGLA) return candidate
            if (candidate.contains('\'')) return candidate
            return when {
                isAllCaps -> candidate.uppercase()
                isCapitalized -> candidate.replaceFirstChar { it.uppercaseChar() }
                else -> candidate
            }
        }

        // 4. Context boost words from Smart Sense + dictionary n-grams
        val contextBoostSet = if (effectiveLanguage == KeyboardLanguage.BANGLA) {
            (SmartSenseEngine.lookupBanglaIntent(prevRaw, prevPairRaw, prevThreeRaw).orEmpty() +
                DictionaryData.banglaTrigrams[prevPair].orEmpty() +
                DictionaryData.banglaBigrams[prev].orEmpty()).toSet()
        } else {
            (SmartSenseEngine.lookupEnglishIntent(prevPair, prevThreeRaw.lowercase()).orEmpty() +
                DictionaryData.englishTrigrams[prevPair].orEmpty() +
                DictionaryData.englishBigrams[prev].orEmpty())
                .map { it.lowercase() }.toSet()
        }

        // 5. Build ranked candidate pools: standard/dictionary (for Left) and personal style (for Middle)
        val dictScored = HashMap<String, Int>(24)
        val personalScored = HashMap<String, Int>(16)

        for (lw in learnedWords) {
            if (lw.languageCode == effectiveLanguage.code && lw.word.lowercase().startsWith(lowerWord)) {
                val boost = if (lw.word.lowercase() in contextBoostSet) 260 else 0
                personalScored[lw.word] = 950 + (lw.frequency * 25).coerceAtMost(520) + boost
            }
        }
        val personalBoosts = PersonalIntelligenceEngine.boostPrefixMatches(
            patterns = personalPatterns,
            currentPrefix = lowerWord,
            previousWord = prev,
            contextKey = writingContext
        )
        for ((pWord, boostPts) in personalBoosts) {
            personalScored[pWord] = (personalScored[pWord] ?: 900) + boostPts
        }
        for (pw in personalWords) {
            if (pw.word.lowercase().startsWith(lowerWord)) {
                personalScored[pw.word] = 1650
                dictScored[pw.word] = 1650
            }
        }

        val firstChar = if (effectiveLanguage == KeyboardLanguage.BANGLA) word.first() else lowerWord.first()
        val bucket = if (effectiveLanguage == KeyboardLanguage.BANGLA) banglaBuckets[firstChar] else englishBuckets[firstChar]
        if (bucket != null) {
            for ((candidate, freq) in bucket) {
                val candKey = if (effectiveLanguage == KeyboardLanguage.BANGLA) candidate else candidate.lowercase()
                if (candKey.startsWith(lowerWord)) {
                    val contextBoost = if (candKey in contextBoostSet) 360 else 0
                    val exactLengthBonus = if (candKey.length == lowerWord.length) 60 else 0
                    val score = freq + contextBoost + exactLengthBonus
                    val existing = dictScored[candidate]
                    if (existing == null || score > existing) {
                        dictScored[candidate] = score
                    }
                }
            }
        }

        val dictMatches = dictScored.entries.sortedByDescending { it.value }.map { matchCase(it.key) }.distinct()
        val personalMatches = personalScored.entries.sortedByDescending { it.value }.map { matchCase(it.key) }.distinct()

        val isPersonalExact = personalWords.any { it.word.equals(word, ignoreCase = true) }
        val isPreservedMixed = effectiveLanguage == KeyboardLanguage.ENGLISH &&
            isBanglaSentence && SmartSenseEngine.isPreservedEnglishTerm(word)
        val banglishTarget = if (effectiveLanguage == KeyboardLanguage.ENGLISH) {
            SmartSenseEngine.banglishSuggestion(word)
        } else null
        val isBanglish = effectiveLanguage == KeyboardLanguage.ENGLISH &&
            (banglishTarget != null ||
                PersonalIntelligenceEngine.isLikelyBanglishWord(word) ||
                PersonalIntelligenceEngine.isLikelyBanglishWord(prev))
        val isBaseExact = if (effectiveLanguage == KeyboardLanguage.BANGLA) {
            word in banglaExact
        } else {
            lowerWord in englishLowerExact
        }

        // 6. Spelling correction check (never corrupt Banglish or preserved English terms inside Bangla)
        val knownTypo = if (effectiveLanguage == KeyboardLanguage.ENGLISH && !isPersonalExact && !isBanglish && !isPreservedMixed) {
            DictionaryData.commonTypos[lowerWord] ?: SmartSenseEngine.extraEnglishTypos[lowerWord]
        } else null

        val fuzzySuggestion: String? = if (
            knownTypo == null && !isPersonalExact && !isBaseExact && !isBanglish && !isPreservedMixed && word.length >= 3
        ) {
            if (effectiveLanguage == KeyboardLanguage.ENGLISH) {
                findClosestEnglishWord(lowerWord, contextBoostSet)?.let(::matchCase)
            } else {
                findClosestBanglaWord(word)
            }
        } else null

        val bestSpellingFix: String? = knownTypo?.let {
            if (it.startsWith("I") || it.contains('\'')) it else matchCase(it)
        } ?: fuzzySuggestion

        val autoCorrection = if (enableAutoCorrect && effectiveLanguage == KeyboardLanguage.ENGLISH && !isPersonalExact && !isBanglish && !isPreservedMixed) {
            bestSpellingFix?.takeIf { !it.equals(word, ignoreCase = true) }
        } else null

        // 7. Strict 3-slot assignment:
        //    - LEFT (Correct Word Sense): spelling correction > top prefix completion > exact valid word
        //    - MIDDLE (Personal Writing Style Sense): Banglish match > personal habit/learned word > literal typed word (when correcting) > next contextual word
        //    - RIGHT (Emoji Sense): strictly emoji-only list
        val leftSlot: String = when {
            bestSpellingFix != null && !isBaseExact && !isPersonalExact -> bestSpellingFix
            knownTypo != null && !knownTypo.equals(word, ignoreCase = true) -> matchCase(knownTypo)
            !isBaseExact && !isPersonalExact && dictMatches.isNotEmpty() -> dictMatches[0]
            else -> word
        }

        val middleSlot: String = when {
            banglishTarget != null && !banglishTarget.equals(leftSlot, ignoreCase = true) -> banglishTarget
            personalMatches.firstOrNull { !it.equals(leftSlot, ignoreCase = true) } != null ->
                personalMatches.first { !it.equals(leftSlot, ignoreCase = true) }
            bestSpellingFix != null && !leftSlot.equals(word, ignoreCase = true) -> word
            dictMatches.firstOrNull { !it.equals(leftSlot, ignoreCase = true) } != null ->
                dictMatches.first { !it.equals(leftSlot, ignoreCase = true) }
            effectiveLanguage == KeyboardLanguage.BANGLA ->
                SmartSenseEngine.banglaWordNext[word]?.firstOrNull()
                    ?: DictionaryData.banglaBigrams[word]?.firstOrNull()
                    ?: "ভালো"
            else ->
                DictionaryData.englishBigrams[lowerWord]?.firstOrNull()?.let(::matchCase)
                    ?: "and"
        }

        val suggestions = buildList {
            add(leftSlot)
            if (middleSlot.isNotBlank() && !middleSlot.equals(leftSlot, ignoreCase = true)) {
                add(middleSlot)
            }
            if (enableEmojiSuggestion) {
                emojiList.firstOrNull()?.let { if (it !in this) add(it) }
            }
            if (size < 3) {
                dictMatches.firstOrNull { it !in this }?.let { add(it) }
            }
        }.take(3)

        return cacheAndReturn(
            cacheKey,
            PredictionResult(
                suggestions = suggestions,
                autoCorrection = autoCorrection,
                leftSuggestion = leftSlot,
                middleSuggestion = middleSlot,
                emojiSuggestions = emojiList
            )
        )
    }

    private fun cacheAndReturn(key: String, result: PredictionResult): PredictionResult {
        synchronized(cacheLock) {
            predictionCache[key] = result
        }
        return result
    }

    private fun extractLastWords(before: String, currentWord: String, count: Int): String {
        val trimmed = if (currentWord.isNotEmpty() && before.trimEnd().endsWith(currentWord)) {
            before.trimEnd().dropLast(currentWord.length).trimEnd()
        } else {
            before.trimEnd()
        }
        if (trimmed.isEmpty()) return ""
        val parts = trimmed.split(Regex("""\s+""")).filter { it.isNotBlank() }
        return parts.takeLast(count).joinToString(" ")
    }

    fun checkReplacement(word: String, replacements: List<TextReplacementEntity>): String? {
        return replacements.firstOrNull { it.shortcut.equals(word.trim(), ignoreCase = true) }?.phrase
    }

    private fun findClosestEnglishWord(target: String, contextBoostSet: Set<String>): String? {
        val maxDist = if (target.length >= 5) 2 else 1
        var bestWord: String? = null
        var bestScore = Float.MAX_VALUE

        for ((candidate, freq) in englishDict) {
            val lower = candidate.lowercase()
            if (abs(lower.length - target.length) > maxDist) continue
            if (lower == target) continue
            // Quick first/last character filter for edit distance 2 speed
            if (maxDist == 2 && lower[0] != target[0] && lower.last() != target.last()) continue

            val dist = damerauWeightedDistance(target, lower, maxDist)
            if (dist <= maxDist.toFloat() + 0.05f) {
                val contextBonus = if (lower in contextBoostSet) 260f else 0f
                val score = (dist * 520f) - (freq * 0.45f) - contextBonus
                if (score < bestScore) {
                    bestScore = score
                    bestWord = candidate
                }
            }
        }
        return bestWord
    }

    private fun findClosestBanglaWord(target: String): String? {
        var bestWord: String? = null
        var bestScore = Float.MAX_VALUE
        for ((candidate, freq) in banglaDict) {
            if (abs(candidate.length - target.length) > 1) continue
            if (candidate == target) continue
            val dist = banglaEditDistance(target, candidate)
            if (dist <= 1.05f) {
                val score = (dist * 450f) - (freq * 0.4f)
                if (score < bestScore) {
                    bestScore = score
                    bestWord = candidate
                }
            }
        }
        return bestWord
    }

    /**
     * Damerau-Levenshtein with QWERTY neighbor proximity weighting (0.72 cost for adjacent keys).
     */
    private fun damerauWeightedDistance(a: String, b: String, maxDist: Int): Float {
        val m = a.length
        val n = b.length
        if (abs(m - n) > maxDist) return (maxDist + 2).toFloat()

        val dp = Array(m + 1) { FloatArray(n + 1) }
        for (i in 0..m) dp[i][0] = i.toFloat()
        for (j in 0..n) dp[0][j] = j.toFloat()

        for (i in 1..m) {
            var rowMin = Float.MAX_VALUE
            val ac = a[i - 1]
            val neighbors = DictionaryData.qwertyNeighbors[ac]
            for (j in 1..n) {
                val bc = b[j - 1]
                val subCost = when {
                    ac == bc -> 0f
                    neighbors != null && bc in neighbors -> 0.72f
                    else -> 1f
                }
                var v = minOf(
                    dp[i][j - 1] + 1f,
                    dp[i - 1][j] + 1f,
                    dp[i - 1][j - 1] + subCost
                )
                if (i > 1 && j > 1 && ac == b[j - 2] && a[i - 2] == bc) {
                    v = minOf(v, dp[i - 2][j - 2] + 0.85f)
                }
                dp[i][j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > maxDist + 0.05f) return (maxDist + 2).toFloat()
        }
        return dp[m][n]
    }

    private fun banglaEditDistance(a: String, b: String): Float {
        val m = a.length
        val n = b.length
        if (abs(m - n) > 1) return 3f
        val dp = Array(m + 1) { FloatArray(n + 1) }
        for (i in 0..m) dp[i][0] = i.toFloat()
        for (j in 0..n) dp[0][j] = j.toFloat()
        for (i in 1..m) {
            var rowMin = Float.MAX_VALUE
            for (j in 1..n) {
                val ac = a[i - 1]
                val bc = b[j - 1]
                val subCost = when {
                    ac == bc -> 0f
                    areBanglaSimilar(ac, bc) -> 0.45f
                    else -> 1f
                }
                val v = minOf(dp[i][j - 1] + 1f, dp[i - 1][j] + 1f, dp[i - 1][j - 1] + subCost)
                dp[i][j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > 1.05f) return 3f
        }
        return dp[m][n]
    }

    private fun areBanglaSimilar(a: Char, b: Char): Boolean {
        for (group in DictionaryData.banglaConfusionGroups) {
            if (a in group && b in group) return true
        }
        return false
    }
}
