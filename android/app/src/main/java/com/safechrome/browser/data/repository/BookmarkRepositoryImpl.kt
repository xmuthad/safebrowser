package com.safechrome.browser.data.repository

import com.safechrome.browser.data.local.BookmarkDao
import com.safechrome.browser.data.local.BookmarkEntity
import com.safechrome.browser.domain.model.Bookmark
import com.safechrome.browser.domain.repository.BookmarkRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookmarkRepositoryImpl @Inject constructor(
    private val bookmarkDao: BookmarkDao
) : BookmarkRepository {

    override fun getAllBookmarks(): Flow<List<Bookmark>> {
        return bookmarkDao.getAllBookmarks().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getRecentBookmarks(limit: Int): Flow<List<Bookmark>> {
        return bookmarkDao.getRecentBookmarks(limit).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun addBookmark(bookmark: Bookmark) {
        bookmarkDao.insert(bookmark.toEntity())
    }

    override suspend fun removeBookmark(id: Long) {
        bookmarkDao.deleteById(id)
    }

    override suspend fun removeBookmarkByUrl(url: String) {
        bookmarkDao.deleteByUrl(url)
    }

    override suspend fun isBookmarked(url: String): Boolean {
        return bookmarkDao.isBookmarked(url)
    }

    override suspend fun searchBookmarks(query: String): List<Bookmark> {
        return bookmarkDao.searchBookmarks(query).map { it.toDomain() }
    }

    override suspend fun clearAllBookmarks() {
        bookmarkDao.deleteAll()
    }

    private fun BookmarkEntity.toDomain() = Bookmark(
        id = id,
        url = url,
        title = title,
        dateAdded = dateAdded,
        favicon = favicon
    )

    private fun Bookmark.toEntity() = BookmarkEntity(
        id = id,
        url = url,
        title = title,
        dateAdded = dateAdded,
        favicon = favicon
    )
}
