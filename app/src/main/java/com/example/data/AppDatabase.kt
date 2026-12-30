package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase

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
    val createdAt: Long = System.currentTimeMillis()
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

@Database(
    entities = [
        PersonalWordEntity::class,
        TextReplacementEntity::class,
        ClipboardItemEntity::class,
        LearnedWordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun keyflowDao(): KeyflowDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "keyflow_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
