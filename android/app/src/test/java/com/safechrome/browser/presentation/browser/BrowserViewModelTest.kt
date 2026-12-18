package com.safechrome.browser.presentation.browser

import com.safechrome.browser.domain.model.Bookmark
import com.safechrome.browser.domain.model.HistoryEntry
import com.safechrome.browser.domain.repository.BookmarkRepository
import com.safechrome.browser.domain.repository.HistoryRepository
import com.safechrome.browser.security.SecurityPolicyManager
import com.safechrome.browser.utils.PreferencesManager
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

class BrowserViewModelTest {

    @Mock
    private lateinit var bookmarkRepository: BookmarkRepository

    @Mock
    private lateinit var historyRepository: HistoryRepository

    @Mock
    private lateinit var securityManager: SecurityPolicyManager

    @Mock
    private lateinit var preferencesManager: PreferencesManager

    private lateinit var viewModel: BrowserViewModel

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        `when`(bookmarkRepository.getAllBookmarks()).thenReturn(flowOf(emptyList()))
        `when`(historyRepository.getHistory(50)).thenReturn(flowOf(emptyList()))
        `when`(preferencesManager.homeUrl).thenReturn("https://www.google.com")

        viewModel = BrowserViewModel(
            bookmarkRepository = bookmarkRepository,
            historyRepository = historyRepository,
            securityManager = securityManager,
            preferencesManager = preferencesManager
        )
    }

    @Test
    fun `processUrl adds https prefix for domain-like input`() {
        val result = viewModel.processUrl("www.google.com")
        assertEquals("https://www.google.com", result)
    }

    @Test
    fun `processUrl adds https prefix for domain without www`() {
        val result = viewModel.processUrl("google.com")
        assertEquals("https://google.com", result)
    }

    @Test
    fun `processUrl creates search URL for non-domain input`() {
        val result = viewModel.processUrl("hello world")
        assertEquals("https://www.google.com/search?q=hello+world", result)
    }

    @Test
    fun `processUrl does not modify URL with scheme`() {
        val result = viewModel.processUrl("https://www.google.com")
        assertEquals("https://www.google.com", result)
    }

    @Test
    fun `processUrl handles http scheme`() {
        val result = viewModel.processUrl("http://example.com")
        assertEquals("http://example.com", result)
    }

    @Test
    fun `processUrl trims whitespace`() {
        val result = viewModel.processUrl("  google.com  ")
        assertEquals("https://google.com", result)
    }

    @Test
    fun `isValidUrl delegates to securityManager`() {
        `when`(securityManager.isValidUrl("https://google.com")).thenReturn(true)
        assertTrue(viewModel.isValidUrl("https://google.com"))

        `when`(securityManager.isValidUrl("ftp://bad.com")).thenReturn(false)
        assertFalse(viewModel.isValidUrl("ftp://bad.com"))
    }

    @Test
    fun `shouldBlockUrl delegates to securityManager`() {
        `when`(securityManager.shouldBlock("https://ads.doubleclick.net")).thenReturn(true)
        assertTrue(viewModel.shouldBlockUrl("https://ads.doubleclick.net"))

        `when`(securityManager.shouldBlock("https://google.com")).thenReturn(false)
        assertFalse(viewModel.shouldBlockUrl("https://google.com"))
    }

    @Test
    fun `getHttpsUrl delegates to securityManager`() {
        `when`(securityManager.getHTTPSUrl("http://example.com")).thenReturn("https://example.com")
        assertEquals("https://example.com", viewModel.getHttpsUrl("http://example.com"))
    }

    @Test
    fun `homeUrl returns preferences homeUrl`() {
        assertEquals("https://www.google.com", viewModel.homeUrl)
    }

    @Test
    fun `onPageStarted updates currentUrl`() {
        viewModel.onPageStarted("https://google.com", "Google")
        assertEquals("https://google.com", viewModel.uiState.value.currentUrl)
    }

    @Test
    fun `onPageFinished updates isLoading to false`() {
        viewModel.onPageStarted("https://google.com", "Google")
        viewModel.onPageFinished("https://google.com", "Google")
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `onProgressChanged updates progress`() {
        viewModel.onProgressChanged(50)
        assertEquals(50, viewModel.uiState.value.progress)
    }

    @Test
    fun `onNavigationStateChanged updates canGoBack and canGoForward`() {
        viewModel.onNavigationStateChanged(true, false)
        assertTrue(viewModel.uiState.value.canGoBack)
        assertFalse(viewModel.uiState.value.canGoForward)
    }

    @Test
    fun `onVideoDetected updates hasVideo`() {
        viewModel.onVideoDetected(true)
        assertTrue(viewModel.uiState.value.hasVideo)
    }

    @Test
    fun `setError sets error message`() {
        viewModel.setError("Test error")
        assertEquals("Test error", viewModel.uiState.value.error)
    }

    @Test
    fun `clearError clears error message`() {
        viewModel.setError("Test error")
        viewModel.clearError()
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `enterReadingMode updates showReadingMode`() {
        val article = com.safechrome.browser.domain.model.ArticleContent(
            title = "Test Article",
            author = "Author",
            content = "Content that is long enough to pass validation checks in the reading mode display. This needs to be at least a few words long.",
            url = "https://example.com",
            imageUrl = null,
            articleImages = emptyList(),
            estimatedReadTime = 5,
            videoUrl = null
        )
        viewModel.enterReadingMode(article)
        assertTrue(viewModel.uiState.value.showReadingMode)
        assertEquals("Test Article", viewModel.uiState.value.readingArticle?.title)
    }

    @Test
    fun `exitReadingMode clears reading mode`() {
        val article = com.safechrome.browser.domain.model.ArticleContent(
            title = "Test",
            author = null,
            content = "Content",
            url = "https://example.com",
            imageUrl = null,
            articleImages = emptyList(),
            estimatedReadTime = 1,
            videoUrl = null
        )
        viewModel.enterReadingMode(article)
        viewModel.exitReadingMode()
        assertFalse(viewModel.uiState.value.showReadingMode)
        assertNull(viewModel.uiState.value.readingArticle)
    }
}
