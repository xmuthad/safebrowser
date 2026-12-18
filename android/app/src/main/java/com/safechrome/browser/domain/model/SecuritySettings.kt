package com.safechrome.browser.domain.model

data class SecuritySettings(
    val forceHTTPS: Boolean = true,
    val blockAds: Boolean = true,
    val privateBrowsing: Boolean = false,
    val blockTrackers: Boolean = true,
    val blockMaliciousSites: Boolean = true,
    val clearOnExit: Boolean = false,
    val allowJavaScript: Boolean = true
)

data class SecurityReport(
    val url: String,
    val isHTTPS: Boolean,
    val isBlocked: Boolean,
    val isTracker: Boolean,
    val isAd: Boolean,
    val isMalicious: Boolean
) {
    val securityLevel: SecurityLevel
        get() = when {
            isMalicious || isBlocked -> SecurityLevel.DANGEROUS
            !isHTTPS -> SecurityLevel.WARNING
            else -> SecurityLevel.SECURE
        }
}

enum class SecurityLevel {
    SECURE,
    WARNING,
    DANGEROUS
}
