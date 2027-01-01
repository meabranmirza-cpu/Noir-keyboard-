package com.example.ime

/**
 * 17 core emotional moods recognized locally (offline) across English, Bangla, and Banglish.
 */
enum class EmojiMood(val label: String, val emojis: List<String>, val combo: String) {
    HAPPINESS("Happiness", listOf("😊", "😄", "🥰"), "😊✨"),
    SADNESS("Sadness", listOf("😢", "😔", "🥺"), "😔💔"),
    LOVE("Love", listOf("❤️", "🥰", "😘"), "❤️🥰"),
    ANGER("Anger", listOf("😡", "😤", "😠"), "😤🔥"),
    HUMOR("Humor", listOf("😂", "🤣", "😄"), "😂🤣"),
    SARCASM("Sarcasm", listOf("🙄", "🙃", "😏"), "🙄🙃"),
    EXCITEMENT("Excitement", listOf("🤩", "🔥", "🎉"), "🤩✨"),
    DISAPPOINTMENT("Disappointment", listOf("😞", "😕", "😩"), "😞💨"),
    SURPRISE("Surprise", listOf("😲", "🤯", "😱"), "😲🤯"),
    FEAR("Fear", listOf("😨", "😰", "🥺"), "😨😰"),
    GRATITUDE("Gratitude", listOf("🙏", "❤️", "🥹"), "🙏❤️"),
    MOTIVATION("Motivation", listOf("💪", "🔥", "🚀"), "💪🔥"),
    LONELINESS("Loneliness", listOf("🥺", "😔", "🫂"), "😔🌙"),
    FRIENDSHIP("Friendship", listOf("🤝", "🫂", "😊"), "🤝😊"),
    CELEBRATION("Celebration", listOf("🎉", "🥳", "🎂"), "🎂🎉"),
    RELAXATION("Relaxation", listOf("😌", "☕", "🌿"), "😌☕"),
    CONFUSION("Confusion", listOf("🤔", "😕", "❓"), "🤔❓")
}

/**
 * Offline, negation-aware Emoji Sense & Mood Intelligence engine supporting short words,
 * multi-word phrases, full-sentence negation, sarcasm/exhaustion/relief shifts,
 * emoji combinations, and Bangla/English/Banglish context.
 * Always returns strictly emoji-only strings ranked by emotional and semantic relevance.
 */
object EmojiSenseEngine {

