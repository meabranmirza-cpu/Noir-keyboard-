package com.example.ime

import com.example.data.EmojiStylePreference
import com.example.data.KeyboardSettings

/**
 * Three strictly separated intelligent emoji recommendation groups computed from
 * a single shared sentence-parse pass.
 * - [textMatch]: Direct semantic match to words, objects, and actions.
 * - [feelingMatch]: Emotional intent, implied feeling, negation, sarcasm, and tone.
 * - [aestheticMatch]: Visual/stylistic pairings adapted to mood and user style preference.
 */
data class ThreeTypeEmojiSuggestions(
    val textMatch: List<String>,
    val feelingMatch: List<String>,
    val aestheticMatch: List<String>,
    val detectedMood: EmojiMood? = null,
    val contextKey: String = "neutral"
) {
    val isEmpty: Boolean
        get() = textMatch.isEmpty() && feelingMatch.isEmpty() && aestheticMatch.isEmpty()

    fun allDisplayed(): List<String> = textMatch + feelingMatch + aestheticMatch

    companion object {
        val DEFAULT = ThreeTypeEmojiSuggestions(
            textMatch = listOf("😊", "👍", "💬"),
            feelingMatch = listOf("🙂", "🥰", "😌"),
            aestheticMatch = listOf("✨", "🤍", "🌿"),
            detectedMood = null,
            contextKey = "neutral"
        )
    }
}

/**
 * Shared parsed context built once per keystroke/refresh so Text, Feeling, Aesthetic,
 * and EmojiSense pipelines never re-tokenize or re-normalize the same sentence.
 */
data class ParsedEmojiContext(
    val normalized: String,
    val tokens: List<String>,
    val isBangla: Boolean,
    val isQuestion: Boolean,
    val isExclamation: Boolean,
    val hasNegation: Boolean,
    val detectedMood: EmojiMood?
)

object ThreeTypeEmojiEngine {

    private data class ThreeTypeRule(
        val phrases: List<String>,
        val contextKey: String,
        val textMatch: List<String>,
        val feelingMatch: List<String>,
        val aestheticMatch: List<String>,
        val mood: EmojiMood
    )

    private val englishNegations = setOf(
        "not", "no", "never", "don't", "dont", "didn't", "didnt", "can't", "cant",
        "won't", "wont", "isn't", "isnt", "aren't", "arent", "wasn't", "wasnt",
        "nothing", "neither", "barely", "hardly", "without"
    )

    private val banglaNegations = setOf(
        "না", "নাই", "নেই", "নয়", "নয়", "নি", "পারিনা", "na", "nai", "nei", "noy", "ni"
    )

