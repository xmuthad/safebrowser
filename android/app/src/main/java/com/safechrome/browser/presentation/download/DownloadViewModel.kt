package com.safechrome.browser.presentation.download

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safechrome.browser.domain.model.DownloadStatus
import com.safechrome.browser.domain.model.DownloadTask
import com.safechrome.browser.domain.repository.DownloadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DownloadUiState(
    val downloads: List<DownloadTask> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class DownloadViewModel @Inject constructor(
    private val downloadRepository: DownloadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DownloadUiState())
    val uiState: StateFlow<DownloadUiState> = _uiState.asStateFlow()

    init {
        loadDownloads()
    }

    private fun loadDownloads() {
        viewModelScope.launch {
            downloadRepository.getAllDownloads().collect { downloads ->
                _uiState.update { it.copy(downloads = downloads, isLoading = false) }
            }
        }
    }

    fun deleteDownload(download: DownloadTask) {
        viewModelScope.launch {
            try {
                downloadRepository.deleteDownload(download.id)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Failed to delete: ${e.message}") }
            }
        }
    }

    fun clearCompletedDownloads() {
        viewModelScope.launch {
            try {
                downloadRepository.clearCompletedDownloads()
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Failed to clear: ${e.message}") }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
