package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_notes")
data class StudyNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subject: String,
    val topic: String,
    val summaryText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val sourcesData: String? = null
)

@Entity(tableName = "study_flashcards")
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subject: String,
    val topic: String,
    val frontQuestion: String,
    val backAnswer: String,
    val isMastered: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subject: String,
    val minutesFocused: Int,
    val quizScore: Int = 0,
    val quizTotal: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "connected_apps")
data class ConnectedAppEntity(
    @PrimaryKey val appId: String,
    val displayName: String,
    val isConnected: Boolean,
    val configValue: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