    private val highPrecisionRules: List<ThreeTypeRule> = listOf(
        // Exact scenario coverage + bilingual English / Bangla / Banglish
        ThreeTypeRule(
            phrases = listOf("missing you", "miss you", "i miss u", "miss u", "অনেক মনে পড়ছে", "অনেক মনে পড়ছে", "মনে পড়ছে", "মনে পড়ছে", "miss korchi"),
            contextKey = "missing_you",
            textMatch = listOf("🫂", "💌", "❤️"),
            feelingMatch = listOf("🥺", "😭", "🥹"),
            aestheticMatch = listOf("🦋", "🤍", "🌙"),
            mood = EmojiMood.LONELINESS
        ),
        ThreeTypeRule(
            phrases = listOf("beautiful day", "lovely day", "gorgeous day", "sundor din", "সুন্দর দিন", "beautiful morning"),
            contextKey = "beautiful_day",
            textMatch = listOf("☀️", "🌅", "🌸"),
            feelingMatch = listOf("😊", "🥰", "💛"),
            aestheticMatch = listOf("🦋", "🌷", "✨"),
            mood = EmojiMood.HAPPINESS
        ),
        ThreeTypeRule(
            phrases = listOf("angry with you", "mad at you", "so angry", "furious", "রাগ লাগছে", "খুব রাগ", "rag lagche", "rag hoyeche"),
            contextKey = "angry",
            textMatch = listOf("😠", "😡", "💢"),
            feelingMatch = listOf("😤", "😒", "🙄"),
            aestheticMatch = listOf("🖤", "⚡", "🌪️"),
            mood = EmojiMood.ANGER
        ),
        ThreeTypeRule(
            phrases = listOf("not happy", "unhappy", "i'm not happy", "i am not happy", "ভালো লাগছে না", "খুশি না", "mon kharap", "valo lage na", "bhalo lage na"),
            contextKey = "not_happy",
            textMatch = listOf("😔", "😕", "☁️"),
            feelingMatch = listOf("🥺", "😢", "💔"),
            aestheticMatch = listOf("🥀", "🌧️", "🖤"),
            mood = EmojiMood.SADNESS
        ),
        ThreeTypeRule(
            phrases = listOf("love you", "i love u", "in love", "ভালোবাসি", "তোমাকে ভালোবাসি", "bhalobashi", "valobashi"),
            contextKey = "love",
            textMatch = listOf("❤️", "😘", "💌"),
            feelingMatch = listOf("🥰", "🥹", "😍"),
            aestheticMatch = listOf("🌹", "🤍", "✨"),
            mood = EmojiMood.LOVE
        ),
        ThreeTypeRule(
            phrases = listOf("yeah right", "oh great", "totally fine", "sure buddy", "wow thanks", "just what i needed", "wah ki darun", "ki ar bolbo"),
            contextKey = "sarcasm",
            textMatch = listOf("🙄", "🙃", "🎭"),
            feelingMatch = listOf("😒", "😏", "😑"),
            aestheticMatch = listOf("💅", "☕", "🖤"),
            mood = EmojiMood.SARCASM
        ),
        ThreeTypeRule(
            phrases = listOf("happy birthday", "bday", "শুভ জন্মদিন", "জন্মদিন", "shuvo jonmodin", "jonmodin"),
            contextKey = "birthday",
            textMatch = listOf("🎂", "🎁", "🎈"),
            feelingMatch = listOf("🥳", "🎉", "🤩"),
            aestheticMatch = listOf("✨", "🎀", "🥂"),
            mood = EmojiMood.CELEBRATION
        ),
        ThreeTypeRule(
            phrases = listOf("good morning", "শুভ সকাল", "shuvo shokal", "morning"),
            contextKey = "morning",
            textMatch = listOf("☀️", "🌅", "☕"),
            feelingMatch = listOf("😊", "😌", "🙌"),
            aestheticMatch = listOf("🌸", "✨", "🌿"),
            mood = EmojiMood.HAPPINESS
        ),
        ThreeTypeRule(
            phrases = listOf("good night", "শুভ রাত্রি", "shuvo ratri", "sleep well"),
            contextKey = "night",
            textMatch = listOf("🌙", "🛏️", "💤"),
            feelingMatch = listOf("😴", "😌", "🥱"),
            aestheticMatch = listOf("🌌", "✨", "☁️"),
            mood = EmojiMood.RELAXATION
        ),
        ThreeTypeRule(
            phrases = listOf("thank you", "thanks a lot", "so grateful", "অনেক ধন্যবাদ", "ধন্যবাদ", "onek dhonnobad", "dhonnobad"),
            contextKey = "gratitude",
            textMatch = listOf("🙏", "💐", "🤝"),
            feelingMatch = listOf("🥹", "😊", "❤️"),
            aestheticMatch = listOf("🤍", "✨", "🕊️"),
            mood = EmojiMood.GRATITUDE
        ),
        ThreeTypeRule(
            phrases = listOf("finally done", "all done", "at last", "thank god", "শেষ হলো", "kaj sesh"),
            contextKey = "relief",
            textMatch = listOf("✅", "🏁", "🎉"),
            feelingMatch = listOf("😮‍💨", "😌", "🙌"),
            aestheticMatch = listOf("✨", "🌿", "☕"),
            mood = EmojiMood.RELAXATION
        ),
        ThreeTypeRule(
            phrases = listOf("so exhausted", "i'm exhausted", "i am exhausted", "so tired", "অনেক ক্লান্ত", "klanto"),
            contextKey = "exhausted",
            textMatch = listOf("😴", "🛏️", "☕"),
            feelingMatch = listOf("😩", "🥱", "🫠"),
            aestheticMatch = listOf("🌙", "🫧", "☁️"),
            mood = EmojiMood.DISAPPOINTMENT
        ),
        ThreeTypeRule(
            phrases = listOf("congratulations", "congrats", "so proud", "proud of you", "অভিনন্দন", "obhinondon"),
            contextKey = "celebration",
            textMatch = listOf("🏆", "🎊", "👏"),
            feelingMatch = listOf("🥳", "🥹", "🤩"),
            aestheticMatch = listOf("✨", "🥂", "🌟"),
            mood = EmojiMood.CELEBRATION
        ),
        ThreeTypeRule(
            phrases = listOf("eid mubarak", "ঈদ মোবারক"),
            contextKey = "eid",
            textMatch = listOf("🌙", "🕌", "🎉"),
            feelingMatch = listOf("🤲", "😊", "❤️"),
            aestheticMatch = listOf("✨", "⭐", "🤍"),
            mood = EmojiMood.CELEBRATION
        ),
        ThreeTypeRule(
            phrases = listOf("raining", "rain", "বৃষ্টি", "brishti", "bristi"),
            contextKey = "rain",
            textMatch = listOf("🌧️", "☔", "💧"),
            feelingMatch = listOf("😌", "🥺", "☕"),
            aestheticMatch = listOf("🌈", "🌫️", "🎧"),
            mood = EmojiMood.RELAXATION
        ),
        ThreeTypeRule(
            phrases = listOf("feeling lonely", "all alone", "so alone", "খুব একা", "khub eka"),
            contextKey = "loneliness",
            textMatch = listOf("🫂", "🕯️", "🌌"),
            feelingMatch = listOf("🥺", "😔", "💭"),
            aestheticMatch = listOf("🌙", "🤍", "🥀"),
            mood = EmojiMood.LONELINESS
        ),
        ThreeTypeRule(
            phrases = listOf("never give up", "you got this", "keep going"),
            contextKey = "motivation",
            textMatch = listOf("🚀", "🎯", "📈"),
            feelingMatch = listOf("💪", "🔥", "😎"),
            aestheticMatch = listOf("⚡", "✨", "🌟"),
            mood = EmojiMood.MOTIVATION
        )
    )

