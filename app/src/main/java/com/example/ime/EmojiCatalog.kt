package com.example.ime

data class EmojiItem(
    val emoji: String,
    val keywords: String,
    val skinTones: List<String> = emptyList(),
    val entryType: EmojiEntryType = EmojiEntryType.STANDARD_EMOJI
)

data class EmojiInfo(
    val emoji: String,
    val name: String,
    val meaning: String,
    val keywords: List<String>,
    val relatedEmojis: List<String>,
    val variationCount: Int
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

    val skinToneModifiers: List<String> = listOf(
        "",
        "\uD83C\uDFFB", // Light
        "\uD83C\uDFFC", // Medium-light
        "\uD83C\uDFFD", // Medium
        "\uD83C\uDFFE", // Medium-dark
        "\uD83C\uDFFF"  // Dark
    )

    val byCategory: Map<EmojiCategory, List<EmojiItem>> = buildMap {
        val seen = HashSet<String>(1800)
        fun register(category: EmojiCategory, items: List<EmojiItem>) {
            val unique = ArrayList<EmojiItem>(items.size)
            for (raw in items) {
                val extra = EmojiExpandedLibrary.extraAliasesByEmoji[raw.emoji]
                val enrichedKw = if (extra != null) "${raw.keywords} $extra" else raw.keywords
                val inferredType = when {
                    raw.entryType != EmojiEntryType.STANDARD_EMOJI -> raw.entryType
                    raw.emoji.contains('\u200D') || raw.skinTones.isNotEmpty() || raw.emoji.length > 4 -> EmojiEntryType.EMOJI_SEQUENCE
                    else -> EmojiEntryType.STANDARD_EMOJI
                }
                val item = raw.copy(keywords = enrichedKw, entryType = inferredType)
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

    private val expandedUnique: List<EmojiItem> by lazy {
        val seen = HashSet<String>(300)
        val out = ArrayList<EmojiItem>(240)
        for (item in EmojiExpandedLibrary.allExtras()) {
            if (item.emoji.isNotBlank() && seen.add("${item.entryType.name}:${item.emoji}")) {
                out.add(item)
            }
        }
        out
    }

    private val allFlat: List<EmojiItem> by lazy {
        byCategory.values.flatten()
    }

    private val allSearchable: List<EmojiItem> by lazy {
        allFlat + expandedUnique
    }

    private val byEmoji: Map<String, EmojiItem> by lazy {
        buildMap(allSearchable.size) {
            for (item in allSearchable) {
                putIfAbsent(item.emoji, item)
            }
        }
    }

    private val searchableIndex: List<Pair<EmojiItem, String>> by lazy {
        allSearchable.map { item -> item to item.keywords.lowercase() }
    }

    // Fast inverted exact-token index for instant O(1) lookup on common single-word queries
    private val invertedTokenIndex: Map<String, List<EmojiItem>> by lazy {
        val map = HashMap<String, ArrayList<EmojiItem>>(2048)
        for ((item, kw) in searchableIndex) {
            val seenTokens = HashSet<String>(8)
            for (tok in kw.split(' ')) {
                if (tok.isNotEmpty() && seenTokens.add(tok)) {
                    map.getOrPut(tok) { ArrayList(8) }.add(item)
                }
            }
        }
        map
    }

    private val collectionCache = HashMap<EmojiCollection, List<EmojiItem>>()

    fun itemsForCollection(collection: EmojiCollection): List<EmojiItem> {
        if (collection == EmojiCollection.ALL) return allFlat
        collectionCache[collection]?.let { return it }
        val result = when (collection) {
            EmojiCollection.ALL -> allFlat
            EmojiCollection.KAOMOJI -> expandedUnique.filter { it.entryType == EmojiEntryType.KAOMOJI }
            EmojiCollection.EMOTICONS -> expandedUnique.filter { it.entryType == EmojiEntryType.TEXT_EMOTICON }
            EmojiCollection.DECORATIVE -> expandedUnique.filter { it.entryType == EmojiEntryType.DECORATIVE_SYMBOL }
            EmojiCollection.SKIN_TONES -> allFlat.filter { it.skinTones.isNotEmpty() }
            else -> {
                val targetKw = EmojiExpandedLibrary.collectionKeywords(collection)
                allSearchable.filter { item ->
                    val words = item.keywords.lowercase().split(' ')
                    words.any { it in targetKw }
                }.distinctBy { it.emoji }
            }
        }
        collectionCache[collection] = result
        return result
    }

    /**
     * Exact, honest count breakdown separating unique Unicode emojis from valid tone/ZWJ sequences,
     * kaomoji, text emoticons, decorative symbols, curated combinations, and searchable keyword entries.
     */
    fun libraryStats(): EmojiLibraryStats {
        val uniqueBase = allFlat.count { it.entryType == EmojiEntryType.STANDARD_EMOJI }
        val seqAndTones = allFlat.sumOf { item ->
            val extraTones = if (item.skinTones.isNotEmpty()) (item.skinTones.size - 1).coerceAtLeast(0) else 0
            val isSeq = if (item.entryType == EmojiEntryType.EMOJI_SEQUENCE) 1 else 0
            extraTones + isSeq
        }
        val kaomojiCount = expandedUnique.count { it.entryType == EmojiEntryType.KAOMOJI }
        val emoticonCount = expandedUnique.count { it.entryType == EmojiEntryType.TEXT_EMOTICON }
        val decorativeCount = expandedUnique.count { it.entryType == EmojiEntryType.DECORATIVE_SYMBOL }
        val comboCount = expandedUnique.count { it.entryType == EmojiEntryType.EMOJI_COMBINATION }
        val totalKeywords = searchableIndex.sumOf { (_, kw) -> kw.split(' ').count { it.isNotBlank() } } +
            synonymMap.size + synonymMap.values.sumOf { it.size }
        return EmojiLibraryStats(
            uniqueBaseEmojis = uniqueBase,
            validSequenceAndToneVariants = seqAndTones,
            kaomojiCount = kaomojiCount,
            textEmoticonCount = emoticonCount,
            decorativeSymbolCount = decorativeCount,
            combinationCount = comboCount,
            totalSearchableKeywordEntries = totalKeywords
        )
    }

    fun isValidDisplayableEntry(item: EmojiItem): Boolean {
        if (item.emoji.isBlank()) return false
        var i = 0
        while (i < item.emoji.length) {
            val ch = item.emoji[i]
            if (Character.isHighSurrogate(ch)) {
                if (i + 1 >= item.emoji.length || !Character.isLowSurrogate(item.emoji[i + 1])) return false
                i += 2
            } else if (Character.isLowSurrogate(ch)) {
                return false
            } else {
                i++
            }
        }
        return true
    }

    private val popularSearchTerms: List<String> = listOf(
        "love", "happy", "sad", "laugh", "heart", "party", "fire", "thank",
        "tired", "angry", "cool", "coffee", "tea", "rain", "food", "birthday",
        "star", "cat", "dog", "music", "travel", "bangladesh",
        "ভালোবাসা", "খুশি", "হাসি", "দুঃখ", "কষ্ট", "ধন্যবাদ", "জন্মদিন", "চা", "বৃষ্টি", "বাংলাদেশ"
    )

    // Bilingual synonyms & Banglish search expansion
    private val synonymMap: Map<String, List<String>> = mapOf(
        "love" to listOf("heart", "adore", "kiss", "romance", "affection", "ভালোবাসা"),
        "bhalobasha" to listOf("love", "heart", "ভালোবাসা"),
        "valobasha" to listOf("love", "heart", "ভালোবাসা"),
        "happy" to listOf("smile", "joy", "cheerful", "blush", "খুশি"),
        "kushi" to listOf("happy", "smile", "joy", "খুশি"),
        "khushi" to listOf("happy", "smile", "joy", "খুশি"),
        "hashi" to listOf("laugh", "smile", "joy", "হাসি"),
        "sad" to listOf("cry", "tears", "pensive", "down", "দুঃখ", "কষ্ট"),
        "kosto" to listOf("sad", "hurt", "cry", "কষ্ট"),
        "dukho" to listOf("sad", "down", "দুঃখ"),
        "kanna" to listOf("cry", "tears", "কান্না"),
        "rag" to listOf("angry", "rage", "mad", "রাগ"),
        "angry" to listOf("mad", "rage", "furious", "রাগ"),
        "laugh" to listOf("lol", "haha", "rofl", "joy", "হাসি"),
        "lol" to listOf("laugh", "rofl", "haha"),
        "haha" to listOf("laugh", "lol", "smile"),
        "tired" to listOf("sleep", "exhausted", "yawn", "ঘুম"),
        "ghum" to listOf("sleep", "tired", "zzz", "ঘুম"),
        "cha" to listOf("tea", "coffee", "চা"),
        "tea" to listOf("cha", "chai", "drink", "চা"),
        "coffee" to listOf("cafe", "espresso", "কফি"),
        "bristi" to listOf("rain", "umbrella", "cloud", "বৃষ্টি"),
        "brishti" to listOf("rain", "umbrella", "cloud", "বৃষ্টি"),
        "jonmodin" to listOf("birthday", "cake", "party", "জন্মদিন"),
        "birthday" to listOf("cake", "party", "balloon", "জন্মদিন"),
        "bondhu" to listOf("friend", "handshake", "hug", "বন্ধু"),
        "dhonnobad" to listOf("thank", "pray", "grateful", "ধন্যবাদ"),
        "thanks" to listOf("thank", "pray", "grateful", "ধন্যবাদ"),
        "eid" to listOf("moon", "party", "celebrate", "star"),
        "salam" to listOf("wave", "hello", "pray", "সালাম"),
        "sundor" to listOf("beautiful", "sparkle", "flower", "heart"),
        "ভালোবাসা" to listOf("love", "heart", "adore", "ভালোবাসা"),
        "খুশি" to listOf("happy", "smile", "joy", "খুশি"),
        "দুঃখ" to listOf("sad", "cry", "pensive", "দুঃখ"),
        "কষ্ট" to listOf("sad", "cry", "broken", "কষ্ট"),
        "হাসি" to listOf("laugh", "smile", "joy", "হাসি"),
        "রাগ" to listOf("angry", "mad", "rage", "রাগ"),
        "ধন্যবাদ" to listOf("thank", "pray", "grateful", "ধন্যবাদ")
    )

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

    private val searchCacheLock = Any()
    private val searchCache = object : LinkedHashMap<String, List<EmojiItem>>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<EmojiItem>>?): Boolean = size > 64
    }

    fun allItems(): List<EmojiItem> = allFlat

    fun itemFor(emoji: String): EmojiItem {
        byEmoji[emoji]?.let { return it }
        // Strip Fitzpatrick modifier to map toned emojis back to base metadata
        val stripped = stripSkinToneModifiers(emoji)
        byEmoji[stripped]?.let { return it.copy(emoji = emoji) }
        return EmojiItem(emoji, "")
    }

    fun stripSkinToneModifiers(emoji: String): String {
        var result = emoji
        for (mod in skinToneModifiers) {
            if (mod.isNotEmpty()) {
                result = result.replace(mod, "")
            }
        }
        return result
    }

    /**
     * Applies the user's preferred Fitzpatrick skin tone modifier to supported
     * people/profession/relationship emojis while keeping ZWJ sequences intact.
     */
    fun applyPreferredSkinTone(item: EmojiItem, suffix: String): String {
        if (suffix.isEmpty() || item.skinTones.isEmpty()) return item.emoji
        return item.skinTones.firstOrNull { it.contains(suffix) } ?: item.emoji
    }

    /**
     * Builds human-readable Emoji Info (name, meaning, keywords, related emojis)
     * strictly offline from catalog keywords.
     */
    fun infoFor(item: EmojiItem): EmojiInfo {
        val rawTokens = item.keywords.split(' ').filter { it.isNotBlank() }
        val englishTokens = rawTokens.filter { token -> token.all { it.code < 128 } }
        val nameTokens = if (englishTokens.isNotEmpty()) englishTokens.take(3) else rawTokens.take(2)
        val displayName = nameTokens
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
            .ifBlank { "Emoji" }
        val meaning = if (rawTokens.isNotEmpty()) {
            "Expresses ${rawTokens.take(4).joinToString(", ")}"
        } else {
            "Unicode emoji character"
        }

        val anchor = englishTokens.firstOrNull()?.lowercase()
        val related = if (anchor != null) {
            search(anchor)
                .map { it.emoji }
                .filter { it != item.emoji && stripSkinToneModifiers(it) != stripSkinToneModifiers(item.emoji) }
                .take(6)
        } else emptyList()

        return EmojiInfo(
            emoji = item.emoji,
            name = displayName,
            meaning = meaning,
            keywords = rawTokens.take(6),
            relatedEmojis = related,
            variationCount = item.skinTones.size
        )
    }

    /**
     * Returns autocomplete suggestions combining recent searches and popular bilingual terms.
     */
    fun autocompleteQueries(prefix: String, recentSearches: List<String>, limit: Int = 8): List<String> {
        val q = prefix.trim().lowercase()
        val out = LinkedHashSet<String>(limit)
        if (q.isEmpty()) {
            recentSearches.forEach { out.add(it) }
            popularSearchTerms.forEach { if (out.size < limit) out.add(it) }
            return out.take(limit)
        }
        recentSearches.filter { it.lowercase().startsWith(q) && !it.equals(q, ignoreCase = true) }.forEach { out.add(it) }
        synonymMap.keys.filter { it.startsWith(q) && !it.equals(q, ignoreCase = true) }.forEach { if (out.size < limit) out.add(it) }
        popularSearchTerms.filter { it.lowercase().startsWith(q) && !it.equals(q, ignoreCase = true) }.forEach { if (out.size < limit) out.add(it) }
        return out.take(limit)
    }

    /**
     * Multi-token bilingual (English + Bangla + Banglish) search with synonym expansion,
     * exact/prefix ranking, and typo-tolerant edit-distance fallback.
     */
    fun search(query: String): List<EmojiItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()

        synchronized(searchCacheLock) {
            searchCache[q]?.let { return it }
        }

        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
        val expandedTokens = tokens.map { token ->
            buildSet {
                add(token)
                synonymMap[token]?.let { addAll(it) }
            }
        }

        val ranked = ArrayList<Pair<EmojiItem, Int>>()
        // Fast path: exact inverted index hit for single token queries without extra substring ambiguity
        val fastCandidates = if (tokens.size == 1) {
            val set = LinkedHashSet<EmojiItem>()
            for (cand in expandedTokens[0]) {
                invertedTokenIndex[cand]?.let { set.addAll(it) }
            }
            if (set.size >= 8) set.toList() else null
        } else null

        if (fastCandidates != null) {
            for (item in fastCandidates) {
                val kw = item.keywords.lowercase()
                val words = kw.split(' ')
                var best = 0
                for (candidate in expandedTokens[0]) {
                    val isDirect = candidate == tokens[0]
                    val hit = when {
                        words.any { it == candidate } -> if (isDirect) 42 else 26
                        else -> if (isDirect) 28 else 16
                    }
                    if (hit > best) best = hit
                }
                if (best > 0) ranked.add(item to best)
            }
        } else for ((item, kw) in searchableIndex) {
            if (item.emoji == q || stripSkinToneModifiers(item.emoji) == q) {
                ranked.add(item to 120)
                continue
            }
            val words = kw.split(' ')
            var score = 0
            var matchedGroups = 0
            for (group in expandedTokens) {
                var groupBest = 0
                for (candidate in group) {
                    val isDirect = candidate == tokens.first() || tokens.contains(candidate)
                    val hitScore = when {
                        words.any { it == candidate } -> if (isDirect) 42 else 26
                        words.any { it.startsWith(candidate) } -> if (isDirect) 28 else 16
                        kw.contains(candidate) -> if (isDirect) 14 else 9
                        else -> 0
                    }
                    if (hitScore > groupBest) groupBest = hitScore
                }
                if (groupBest > 0) {
                    matchedGroups++
                    score += groupBest
                }
            }
            if (matchedGroups == expandedTokens.size) {
                ranked.add(item to score)
            }
        }

        val result = if (ranked.isNotEmpty()) {
            ranked.sortedByDescending { it.second }.map { it.first }
        } else if (tokens.size == 1 && q.length >= 4 && q.all { it.code < 128 }) {
            // Typo-tolerant fallback (bounded Levenshtein distance <= 1 for 4-5 chars, <= 2 for 6+)
            val maxDist = if (q.length >= 6) 2 else 1
            val fuzzy = ArrayList<Pair<EmojiItem, Int>>()
            for ((item, kw) in searchableIndex) {
                val words = kw.split(' ')
                var bestDist = maxDist + 1
                for (word in words) {
                    if (word.length < 3 || kotlin.math.abs(word.length - q.length) > maxDist) continue
                    val d = levenshteinBounded(q, word, maxDist)
                    if (d < bestDist) bestDist = d
                    if (bestDist == 1) break
                }
                if (bestDist <= maxDist) {
                    fuzzy.add(item to (20 - bestDist * 6))
                }
            }
            fuzzy.sortedByDescending { it.second }.map { it.first }.take(40)
        } else {
            emptyList()
        }

        synchronized(searchCacheLock) {
            searchCache[q] = result
        }
        return result
    }

    private fun levenshteinBounded(a: String, b: String, maxDist: Int): Int {
        if (a == b) return 0
        if (kotlin.math.abs(a.length - b.length) > maxDist) return maxDist + 1
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            var rowMin = curr[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                val value = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
                curr[j] = value
                if (value < rowMin) rowMin = value
            }
            if (rowMin > maxDist) return maxDist + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    fun suggestForWord(word: String): String? =
        keywordEmojiSuggestions[word.trim().lowercase()]
}
