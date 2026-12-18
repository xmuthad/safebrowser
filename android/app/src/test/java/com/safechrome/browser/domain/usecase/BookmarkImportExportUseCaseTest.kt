package com.safechrome.browser.domain.usecase

import com.safechrome.browser.domain.model.Bookmark
import com.safechrome.browser.domain.repository.BookmarkRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

class BookmarkImportExportUseCaseTest {

    @Mock
    private lateinit var bookmarkRepository: BookmarkRepository

    private lateinit var useCase: BookmarkImportExportUseCase

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        val context = org.mockito.Mockito.mock(android.content.Context::class.java)
        useCase = BookmarkImportExportUseCase(context, bookmarkRepository)
    }

    @Test
    fun `exportToJson returns valid JSON`() = runTest {
        val bookmarks = listOf(
            Bookmark(id = 1, url = "https://google.com", title = "Google", dateAdded = 1000L),
            Bookmark(id = 2, url = "https://github.com", title = "GitHub", dateAdded = 2000L)
        )
        `when`(bookmarkRepository.getAllBookmarks()).thenReturn(flowOf(bookmarks))

        val result = useCase.exportToJson()

        assertTrue(result.isSuccess)
        val json = result.getOrNull()!!
        assertTrue(json.contains("Google"))
        assertTrue(json.contains("https://google.com"))
        assertTrue(json.contains("GitHub"))
        assertTrue(json.contains("https://github.com"))
    }

    @Test
    fun `exportToJson returns empty array for no bookmarks`() = runTest {
        `when`(bookmarkRepository.getAllBookmarks()).thenReturn(flowOf(emptyList()))

        val result = useCase.exportToJson()

        assertTrue(result.isSuccess)
        val json = result.getOrNull()!!
        assertEquals("[]", json.replace("\\s".toRegex(), ""))
    }

    @Test
    fun `exportToHtml returns valid HTML document`() = runTest {
        val bookmarks = listOf(
            Bookmark(id = 1, url = "https://google.com", title = "Google", dateAdded = 1000L)
        )
        `when`(bookmarkRepository.getAllBookmarks()).thenReturn(flowOf(bookmarks))

        val result = useCase.exportToHtml()

        assertTrue(result.isSuccess)
        val html = result.getOrNull()!!
        assertTrue(html.contains("<!DOCTYPE NETSCAPE-Bookmark-file-1>"))
        assertTrue(html.contains("https://google.com"))
        assertTrue(html.contains("Google"))
    }

    @Test
    fun `exportToHtml escapes special characters in title`() = runTest {
        val bookmarks = listOf(
            Bookmark(id = 1, url = "https://example.com", title = "Test & <Code>", dateAdded = 1000L)
        )
        `when`(bookmarkRepository.getAllBookmarks()).thenReturn(flowOf(bookmarks))

        val result = useCase.exportToHtml()

        assertTrue(result.isSuccess)
        val html = result.getOrNull()!!
        assertTrue(html.contains("Test &amp; &lt;Code&gt;"))
        assertFalse(html.contains("Test & <Code>"))
    }

    @Test
    fun `parseHtmlBookmarks correctly parses bookmark HTML`() = runTest {
        val html = """
            <!DOCTYPE NETSCAPE-Bookmark-file-1>
            <DL><p>
            <DT><A HREF="https://google.com" ADD_DATE="1000">Google</A>
            <DT><A HREF="https://github.com" ADD_DATE="2000">GitHub</A>
            </DL><p>
        """.trimIndent()

        val method = BookmarkImportExportUseCase::class.java.getDeclaredMethod(
            "parseHtmlBookmarks", String::class.java
        )
        method.isAccessible = true
        val count = method.invoke(useCase, html) as Int

        assertEquals(2, count)
        verify(bookmarkRepository, times(2)).addBookmark(any())
    }

    @Test
    fun `parseHtmlBookmarks ignores non-http URLs`() = runTest {
        val html = """
            <DL><p>
            <DT><A HREF="javascript:alert(1)" ADD_DATE="1000">Bad</A>
            <DT><A HREF="https://google.com" ADD_DATE="2000">Good</A>
            </DL><p>
        """.trimIndent()

        val method = BookmarkImportExportUseCase::class.java.getDeclaredMethod(
            "parseHtmlBookmarks", String::class.java
        )
        method.isAccessible = true
        val count = method.invoke(useCase, html) as Int

        assertEquals(1, count)
        verify(bookmarkRepository, times(1)).addBookmark(any())
    }
}
