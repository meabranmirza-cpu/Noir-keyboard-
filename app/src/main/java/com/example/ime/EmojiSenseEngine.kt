package com.example.ime

/**
 * Offline, negation-aware Emoji Sense engine supporting short words, multi-word phrases,
 * and full English, Bangla, and Banglish sentences.
 * Always returns strictly emoji-only strings ranked by emotional and semantic relevance.
 */
object EmojiSenseEngine {

    private data class EmotionRule(
        val keywords: List<String>,
        val emojis: List<String>,
        val weight: Int = 10,
        val negateTo: List<String>? = null
    )

    private val englishNegations = setOf(
        "not", "no", "never", "don't", "dont", "didn't", "didnt", "can't", "cant",
        "won't", "wont", "isn't", "isnt", "aren't", "arent", "wasn't", "wasnt",
        "nothing", "neither", "barely", "hardly", "without"
    )

    private val banglaNegations = setOf(
        "না", "নাই", "নেই", "নয়", "নয়", "নি", "পারিনা", "na", "nai", "nei", "noy", "ni"
    )

    // Exact multi-word phrase matches (highest semantic precision, evaluated before single words)
    private val phraseRules: List<Pair<String, List<String>>> = listOf(
        // English emotional phrases
        "i am not happy" to listOf("😔", "😕", "🥺"),
        "i'm not happy" to listOf("😔", "😕", "🥺"),
        "not happy" to listOf("😔", "😕", "🥺"),
        "not good" to listOf("😕", "😔", "🙁"),
        "not okay" to listOf("🥺", "😔", "💔"),
        "not ok" to listOf("🥺", "😔", "💔"),
        "i don't like this" to listOf("😕", "🙄", "👎"),
        "don't like" to listOf("😕", "🙄", "👎"),
        "dont like" to listOf("😕", "🙄", "👎"),
        "i don't like" to listOf("😕", "🙄", "👎"),
        "don't love" to listOf("💔", "😔", "🥺"),
        "i miss you" to listOf("🥺", "❤️", "😔"),
        "miss you" to listOf("🥺", "❤️", "😔"),
        "i love you" to listOf("❤️", "🥰", "😘"),
        "love you" to listOf("❤️", "🥰", "😘"),
        "so happy" to listOf("🥰", "🎉", "😄"),
        "everything is going to be okay" to listOf("🥹", "❤️", "🌈"),
        "be okay" to listOf("🥹", "❤️", "🌈"),
        "going to be fine" to listOf("🥹", "❤️", "🙏"),
        "happy birthday" to listOf("🎂", "🎉", "🥳"),
        "congratulations" to listOf("🎉", "🥳", "🏆"),
        "well done" to listOf("👏", "🎉", "🔥"),
        "good job" to listOf("👏", "🔥", "👍"),
        "thank you" to listOf("🙏", "❤️", "😊"),
        "thanks a lot" to listOf("🙏", "❤️", "😊"),
        "good morning" to listOf("☀️", "😊", "🌅"),
        "good night" to listOf("🌙", "😴", "✨"),
        "good luck" to listOf("🍀", "✨", "💪"),
        "so proud" to listOf("🥹", "👏", "🏆"),
        "proud of you" to listOf("🥹", "👏", "❤️"),
        "i'm sorry" to listOf("😔", "🙏", "💔"),
        "i am sorry" to listOf("😔", "🙏", "💔"),
        "so tired" to listOf("😴", "🥱", "😩"),
        "take care" to listOf("❤️", "🤗", "🙏"),
        "see you soon" to listOf("👋", "😊", "✨"),
        "i'm scared" to listOf("😨", "😰", "🥺"),
        "on my way" to listOf("🏃", "🚗", "⚡"),
        "just kidding" to listOf("😂", "😜", "😄"),
        "haha" to listOf("😂", "😄", "🤣"),
        // Bangla & Banglish phrases
        "আমি তোমাকে ভালোবাসি" to listOf("❤️", "🥰", "😘"),
        "তোমাকে ভালোবাসি" to listOf("❤️", "🥰", "😘"),
        "ভালো লাগছে না" to listOf("😔", "😕", "🥺"),
        "ভালো না" to listOf("😔", "😕", "🙁"),
        "খুশি না" to listOf("😔", "😕", "🥺"),
        "অনেক খুশি" to listOf("🥰", "🎉", "😄"),
        "খুব ভালো" to listOf("😍", "👍", "✨"),
        "অনেক ধন্যবাদ" to listOf("🙏", "❤️", "😊"),
        "শুভ জন্মদিন" to listOf("🎂", "🎉", "🥳"),
        "শুভ সকাল" to listOf("☀️", "😊", "🌸"),
        "শুভ রাত্রি" to listOf("🌙", "😴", "✨"),
        "মন খারাপ" to listOf("😔", "😢", "🥺"),
        "অনেক মনে পড়ছে" to listOf("🥺", "❤️", "😔"),
        "অনেক মনে পড়ছে" to listOf("🥺", "❤️", "😔"),
        "কষ্ট পাচ্ছি" to listOf("😢", "💔", "🥺"),
        "রাগ লাগছে" to listOf("😡", "😤", "😠"),
        "অভিনন্দন" to listOf("🎉", "🥳", "🏆"),
        "valo lage na" to listOf("😔", "😕", "🥺"),
        "bhalo lage na" to listOf("😔", "😕", "🥺"),
        "mon kharap" to listOf("😔", "😢", "🥺"),
        "onek khushi" to listOf("🥰", "🎉", "😄"),
        "onek dhonnobad" to listOf("🙏", "❤️", "😊"),
        "bhalobashi" to listOf("❤️", "🥰", "😘"),
        "valobashi" to listOf("❤️", "🥰", "😘"),
        "shuvo jonmodin" to listOf("🎂", "🎉", "🥳"),
        "khub sundor" to listOf("😍", "✨", "🌸")
    )

