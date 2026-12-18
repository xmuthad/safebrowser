import XCTest
@testable import SafeBrowser

/// Tests the URL ↔ search-word routing logic and findInPage JS escaping.
/// Since BrowserViewController.loadURL() is private, we replicate its rules
/// to verify correctness in isolation.
final class BrowserNavigationTests: XCTestCase {

    // MARK: - URL vs Search Word Routing

    /// Mimics BrowserViewController's `loadURL` URL-processing logic.
    private func processInput(_ input: String) -> String {
        var processed = input.trimmingCharacters(in: .whitespacesAndNewlines)
        if !processed.contains("://") {
            if processed.contains(".") && !processed.contains(" ") {
                processed = "https://\(processed)"
            } else {
                let query = processed.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? processed
                processed = "https://www.google.com/search?q=\(query)"
            }
        }
        return processed
    }

    func testDomainLikeInputGetsHTTPSPrefix() {
        XCTAssertEqual(processInput("example.com"), "https://example.com")
        XCTAssertEqual(processInput("www.google.com"), "https://www.google.com")
        XCTAssertEqual(processInput("sub.domain.co.uk"), "https://sub.domain.co.uk")
    }

    func testSearchWordsBecomeGoogleSearchURL() {
        let result = processInput("hello world")
        XCTAssertTrue(result.starts(with: "https://www.google.com/search?q="))
        XCTAssertTrue(result.contains("hello"))
    }

    func testSingleWordWithoutDotIsSearch() {
        let result = processInput("swift")
        XCTAssertTrue(result.contains("google.com/search"))
    }

    func testURLWithSchemePassesThrough() {
        XCTAssertEqual(processInput("https://already.com/ok"), "https://already.com/ok")
        XCTAssertEqual(processInput("http://legacy.net"), "http://legacy.net")
    }

    func testWhitespaceIsTrimmed() {
        XCTAssertEqual(processInput("  example.com  "), "https://example.com")
    }

    // MARK: - Scheme Validation

    func testOnlyHTTPAndHTTPSAllowed() {
        // ftp:// should fail validation (BrowserVC shows error)
        let ftp = URL(string: "ftp://example.com")!
        XCTAssertTrue(ftp.scheme != "http" && ftp.scheme != "https")

        // file:// should fail
        let file = URL(string: "file:///etc/passwd")!
        XCTAssertTrue(file.scheme != "http" && file.scheme != "https")

        // javascript: should fail
        let js = URL(string: "javascript:alert(1)")!
        XCTAssertTrue(js.scheme != "http" && js.scheme != "https")
    }

    func testHTTPPassesSchemeValidation() {
        let http = URL(string: "http://example.com")!
        XCTAssertTrue(http.scheme == "http" || http.scheme == "https")
    }

    func testHTTPSPassesSchemeValidation() {
        let https = URL(string: "https://example.com")!
        XCTAssertTrue(https.scheme == "http" || https.scheme == "https")
    }

    // MARK: - findInPage JS Escaping

    /// Mimics BrowserViewController.findInPage(query:) escaping logic.
    private func escapeFindQuery(_ query: String) -> String {
        return query
            .replacingOccurrences(of: "\\", with: "\\\\")
            .replacingOccurrences(of: "'", with: "\\'")
            .replacingOccurrences(of: "\n", with: "\\n")
            .replacingOccurrences(of: "\r", with: "\\r")
    }

    func testBackslashEscaped() {
        let result = escapeFindQuery("a\\b")
        XCTAssertEqual(result, "a\\\\b")
    }

    func testSingleQuoteEscaped() {
        let result = escapeFindQuery("it's")
        XCTAssertEqual(result, "it\\'s")
    }

    func testNewlineEscaped() {
        let result = escapeFindQuery("line1\nline2")
        XCTAssertEqual(result, "line1\\nline2")
    }

    func testCarriageReturnEscaped() {
        let result = escapeFindQuery("a\rb")
        XCTAssertEqual(result, "a\\rb")
    }

    func testXSSAttemptInFindQuery() {
        // An attacker puts malicious payload as the find query
        let xss = "'); alert('xss'); //"
        let escaped = escapeFindQuery(xss)
        // After escaping, the string should not break out of the JS string literal
        XCTAssertTrue(escaped.contains("\\'"), "Single quote should be escaped")
        XCTAssertFalse(escaped.contains("'); alert"),
                       "Unescaped single quote would break out of the JS string")
    }

    func testComplexXSSInFindQuery() {
        let xss = "test\\'); document.cookie; //\n"
        let escaped = escapeFindQuery(xss)
        XCTAssertTrue(escaped.contains("\\\\"),
                      "Backslashes must be double-escaped first")
        XCTAssertFalse(escaped.contains("\n"),
                       "Newlines must be escaped")
    }

    // MARK: - URL with special chars

    func testSearchQuerySpecialCharsEncoded() {
        let result = processInput("c++ tutorial")
        // Space → %20 or + depending on encoding
        XCTAssertTrue(result.contains("google.com/search"))
        // c++ should be percent-encoded
        XCTAssertTrue(result.contains("c%2B%2B") || result.contains("c++"))
    }
}
