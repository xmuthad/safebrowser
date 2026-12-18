package com.safechrome.browser.data.repository

import com.safechrome.browser.data.local.HistoryDao
import com.safechrome.browser.data.local.HistoryEntity
import com.safechrome.browser.domain.model.HistoryEntry
import com.safechrome.browser.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HistoryRepositoryImpl @Inject constructor(
    private val historyDao: HistoryDao
) : HistoryRepository {

    override fun getAllHistory(): Flow<List<HistoryEntry>> {
        return historyDao.getAllHistory().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getHistory(limit: Int): Flow<List<HistoryEntry>> {
        return historyDao.getHistory(limit).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getHistoryByDate(date: Long): Flow<List<HistoryEntry>> {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_MONTH, 1)
        val endOfDay = calendar.timeInMillis

        return historyDao.getHistoryByDate(startOfDay, endOfDay).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun addEntry(entry: HistoryEntry) {
        historyDao.deleteByUrl(entry.url)
        historyDao.insert(entry.toEntity())
        historyDao.trimHistory()
    }

    override suspend fun searchHistory(query: String): List<HistoryEntry> {
        return historyDao.searchHistory(query).map { it.toDomain() }
    }

    override suspend fun clearHistory() {
        historyDao.deleteAll()
    }

    override suspend fun deleteEntry(id: Long) {
        historyDao.deleteById(id)
    }

    override suspend fun deleteByUrl(url: String) {
        historyDao.deleteByUrl(url)
    }

    private fun HistoryEntity.toDomain() = HistoryEntry(
        id = id,
        url = url,
        title = title,
        timestamp = timestamp,
        favicon = favicon
    )

    private fun HistoryEntry.toEntity() = HistoryEntity(
        id = id,
        url = url,
        title = title,
        timestamp = timestamp,
        favicon = favicon
    )
}
