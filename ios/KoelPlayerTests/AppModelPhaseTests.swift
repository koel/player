@testable import KoelPlayer
import Testing

@MainActor
struct AppModelPhaseTests {
    @Test func tellsTheCoreWhenItGoesOffline() async {
        let app = AppModel.shared

        app.goOffline()
        #expect(await eventually { app.phase == .offline && app.core.isOffline })

        app.reconnect()
        #expect(await eventually { !app.core.isOffline })
    }

    private func eventually(_ condition: () -> Bool) async -> Bool {
        for _ in 0..<40 where !condition() {
            try? await Task.sleep(for: .milliseconds(50))
        }
        return condition()
    }
}
