package com.safechrome.browser.domain.model

data class DownloadTask(
    val id: Long = 0,
    val url: String,
    val fileName: String,
    val totalBytes: Long = 0,
    val downloadedBytes: Long = 0,
    val status: DownloadStatus = DownloadStatus.PENDING,
    val startTime: Long = System.currentTimeMillis(),
    val filePath: String? = null
)

enum class DownloadStatus {
    PENDING,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}
