import Foundation
import os.log

// MARK: - Sync Provider Protocol

/// Abstraction for bookmark cloud sync. Allows testing with a local mock.
protocol BookmarkSyncProvider: AnyObject {
    /// Push local bookmarks to the cloud store.
    func push(bookmarks: [BookmarkEntry], lastModified: Date)
    /// Pull bookmarks from cloud. Returns nil if no remote data or remote is stale.
    func pull() -> (bookmarks: [BookmarkEntry], lastModified: Date)?
    /// Register for remote change notifications. Calls handler on cloud update.
    func observeRemoteChanges(handler: @escaping () -> Void)
}

// MARK: - iCloud KVS Implementation

/// Syncs bookmarks via NSUbiquitousKeyValueStore (iCloud Key-Value Storage).
/// Capacity: 1MB total / 1024 keys. Bookmark JSON is well under this limit for typical usage.
final class iCloudBookmarkSyncProvider: BookmarkSyncProvider {

    private let logger = Logger(subsystem: "com.safechrome.browser", category: "icloud-sync")
    private let store = NSUbiquitousKeyValueStore.default
    private let bookmarksKey = "sync.bookmarks.json"
    private let timestampKey = "sync.bookmarks.lastModified"
    private var changeHandler: (() -> Void)?

    init() {
        // Trigger initial sync
        store.synchronize()
    }

    func push(bookmarks: [BookmarkEntry], lastModified: Date) {
        do {
            let data = try JSONEncoder().encode(bookmarks)
            guard let json = String(data: data, encoding: .utf8) else { return }
            // NSUbiquitousKeyValueStore stores String values.
            store.set(json, forKey: bookmarksKey)
            store.set(lastModified.timeIntervalSince1970, forKey: timestampKey)
            store.synchronize()
            logger.info("Pushed \(bookmarks.count) bookmarks to iCloud (ts=\(lastModified.timeIntervalSince1970))")
        } catch {
            logger.error("Failed to encode bookmarks for sync: \(error.localizedDescription)")
        }
    }

    func pull() -> (bookmarks: [BookmarkEntry], lastModified: Date)? {
        guard let json = store.string(forKey: bookmarksKey) else {
            logger.info("No remote bookmarks in iCloud KVS")
            return nil
        }
        let timestamp = store.double(forKey: timestampKey)
        guard timestamp > 0 else { return nil }

        guard let data = json.data(using: .utf8) else { return nil }
        do {
            let bookmarks = try JSONDecoder().decode([BookmarkEntry].self, from: data)
            let date = Date(timeIntervalSince1970: timestamp)
            logger.info("Pulled \(bookmarks.count) bookmarks from iCloud (ts=\(timestamp))")
            return (bookmarks, date)
        } catch {
            logger.error("Failed to decode remote bookmarks: \(error.localizedDescription)")
            return nil
        }
    }

    func observeRemoteChanges(handler: @escaping () -> Void) {
        self.changeHandler = handler
        NotificationCenter.default.addObserver(
            self,
            selector: #selector(storeDidChange(_:)),
            name: NSUbiquitousKeyValueStore.didChangeExternallyNotification,
            object: store
        )
    }

    @objc private func storeDidChange(_ notification: Notification) {
        guard let userInfo = notification.userInfo,
              let reason = userInfo[NSUbiquitousKeyValueStoreChangeReasonKey] as? Int else { return }

        // Only act on server changes or initial sync.
        if reason == NSUbiquitousKeyValueStoreServerChange ||
           reason == NSUbiquitousKeyValueStoreInitialSyncChange {
            logger.info("iCloud KVS external change detected (reason=\(reason))")
            DispatchQueue.main.async { [weak self] in
                self?.changeHandler?()
            }
        }
    }

    deinit {
        NotificationCenter.default.removeObserver(self)
    }
}

// MARK: - Local Mock (for testing)

/// A no-op sync provider for unit tests or when iCloud is unavailable.
final class LocalBookmarkSyncProvider: BookmarkSyncProvider {
    var pushedBookmarks: [BookmarkEntry] = []
    var pushedTimestamp: Date?
    var mockRemote: (bookmarks: [BookmarkEntry], lastModified: Date)?
    var changeHandler: (() -> Void)?

    func push(bookmarks: [BookmarkEntry], lastModified: Date) {
        pushedBookmarks = bookmarks
        pushedTimestamp = lastModified
    }

    func pull() -> (bookmarks: [BookmarkEntry], lastModified: Date)? {
        return mockRemote
    }

    func observeRemoteChanges(handler: @escaping () -> Void) {
        self.changeHandler = handler
    }

    /// Simulate an external change notification.
    func simulateRemoteChange() {
        changeHandler?()
    }
}