    private val moodTriplets: Map<EmojiMood, Triple<List<String>, List<String>, List<String>>> = mapOf(
        EmojiMood.HAPPINESS to Triple(listOf("😊", "😄", "☀️"), listOf("🥰", "💛", "😁"), listOf("✨", "🌸", "🦋")),
        EmojiMood.SADNESS to Triple(listOf("😢", "😔", "💧"), listOf("🥺", "💔", "😭"), listOf("🥀", "🌧️", "🖤")),
        EmojiMood.LOVE to Triple(listOf("❤️", "💌", "😘"), listOf("🥰", "🥹", "💕"), listOf("🌹", "🤍", "✨")),
        EmojiMood.ANGER to Triple(listOf("😠", "😡", "💢"), listOf("😤", "😒", "🙄"), listOf("🖤", "⚡", "🌪️")),
        EmojiMood.HUMOR to Triple(listOf("😂", "🤣", "🎭"), listOf("😆", "😜", "💀"), listOf("✨", "🎉", "🤪")),
        EmojiMood.SARCASM to Triple(listOf("🙄", "🙃", "🎭"), listOf("😏", "😒", "😑"), listOf("☕", "💅", "🖤")),
        EmojiMood.EXCITEMENT to Triple(listOf("🎉", "🔥", "🚀"), listOf("🤩", "😄", "🙌"), listOf("✨", "⚡", "🌟")),
        EmojiMood.DISAPPOINTMENT to Triple(listOf("😞", "😕", "💨"), listOf("😩", "😔", "🫠"), listOf("🌧️", "🌫️", "🖤")),
        EmojiMood.SURPRISE to Triple(listOf("😲", "😱", "❗"), listOf("🤯", "😳", "😮"), listOf("⚡", "💫", "✨")),
        EmojiMood.FEAR to Triple(listOf("😨", "😰", "⚠️"), listOf("🥺", "😬", "🫣"), listOf("🌫️", "🌑", "🖤")),
        EmojiMood.GRATITUDE to Triple(listOf("🙏", "💐", "🤝"), listOf("🥹", "😊", "❤️"), listOf("🤍", "✨", "🕊️")),
        EmojiMood.MOTIVATION to Triple(listOf("💪", "🚀", "🎯"), listOf("🔥", "😎", "🙌"), listOf("⚡", "🌟", "✨")),
        EmojiMood.LONELINESS to Triple(listOf("🫂", "🌙", "💭"), listOf("🥺", "😔", "😭"), listOf("🤍", "🦋", "🌌")),
        EmojiMood.FRIENDSHIP to Triple(listOf("🤝", "🫂", "🎈"), listOf("😊", "🥰", "🙌"), listOf("💛", "✨", "🌿")),
        EmojiMood.CELEBRATION to Triple(listOf("🎉", "🎂", "🏆"), listOf("🥳", "🤩", "👏"), listOf("✨", "🥂", "🎀")),
        EmojiMood.RELAXATION to Triple(listOf("☕", "🍵", "🌿"), listOf("😌", "😴", "😊"), listOf("☁️", "🫧", "✨")),
        EmojiMood.CONFUSION to Triple(listOf("🤔", "❓", "🤷"), listOf("😕", "🧐", "😬"), listOf("🌀", "💭", "✨"))
    )

