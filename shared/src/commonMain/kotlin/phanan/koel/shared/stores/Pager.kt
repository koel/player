package phanan.koel.shared.stores

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import phanan.koel.shared.api.Page
import phanan.koel.shared.models.SortOrder

/** A server-paginated list whose entities live in a [Vault]. */
internal class Pager<T : Any>(
    private val vault: Vault<T>,
    private val idOf: (T) -> String,
    private val fetch: suspend (page: Int) -> Page<T>,
) {
    private val list = vault.liveList()
    val items: StateFlow<List<T>> = list.items

    private val hasMoreState = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = hasMoreState.asStateFlow()

    private var nextPage: Int? = 1
    private val mutex = Mutex()

    suspend fun loadMore() = mutex.withLock {
        val page = nextPage ?: return@withLock
        val result = fetch(page)
        list.append(vault.sync(result.items).map(idOf))
        setNextPage(result.nextPage)
    }

    /** Swaps the list only once the first page arrives, so the old one stays visible meanwhile. */
    suspend fun refresh() = mutex.withLock {
        val result = fetch(1)
        list.ids = vault.sync(result.items).map(idOf)
        setNextPage(result.nextPage)
    }

    fun reset() {
        list.ids = emptyList()
        setNextPage(1)
    }

    private fun setNextPage(page: Int?) {
        nextPage = page
        hasMoreState.value = page != null
    }
}

/** A [Pager] over a list the user can sort by field and order. */
internal class SortedPager<T : Any>(
    vault: Vault<T>,
    sortField: String,
    private val fetch: suspend (page: Int, sortField: String, sortOrder: SortOrder) -> Page<T>,
) {
    var sortField: String = sortField
        private set
    var sortOrder: SortOrder = SortOrder.ASC
        private set

    private val pager = Pager(vault, vault.idOf) { page -> fetch(page, this.sortField, sortOrder) }

    val items: StateFlow<List<T>> = pager.items
    val hasMore: StateFlow<Boolean> = pager.hasMore

    suspend fun loadMore() = pager.loadMore()

    /** Without a [sortOrder], keeps the current one, or goes back to ascending when [sortField] changes. */
    suspend fun refresh(sortField: String, sortOrder: SortOrder?) {
        this.sortOrder = sortOrder ?: if (sortField == this.sortField) this.sortOrder else SortOrder.ASC
        this.sortField = sortField
        pager.refresh()
    }

    fun reset() = pager.reset()
}
