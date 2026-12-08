package com.example.data.local

import kotlinx.coroutines.flow.Flow

class StudyRepository(private val dao: GrowthTeamDao) {

    fun observeStudyNotes(): Flow<List<StudyNoteEntity>> = dao.observeStudyNotes()

    fun observeFlashcards(): Flow<List<FlashcardEntity>> = dao.observeFlashcards()

    fun observeStudySessions(): Flow<List<StudySessionEntity>> = dao.observeStudySessions()

    fun observeConnectedApps(): Flow<List<ConnectedAppEntity>> = dao.observeConnectedApps()

    suspend fun saveStudyNote(
        subject: String,
        topic: String,
        summaryText: String,
        sourcesData: String? = null
    ) {
        dao.insertStudyNote(
            StudyNoteEntity(
                subject = subject,
                topic = topic,
                summaryText = summaryText,
                sourcesData = sourcesData
            )
        )
    }

    suspend fun deleteStudyNote(id: Long) {
        dao.deleteStudyNote(id)
    }

    suspend fun saveFlashcards(cards: List<FlashcardEntity>) {
        dao.insertFlashcards(cards)
    }

    suspend fun setFlashcardMastered(id: Long, mastered: Boolean) {
        dao.updateFlashcardMastered(id, mastered)
    }

    suspend fun clearFlashcards() {
        dao.clearFlashcards()
    }

    suspend fun recordStudySession(
        subject: String,
        minutesFocused: Int,
        quizScore: Int = 0,
        quizTotal: Int = 0
    ) {
        dao.insertStudySession(
            StudySessionEntity(
                subject = subject,
                minutesFocused = minutesFocused,
                quizScore = quizScore,
                quizTotal = quizTotal
            )
        )
    }

    suspend fun ensureDefaultAppsInitialized(current: List<ConnectedAppEntity>) {
        val existingIds = current.map { it.appId }.toSet()
        val defaults = listOf(
            ConnectedAppEntity("gmail", "Gmail", true, ""),
            ConnectedAppEntity("calendar", "Google Calendar", true, "08:00"),
            ConnectedAppEntity("alarm", "Clock & Study Alarms", true, "08:00"),
            ConnectedAppEntity("whatsapp", "WhatsApp Share", true, ""),
            ConnectedAppEntity("youtube", "YouTube Study Search", true, "")
        )
        defaults.filter { it.appId !in existingIds }.forEach { dao.upsertConnectedApp(it) }
    }

    suspend fun updateConnectedApp(app: ConnectedAppEntity) {
        dao.upsertConnectedApp(app.copy(updatedAt = System.currentTimeMillis()))
    }
}
