package com.safechrome.browser.data.repository

import com.safechrome.browser.data.local.DownloadDao
import com.safechrome.browser.data.local.DownloadEntity
import com.safechrome.browser.domain.model.DownloadStatus
import com.safechrome.browser.domain.model.DownloadTask
import com.safechrome.browser.domain.repository.DownloadRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadRepositoryImpl @Inject constructor(
    private val downloadDao: DownloadDao
) : DownloadRepository {

    override fun getAllDownloads(): Flow<List<DownloadTask>> {
        return downloadDao.getAllDownloads().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getDownload(id: Long): Flow<DownloadTask?> {
        return downloadDao.getDownload(id).map { it?.toDomain() }
    }

    override suspend fun addDownload(task: DownloadTask): Long {
        return downloadDao.insert(task.toEntity())
    }

    override suspend fun updateDownload(task: DownloadTask) {
        downloadDao.update(task.toEntity())
    }

    override suspend fun deleteDownload(id: Long) {
        downloadDao.deleteById(id)
    }

    override suspend fun deleteDownloadByUrl(url: String) {
        downloadDao.deleteByUrl(url)
    }

    override suspend fun clearCompletedDownloads() {
        downloadDao.deleteCompleted()
    }

    private fun DownloadEntity.toDomain() = DownloadTask(
        id = id,
        url = url,
        fileName = fileName,
        totalBytes = totalBytes,
        downloadedBytes = downloadedBytes,
        status = DownloadStatus.valueOf(status),
        startTime = startTime,
        filePath = filePath
    )

    private fun DownloadTask.toEntity() = DownloadEntity(
        id = id,
        url = url,
        fileName = fileName,
        totalBytes = totalBytes,
        downloadedBytes = downloadedBytes,
        status = status.name,
        startTime = startTime,
        filePath = filePath
    )
}
