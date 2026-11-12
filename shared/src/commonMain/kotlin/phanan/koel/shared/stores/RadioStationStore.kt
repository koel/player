package phanan.koel.shared.stores

import phanan.koel.shared.onMain
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.json.KoelJson
import phanan.koel.shared.models.RadioStation

class RadioStationStore internal constructor(private val api: ApiClient) : Resettable() {
    internal val vault = Vault<RadioStation> { it.id }
    private val list = vault.liveList()

    val stations: StateFlow<List<RadioStation>> = list.items

    fun byId(id: String): RadioStation? = vault[id]

    @Throws(Exception::class)
    suspend fun fetchAll(): Unit = onMain {
        list.ids = vault.sync(api.getList("radio/stations", RadioStation.serializer())).map(RadioStation::id)
    }

    @Throws(Exception::class)
    suspend fun create(name: String, url: String, description: String? = null, isPublic: Boolean = false): RadioStation = onMain {
        val json = api.post("radio/stations", buildJsonObject {
            put("name", name)
            put("url", url)
            put("is_public", isPublic)
            if (!description.isNullOrEmpty()) put("description", description)
        })

        val station = vault.sync(KoelJson.decodeFromJsonElement(RadioStation.serializer(), json))
        list.append(listOf(station.id))
        station
    }

    @Throws(Exception::class)
    suspend fun update(
        station: RadioStation,
        name: String,
        url: String,
        description: String? = null,
        isPublic: Boolean = false,
    ): Unit = onMain {
        api.put("radio/stations/${station.id}", buildJsonObject {
            put("name", name)
            put("url", url)
            put("description", description.orEmpty())
            put("homepage_url", station.homepageUrl)
            put("is_public", isPublic)
        })

        vault.update(station.id) { it.copy(name = name, url = url, description = description, isPublic = isPublic) }
    }

    /** Removes the station right away, and puts it back if the server refuses. */
    @Throws(Exception::class)
    suspend fun remove(station: RadioStation): Unit = onMain {
        list.removeOptimistically(station.id) { api.delete("radio/stations/${station.id}") }
        vault.remove(station.id)
    }

    @Throws(Exception::class)
    suspend fun toggleFavorite(station: RadioStation): Unit = onMain {
        api.toggleFavorite(vault, station, "radio-station", RadioStation::favorite) { copy(favorite = it) }
    }

    /** The title the station is broadcasting right now, if it reports one. */
    @Throws(Exception::class)
    suspend fun nowPlaying(station: RadioStation): String? = onMain {
        val response = api.get("radio/stations/${station.id}/now-playing") as? JsonObject
        response?.get("stream_title")?.jsonPrimitive?.contentOrNull
    }

    internal fun sync(stations: List<RadioStation>): List<RadioStation> = vault.sync(stations)

    override fun reset() {
        list.ids = emptyList()
        vault.clear()
    }
}
