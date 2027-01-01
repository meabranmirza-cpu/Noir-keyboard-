package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(
    tableName = "personal_words",
    indices = [Index(value = ["word"], unique = true)]
)
data class PersonalWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val word: String,
    val languageCode: String = "en_US",
    val shortcut: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "text_replacements",
    indices = [Index(value = ["shortcut"], unique = true)]
)
data class TextReplacementEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val shortcut: String,
    val phrase: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "clipboard_items",
    indices = [Index(value = ["content"], unique = true)]
)
data class ClipboardItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val content: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long = System.currentTimeMillis(),
    val contentType: String = "TEXT",
    val pinnedAt: Long = 0L,
    val expiresAtMillis: Long = 0L
)

@Entity(
    tableName = "learned_words",
    indices = [Index(value = ["word", "languageCode"], unique = true)]
)
data class LearnedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val word: String,
    val languageCode: String,
    val frequency: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

/**
 * Local-only personal writing intelligence store.
 * Stores context-separated unigrams, bigrams, trigrams, and multi-word phrases
 * across English, Bangla, and Banglish with acceptance/rejection signals.
 * Never populated from password, PIN, or no-personalized-learning fields.
 */
@Entity(
    tableName = "personal_patterns",
    indices = [Index(value = ["contextKey", "patternType", "triggerKey", "suggestion"], unique = true)]
)
data class UserPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val contextKey: String,
    val patternType: String,
    val triggerKey: String,
    val suggestion: String,
    val languageTag: String,
    val acceptedCount: Int = 1,
    val rejectedCount: Int = 0,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Database(
    entities = [
        PersonalWordEntity::class,
        TextReplacementEntity::class,
        ClipboardItemEntity::class,
        LearnedWordEntity::class,
        UserPatternEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun keyflowDao(): KeyflowDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Non-destructive migration from v1 to v2.
         * Strictly preserves ALL existing clipboard items (especially permanently pinned items),
         * personal dictionary entries, text replacements, and learned word frequencies.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE clipboard_items ADD COLUMN lastUsedAt INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE clipboard_items SET lastUsedAt = createdAt WHERE lastUsedAt = 0"
                )
                db.execSQL(
                    "ALTER TABLE clipboard_items ADD COLUMN contentType TEXT NOT NULL DEFAULT 'TEXT'"
                )
                db.execSQL(
                    "ALTER TABLE clipboard_items ADD COLUMN pinnedAt INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE clipboard_items SET pinnedAt = createdAt WHERE isPinned = 1 AND pinnedAt = 0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS personal_patterns (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        contextKey TEXT NOT NULL,
                        patternType TEXT NOT NULL,
                        triggerKey TEXT NOT NULL,
                        suggestion TEXT NOT NULL,
                        languageTag TEXT NOT NULL,
                        acceptedCount INTEGER NOT NULL,
                        rejectedCount INTEGER NOT NULL,
                        lastUsedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS index_personal_patterns_contextKey_patternType_triggerKey_suggestion
                    ON personal_patterns (contextKey, patternType, triggerKey, suggestion)
                    """.trimIndent()
                )
            }
        }

        /**
         * Non-destructive migration from v2 to v3.
         * Adds expiresAtMillis for configurable unpinned retention (default 3 hours).
         * Pinned items strictly get expiresAtMillis = 0 (never expire).
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE clipboard_items ADD COLUMN expiresAtMillis INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE clipboard_items SET expiresAtMillis = createdAt + 10800000 " +
                        "WHERE isPinned = 0 AND expiresAtMillis = 0"
                )
                db.execSQL(
                    "UPDATE clipboard_items SET expiresAtMillis = 0 WHERE isPinned = 1"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "keyflow_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
