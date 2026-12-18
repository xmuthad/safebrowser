package com.safechrome.browser.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurityPolicyManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "SecurityPolicyManager"
    }

    private val adBlockList = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "ads.yahoo.com",
        "advertising.com",
        "adnxs.com",
        "adsrvr.org",
        "adform.net",
        "criteo.com",
        "outbrain.com",
        "taboola.com",
        "moatads.com",
        "scorecardresearch.com"
    )

    private val trackerBlockList = setOf(
        "google-analytics.com",
        "googletagmanager.com",
        "facebook.net",
        "hotjar.com",
        "mixpanel.com",
        "amplitude.com",
        "segment.io",
        "optimizely.com",
        "quantserve.com",
        "newrelic.com",
        "bugsnag.com",
        "sentry.io",
        "fullstory.com"
    )

    private val maliciousSiteList = setOf(
        "malware.com",
        "phishing-site.com",
        "suspicious-site.com"
    )

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("security_settings", Context.MODE_PRIVATE)
    }

    var forceHTTPS: Boolean
        get() = prefs.getBoolean("forceHTTPS", true)
        set(value) {
            prefs.edit().putBoolean("forceHTTPS", value).apply()
            Log.d(TAG, "forceHTTPS set to: $value")
        }

    var blockAds: Boolean
        get() = prefs.getBoolean("blockAds", true)
        set(value) {
            prefs.edit().putBoolean("blockAds", value).apply()
            Log.d(TAG, "blockAds set to: $value")
        }

    var blockTrackers: Boolean
        get() = prefs.getBoolean("blockTrackers", true)
        set(value) {
            prefs.edit().putBoolean("blockTrackers", value).apply()
            Log.d(TAG, "blockTrackers set to: $value")
        }

    var blockMaliciousSites: Boolean
        get() = prefs.getBoolean("blockMaliciousSites", true)
        set(value) {
            prefs.edit().putBoolean("blockMaliciousSites", value).apply()
            Log.d(TAG, "blockMaliciousSites set to: $value")
        }

    var privateBrowsing: Boolean
        get() = prefs.getBoolean("privateBrowsing", false)
        set(value) {
            prefs.edit().putBoolean("privateBrowsing", value).apply()
            Log.d(TAG, "privateBrowsing set to: $value")
            if (value) {
                clearCookies()
            }
        }

    var allowJavaScript: Boolean
        get() = prefs.getBoolean("allowJavaScript", true)
        set(value) {
            prefs.edit().putBoolean("allowJavaScript", value).apply()
            Log.d(TAG, "allowJavaScript set to: $value")
        }

    fun isValidUrl(url: String): Boolean {
        if (url.isBlank()) return false

        return try {
            val uri = android.net.Uri.parse(url)
            val scheme = uri.scheme?.lowercase()
            scheme == "http" || scheme == "https"
        } catch (e: Exception) {
            Log.e(TAG, "URL validation error: ${e.message}")
            false
        }
    }

    fun shouldBlock(url: String): Boolean {
        val host = extractHost(url) ?: return false

        if (blockAds && shouldBlockAd(host)) {
            Log.d(TAG, "Blocking ad: $host")
            return true
        }
        if (blockTrackers && shouldBlockTracker(host)) {
            Log.d(TAG, "Blocking tracker: $host")
            return true
        }
        if (blockMaliciousSites && shouldBlockMaliciousSite(host)) {
            Log.w(TAG, "Blocking malicious site: $host")
            return true
        }

        return false
    }

    fun shouldForceHTTPS(url: String): Boolean {
        if (!forceHTTPS) return false
        val uri = android.net.Uri.parse(url)
        return uri.scheme == "http"
    }

    fun getHTTPSUrl(httpUrl: String): String? {
        if (!shouldForceHTTPS(httpUrl)) return null
        return httpUrl.replaceFirst("http://", "https://")
    }

    fun getBlockedReason(url: String): String? {
        val host = extractHost(url) ?: return null

        if (blockMaliciousSites && shouldBlockMaliciousSite(host)) {
            return "Malicious site"
        }
        if (blockAds && shouldBlockAd(host)) {
            return "Ad blocked"
        }
        if (blockTrackers && shouldBlockTracker(host)) {
            return "Tracker blocked"
        }

        return null
    }

    private fun extractHost(url: String): String? {
        return try {
            val uri = android.net.Uri.parse(url)
            uri.host?.lowercase()
        } catch (e: Exception) {
            null
        }
    }

    private fun shouldBlockAd(host: String): Boolean {
        return adBlockList.any { rule ->
            host == rule || host.endsWith(".$rule")
        }
    }

    private fun shouldBlockTracker(host: String): Boolean {
        return trackerBlockList.any { rule ->
            host == rule || host.endsWith(".$rule")
        }
    }

    private fun shouldBlockMaliciousSite(host: String): Boolean {
        return maliciousSiteList.any { rule ->
            host == rule || host.endsWith(".$rule")
        }
    }

    fun clearCookies() {
        try {
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
            Log.d(TAG, "Cookies cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear cookies: ${e.message}")
        }
    }

    fun clearWebStorage() {
        try {
            WebStorage.getInstance().deleteAllData()
            Log.d(TAG, "WebStorage cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear WebStorage: ${e.message}")
        }
    }

    fun clearBrowsingData() {
        Log.d(TAG, "Clearing all browsing data")
        clearCookies()
        clearWebStorage()

        try {
            prefs.edit().clear().apply()
            Log.d(TAG, "SharedPreferences cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear SharedPreferences: ${e.message}")
        }
    }
}
