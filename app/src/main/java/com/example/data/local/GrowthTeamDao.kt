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

    @Query("SELECT * FROM chat_messages WHERE isBookmarked = 1 ORDER BY timestamp DESC")
    fun observeBookmarkedMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("UPDATE chat_messages SET isBookmarked = :bookmarked WHERE id = :messageId")
    suspend fun updateBookmark(messageId: Long, bookmarked: Boolean)

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: Long)

    @Query("DELETE FROM chat_messages WHERE roleId = :roleId")
    suspend fun clearMessagesForRole(roleId: String)

    @Query("SELECT * FROM meeting_entries ORDER BY timestamp ASC, stepOrder ASC")
    fun observeMeetingEntries(): Flow<List<MeetingEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeetingEntry(entry: MeetingEntryEntity)

    @Query("DELETE FROM meeting_entries")
    suspend fun clearMeetingEntries()

    // Study Hub
    @Query("SELECT * FROM study_notes ORDER BY timestamp DESC")
    fun observeStudyNotes(): Flow<List<StudyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyNote(note: StudyNoteEntity)

    @Query("DELETE FROM study_notes WHERE id = :id")
    suspend fun deleteStudyNote(id: Long)

    @Query("SELECT * FROM study_flashcards ORDER BY timestamp DESC, id ASC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(cards: List<FlashcardEntity>)

    @Query("UPDATE study_flashcards SET isMastered = :mastered WHERE id = :id")
    suspend fun updateFlashcardMastered(id: Long, mastered: Boolean)

    @Query("DELETE FROM study_flashcards")
    suspend fun clearFlashcards()

    @Query("SELECT * FROM study_sessions ORDER BY timestamp DESC")
    fun observeStudySessions(): Flow<List<StudySessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySession(session: StudySessionEntity)

    // Connected Apps & Automation
    @Query("SELECT * FROM connected_apps ORDER BY appId ASC")
    fun observeConnectedApps(): Flow<List<ConnectedAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConnectedApp(app: ConnectedAppEntity)
}
