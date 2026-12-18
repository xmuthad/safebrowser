package com.safechrome.browser.domain.repository

import com.safechrome.browser.domain.model.Bookmark
import kotlinx.coroutines.flow.Flow

interface BookmarkRepository {
    fun getAllBookmarks(): Flow<List<Bookmark>>
    fun getRecentBookmarks(limit: Int = 5): Flow<List<Bookmark>>
    suspend fun addBookmark(bookmark: Bookmark)
    suspend fun removeBookmark(id: Long)
    suspend fun removeBookmarkByUrl(url: String)
    suspend fun isBookmarked(url: String): Boolean
    suspend fun searchBookmarks(query: String): List<Bookmark>
    suspend fun clearAllBookmarks()
}
