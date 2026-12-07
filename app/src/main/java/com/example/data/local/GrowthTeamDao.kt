package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class RoleMessageCount(
    val roleId: String,
    val count: Int
)

@Dao
interface GrowthTeamDao {
    @Query("SELECT * FROM chat_messages WHERE roleId = :roleId ORDER BY timestamp ASC, id ASC")
    fun observeMessagesForRole(roleId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT roleId, COUNT(*) AS count FROM chat_messages GROUP BY roleId")
    fun observeMessageCounts(): Flow<List<RoleMessageCount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE roleId = :roleId")
    suspend fun clearMessagesForRole(roleId: String)

    @Query("SELECT * FROM meeting_entries ORDER BY timestamp ASC, stepOrder ASC")
    fun observeMeetingEntries(): Flow<List<MeetingEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeetingEntry(entry: MeetingEntryEntity)

    @Query("DELETE FROM meeting_entries")
    suspend fun clearMeetingEntries()
}
