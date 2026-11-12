@testable import KoelPlayer
@preconcurrency import Shared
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

    @Test func offlineMenusHideWhatNeedsTheServer() async {
        let app = AppModel.shared
        let station = RadioStation(
            id: "station-1", name: "Station", url: "https://radio.test", logo: nil, description: nil,
            homepageUrl: nil, isPublic: false, favorite: false, permissions: Permissions(edit: true, delete: true)
        )

        app.goOffline()
        #expect(await eventually { app.isOffline })
        #expect(!app.serverActions.offersEdit(station: station))
        #expect(!app.serverActions.offersDelete(station: station))
        #expect(!app.serverActions.offersLibraryChanges)

        app.reconnect()
        #expect(await eventually { !app.isOffline })
        #expect(app.serverActions.offersEdit(station: station))
        #expect(app.serverActions.offersDelete(station: station))
        #expect(app.serverActions.offersLibraryChanges)
    }

    private func eventually(_ condition: () -> Bool) async -> Bool {
        for _ in 0..<40 where !condition() {
            try? await Task.sleep(for: .milliseconds(50))
        }
        return condition()
    }
}
