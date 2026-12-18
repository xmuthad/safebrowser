package com.safechrome.browser.domain.repository

import com.safechrome.browser.domain.model.HistoryEntry
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    fun getAllHistory(): Flow<List<HistoryEntry>>
    fun getHistory(limit: Int): Flow<List<HistoryEntry>>
    fun getHistoryByDate(date: Long): Flow<List<HistoryEntry>>
    suspend fun addEntry(entry: HistoryEntry)
    suspend fun searchHistory(query: String): List<HistoryEntry>
    suspend fun clearHistory()
    suspend fun deleteEntry(id: Long)
    suspend fun deleteByUrl(url: String)
}
