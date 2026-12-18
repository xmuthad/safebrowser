package com.safechrome.browser.utils

import org.junit.Assert.*
import org.junit.Test

class UrlProcessingTest {

    private fun processUrl(input: String): String {
        var processedUrl = input.trim()

        if (!processedUrl.contains("://")) {
            processedUrl = when {
                processedUrl.contains(".") && !processedUrl.contains(" ") -> "https://$processedUrl"
                else -> {
                    val query = processedUrl.replace(" ", "+")
                    "https://www.google.com/search?q=$query"
                }
            }
        }

        return processedUrl
    }

    @Test
    fun `processUrl adds https for domain with www`() {
        assertEquals("https://www.google.com", processUrl("www.google.com"))
    }

    @Test
    fun `processUrl adds https for domain without www`() {
        assertEquals("https://google.com", processUrl("google.com"))
    }

    @Test
    fun `processUrl creates search URL for plain text`() {
        assertEquals("https://www.google.com/search?q=hello+world", processUrl("hello world"))
    }

    @Test
    fun `processUrl preserves existing https URL`() {
        assertEquals("https://www.google.com", processUrl("https://www.google.com"))
    }

    @Test
    fun `processUrl preserves existing http URL`() {
        assertEquals("http://example.com", processUrl("http://example.com"))
    }

    @Test
    fun `processUrl trims whitespace`() {
        assertEquals("https://google.com", processUrl("  google.com  "))
    }

    @Test
    fun `processUrl handles subdomains`() {
        assertEquals("https://docs.google.com", processUrl("docs.google.com"))
    }

    @Test
    fun `processUrl handles long domain`() {
        assertEquals("https://very-long-subdomain.example.com", processUrl("very-long-subdomain.example.com"))
    }

    @Test
    fun `processUrl creates search for single word without dot`() {
        assertEquals("https://www.google.com/search?q=hello", processUrl("hello"))
    }

    @Test
    fun `processUrl handles URL with path`() {
        assertEquals("https://github.com/user/repo", processUrl("github.com/user/repo"))
    }

    @Test
    fun `processUrl handles URL with query params`() {
        assertEquals("https://google.com/search?q=test", processUrl("google.com/search?q=test"))
    }

    @Test
    fun `processUrl handles Chinese search query`() {
        assertEquals("https://www.google.com/search?q=你好+世界", processUrl("你好 世界"))
    }

    private fun isValidUrl(url: String): Boolean {
        if (url.isBlank()) return false
        return try {
            val uri = java.net.URI(url)
            val scheme = uri.scheme?.lowercase()
            scheme == "http" || scheme == "https"
        } catch (e: Exception) {
            false
        }
    }

    @Test
    fun `isValidUrl accepts https URLs`() {
        assertTrue(isValidUrl("https://www.google.com"))
    }

    @Test
    fun `isValidUrl accepts http URLs`() {
        assertTrue(isValidUrl("http://example.com"))
    }

    @Test
    fun `isValidUrl rejects ftp URLs`() {
        assertFalse(isValidUrl("ftp://example.com"))
    }

    @Test
    fun `isValidUrl rejects javascript URLs`() {
        assertFalse(isValidUrl("javascript:alert(1)"))
    }

    @Test
    fun `isValidUrl rejects data URLs`() {
        assertFalse(isValidUrl("data:text/html,<h1>test</h1>"))
    }

    @Test
    fun `isValidUrl rejects blank strings`() {
        assertFalse(isValidUrl(""))
        assertFalse(isValidUrl("   "))
    }

    @Test
    fun `isValidUrl rejects URLs without scheme`() {
        assertFalse(isValidUrl("www.google.com"))
    }
}
