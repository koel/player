package phanan.koel.shared.models

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

@Serializable(with = PlayableSerializer::class)
sealed interface Playable {
    val id: String
    val title: String
    val length: Double
    val createdAt: String
    val favorite: Boolean
    val playCount: Int
    val artworkUrl: String?

    /** Artist for songs, podcast author for episodes. */
    val subtitle: String

    /** Album for songs, podcast title for episodes. */
    val collectionName: String

    /** What messages call it, as in "Couldn't play this song". */
    val noun: String

    /** Whether it fades into a next item that does too. */
    val supportsCrossfade: Boolean

    /** Whether it picks up where it was left off when played again. */
    val resumesWhereLeftOff: Boolean

    val canTranscode: Boolean
    val hasWaveform: Boolean

    /** Null when it belongs to no album. */
    val albumLink: PlayableLink.Album?

    /** The artist for songs, the podcast for episodes. */
    val creatorLink: PlayableLink

    fun withFavorite(favorite: Boolean): Playable
    fun withPlayCount(playCount: Int): Playable
}

/** A library page a playable leads to. */
sealed interface PlayableLink {
    val id: String
    val goToLabel: String

    data class Album(override val id: String) : PlayableLink {
        override val goToLabel: String get() = "Go to Album"
    }

    data class Artist(override val id: String) : PlayableLink {
        override val goToLabel: String get() = "Go to Artist"
    }

    data class Podcast(override val id: String) : PlayableLink {
        override val goToLabel: String get() = "Go to Podcast"
    }
}

/** Payloads without a type, like those cached by early app versions, are songs. */
internal object PlayableSerializer : JsonContentPolymorphicSerializer<Playable>(Playable::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<Playable> =
        when (val type = element.playableType) {
            null, SONG_TYPE -> Song.serializer()
            EPISODE_TYPE -> Episode.serializer()
            else -> throw SerializationException("Unknown playable type \"$type\".")
        }
}

/** Skips items of a type this app doesn't know, so one of them doesn't fail the whole list. */
internal object PlayableListSerializer : JsonTransformingSerializer<List<Playable>>(ListSerializer(PlayableSerializer)) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
        JsonArray(element.jsonArray.filter { it.playableType in setOf(null, SONG_TYPE, EPISODE_TYPE) })
}

private const val SONG_TYPE = "songs"
private const val EPISODE_TYPE = "episodes"

private val JsonElement.playableType: String?
    get() = (jsonObject["type"] as? JsonPrimitive)?.contentOrNull

fun Playable.matches(keywords: String): Boolean {
    val needle = keywords.lowercase()
    return title.lowercase().contains(needle) ||
        subtitle.lowercase().contains(needle) ||
        collectionName.lowercase().contains(needle)
}
