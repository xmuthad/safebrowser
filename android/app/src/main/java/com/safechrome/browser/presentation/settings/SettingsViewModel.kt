package com.safechrome.browser.presentation.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safechrome.browser.domain.repository.BookmarkRepository
import com.safechrome.browser.domain.repository.HistoryRepository
import com.safechrome.browser.security.SecurityPolicyManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val forceHttps: Boolean = true,
    val blockAds: Boolean = true,
    val blockTrackers: Boolean = true,
    val blockMalicious: Boolean = true,
    val privateBrowsing: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val securityManager: SecurityPolicyManager,
    private val bookmarkRepository: BookmarkRepository,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    companion object {
        private const val TAG = "SettingsViewModel"
    }

    private val _uiState = MutableStateFlow(loadSettings())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        Log.d(TAG, "SettingsViewModel initialized")
    }

    private fun loadSettings(): SettingsUiState {
        Log.d(TAG, "Loading settings")
        return SettingsUiState(
            forceHttps = securityManager.forceHTTPS,
            blockAds = securityManager.blockAds,
            blockTrackers = securityManager.blockTrackers,
            blockMalicious = securityManager.blockMaliciousSites,
            privateBrowsing = securityManager.privateBrowsing
        )
    }

    fun setForceHttps(enabled: Boolean) {
        Log.d(TAG, "Setting forceHttps to: $enabled")
        securityManager.forceHTTPS = enabled
        _uiState.update { it.copy(forceHttps = enabled) }
    }

    fun setBlockAds(enabled: Boolean) {
        Log.d(TAG, "Setting blockAds to: $enabled")
        securityManager.blockAds = enabled
        _uiState.update { it.copy(blockAds = enabled) }
    }

    fun setBlockTrackers(enabled: Boolean) {
        Log.d(TAG, "Setting blockTrackers to: $enabled")
        securityManager.blockTrackers = enabled
        _uiState.update { it.copy(blockTrackers = enabled) }
    }

    fun setBlockMalicious(enabled: Boolean) {
        Log.d(TAG, "Setting blockMalicious to: $enabled")
        securityManager.blockMaliciousSites = enabled
        _uiState.update { it.copy(blockMalicious = enabled) }
    }

    fun setPrivateBrowsing(enabled: Boolean) {
        Log.d(TAG, "Setting privateBrowsing to: $enabled")
        securityManager.privateBrowsing = enabled
        _uiState.update { it.copy(privateBrowsing = enabled) }
    }

    fun clearBrowsingData() {
        Log.d(TAG, "Clearing all browsing data")
        viewModelScope.launch {
            securityManager.clearBrowsingData()
            historyRepository.clearHistory()
            Log.d(TAG, "Browsing data cleared")
        }
    }

    fun clearHistory() {
        Log.d(TAG, "Clearing history")
        viewModelScope.launch {
            historyRepository.clearHistory()
            Log.d(TAG, "History cleared")
        }
    }

    fun clearBookmarks() {
        Log.d(TAG, "Clearing bookmarks")
        viewModelScope.launch {
            bookmarkRepository.clearAllBookmarks()
            Log.d(TAG, "Bookmarks cleared")
        }
    }

    fun clearDownloads() {
        Log.d(TAG, "Clearing downloads")
    }
}
