package com.safechrome.browser.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.safechrome.browser.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

@AndroidEntryPoint
class DownloadService : Service() {

    companion object {
        private const val TAG = "DownloadService"
        private const val BUFFER_SIZE = 8192
        const val EXTRA_URL = "extra_url"
        const val EXTRA_FILENAME = "extra_filename"
        const val CHANNEL_ID = "download_channel"
        const val NOTIFICATION_ID = 1
        const val COMPLETE_NOTIFICATION_ID = 2
        const val ERROR_NOTIFICATION_ID = 3
    }

    @Inject
    lateinit var okHttpClient: OkHttpClient

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val activeDownloads = mutableMapOf<String, Job>()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        Log.d(TAG, "DownloadService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val url = intent?.getStringExtra(EXTRA_URL)
        val fileName = intent?.getStringExtra(EXTRA_FILENAME) ?: "download_${System.currentTimeMillis()}"

        if (url.isNullOrBlank()) {
            Log.e(TAG, "Invalid URL provided")
            stopSelf()
            return START_NOT_STICKY
        }

        if (!isValidHttpUrl(url)) {
            Log.e(TAG, "URL validation failed: $url")
            stopSelf()
            return START_NOT_STICKY
        }

        Log.d(TAG, "Starting download: $url")
        startForeground(NOTIFICATION_ID, createNotification("Downloading...", 0))
        startDownload(url, fileName)

        return START_NOT_STICKY
    }

    private fun isValidHttpUrl(url: String): Boolean {
        return try {
            val uri = android.net.Uri.parse(url)
            val scheme = uri.scheme?.lowercase()
            scheme == "http" || scheme == "https"
        } catch (e: Exception) {
            Log.e(TAG, "URL parse error: ${e.message}")
            false
        }
    }

    private fun startDownload(url: String, fileName: String) {
        val job = serviceScope.launch {
            try {
                Log.d(TAG, "Fetching: $url")
                val request = Request.Builder()
                    .url(url)
                    .build()

                val response = okHttpClient.newCall(request).execute()

                if (!response.isSuccessful) {
                    Log.e(TAG, "HTTP error: ${response.code}")
                    stopSelf()
                    return@launch
                }

                val body = response.body ?: run {
                    Log.e(TAG, "Empty response body")
                    stopSelf()
                    return@launch
                }

                val downloadsDir = File(getExternalFilesDir(null), "Downloads").apply { mkdirs() }
                val file = File(downloadsDir, sanitizeFileName(fileName))
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L

                Log.d(TAG, "Total size: $totalBytes bytes")

                body.byteStream().use { input ->
                    FileOutputStream(file).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        var bytesRead: Int

                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead

                            val progress = if (totalBytes > 0) {
                                ((downloadedBytes * 100) / totalBytes).toInt()
                            } else {
                                0
                            }

                            updateNotification("Downloading: ${file.name}", progress)
                        }
                    }
                }

                Log.d(TAG, "Download complete: ${file.absolutePath}")
                showCompleteNotification(file.name)
            } catch (e: Exception) {
                Log.e(TAG, "Download failed: ${e.message}", e)
                showErrorNotification("Download failed: ${e.message}")
            } finally {
                stopSelf()
            }
        }

        activeDownloads[url] = job
    }

    fun cancelDownload(url: String) {
        activeDownloads[url]?.cancel()
        activeDownloads.remove(url)
        Log.d(TAG, "Download cancelled: $url")
        if (activeDownloads.isEmpty()) {
            stopSelf()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Download notifications"
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(text: String, progress: Int): android.app.Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SafeBrowser")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setProgress(100, progress, progress == 0)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String, progress: Int) {
        val notification = createNotification(text, progress)
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun showCompleteNotification(fileName: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Download Complete")
            .setContentText(fileName)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(COMPLETE_NOTIFICATION_ID, notification)
    }

    private fun showErrorNotification(message: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Download Failed")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(ERROR_NOTIFICATION_ID, notification)
    }

    private fun sanitizeFileName(fileName: String): String {
        var sanitized = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        if (sanitized.isEmpty() || sanitized == "_") {
            sanitized = "download_${System.currentTimeMillis()}"
        }
        if (!sanitized.contains(".")) {
            sanitized += ".mp4"
        }
        return sanitized
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        Log.d(TAG, "DownloadService destroyed")
    }
}
