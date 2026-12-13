package cc.ctkplayground.steamtracker.ui.ebooks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cc.ctkplayground.steamtracker.data.ApiException
import cc.ctkplayground.steamtracker.data.Ebook
import cc.ctkplayground.steamtracker.data.EbookFolder
import cc.ctkplayground.steamtracker.data.TrackerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface FolderFilter {
    data object All : FolderFilter
    data object Unfiled : FolderFilter
    data class Folder(val id: Int) : FolderFilter
}

data class EbookLibraryUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val ebooks: List<Ebook> = emptyList(),
    /** Ebooks matching the filter on the server (all pages); the list below holds the pages loaded so far. */
    val total: Int = 0,
    val loadingMore: Boolean = false,
    val folders: List<EbookFolder> = emptyList(),
    val totalCount: Int = 0,
    val unfiledCount: Int = 0,
    val filter: FolderFilter = FolderFilter.All,
    val deleteTarget: Ebook? = null,
    val deleting: Boolean = false,
    val savedIds: Set<Int> = emptySet(),
    val savingIds: Set<Int> = emptySet(),
    val offlineOnly: Boolean = false,
) {
    val hasMore: Boolean get() = !offlineOnly && ebooks.size < total
}

private const val EBOOK_PAGE_SIZE = 30

private fun FolderFilter.toQuery(): String? = when (this) {
    FolderFilter.All -> null
    FolderFilter.Unfiled -> "unfiled"
    is FolderFilter.Folder -> id.toString()
}

