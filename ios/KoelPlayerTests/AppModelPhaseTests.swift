@testable import KoelPlayer
import Testing

@MainActor
struct AppModelPhaseTests {
    @Test func tellsTheCoreWhenItGoesOffline() {
        let app = AppModel.shared

        app.goOffline()
        #expect(app.core.isOffline)

        app.reconnect()
        #expect(!app.core.isOffline)
    }
}
