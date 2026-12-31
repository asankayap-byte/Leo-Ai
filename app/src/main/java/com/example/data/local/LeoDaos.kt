package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getAllOnce(): List<ConversationEntity>

    @Query("SELECT COUNT(*) FROM conversations")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(conversation: ConversationEntity): Long

    @Update
    suspend fun update(conversation: ConversationEntity)

    @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, title: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE conversations SET useVaultContext = :enabled WHERE id = :id")
    suspend fun setVaultContext(id: Long, enabled: Boolean)

    @Query("UPDATE conversations SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touch(id: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM conversations")
    suspend fun deleteAll()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    fun observeForConversation(conversationId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    suspend fun getForConversationOnce(conversationId: Long): List<MessageEntity>

    @Query("SELECT * FROM messages ORDER BY createdAt ASC, id ASC")
    suspend fun getAllOnce(): List<MessageEntity>

    @Query("SELECT attachmentPath FROM messages WHERE conversationId = :conversationId AND attachmentPath IS NOT NULL")
    suspend fun getAttachmentPathsForConversation(conversationId: Long): List<String>

    @Query("SELECT COUNT(*) FROM messages")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: MessageEntity): Long

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId AND role = 'error'")
    suspend fun deleteErrorsForConversation(conversationId: Long)

    @Query("DELETE FROM messages")
    suspend fun deleteAll()
}

@Dao
interface MemoryNoteDao {
    @Query("SELECT * FROM memory_notes ORDER BY isActive DESC, updatedAt DESC")
    fun observeAll(): Flow<List<MemoryNoteEntity>>

    @Query("SELECT * FROM memory_notes WHERE isActive = 1 ORDER BY updatedAt DESC")
    fun observeActive(): Flow<List<MemoryNoteEntity>>

    @Query("SELECT * FROM memory_notes ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<MemoryNoteEntity>

    @Query("SELECT * FROM memory_notes WHERE isActive = 1 ORDER BY updatedAt DESC")
    suspend fun getActiveOnce(): List<MemoryNoteEntity>

    @Query("SELECT COUNT(*) FROM memory_notes")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM memory_notes WHERE isActive = 1")
    fun observeActiveCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: MemoryNoteEntity): Long

    @Update
    suspend fun update(note: MemoryNoteEntity)

    @Query("UPDATE memory_notes SET isActive = :active, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Delete
    suspend fun delete(note: MemoryNoteEntity)

    @Query("DELETE FROM memory_notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM memory_notes")
    suspend fun deleteAll()
}
