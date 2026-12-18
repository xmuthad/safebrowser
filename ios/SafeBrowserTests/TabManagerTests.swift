import XCTest
import WebKit
@testable import SafeBrowser

final class TabManagerTests: XCTestCase {

    private var tabManager: TabManager!

    override func setUp() {
        super.setUp()
        // Reset UserDefaults to avoid cross-test pollution
        UserDefaults.standard.removeObject(forKey: "tabManager.savedTabs")
        UserDefaults.standard.removeObject(forKey: "tabManager.activeTabId")
        tabManager = TabManager.shared
    }

    private func makeConfig() -> WKWebViewConfiguration {
        return WKWebViewConfiguration()
    }

    // MARK: - Bootstrap

    func testBootstrapCreatesInitialTab() {
        tabManager.bootstrap(configuration: makeConfig())
        XCTAssertEqual(tabManager.tabCount, 1)
        XCTAssertNotNil(tabManager.currentTab)
        XCTAssertEqual(tabManager.currentIndex, 0)
    }

    // MARK: - Add Tab

    func testAddNewTabIncreasesCount() {
        tabManager.bootstrap(configuration: makeConfig())
        let initialCount = tabManager.tabCount

        tabManager.addNewTab(configuration: makeConfig())
        XCTAssertEqual(tabManager.tabCount, initialCount + 1)
        XCTAssertEqual(tabManager.currentIndex, tabManager.tabCount - 1, "Newly added tab should become active")
    }

    // MARK: - Switch Tab

    func testSwitchToTab() {
        tabManager.bootstrap(configuration: makeConfig())
        tabManager.addNewTab(configuration: makeConfig())
        tabManager.addNewTab(configuration: makeConfig())

        tabManager.switchToTab(at: 0)
        XCTAssertEqual(tabManager.currentIndex, 0)

        tabManager.switchToTab(at: 2)
        XCTAssertEqual(tabManager.currentIndex, 2)
    }

    func testSwitchToInvalidIndexIsNoop() {
        tabManager.bootstrap(configuration: makeConfig())
        tabManager.switchToTab(at: 99)
        XCTAssertEqual(tabManager.currentIndex, 0)

        tabManager.switchToTab(at: -1)
        XCTAssertEqual(tabManager.currentIndex, 0)
    }

    // MARK: - Remove Tab

    func testRemoveTabDecrementsCount() {
        tabManager.bootstrap(configuration: makeConfig())
        tabManager.addNewTab(configuration: makeConfig())
        tabManager.addNewTab(configuration: makeConfig())
        XCTAssertEqual(tabManager.tabCount, 3)

        tabManager.removeTab(at: 1)
        XCTAssertEqual(tabManager.tabCount, 2)
    }

    func testCloseCurrentTabKeepsAtLeastOneTab() {
        tabManager.bootstrap(configuration: makeConfig())
        XCTAssertEqual(tabManager.tabCount, 1)

        tabManager.closeCurrentTab(configuration: makeConfig())
        XCTAssertGreaterThanOrEqual(tabManager.tabCount, 1, "Must always have at least one tab")
    }

    // MARK: - Update Tab

    func testUpdateCurrentTab() {
        tabManager.bootstrap(configuration: makeConfig())
        let url = URL(string: "https://example.com")!
        tabManager.updateCurrentTab(title: "Example", url: url)

        XCTAssertEqual(tabManager.currentTab?.title, "Example")
        XCTAssertEqual(tabManager.currentTab?.url, url)
    }

    // MARK: - Max Tab Limit

    func testMaxTabLimitRecyclesOldest() {
        tabManager.bootstrap(configuration: makeConfig())
        // Add up to max
        for _ in 1..<20 {
            tabManager.addNewTab(configuration: makeConfig())
        }
        XCTAssertEqual(tabManager.tabCount, 20)

        // Adding one more should still succeed (oldest inactive removed)
        tabManager.addNewTab(configuration: makeConfig())
        XCTAssertEqual(tabManager.tabCount, 20)
    }
}
