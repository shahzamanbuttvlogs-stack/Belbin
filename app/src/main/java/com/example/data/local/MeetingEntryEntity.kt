package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meeting_entries")
data class MeetingEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val meetingId: String,
    val decisionTopic: String,
    val stepOrder: Int,
    val speakerRoleId: String,
    val speakerTitle: String,
    val speakerSubtitle: String,
    val responseText: String,
    val timestamp: Long = System.currentTimeMillis()
)
