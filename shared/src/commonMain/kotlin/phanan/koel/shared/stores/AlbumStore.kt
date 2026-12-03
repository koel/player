package phanan.koel.shared.stores

import phanan.koel.shared.onMain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.json.int
import phanan.koel.shared.json.string
import phanan.koel.shared.models.Album
import phanan.koel.shared.models.AlbumSortField
import phanan.koel.shared.models.SortOrder

class AlbumStore internal constructor(
    private val api: ApiClient,
    private val playables: PlayableStore,
) : Resettable() {
    internal val vault = Vault<Album> { it.id }

    private val pager = SortedPager(vault, AlbumSortField.NAME) { page, sortField, sortOrder ->
        api.getPage("albums?page=$page&sort=$sortField&order=${sortOrder.value}", ListSerializer(Album.serializer()))
    }

    val sortField: String get() = pager.sortField
    val sortOrder: SortOrder get() = pager.sortOrder

    val items: StateFlow<List<Album>> = pager.items
    val hasMore: StateFlow<Boolean> = pager.hasMore

    fun byId(id: String): Album? = vault[id]

    fun observe(id: String): Flow<Album?> = vault.observe(id)

    @Throws(Exception::class)
    suspend fun loadMore() = onMain { pager.loadMore() }

    /** Without a [sortOrder], keeps the current one, or goes back to ascending when [sortField] changes. */
    @Throws(Exception::class)
    suspend fun refresh(sortField: String = this.sortField, sortOrder: SortOrder? = null): Unit = onMain {
        pager.refresh(sortField, sortOrder)
    }

    @Throws(Exception::class)
    suspend fun resolve(id: String, forceRefresh: Boolean = false): Album = onMain {
        vault.resolve(id, forceRefresh) { api.get("albums/$id", Album.serializer()) }
    }

    @Throws(Exception::class)
    suspend fun toggleFavorite(album: Album): Unit = onMain {
        api.toggleFavorite(vault, album, "album", Album::favorite) { copy(favorite = it) }
    }

    @Throws(Exception::class)
    suspend fun update(album: Album, name: String, year: Int?): Album = onMain {
        val response = api.put("albums/${album.id}", buildJsonObject {
            put("name", name)
            put("year", year)
        }).jsonObject

        val savedName = response.string("name") ?: name
        val savedYear = response.int("year")
        val updated = vault.update(album.id) { it.copy(name = savedName, year = savedYear) }
            ?: vault.sync(album.copy(name = savedName, year = savedYear))

        if (savedName != album.name) playables.applyAlbumRename(album.id, savedName)

        updated
    }

    internal fun sync(albums: List<Album>): List<Album> = vault.sync(albums)

    internal fun applyArtistRename(artistId: String, name: String) =
        vault.updateWhere({ it.artistId == artistId && it.artistName != name }) { it.copy(artistName = name) }

    override fun reset() {
        vault.clear()
        pager.reset()
    }
}