class EbookLibraryViewModel(
    application: Application,
    private val repository: TrackerRepository,
) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(EbookLibraryUiState())
    val state: StateFlow<EbookLibraryUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    /**
     * Reloads library data. When the list already has items, keeps them on screen
     * ([refreshing] instead of full-screen [loading]).
     */
    fun refresh() {
        viewModelScope.launch {
            val filter = _state.value.filter
            val hasData = _state.value.ebooks.isNotEmpty()
            _state.update {
                it.copy(
                    loading = !hasData,
                    refreshing = hasData,
                    error = null,
                )
            }
            try {
                val firstPage = repository.listEbooksPage(filter.toQuery(), 1, EBOOK_PAGE_SIZE)
                val remoteEbooks = firstPage.ebooks
                // Pruning needs every id; a page or folder view would otherwise look like deleted books.
                // Skipped when the id list can't be fetched, so a hiccup never wipes offline copies.
                val allIds = runCatching { repository.listEbookIds().toSet() }.getOrNull()
                val savedNow = withContext(Dispatchers.IO) {
                    if (allIds != null) {
                        repository.pruneOfflineExcept(allIds, getApplication<Application>().cacheDir)
                    }
                    repository.savedEbookIds()
                }
                withContext(Dispatchers.IO) {
                    remoteEbooks
                        .filter { it.id in savedNow }
                        .forEach { runCatching { repository.syncOfflineProgress(it) } }
                }
                val ebooks = remoteEbooks.map { it.withLocalProgress() }
                val folderData = repository.listEbookFolders()
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        ebooks = ebooks,
                        total = firstPage.total,
                        loadingMore = false,
                        folders = folderData.folders,
                        totalCount = folderData.totalCount,
                        unfiledCount = folderData.unfiledCount,
                        savedIds = repository.savedEbookIds(),
                        offlineOnly = false,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                val saved = repository.offlineEbooks(filter.toQuery())
                val message = e.message ?: "Failed to load ebooks"
                _state.update {
                    if (saved.isEmpty()) {
                        it.copy(loading = false, refreshing = false, error = message, offlineOnly = false)
                    } else {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            ebooks = saved,
                            total = saved.size,
                            loadingMore = false,
                            error = message,
                            savedIds = saved.map { book -> book.id }.toSet(),
                            offlineOnly = true,
                        )
                    }
                }
            }
        }
    }

    /** Loads the next page when the list is scrolled near its end. */
    fun loadMore() {
        val current = _state.value
        if (current.loadingMore || current.loading || current.refreshing || current.deleting || !current.hasMore) return
        val filter = current.filter
        viewModelScope.launch {
            _state.update { it.copy(loadingMore = true) }
            try {
                // A delete shifts later items up, so derive the page from what is loaded and drop repeats.
                val nextPage = _state.value.ebooks.size / EBOOK_PAGE_SIZE + 1
                val response = repository.listEbooksPage(filter.toQuery(), nextPage, EBOOK_PAGE_SIZE)
                val savedNow = repository.savedEbookIds()
                withContext(Dispatchers.IO) {
                    response.ebooks
                        .filter { it.id in savedNow }
                        .forEach { runCatching { repository.syncOfflineProgress(it) } }
                }
                _state.update { cur ->
                    if (cur.filter != filter) return@update cur.copy(loadingMore = false)
                    val known = cur.ebooks.mapTo(HashSet()) { it.id }
                    val fresh = response.ebooks.filter { it.id !in known }.map { it.withLocalProgress() }
                    cur.copy(
                        ebooks = cur.ebooks + fresh,
                        // No new rows means the server list is exhausted; stop asking.
                        total = if (fresh.isEmpty()) cur.ebooks.size else response.total,
                        loadingMore = false,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loadingMore = false, error = e.message ?: "Failed to load more ebooks") }
            }
        }
    }

    fun setFilter(filter: FolderFilter) {
        if (_state.value.filter == filter) return
        _state.update {
            it.copy(
                filter = filter,
                ebooks = emptyList(),
                total = 0,
                loadingMore = false,
                loading = true,
                refreshing = false,
                error = null,
            )
        }
        refresh()
    }

    fun requestDelete(ebook: Ebook) {
        if (_state.value.deleting) return
        _state.update { it.copy(deleteTarget = ebook, error = null) }
    }

    fun cancelDelete() {
        if (_state.value.deleting) return
        _state.update { it.copy(deleteTarget = null) }
    }

    fun confirmDelete() {
        val target = _state.value.deleteTarget ?: return
        if (_state.value.deleting) return
        viewModelScope.launch {
            val snapshot = _state.value
            _state.update {
                it.copy(
                    deleting = true,
                    error = null,
                    ebooks = it.ebooks.filterNot { ebook -> ebook.id == target.id },
                    total = maxOf(0, it.total - 1),
                    totalCount = maxOf(0, it.totalCount - 1),
                    unfiledCount = if (target.folderId == null) {
                        maxOf(0, it.unfiledCount - 1)
                    } else {
                        it.unfiledCount
                    },
                    folders = it.folders.map { folder ->
                        if (folder.id == target.folderId) {
                            folder.copy(ebookCount = maxOf(0, folder.ebookCount - 1))
                        } else {
                            folder
                        }
                    },
                )
            }
            try {
                repository.deleteEbook(target.id)
                repository.clearEbookPdfCache(getApplication<Application>().cacheDir, target.id)
                repository.removeEbookOffline(target.id)
                _state.update {
                    it.copy(
                        deleting = false,
                        deleteTarget = null,
                        savedIds = it.savedIds - target.id,
                    )
                }
            } catch (e: ApiException) {
                _state.update {
                    it.copy(
                        deleting = false,
                        deleteTarget = target,
                        ebooks = snapshot.ebooks,
                        total = snapshot.total,
                        folders = snapshot.folders,
                        totalCount = snapshot.totalCount,
                        unfiledCount = snapshot.unfiledCount,
                        error = e.message,
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        deleting = false,
                        deleteTarget = target,
                        ebooks = snapshot.ebooks,
                        total = snapshot.total,
                        folders = snapshot.folders,
                        totalCount = snapshot.totalCount,
                        unfiledCount = snapshot.unfiledCount,
                        error = e.message ?: "Failed to delete ebook",
                    )
                }
            }
        }
    }

    fun toggleOffline(ebook: Ebook) {
        if (ebook.id in _state.value.savingIds || _state.value.deleting) return
        viewModelScope.launch {
            if (ebook.id in _state.value.savedIds) {
                repository.removeEbookOffline(ebook.id)
                _state.update { state ->
                    state.copy(
                        savedIds = state.savedIds - ebook.id,
                        ebooks = if (state.offlineOnly) {
                            state.ebooks.filterNot { it.id == ebook.id }
                        } else {
                            state.ebooks
                        },
                    )
                }
                return@launch
            }
            _state.update { it.copy(savingIds = it.savingIds + ebook.id, error = null) }
            try {
                withContext(Dispatchers.IO) {
                    repository.saveEbookOffline(ebook, getApplication<Application>().cacheDir)
                }
                _state.update { it.copy(savingIds = it.savingIds - ebook.id, savedIds = it.savedIds + ebook.id) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        savingIds = it.savingIds - ebook.id,
                        error = e.message ?: "Couldn't save this book",
                    )
                }
            }
        }
    }

    private fun Ebook.withLocalProgress(): Ebook {
        val local = repository.readOfflineEbook(id) ?: return this
        return copy(
            currentPage = local.currentPage,
            pageCount = maxOf(pageCount, local.pageCount),
            percentComplete = local.percentComplete,
        )
    }

    companion object {
        fun factory(
            application: Application,
            repository: TrackerRepository,
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return EbookLibraryViewModel(application, repository) as T
            }
        }
    }
}
