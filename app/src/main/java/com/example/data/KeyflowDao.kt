package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface KeyflowDao {

    // Personal Dictionary
    @Query("SELECT * FROM personal_words ORDER BY word ASC")
    fun observePersonalWords(): Flow<List<PersonalWordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonalWord(entry: PersonalWordEntity)

    @Query("DELETE FROM personal_words WHERE id = :id")
    suspend fun deletePersonalWordById(id: Int)

    @Query("DELETE FROM personal_words")
    suspend fun clearPersonalWords()

    // Text Replacements
    @Query("SELECT * FROM text_replacements ORDER BY shortcut ASC")
    fun observeTextReplacements(): Flow<List<TextReplacementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTextReplacement(entry: TextReplacementEntity)

    @Query("DELETE FROM text_replacements WHERE id = :id")
    suspend fun deleteTextReplacementById(id: Int)

    @Query("DELETE FROM text_replacements")
    suspend fun clearTextReplacements()

    // Clipboard History (pinned items are PERMANENT and never auto-deleted or unpinned on duplicate copy)
    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, pinnedAt DESC, createdAt DESC")
    fun observeClipboardItems(): Flow<List<ClipboardItemEntity>>

    @Query("SELECT * FROM clipboard_items WHERE content = :content LIMIT 1")
    suspend fun getClipboardByContent(content: String): ClipboardItemEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertClipboardIgnore(entry: ClipboardItemEntity): Long

    @Query(
        "UPDATE clipboard_items SET createdAt = :now, lastUsedAt = :now, contentType = :contentType, " +
            "expiresAtMillis = CASE WHEN isPinned = 1 THEN 0 ELSE :expiresAtMillis END " +
            "WHERE content = :content"
    )
    suspend fun touchClipboardItemPreservePin(
        content: String,
        contentType: String,
        now: Long,
        expiresAtMillis: Long
    )

    @Transaction
    suspend fun upsertClipboardPreservePin(
        content: String,
        contentType: String,
        now: Long,
        expiresAtMillis: Long,
        keepUnpinnedCount: Int
    ) {
        val insertedId = insertClipboardIgnore(
            ClipboardItemEntity(
                content = content,
                isPinned = false,
                createdAt = now,
                lastUsedAt = now,
                contentType = contentType,
                pinnedAt = 0L,
                expiresAtMillis = expiresAtMillis
            )
        )
        if (insertedId == -1L) {
            // Existing item (may be pinned!) — NEVER reset isPinned or pinnedAt; pinned items stay expiresAtMillis = 0
            touchClipboardItemPreservePin(content, contentType, now, expiresAtMillis)
        }
        // Purge expired unpinned items and enforce cap (pinned rows are strictly immune)
        deleteExpiredClipboardItems(now)
        trimClipboardItems(keepUnpinnedCount)
    }

    @Query("UPDATE clipboard_items SET lastUsedAt = :now WHERE id = :id")
    suspend fun markClipboardUsed(id: Int, now: Long)

    @Query(
        "UPDATE clipboard_items SET isPinned = :pinned, pinnedAt = :pinnedAt, " +
            "expiresAtMillis = :expiresAtMillis WHERE id = :id"
    )
    suspend fun setClipboardPinned(id: Int, pinned: Boolean, pinnedAt: Long, expiresAtMillis: Long)

    @Query(
        "UPDATE clipboard_items SET isPinned = :pinned, pinnedAt = :pinnedAt, " +
            "expiresAtMillis = :expiresAtMillis WHERE id IN (:ids)"
    )
    suspend fun setClipboardPinnedBatch(
        ids: List<Int>,
        pinned: Boolean,
        pinnedAt: Long,
        expiresAtMillis: Long
    )

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0 AND expiresAtMillis > 0 AND expiresAtMillis <= :now")
    suspend fun deleteExpiredClipboardItems(now: Long): Int

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    suspend fun deleteClipboardItemById(id: Int)

    @Query("DELETE FROM clipboard_items WHERE id IN (:ids)")
    suspend fun deleteClipboardItemsByIds(ids: List<Int>)

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0")
    suspend fun clearUnpinnedClipboardItems()

    @Query("DELETE FROM clipboard_items")
    suspend fun clearAllClipboardItems()

    @Query(
        "DELETE FROM clipboard_items WHERE isPinned = 0 AND id NOT IN " +
            "(SELECT id FROM clipboard_items WHERE isPinned = 0 ORDER BY createdAt DESC LIMIT :keepCount)"
    )
    suspend fun trimClipboardItems(keepCount: Int)

    // Learned Word Frequency
    @Query("SELECT * FROM learned_words ORDER BY frequency DESC, lastUsedAt DESC LIMIT 1000")
    fun observeLearnedWords(): Flow<List<LearnedWordEntity>>

    @Query("SELECT * FROM learned_words WHERE word = :word AND languageCode = :languageCode LIMIT 1")
    suspend fun getLearnedWord(word: String, languageCode: String): LearnedWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLearnedWord(entry: LearnedWordEntity)

    @Query("DELETE FROM learned_words")
    suspend fun clearLearnedWords()

    // Personal Writing Intelligence Patterns (n-grams, phrases, Banglish, context separation)
    @Query(
        "SELECT * FROM personal_patterns ORDER BY (acceptedCount - rejectedCount) DESC, lastUsedAt DESC LIMIT 1500"
    )
    fun observePersonalPatterns(): Flow<List<UserPatternEntity>>

    @Query(
        "SELECT * FROM personal_patterns WHERE contextKey = :contextKey " +
            "AND patternType = :patternType AND triggerKey = :triggerKey AND suggestion = :suggestion LIMIT 1"
    )
    suspend fun getPersonalPattern(
        contextKey: String,
        patternType: String,
        triggerKey: String,
        suggestion: String
    ): UserPatternEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonalPattern(entry: UserPatternEntity)

    @Query("DELETE FROM personal_patterns WHERE id = :id")
    suspend fun deletePersonalPatternById(id: Int)

    @Query("DELETE FROM personal_patterns")
    suspend fun clearPersonalPatterns()

    @Query(
        "DELETE FROM personal_patterns WHERE id NOT IN " +
            "(SELECT id FROM personal_patterns ORDER BY (acceptedCount * 2 - rejectedCount) DESC, lastUsedAt DESC LIMIT :maxRows)"
    )
    suspend fun trimPersonalPatterns(maxRows: Int = 2000)

    @Transaction
    suspend fun recordPersonalPattern(
        contextKey: String,
        patternType: String,
        triggerKey: String,
        suggestion: String,
        languageTag: String,
        acceptedDelta: Int,
        rejectedDelta: Int,
        now: Long
    ) {
        val existing = getPersonalPattern(contextKey, patternType, triggerKey, suggestion)
        if (existing != null) {
            insertPersonalPattern(
                existing.copy(
                    acceptedCount = (existing.acceptedCount + acceptedDelta).coerceAtLeast(0),
                    rejectedCount = (existing.rejectedCount + rejectedDelta).coerceAtLeast(0),
                    lastUsedAt = now
                )
            )
        } else {
            insertPersonalPattern(
                UserPatternEntity(
                    contextKey = contextKey,
                    patternType = patternType,
                    triggerKey = triggerKey,
                    suggestion = suggestion,
                    languageTag = languageTag,
                    acceptedCount = acceptedDelta.coerceAtLeast(0),
                    rejectedCount = rejectedDelta.coerceAtLeast(0),
                    lastUsedAt = now
                )
            )
        }
    }
}
