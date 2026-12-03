package phanan.koel.shared.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import phanan.koel.shared.json.FlexibleBooleanSerializer

/** A folder of the server's media library, as the media browser shows it. */
@Serializable
data class Folder(
    val id: String,
    val name: String,
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("is_uploads") @Serializable(FlexibleBooleanSerializer::class) val isUploads: Boolean = false,
)