    private val styleAestheticPalette: Map<EmojiStylePreference, List<String>> = mapOf(
        EmojiStylePreference.CUTE to listOf("🎀", "🌷", "🍓", "💕", "🐥", "🫧"),
        EmojiStylePreference.AESTHETIC to listOf("🦋", "🤍", "🌙", "🌷", "✨", "☁️"),
        EmojiStylePreference.ROMANTIC to listOf("🌹", "🤍", "💌", "🕊️", "✨", "🌙"),
        EmojiStylePreference.FUNNY to listOf("💀", "🙃", "🤡", "🎭", "💅", "⚡"),
        EmojiStylePreference.DRAMATIC to listOf("🖤", "🥀", "⚡", "🌪️", "🔥", "🌑"),
        EmojiStylePreference.MINIMAL to listOf("🤍", "🖤", "✨", "🌿", "☁️", "·"),
        EmojiStylePreference.FORMAL to listOf("✨", "🌿", "🤝", "✓", "🌟", "📌"),
        EmojiStylePreference.AUTO to listOf("✨", "🦋", "🤍", "🌷", "🌙", "🌿")
    )

    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<String, ThreeTypeEmojiSuggestions>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ThreeTypeEmojiSuggestions>?): Boolean =
            size > 160
    }

    /**
     * Parses sentence context once so callers can reuse it across Suggestion, Mood, and Combo engines.
     */
    fun parseContext(
        sentenceBeforeCursor: String,
        currentWord: String = "",
        isBanglaContext: Boolean = false
    ): ParsedEmojiContext {
        val raw = buildString {
            append(sentenceBeforeCursor.trim())
            if (currentWord.isNotBlank() && !sentenceBeforeCursor.trimEnd().endsWith(currentWord)) {
                append(' ')
                append(currentWord.trim())
            }
        }.trim().lowercase()

        if (raw.isEmpty()) {
            return ParsedEmojiContext(
                normalized = "",
                tokens = emptyList(),
                isBangla = isBanglaContext,
                isQuestion = false,
                isExclamation = false,
                hasNegation = false,
                detectedMood = null
            )
        }

        val tokens = raw.split(Regex("""[\s,.!?;:"'()\[\]{}]+""")).filter { it.isNotBlank() }
        val hasNeg = tokens.any { it in englishNegations || it in banglaNegations }
        val mood = EmojiSenseEngine.detectMood(raw)
        val hasBanglaChars = isBanglaContext || raw.any { it in '\u0980'..'\u09FF' }

        return ParsedEmojiContext(
            normalized = raw,
            tokens = tokens,
            isBangla = hasBanglaChars,
            isQuestion = raw.contains('?'),
            isExclamation = raw.contains('!'),
            hasNegation = hasNeg,
            detectedMood = mood
        )
    }

    fun analyze(
        sentenceBeforeCursor: String,
        currentWord: String = "",
        settings: KeyboardSettings = KeyboardSettings(),
        isBanglaContext: Boolean = false
    ): ThreeTypeEmojiSuggestions {
        val parsed = parseContext(sentenceBeforeCursor, currentWord, isBanglaContext)
        return analyzeParsed(parsed, settings)
    }

    fun analyzeParsed(
        parsed: ParsedEmojiContext,
        settings: KeyboardSettings = KeyboardSettings()
    ): ThreeTypeEmojiSuggestions {
        if (parsed.normalized.isEmpty()) {
            val base = if (parsed.isBangla) {
                ThreeTypeEmojiSuggestions(
                    textMatch = listOf("😊", "🙏", "👍"),
                    feelingMatch = listOf("🙂", "🥰", "😌"),
                    aestheticMatch = listOf("✨", "🌸", "🤍"),
                    detectedMood = null,
                    contextKey = "neutral_bn"
                )
            } else ThreeTypeEmojiSuggestions.DEFAULT
            return base
        }

        val profile = PersonalEmojiEngine.buildProfile(settings)
        val cacheKey = "${if (parsed.isBangla) 'b' else 'e'}|${profile.resolvedStyle.name}|${profile.totalSelections / 3}|${parsed.normalized}"
        synchronized(cacheLock) {
            cache[cacheKey]?.let { return it }
        }

        val rawResult = computeThreeGroups(parsed, profile)
        synchronized(cacheLock) {
            cache[cacheKey] = rawResult
        }
        return rawResult
    }

    private fun computeThreeGroups(
        parsed: ParsedEmojiContext,
        profile: PersonalEmojiProfile
    ): ThreeTypeEmojiSuggestions {
        val lower = parsed.normalized
        var matchedKey = parsed.detectedMood?.name?.lowercase() ?: "general"
        var detectedMood = parsed.detectedMood

        // 1. Direct multi-word phrase rule (highest accuracy)
        val phraseHit = highPrecisionRules.firstOrNull { rule ->
            rule.phrases.any { lower.contains(it) }
        }

        val rawTextCandidates: List<String>
        val rawFeelingCandidates: List<String>
        val rawAestheticCandidates: List<String>

        if (phraseHit != null) {
            matchedKey = phraseHit.contextKey
            detectedMood = phraseHit.mood
            rawTextCandidates = phraseHit.textMatch
            rawFeelingCandidates = phraseHit.feelingMatch
            rawAestheticCandidates = phraseHit.aestheticMatch +
                styleAestheticPalette[profile.resolvedStyle].orEmpty()
        } else {
            // 2. Independent pipeline fallback:
            //    LEFT = literal semantic match from tokens & catalog
            //    MIDDLE = inferred emotional mood / negation / tone
            //    RIGHT = aesthetic palette tuned to mood & personal style
            val directMatches = LinkedHashSet<String>(6)
            for (token in parsed.tokens.asReversed()) {
                EmojiCatalog.suggestForWord(token)?.let { directMatches.add(it) }
                if (directMatches.size >= 4) break
            }
            if (directMatches.size < 3 && parsed.tokens.isNotEmpty()) {
                val hits = EmojiCatalog.search(parsed.tokens.last())
                    .filter { it.entryType == EmojiEntryType.STANDARD_EMOJI || it.entryType == EmojiEntryType.EMOJI_SEQUENCE }
                    .take(5)
                hits.forEach { directMatches.add(it.emoji) }
            }

            val moodSet = detectedMood?.let { moodTriplets[it] }
            rawTextCandidates = buildList {
                addAll(directMatches)
                moodSet?.first?.let { addAll(it) }
                if (parsed.isQuestion) add("❓")
                if (parsed.isExclamation) add("❗")
                addAll(listOf("😊", "👍", "💬"))
            }
            rawFeelingCandidates = buildList {
                moodSet?.second?.let { addAll(it) }
                if (parsed.hasNegation && detectedMood == null) {
                    addAll(listOf("😔", "😕", "🥺"))
                } else if (parsed.isQuestion) {
                    addAll(listOf("🤔", "🧐", "😕"))
                } else if (parsed.isExclamation) {
                    addAll(listOf("🤩", "😄", "🔥"))
                }
                addAll(EmojiSenseEngine.suggest(lower, "", parsed.isBangla))
                addAll(listOf("🙂", "😌", "🥰"))
            }
            rawAestheticCandidates = buildList {
                moodSet?.third?.let { addAll(it) }
                addAll(styleAestheticPalette[profile.resolvedStyle].orEmpty())
                addAll(listOf("🦋", "🤍", "✨", "🌙", "🌷", "🌿"))
            }
        }

        // Cross-group duplicate prevention & diversity enforcement
        val usedAcrossGroups = LinkedHashSet<String>(12)
        val textFinal = PersonalEmojiEngine.rankAndFilter(
            baseCandidates = rawTextCandidates,
            contextKey = "text_$matchedKey",
            profile = profile,
            excluded = usedAcrossGroups,
            limit = 3
        )
        usedAcrossGroups.addAll(textFinal)

        val feelingFinal = PersonalEmojiEngine.rankAndFilter(
            baseCandidates = rawFeelingCandidates,
            contextKey = "feel_$matchedKey",
            profile = profile,
            excluded = usedAcrossGroups,
            limit = 3
        )
        usedAcrossGroups.addAll(feelingFinal)

        val aestheticFinal = PersonalEmojiEngine.rankAndFilter(
            baseCandidates = rawAestheticCandidates,
            contextKey = "aes_$matchedKey",
            profile = profile,
            excluded = usedAcrossGroups,
            limit = 3
        )

        return ThreeTypeEmojiSuggestions(
            textMatch = textFinal,
            feelingMatch = feelingFinal,
            aestheticMatch = aestheticFinal,
            detectedMood = detectedMood,
            contextKey = matchedKey
        )
    }

    fun clearCache() {
        synchronized(cacheLock) {
            cache.clear()
        }
    }
}
