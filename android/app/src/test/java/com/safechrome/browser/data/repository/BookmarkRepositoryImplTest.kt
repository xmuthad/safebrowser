package com.safechrome.browser.data.repository

import com.safechrome.browser.data.local.BookmarkDao
import com.safechrome.browser.data.local.BookmarkEntity
import com.safechrome.browser.domain.model.Bookmark
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

class BookmarkRepositoryImplTest {

    @Mock
    private lateinit var bookmarkDao: BookmarkDao

    private lateinit var repository: BookmarkRepositoryImpl

    private val testBookmarks = listOf(
        BookmarkEntity(id = 1, url = "https://google.com", title = "Google", dateAdded = 1000L),
        BookmarkEntity(id = 2, url = "https://github.com", title = "GitHub", dateAdded = 2000L)
    )

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        repository = BookmarkRepositoryImpl(bookmarkDao)
    }

    @Test
    fun `getAllBookmarks returns mapped domain models`() = runTest {
        `when`(bookmarkDao.getAllBookmarks()).thenReturn(flowOf(testBookmarks))

        val result = repository.getAllBookmarks().first()

        assertEquals(2, result.size)
        assertEquals("Google", result[0].title)
        assertEquals("https://google.com", result[0].url)
        assertEquals("GitHub", result[1].title)
    }

    @Test
    fun `getAllBookmarks returns empty list when no bookmarks`() = runTest {
        `when`(bookmarkDao.getAllBookmarks()).thenReturn(flowOf(emptyList()))

        val result = repository.getAllBookmarks().first()

        assertTrue(result.isEmpty())
    }

    @Test
    fun `addBookmark inserts entity`() = runTest {
        val bookmark = Bookmark(url = "https://example.com", title = "Example")
        repository.addBookmark(bookmark)

        verify(bookmarkDao).insert(argThat { entity ->
            entity.url == "https://example.com" && entity.title == "Example"
        })
    }

    @Test
    fun `removeBookmark deletes by id`() = runTest {
        repository.removeBookmark(42L)
        verify(bookmarkDao).deleteById(42L)
    }

    @Test
    fun `removeBookmarkByUrl deletes by url`() = runTest {
        repository.removeBookmarkByUrl("https://example.com")
        verify(bookmarkDao).deleteByUrl("https://example.com")
    }

    @Test
    fun `isBookmarked returns true when bookmark exists`() = runTest {
        `when`(bookmarkDao.isBookmarked("https://google.com")).thenReturn(true)

        val result = repository.isBookmarked("https://google.com")
        assertTrue(result)
    }

    @Test
    fun `isBookmarked returns false when bookmark does not exist`() = runTest {
        `when`(bookmarkDao.isBookmarked("https://unknown.com")).thenReturn(false)

        val result = repository.isBookmarked("https://unknown.com")
        assertFalse(result)
    }

    @Test
    fun `searchBookmarks returns matching results`() = runTest {
        `when`(bookmarkDao.searchBookmarks("google")).thenReturn(listOf(testBookmarks[0]))

        val result = repository.searchBookmarks("google")

        assertEquals(1, result.size)
        assertEquals("Google", result[0].title)
    }

    @Test
    fun `clearAllBookmarks deletes all`() = runTest {
        repository.clearAllBookmarks()
        verify(bookmarkDao).deleteAll()
    }

    @Test
    fun `getRecentBookmarks limits results`() = runTest {
        `when`(bookmarkDao.getRecentBookmarks(5)).thenReturn(flowOf(testBookmarks))

        val result = repository.getRecentBookmarks(5).first()

        assertEquals(2, result.size)
    }
}
