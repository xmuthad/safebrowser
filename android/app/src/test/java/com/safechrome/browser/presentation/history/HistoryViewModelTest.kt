package com.safechrome.browser.presentation.history

import com.safechrome.browser.domain.model.HistoryEntry
import com.safechrome.browser.domain.repository.HistoryRepository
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
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Mock
    private lateinit var historyRepository: HistoryRepository

    private val now = System.currentTimeMillis()
    private val day = 24L * 60 * 60 * 1000

    private val entries = listOf(
        HistoryEntry(id = 1, url = "https://a.com", title = "A", timestamp = now),
        HistoryEntry(id = 2, url = "https://b.com", title = "B yesterday", timestamp = now - day - 60_000),
        HistoryEntry(id = 3, url = "https://c.com", title = "C three days ago", timestamp = now - 3 * day),
        HistoryEntry(id = 4, url = "https://d.com", title = "D long ago", timestamp = now - 30L * day)
    )

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        `when`(historyRepository.getAllHistory()).thenReturn(flowOf(entries))
    }

    private fun createViewModel() = HistoryViewModel(historyRepository)

    @Test
    fun `init loads entries and groups them`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(4, vm.uiState.value.entries.size)
        val labels = vm.uiState.value.sections.map { it.label }
        // Today and Yesterday should appear; old entries fall into Last 7 days or absolute date.
        assertTrue("Expected Today header, got $labels", labels.contains("Today"))
        assertTrue("Expected Yesterday header, got $labels", labels.contains("Yesterday"))
    }

    @Test
    fun `query filters entries by title`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onQueryChanged("yesterday")
        val flat = vm.uiState.value.sections.flatMap { it.entries }
        assertEquals(1, flat.size)
        assertEquals(2L, flat.first().id)
    }

    @Test
    fun `query filters entries by url`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onQueryChanged("c.com")
        val flat = vm.uiState.value.sections.flatMap { it.entries }
        assertEquals(1, flat.size)
        assertEquals(3L, flat.first().id)
    }

    @Test
    fun `blank query restores all sections`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onQueryChanged("c.com")
        vm.onQueryChanged("")
        val total = vm.uiState.value.sections.sumOf { it.entries.size }
        assertEquals(4, total)
    }

    @Test
    fun `deleteEntry calls repository`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.deleteEntry(entries[0])
        advanceUntilIdle()

        verify(historyRepository).deleteEntry(1L)
    }

    @Test
    fun `clearAll calls repository`() = runTest(mainDispatcherRule.testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.clearAll()
        advanceUntilIdle()

        verify(historyRepository).clearHistory()
        assertEquals("History cleared", vm.uiState.value.message)
    }

    @Test
    fun `groupByDay returns empty list for empty input`() {
        val vm = createViewModel()
        assertTrue(vm.groupByDay(emptyList()).isEmpty())
    }

    @Test
    fun `groupByDay sorts entries within a section by timestamp desc`() {
        val vm = createViewModel()
        val todayEarly = HistoryEntry(id = 10, url = "x", title = "early", timestamp = now - 1000)
        val todayLate = HistoryEntry(id = 11, url = "x", title = "late", timestamp = now)
        val sections = vm.groupByDay(listOf(todayEarly, todayLate))
        val today = sections.firstOrNull { it.label == "Today" }
        assertTrue(today != null)
        assertEquals(11L, today!!.entries.first().id)
        assertEquals(10L, today.entries.last().id)
    }
}
