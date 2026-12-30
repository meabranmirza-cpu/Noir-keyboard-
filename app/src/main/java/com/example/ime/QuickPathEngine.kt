package com.example.ime

import com.example.data.LearnedWordEntity
import com.example.data.PersonalWordEntity
import kotlin.math.abs
import kotlin.math.hypot

data class NormalizedPoint(val x: Float, val y: Float)

/**
 * On-device QuickPath-style continuous swipe typing decoder for English QWERTY.
 * Maps normalized pointer trails [0..1] x [0..1] onto the 3-row QWERTY geometry,
 * scoring candidate words by start/end proximity, ordered subsequence alignment,
 * and relative trail length.
 */
object QuickPathEngine {

    private val qwertyCoords: Map<Char, NormalizedPoint> = buildMap {
        val row1 = "qwertyuiop"
        val row2 = "asdfghjkl"
        val row3 = "zxcvbnm"
        row1.forEachIndexed { idx, ch ->
            put(ch, NormalizedPoint((idx + 0.5f) / 10f, 0.17f))
        }
        row2.forEachIndexed { idx, ch ->
            put(ch, NormalizedPoint((idx + 0.98f) / 10f, 0.50f))
        }
        row3.forEachIndexed { idx, ch ->
            put(ch, NormalizedPoint((idx + 1.98f) / 10f, 0.83f))
        }
    }

    private val coreSwipeVocab: List<String> = listOf(
        "the", "and", "you", "that", "was", "for", "are", "with", "his", "they", "have", "this",
        "from", "one", "had", "word", "but", "not", "what", "all", "were", "when", "your", "can",
        "said", "there", "use", "each", "which", "she", "how", "their", "will", "other", "about",
        "out", "many", "then", "them", "these", "some", "her", "would", "make", "like", "him",
        "into", "time", "has", "look", "two", "more", "write", "see", "number", "way", "could",
        "people", "than", "first", "water", "been", "call", "who", "now", "find", "long", "down",
        "day", "did", "get", "come", "made", "may", "part", "hello", "hey", "hi", "good", "great",
        "morning", "evening", "night", "today", "tomorrow", "tonight", "thanks", "thank", "please",
        "sorry", "love", "happy", "birthday", "home", "work", "working", "going", "coming", "meet",
        "meeting", "call", "text", "message", "phone", "email", "friend", "friends", "family",
        "food", "coffee", "tea", "lunch", "dinner", "water", "weather", "rain", "sunny", "nice",
        "cool", "awesome", "amazing", "perfect", "sure", "okay", "yes", "maybe", "soon", "later",
        "always", "never", "really", "very", "well", "also", "back", "here", "where", "why",
        "need", "want", "think", "feel", "help", "send", "check", "update", "ready", "done",
        "keyboard", "typing", "swipe", "settings", "language", "bangla", "english", "android",
        "screen", "button", "welcome", "weekend", "music", "photo", "video", "travel", "office",
        "minute", "minutes", "hour", "hours", "week", "month", "year", "money", "because",
        "something", "everything", "anything", "everyone", "someone", "actually", "probably",
        "definitely", "remember", "understand", "beautiful", "important", "different", "available",
        "possible", "without", "between", "through", "should", "before", "after", "right", "wrong",
        "little", "better", "best", "second", "third", "talk", "wait", "stop", "start", "open",
        "close", "share", "save", "copy", "paste", "sound", "dark", "light", "mode", "glass",
        "just", "know", "take", "keep", "give", "tell", "play", "move", "live", "feel", "stay",
        "leave", "bring", "watch", "read", "learn", "build", "test", "fast", "smooth", "easy"
    )

    /**
     * Converts a raw gesture trail into ranked candidate words.
     * Returns empty list if the trail is too short to be an intentional swipe.
     */
    fun decode(
        points: List<NormalizedPoint>,
        personalWords: List<PersonalWordEntity> = emptyList(),
        learnedWords: List<LearnedWordEntity> = emptyList(),
        maxResults: Int = 3
    ): List<String> {
        if (points.size < 4) return emptyList()
        val pathLength = computeLength(points)
        if (pathLength < 0.14f) return emptyList()

        val sampled = resample(points, 24)
        val start = sampled.first()
        val end = sampled.last()

        val candidates = buildSet {
            addAll(coreSwipeVocab)
            personalWords.forEach { if (it.word.all { c -> c in 'a'..'z' || c in 'A'..'Z' }) add(it.word.lowercase()) }
            learnedWords.forEach { if (it.word.all { c -> c in 'a'..'z' || c in 'A'..'Z' }) add(it.word.lowercase()) }
        }.filter { it.length >= 2 }

        val ranked = candidates.mapNotNull { word ->
            val idealPoints = word.mapNotNull { qwertyCoords[it] }
            if (idealPoints.size != word.length) return@mapNotNull null

            val startDist = dist(start, idealPoints.first())
            val endDist = dist(end, idealPoints.last())
            // Quick pruning: start & end keys must be reasonably close to trail endpoints
            if (startDist > 0.24f || endDist > 0.24f) return@mapNotNull null

            // Check ordered alignment across resampled trail
            val idealResampled = resample(idealPoints, 24)
            var shapeCost = 0f
            for (i in 0 until 24) {
                shapeCost += dist(sampled[i], idealResampled[i])
            }
            val avgShapeDist = shapeCost / 24f

            val idealLength = computeLength(idealPoints)
            val lenPenalty = abs(pathLength - idealLength) * 0.35f

            val score = (startDist * 1.4f) + (endDist * 1.4f) + (avgShapeDist * 2.2f) + lenPenalty
            if (score > 0.85f) null else word to score
        }.sortedBy { it.second }

        return ranked.take(maxResults).map { it.first }
    }

    fun nearestKeyChar(point: NormalizedPoint): Char? {
        return qwertyCoords.minByOrNull { (_, coord) -> dist(point, coord) }?.key
    }

    private fun dist(a: NormalizedPoint, b: NormalizedPoint): Float =
        hypot(a.x - b.x, a.y - b.y)

    private fun computeLength(points: List<NormalizedPoint>): Float {
        var total = 0f
        for (i in 1 until points.size) {
            total += dist(points[i - 1], points[i])
        }
        return total
    }

    private fun resample(points: List<NormalizedPoint>, targetCount: Int): List<NormalizedPoint> {
        if (points.size == 1) return List(targetCount) { points.first() }
        val totalLen = computeLength(points)
        if (totalLen <= 0.0001f) return List(targetCount) { points.first() }
        val step = totalLen / (targetCount - 1)
        val result = ArrayList<NormalizedPoint>(targetCount)
        result.add(points.first())

        var accumulated = 0f
        var i = 1
        var prev = points[0]
        while (i < points.size && result.size < targetCount - 1) {
            val curr = points[i]
            val segLen = dist(prev, curr)
            if (accumulated + segLen >= step && segLen > 0.0001f) {
                val ratio = (step - accumulated) / segLen
                val nx = prev.x + ratio * (curr.x - prev.x)
                val ny = prev.y + ratio * (curr.y - prev.y)
                val inserted = NormalizedPoint(nx, ny)
                result.add(inserted)
                prev = inserted
                accumulated = 0f
            } else {
                accumulated += segLen
                prev = curr
                i++
            }
        }
        while (result.size < targetCount) {
            result.add(points.last())
        }
        return result
    }
}
