package com.example.ime

import com.example.data.EmojiStylePreference
import com.example.data.KeyboardSettings

/**
 * Lightweight, immutable on-device profile learned strictly from non-sensitive user selections.
 * Never overrides direct sentence meaning; requires sufficient evidence before adjusting rank.
 */
data class PersonalEmojiProfile(
    val learningEnabled: Boolean,
    val resolvedStyle: EmojiStylePreference,
    val usageCounts: Map<String, Int>,
    val ignoredCounts: Map<String, Int>,
    val favoriteEmojis: Set<String>,
    val recentEmojis: List<String>,
    val contextPrefs: Map<String, List<String>>,
    val totalSelections: Int
)

object PersonalEmojiEngine {

    private const val MIN_EVIDENCE_FOR_STYLE = 6
    private const val MIN_EVIDENCE_FOR_BOOST = 2
    private const val IGNORE_DECAY_THRESHOLD = 3

    private val styleSignals: Map<EmojiStylePreference, Set<String>> = mapOf(
        EmojiStylePreference.CUTE to setOf("🥺", "🥰", "🌸", "🌷", "🎀", "🧸", "💕", "💗", "☺️", "🐥", "🍓", "💌"),
        EmojiStylePreference.AESTHETIC to setOf("✨", "🤍", "🦋", "🌙", "☁️", "🌷", "🕊️", "🫧", "🐚", "🌿", "⭐", "💫"),
        EmojiStylePreference.ROMANTIC to setOf("❤️", "🥰", "😘", "💖", "💗", "🌹", "💌", "🫂", "💋", "💞", "❤️‍🔥"),
        EmojiStylePreference.FUNNY to setOf("😂", "🤣", "💀", "😭", "🤡", "😜", "🤪", "😅", "😏", "🙃"),
        EmojiStylePreference.DRAMATIC to setOf("😭", "😱", "🤯", "💔", "🔥", "⚡", "🌪️", "🥀", "🖤", "😤", "😡"),
        EmojiStylePreference.MINIMAL to setOf("👍", "👌", "✓", "🙂", "😊", "🙏", "🤝", "🤍", "🖤", "✨"),
        EmojiStylePreference.FORMAL to setOf("👍", "🤝", "🙏", "😊", "👏", "✅", "📌", "🎉")
    )

    fun buildProfile(settings: KeyboardSettings): PersonalEmojiProfile {
        val learning = settings.personalEmojiLearningEnabled
        val usage = if (learning) settings.emojiUsageCounts else emptyMap()
        val ignored = if (learning) settings.emojiIgnoredCounts else emptyMap()
        val total = usage.values.sum()
        val parsedCtxPrefs = if (learning) {
            settings.emojiContextPrefs.mapValues { (_, csv) ->
                csv.split(',').filter { it.isNotBlank() }
            }
        } else emptyMap()

        val inferredStyle = when {
            settings.emojiStylePreference != EmojiStylePreference.AUTO -> settings.emojiStylePreference
            !learning || total < MIN_EVIDENCE_FOR_STYLE -> EmojiStylePreference.AESTHETIC
            else -> inferStyleFromUsage(usage)
        }

        return PersonalEmojiProfile(
            learningEnabled = learning,
            resolvedStyle = inferredStyle,
            usageCounts = usage,
            ignoredCounts = ignored,
            favoriteEmojis = settings.favoriteEmojis.toSet(),
            recentEmojis = settings.recentEmojis,
            contextPrefs = parsedCtxPrefs,
            totalSelections = total
        )
    }

    private fun inferStyleFromUsage(usage: Map<String, Int>): EmojiStylePreference {
        var bestStyle = EmojiStylePreference.AESTHETIC
        var bestScore = 0
        for ((style, glyphs) in styleSignals) {
            var score = 0
            for (g in glyphs) {
                score += usage[g] ?: 0
            }
            if (score > bestScore) {
                bestScore = score
                bestStyle = style
            }
        }
        return if (bestScore >= 3) bestStyle else EmojiStylePreference.AESTHETIC
    }

    /**
     * Re-ranks candidate emojis for a specific group without letting frequency overpower meaning.
     * Enforces cross-group duplicate prevention via [excluded].
     */
    fun rankAndFilter(
        baseCandidates: List<String>,
        contextKey: String,
        profile: PersonalEmojiProfile,
        excluded: Set<String>,
        limit: Int = 3
    ): List<String> {
        if (baseCandidates.isEmpty()) return emptyList()
        val ctxBoosted = profile.contextPrefs[contextKey].orEmpty().toSet()

        val scored = baseCandidates
            .asSequence()
            .filter { it.isNotBlank() && it !in excluded }
            .distinct()
            .mapIndexed { idx, emoji ->
                // Strong base semantic rank preserves meaning over raw usage counts
                var score = (baseCandidates.size - idx) * 100.0
                if (profile.learningEnabled) {
                    val uses = profile.usageCounts[emoji] ?: 0
                    val ignores = profile.ignoredCounts[emoji] ?: 0
                    if (emoji in ctxBoosted) score += 26.0
                    if (emoji in profile.favoriteEmojis) score += 14.0
                    if (uses >= MIN_EVIDENCE_FOR_BOOST) {
                        // Cap boost strictly below semantic step size so meaning stays primary
                        score += (uses.coerceAtMost(12)) * 2.5
                    }
                    if (ignores >= IGNORE_DECAY_THRESHOLD) {
                        score -= ((ignores - IGNORE_DECAY_THRESHOLD + 1).coerceAtMost(6)) * 11.0
                    }
                }
                emoji to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit)
            .toList()

        return scored
    }
}
