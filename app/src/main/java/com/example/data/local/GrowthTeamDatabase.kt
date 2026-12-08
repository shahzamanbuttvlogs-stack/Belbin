package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ChatMessageEntity::class,
        MeetingEntryEntity::class,
        StudyNoteEntity::class,
        FlashcardEntity::class,
        StudySessionEntity::class,
        ConnectedAppEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class GrowthTeamDatabase : RoomDatabase() {
    abstract fun growthTeamDao(): GrowthTeamDao

    companion object {
        @Volatile
        private var INSTANCE: GrowthTeamDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN attachmentType TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN attachmentLabel TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN isBookmarked INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS study_notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        subject TEXT NOT NULL,
                        topic TEXT NOT NULL,
                        summaryText TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS study_flashcards (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        subject TEXT NOT NULL,
                        topic TEXT NOT NULL,
                        frontQuestion TEXT NOT NULL,
                        backAnswer TEXT NOT NULL,
                        isMastered INTEGER NOT NULL DEFAULT 0,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS study_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        subject TEXT NOT NULL,
                        minutesFocused INTEGER NOT NULL,
                        quizScore INTEGER NOT NULL DEFAULT 0,
                        quizTotal INTEGER NOT NULL DEFAULT 0,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS connected_apps (
                        appId TEXT NOT NULL PRIMARY KEY,
                        displayName TEXT NOT NULL,
                        isConnected INTEGER NOT NULL,
                        configValue TEXT NOT NULL DEFAULT '',
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN sourcesData TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN thinkingSummary TEXT")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN codeOutput TEXT")
                db.execSQL("ALTER TABLE study_notes ADD COLUMN sourcesData TEXT")
            }
        }

        fun getInstance(context: Context): GrowthTeamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GrowthTeamDatabase::class.java,
                    "meri_growth_team.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