    private val emotionRules: List<EmotionRule> = listOf(
        // Happiness & Excitement
        EmotionRule(
            keywords = listOf(
                "happy", "glad", "joy", "cheerful", "excited", "thrilled", "awesome",
                "amazing", "wonderful", "fantastic", "delighted", "smile", "smiling",
                "খুশি", "আনন্দ", "দারুণ", "অসাধারণ", "হাসি", "khushi", "darun", "moja"
            ),
            emojis = listOf("😊", "😄", "🥰"),
            weight = 14,
            negateTo = listOf("😔", "😕", "🥺")
        ),
        // Celebration & Success
        EmotionRule(
            keywords = listOf(
                "congrats", "congratulations", "party", "celebrate", "won", "win",
                "winner", "victory", "success", "achievement", "birthday", "gift",
                "অভিনন্দন", "উৎসব", "জয়", "জয়", "সাফল্য", "জন্মদিন", "ঈদ", "eid"
            ),
            emojis = listOf("🎉", "🥳", "🏆"),
            weight = 15,
            negateTo = listOf("😔", "😕", "🙏")
        ),
        // Love & Affection
        EmotionRule(
            keywords = listOf(
                "love", "lovely", "adore", "heart", "romantic", "sweetheart", "darling",
                "kiss", "hug", "cute", "dear", "beautiful", "gorgeous", "pretty",
                "ভালোবাসা", "ভালোবাসি", "ভালবাসা", "সুন্দর", "প্রিয়", "প্রিয়", "আদর", "sundor"
            ),
            emojis = listOf("❤️", "🥰", "😍"),
            weight = 15,
            negateTo = listOf("💔", "😔", "😕")
        ),
        // Sadness & Disappointment
        EmotionRule(
            keywords = listOf(
                "sad", "unhappy", "cry", "crying", "tears", "depressed", "lonely",
                "hurt", "broken", "heartbroken", "disappointed", "miss", "missing",
                "দুঃখ", "কষ্ট", "কান্না", "মনখারাপ", "একা", "kosto", "dukho", "kanna"
            ),
            emojis = listOf("😢", "🥺", "💔"),
            weight = 14,
            negateTo = listOf("😌", "😊", "✨")
        ),
        // Anger & Frustration
        EmotionRule(
            keywords = listOf(
                "angry", "mad", "furious", "hate", "annoyed", "annoying", "frustrated",
                "rage", "worst", "terrible", "horrible", "stupid", "ugh",
                "রাগ", "বিরক্ত", "খারাপ", "বাজে", "baje", "kharap", "rag"
            ),
            emojis = listOf("😡", "😤", "🤬"),
            weight = 14,
            negateTo = listOf("😌", "😊", "👍")
        ),
        // Humor & Sarcasm
        EmotionRule(
            keywords = listOf(
                "lol", "lmao", "rofl", "haha", "hehe", "funny", "hilarious", "joke",
                "joking", "sarcasm", "comedy", "laugh", "laughing", "মজা", "হাস্যকর", "কৌতুক"
            ),
            emojis = listOf("😂", "🤣", "😄"),
            weight = 13
        ),
        // Gratitude & Appreciation
        EmotionRule(
            keywords = listOf(
                "thank", "thanks", "grateful", "appreciate", "blessed", "kind", "welcome",
                "ধন্যবাদ", "কৃতজ্ঞ", "শুভকামনা", "dhonnobad", "thanks"
            ),
            emojis = listOf("🙏", "❤️", "😊"),
            weight = 14
        ),
        // Tiredness & Relaxation
        EmotionRule(
            keywords = listOf(
                "tired", "sleepy", "exhausted", "sleep", "nap", "bed", "night", "rest",
                "relax", "chill", "ঘুম", "ক্লান্ত", "রাত", "বিশ্রাম", "ghum", "klanto"
            ),
            emojis = listOf("😴", "🥱", "😩"),
            weight = 13
        ),
        // Fear & Nervousness
        EmotionRule(
            keywords = listOf(
                "scared", "afraid", "fear", "nervous", "worried", "anxious", "stress",
                "panic", "ভয়", "ভয়", "চিন্তা", "টেনশন", "tension", "bhoy"
            ),
            emojis = listOf("😰", "😨", "🥺"),
            weight = 13,
            negateTo = listOf("😌", "💪", "✨")
        ),
        // Surprise & Shock
        EmotionRule(
            keywords = listOf(
                "wow", "omg", "shocked", "surprise", "surprised", "unbelievable", "really",
                "crazy", "insane", "seriously", "ওহ", "বাপরে", "অবাক", "সত্যি"
            ),
            emojis = listOf("😲", "🤯", "😱"),
            weight = 11
        ),
        // Motivation & Encouragement
        EmotionRule(
            keywords = listOf(
                "strong", "power", "goal", "focus", "grind", "hustle", "brave", "believe",
                "motivated", "inspire", "fire", "lit", "সাহস", "লক্ষ্য", "এগিয়ে", "পারব"
            ),
            emojis = listOf("💪", "🔥", "✨"),
            weight = 12
        ),
        // Confusion & Curiosity
        EmotionRule(
            keywords = listOf(
                "confused", "weird", "strange", "why", "how", "wonder", "question", "hmm",
                "বুঝছি", "অবাক", "কেন", "কিভাবে", "keno", "kivabe"
            ),
            emojis = listOf("🤔", "😕", "❓"),
            weight = 8
        ),
        // Friendship & Social
        EmotionRule(
            keywords = listOf(
                "friend", "friends", "bro", "brother", "sister", "buddy", "team", "gang",
                "বন্ধু", "ভাই", "আপু", "bondhu", "bhai", "vai", "apu"
            ),
            emojis = listOf("🤝", "😊", "🙌"),
            weight = 10
        ),
        // Greetings & Farewells
        EmotionRule(
            keywords = listOf(
                "hello", "hi", "hey", "greetings", "bye", "goodbye", "morning",
                "সালাম", "হ্যালো", "বিদায়", "বিদায়", "salam", "assalamu"
            ),
            emojis = listOf("👋", "😊", "✨"),
            weight = 10
        ),
        // Everyday objects & topics
        EmotionRule(keywords = listOf("coffee", "espresso", "latte", "কফি"), emojis = listOf("☕", "😌", "✨"), weight = 12),
        EmotionRule(keywords = listOf("tea", "chai", "চা", "cha"), emojis = listOf("🍵", "☕", "😌"), weight = 12),
        EmotionRule(keywords = listOf("food", "eat", "hungry", "dinner", "lunch", "pizza", "burger", "খাবার", "ক্ষুধা", "ভাত"), emojis = listOf("😋", "🍔", "🍕"), weight = 12),
        EmotionRule(keywords = listOf("rain", "raining", "storm", "বৃষ্টি", "বর্ষা", "brishti"), emojis = listOf("🌧️", "☔", "🌈"), weight = 12),
        EmotionRule(keywords = listOf("sun", "sunny", "hot", "summer", "রোদ", "গরম"), emojis = listOf("☀️", "😎", "🔥"), weight = 11),
        EmotionRule(keywords = listOf("music", "song", "sing", "গান", "সঙ্গীত"), emojis = listOf("🎵", "🎧", "✨"), weight = 11),
        EmotionRule(keywords = listOf("travel", "flight", "trip", "vacation", "ভ্রমণ", "ঘুরতে"), emojis = listOf("✈️", "🌍", "📸"), weight = 11),
        EmotionRule(keywords = listOf("home", "house", "বাসা", "বাড়ি", "বাড়ি", "basa"), emojis = listOf("🏠", "🛋️", "😌"), weight = 10),
        EmotionRule(keywords = listOf("work", "office", "meeting", "deadline", "কাজ", "অফিস"), emojis = listOf("💻", "📊", "☕"), weight = 10),
        EmotionRule(keywords = listOf("phone", "call", "text", "app", "keyboard", "code", "ফোন", "কল"), emojis = listOf("📱", "⌨️", "✨"), weight = 9),
        EmotionRule(keywords = listOf("cat", "kitten", "বিড়াল", "বিড়াল"), emojis = listOf("🐱", "🐾", "🥰"), weight = 11),
        EmotionRule(keywords = listOf("dog", "puppy", "কুকুর"), emojis = listOf("🐶", "🐾", "❤️"), weight = 11),
        EmotionRule(keywords = listOf("flower", "rose", "ফুল", "গোলাপ"), emojis = listOf("🌸", "🌹", "✨"), weight = 11),
        EmotionRule(keywords = listOf("bangladesh", "dhaka", "বাংলাদেশ", "ঢাকা"), emojis = listOf("🇧🇩", "❤️", "✨"), weight = 12),
        EmotionRule(keywords = listOf("good", "nice", "fine", "okay", "ok", "cool", "ভালো", "ঠিক", "valo", "bhalo", "thik"), emojis = listOf("👍", "😊", "✨"), weight = 7, negateTo = listOf("😕", "😔", "👎"))
    )

