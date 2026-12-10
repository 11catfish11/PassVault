package com.passvault.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.passvault.app.data.Categorizer
import com.passvault.app.data.Category
import com.passvault.app.data.VaultItem
import com.passvault.app.data.VaultStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class CategorySection(val category: Category, val items: List<VaultItem>)

data class VaultState(
    val items: List<VaultItem> = emptyList(),
    val query: String = "",
    val filter: Category? = null,
    val loading: Boolean = true,
    val unreadable: Boolean = false,
) {
    val search: String get() = query.trim()

    val filtered: List<VaultItem>
        get() {
            val needle = search.lowercase()
            return items.filter { item ->
                val matchesFilter = filter == null || item.category == filter
                matchesFilter && (needle.isEmpty() || item.matches(needle))
            }
        }

    val sections: List<CategorySection>
        get() = filtered
            .groupBy { it.category }
            .map { (category, group) ->
                CategorySection(category, group.sortedByDescending { it.updatedAt })
            }
            .sortedWith(
                compareByDescending<CategorySection> { it.items.size }
                    .thenBy { it.category.ordinal },
            )

    fun countOf(category: Category): Int = items.count { it.category == category }

    /** Only the folders that hold something, busiest first: the list files itself. */
    val foldersInUse: List<Category>
        get() = Category.entries
            .filter { countOf(it) > 0 }
            .sortedWith(compareByDescending<Category> { countOf(it) }.thenBy { it.ordinal })

    private fun VaultItem.matches(needle: String): Boolean =
        title.lowercase().contains(needle) ||
            username.lowercase().contains(needle) ||
            url.lowercase().contains(needle) ||
            notes.lowercase().contains(needle) ||
            category.label.lowercase().contains(needle)
}

class VaultViewModel(app: Application) : AndroidViewModel(app) {

    private val store = VaultStore(app)

    private val _state = MutableStateFlow(VaultState())
    val state: StateFlow<VaultState> = _state.asStateFlow()

    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { store.load() }
            _state.update {
                if (loaded == null) {
                    it.copy(loading = false, unreadable = true)
                } else {
                    it.copy(items = loaded, loading = false)
                }
            }
        }
    }

    fun lock() {
        _locked.value = true
    }

    fun unlock() {
        _locked.value = false
    }

    fun search(query: String) = _state.update { it.copy(query = query) }

    fun filter(category: Category?) = _state.update { it.copy(filter = category) }

    fun draft(): VaultItem = VaultItem.draft(UUID.randomUUID().toString())

    fun isNew(item: VaultItem): Boolean = _state.value.items.none { it.id == item.id }

    /**
     * Files [item] and returns the category it landed in, so the screen can say so.
     * An automatic item is re-read on every save; a hand-filed one stays put.
     */
    fun save(item: VaultItem): Category {
        val existing = _state.value.items.firstOrNull { it.id == item.id }
        val resolved = if (item.automatic) {
            Categorizer.classify(item.title, item.username, item.url, item.notes)
        } else {
            item.category
        }
        val saved = item.copy(
            category = resolved,
            createdAt = existing?.createdAt ?: item.createdAt,
            updatedAt = System.currentTimeMillis(),
        )
        val next = if (existing == null) {
            _state.value.items + saved
        } else {
            _state.value.items.map { if (it.id == saved.id) saved else it }
        }
        write(next)
        return resolved
    }

    fun delete(id: String): VaultItem? {
        val current = _state.value.items
        val removed = current.firstOrNull { it.id == id } ?: return null
        write(current.filterNot { it.id == id })
        return removed
    }

    fun restore(item: VaultItem) {
        write(_state.value.items + item)
    }

    private fun write(items: List<VaultItem>) {
        _state.update { it.copy(items = items) }
        viewModelScope.launch(Dispatchers.IO) { store.save(items) }
    }
}
