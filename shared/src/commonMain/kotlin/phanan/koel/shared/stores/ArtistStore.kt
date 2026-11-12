package phanan.koel.shared.stores

import phanan.koel.shared.onMain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.json.string
import phanan.koel.shared.models.Artist
import phanan.koel.shared.models.ArtistSortField
import phanan.koel.shared.models.SortOrder

class ArtistStore internal constructor(
    private val api: ApiClient,
    private val playables: PlayableStore,
    private val albums: AlbumStore,
) : Resettable() {
    internal val vault = Vault<Artist> { it.id }

    private val pager = SortedPager(vault, ArtistSortField.NAME) { page, sortField, sortOrder ->
        api.getPage("artists?page=$page&sort=$sortField&order=${sortOrder.value}", ListSerializer(Artist.serializer()))
    }

    val sortField: String get() = pager.sortField
    val sortOrder: SortOrder get() = pager.sortOrder

    val items: StateFlow<List<Artist>> = pager.items
    val hasMore: StateFlow<Boolean> = pager.hasMore

    fun byId(id: String): Artist? = vault[id]

    fun observe(id: String): Flow<Artist?> = vault.observe(id)

    @Throws(Exception::class)
    suspend fun loadMore() = onMain { pager.loadMore() }

    /** Without a [sortOrder], keeps the current one, or goes back to ascending when [sortField] changes. */
    @Throws(Exception::class)
    suspend fun refresh(sortField: String = this.sortField, sortOrder: SortOrder? = null): Unit = onMain {
        pager.refresh(sortField, sortOrder)
    }

    @Throws(Exception::class)
    suspend fun resolve(id: String, forceRefresh: Boolean = false): Artist = onMain {
        vault.resolve(id, forceRefresh) { api.get("artists/$id", Artist.serializer()) }
    }

    @Throws(Exception::class)
    suspend fun toggleFavorite(artist: Artist): Unit = onMain {
        api.toggleFavorite(vault, artist, "artist", Artist::favorite) { copy(favorite = it) }
    }

    @Throws(Exception::class)
    suspend fun update(artist: Artist, name: String): Artist = onMain {
        val response = api.put("artists/${artist.id}", buildJsonObject { put("name", name) }).jsonObject

        val savedName = response.string("name") ?: name
        val updated = vault.update(artist.id) { it.copy(name = savedName) }
            ?: vault.sync(artist.copy(name = savedName))

        if (savedName != artist.name) {
            playables.applyArtistRename(artist.id, savedName)
            albums.applyArtistRename(artist.id, savedName)
        }

        updated
    }

    internal fun sync(artists: List<Artist>): List<Artist> = vault.sync(artists)

    override fun reset() {
        vault.clear()
        pager.reset()
    }
}
