import XCTest
@testable import SafeBrowser

final class BookmarkSyncTests: XCTestCase {

    override func setUp() {
        super.setUp()
        // Clear bookmark state between tests to avoid pollution
        UserDefaults.standard.removeObject(forKey: "Bookmarks")
        UserDefaults.standard.removeObject(forKey: "Bookmarks.lastModified")
    }

    // MARK: - Push

    func testSaveBookmarkPushesToSyncProvider() {
        let mockSync = LocalBookmarkSyncProvider()
        let manager = BookmarkManager(syncProvider: mockSync)

        let url = URL(string: "https://example.com")!
        manager.addBookmark(url: url, title: "Example")

        XCTAssertFalse(mockSync.pushedBookmarks.isEmpty, "Save should push to sync provider")
        XCTAssertEqual(mockSync.pushedBookmarks.count, 1)
        XCTAssertEqual(mockSync.pushedBookmarks.first?.url, url)
        XCTAssertNotNil(mockSync.pushedTimestamp)
    }

    // MARK: - Pull (remote newer)

    func testMergesRemoteWhenNewer() {
        let mockSync = LocalBookmarkSyncProvider()

        // Set up remote data that is "newer"
        let remoteBookmark = BookmarkEntry(url: URL(string: "https://remote.com")!, title: "Remote")
        let futureDate = Date().addingTimeInterval(1000)
        mockSync.mockRemote = (bookmarks: [remoteBookmark], lastModified: futureDate)

        let manager = BookmarkManager(syncProvider: mockSync)

        // The manager should have merged remote data since its local timestamp is older
        let all = manager.allBookmarks
        XCTAssertTrue(all.contains(where: { $0.url.absoluteString == "https://remote.com" }),
                       "Should contain remote bookmark after merge")
    }

    // MARK: - Pull (local newer)

    func testDoesNotMergeWhenLocalIsNewer() {
        let mockSync = LocalBookmarkSyncProvider()

        // Remote data is old
        let remoteBookmark = BookmarkEntry(url: URL(string: "https://old-remote.com")!, title: "Old")
        let pastDate = Date.distantPast
        mockSync.mockRemote = (bookmarks: [remoteBookmark], lastModified: pastDate)

        let manager = BookmarkManager(syncProvider: mockSync)

        // Add a local bookmark (this updates localLastModified to now)
        manager.addBookmark(url: URL(string: "https://local.com")!, title: "Local")

        // Trigger a simulated remote change with stale data
        mockSync.simulateRemoteChange()

        // Should NOT overwrite local with stale remote
        let all = manager.allBookmarks
        XCTAssertTrue(all.contains(where: { $0.url.absoluteString == "https://local.com" }),
                       "Local bookmark should persist")
    }

    // MARK: - Remote change notification

    func testRemoteChangeNotificationTriggersMerge() {
        let mockSync = LocalBookmarkSyncProvider()
        let manager = BookmarkManager(syncProvider: mockSync)

        // Initially no remote
        XCTAssertTrue(manager.allBookmarks.isEmpty)

        // Now simulate a remote push
        let remoteBookmark = BookmarkEntry(url: URL(string: "https://new-remote.com")!, title: "New")
        mockSync.mockRemote = (bookmarks: [remoteBookmark], lastModified: Date().addingTimeInterval(5000))
        mockSync.simulateRemoteChange()

        XCTAssertTrue(manager.allBookmarks.contains(where: { $0.url.absoluteString == "https://new-remote.com" }),
                       "Remote change should be merged")
    }

    // MARK: - No sync provider

    func testNilSyncProviderDoesNotCrash() {
        let manager = BookmarkManager(syncProvider: nil)
        manager.addBookmark(url: URL(string: "https://safe.com")!, title: "Safe")
        XCTAssertEqual(manager.allBookmarks.count, 1, "Should work without sync provider")
    }
}
