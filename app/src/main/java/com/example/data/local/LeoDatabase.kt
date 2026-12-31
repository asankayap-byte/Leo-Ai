package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        MemoryNoteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LeoDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun memoryNoteDao(): MemoryNoteDao

    companion object {
        @Volatile
        private var INSTANCE: LeoDatabase? = null

        fun getInstance(context: Context): LeoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LeoDatabase::class.java,
                    "leo_ai_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
