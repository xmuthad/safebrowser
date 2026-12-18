package com.safechrome.browser.security

import android.content.Context
import android.content.SharedPreferences
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

class SecurityPolicyManagerTest {

    @Mock
    private lateinit var context: Context

    @Mock
    private lateinit var sharedPreferences: SharedPreferences

    @Mock
    private lateinit var editor: SharedPreferences.Editor

    private lateinit var securityManager: SecurityPolicyManager

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        `when`(context.getSharedPreferences("security_settings", Context.MODE_PRIVATE))
            .thenReturn(sharedPreferences)
        `when`(sharedPreferences.edit()).thenReturn(editor)
        `when`(editor.putBoolean(anyString(), anyBoolean())).thenReturn(editor)
        `when`(editor.clear()).thenReturn(editor)

        securityManager = SecurityPolicyManager(context)
    }

    @Test
    fun `isValidUrl returns true for https URL`() {
        assertTrue(securityManager.isValidUrl("https://www.google.com"))
    }

    @Test
    fun `isValidUrl returns true for http URL`() {
        assertTrue(securityManager.isValidUrl("http://example.com"))
    }

    @Test
    fun `isValidUrl returns false for ftp URL`() {
        assertFalse(securityManager.isValidUrl("ftp://example.com"))
    }

    @Test
    fun `isValidUrl returns false for javascript URL`() {
        assertFalse(securityManager.isValidUrl("javascript:alert(1)"))
    }

    @Test
    fun `isValidUrl returns false for blank URL`() {
        assertFalse(securityManager.isValidUrl(""))
        assertFalse(securityManager.isValidUrl("   "))
    }

    @Test
    fun `isValidUrl returns false for data URL`() {
        assertFalse(securityManager.isValidUrl("data:text/html,<h1>test</h1>"))
    }

    @Test
    fun `shouldBlock blocks ad domains`() {
        `when`(sharedPreferences.getBoolean("blockAds", true)).thenReturn(true)

        assertTrue(securityManager.shouldBlock("https://ads.doubleclick.net/banner.js"))
        assertTrue(securityManager.shouldBlock("https://pagead2.googlesyndication.com/ad.js"))
    }

    @Test
    fun `shouldBlock blocks tracker domains`() {
        `when`(sharedPreferences.getBoolean("blockTrackers", true)).thenReturn(true)

        assertTrue(securityManager.shouldBlock("https://www.google-analytics.com/collect"))
        assertTrue(securityManager.shouldBlock("https://connect.facebook.net/sdk.js"))
    }

    @Test
    fun `shouldBlock does not block normal URLs`() {
        assertFalse(securityManager.shouldBlock("https://www.google.com/search?q=test"))
        assertFalse(securityManager.shouldBlock("https://github.com/user/repo"))
    }

    @Test
    fun `shouldForceHTTPS returns true for http URL when enabled`() {
        `when`(sharedPreferences.getBoolean("forceHTTPS", true)).thenReturn(true)

        assertTrue(securityManager.shouldForceHTTPS("http://example.com"))
    }

    @Test
    fun `shouldForceHTTPS returns false for https URL`() {
        `when`(sharedPreferences.getBoolean("forceHTTPS", true)).thenReturn(true)

        assertFalse(securityManager.shouldForceHTTPS("https://example.com"))
    }

    @Test
    fun `shouldForceHTTPS returns false when disabled`() {
        `when`(sharedPreferences.getBoolean("forceHTTPS", true)).thenReturn(false)

        assertFalse(securityManager.shouldForceHTTPS("http://example.com"))
    }

    @Test
    fun `getHTTPSUrl converts http to https`() {
        `when`(sharedPreferences.getBoolean("forceHTTPS", true)).thenReturn(true)

        val result = securityManager.getHTTPSUrl("http://example.com")
        assertEquals("https://example.com", result)
    }

    @Test
    fun `getHTTPSUrl returns null for already https URL`() {
        `when`(sharedPreferences.getBoolean("forceHTTPS", true)).thenReturn(true)

        val result = securityManager.getHTTPSUrl("https://example.com")
        assertNull(result)
    }

    @Test
    fun `getBlockedReason returns correct reason for ad`() {
        `when`(sharedPreferences.getBoolean("blockAds", true)).thenReturn(true)

        val reason = securityManager.getBlockedReason("https://ads.doubleclick.net/banner.js")
        assertEquals("Ad blocked", reason)
    }

    @Test
    fun `getBlockedReason returns correct reason for tracker`() {
        `when`(sharedPreferences.getBoolean("blockTrackers", true)).thenReturn(true)
        `when`(sharedPreferences.getBoolean("blockAds", true)).thenReturn(false)

        val reason = securityManager.getBlockedReason("https://www.google-analytics.com/collect")
        assertEquals("Tracker blocked", reason)
    }

    @Test
    fun `getBlockedReason returns null for normal URL`() {
        val reason = securityManager.getBlockedReason("https://www.google.com")
        assertNull(reason)
    }

    @Test
    fun `forceHTTPS setter persists value`() {
        securityManager.forceHTTPS = false
        verify(editor).putBoolean("forceHTTPS", false)
        verify(editor).apply()
    }

    @Test
    fun `blockAds setter persists value`() {
        securityManager.blockAds = true
        verify(editor).putBoolean("blockAds", true)
        verify(editor).apply()
    }
}
