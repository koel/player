import XCTest

/// Takes the App Store screenshots against a real server and saves them as PNGs. Runs only when given the server and
/// a folder: `TEST_RUNNER_KOEL_E2E_HOST=… TEST_RUNNER_KOEL_E2E_EMAIL=… TEST_RUNNER_KOEL_E2E_PASSWORD=…
/// TEST_RUNNER_KOEL_SCREENSHOTS_DIR=… [TEST_RUNNER_KOEL_SCREENSHOTS_LYRICS_SONG=…] xcodebuild test -only-testing:KoelPlayerUITests/StoreScreenshots …`
final class StoreScreenshots: XCTestCase {
    private var app: XCUIApplication!
    private var folder: URL!

    override func setUpWithError() throws {
        continueAfterFailure = false
        guard let path = ProcessInfo.processInfo.environment["KOEL_SCREENSHOTS_DIR"] else {
            throw XCTSkip("Set KOEL_SCREENSHOTS_DIR to take the store screenshots.")
        }
        folder = URL(filePath: path)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        app = XCUIApplication()
        app.launch()
    }

    func testTakeStoreScreenshots() throws {
        logInIfNeeded(app, to: try E2EServer.fromEnvironment())

        selectRoot(ofTab: "Home", in: app)
        save("1-home")

        let window = app.windows.firstMatch
        window.coordinate(withNormalizedOffset: CGVector(dx: 0.2, dy: 0.6)).tap()
        XCTAssertTrue(app.buttons["Shuffle"].firstMatch.waitForExistence(timeout: 15), "The first latest album never opened")
        save("3-album")

        window.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.54)).tap()
        let next = app.buttons["Next"].firstMatch
        XCTAssertTrue(next.waitForExistence(timeout: 20), "Playback never started")
        sleep(2)
        next.coordinate(withNormalizedOffset: CGVector(dx: -4, dy: 0.5)).tap()
        XCTAssertTrue(app.buttons["Lyrics and Details"].waitForExistence(timeout: 10), "Now Playing never opened")
        save("2-now-playing")
        app.swipeDown(velocity: .fast)

        selectRoot(ofTab: "Library", in: app)
        save("4-library")

        let searchField = app.searchFields.firstMatch
        for _ in 0..<5 where !searchField.waitForExistence(timeout: 2) {
            app.tabBars.buttons["Search"].tap()
        }
        searchField.tap()
        searchField.typeText(ProcessInfo.processInfo.environment["KOEL_SCREENSHOTS_SEARCH"] ?? "love")
        searchField.typeText("\n")
        save("5-search")

        if let song = ProcessInfo.processInfo.environment["KOEL_SCREENSHOTS_LYRICS_SONG"] {
            selectRoot(ofTab: "Home", in: app)
            app.staticTexts[song].firstMatch.tap()
            sleep(2)
            next.coordinate(withNormalizedOffset: CGVector(dx: -4, dy: 0.5)).tap()
            let details = app.buttons["Lyrics and Details"]
            XCTAssertTrue(details.waitForExistence(timeout: 10), "Now Playing never opened")
            details.tap()
            sleep(20)
            save("6-lyrics")
            app.swipeDown(velocity: .fast)
            if details.waitForExistence(timeout: 3) { app.swipeDown(velocity: .fast) }
        }

        openLibraryList(app, named: "Artists")
        save("8-artists")
        openLibraryList(app, named: "Songs")
        save("7-songs")
    }

    /// Waits for artwork to load before taking the screenshot.
    private func save(_ name: String) {
        sleep(3)
        let data = app.screenshot().pngRepresentation
        XCTAssertNoThrow(try data.write(to: folder.appending(path: "\(name).png")))
    }
}
