import Foundation
import Observation
import UIKit
@preconcurrency import Shared

@Observable
final class AppModel {
    /// One for the phone and CarPlay screens alike.
    static let shared = AppModel()

    private(set) var phase = AppPhase.launching {
        didSet { core.isOffline = phase.isWithoutServer }
    }

    let core: KoelCore
    let player: PlayerModel
    let navigator = Navigator()
    let toasts = Toasts()
    let connectivity = Connectivity()
    let downloadedIds: Live<Set<String>>
    let downloadingIds: Live<Set<String>>
    let downloadProgress: Live<[String: KotlinDouble]>
    var sheet: AppSheet?
    var isNowPlayingPresented = false
    @ObservationIgnored private let mediaControls: SystemMediaControls
    @ObservationIgnored private let widgets: WidgetPublisher
    @ObservationIgnored private let launchSteps: PhoneLaunchSteps
    @ObservationIgnored private let appLaunch: AppLaunch

    init() {
        AudioSession.configure()

        let documents = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        core = KoelCoreFactoryKt.createKoelCore(
            keyValueStore: NativeKeyValueStore(),
            documentsPath: documents.path(percentEncoded: false),
            audioEngine: AVPlayerEngine()
        )
        player = PlayerModel(controller: core.player)
        mediaControls = SystemMediaControls(player: core.player)
        widgets = WidgetPublisher(player: core.player, recentlyPlayed: core.recentlyPlayed)
        downloadedIds = Live(core.downloads.downloadedIds)
        downloadingIds = Live(core.downloads.downloading)
        downloadProgress = Live(core.downloads.progress)
        Task { [downloads = core.downloads] in
            for await _ in downloads.downloadedIds { DownloadsBackupExclusion.apply(in: documents) }
        }
        launchSteps = PhoneLaunchSteps(core: core, connectivity: connectivity)
        appLaunch = AppLaunch(steps: launchSteps)
        launchSteps.app = self
        Task { [weak self, appLaunch] in
            for await phase in appLaunch.phase { self?.phase = phase }
        }
        Task { await reconnectWhenOnline() }
    }

    var isOffline: Bool { phase == .offline }

    var serverActions: ServerActions { ServerActions(isOffline: isOffline) }

    func isDownloaded(_ playable: any Playable) -> Bool {
        downloadedIds.value.contains(playable.id)
    }

    func isDownloading(_ playable: any Playable) -> Bool {
        downloadingIds.value.contains(playable.id)
    }

    func launch() async {
        try? await appLaunch.launch()
    }

    func loadLibrary() async throws {
        try await appLaunch.loadData()
    }

    func launchWithoutScreen() async {
        try? await appLaunch.launchWithoutScreen()
    }

    func didLogIn() {
        appLaunch.didLogIn()
    }

    func goOffline() {
        appLaunch.goOffline()
    }

    /// Back online after browsing downloads offline: start over to load the library.
    func reconnect() {
        appLaunch.reconnect()
    }

    private func reconnectWhenOnline() async {
        for await isOnline in Observations({ self.connectivity.isOnline }) where isOnline {
            await reconnectIfStranded()
        }
    }

    func reconnectIfStranded() async {
        try? await appLaunch.reconnectIfStranded(isOnline: connectivity.isOnline)
    }

    func logOut() async {
        appLaunch.logOut()
        try? await core.logout()
        forgetScreens()
    }

    /// Whoever logs in next starts from Home rather than the previous session's screens.
    fileprivate func forgetScreens() {
        navigator.reset()
        sheet = nil
        isNowPlayingPresented = false
    }

    /// Now Playing covers the tabs, so it closes for the pushed screen to show.
    func open(_ route: Route) {
        isNowPlayingPresented = false
        navigator.push(route)
    }

    func openSearch() {
        isNowPlayingPresented = false
        navigator.focusSearch()
    }
}

/// What the shared launch asks of the iPhone app.
private final class PhoneLaunchSteps: NSObject, @preconcurrency LaunchSteps {
    weak var app: AppModel?
    private let core: KoelCore
    private let connectivity: Connectivity

    init(core: KoelCore, connectivity: Connectivity) {
        self.core = core
        self.connectivity = connectivity
    }

    var isScreenShown: Bool {
        UIApplication.shared.connectedScenes.contains { scene in
            scene.session.role == .windowApplication
                && [.foregroundActive, .foregroundInactive].contains(scene.activationState)
        }
    }

    var hasConfirmedUser: Bool {
        core.auth.currentUser.value != nil
    }

    func __prepareLaunch(completionHandler: @escaping @Sendable ((any Error)?) -> Void) {
        reply(to: { completionHandler($1) }) { [self] in
            core.migrateFlutterData()
            #if DEBUG
            await startUITestSessionIfAsked()
            #endif
        }
    }

    func __hasConnection(completionHandler: @escaping @Sendable (KotlinBoolean?, (any Error)?) -> Void) {
        reply(to: completionHandler) { [connectivity] in
            KotlinBoolean(value: await connectivity.currentStatus())
        }
    }

    func __fetchUser(completionHandler: @escaping @Sendable (KotlinBoolean?, (any Error)?) -> Void) {
        reply(to: completionHandler) { [self] in
            let isLoggedIn = try await core.auth.fetchCurrentUser() != nil
            if !isLoggedIn { app?.forgetScreens() }
            return KotlinBoolean(value: isLoggedIn)
        }
    }

    func __loadData(completionHandler: @escaping @Sendable ((any Error)?) -> Void) {
        reply(to: { completionHandler($1) }) { [core] in
            try await core.loadData()
        }
    }

    private func reply<Value>(
        to completionHandler: @escaping @Sendable (Value?, (any Error)?) -> Void,
        with work: @escaping () async throws -> Value
    ) {
        Task {
            do {
                completionHandler(try await work(), nil)
            } catch {
                completionHandler(nil, error)
            }
        }
    }

    #if DEBUG
    /// UI tests hand over their mock server's host, and its token to start logged in.
    private func startUITestSessionIfAsked() async {
        guard let host = UITestLaunch.host else { return }
        try? await core.logout()
        app?.navigator.reset()
        guard let token = UITestLaunch.token else { return }
        core.auth.startSession(host: host, apiToken: token, audioToken: token)
    }
    #endif
}

#if DEBUG
/// What UI tests pass at launch to skip the login form.
enum UITestLaunch {
    static var host: String? { ProcessInfo.processInfo.environment["KOEL_UI_TEST_HOST"] }
    static var token: String? { ProcessInfo.processInfo.environment["KOEL_UI_TEST_TOKEN"] }
    static var isRunning: Bool { host != nil }
}
#endif
