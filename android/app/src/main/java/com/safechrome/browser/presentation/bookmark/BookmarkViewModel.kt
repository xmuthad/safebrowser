package com.safechrome.browser.presentation.bookmark

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safechrome.browser.domain.model.Bookmark
import com.safechrome.browser.domain.repository.BookmarkRepository
import com.safechrome.browser.domain.usecase.BookmarkImportExportUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookmarkUiState(
    val bookmarks: List<Bookmark> = emptyList(),
    val visibleBookmarks: List<Bookmark> = emptyList(),
    val query: String = "",
    val isLoading: Boolean = true,
    val message: String? = null,
    val error: String? = null
)

@HiltViewModel
class BookmarkViewModel @Inject constructor(
    private val bookmarkRepository: BookmarkRepository,
    private val importExportUseCase: BookmarkImportExportUseCase
) : ViewModel() {

    companion object {
        private const val TAG = "BookmarkViewModel"
    }

    private val _uiState = MutableStateFlow(BookmarkUiState())
    val uiState: StateFlow<BookmarkUiState> = _uiState.asStateFlow()

    init {
        observeBookmarks()
    }

    private fun observeBookmarks() {
        viewModelScope.launch {
            bookmarkRepository.getAllBookmarks().collect { list ->
                _uiState.update { current ->
                    current.copy(
                        bookmarks = list,
                        visibleBookmarks = applyFilter(list, current.query),
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onQueryChanged(query: String) {
        _uiState.update { current ->
            current.copy(
                query = query,
                visibleBookmarks = applyFilter(current.bookmarks, query)
            )
        }
    }

    fun deleteBookmark(bookmark: Bookmark) {
        viewModelScope.launch {
            try {
                bookmarkRepository.removeBookmark(bookmark.id)
            } catch (e: Exception) {
                Log.e(TAG, "Delete bookmark failed", e)
                _uiState.update { it.copy(error = e.message ?: "Delete failed") }
            }
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            try {
                bookmarkRepository.clearAllBookmarks()
                _uiState.update { it.copy(message = "All bookmarks cleared") }
            } catch (e: Exception) {
                Log.e(TAG, "Clear all failed", e)
                _uiState.update { it.copy(error = e.message ?: "Clear failed") }
            }
        }
    }

    fun exportToJson(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = importExportUseCase.exportToJson()
            result.onSuccess { _uiState.update { it.copy(message = "Exported as JSON") } }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message ?: "Export failed") }
                }
            onResult(result)
        }
    }

    fun exportToHtml(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = importExportUseCase.exportToHtml()
            result.onSuccess { _uiState.update { it.copy(message = "Exported as HTML") } }
                .onFailure { e ->
                    _uiState.update { it.copy(error = e.message ?: "Export failed") }
                }
            onResult(result)
        }
    }

    fun importFromUri(uri: Uri, isHtml: Boolean) {
        viewModelScope.launch {
            val result = if (isHtml) {
                importExportUseCase.importFromHtml(uri)
            } else {
                importExportUseCase.importFromJson(uri)
            }
            result.onSuccess { count ->
                _uiState.update { it.copy(message = "Imported $count bookmarks") }
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.message ?: "Import failed") }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun applyFilter(list: List<Bookmark>, query: String): List<Bookmark> {
        if (query.isBlank()) return list
        val q = query.trim().lowercase()
        return list.filter {
            it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
        }
    }
}
