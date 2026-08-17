package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.WhatsAppReplyLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WhatsAppReplyDao {
    @Query("SELECT * FROM whatsapp_reply_logs ORDER BY timestamp DESC")
    fun getAllReplyLogs(): Flow<List<WhatsAppReplyLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WhatsAppReplyLogEntity): Long

    @Query("DELETE FROM whatsapp_reply_logs")
    suspend fun clearLogs()

    @Query("SELECT COUNT(*) FROM whatsapp_reply_logs")
    fun getLogCount(): Flow<Int>
}
