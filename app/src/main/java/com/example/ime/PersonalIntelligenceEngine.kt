package com.example.ime

import com.example.data.UserPatternEntity
import com.example.data.WritingContextKey

/**
 * Local-only Personal Writing Intelligence & Banglish-aware adaptive ranking layer.
 * Runs completely on-device as a lightweight ranking layer ABOVE the standard dictionary
 * and PredictionEngine (never replaces the base dictionary).
 *
 * Features:
 * - Recognizes Banglish (Romanized Bangla) so English autocorrect never corrupts it
 * - Ranks learned personal unigrams, bigrams, trigrams, and multi-word phrases
 * - Context-separated scoring (CHAT, EMAIL, SEARCH, NOTE, GENERAL)
 * - Acceptance vs rejection weighting (consistently rejected suggestions sink gracefully)
 */
object PersonalIntelligenceEngine {

    /**
     * Common Romanized Bangla (Banglish) lexicon used to protect Banglish words from
     * aggressive English spell-correction and detect mixed-language writing patterns.
     */
    val banglishLexicon: Set<String> = setOf(
        "ami", "tumi", "apni", "amar", "tomar", "apnar", "amader", "tomader", "tar", "tader",
        "o", "se", "tara", "eta", "ota", "eita", "oita", "seta", "ei", "oi",
        "ki", "kno", "keno", "kivabe", "kothay", "kokhon", "ke", "kar", "kon", "koto",
        "na", "nai", "ne", "ha", "hyan", "haan", "ji", "accha", "accah", "achha", "thik",
        "valo", "bhalo", "baje", "kharap", "sundor", "darun", "moja", "khushi", "kosto", "dukho",
        "acho", "achen", "achi", "ache", "chilo", "chilam", "hobe", "hoy", "hoise", "hoyeche",
        "chai", "chao", "chan", "lagbe", "lage", "parbo", "parina", "paro", "paren", "pari",
        "korbo", "korchi", "koro", "koren", "kori", "kora", "kore", "korle", "korlam", "korse",
        "korte", "korten", "korun", "korish", "kortesi", "kortecho",
        "jabo", "jao", "jan", "jai", "jachi", "gelo", "gese", "gele", "jawa", "jaw",
        "asbo", "aso", "asen", "aschi", "ese", "ashe", "ashbe", "asho",
        "dekhbo", "dekho", "dekhi", "dekhlam", "dekhe", "dekhsi", "dekha",
        "bolbo", "bolo", "boli", "bollam", "bole", "bolse", "kotha", "sunbo", "shuno", "suno",
        "khabo", "khao", "khai", "khawa", "kheye", "pani", "bhat", "cha", "khabar",
        "ekhon", "ekhun", "pore", "age", "aj", "aaj", "kal", "goto", "shokal", "dupur", "bikal", "rat", "din",
        "aro", "arekta", "kichu", "sob", "sobai", "shob", "onek", "khub", "ektu", "ektuk", "beshi", "kom",
        "kintu", "tobe", "ar", "ebong", "ba", "jodi", "tahole", "tai", "jonno", "sathe", "kache", "theke", "diye", "niye",
        "bhai", "vai", "apu", "bon", "ma", "baba", "dost", "bondhu", "babu", "jan", "priyo",
        "dhonnobad", "salam", "assalamu", "alaikum", "waalaikum", "allah", "inshallah", "alhamdulillah", "mashallah",
        "biday", "shuvo", "jonmodin", "eid", "mubarak", "shobai", "bhalobasha", "valobasha", "mon", "hasi", "kanna",
        "bari", "basha", "basa", "office", "kaj", "taka", "poisha", "samoy", "somoy", "karon", "bisoy", "bepar",
        "ekta", "duita", "tinta", "notun", "puraton", "boro", "choto", "sohoj", "kothin", "dorkar", "proyojon",
        "parle", "holo", "hocche", "hoccilo", "thako", "thaki", "thaken", "thakbe", "rakho", "dao", "de", "den", "nao", "nen",
        "firi", "phiri", "ber", "ghor", "rasta", "gari", "bazar", "dokan", "boi", "kagoj", "kolom",
        "kemon", "kmn", "vlo", "bhl", "tmk", "amk", "amr", "tmr", "korsi", "krsen", "plz", "btw", "idk"
    )

    val defaultBanglishBigrams: Map<String, List<String>> = mapOf(
        "ami" to listOf("chai", "bhalo", "korbo"),
        "tumi" to listOf("kemon", "ki", "kothay"),
        "apni" to listOf("kemon", "ki", "kothay"),
        "kemon" to listOf("acho", "achen", "lagche"),
        "ki" to listOf("korcho", "khobor", "ki"),
        "aro" to listOf("valo", "kichu", "sundor"),
        "bhalo" to listOf("acho", "laglo", "hobe"),
        "valo" to listOf("hobe", "acho", "laglo"),
        "kivabe" to listOf("korle", "korbo", "hobe"),
        "eta" to listOf("ki", "onek", "khub"),
        "khub" to listOf("sundor", "valo", "moja"),
        "onek" to listOf("dhonnobad", "sundor", "valo"),
        "ekhon" to listOf("kothay", "ki", "ami"),
        "assalamu" to listOf("alaikum", "salam", "bhai")
    )

