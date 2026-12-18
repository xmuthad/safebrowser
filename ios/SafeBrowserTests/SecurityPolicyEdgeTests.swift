import XCTest
@testable import SafeBrowser

/// Tests SecurityPolicyManager domain matching edge cases:
/// - Exact domain match
/// - Subdomain match (e.g., sub.doubleclick.net)
/// - No false positives for similar-looking domains (e.g., "exampledoubleclick.net")
final class SecurityPolicyEdgeTests: XCTestCase {

    // MARK: - Ad blocking precision

    func testBlocksExactAdDomain() {
        let url = URL(string: "https://doubleclick.net/page")!
        XCTAssertTrue(SecurityPolicyManager.shared.shouldBlock(url: url),
                      "Exact ad domain should be blocked")
    }

    func testBlocksSubdomainOfAdDomain() {
        let url = URL(string: "https://cdn.doubleclick.net/ads.js")!
        XCTAssertTrue(SecurityPolicyManager.shared.shouldBlock(url: url),
                      "Subdomain of ad domain should be blocked")
    }

    func testDoesNotBlockSimilarDomainName() {
        // "nodoubleclick.net" only shares a suffix but is NOT "doubleclick.net" or "*.doubleclick.net"
        let url = URL(string: "https://nodoubleclick.net")!
        XCTAssertFalse(SecurityPolicyManager.shared.shouldBlock(url: url),
                       "Domain that contains ad domain as substring but isn't exact or subdomain should NOT be blocked")
    }

    func testDoesNotBlockPrefixedDomainName() {
        let url = URL(string: "https://eviladnxs.org")!
        XCTAssertFalse(SecurityPolicyManager.shared.shouldBlock(url: url),
                       "Domain 'eviladnxs.org' is not 'adnxs.com' and should pass")
    }

    // MARK: - Tracker blocking precision

    func testBlocksExactTrackerDomain() {
        let url = URL(string: "https://google-analytics.com/collect")!
        XCTAssertTrue(SecurityPolicyManager.shared.shouldBlock(url: url))
    }

    func testBlocksSubdomainOfTrackerDomain() {
        let url = URL(string: "https://stats.google-analytics.com")!
        XCTAssertTrue(SecurityPolicyManager.shared.shouldBlock(url: url))
    }

    func testDoesNotFalsePositiveOnTrackerSuffix() {
        // "notgoogle-analytics.com" is NOT a subdomain of "google-analytics.com"
        let url = URL(string: "https://notgoogle-analytics.com")!
        XCTAssertFalse(SecurityPolicyManager.shared.shouldBlock(url: url),
                       "Domain with tracker domain in name but not as suffix should NOT be blocked")
    }

    // MARK: - Malicious site precision

    func testBlocksExactMaliciousSite() {
        let url = URL(string: "https://malware.com")!
        XCTAssertTrue(SecurityPolicyManager.shared.shouldBlock(url: url))
    }

    func testBlocksSubdomainOfMaliciousSite() {
        let url = URL(string: "https://worm.malware.com/payload")!
        XCTAssertTrue(SecurityPolicyManager.shared.shouldBlock(url: url))
    }

    func testDoesNotBlockSimilarMaliciousDomain() {
        let url = URL(string: "https://notmalware.com")!
        XCTAssertFalse(SecurityPolicyManager.shared.shouldBlock(url: url))
    }

    // MARK: - HTTPS forcing

    func testHTTPSForcingOnHTTP() {
        let httpURL = URL(string: "http://example.com/page")!
        XCTAssertTrue(SecurityPolicyManager.shared.shouldForceHTTPS(for: httpURL),
                      "HTTP URLs should trigger HTTPS forcing")
    }

    func testHTTPSForcingNotOnHTTPS() {
        let httpsURL = URL(string: "https://example.com/page")!
        XCTAssertFalse(SecurityPolicyManager.shared.shouldForceHTTPS(for: httpsURL),
                       "Already-HTTPS URLs should not trigger forcing")
    }

    func testHTTPSConversionPreservesPathAndQuery() {
        let httpURL = URL(string: "http://example.com/path?q=1&b=2")!
        let httpsURL = SecurityPolicyManager.shared.getHTTPSURL(for: httpURL)!
        XCTAssertEqual(httpsURL.scheme, "https")
        XCTAssertEqual(httpsURL.host, "example.com")
        XCTAssertEqual(httpsURL.path, "/path")
        XCTAssertTrue(httpsURL.absoluteString.contains("q=1"))
        XCTAssertTrue(httpsURL.absoluteString.contains("b=2"))
    }

    // MARK: - Nil / edge host handling

    func testShouldBlockReturnsfalseForNilHost() {
        // URL with empty host
        let url = URL(string: "file:///local/path")!
        XCTAssertFalse(SecurityPolicyManager.shared.shouldBlock(url: url),
                       "URLs without host should not crash or block")
    }

    func testSecurityReportForBlockedURL() {
        let url = URL(string: "https://doubleclick.net/ads")!
        let report = SecurityPolicyManager.shared.getSecurityReport(for: url)
        XCTAssertTrue(report.isBlocked)
        XCTAssertTrue(report.isAd)
        XCTAssertEqual(report.securityLevel, .dangerous)
    }
}
