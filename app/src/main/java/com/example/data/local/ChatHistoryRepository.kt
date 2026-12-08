package com.example.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChatHistoryRepository(private val dao: GrowthTeamDao) {

    fun observeMessages(roleId: String): Flow<List<ChatMessageEntity>> =
        dao.observeMessagesForRole(roleId)

    fun observeMessageCountsByRole(): Flow<Map<String, Int>> =
        dao.observeMessageCounts().map { rows ->
            rows.associate { it.roleId to it.count }
        }

    fun observeBookmarkedMessages(): Flow<List<ChatMessageEntity>> =
        dao.observeBookmarkedMessages()

    suspend fun addMessage(
        roleId: String,
        isUser: Boolean,
        text: String,
        attachmentType: String? = null,
        attachmentLabel: String? = null,
        sourcesData: String? = null,
        thinkingSummary: String? = null,
        codeOutput: String? = null
    ) {
        dao.insertMessage(
            ChatMessageEntity(
                roleId = roleId,
                isUser = isUser,
                text = text,
                attachmentType = attachmentType,
                attachmentLabel = attachmentLabel,
                sourcesData = sourcesData,
                thinkingSummary = thinkingSummary,
                codeOutput = codeOutput
            )
        )
    }

    suspend fun setBookmark(messageId: Long, bookmarked: Boolean) {
        dao.updateBookmark(messageId, bookmarked)
    }

    suspend fun deleteMessage(messageId: Long) {
        dao.deleteMessageById(messageId)
    }

    suspend fun resetRoleChat(roleId: String) {
        dao.clearMessagesForRole(roleId)
    }

    fun observeMeetingEntries(): Flow<List<MeetingEntryEntity>> =
        dao.observeMeetingEntries()

    suspend fun saveMeetingEntry(entry: MeetingEntryEntity) {
        dao.insertMeetingEntry(entry)
    }

    suspend fun clearMeeting() {
        dao.clearMeetingEntries()
    }
}