    val defaultBanglishTrigrams: Map<String, List<String>> = mapOf(
        "ami chai" to listOf("aro", "tumi", "ekta"),
        "tumi kemon" to listOf("acho", "achen", "feel"),
        "apni kemon" to listOf("achen", "acho", "sen"),
        "kivabe korle" to listOf("valo", "hobe", "sohoj"),
        "eta ki" to listOf("possible", "thik", "valo"),
        "ki ki" to listOf("add", "lagbe", "ache"),
        "aro kichu" to listOf("add", "valo", "bolte"),
        "ami valo" to listOf("achi", "ache", "lagche")
    )

    fun isLikelyBanglishWord(word: String): Boolean {
        val lower = word.trim().lowercase()
        return lower.length >= 2 && lower in banglishLexicon
    }

    fun detectLanguageTag(word: String, prevWord: String): String {
        val hasBangla = word.any { it in '\u0980'..'\u09FF' } || prevWord.any { it in '\u0980'..'\u09FF' }
        return when {
            hasBangla -> "bn"
            isLikelyBanglishWord(word) || isLikelyBanglishWord(prevWord) -> "banglish"
            else -> "en"
        }
    }

    private fun patternScore(entry: UserPatternEntity, activeContext: WritingContextKey, now: Long): Double {
        val net = (entry.acceptedCount * 1.8) - (entry.rejectedCount * 2.2)
        if (net <= 0.0) return -1.0
        val contextBoost = when {
            entry.contextKey == activeContext.name -> 2.1
            entry.contextKey == WritingContextKey.GENERAL.name -> 1.25
            else -> 0.72
        }
        val recencyDays = ((now - entry.lastUsedAt).coerceAtLeast(0L) / 86_400_000.0)
        val recencyFactor = 1.0 / (1.0 + recencyDays * 0.12)
        val typeBoost = when (entry.patternType) {
            "TRIGRAM" -> 2.4
            "PHRASE" -> 1.9
            "BIGRAM" -> 1.5
            else -> 1.0
        }
        return net * contextBoost * recencyFactor * typeBoost
    }

    /**
     * Returns ranked next-word or phrase suggestions learned from this specific user's history.
     * Falls back seamlessly to Banglish defaults when typing Banglish context without learned entries yet.
     */
    fun predictNextWords(
        patterns: List<UserPatternEntity>,
        previousWord: String,
        previousTwoWords: String,
        contextKey: WritingContextKey,
        now: Long = System.currentTimeMillis()
    ): Pair<List<String>, String?> {
        val prev = previousWord.trim().lowercase()
        val prevTwo = previousTwoWords.trim().lowercase()

        val rankedWords = HashMap<String, Double>(12)
        var bestPhrase: Pair<String, Double>? = null

        for (p in patterns) {
            val s = patternScore(p, contextKey, now)
            if (s <= 0.0) continue

            when (p.patternType) {
                "TRIGRAM" -> if (prevTwo.isNotEmpty() && p.triggerKey == prevTwo) {
                    val existing = rankedWords[p.suggestion] ?: 0.0
                    if (s > existing) rankedWords[p.suggestion] = s
                }
                "BIGRAM" -> if (prev.isNotEmpty() && p.triggerKey == prev) {
                    val existing = rankedWords[p.suggestion] ?: 0.0
                    if (s > existing) rankedWords[p.suggestion] = s
                }
                "PHRASE" -> if (
                    (prevTwo.isNotEmpty() && p.triggerKey == prevTwo) ||
                    (prev.isNotEmpty() && p.triggerKey == prev)
                ) {
                    if (bestPhrase == null || s > bestPhrase.second) {
                        bestPhrase = p.suggestion to s
                    }
                }
            }
        }

        val learnedTop = rankedWords.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .toMutableList()

        // Add subtle Banglish defaults only if the user is writing in Banglish
        if (prevTwo.isNotEmpty()) {
            defaultBanglishTrigrams[prevTwo]?.forEach { w ->
                if (w !in learnedTop) learnedTop.add(w)
            }
        }
        if (prev.isNotEmpty()) {
            defaultBanglishBigrams[prev]?.forEach { w ->
                if (w !in learnedTop) learnedTop.add(w)
            }
        }

        return learnedTop.take(3) to bestPhrase?.first
    }

    /**
     * Returns personalized word/prefix boosts for the word currently being typed.
     */
    fun boostPrefixMatches(
        patterns: List<UserPatternEntity>,
        currentPrefix: String,
        previousWord: String,
        contextKey: WritingContextKey,
        now: Long = System.currentTimeMillis()
    ): Map<String, Int> {
        val lowerPrefix = currentPrefix.trim().lowercase()
        val prev = previousWord.trim().lowercase()
        if (lowerPrefix.isEmpty()) return emptyMap()
        val out = HashMap<String, Int>(8)

        for (p in patterns) {
            if (p.patternType == "PHRASE") continue
            if (!p.suggestion.lowercase().startsWith(lowerPrefix)) continue
            val s = patternScore(p, contextKey, now)
            if (s <= 0.0) continue
            val matchBonus = if (p.triggerKey.isNotEmpty() && p.triggerKey == prev) 1.6 else 1.0
            val pts = (s * 95.0 * matchBonus).toInt().coerceIn(80, 1400)
            val prevScore = out[p.suggestion] ?: 0
            if (pts > prevScore) out[p.suggestion] = pts
        }
        return out
    }
}
