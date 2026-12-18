package com.safechrome.browser.presentation.browser

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safechrome.browser.domain.model.*
import com.safechrome.browser.domain.repository.BookmarkRepository
import com.safechrome.browser.domain.repository.HistoryRepository
import com.safechrome.browser.security.SecurityPolicyManager
import com.safechrome.browser.utils.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BrowserUiState(
    val currentUrl: String = "",
    val currentTitle: String = "",
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val hasVideo: Boolean = false,
    val isBookmarked: Boolean = false,
    val showReadingMode: Boolean = false,
    val readingArticle: ArticleContent? = null,
    val error: String? = null,
    val bookmarks: List<Bookmark> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val downloads: List<DownloadTask> = emptyList()
)

@HiltViewModel
class BrowserViewModel @Inject constructor(
    private val bookmarkRepository: BookmarkRepository,
    private val historyRepository: HistoryRepository,
    private val securityManager: SecurityPolicyManager,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    companion object {
        private const val TAG = "BrowserViewModel"
    }

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    val homeUrl: String
        get() = preferencesManager.homeUrl

    private val _navigationEvent = MutableSharedFlow<String>()
    val navigationEvent: SharedFlow<String> = _navigationEvent.asSharedFlow()

    init {
        loadBookmarks()
        loadHistory()
        Log.d(TAG, "BrowserViewModel initialized with homeUrl: $homeUrl")
    }

    private fun loadBookmarks() {
        viewModelScope.launch {
            bookmarkRepository.getAllBookmarks().collect { bookmarks ->
                _uiState.update { it.copy(bookmarks = bookmarks) }
            }
        }
    }

    private fun loadHistory() {
        viewModelScope.launch {
            historyRepository.getHistory(50).collect { history ->
                _uiState.update { it.copy(history = history) }
            }
        }
    }

    fun onPageStarted(url: String?, title: String?) {
        _uiState.update {
            it.copy(
                currentUrl = url ?: "",
                currentTitle = title ?: "",
                isLoading = true
            )
        }
        checkBookmarkStatus(url)
    }

    fun onPageFinished(url: String?, title: String?) {
        _uiState.update {
            it.copy(
                currentUrl = url ?: "",
                currentTitle = title ?: "",
                isLoading = false
            )
        }

        url?.let {
            viewModelScope.launch {
                historyRepository.addEntry(
                    HistoryEntry(
                        url = it,
                        title = title ?: url
                    )
                )
            }
        }
        checkBookmarkStatus(url)
    }

    fun onProgressChanged(progress: Int) {
        _uiState.update { it.copy(progress = progress) }
    }

    fun onNavigationStateChanged(canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update {
            it.copy(canGoBack = canGoBack, canGoForward = canGoForward)
        }
    }

    fun onVideoDetected(hasVideo: Boolean) {
        _uiState.update { it.copy(hasVideo = hasVideo) }
    }

    fun processUrl(input: String): String {
        var processedUrl = input.trim()

        if (!processedUrl.contains("://")) {
            processedUrl = when {
                processedUrl.contains(".") && !processedUrl.contains(" ") -> "https://$processedUrl"
                else -> {
                    val query = processedUrl.replace(" ", "+")
                    "https://www.google.com/search?q=$query"
                }
            }
        }

        return processedUrl
    }

    fun shouldBlockUrl(url: String): Boolean {
        return securityManager.shouldBlock(url)
    }

    fun getHttpsUrl(httpUrl: String): String? {
        return securityManager.getHTTPSUrl(httpUrl)
    }

    fun isValidUrl(url: String): Boolean {
        return securityManager.isValidUrl(url)
    }

    fun toggleBookmark() {
        val url = _uiState.value.currentUrl
        if (url.isEmpty()) return

        viewModelScope.launch {
            if (_uiState.value.isBookmarked) {
                bookmarkRepository.removeBookmarkByUrl(url)
            } else {
                bookmarkRepository.addBookmark(
                    Bookmark(
                        url = url,
                        title = _uiState.value.currentTitle.ifEmpty { url }
                    )
                )
            }
        }
    }

    private fun checkBookmarkStatus(url: String?) {
        if (url.isNullOrEmpty()) {
            _uiState.update { it.copy(isBookmarked = false) }
            return
        }

        viewModelScope.launch {
            val isBookmarked = bookmarkRepository.isBookmarked(url)
            _uiState.update { it.copy(isBookmarked = isBookmarked) }
        }
    }

    fun enterReadingMode(article: ArticleContent) {
        _uiState.update {
            it.copy(
                showReadingMode = true,
                readingArticle = article
            )
        }
    }

    fun exitReadingMode() {
        _uiState.update {
            it.copy(
                showReadingMode = false,
                readingArticle = null
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun setError(message: String) {
        _uiState.update { it.copy(error = message) }
    }

    fun deleteHistory(entry: HistoryEntry) {
        viewModelScope.launch {
            historyRepository.deleteEntry(entry.id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.clearHistory()
        }
    }

    fun deleteBookmark(bookmark: Bookmark) {
        viewModelScope.launch {
            bookmarkRepository.removeBookmark(bookmark.id)
        }
    }

    fun clearAllBookmarks() {
        viewModelScope.launch {
            bookmarkRepository.clearAllBookmarks()
        }
    }
}
