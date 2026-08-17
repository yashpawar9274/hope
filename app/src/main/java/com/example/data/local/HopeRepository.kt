package com.example.data.local

import com.example.data.local.dao.BrowserDao
import com.example.data.local.dao.ChatDao
import com.example.data.local.dao.MemoryDao
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.BrowserHistoryEntity
import com.example.data.local.entity.ChatMessageEntity
import com.example.data.local.entity.MemoryEntity
import kotlinx.coroutines.flow.Flow

class HopeRepository(
    private val memoryDao: MemoryDao,
    private val chatDao: ChatDao,
    private val browserDao: BrowserDao
) {
    // Memory
    val allMemories: Flow<List<MemoryEntity>> = memoryDao.getAllMemories()
    fun getMemoriesByCategory(category: String): Flow<List<MemoryEntity>> = memoryDao.getMemoriesByCategory(category)
    fun searchMemories(query: String): Flow<List<MemoryEntity>> = memoryDao.searchMemories(query)
    suspend fun getRecentMemoriesSync(limit: Int = 30): List<MemoryEntity> = memoryDao.getRecentMemoriesSync(limit)
    suspend fun saveMemory(memory: MemoryEntity): Long = memoryDao.insertMemory(memory)
    suspend fun updateMemory(memory: MemoryEntity) = memoryDao.updateMemory(memory)
    suspend fun deleteMemory(memory: MemoryEntity) = memoryDao.deleteMemory(memory)
    suspend fun deleteMemoryById(id: Long) = memoryDao.deleteMemoryById(id)
    suspend fun clearAllMemories() = memoryDao.clearAllMemories()

    // Chat
    val allMessages: Flow<List<ChatMessageEntity>> = chatDao.getAllMessages()
    suspend fun getRecentMessages(limit: Int = 20): List<ChatMessageEntity> = chatDao.getRecentMessages(limit)
    suspend fun saveMessage(message: ChatMessageEntity): Long = chatDao.insertMessage(message)
    suspend fun clearChatHistory() = chatDao.clearHistory()

    // Browser
    val bookmarks: Flow<List<BookmarkEntity>> = browserDao.getBookmarks()
    val history: Flow<List<BrowserHistoryEntity>> = browserDao.getHistory()
    suspend fun addBookmark(bookmark: BookmarkEntity): Long = browserDao.insertBookmark(bookmark)
    suspend fun removeBookmark(bookmark: BookmarkEntity) = browserDao.deleteBookmark(bookmark)
    suspend fun addHistory(history: BrowserHistoryEntity): Long = browserDao.insertHistory(history)
    suspend fun clearBrowserHistory() = browserDao.clearHistory()
}
