package com.opticpro.app.ui.pesanan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.remote.PesananDto
import com.opticpro.app.data.repository.ApiResult
import com.opticpro.app.data.repository.PesananRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PesananListState(
    val items: List<PesananDto> = emptyList(),
    val query: String = "",
    val status: String? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val page: Int = 0,
    val endReached: Boolean = false,
)

@HiltViewModel
class PesananListViewModel @Inject constructor(private val repo: PesananRepository) : ViewModel() {
    private val _state = MutableStateFlow(PesananListState())
    val state: StateFlow<PesananListState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        refresh()
        viewModelScope.launch { repo.changes.collect { refresh() } }
    }

    fun onQuery(q: String) {
        _state.update { it.copy(query = q) }
        job?.cancel()
        job = viewModelScope.launch {
            delay(500)
            load(reset = true)
        }
    }

    fun onStatus(status: String?) {
        _state.update { it.copy(status = status) }
        refresh()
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
        when (val r = repo.list(s.query, s.status, page)) {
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