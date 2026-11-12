package phanan.koel.shared.stores

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import phanan.koel.shared.api.ApiClient

/** Flips the entity's favorite flag right away, and flips it back if the server refuses. */
internal suspend fun <T : Any> ApiClient.toggleFavorite(
    vault: Vault<T>,
    entity: T,
    type: String,
    isFavorite: (T) -> Boolean,
    withFavorite: T.(Boolean) -> T,
) {
    val id = vault.idOf(entity)
    val wasFavorite = isFavorite(vault[id] ?: vault.sync(entity))
    vault.update(id) { it.withFavorite(!wasFavorite) }

    try {
        post("favorites/toggle", buildJsonObject {
            put("type", type)
            put("id", id)
        })
    } catch (error: Exception) {
        vault.update(id) { it.withFavorite(wasFavorite) }
        throw error
    }
}
