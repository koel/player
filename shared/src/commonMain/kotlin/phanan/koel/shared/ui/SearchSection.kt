package phanan.koel.shared.ui

import phanan.koel.shared.stores.SearchResult

/** The groups a search result is shown in, in Flutter's order. */
enum class SearchSection(val title: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PODCASTS("Podcasts"),
    RADIO_STATIONS("Radio Stations"),
    ;

    companion object {
        /** The sections with results, leaving out features the server doesn't support. */
        fun visible(result: SearchResult, supportsPodcasts: Boolean, supportsRadioStations: Boolean): List<SearchSection> =
            entries.filter {
                when (it) {
                    SONGS -> result.playables.isNotEmpty()
                    ALBUMS -> result.albums.isNotEmpty()
                    ARTISTS -> result.artists.isNotEmpty()
                    PODCASTS -> supportsPodcasts && result.podcasts.isNotEmpty()
                    RADIO_STATIONS -> supportsRadioStations && result.radioStations.isNotEmpty()
                }
            }
    }
}
