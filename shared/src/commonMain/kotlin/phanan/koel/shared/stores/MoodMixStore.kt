package phanan.koel.shared.stores

import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.models.MoodMix
import phanan.koel.shared.models.Playable
import phanan.koel.shared.onMain

class MoodMixStore internal constructor(private val api: ApiClient, private val playables: PlayableStore) {
    /** A fresh random pick each time; empty while too few songs are analyzed. */
    @Throws(Exception::class)
    suspend fun fetchSongs(mix: MoodMix): List<Playable> = onMain {
        playables.sync(api.get("mood-mixes/${mix.slug}"))
    }
}
