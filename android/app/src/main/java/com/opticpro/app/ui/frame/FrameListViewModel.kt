package com.opticpro.app.ui.frame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.remote.FrameDto
import com.opticpro.app.data.repository.ApiResult
import com.opticpro.app.data.repository.FrameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FrameListState(
    val items: List<FrameDto> = emptyList(),
    val query: String = "",
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val page: Int = 0,
    val endReached: Boolean = false,
)

@HiltViewModel
class FrameListViewModel @Inject constructor(private val repo: FrameRepository) : ViewModel() {
    private val _state = MutableStateFlow(FrameListState())
    val state: StateFlow<FrameListState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        refresh()
        // Muat ulang saat data frame berubah (tambah, ubah, hapus)
        viewModelScope.launch { repo.changes.collect { refresh() } }
    }

    fun onQuery(q: String) {
        _state.update { it.copy(query = q) }
        job?.cancel()
        job = viewModelScope.launch {
            delay(500) // debounce
            load(reset = true)
        }
    }

    fun refresh() {
        job?.cancel()
        job = viewModelScope.launch { load(reset = true) }
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || s.endReached || s.error != null) return
        job = viewModelScope.launch { load(reset = false) }
    }

    fun retryMore() {
        _state.update { it.copy(error = null) }
        loadMore()
    }

    private suspend fun load(reset: Boolean) {
        val s = _state.value
        val page = if (reset) 1 else s.page + 1
        _state.update { if (reset) it.copy(loading = true, error = null) else it.copy(loadingMore = true) }
        when (val r = repo.list(s.query, page)) {
            is ApiResult.Success -> _state.update {
                val items = if (reset) r.data.items else it.items + r.data.items
                it.copy(
                    items = items, page = page, loading = false, loadingMore = false, error = null,
                    endReached = items.size >= r.data.total || r.data.items.isEmpty(),
                )
            }
            is ApiResult.Failure -> _state.update { it.copy(loading = false, loadingMore = false, error = r.message) }
        }
    }
}