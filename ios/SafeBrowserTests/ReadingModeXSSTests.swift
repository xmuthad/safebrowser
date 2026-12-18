import XCTest
@testable import SafeBrowser

/// Tests XSS protection in ReadingModeManager.generateHTML(for:).
/// The manager must:
/// 1. Escape HTML entities in article fields (title, content, author).
/// 2. Remove dangerous patterns like `javascript:`, `onerror=`, `<script>`.
final class ReadingModeXSSTests: XCTestCase {

    private let manager = ReadingModeManager.shared

    // MARK: - HTML entity escaping

    func testTitleHTMLEntitiesAreEscaped() {
        let article = makeArticle(title: "<b>Bold</b> & \"quoted\" 'text'")
        let html = manager.generateHTML(for: article)
        XCTAssertFalse(html.contains("<b>Bold</b>"),
                       "Raw <b> tags must be escaped in title")
        XCTAssertTrue(html.contains("&lt;b&gt;Bold&lt;/b&gt;"),
                      "Title should have escaped HTML entities")
    }

    func testContentScriptTagIsStripped() {
        let malicious = "<script>alert('xss')</script> real content here"
        let article = makeArticle(content: malicious)
        let html = manager.generateHTML(for: article)
        XCTAssertFalse(html.contains("<script>"),
                       "Script tags must not appear in output")
        XCTAssertFalse(html.contains("</script>"),
                       "Closing script tags must not appear in output")
        // The text content should still be present (escaped)
        XCTAssertTrue(html.contains("real content here"))
    }

    func testContentOnErrorRemoved() {
        let malicious = "hello onerror=alert(1) world"
        let article = makeArticle(content: malicious)
        let html = manager.generateHTML(for: article)
        XCTAssertFalse(html.lowercased().contains("onerror="),
                       "'onerror=' event handler must be stripped")
        XCTAssertTrue(html.contains("hello"))
        XCTAssertTrue(html.contains("world"))
    }

    func testContentOnClickRemoved() {
        let malicious = "click onclick=doEvil() here"
        let article = makeArticle(content: malicious)
        let html = manager.generateHTML(for: article)
        XCTAssertFalse(html.lowercased().contains("onclick="),
                       "'onclick=' event handler must be stripped")
    }

    func testJavascriptProtocolRemoved() {
        let malicious = "visit javascript:alert('xss') now"
        let article = makeArticle(content: malicious)
        let html = manager.generateHTML(for: article)
        XCTAssertFalse(html.lowercased().contains("javascript:"),
                       "'javascript:' protocol must be stripped")
        XCTAssertTrue(html.contains("visit"))
    }

    func testDataTextHtmlRemoved() {
        let malicious = "image data:text/html,<script>alert(1)</script>"
        let article = makeArticle(content: malicious)
        let html = manager.generateHTML(for: article)
        XCTAssertFalse(html.lowercased().contains("data:text/html"),
                       "data:text/html payloads must be stripped")
    }

    func testOnloadInContentRemoved() {
        let malicious = "body onload=evil()"
        let article = makeArticle(content: malicious)
        let html = manager.generateHTML(for: article)
        XCTAssertFalse(html.lowercased().contains("onload="))
    }

    // MARK: - Case-insensitive filtering

    func testCaseInsensitiveJavascriptRemoval() {
        let malicious = "link JaVaScRiPt:alert('hi')"
        let article = makeArticle(content: malicious)
        let html = manager.generateHTML(for: article)
        XCTAssertFalse(html.lowercased().contains("javascript:"),
                       "Pattern matching must be case-insensitive")
    }

    // MARK: - Video URL escaping

    func testVideoURLWithSpecialCharsIsEscaped() {
        let article = makeArticle(
            content: "Some content here",
            videoURL: URL(string: "https://evil.com/video?a=1&b=<script>")
        )
        let html = manager.generateHTML(for: article)
        XCTAssertFalse(html.contains("<script>"),
                       "Video URL should have its special chars escaped")
    }

    // MARK: - Helpers

    private func makeArticle(
        title: String = "Test Article",
        content: String = "Normal content paragraph",
        videoURL: URL? = nil
    ) -> ArticleContent {
        return ArticleContent(
            title: title,
            author: "Author",
            publishDate: nil,
            content: content,
            url: URL(string: "https://example.com/article")!,
            imageURL: nil,
            articleImages: [],
            estimatedReadTime: 2,
            videoURL: videoURL
        )
    }
}
