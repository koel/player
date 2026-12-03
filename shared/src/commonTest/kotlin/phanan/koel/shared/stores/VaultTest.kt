package phanan.koel.shared.stores

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class VaultTest {
    private data class Item(val id: String, val label: String)

    private val vault = Vault<Item> { it.id }

    @Test
    fun syncReplacesKnownEntitiesAndDropsDuplicates() {
        vault.sync(listOf(Item("1", "old")))

        val synced = vault.sync(listOf(Item("1", "new"), Item("2", "two"), Item("1", "new")))

        assertEquals(listOf(Item("1", "new"), Item("2", "two")), synced)
        assertEquals("new", vault["1"]?.label)
    }

    @Test
    fun liveListsFollowUpdatesImmediatelyAndKeepTheirOrder() {
        vault.sync(listOf(Item("1", "one"), Item("2", "two")))
        val live = vault.liveList().apply { ids = listOf("2", "1", "missing") }

        vault.update("1") { it.copy(label = "ONE") }
        assertEquals(listOf(Item("2", "two"), Item("1", "ONE")), live.items.value)

        live.append(listOf("1", "3"))
        vault.sync(Item("3", "three"))
        assertEquals(listOf("two", "ONE", "three"), live.items.value.map { it.label })

        live.prepend("3")
        live.remove("2")
        assertEquals(listOf("three", "ONE"), live.items.value.map { it.label })
    }

    @Test
    fun liveSnapshotsResolveAgainstTheLatestEntities() = runTest {
        vault.sync(listOf(Item("1", "one")))
        val live = vault.live(listOf("1"))

        vault.update("1") { it.copy(label = "changed") }

        assertEquals(listOf(Item("1", "changed")), live.first())
    }

    @Test
    fun observingFollowsOneEntity() = runTest {
        vault.sync(Item("1", "one"))
        val observed = vault.observe("1")

        vault.update("1") { it.copy(label = "changed") }

        assertEquals(Item("1", "changed"), observed.first())
    }

    @Test
    fun resolvingFetchesOnlyWhenUncachedOrForced() = runTest {
        var fetches = 0
        val fetch = suspend { Item("1", "fetched ${++fetches}") }

        assertEquals("fetched 1", vault.resolve("1", forceRefresh = false, fetch).label)
        assertEquals("fetched 1", vault.resolve("1", forceRefresh = false, fetch).label)
        assertEquals("fetched 2", vault.resolve("1", forceRefresh = true, fetch).label)
        assertEquals("fetched 2", vault["1"]?.label)
    }

    @Test
    fun replacingAllDropsEntitiesNoLongerThere() {
        vault.sync(listOf(Item("1", "one"), Item("2", "two")))

        vault.replaceAll(listOf(Item("2", "TWO")))

        assertNull(vault["1"])
        assertEquals("TWO", vault["2"]?.label)
    }

    @Test
    fun anOptimisticRemovalIsUndoneInPlaceWhenTheRequestFails() = runTest {
        vault.sync(listOf(Item("1", "one"), Item("2", "two"), Item("3", "three")))
        val live = vault.liveList().apply { ids = listOf("1", "2", "3") }
        var idsDuringRequest = emptyList<String>()

        assertFailsWith<IllegalStateException> {
            live.removeOptimistically("2") {
                idsDuringRequest = live.ids
                error("refused")
            }
        }
        live.removeOptimistically("3") {}

        assertEquals(listOf("1", "3"), idsDuringRequest)
        assertEquals(listOf("1", "2"), live.ids)
    }

    @Test
    fun filteredViewsFollowTheListAndItsEntities() {
        vault.sync(listOf(Item("1", "keep"), Item("2", "drop")))
        val live = vault.liveList().apply { ids = listOf("1", "2") }
        val kept = live.filtered { it.label == "keep" }

        vault.update("2") { it.copy(label = "keep") }
        live.remove("1")

        assertEquals(listOf(Item("2", "keep")), kept.value)
    }
}
