package com.example.ime

data class EmojiItem(
    val emoji: String,
    val keywords: String,
    val skinTones: List<String> = emptyList()
)

enum class EmojiCategory(val id: String, val title: String, val icon: String) {
    RECENT("recent", "Recent", "🕒"),
    FREQUENT("frequent", "Frequent", "🔥"),
    FAVORITES("favorites", "Favorites", "⭐"),
    // All 9 official Unicode Emoji categories
    SMILEYS("smileys", "Smileys & Emotion", "😀"),
    PEOPLE("people", "People & Body", "👋"),
    NATURE("nature", "Animals & Nature", "🌿"),
    FOOD("food", "Food & Drink", "🍔"),
    TRAVEL("travel", "Travel & Places", "✈️"),
    ACTIVITIES("activities", "Activities", "⚽"),
    OBJECTS("objects", "Objects", "💡"),
    SYMBOLS("symbols", "Symbols", "✨"),
    FLAGS("flags", "Flags", "🏳️");

    companion object {
        val officialCategories: List<EmojiCategory> = listOf(
            SMILEYS, PEOPLE, NATURE, FOOD, TRAVEL, ACTIVITIES, OBJECTS, SYMBOLS, FLAGS
        )
    }
}

object EmojiCatalog {

    val byCategory: Map<EmojiCategory, List<EmojiItem>> = buildMap {
        val seen = HashSet<String>(1400)
        fun register(category: EmojiCategory, items: List<EmojiItem>) {
            val unique = ArrayList<EmojiItem>(items.size)
            for (item in items) {
                if (item.emoji.isNotBlank() && seen.add(item.emoji)) {
                    unique.add(item)
                }
            }
            put(category, unique)
        }
        register(EmojiCategory.SMILEYS, EmojiCoreData.smileys)
        register(EmojiCategory.PEOPLE, EmojiCoreData.people)
        register(EmojiCategory.NATURE, EmojiCoreData.nature)
        register(EmojiCategory.FOOD, EmojiCoreData.food)
        register(EmojiCategory.TRAVEL, EmojiCoreData.travel)
        register(EmojiCategory.ACTIVITIES, EmojiCoreData.activities)
        register(EmojiCategory.OBJECTS, EmojiCoreData.objects)
        register(EmojiCategory.SYMBOLS, EmojiCoreData.symbols)
        register(EmojiCategory.FLAGS, EmojiFlagsData.allFlags)
    }

    private val allFlat: List<EmojiItem> by lazy {
        byCategory.values.flatten()
    }

    private val byEmoji: Map<String, EmojiItem> by lazy {
        allFlat.associateBy { it.emoji }
    }

    private val searchableIndex: List<Pair<EmojiItem, String>> by lazy {
        allFlat.map { item -> item to item.keywords.lowercase() }
    }

    private val keywordEmojiSuggestions = mapOf(
        "happy" to "😊", "smile" to "😊", "joy" to "😂", "love" to "❤️", "heart" to "❤️",
        "laugh" to "😂", "lol" to "😂", "haha" to "😄", "thanks" to "🙏",
        "thank" to "🙏", "ok" to "👍", "yes" to "👍", "good" to "👍", "nice" to "👌",
        "great" to "🎉", "congrats" to "🎉", "party" to "🥳", "birthday" to "🎂",
        "fire" to "🔥", "lit" to "🔥", "cool" to "😎", "coffee" to "☕",
        "tea" to "🍵", "food" to "🍔", "pizza" to "🍕", "burger" to "🍔", "rain" to "🌧️",
        "sun" to "☀️", "moon" to "🌙", "star" to "⭐", "cat" to "🐱", "dog" to "🐶",
        "music" to "🎵", "home" to "🏠", "car" to "🚗", "flight" to "✈️", "travel" to "✈️",
        "idea" to "💡", "sad" to "😢", "cry" to "😭", "angry" to "😠", "tired" to "😴",
        "sorry" to "😔", "hello" to "👋", "hi" to "👋", "bye" to "👋", "bangladesh" to "🇧🇩",
        "i love" to "❤️", "thank you" to "🙏", "good morning" to "☀️", "good night" to "🌙",
        "happy birthday" to "🎂",
        // Bangla keyword suggestions
        "বাংলা" to "🇧🇩", "বাংলাদেশ" to "🇧🇩", "ভালোবাসা" to "❤️", "ধন্যবাদ" to "🙏",
        "শুভ" to "✨", "খুশি" to "😊", "হাসি" to "😂", "চা" to "☕", "কফি" to "☕",
        "বৃষ্টি" to "🌧️", "জন্মদিন" to "🎂", "ভালো" to "👍", "চাঁদ" to "🌙", "সূর্য" to "☀️",
        "ফুল" to "🌸", "গোলাপ" to "🌹", "গান" to "🎵", "বাড়ি" to "🏠", "বিমান" to "✈️",
        "কষ্ট" to "😔", "কান্না" to "😢", "দোয়া" to "🤲", "অভিনন্দন" to "🎉", "বই" to "📚"
    )

    fun allItems(): List<EmojiItem> = allFlat

    fun itemFor(emoji: String): EmojiItem = byEmoji[emoji] ?: EmojiItem(emoji, "")

    /**
     * Multi-token bilingual (English + Bangla) search across keywords, synonyms, and exact emoji.
     * Supports prefix/substring matches ranked with exact token & prefix matches first.
     */
    fun search(query: String): List<EmojiItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }

        val ranked = ArrayList<Pair<EmojiItem, Int>>()
        for ((item, kw) in searchableIndex) {
            if (item.emoji == q) {
                ranked.add(item to 100)
                continue
            }
            val matchesAll = tokens.all { token -> kw.contains(token) }
            if (!matchesAll) continue
            val words = kw.split(' ')
            var score = 10
            for (token in tokens) {
                when {
                    words.any { it == token } -> score += 30
                    words.any { it.startsWith(token) } -> score += 18
                    else -> score += 5
                }
            }
            ranked.add(item to score)
        }
        return ranked.sortedByDescending { it.second }.map { it.first }
    }

    fun suggestForWord(word: String): String? =
        keywordEmojiSuggestions[word.trim().lowercase()]
}
