package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

    // Clipboard History
    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, createdAt DESC")
    fun observeClipboardItems(): Flow<List<ClipboardItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClipboardItem(entry: ClipboardItemEntity)

    @Query("UPDATE clipboard_items SET isPinned = :pinned WHERE id = :id")
    suspend fun setClipboardPinned(id: Int, pinned: Boolean)

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    suspend fun deleteClipboardItemById(id: Int)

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
    @Query("SELECT * FROM learned_words ORDER BY frequency DESC, lastUsedAt DESC LIMIT 500")
    fun observeLearnedWords(): Flow<List<LearnedWordEntity>>

    @Query("SELECT * FROM learned_words WHERE word = :word AND languageCode = :languageCode LIMIT 1")
    suspend fun getLearnedWord(word: String, languageCode: String): LearnedWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLearnedWord(entry: LearnedWordEntity)

    @Query("DELETE FROM learned_words")
    suspend fun clearLearnedWords()
}
