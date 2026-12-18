package com.safechrome.browser.domain.repository

import com.safechrome.browser.domain.model.DownloadTask
import kotlinx.coroutines.flow.Flow

interface DownloadRepository {
    fun getAllDownloads(): Flow<List<DownloadTask>>
    fun getDownload(id: Long): Flow<DownloadTask?>
    suspend fun addDownload(task: DownloadTask): Long
    suspend fun updateDownload(task: DownloadTask)
    suspend fun deleteDownload(id: Long)
    suspend fun deleteDownloadByUrl(url: String)
    suspend fun clearCompletedDownloads()
}
