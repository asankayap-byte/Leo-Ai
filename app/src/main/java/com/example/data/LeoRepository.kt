package com.example.data

import com.example.data.local.AttachmentStorage
import com.example.data.local.ConversationDao
import com.example.data.local.ConversationEntity
import com.example.data.local.MemoryNoteDao
import com.example.data.local.MemoryNoteEntity
import com.example.data.local.MessageDao
import com.example.data.local.MessageEntity
import com.example.data.local.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class LeoRepository(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val memoryNoteDao: MemoryNoteDao,
    val attachments: AttachmentStorage,
    val preferences: PreferencesRepository
) {
    val conversations: Flow<List<ConversationEntity>> = conversationDao.observeAll()
    val memories: Flow<List<MemoryNoteEntity>> = memoryNoteDao.observeAll()
    val activeMemories: Flow<List<MemoryNoteEntity>> = memoryNoteDao.observeActive()
    val conversationCount: Flow<Int> = conversationDao.observeCount()
    val messageCount: Flow<Int> = messageDao.observeCount()
    val memoryCount: Flow<Int> = memoryNoteDao.observeCount()
    val activeMemoryCount: Flow<Int> = memoryNoteDao.observeActiveCount()

    fun observeConversation(id: Long): Flow<ConversationEntity?> = conversationDao.observeById(id)
    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        messageDao.observeForConversation(conversationId)

    suspend fun getMessagesOnce(conversationId: Long): List<MessageEntity> =
        messageDao.getForConversationOnce(conversationId)

    suspend fun getActiveMemoriesOnce(): List<MemoryNoteEntity> =
        memoryNoteDao.getActiveOnce()

    suspend fun createConversation(title: String, useVaultContext: Boolean): Long {
        val now = System.currentTimeMillis()
        return conversationDao.insert(
            ConversationEntity(
                title = title,
                createdAt = now,
                updatedAt = now,
                useVaultContext = useVaultContext
            )
        )
    }

    suspend fun renameConversation(id: Long, title: String) {
        val clean = title.trim()
        if (clean.isNotEmpty()) {
            conversationDao.rename(id, clean)
        }
    }

    suspend fun setConversationPinned(id: Long, pinned: Boolean) =
        conversationDao.setPinned(id, pinned)

    suspend fun setConversationVaultContext(id: Long, enabled: Boolean) =
        conversationDao.setVaultContext(id, enabled)

    suspend fun deleteConversation(id: Long) {
        val paths = messageDao.getAttachmentPathsForConversation(id)
        conversationDao.deleteById(id)
        paths.forEach { attachments.deleteAttachment(it) }
    }

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        attachmentPath: String? = null
    ): Long {
        val id = messageDao.insert(
            MessageEntity(
                conversationId = conversationId,
                role = role,
                content = content,
                attachmentPath = attachmentPath
            )
        )
        conversationDao.touch(conversationId)
        return id
    }

    suspend fun deleteMessage(message: MessageEntity) {
        messageDao.deleteById(message.id)
        attachments.deleteAttachment(message.attachmentPath)
    }

    suspend fun deleteErrorsForConversation(conversationId: Long) =
        messageDao.deleteErrorsForConversation(conversationId)

    suspend fun saveMemory(note: MemoryNoteEntity): Long {
        val now = System.currentTimeMillis()
        return if (note.id == 0L) {
            memoryNoteDao.insert(note.copy(createdAt = now, updatedAt = now))
        } else {
            memoryNoteDao.update(note.copy(updatedAt = now))
            note.id
        }
    }

    suspend fun setMemoryActive(id: Long, active: Boolean) =
        memoryNoteDao.setActive(id, active)

    suspend fun deleteMemory(id: Long) = memoryNoteDao.deleteById(id)

    suspend fun exportLocalDataJson(): String {
        val allConversations = conversationDao.getAllOnce()
        val allMessages = messageDao.getAllOnce().groupBy { it.conversationId }
        val allMemories = memoryNoteDao.getAllOnce()

        val root = JSONObject().apply {
            put("app", "Leo AI")
            put("exportedAt", System.currentTimeMillis())
            put("storage", "local_device_only")
            put(
                "memories",
                JSONArray().apply {
                    allMemories.forEach { mem ->
                        put(
                            JSONObject().apply {
                                put("title", mem.title)
                                put("category", mem.category)
                                put("content", mem.content)
                                put("isActive", mem.isActive)
                                put("updatedAt", mem.updatedAt)
                            }
                        )
                    }
                }
            )
            put(
                "conversations",
                JSONArray().apply {
                    allConversations.forEach { conv ->
                        val msgs = allMessages[conv.id].orEmpty()
                        put(
                            JSONObject().apply {
                                put("title", conv.title)
                                put("pinned", conv.isPinned)
                                put("vaultContext", conv.useVaultContext)
                                put("updatedAt", conv.updatedAt)
                                put(
                                    "messages",
                                    JSONArray().apply {
                                        msgs.filter { it.role != "error" }.forEach { msg ->
                                            put(
                                                JSONObject().apply {
                                                    put("role", msg.role)
                                                    put("content", msg.content)
                                                    put("hasAttachment", !msg.attachmentPath.isNullOrBlank())
                                                    put("createdAt", msg.createdAt)
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        )
                    }
                }
            )
        }
        return root.toString(2)
    }

    suspend fun purgeAllLocalData() {
        messageDao.deleteAll()
        conversationDao.deleteAll()
        memoryNoteDao.deleteAll()
        attachments.deleteAllAttachments()
    }
}
