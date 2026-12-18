package com.safechrome.browser.domain.usecase

import android.content.Context
import android.net.Uri
import android.util.Log
import com.safechrome.browser.domain.model.Bookmark
import com.safechrome.browser.domain.repository.BookmarkRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookmarkImportExportUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bookmarkRepository: BookmarkRepository
) {
    companion object {
        private const val TAG = "BookmarkImportExport"
    }

    suspend fun exportToJson(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bookmarks = bookmarkRepository.getAllBookmarks().first()
            val jsonArray = JSONArray()

            bookmarks.forEach { bookmark ->
                val jsonObject = JSONObject().apply {
                    put("url", bookmark.url)
                    put("title", bookmark.title)
                    put("dateAdded", bookmark.dateAdded)
                }
                jsonArray.put(jsonObject)
            }

            val jsonString = jsonArray.toString(2)
            Log.d(TAG, "Exported ${bookmarks.size} bookmarks")
            Result.success(jsonString)
        } catch (e: Exception) {
            Log.e(TAG, "Export failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun importFromJson(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("Cannot open file"))

            val reader = BufferedReader(InputStreamReader(inputStream))
            val content = reader.readText()
            reader.close()

            val jsonArray = JSONArray(content)
            var importedCount = 0

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val bookmark = Bookmark(
                    url = obj.getString("url"),
                    title = obj.getString("title"),
                    dateAdded = obj.optLong("dateAdded", System.currentTimeMillis())
                )
                bookmarkRepository.addBookmark(bookmark)
                importedCount++
            }

            Log.d(TAG, "Imported $importedCount bookmarks")
            Result.success(importedCount)
        } catch (e: Exception) {
            Log.e(TAG, "Import failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun exportToHtml(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bookmarks = bookmarkRepository.getAllBookmarks().first()
            val html = buildHtmlDocument(bookmarks)

            Log.d(TAG, "Exported ${bookmarks.size} bookmarks to HTML")
            Result.success(html)
        } catch (e: Exception) {
            Log.e(TAG, "HTML export failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun importFromHtml(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(Exception("Cannot open file"))

            val reader = BufferedReader(InputStreamReader(inputStream))
            val content = reader.readText()
            reader.close()

            val importedCount = parseHtmlBookmarks(content)

            Log.d(TAG, "Imported $importedCount bookmarks from HTML")
            Result.success(importedCount)
        } catch (e: Exception) {
            Log.e(TAG, "HTML import failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun buildHtmlDocument(bookmarks: List<Bookmark>): String {
        val sb = StringBuilder()
        sb.appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        sb.appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        sb.appendLine("<TITLE>SafeBrowser Bookmarks</TITLE>")
        sb.appendLine("<H1>SafeBrowser Bookmarks</H1>")
        sb.appendLine("<DL><p>")

        bookmarks.forEach { bookmark ->
            sb.appendLine("    <DT><A HREF=\"${escapeHtml(bookmark.url)}\" ADD_DATE=\"${bookmark.dateAdded}\">${escapeHtml(bookmark.title)}</A>")
        }

        sb.appendLine("</DL><p>")
        return sb.toString()
    }

    private suspend fun parseHtmlBookmarks(html: String): Int {
        val pattern = Regex("<A\\s+HREF=\"([^\"]+)\"[^>]*>([^<]+)</A>")
        var count = 0

        pattern.findAll(html).forEach { match ->
            val url = match.groupValues[1]
            val title = match.groupValues[2].trim()

            if (url.startsWith("http://") || url.startsWith("https://")) {
                val bookmark = Bookmark(
                    url = url,
                    title = title.ifEmpty { url }
                )
                bookmarkRepository.addBookmark(bookmark)
                count++
            }
        }

        return count
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