    private data class EmotionRule(
        val keywords: Set<String>,
        val emojis: List<String>,
        val mood: EmojiMood? = null,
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
    private val phraseRules: List<Triple<String, List<String>, EmojiMood?>> = listOf(
        // Sarcasm & ironic shifts
        Triple("yeah right", listOf("🙄", "🙃", "😏"), EmojiMood.SARCASM),
        Triple("oh great", listOf("🙄", "😒", "🙃"), EmojiMood.SARCASM),
        Triple("sure buddy", listOf("🙄", "😏", "🙃"), EmojiMood.SARCASM),
        Triple("sure jan", listOf("🙄", "😏", "🙃"), EmojiMood.SARCASM),
        Triple("totally fine", listOf("🙃", "🫠", "😅"), EmojiMood.SARCASM),
        Triple("just what i needed", listOf("🙄", "😩", "🙃"), EmojiMood.SARCASM),
        Triple("wow thanks", listOf("🙄", "😒", "🙃"), EmojiMood.SARCASM),
        Triple("wah ki darun", listOf("🙄", "😏", "🙃"), EmojiMood.SARCASM),
        Triple("ki ar bolbo", listOf("🙄", "😮‍💨", "🙃"), EmojiMood.SARCASM),

        // Exhaustion & relief
        Triple("i am exhausted", listOf("😩", "🥱", "😴"), EmojiMood.DISAPPOINTMENT),
        Triple("i'm exhausted", listOf("😩", "🥱", "😴"), EmojiMood.DISAPPOINTMENT),
        Triple("so exhausted", listOf("😩", "🥱", "😴"), EmojiMood.DISAPPOINTMENT),
        Triple("finally done", listOf("😮‍💨", "🎉", "😌"), EmojiMood.RELAXATION),
        Triple("all done", listOf("😮‍💨", "🎉", "✅"), EmojiMood.CELEBRATION),
        Triple("at last", listOf("😮‍💨", "🙌", "😌"), EmojiMood.RELAXATION),
        Triple("thank god", listOf("😮‍💨", "🙏", "😌"), EmojiMood.GRATITUDE),
        Triple("that's amazing", listOf("🤩", "✨", "🔥"), EmojiMood.EXCITEMENT),
        Triple("thats amazing", listOf("🤩", "✨", "🔥"), EmojiMood.EXCITEMENT),
        Triple("so amazing", listOf("🤩", "✨", "🥰"), EmojiMood.EXCITEMENT),

        // Negated emotional phrases
        Triple("i am not happy", listOf("😔", "😕", "🥺"), EmojiMood.SADNESS),
        Triple("i'm not happy", listOf("😔", "😕", "🥺"), EmojiMood.SADNESS),
        Triple("not happy", listOf("😔", "😕", "🥺"), EmojiMood.SADNESS),
        Triple("not good", listOf("😕", "😔", "🙁"), EmojiMood.DISAPPOINTMENT),
        Triple("not okay", listOf("🥺", "😔", "💔"), EmojiMood.SADNESS),
        Triple("not ok", listOf("🥺", "😔", "💔"), EmojiMood.SADNESS),
        Triple("not excited", listOf("😕", "😐", "😔"), EmojiMood.DISAPPOINTMENT),
        Triple("not funny", listOf("😐", "🙄", "😒"), EmojiMood.DISAPPOINTMENT),
        Triple("not proud", listOf("😞", "😔", "😕"), EmojiMood.DISAPPOINTMENT),
        Triple("i don't like this", listOf("😕", "🙄", "👎"), EmojiMood.DISAPPOINTMENT),
        Triple("don't like", listOf("😕", "🙄", "👎"), EmojiMood.DISAPPOINTMENT),
        Triple("dont like", listOf("😕", "🙄", "👎"), EmojiMood.DISAPPOINTMENT),
        Triple("i don't like", listOf("😕", "🙄", "👎"), EmojiMood.DISAPPOINTMENT),
        Triple("don't love", listOf("💔", "😔", "🥺"), EmojiMood.SADNESS),
        Triple("no idea", listOf("🤔", "🤷", "❓"), EmojiMood.CONFUSION),
        Triple("what happened", listOf("🤔", "😲", "❓"), EmojiMood.CONFUSION),

        // Loneliness, friendship, motivation, relaxation
        Triple("feel so alone", listOf("🥺", "😔", "🫂"), EmojiMood.LONELINESS),
        Triple("feeling lonely", listOf("🥺", "😔", "🌙"), EmojiMood.LONELINESS),
        Triple("all alone", listOf("😔", "🥺", "🌙"), EmojiMood.LONELINESS),
        Triple("i miss you", listOf("🥺", "❤️", "😔"), EmojiMood.LOVE),
        Triple("miss you", listOf("🥺", "❤️", "😔"), EmojiMood.LOVE),
        Triple("i love you", listOf("❤️", "🥰", "😘"), EmojiMood.LOVE),
        Triple("love you", listOf("❤️", "🥰", "😘"), EmojiMood.LOVE),
        Triple("best friend", listOf("🤝", "❤️", "😊"), EmojiMood.FRIENDSHIP),
        Triple("bestie", listOf("🤝", "🥰", "✨"), EmojiMood.FRIENDSHIP),
        Triple("never give up", listOf("💪", "🔥", "🚀"), EmojiMood.MOTIVATION),
        Triple("you got this", listOf("💪", "✨", "🔥"), EmojiMood.MOTIVATION),
        Triple("keep going", listOf("💪", "🔥", "👏"), EmojiMood.MOTIVATION),
        Triple("take it easy", listOf("😌", "☕", "🌿"), EmojiMood.RELAXATION),
        Triple("chill time", listOf("😌", "☕", "🎧"), EmojiMood.RELAXATION),

        // Classic high-precision English phrases
        Triple("so happy", listOf("🥰", "🎉", "😄"), EmojiMood.HAPPINESS),
        Triple("everything is going to be okay", listOf("🥹", "❤️", "🌈"), EmojiMood.GRATITUDE),
        Triple("be okay", listOf("🥹", "❤️", "🌈"), EmojiMood.GRATITUDE),
        Triple("going to be fine", listOf("🥹", "❤️", "🙏"), EmojiMood.GRATITUDE),
        Triple("happy birthday", listOf("🎂", "🎉", "🥳"), EmojiMood.CELEBRATION),
        Triple("congratulations", listOf("🎉", "🥳", "🏆"), EmojiMood.CELEBRATION),
        Triple("well done", listOf("👏", "🎉", "🔥"), EmojiMood.CELEBRATION),
        Triple("good job", listOf("👏", "🔥", "👍"), EmojiMood.CELEBRATION),
        Triple("thank you", listOf("🙏", "❤️", "😊"), EmojiMood.GRATITUDE),
        Triple("thanks a lot", listOf("🙏", "❤️", "😊"), EmojiMood.GRATITUDE),
        Triple("good morning", listOf("☀️", "😊", "🌅"), EmojiMood.HAPPINESS),
        Triple("good night", listOf("🌙", "😴", "✨"), EmojiMood.RELAXATION),
        Triple("good luck", listOf("🍀", "✨", "💪"), EmojiMood.MOTIVATION),
        Triple("so proud", listOf("🥹", "👏", "🏆"), EmojiMood.CELEBRATION),
        Triple("proud of you", listOf("🥹", "👏", "❤️"), EmojiMood.CELEBRATION),
        Triple("i'm sorry", listOf("😔", "🙏", "💔"), EmojiMood.SADNESS),
        Triple("i am sorry", listOf("😔", "🙏", "💔"), EmojiMood.SADNESS),
        Triple("so tired", listOf("😴", "🥱", "😩"), EmojiMood.DISAPPOINTMENT),
        Triple("take care", listOf("❤️", "🤗", "🙏"), EmojiMood.LOVE),
        Triple("see you soon", listOf("👋", "😊", "✨"), EmojiMood.FRIENDSHIP),
        Triple("i'm scared", listOf("😨", "😰", "🥺"), EmojiMood.FEAR),
        Triple("on my way", listOf("🏃", "🚗", "⚡"), EmojiMood.EXCITEMENT),
        Triple("just kidding", listOf("😂", "😜", "😄"), EmojiMood.HUMOR),
        Triple("haha", listOf("😂", "😄", "🤣"), EmojiMood.HUMOR),

        // Bangla & Banglish phrases
        Triple("আমি তোমাকে ভালোবাসি", listOf("❤️", "🥰", "😘"), EmojiMood.LOVE),
        Triple("তোমাকে ভালোবাসি", listOf("❤️", "🥰", "😘"), EmojiMood.LOVE),
        Triple("ভালো লাগছে না", listOf("😔", "😕", "🥺"), EmojiMood.SADNESS),
        Triple("ভালো না", listOf("😔", "😕", "🙁"), EmojiMood.DISAPPOINTMENT),
        Triple("খুশি না", listOf("😔", "😕", "🥺"), EmojiMood.SADNESS),
        Triple("বুঝলাম না", listOf("🤔", "😕", "❓"), EmojiMood.CONFUSION),
        Triple("অনেক ক্লান্ত", listOf("😩", "🥱", "😴"), EmojiMood.DISAPPOINTMENT),
        Triple("শেষ হলো", listOf("😮‍💨", "🎉", "😌"), EmojiMood.RELAXATION),
        Triple("খুব একা", listOf("🥺", "😔", "🌙"), EmojiMood.LONELINESS),
        Triple("অনেক খুশি", listOf("🥰", "🎉", "😄"), EmojiMood.HAPPINESS),
        Triple("খুব ভালো", listOf("😍", "👍", "✨"), EmojiMood.HAPPINESS),
        Triple("অনেক ধন্যবাদ", listOf("🙏", "❤️", "😊"), EmojiMood.GRATITUDE),
        Triple("শুভ জন্মদিন", listOf("🎂", "🎉", "🥳"), EmojiMood.CELEBRATION),
        Triple("শুভ সকাল", listOf("☀️", "😊", "🌸"), EmojiMood.HAPPINESS),
        Triple("শুভ রাত্রি", listOf("🌙", "😴", "✨"), EmojiMood.RELAXATION),
        Triple("মন খারাপ", listOf("😔", "😢", "🥺"), EmojiMood.SADNESS),
        Triple("অনেক মনে পড়ছে", listOf("🥺", "❤️", "😔"), EmojiMood.LONELINESS),
        Triple("অনেক মনে পড়ছে", listOf("🥺", "❤️", "😔"), EmojiMood.LONELINESS),
        Triple("কষ্ট পাচ্ছি", listOf("😢", "💔", "🥺"), EmojiMood.SADNESS),
        Triple("রাগ লাগছে", listOf("😡", "😤", "😠"), EmojiMood.ANGER),
        Triple("অভিনন্দন", listOf("🎉", "🥳", "🏆"), EmojiMood.CELEBRATION),
        Triple("ঈদ মোবারক", listOf("🌙", "🎉", "✨"), EmojiMood.CELEBRATION),
        Triple("valo lage na", listOf("😔", "😕", "🥺"), EmojiMood.SADNESS),
        Triple("bhalo lage na", listOf("😔", "😕", "🥺"), EmojiMood.SADNESS),
        Triple("bujhlam na", listOf("🤔", "😕", "❓"), EmojiMood.CONFUSION),
        Triple("khub eka", listOf("🥺", "😔", "🌙"), EmojiMood.LONELINESS),
        Triple("mon kharap", listOf("😔", "😢", "🥺"), EmojiMood.SADNESS),
        Triple("onek khushi", listOf("🥰", "🎉", "😄"), EmojiMood.HAPPINESS),
        Triple("onek dhonnobad", listOf("🙏", "❤️", "😊"), EmojiMood.GRATITUDE),
        Triple("bhalobashi", listOf("❤️", "🥰", "😘"), EmojiMood.LOVE),
        Triple("valobashi", listOf("❤️", "🥰", "😘"), EmojiMood.LOVE),
        Triple("shuvo jonmodin", listOf("🎂", "🎉", "🥳"), EmojiMood.CELEBRATION),
        Triple("eid mubarak", listOf("🌙", "🎉", "✨"), EmojiMood.CELEBRATION),
        Triple("khub sundor", listOf("😍", "✨", "🌸"), EmojiMood.HAPPINESS)
    )

    private val emotionRules: List<EmotionRule> = listOf(
        EmotionRule(
            keywords = setOf(
                "happy", "glad", "joy", "cheerful", "delighted", "smile", "smiling",
                "খুশি", "আনন্দ", "হাসি", "khushi", "kushi", "moja"
            ),
            emojis = listOf("😊", "😄", "🥰"),
            mood = EmojiMood.HAPPINESS,
            weight = 14,
            negateTo = listOf("😔", "😕", "🥺")
        ),
        EmotionRule(
            keywords = setOf(
                "excited", "thrilled", "awesome", "amazing", "wonderful", "fantastic",
                "lit", "hyped", "epic", "দারুণ", "অসাধারণ", "দারুন", "darun", "oshadharon"
            ),
            emojis = listOf("🤩", "🔥", "✨"),
            mood = EmojiMood.EXCITEMENT,
            weight = 15,
            negateTo = listOf("😕", "😞", "😐")
        ),
        EmotionRule(
            keywords = setOf(
                "congrats", "congratulations", "party", "celebrate", "won", "win",
                "winner", "victory", "success", "achievement", "birthday", "gift",
                "অভিনন্দন", "উৎসব", "জয়", "জয়", "সাফল্য", "জন্মদিন", "ঈদ", "eid", "jonmodin"
            ),
            emojis = listOf("🎉", "🥳", "🏆"),
            mood = EmojiMood.CELEBRATION,
            weight = 15,
            negateTo = listOf("😔", "😕", "🙏")
        ),
        EmotionRule(
            keywords = setOf(
                "love", "lovely", "adore", "heart", "romantic", "sweetheart", "darling",
                "kiss", "hug", "cute", "dear", "beautiful", "gorgeous", "pretty",
                "ভালোবাসা", "ভালোবাসি", "ভালবাসা", "সুন্দর", "প্রিয়", "প্রিয়", "আদর", "sundor", "bhalobasha"
            ),
            emojis = listOf("❤️", "🥰", "😍"),
            mood = EmojiMood.LOVE,
            weight = 15,
            negateTo = listOf("💔", "😔", "😕")
        ),
        EmotionRule(
            keywords = setOf(
                "sad", "unhappy", "cry", "crying", "tears", "depressed",
                "hurt", "broken", "heartbroken", "miss", "missing",
                "দুঃখ", "কষ্ট", "কান্না", "মনখারাপ", "kosto", "dukho", "kanna"
            ),
            emojis = listOf("😢", "🥺", "💔"),
            mood = EmojiMood.SADNESS,
            weight = 14,
            negateTo = listOf("😌", "😊", "✨")
        ),
        EmotionRule(
            keywords = setOf(
                "lonely", "alone", "isolated", "empty", "একা", "নিঃসঙ্গ", "eka"
            ),
            emojis = listOf("🥺", "😔", "🌙"),
            mood = EmojiMood.LONELINESS,
            weight = 14,
            negateTo = listOf("🤝", "🥰", "😊")
        ),
        EmotionRule(
            keywords = setOf(
                "disappointed", "letdown", "exhausted", "drained", "failed", "fail",
                "ব্যর্থ", "হতাশ", "ক্লান্ত", "klanto", "hotash"
            ),
            emojis = listOf("😞", "😩", "😕"),
            mood = EmojiMood.DISAPPOINTMENT,
            weight = 14,
            negateTo = listOf("😮‍💨", "😌", "🎉")
        ),
        EmotionRule(
            keywords = setOf(
                "angry", "mad", "furious", "hate", "annoyed", "annoying", "frustrated",
                "rage", "worst", "terrible", "horrible", "ugh",
                "রাগ", "বিরক্ত", "খারাপ", "বাজে", "baje", "kharap", "rag"
            ),
            emojis = listOf("😡", "😤", "🤬"),
            mood = EmojiMood.ANGER,
            weight = 14,
            negateTo = listOf("😌", "😊", "👍")
        ),
        EmotionRule(
            keywords = setOf(
                "lol", "lmao", "rofl", "haha", "hehe", "funny", "hilarious", "joke",
                "joking", "comedy", "laugh", "laughing", "মজা", "হাস্যকর", "কৌতুক"
            ),
            emojis = listOf("😂", "🤣", "😄"),
            mood = EmojiMood.HUMOR,
            weight = 13,
            negateTo = listOf("😐", "🙄", "😒")
        ),
        EmotionRule(
            keywords = setOf("sarcasm", "sarcastic", "whatever", "eyeroll", "ironic", "ব্যঙ্গ"),
            emojis = listOf("🙄", "🙃", "😏"),
            mood = EmojiMood.SARCASM,
            weight = 14
        ),
        EmotionRule(
            keywords = setOf(
                "thank", "thanks", "grateful", "appreciate", "blessed", "kind", "welcome",
                "ধন্যবাদ", "কৃতজ্ঞ", "শুভকামনা", "dhonnobad"
            ),
            emojis = listOf("🙏", "❤️", "😊"),
            mood = EmojiMood.GRATITUDE,
            weight = 14
        ),
        EmotionRule(
            keywords = setOf(
                "tired", "sleepy", "sleep", "nap", "bed", "night", "rest",
                "relax", "relaxed", "chill", "calm", "peaceful", "ঘুম", "রাত", "বিশ্রাম", "শান্তি", "ghum"
            ),
            emojis = listOf("😌", "😴", "☕"),
            mood = EmojiMood.RELAXATION,
            weight = 12
        ),
        EmotionRule(
            keywords = setOf(
                "scared", "afraid", "fear", "nervous", "worried", "anxious", "stress",
                "panic", "ভয়", "ভয়", "চিন্তা", "টেনশন", "tension", "bhoy"
            ),
            emojis = listOf("😰", "😨", "🥺"),
            mood = EmojiMood.FEAR,
            weight = 13,
            negateTo = listOf("😌", "💪", "✨")
        ),
        EmotionRule(
            keywords = setOf(
                "wow", "omg", "shocked", "surprise", "surprised", "unbelievable", "crazy",
                "insane", "seriously", "ওহ", "বাপরে", "অবাক", "সত্যি"
            ),
            emojis = listOf("😲", "🤯", "😱"),
            mood = EmojiMood.SURPRISE,
            weight = 12
        ),
        EmotionRule(
            keywords = setOf(
                "strong", "power", "goal", "focus", "grind", "hustle", "brave", "believe",
                "motivated", "motivation", "inspire", "fire", "সাহস", "লক্ষ্য", "এগিয়ে", "পারব"
            ),
            emojis = listOf("💪", "🔥", "🚀"),
            mood = EmojiMood.MOTIVATION,
            weight = 13
        ),
        EmotionRule(
            keywords = setOf(
                "confused", "weird", "strange", "why", "how", "wonder", "question", "hmm",
                "বুঝছি", "কেন", "কিভাবে", "keno", "kivabe"
            ),
            emojis = listOf("🤔", "😕", "❓"),
            mood = EmojiMood.CONFUSION,
            weight = 9
        ),
        EmotionRule(
            keywords = setOf(
                "friend", "friends", "bro", "brother", "sister", "buddy", "team", "gang",
                "বন্ধু", "ভাই", "আপু", "bondhu", "bhai", "vai", "apu"
            ),
            emojis = listOf("🤝", "😊", "🙌"),
            mood = EmojiMood.FRIENDSHIP,
            weight = 11
        ),
        EmotionRule(
            keywords = setOf(
                "hello", "hi", "hey", "greetings", "bye", "goodbye", "morning",
                "সালাম", "হ্যালো", "বিদায়", "বিদায়", "salam", "assalamu"
            ),
            emojis = listOf("👋", "😊", "✨"),
            weight = 10
        ),
        EmotionRule(keywords = setOf("coffee", "espresso", "latte", "কফি"), emojis = listOf("☕", "😌", "✨"), weight = 12),
        EmotionRule(keywords = setOf("tea", "chai", "চা", "cha"), emojis = listOf("🍵", "☕", "😌"), weight = 12),
        EmotionRule(keywords = setOf("food", "eat", "hungry", "dinner", "lunch", "pizza", "burger", "খাবার", "ক্ষুধা", "ভাত"), emojis = listOf("😋", "🍔", "🍕"), weight = 12),
        EmotionRule(keywords = setOf("rain", "raining", "storm", "বৃষ্টি", "বর্ষা", "brishti", "bristi"), emojis = listOf("🌧️", "☔", "🌈"), weight = 12),
        EmotionRule(keywords = setOf("sun", "sunny", "hot", "summer", "রোদ", "গরম"), emojis = listOf("☀️", "😎", "🔥"), weight = 11),
        EmotionRule(keywords = setOf("music", "song", "sing", "গান", "সঙ্গীত"), emojis = listOf("🎵", "🎧", "✨"), weight = 11),
        EmotionRule(keywords = setOf("travel", "flight", "trip", "vacation", "ভ্রমণ", "ঘুরতে"), emojis = listOf("✈️", "🌍", "📸"), weight = 11),
        EmotionRule(keywords = setOf("home", "house", "বাসা", "বাড়ি", "বাড়ি", "basa"), emojis = listOf("🏠", "🛋️", "😌"), weight = 10),
        EmotionRule(keywords = setOf("work", "office", "meeting", "deadline", "কাজ", "অফিস"), emojis = listOf("💻", "📊", "☕"), weight = 10),
        EmotionRule(keywords = setOf("phone", "call", "text", "app", "keyboard", "code", "ফোন", "কল"), emojis = listOf("📱", "⌨️", "✨"), weight = 9),
        EmotionRule(keywords = setOf("cat", "kitten", "বিড়াল", "বিড়াল"), emojis = listOf("🐱", "🐾", "🥰"), weight = 11),
        EmotionRule(keywords = setOf("dog", "puppy", "কুকুর"), emojis = listOf("🐶", "🐾", "❤️"), weight = 11),
        EmotionRule(keywords = setOf("flower", "rose", "ফুল", "গোলাপ"), emojis = listOf("🌸", "🌹", "✨"), weight = 11),
        EmotionRule(keywords = setOf("bangladesh", "dhaka", "বাংলাদেশ", "ঢাকা"), emojis = listOf("🇧🇩", "❤️", "✨"), weight = 12),
        EmotionRule(keywords = setOf("good", "nice", "fine", "okay", "ok", "cool", "ভালো", "ঠিক", "valo", "bhalo", "thik"), emojis = listOf("👍", "😊", "✨"), weight = 7, negateTo = listOf("😕", "😔", "👎"))
    )

    val defaultCombinations: List<String> = listOf(
        "❤️🥰", "🎂🎉", "☀️😊", "😂🤣", "🙏❤️", "💪🔥",
        "🥺❤️", "✨🚀", "🌙😴", "☕😌", "🌧️☔", "🤝😊",
        "🎉🥳", "😮‍💨🎉", "🤩✨", "🙄🙃"
    )

    private val contextCombos: List<Pair<String, List<String>>> = listOf(
        "miss you" to listOf("🥺❤️", "😔🌙", "🫂❤️"),
        "happy birthday" to listOf("🎂🎉", "🥳🎈", "🎁✨"),
        "good morning" to listOf("☀️😊", "🌅☕", "🌸✨"),
        "good night" to listOf("🌙😴", "✨💤", "🌌😌"),
        "love you" to listOf("❤️🥰", "😘💕", "💖✨"),
        "thank you" to listOf("🙏❤️", "🥹✨", "😊💐"),
        "finally done" to listOf("😮‍💨🎉", "😌✅", "🙌✨"),
        "exhausted" to listOf("😩🥱", "😴💤", "🫠☕"),
        "congrats" to listOf("🎉🥳", "🏆🔥", "👏✨"),
        "rain" to listOf("🌧️☔", "☕🌧️", "🌈✨"),
        "বৃষ্টি" to listOf("🌧️☔", "☕🌧️", "🌈✨"),
        "জন্মদিন" to listOf("🎂🎉", "🥳🎈", "🎁✨"),
        "ভালোবাসি" to listOf("❤️🥰", "😘💕", "💖✨"),
        "ঈদ" to listOf("🌙🎉", "✨🤲", "🥳❤️"),
        "eid" to listOf("🌙🎉", "✨🤲", "🥳❤️")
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
        val raw = normalizeContext(sentenceBeforeCursor, currentWord)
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

    /**
     * Detects the dominant emotional mood (among all 17 supported moods) from a sentence.
     */
    fun detectMood(sentence: String): EmojiMood? {
        val lower = sentence.trim().lowercase()
        if (lower.isEmpty()) return null

        for ((phrase, _, mood) in phraseRules) {
            if (mood != null && lower.contains(phrase)) {
                return mood
            }
        }

        val tokens = lower.split(Regex("""[\s,.!?;:"'()\[\]{}]+""")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null

        val moodScores = LinkedHashMap<EmojiMood, Int>()
        for (i in tokens.indices) {
            val token = tokens[i]
            val prev1 = tokens.getOrNull(i - 1)
            val prev2 = tokens.getOrNull(i - 2)
            val next1 = tokens.getOrNull(i + 1)
            val isNegated = (prev1 != null && (prev1 in englishNegations || prev1 in banglaNegations)) ||
                (prev2 != null && (prev2 in englishNegations || prev2 in banglaNegations)) ||
                (next1 != null && next1 in banglaNegations)

            val recency = ((i + 1).toFloat() / tokens.size.toFloat() * 4f).toInt()
            for (rule in emotionRules) {
                val baseMood = rule.mood ?: continue
                if (token in rule.keywords) {
                    val resolved = if (isNegated) negateMood(baseMood) else baseMood
                    moodScores[resolved] = (moodScores[resolved] ?: 0) + rule.weight + recency
                }
            }
        }
        return moodScores.entries.maxByOrNull { it.value }?.key
    }

    /**
     * Returns meaningful 2–3 emoji combinations matching current sentence mood + learned combos.
     */
    fun suggestCombinations(
        sentenceBeforeCursor: String,
        currentWord: String = "",
        learnedCombos: List<String> = emptyList(),
        isBanglaContext: Boolean = false
    ): List<String> {
        val raw = normalizeContext(sentenceBeforeCursor, currentWord)
        val out = LinkedHashSet<String>(12)
        if (raw.isNotEmpty()) {
            for ((phrase, combos) in contextCombos) {
                if (raw.contains(phrase)) {
                    out.addAll(combos)
                }
            }
            detectMood(raw)?.let { mood ->
                out.add(mood.combo)
            }
        }
        for (combo in learnedCombos) {
            if (combo.isNotBlank()) out.add(combo)
        }
        if (isBanglaContext) {
            out.add("🙏❤️")
            out.add("🌙✨")
        }
        out.addAll(defaultCombinations)
        return out.take(10)
    }

    private fun negateMood(mood: EmojiMood): EmojiMood = when (mood) {
        EmojiMood.HAPPINESS -> EmojiMood.SADNESS
        EmojiMood.EXCITEMENT -> EmojiMood.DISAPPOINTMENT
        EmojiMood.LOVE -> EmojiMood.SADNESS
        EmojiMood.SADNESS -> EmojiMood.RELAXATION
        EmojiMood.LONELINESS -> EmojiMood.FRIENDSHIP
        EmojiMood.ANGER -> EmojiMood.RELAXATION
        EmojiMood.FEAR -> EmojiMood.RELAXATION
        EmojiMood.HUMOR -> EmojiMood.DISAPPOINTMENT
        else -> mood
    }

    private fun normalizeContext(sentenceBeforeCursor: String, currentWord: String): String {
        return buildString {
            append(sentenceBeforeCursor.trim())
            if (currentWord.isNotBlank() && !sentenceBeforeCursor.trimEnd().endsWith(currentWord)) {
                append(' ')
                append(currentWord.trim())
            }
        }.trim().lowercase()
    }

    private fun computeSuggestions(lowerText: String, isBanglaContext: Boolean): List<String> {
        // 1. Check highest-priority exact multi-word phrases
        for ((phrase, emojis, _) in phraseRules) {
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
