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
    val autoCorrection: String? = null
)

/**
 * Fast, offline, privacy-first predictive text & autocorrect engine for English and Bangla.
 * Zero network calls.
 * - Pre-indexed prefix completion ranked by dictionary frequency + personal dictionary + learned words
 * - Trigram & bigram context-aware next-word prediction
 * - QWERTY-weighted Damerau-Levenshtein typo correction (edit distance 1 & 2) + Bangla spelling similarity
 * - Mixed-script awareness (detects Latin vs Bangla word script cleanly)
 * - Exact text replacement shortcuts (e.g. "omw" -> "On my way!")
 * - Optional inline emoji hint in the third slot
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
        personalPatterns: List<UserPatternEntity> = emptyList()
    ): PredictionResult {
        val word = currentWord.trim()
        val prev = previousWord.trim().lowercase()
        val prevPair = previousTwoWords.trim().lowercase()

        // 1. Exact text replacement shortcut match takes highest priority
        if (word.isNotEmpty()) {
            val replacement = replacements.firstOrNull {
                it.shortcut.equals(word, ignoreCase = true)
            }
            if (replacement != null) {
                return PredictionResult(
                    suggestions = listOf(word, replacement.phrase),
                    autoCorrection = null
                )
            }
        }

        // 2. Empty current word -> Personal Intelligence (learned trigrams/bigrams/phrases + Banglish) then dictionary fallback
        if (word.isEmpty()) {
            val (personalNext, personalPhrase) = PersonalIntelligenceEngine.predictNextWords(
                patterns = personalPatterns,
                previousWord = prev,
                previousTwoWords = prevPair,
                contextKey = writingContext
            )
            val dictNext = if (language == KeyboardLanguage.BANGLA) {
                DictionaryData.banglaTrigrams[prevPair]
                    ?: DictionaryData.banglaBigrams[prev]
                    ?: listOf("আমি", "কেমন", "ভালো")
            } else {
                DictionaryData.englishTrigrams[prevPair]
                    ?: DictionaryData.englishBigrams[prev]
                    ?: listOf("I", "The", "How")
            }
            val merged = buildList {
                if (personalNext.isNotEmpty()) add(personalNext[0])
                if (personalPhrase != null && personalPhrase !in this) {
                    add(personalPhrase)
                }
                for (w in personalNext) {
                    if (size >= 3) break
                    if (w !in this) add(w)
                }
                for (w in dictNext) {
                    if (size >= 3) break
                    if (w !in this) add(w)
                }
            }
            val emojiHint = if (enableEmojiSuggestion) {
                EmojiCatalog.suggestForWord(prevPair) ?: EmojiCatalog.suggestForWord(prev)
            } else null

            val list = if (emojiHint != null && merged.isNotEmpty() && emojiHint !in merged) {
                listOf(merged[0], merged.getOrElse(1) { merged[0] }, emojiHint).distinct()
            } else {
                merged
            }
            return PredictionResult(suggestions = list.take(3))
        }

        // 3. Detect script of current word so mixed Bangla-English typing stays accurate without mixing junk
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
            return when {
                isAllCaps -> candidate.uppercase()
                isCapitalized -> candidate.replaceFirstChar { it.uppercaseChar() }
                else -> candidate
            }
        }

        // 4. Context boost words (from trigram/bigram preceding the word being typed)
        val contextBoostSet = if (effectiveLanguage == KeyboardLanguage.BANGLA) {
            (DictionaryData.banglaTrigrams[prevPair].orEmpty() + DictionaryData.banglaBigrams[prev].orEmpty()).toSet()
        } else {
            (DictionaryData.englishTrigrams[prevPair].orEmpty() + DictionaryData.englishBigrams[prev].orEmpty())
                .map { it.lowercase() }.toSet()
        }

        // 5. Build ranked candidate pool: Personal + PersonalIntelligence + Learned + Bucketed Base Dictionary
        val scored = HashMap<String, Int>(24)
        for (lw in learnedWords) {
            if (lw.languageCode == effectiveLanguage.code && lw.word.lowercase().startsWith(lowerWord)) {
                val boost = if (lw.word.lowercase() in contextBoostSet) 260 else 0
                scored[lw.word] = 950 + (lw.frequency * 25).coerceAtMost(520) + boost
            }
        }
        val personalBoosts = PersonalIntelligenceEngine.boostPrefixMatches(
            patterns = personalPatterns,
            currentPrefix = lowerWord,
            previousWord = prev,
            contextKey = writingContext
        )
        for ((pWord, boostPts) in personalBoosts) {
            val existing = scored[pWord] ?: 900
            scored[pWord] = existing + boostPts
        }
        for (pw in personalWords) {
            if (pw.word.lowercase().startsWith(lowerWord)) {
                scored[pw.word] = 1650
            }
        }

        val firstChar = if (effectiveLanguage == KeyboardLanguage.BANGLA) word.first() else lowerWord.first()
        val bucket = if (effectiveLanguage == KeyboardLanguage.BANGLA) banglaBuckets[firstChar] else englishBuckets[firstChar]
        if (bucket != null) {
            for ((candidate, freq) in bucket) {
                val candKey = if (effectiveLanguage == KeyboardLanguage.BANGLA) candidate else candidate.lowercase()
                if (candKey.startsWith(lowerWord)) {
                    val contextBoost = if (candKey in contextBoostSet) 320 else 0
                    val exactLengthBonus = if (candKey.length == lowerWord.length) 60 else 0
                    val existing = scored[candidate]
                    val score = freq + contextBoost + exactLengthBonus
                    if (existing == null || score > existing) {
                        scored[candidate] = score
                    }
                }
            }
        }

        val prefixMatches = scored.entries
            .sortedByDescending { it.value }
            .map { matchCase(it.key) }
            .distinct()

        val isPersonalExact = personalWords.any { it.word.equals(word, ignoreCase = true) }
        val isBanglish = effectiveLanguage == KeyboardLanguage.ENGLISH &&
            (PersonalIntelligenceEngine.isLikelyBanglishWord(word) ||
                PersonalIntelligenceEngine.isLikelyBanglishWord(prev))
        val isBaseExact = if (effectiveLanguage == KeyboardLanguage.BANGLA) {
            word in banglaExact
        } else {
            lowerWord in englishLowerExact
        }

        // 6. Autocorrect & Spelling Similarity check (protect Banglish words from English corruption)
        var correction: String? = null
        val fuzzySuggestion: String? = if (!isPersonalExact && !isBaseExact && !isBanglish && word.length >= 3) {
            if (effectiveLanguage == KeyboardLanguage.ENGLISH) {
                findClosestEnglishWord(lowerWord, contextBoostSet)?.let(::matchCase)
            } else {
                findClosestBanglaWord(word)
            }
        } else null

        if (enableAutoCorrect && effectiveLanguage == KeyboardLanguage.ENGLISH && !isPersonalExact && !isBanglish) {
            val typo = DictionaryData.commonTypos[lowerWord]
            if (typo != null && typo != word) {
                correction = if (typo.startsWith("I") || typo == "I") typo else matchCase(typo)
            } else if (!isBaseExact && word.length >= 3) {
                correction = fuzzySuggestion
            }
        }

        // 7. Compose intelligent 3-slot prediction bar:
        //    - If autocorrecting: Left = literal word, Center = correction, Right = emoji / alternative
        //    - If partial prefix: Left = top completion, Center = best alternative / predicted, Right = next / emoji
        //    - If exact valid word: Left = word, Center = next best completion/context, Right = emoji / alternative
        val emojiHint = if (enableEmojiSuggestion) EmojiCatalog.suggestForWord(lowerWord) else null
        val suggestions = buildList {
            when {
                correction != null -> {
                    add(word)
                    if (correction !in this) add(correction)
                }
                !isBaseExact && !isPersonalExact && prefixMatches.isNotEmpty() -> {
                    // Top completion first (most likely word completion!)
                    add(prefixMatches[0])
                    if (prefixMatches.size > 1 && prefixMatches[1] !in this) {
                        add(prefixMatches[1])
                    } else if (fuzzySuggestion != null && fuzzySuggestion !in this) {
                        add(fuzzySuggestion)
                    } else if (word !in this) {
                        add(word)
                    }
                }
                !isBaseExact && !isPersonalExact && fuzzySuggestion != null -> {
                    add(fuzzySuggestion)
                    if (word !in this) add(word)
                }
                else -> {
                    add(word)
                    val second = prefixMatches.firstOrNull { !it.equals(word, ignoreCase = true) }
                        ?: if (effectiveLanguage == KeyboardLanguage.ENGLISH) {
                            (DictionaryData.englishBigrams[lowerWord]?.firstOrNull())?.let(::matchCase)
                        } else {
                            DictionaryData.banglaBigrams[word]?.firstOrNull()
                        }
                    if (second != null && second !in this) add(second)
                }
            }

            if (emojiHint != null && emojiHint !in this && size < 3) {
                add(emojiHint)
            }
            for (cand in prefixMatches) {
                if (size >= 3) break
                if (cand !in this) add(cand)
            }
            if (size < 3 && fuzzySuggestion != null && fuzzySuggestion !in this) {
                add(fuzzySuggestion)
            }
            if (size < 3 && word !in this) {
                add(word)
            }
            if (size < 3) {
                val fallbacks = if (effectiveLanguage == KeyboardLanguage.BANGLA) {
                    listOf("আমি", "ভালো", "আছে")
                } else {
                    listOf("the", "and", "to").map(::matchCase)
                }
                for (fb in fallbacks) {
                    if (size >= 3) break
                    if (fb !in this) add(fb)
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
