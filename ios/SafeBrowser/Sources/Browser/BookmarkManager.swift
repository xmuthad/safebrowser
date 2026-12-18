import Foundation
import os.log

/// Represents a bookmark entry with unique identifier
struct BookmarkEntry: Codable, Identifiable {
    let id: UUID
    let url: URL
    let title: String
    let dateAdded: Date
    var favicon: Data?

    var displayTitle: String {
        return title.isEmpty ? url.host ?? url.absoluteString : title
    }

    init(url: URL, title: String, favicon: Data? = nil) {
        self.id = UUID()
        self.url = url
        self.title = title
        self.dateAdded = Date()
        self.favicon = favicon
    }
}

/// Manages user bookmarks with persistent storage
/// Supports: adding, removing, searching, and organizing bookmarks
/// iCloud sync via injected BookmarkSyncProvider (last-writer-wins by timestamp).
class BookmarkManager {
    static let shared = BookmarkManager()

    private let logger = Logger(subsystem: "com.safechrome.browser", category: "bookmark")
    private var bookmarks: [BookmarkEntry] = []
    private let bookmarksKey = "Bookmarks"
    private let lastModifiedKey = "Bookmarks.lastModified"

    /// Sync provider. Defaults to iCloud; can be replaced with LocalBookmarkSyncProvider for tests.
    var syncProvider: BookmarkSyncProvider? {
        didSet { setupSync() }
    }

    private var localLastModified: Date {
        get {
            let ts = UserDefaults.standard.double(forKey: lastModifiedKey)
            return ts > 0 ? Date(timeIntervalSince1970: ts) : .distantPast
        }
        set {
            UserDefaults.standard.set(newValue.timeIntervalSince1970, forKey: lastModifiedKey)
        }
    }

    private init() {
        loadBookmarks()
        // Default to iCloud sync
        syncProvider = iCloudBookmarkSyncProvider()
        setupSync()
        mergeFromRemoteIfNeeded()
    }

    /// Testing-only initializer.
    init(syncProvider: BookmarkSyncProvider?) {
        self.syncProvider = syncProvider
        loadBookmarks()
        setupSync()
        mergeFromRemoteIfNeeded()
    }

    var allBookmarks: [BookmarkEntry] {
        return bookmarks.sorted { $0.dateAdded > $1.dateAdded }
    }

    var recentBookmarks: [BookmarkEntry] {
        return Array(bookmarks.sorted { $0.dateAdded > $1.dateAdded }.prefix(5))
    }

    func addBookmark(url: URL, title: String, favicon: Data? = nil) {
        guard !isBookmarked(url: url) else { return }

        let entry = BookmarkEntry(url: url, title: title, favicon: favicon)
        bookmarks.append(entry)
        saveBookmarks()
        logger.info("Bookmark added: \(title)")
    }

    func removeBookmark(url: URL) {
        bookmarks.removeAll { $0.url == url }
        saveBookmarks()
        logger.info("Bookmark removed")
    }

    func removeBookmark(id: UUID) {
        bookmarks.removeAll { $0.id == id }
        saveBookmarks()
    }

    func isBookmarked(url: URL) -> Bool {
        return bookmarks.contains { $0.url == url }
    }

    func searchBookmarks(query: String) -> [BookmarkEntry] {
        let lowercasedQuery = query.lowercased()
        return bookmarks.filter {
            $0.url.absoluteString.lowercased().contains(lowercasedQuery) ||
            $0.title.lowercased().contains(lowercasedQuery)
        }
    }

    func clearAllBookmarks() {
        bookmarks.removeAll()
        saveBookmarks()
        logger.info("All bookmarks cleared")
    }

    private func saveBookmarks() {
        do {
            let data = try JSONEncoder().encode(bookmarks)
            UserDefaults.standard.set(data, forKey: bookmarksKey)
            let now = Date()
            localLastModified = now
            syncProvider?.push(bookmarks: bookmarks, lastModified: now)
        } catch {
            logger.error("Failed to save bookmarks: \(error.localizedDescription)")
        }
    }

    private func loadBookmarks() {
        guard let data = UserDefaults.standard.data(forKey: bookmarksKey) else {
            logger.info("No bookmarks found")
            return
        }

        do {
            self.bookmarks = try JSONDecoder().decode([BookmarkEntry].self, from: data)
            logger.info("Loaded \(self.bookmarks.count) bookmarks")
        } catch {
            logger.error("Failed to load bookmarks: \(error.localizedDescription)")
            bookmarks = []
        }
    }

    // MARK: - Sync

    private func setupSync() {
        syncProvider?.observeRemoteChanges { [weak self] in
            self?.mergeFromRemoteIfNeeded()
        }
    }

    /// Pull remote bookmarks; if their timestamp is newer, replace local data.
    private func mergeFromRemoteIfNeeded() {
        guard let remote = syncProvider?.pull() else { return }
        if remote.lastModified > localLastModified {
            logger.info("Remote bookmarks are newer, replacing local (remote=\(remote.lastModified), local=\(self.localLastModified))")
            guard let data = try? JSONEncoder().encode(remote.bookmarks) else {
                logger.error("Failed to encode remote bookmarks, keeping local data")
                return
            }
            // Persist locally without re-pushing
            UserDefaults.standard.set(data, forKey: bookmarksKey)
            bookmarks = remote.bookmarks
            localLastModified = remote.lastModified
        }
    }
}
