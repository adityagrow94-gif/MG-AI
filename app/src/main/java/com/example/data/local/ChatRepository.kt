package com.example.data.local

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ChatRepository(private val chatDao: ChatDao) {
    val sessions: Flow<List<ChatSessionEntity>> = chatDao.observeSessions()

    fun observeMessages(sessionId: String): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessages(sessionId)

    suspend fun getMessagesOnce(sessionId: String): List<ChatMessageEntity> =
        chatDao.getMessagesOnce(sessionId)

    suspend fun ensureSession(
        sessionId: String,
        initialPrompt: String,
        languageHint: String
    ) {
        val existing = chatDao.getSessionOnce(sessionId)
        val now = System.currentTimeMillis()
        if (existing == null) {
            val cleanTitle = initialPrompt.trim()
                .replace("\n", " ")
                .take(42)
                .ifBlank { "MG AI Session" }
            chatDao.upsertSession(
                ChatSessionEntity(
                    id = sessionId,
                    title = cleanTitle,
                    languageHint = languageHint,
                    lastPreview = initialPrompt.trim().take(80),
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            chatDao.upsertSession(
                existing.copy(
                    lastPreview = initialPrompt.trim().take(80).ifBlank { existing.lastPreview },
                    updatedAt = now
                )
            )
        }
    }

    suspend fun appendMessage(
        sessionId: String,
        role: String,
        content: String,
        toolTag: String? = null
    ) {
        val now = System.currentTimeMillis()
        chatDao.insertMessage(
            ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                role = role,
                content = content,
                toolTag = toolTag,
                timestamp = now
            )
        )
        val existing = chatDao.getSessionOnce(sessionId)
        if (existing != null) {
            chatDao.upsertSession(
                existing.copy(
                    lastPreview = content.trim().replace("\n", " ").take(80),
                    updatedAt = now
                )
            )
        }
    }

    suspend fun deleteSession(sessionId: String) = chatDao.deleteSession(sessionId)

    suspend fun clearAll() = chatDao.clearAllSessions()
}
