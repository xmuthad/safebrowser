package com.safechrome.browser.presentation.history

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safechrome.browser.domain.model.HistoryEntry
import com.safechrome.browser.domain.repository.HistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class HistorySection(
    val label: String,
    val entries: List<HistoryEntry>
)

data class HistoryUiState(
    val entries: List<HistoryEntry> = emptyList(),
    val sections: List<HistorySection> = emptyList(),
    val query: String = "",
    val isLoading: Boolean = true,
    val message: String? = null,
    val error: String? = null
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val historyRepository: HistoryRepository
) : ViewModel() {

    companion object {
        private const val TAG = "HistoryViewModel"
        private const val DAY_MS = 24L * 60 * 60 * 1000
    }

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        observeHistory()
    }

    private fun observeHistory() {
        viewModelScope.launch {
            historyRepository.getAllHistory().collect { list ->
                _uiState.update { current ->
                    val filtered = applyFilter(list, current.query)
                    current.copy(
                        entries = list,
                        sections = groupByDay(filtered),
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onQueryChanged(query: String) {
        _uiState.update { current ->
            val filtered = applyFilter(current.entries, query)
            current.copy(
                query = query,
                sections = groupByDay(filtered)
            )
        }
    }

    fun deleteEntry(entry: HistoryEntry) {
        viewModelScope.launch {
            try {
                historyRepository.deleteEntry(entry.id)
            } catch (e: Exception) {
                Log.e(TAG, "Delete history entry failed", e)
                _uiState.update { it.copy(error = e.message ?: "Delete failed") }
            }
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            try {
                historyRepository.clearHistory()
                _uiState.update { it.copy(message = "History cleared") }
            } catch (e: Exception) {
                Log.e(TAG, "Clear history failed", e)
                _uiState.update { it.copy(error = e.message ?: "Clear failed") }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun applyFilter(list: List<HistoryEntry>, query: String): List<HistoryEntry> {
        if (query.isBlank()) return list
        val q = query.trim().lowercase()
        return list.filter {
            it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
        }
    }

    internal fun groupByDay(entries: List<HistoryEntry>): List<HistorySection> {
        if (entries.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        val todayStart = startOfDay(now)
        val yesterdayStart = todayStart - DAY_MS
        val sevenDaysStart = todayStart - 6 * DAY_MS

        val labelFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        val grouped = LinkedHashMap<String, MutableList<HistoryEntry>>()
        // Sort by timestamp desc to keep latest first within a day.
        val sorted = entries.sortedByDescending { it.timestamp }
        for (entry in sorted) {
            val label = when {
                entry.timestamp >= todayStart -> "Today"
                entry.timestamp >= yesterdayStart -> "Yesterday"
                entry.timestamp >= sevenDaysStart -> "Last 7 days"
                else -> labelFormatter.format(Date(entry.timestamp))
            }
            grouped.getOrPut(label) { mutableListOf() }.add(entry)
        }
        return grouped.map { (label, items) -> HistorySection(label, items) }
    }

    private fun startOfDay(timestamp: Long): Long {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
