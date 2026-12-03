package phanan.koel.shared.session

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import phanan.koel.shared.json.FlexibleBooleanSerializer
import phanan.koel.shared.json.FlexibleIntSerializer
import phanan.koel.shared.json.FlexibleStringSerializer

data class ServerInfo(
    val version: SemanticVersion,
    val cdnUrl: String?,
    val useLastFm: Boolean,
    val songCount: Int,
    val koelPlus: Boolean = false,
    val usesMediaBrowser: Boolean = false,
    val usesMoodMixes: Boolean = false,
) {
    fun supports(feature: Feature): Boolean = version >= feature.minimumVersion
}

/** The server facts in `GET /data`. */
@Serializable
internal data class ServerInfoPayload(
    @SerialName("current_version") @Serializable(FlexibleStringSerializer::class) val currentVersion: String = "",
    @SerialName("cdn_url") val cdnUrl: String? = null,
    @SerialName("uses_last_fm") @Serializable(FlexibleBooleanSerializer::class) val useLastFm: Boolean = false,
    @SerialName("song_count") @Serializable(FlexibleIntSerializer::class) val songCount: Int? = null,
    @SerialName("koel_plus") val koelPlus: KoelPlusPayload? = null,
    @SerialName("uses_media_browser") @Serializable(FlexibleBooleanSerializer::class) val usesMediaBrowser: Boolean = false,
    @SerialName("uses_mood_mixes") @Serializable(FlexibleBooleanSerializer::class) val usesMoodMixes: Boolean = false,
) {
    fun toServerInfo() = ServerInfo(
        version = SemanticVersion.parse(currentVersion),
        cdnUrl = cdnUrl,
        useLastFm = useLastFm,
        songCount = songCount ?: 0,
        koelPlus = koelPlus?.active ?: false,
        usesMediaBrowser = usesMediaBrowser,
        usesMoodMixes = usesMoodMixes,
    )
}

@Serializable
internal data class KoelPlusPayload(@Serializable(FlexibleBooleanSerializer::class) val active: Boolean = false)

enum class Feature(internal val minimumVersion: SemanticVersion) {
    PODCASTS(SemanticVersion(7, 0, 0)),
    QUEUE_STATE_SYNC(SemanticVersion(6, 11, 6)),
    RADIO_STATIONS(SemanticVersion(7, 13, 0)),
    FAVORITE_ENTITIES(SemanticVersion(7, 11, 0)),
    CUSTOM_PLAYLIST_ORDER(SemanticVersion(7, 0, 2)),
    CUSTOM_FAVORITES_ORDER(SemanticVersion(9, 0, 0)),
}

data class SemanticVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<SemanticVersion> {
    override fun compareTo(other: SemanticVersion): Int =
        compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })

    companion object {
        /** Accepts "v7.2.1", "7.2" and suffixed builds like "8.0.0-beta". */
        fun parse(raw: String): SemanticVersion {
            val parts = raw.trim().removePrefix("v").substringBefore('-').split('.')
            fun part(index: Int) = parts.getOrNull(index)?.toIntOrNull() ?: 0
            return SemanticVersion(part(0), part(1), part(2))
        }
    }
}
