package phanan.koel.shared.stores

import phanan.koel.shared.onMain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.json.KoelJson
import phanan.koel.shared.models.Episode
import phanan.koel.shared.models.Podcast
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.minutes

class PodcastStore internal constructor(private val api: ApiClient) : Resettable() {
    internal val vault = Vault<Podcast> { it.id }
    private val list = vault.liveList()

    /** The podcasts the user is subscribed to. */
    val podcasts: StateFlow<List<Podcast>> = list.items

    fun byId(id: String): Podcast? = vault[id]

    fun observe(id: String): Flow<Podcast?> = vault.observe(id)

    @Throws(Exception::class)
    suspend fun fetchAll(): Unit = onMain {
        list.ids = vault.sync(fetchSubscriptions()).map(Podcast::id)
    }

    /** Like [fetchAll], but also drops podcasts cached by [resolve] so their state is reloaded. */
    @Throws(Exception::class)
    suspend fun refresh(): Unit = onMain {
        val subscriptions = fetchSubscriptions()
        vault.clear()
        list.ids = vault.sync(subscriptions).map(Podcast::id)
    }

    @Throws(Exception::class)
    suspend fun toggleFavorite(podcast: Podcast): Unit = onMain {
        api.toggleFavorite(vault, podcast, "podcast", Podcast::favorite) { copy(favorite = it) }
    }

    /** Removes the podcast right away, and puts it back if the server refuses. */
    @Throws(Exception::class)
    suspend fun unsubscribe(podcast: Podcast): Unit = onMain {
        list.removeOptimistically(podcast.id) { api.delete("podcasts/${podcast.id}/subscriptions") }
        vault.remove(podcast.id)
    }

    @Throws(Exception::class)
    suspend fun add(url: String): Podcast = onMain {
        val json = api.post("podcasts", buildJsonObject { put("url", url) }, timeout = FEED_FETCH_TIMEOUT)
        val podcast = vault.sync(KoelJson.decodeFromJsonElement(Podcast.serializer(), json))
        list.append(listOf(podcast.id))
        podcast
    }

    @Throws(Exception::class)
    suspend fun resolve(id: String, forceRefresh: Boolean = false): Podcast = onMain {
        vault.resolve(id, forceRefresh) { api.get("podcasts/$id", Podcast.serializer()) }
    }

    /** The saved playback position of the episode in seconds, or 0 when unknown. */
    @Throws(Exception::class)
    suspend fun episodeProgress(episode: Episode): Double = onMain {
        try {
            resolve(episode.podcastId).state.progresses[episode.id] ?: 0.0
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            0.0
        }
    }

    internal fun sync(podcasts: List<Podcast>): List<Podcast> = vault.sync(podcasts)

    override fun reset() {
        list.ids = emptyList()
        vault.clear()
    }

    private suspend fun fetchSubscriptions(): List<Podcast> = api.getList("podcasts", Podcast.serializer())

    internal companion object {
        /** Koel fetches and parses the whole feed before it answers, allowing itself up to five minutes. */
        val FEED_FETCH_TIMEOUT = 5.minutes
    }
}
