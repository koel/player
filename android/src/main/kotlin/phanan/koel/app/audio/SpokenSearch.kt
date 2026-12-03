package phanan.koel.app.audio

import android.app.SearchManager
import android.content.Intent
import android.os.Bundle
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import phanan.koel.app.AppModel
import phanan.koel.shared.player.MediaKind
import phanan.koel.shared.player.MediaRequest

/**
 * What Google Assistant passes with "play … on Koel": the words, and what they name when it can tell, as
 * `MediaStore` extras.
 */
data class SpokenSearch(
    val query: String,
    val focus: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val genre: String? = null,
    val playlist: String? = null,
) {
    val request: MediaRequest
        get() = when (focus) {
            MediaStore.Audio.Artists.ENTRY_CONTENT_TYPE -> MediaRequest(MediaKind.ARTIST, name = artist ?: query)
            MediaStore.Audio.Albums.ENTRY_CONTENT_TYPE -> MediaRequest(MediaKind.ALBUM, name = album ?: query, artist = artist)
            MediaStore.Audio.Media.ENTRY_CONTENT_TYPE -> MediaRequest(MediaKind.SONG, name = title ?: query, artist = artist)
            MediaStore.Audio.Playlists.ENTRY_CONTENT_TYPE -> MediaRequest(MediaKind.PLAYLIST, name = playlist ?: query)
            MediaStore.Audio.Genres.ENTRY_CONTENT_TYPE -> MediaRequest(MediaKind.GENRE, name = genre ?: query)
            RADIO_FOCUS -> MediaRequest(MediaKind.RADIO_STATION, name = query)
            else -> MediaRequest(name = query)
        }

    companion object {
        private const val RADIO_FOCUS = "vnd.android.cursor.item/radio"

        /** Null for an item picked from the library, which comes with an ID instead of a search. */
        fun of(item: MediaItem): SpokenSearch? {
            if (item.mediaId.isNotEmpty()) return null
            return of(item.requestMetadata.searchQuery, item.requestMetadata.extras)
        }

        /** Assistant's "play from search" intent, sent straight to the app. */
        fun of(intent: Intent): SpokenSearch? {
            if (intent.action != MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) return null
            return of(intent.getStringExtra(SearchManager.QUERY).orEmpty(), intent.extras)
        }

        private fun of(query: String?, extras: Bundle?): SpokenSearch? = query?.let {
            SpokenSearch(
                query = it,
                focus = extras?.getString(MediaStore.EXTRA_MEDIA_FOCUS),
                title = extras?.getString(MediaStore.EXTRA_MEDIA_TITLE),
                artist = extras?.getString(MediaStore.EXTRA_MEDIA_ARTIST),
                album = extras?.getString(MediaStore.EXTRA_MEDIA_ALBUM),
                genre = extras?.getString(MediaStore.EXTRA_MEDIA_GENRE),
                playlist = extras?.getString(MediaStore.EXTRA_MEDIA_PLAYLIST),
            )
        }
    }
}

/** Starts the core without a screen when Assistant wakes the app. False when nothing matched. */
suspend fun AppModel.play(spoken: SpokenSearch): Boolean {
    launchWithoutScreen()
    return core.mediaRequests.play(spoken.request)
}
