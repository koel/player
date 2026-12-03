package phanan.koel.shared.player

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import phanan.koel.shared.stores.AlbumStore
import phanan.koel.shared.stores.ArtistStore
import phanan.koel.shared.stores.FavoriteStore
import phanan.koel.shared.stores.GenreStore
import phanan.koel.shared.stores.PlayableStore
import phanan.koel.shared.stores.PlaylistStore
import phanan.koel.shared.stores.PodcastStore
import phanan.koel.shared.stores.RadioStationStore
import phanan.koel.shared.stores.RecentlyPlayedStore
import phanan.koel.shared.stores.SearchStore
import phanan.koel.shared.support.Fixtures
import phanan.koel.shared.support.Harness
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MediaRequestsTest {
    private val h = Harness()
    private val playables = PlayableStore(h.api)
    private val albums = AlbumStore(h.api, playables)
    private val artists = ArtistStore(h.api, playables, albums)
    private val podcasts = PodcastStore(h.api)
    private val radioStations = RadioStationStore(h.api)
    private val search = SearchStore(h.api, playables, albums, artists, podcasts, radioStations, h.preferences)
    private val engine = FakeAudioEngine()

    private fun TestScope.requests(): Pair<MediaRequests, PlayerController> {
        val player = PlayerController(
            api = h.api,
            playables = playables,
            session = h.session,
            preferences = h.preferences,
            scope = backgroundScope,
            engine = engine,
            localFileUrl = { null },
            onPlayRegistered = {},
            crossfadeSeconds = { 0 },
            normalizationGain = { 0.0 },
            playbackSpeed = { 1.0 },
            episodeProgress = { 0.0 },
            radioNowPlaying = { null },
            isOffline = { false },
            random = Random(42),
        )
        val requests = MediaRequests(
            search,
            playables,
            PlaylistStore(h.api, playables),
            GenreStore(h.api),
            FavoriteStore(h.api, playables),
            RecentlyPlayedStore(h.api, playables),
            radioStations,
            podcasts,
            player,
        )
        return requests to player
    }

    private fun songs(vararg ids: String) = Fixtures.list(*ids.map { Fixtures.song(it) }.toTypedArray())

    private fun searchFinds(
        songs: List<JsonObject> = emptyList(),
        albums: List<JsonObject> = emptyList(),
        artists: List<JsonObject> = emptyList(),
    ) = h.on(HttpMethod.Get, "search") {
        buildJsonObject {
            put("songs", JsonArray(songs))
            put("albums", JsonArray(albums))
            put("artists", JsonArray(artists))
        }.toString()
    }

    private fun nothingElseNamedSo() {
        h.on(HttpMethod.Get, "playlists") { "[]" }
        h.on(HttpMethod.Get, "genres") { "[]" }
        h.on(HttpMethod.Get, "radio/stations") { "[]" }
        h.on(HttpMethod.Get, "podcasts") { "[]" }
        h.on(HttpMethod.Get, "search/songs") { "[]" }
    }

    private suspend fun MediaRequests.songs(request: MediaRequest) = resolve(request) as? MediaMatch.Playables

    private suspend fun MediaRequests.ids(request: MediaRequest) = songs(request)?.playables?.map { it.id }

    @Test
    fun anAlbumRequestPlaysTheAlbumNamedExactlyInOrder() = runTest(UnconfinedTestDispatcher()) {
        searchFinds(albums = listOf(Fixtures.album("al1", "Abbey Road Live"), Fixtures.album("al2", "Abbey Road")))
        h.on(HttpMethod.Get, "albums/al2/songs") { songs("s1", "s2") }

        val match = requests().first.songs(MediaRequest(MediaKind.ALBUM, name = "abbey road"))

        assertEquals(listOf("s1", "s2"), match?.playables?.map { it.id })
        assertEquals(false, match?.shuffle)
    }

    @Test
    fun anAlbumRequestPrefersTheNamedArtist() = runTest(UnconfinedTestDispatcher()) {
        searchFinds(albums = listOf(Fixtures.album("al1", "Greatest Hits", artistName = "Queen"), Fixtures.album("al2", "Greatest Hits", artistName = "ABBA")))
        h.on(HttpMethod.Get, "albums/al2/songs") { songs("s1") }

        assertEquals(listOf("s1"), requests().first.ids(MediaRequest(MediaKind.ALBUM, name = "Greatest Hits", artist = "abba")))
    }

    @Test
    fun anArtistRequestShufflesTheirSongs() = runTest(UnconfinedTestDispatcher()) {
        searchFinds(artists = listOf(Fixtures.artist("ar1", "Radiohead")))
        h.on(HttpMethod.Get, "artists/ar1/songs") { songs("s1", "s2") }

        val match = requests().first.songs(MediaRequest(MediaKind.ARTIST, name = "Radiohead"))

        assertEquals(listOf("s1", "s2"), match?.playables?.map { it.id })
        assertEquals(true, match?.shuffle)
    }

    @Test
    fun namingOnlyAnArtistPlaysTheArtist() = runTest(UnconfinedTestDispatcher()) {
        searchFinds(artists = listOf(Fixtures.artist("ar1", "Radiohead")))
        h.on(HttpMethod.Get, "artists/ar1/songs") { songs("s1") }

        assertEquals(listOf("s1"), requests().first.ids(MediaRequest(MediaKind.SONG, artist = "Radiohead")))
    }

    @Test
    fun aSongRequestPlaysTheSongByTheNamedArtist() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "search/songs") {
            Fixtures.list(Fixtures.song("s1", "Creep", artistName = "Stone Temple Pilots"), Fixtures.song("s2", "Creep", artistName = "Radiohead"))
        }

        assertEquals(listOf("s2"), requests().first.ids(MediaRequest(MediaKind.SONG, name = "Creep", artist = "Radiohead")))
    }

    @Test
    fun aPlaylistRequestFindsItWithoutTheWordMy() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "playlists") { Fixtures.list(Fixtures.playlist("p1", "Road Trip")) }
        h.on(HttpMethod.Get, "playlists/p1/songs") { songs("s1", "s2") }

        assertEquals(listOf("s1", "s2"), requests().first.ids(MediaRequest(MediaKind.PLAYLIST, name = "my road trip")))
    }

    @Test
    fun askingForFavoritesPlaysTheFavorites() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "songs/favorite") { songs("s1") }

        assertEquals(listOf("s1"), requests().first.ids(MediaRequest(name = "my liked songs")))
    }

    @Test
    fun askingForRecentlyPlayedPlaysThem() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "songs/recently-played") { songs("s2", "s1") }

        assertEquals(listOf("s2", "s1"), requests().first.ids(MediaRequest(MediaKind.PLAYLIST, name = "Recently Played")))
    }

    @Test
    fun aRadioStationRequestTunesIn() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "radio/stations") { Fixtures.list(Fixtures.radioStation("r1", name = "Jazz FM")) }
        val (requests, player) = requests()

        assertTrue(requests.play(MediaRequest(MediaKind.RADIO_STATION, name = "jazz fm")))

        assertEquals("r1", player.state.value.radioStation?.id)
    }

    @Test
    fun withoutAKindARadioStationNamedExactlyTunesIn() = runTest(UnconfinedTestDispatcher()) {
        nothingElseNamedSo()
        searchFinds()
        h.on(HttpMethod.Get, "radio/stations") { Fixtures.list(Fixtures.radioStation("r1", name = "Jazz FM")) }

        assertEquals("r1", (requests().first.resolve(MediaRequest(name = "Jazz FM")) as? MediaMatch.Station)?.station?.id)
    }

    @Test
    fun aPodcastPlaysItsNewestEpisodeFirst() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "podcasts") { Fixtures.list(Fixtures.podcast("p1", "The Daily")) }
        h.on(HttpMethod.Get, "podcasts/p1/episodes") {
            Fixtures.list(Fixtures.episode("e1", createdAt = "2026-01-01T00:00:00Z"), Fixtures.episode("e2", createdAt = "2026-02-01T00:00:00Z"))
        }

        assertEquals(listOf("e2", "e1"), requests().first.ids(MediaRequest(MediaKind.PODCAST, name = "the daily")))
    }

    @Test
    fun aPodcastRequestPicksUpEpisodesAddedSinceTheLastOne() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "podcasts") { Fixtures.list(Fixtures.podcast("p1", "The Daily")) }
        h.on(HttpMethod.Get, "podcasts/p1/episodes") { Fixtures.list(Fixtures.episode("e1", createdAt = "2026-01-01T00:00:00Z")) }
        val requests = requests().first
        requests.resolve(MediaRequest(MediaKind.PODCAST, name = "The Daily"))
        h.on(HttpMethod.Get, "podcasts/p1/episodes") {
            Fixtures.list(Fixtures.episode("e1", createdAt = "2026-01-01T00:00:00Z"), Fixtures.episode("e2", createdAt = "2026-02-01T00:00:00Z"))
        }

        assertEquals(listOf("e2", "e1"), requests.ids(MediaRequest(MediaKind.PODCAST, name = "The Daily")))
    }

    @Test
    fun aPodcastRequestNamingAnEpisodePlaysThatEpisode() = runTest(UnconfinedTestDispatcher()) {
        nothingElseNamedSo()
        h.on(HttpMethod.Get, "search/songs") { Fixtures.list(Fixtures.song("s1", "Episode 42"), Fixtures.episode("e1", title = "Episode 42")) }

        assertEquals(listOf("e1"), requests().first.ids(MediaRequest(MediaKind.PODCAST, name = "Episode 42")))
    }

    @Test
    fun aGenreGetsRandomSongsFromTheServer() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "genres") { Fixtures.list(Fixtures.genre("g1", "Jazz")) }
        h.on(HttpMethod.Get, "genres/g1/songs/queue") { songs("s1") }

        assertEquals(listOf("s1"), requests().first.ids(MediaRequest(genre = "jazz")))
        assertEquals("genres/g1/songs/queue?limit=500&random=1", h.requests.last().path)
    }

    @Test
    fun aPlaylistNamedWithMyIsFoundBeforeOneWithout() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "playlists") { Fixtures.list(Fixtures.playlist("p1", "Way"), Fixtures.playlist("p2", "My Way")) }
        h.on(HttpMethod.Get, "playlists/p2/songs") { songs("s2") }

        assertEquals(listOf("s2"), requests().first.ids(MediaRequest(MediaKind.PLAYLIST, name = "My Way")))
    }

    @Test
    fun withoutAKindAPlaylistNamedExactlyComesBeforeAnArtist() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "playlists") { Fixtures.list(Fixtures.playlist("p1", "Radiohead")) }
        h.on(HttpMethod.Get, "playlists/p1/songs") { songs("s1") }
        searchFinds(artists = listOf(Fixtures.artist("ar1", "Radiohead")))

        assertEquals(listOf("s1"), requests().first.ids(MediaRequest(name = "Radiohead")))
    }

    @Test
    fun withoutAKindAnArtistNamedExactlyComesBeforeAnAlbum() = runTest(UnconfinedTestDispatcher()) {
        nothingElseNamedSo()
        searchFinds(albums = listOf(Fixtures.album("al1", "Weezer")), artists = listOf(Fixtures.artist("ar1", "Weezer")))
        h.on(HttpMethod.Get, "artists/ar1/songs") { songs("s1") }

        assertEquals(listOf("s1"), requests().first.ids(MediaRequest(name = "Weezer")))
    }

    @Test
    fun withoutAKindOrAnExactNameTheTopSongPlays() = runTest(UnconfinedTestDispatcher()) {
        nothingElseNamedSo()
        searchFinds(songs = listOf(Fixtures.song("s1", "Creep (Acoustic)")), albums = listOf(Fixtures.album("al1", "Creepy Tales")))

        assertEquals(listOf("s1"), requests().first.ids(MediaRequest(name = "creep")))
    }

    @Test
    fun nothingFoundMatchesNothing() = runTest(UnconfinedTestDispatcher()) {
        nothingElseNamedSo()
        searchFinds()

        val (requests, player) = requests()

        assertNull(requests.resolve(MediaRequest(name = "nothing like it")))
        assertFalse(requests.play(MediaRequest(name = "nothing like it")))
        assertTrue(player.state.value.queue.isEmpty())
    }

    @Test
    fun askingToShuffleShufflesEvenAnAlbum() = runTest(UnconfinedTestDispatcher()) {
        searchFinds(albums = listOf(Fixtures.album("al1", "Abbey Road")))
        h.on(HttpMethod.Get, "albums/al1/songs") { songs("s1") }

        assertEquals(true, requests().first.songs(MediaRequest(MediaKind.ALBUM, name = "Abbey Road", shuffle = true))?.shuffle)
    }

    @Test
    fun playingAMatchReplacesTheQueueAndStarts() = runTest(UnconfinedTestDispatcher()) {
        searchFinds(albums = listOf(Fixtures.album("al1", "Abbey Road")))
        h.on(HttpMethod.Get, "albums/al1/songs") { songs("s1", "s2") }
        val (requests, player) = requests()

        assertTrue(requests.play(MediaRequest(MediaKind.ALBUM, name = "Abbey Road")))

        assertEquals(listOf("s1", "s2"), player.state.value.queue.map { it.id })
        assertEquals("s1", player.state.value.current?.id)
    }

    @Test
    fun namingNothingResumesTheQueue() = runTest(UnconfinedTestDispatcher()) {
        val (requests, player) = requests()
        player.replaceQueue(playables.sync(JsonArray(listOf(Fixtures.song("s1")))), shuffle = false, autoPlay = false)

        assertTrue(requests.play(MediaRequest()))

        assertEquals(listOf("s1"), player.state.value.queue.map { it.id })
        assertTrue(h.requestsTo(HttpMethod.Get, "queue/fetch").isEmpty())
    }

    @Test
    fun namingNothingResumesAPausedRadioStation() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "radio/stations") { Fixtures.list(Fixtures.radioStation("r1", name = "Jazz FM")) }
        val (requests, player) = requests()
        requests.play(MediaRequest(MediaKind.RADIO_STATION, name = "Jazz FM"))
        player.pause()

        assertTrue(requests.play(MediaRequest()))

        assertEquals("r1", player.state.value.radioStation?.id)
        assertTrue(h.requestsTo(HttpMethod.Get, "queue/fetch").isEmpty())
    }

    @Test
    fun namingNothingWithAnEmptyQueueShufflesTheLibrary() = runTest(UnconfinedTestDispatcher()) {
        h.on(HttpMethod.Get, "queue/fetch") { songs("s1", "s2") }
        val (requests, player) = requests()

        assertTrue(requests.play(MediaRequest()))

        assertEquals(setOf("s1", "s2"), player.state.value.queue.map { it.id }.toSet())
    }
}
