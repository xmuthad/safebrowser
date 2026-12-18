package com.safechrome.browser.presentation.bookmark

import com.safechrome.browser.domain.model.Bookmark
import com.safechrome.browser.domain.repository.BookmarkRepository
import com.safechrome.browser.domain.usecase.BookmarkImportExportUseCase
import com.safechrome.browser.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations

@OptIn(ExperimentalCoroutinesApi::class)
class BookmarkViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Mock
    private lateinit var bookmarkRepository: BookmarkRepository

    @Mock
    private lateinit var importExportUseCase: BookmarkImportExportUseCase

    private val sample = listOf(
        Bookmark(id = 1, url = "https://example.com", title = "Example", dateAdded = 1L),
        Bookmark(id = 2, url = "https://news.google.com", title = "Google News", dateAdded = 2L),
        Bookmark(id = 3, url = "https://github.com/user/repo", title = "Repo", dateAdded = 3L)
    )

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        `when`(bookmarkRepository.getAllBookmarks()).thenReturn(flowOf(sample))
    }

    private fun createViewModel(): BookmarkViewModel {
        return BookmarkViewModel(bookmarkRepository, importExportUseCase)
    }

    @Test
    fun `init loads bookmarks into uiState`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(3, vm.uiState.value.bookmarks.size)
        assertEquals(3, vm.uiState.value.visibleBookmarks.size)
        assertEquals(false, vm.uiState.value.isLoading)
    }

    @Test
    fun `query filters by title case-insensitively`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onQueryChanged("google")
        assertEquals(1, vm.uiState.value.visibleBookmarks.size)
        assertEquals(2L, vm.uiState.value.visibleBookmarks.first().id)
    }

    @Test
    fun `query filters by url`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onQueryChanged("github")
        assertEquals(1, vm.uiState.value.visibleBookmarks.size)
        assertEquals(3L, vm.uiState.value.visibleBookmarks.first().id)
    }

    @Test
    fun `blank query restores all bookmarks`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onQueryChanged("github")
        vm.onQueryChanged("")
        assertEquals(3, vm.uiState.value.visibleBookmarks.size)
    }

    @Test
    fun `deleteBookmark calls repository`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.deleteBookmark(sample[0])
        advanceUntilIdle()

        verify(bookmarkRepository).removeBookmark(1L)
    }

    @Test
    fun `clearAll calls repository`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.clearAll()
        advanceUntilIdle()

        verify(bookmarkRepository).clearAllBookmarks()
        assertEquals("All bookmarks cleared", vm.uiState.value.message)
    }

    @Test
    fun `consumeMessage clears message`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()
        vm.clearAll()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.message != null)
        vm.consumeMessage()
        assertEquals(null, vm.uiState.value.message)
    }
}
