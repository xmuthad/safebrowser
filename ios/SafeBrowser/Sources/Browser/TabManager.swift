import Foundation
import WebKit
import os.log

// MARK: - Tab Model

struct Tab: Identifiable, Equatable {
    let id: UUID
    let webView: WKWebView
    var title: String
    var url: URL?
    var lastAccessed: Date
    /// Restored URL not loaded yet; loads lazily when the tab first becomes active.
    var pendingLoadURL: URL? = nil

    init(webView: WKWebView, title: String = "New Tab", url: URL? = nil) {
        self.id = UUID()
        self.webView = webView
        self.title = title
        self.url = url
        self.lastAccessed = Date()
    }

    static func == (lhs: Tab, rhs: Tab) -> Bool {
        return lhs.id == rhs.id
    }
}

// MARK: - Persisted State

private struct TabState: Codable {
    let id: String
    let url: String?
    let title: String
}

// MARK: - Tab Manager

protocol TabManagerDelegate: AnyObject {
    func tabManager(_ manager: TabManager, didSwitchTo tab: Tab)
    func tabManager(_ manager: TabManager, didAdd tab: Tab)
    func tabManager(_ manager: TabManager, didRemove tab: Tab, at index: Int)
    func tabManager(_ manager: TabManager, didUpdate tab: Tab)
    func tabManagerDidUpdateTabCount(_ manager: TabManager)
}

/// Manages a pool of WKWebView-backed tabs.
/// Handles creation, switching, removal, and persistence of tab state to UserDefaults.
class TabManager {

    static let shared = TabManager()

    weak var delegate: TabManagerDelegate?

    private let logger = Logger(subsystem: "com.safechrome.browser", category: "tabs")
    private let persistenceKey = "tabManager.savedTabs"
    private let activeTabKey = "tabManager.activeTabId"
    private let maxTabs = 20

    private(set) var tabs: [Tab] = []
    private(set) var currentIndex: Int = 0

    var currentTab: Tab? {
        guard !tabs.isEmpty, currentIndex < tabs.count else { return nil }
        return tabs[currentIndex]
    }

    var tabCount: Int { tabs.count }

    // MARK: - Lifecycle

    private init() {}

    /// Call once from BrowserViewController.viewDidLoad to restore or create initial tab.
    func bootstrap(configuration: WKWebViewConfiguration) {
        if let restored = restoreTabs(configuration: configuration), !restored.isEmpty {
            tabs = restored
            logger.info("Restored \(self.tabs.count) tab(s)")
        } else {
            let tab = createTab(configuration: configuration)
            tabs = [tab]
            logger.info("Created initial tab")
        }
        currentIndex = clampedActiveIndex()
        loadPendingURL(at: currentIndex)
        delegate?.tabManager(self, didSwitchTo: tabs[currentIndex])
        delegate?.tabManagerDidUpdateTabCount(self)
    }

    // MARK: - Public API

    @discardableResult
    func addNewTab(configuration: WKWebViewConfiguration, url: URL? = nil) -> Tab {
        if tabs.count >= maxTabs {
            logger.warning("Max tabs reached (\(self.maxTabs))")
            // Remove oldest inactive tab
            if let idx = tabs.enumerated().filter({ $0.offset != currentIndex }).min(by: { $0.element.lastAccessed < $1.element.lastAccessed })?.offset {
                removeTab(at: idx)
            }
        }

        let tab = createTab(configuration: configuration)
        tabs.append(tab)
        currentIndex = tabs.count - 1
        delegate?.tabManager(self, didAdd: tab)
        delegate?.tabManager(self, didSwitchTo: tab)
        delegate?.tabManagerDidUpdateTabCount(self)

        if let url = url {
            tab.webView.load(URLRequest(url: url))
        }

        saveTabs()
        return tab
    }

    func switchToTab(at index: Int) {
        guard index >= 0, index < tabs.count else { return }
        currentIndex = index
        tabs[index].lastAccessed = Date()
        loadPendingURL(at: index)
        delegate?.tabManager(self, didSwitchTo: tabs[index])
        saveTabs()
    }

    func removeTab(at index: Int) {
        guard index >= 0, index < tabs.count else { return }
        let removed = tabs.remove(at: index)
        delegate?.tabManager(self, didRemove: removed, at: index)

        if tabs.isEmpty {
            // Shouldn't happen in practice; caller should ensure at least 1 tab exists.
            logger.warning("All tabs removed")
        } else {
            currentIndex = min(currentIndex, tabs.count - 1)
            loadPendingURL(at: currentIndex)
            delegate?.tabManager(self, didSwitchTo: tabs[currentIndex])
        }
        delegate?.tabManagerDidUpdateTabCount(self)
        saveTabs()
    }

    func closeCurrentTab(configuration: WKWebViewConfiguration) {
        guard !tabs.isEmpty else { return }
        removeTab(at: currentIndex)
        if tabs.isEmpty {
            let newTab = addNewTab(configuration: configuration)
            newTab.webView.load(URLRequest(url: URL(string: "https://www.google.com")!))
        }
    }

    func updateCurrentTab(title: String?, url: URL?) {
        guard !tabs.isEmpty, currentIndex < tabs.count else { return }
        if let title = title, !title.isEmpty {
            tabs[currentIndex].title = title
        }
        tabs[currentIndex].url = url
        tabs[currentIndex].lastAccessed = Date()
        delegate?.tabManager(self, didUpdate: tabs[currentIndex])
        saveTabs()
    }

    // MARK: - Persistence

    func saveTabs() {
        let states = tabs.map { tab in
            TabState(id: tab.id.uuidString, url: tab.url?.absoluteString, title: tab.title)
        }
        if let data = try? JSONEncoder().encode(states) {
            UserDefaults.standard.set(data, forKey: persistenceKey)
        }
        if let current = currentTab {
            UserDefaults.standard.set(current.id.uuidString, forKey: activeTabKey)
        }
    }

    private func restoreTabs(configuration: WKWebViewConfiguration) -> [Tab]? {
        guard let data = UserDefaults.standard.data(forKey: persistenceKey),
              let states = try? JSONDecoder().decode([TabState].self, from: data),
              !states.isEmpty else {
            return nil
        }

        var restoredTabs: [Tab] = []
        let savedActiveId = UserDefaults.standard.string(forKey: activeTabKey)
        var activeIdx = 0

        for (index, state) in states.enumerated() {
            let webView = WKWebView(frame: .zero, configuration: configuration)
            let url = state.url.flatMap { URL(string: $0) }
            var tab = Tab(webView: webView, title: state.title, url: url)
            tab.pendingLoadURL = url
            restoredTabs.append(tab)
            if state.id == savedActiveId {
                activeIdx = index
            }
        }

        currentIndex = activeIdx
        return restoredTabs
    }

    private func clampedActiveIndex() -> Int {
        let savedId = UserDefaults.standard.string(forKey: activeTabKey)
        if let id = savedId, let idx = tabs.firstIndex(where: { $0.id.uuidString == id }) {
            return idx
        }
        return max(0, min(currentIndex, tabs.count - 1))
    }

    // MARK: - Private helpers

    private func loadPendingURL(at index: Int) {
        guard index >= 0, index < tabs.count, let url = tabs[index].pendingLoadURL else { return }
        tabs[index].pendingLoadURL = nil
        tabs[index].webView.load(URLRequest(url: url))
    }

    private func createTab(configuration: WKWebViewConfiguration) -> Tab {
        let webView = WKWebView(frame: .zero, configuration: configuration)
        webView.allowsBackForwardNavigationGestures = true
        return Tab(webView: webView)
    }
}
