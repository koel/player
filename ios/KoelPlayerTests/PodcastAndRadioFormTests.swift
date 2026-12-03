@testable import KoelPlayer
@preconcurrency import Shared
import Testing

struct PodcastAndRadioFormTests {
    @Test func stationDraftNeedsANameAndAStreamURL() {
        var draft = RadioStationDraft()
        draft.name = "Jazz FM"
        draft.url = "not a url"
        #expect(!draft.isValid)

        draft.url = " https://jazz.example.com/live "
        #expect(draft.isValid)
        #expect(draft.trimmedURL == "https://jazz.example.com/live")

        draft.name = " "
        #expect(!draft.isValid)
    }

    @Test func stationDraftStartsFromTheEditedStation() {
        let station = RadioStation(
            id: "1",
            name: "Jazz FM",
            url: "https://jazz.example.com/live",
            logo: nil,
            description: "Smooth",
            homepageUrl: nil,
            isPublic: true,
            favorite: false,
            permissions: Permissions(edit: true, delete: true)
        )

        let draft = RadioStationDraft(station: station)

        #expect(draft.name == "Jazz FM")
        #expect(draft.url == "https://jazz.example.com/live")
        #expect(draft.description == "Smooth")
        #expect(draft.isPublic)
    }
}
