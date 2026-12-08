package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val roleId: String,
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val attachmentType: String? = null,
    val attachmentLabel: String? = null,
    val isBookmarked: Boolean = false,
    val sourcesData: String? = null,
    val thinkingSummary: String? = null,
    val codeOutput: String? = null
)
