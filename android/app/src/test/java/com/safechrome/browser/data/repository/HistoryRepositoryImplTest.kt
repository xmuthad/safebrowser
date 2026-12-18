package com.safechrome.browser.data.repository

import com.safechrome.browser.data.local.HistoryDao
import com.safechrome.browser.data.local.HistoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

class HistoryRepositoryImplTest {

    @Mock
    private lateinit var historyDao: HistoryDao

    private lateinit var repository: HistoryRepositoryImpl

    private val testHistory = listOf(
        HistoryEntity(id = 1, url = "https://google.com", title = "Google", timestamp = 1000L),
        HistoryEntity(id = 2, url = "https://github.com", title = "GitHub", timestamp = 2000L)
    )

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        repository = HistoryRepositoryImpl(historyDao)
    }

    @Test
    fun `getAllHistory returns mapped domain models`() = runTest {
        `when`(historyDao.getAllHistory()).thenReturn(flowOf(testHistory))

        val result = repository.getAllHistory().first()

        assertEquals(2, result.size)
        assertEquals("Google", result[0].title)
        assertEquals("https://google.com", result[0].url)
    }

    @Test
    fun `getAllHistory returns empty list when no history`() = runTest {
        `when`(historyDao.getAllHistory()).thenReturn(flowOf(emptyList()))

        val result = repository.getAllHistory().first()

        assertTrue(result.isEmpty())
    }

    @Test
    fun `addEntry deletes old entry and inserts new one`() = runTest {
        val entry = com.safechrome.browser.domain.model.HistoryEntry(
            url = "https://example.com",
            title = "Example"
        )
        repository.addEntry(entry)

        verify(historyDao).deleteByUrl("https://example.com")
        verify(historyDao).insert(any())
        verify(historyDao).trimHistory()
    }

    @Test
    fun `clearHistory deletes all`() = runTest {
        repository.clearHistory()
        verify(historyDao).deleteAll()
    }

    @Test
    fun `deleteEntry deletes by id`() = runTest {
        repository.deleteEntry(42L)
        verify(historyDao).deleteById(42L)
    }

    @Test
    fun `deleteByUrl deletes by url`() = runTest {
        repository.deleteByUrl("https://example.com")
        verify(historyDao).deleteByUrl("https://example.com")
    }

    @Test
    fun `searchHistory returns matching results`() = runTest {
        `when`(historyDao.searchHistory("google")).thenReturn(listOf(testHistory[0]))

        val result = repository.searchHistory("google")

        assertEquals(1, result.size)
        assertEquals("Google", result[0].title)
    }

    @Test
    fun `getHistory limits results`() = runTest {
        `when`(historyDao.getHistory(10)).thenReturn(flowOf(testHistory))

        val result = repository.getHistory(10).first()

        assertEquals(2, result.size)
    }
}
