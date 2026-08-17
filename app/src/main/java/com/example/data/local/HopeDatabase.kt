package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.BrowserDao
import com.example.data.local.dao.ChatDao
import com.example.data.local.dao.MemoryDao
import com.example.data.local.dao.WhatsAppReplyDao
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.BrowserHistoryEntity
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.MemoryEntity
import com.example.data.local.entity.WhatsAppReplyLogEntity

@Database(
    entities = [
        MemoryEntity::class,
        ChatMessageEntity::class,
        BookmarkEntity::class,
        BrowserHistoryEntity::class,
        WhatsAppReplyLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class HopeDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun chatDao(): ChatDao
    abstract fun browserDao(): BrowserDao
    abstract fun whatsAppReplyDao(): WhatsAppReplyDao

    companion object {
        @Volatile
        private var INSTANCE: HopeDatabase? = null

        fun getDatabase(context: Context): HopeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HopeDatabase::class.java,
                    "hope_myraa_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
