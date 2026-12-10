package com.passvault.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.passvault.app.data.Backup
import com.passvault.app.data.Categorizer
import com.passvault.app.data.Category
import com.passvault.app.data.Preferences
import com.passvault.app.data.Settings
import com.passvault.app.data.SortOrder
import com.passvault.app.data.ThemeMode
import com.passvault.app.data.VaultItem
import com.passvault.app.data.VaultStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import javax.crypto.AEADBadTagException

/** A folder with a heading, or one flat stretch of the list when [category] is null. */
data class CategorySection(val category: Category?, val items: List<VaultItem>)

data class VaultState(
    val items: List<VaultItem> = emptyList(),
    val query: String = "",
    val filter: Category? = null,
    val starredOnly: Boolean = false,
    val loading: Boolean = true,
    val unreadable: Boolean = false,
) {
    val search: String get() = query.trim()

    val starred: Int get() = items.count { it.favorite }

    val filtered: List<VaultItem>
        get() {
            val needle = search.lowercase()
            return items.filter { item ->
                (filter == null || item.category == filter) &&
                    (!starredOnly || item.favorite) &&
                    (needle.isEmpty() || item.matches(needle))
            }
        }

    fun sections(sort: SortOrder): List<CategorySection> = when (sort) {
        SortOrder.Category -> filtered
            .groupBy { it.category }
            .map { (category, group) ->
                CategorySection(category, group.sortedByDescending { it.updatedAt })
            }
            .sortedWith(
                compareByDescending<CategorySection> { it.items.size }
                    .thenBy { it.category?.ordinal ?: 0 },
            )

        SortOrder.Recent -> listOf(
            CategorySection(null, filtered.sortedByDescending { it.updatedAt }),
        )

        SortOrder.Alphabetical -> listOf(
            CategorySection(null, filtered.sortedBy { it.title.lowercase() }),
        )
    }

    fun countOf(category: Category): Int = items.count { it.category == category }

    /** Only the folders that hold something, busiest first. */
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

sealed interface BackupResult {
    data class Done(val count: Int) : BackupResult
    data object WrongPassphrase : BackupResult
    data class Failed(val reason: String) : BackupResult
}

class VaultViewModel(app: Application) : AndroidViewModel(app) {

    private val store = VaultStore(app)
    private val preferences = Preferences(app)

    private val _state = MutableStateFlow(VaultState())
    val state: StateFlow<VaultState> = _state.asStateFlow()

    private val _settings = MutableStateFlow(preferences.read())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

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

    fun starredOnly(on: Boolean) = _state.update { it.copy(starredOnly = on) }

    fun setSort(order: SortOrder) = updateSettings { it.copy(sort = order) }

    fun setTheme(mode: ThemeMode) = updateSettings { it.copy(theme = mode) }

    fun setAutoLock(seconds: Int) = updateSettings { it.copy(autoLockSeconds = seconds) }

    fun setClipboard(seconds: Int) = updateSettings { it.copy(clipboardSeconds = seconds) }

    fun setDefaultLength(length: Int) = updateSettings { it.copy(defaultLength = length) }

    fun sizeBytes(): Long = store.sizeBytes()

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

    fun toggleStar(id: String) {
        write(
            _state.value.items.map { item ->
                if (item.id == id) item.copy(favorite = !item.favorite) else item
            },
        )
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

    fun eraseAll() {
        _state.update { it.copy(items = emptyList()) }
        viewModelScope.launch(Dispatchers.IO) { store.erase() }
    }

    /** Writes the vault to [uri] as one passphrase-protected backup. */
    suspend fun saveBackup(uri: Uri, passphrase: CharArray): BackupResult =
        withContext(Dispatchers.IO) {
            try {
                val items = _state.value.items
                val text = Backup.seal(items, passphrase)
                val stream = getApplication<Application>().contentResolver.openOutputStream(uri)
                    ?: return@withContext BackupResult.Failed("That place can't be written to")
                stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                updateSettings { it.copy(lastBackupAt = System.currentTimeMillis()) }
                BackupResult.Done(items.size)
            } catch (t: Throwable) {
                BackupResult.Failed(t.message ?: "The backup couldn't be written")
            } finally {
                passphrase.fill('\u0000')
            }
        }

    /** Replaces the vault with the one in [uri], once [passphrase] opens it. */
    suspend fun loadBackup(uri: Uri, passphrase: CharArray): BackupResult =
        withContext(Dispatchers.IO) {
            try {
                val stream = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?: return@withContext BackupResult.Failed("That file can't be read")
                val text = stream.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(64 * 1024)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BACKUP_BYTES) {
                            return@withContext BackupResult.Failed("That file is too big to be a backup")
                        }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toString("UTF-8")
                }
                val items = Backup.unseal(text, passphrase)
                write(items)
                BackupResult.Done(items.size)
            } catch (wrong: AEADBadTagException) {
                BackupResult.WrongPassphrase
            } catch (t: Throwable) {
                BackupResult.Failed(t.message ?: "That backup couldn't be opened")
            } finally {
                passphrase.fill('\u0000')
            }
        }

    private fun write(items: List<VaultItem>) {
        _state.update { it.copy(items = items) }
        viewModelScope.launch(Dispatchers.IO) { store.save(items) }
    }

    private fun updateSettings(change: (Settings) -> Settings) {
        val next = change(_settings.value)
        _settings.value = next
        preferences.write(next)
    }

    private companion object {
        /** A backup of a password list is small; anything this size is a wrong file. */
        const val MAX_BACKUP_BYTES = 4 * 1024 * 1024
    }
}