    private val defaultNeutralEmojis = listOf("😊", "👍", "✨")
    private val defaultBanglaNeutralEmojis = listOf("😊", "🙏", "✨")

    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<String, List<String>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<String>>?): Boolean = size > 128
    }

    /**
     * Analyzes the full available sentence context + current incomplete/complete word
     * and returns up to 3 strictly emoji-only suggestions.
     */
    fun suggest(
        sentenceBeforeCursor: String,
        currentWord: String,
        isBanglaContext: Boolean
    ): List<String> {
        val raw = buildString {
            append(sentenceBeforeCursor.trim())
            if (currentWord.isNotBlank() && !sentenceBeforeCursor.trimEnd().endsWith(currentWord)) {
                append(' ')
                append(currentWord.trim())
            }
        }.trim().lowercase()

        if (raw.isEmpty()) {
            return if (isBanglaContext) defaultBanglaNeutralEmojis else defaultNeutralEmojis
        }

        val cacheKey = "${if (isBanglaContext) 'b' else 'e'}:$raw"
        synchronized(cacheLock) {
            cache[cacheKey]?.let { return it }
        }

        val result = computeSuggestions(raw, isBanglaContext)
        synchronized(cacheLock) {
            cache[cacheKey] = result
        }
        return result
    }

    private fun computeSuggestions(lowerText: String, isBanglaContext: Boolean): List<String> {
        // 1. Check highest-priority exact multi-word phrases (checks end of sentence first)
        for ((phrase, emojis) in phraseRules) {
            if (lowerText.contains(phrase)) {
                return emojis.take(3)
            }
        }

        val tokens = lowerText.split(Regex("""[\s,.!?;:"'()\[\]{}]+""")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) {
            return if (isBanglaContext) defaultBanglaNeutralEmojis else defaultNeutralEmojis
        }

        // 2. Score tokens across the full sentence with negation window & recency weighting
        val scores = LinkedHashMap<String, Int>(8)
        for (i in tokens.indices) {
            val token = tokens[i]
            val prev1 = tokens.getOrNull(i - 1)
            val prev2 = tokens.getOrNull(i - 2)
            val next1 = tokens.getOrNull(i + 1)

            val negatedBefore = (prev1 != null && (prev1 in englishNegations || prev1 in banglaNegations)) ||
                (prev2 != null && (prev2 in englishNegations || prev2 in banglaNegations))
            val negatedAfterBangla = next1 != null && next1 in banglaNegations
            val isNegated = negatedBefore || negatedAfterBangla

            // More recent words carry higher emotional relevance
            val recencyBonus = ((i + 1).toFloat() / tokens.size.toFloat() * 6f).toInt()

            for (rule in emotionRules) {
                if (token in rule.keywords) {
                    val chosen = if (isNegated && rule.negateTo != null) rule.negateTo else rule.emojis
                    val base = rule.weight + recencyBonus
                    chosen.forEachIndexed { idx, emoji ->
                        val pts = base - idx * 2
                        scores[emoji] = (scores[emoji] ?: 0) + pts
                    }
                }
            }
        }

        if (scores.isNotEmpty()) {
            return scores.entries
                .sortedByDescending { it.value }
                .map { it.key }
                .take(3)
        }

        // 3. Question / exclamation tone fallback
        if (lowerText.contains("?")) {
            return listOf("🤔", "😊", "❓")
        }
        if (lowerText.contains("!")) {
            return listOf("😄", "🔥", "✨")
        }

        // 4. Existing single-word catalog fallback
        val catalogHit = EmojiCatalog.suggestForWord(tokens.last())
        if (catalogHit != null) {
            return listOf(catalogHit, "😊", "✨").distinct().take(3)
        }

        return if (isBanglaContext) defaultBanglaNeutralEmojis else defaultNeutralEmojis
    }
}
