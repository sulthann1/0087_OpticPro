package com.opticpro.app.ui.resep

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.remote.ResepDto
import com.opticpro.app.data.repository.ApiResult
import com.opticpro.app.data.repository.ResepRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ResepDetailState(
    val resep: ResepDto? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val deleted: Boolean = false,
    val actionError: String? = null,
)

@HiltViewModel
class ResepDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: ResepRepository,
) : ViewModel() {
    private val id: Int = checkNotNull(savedStateHandle["id"])
    private val _state = MutableStateFlow(ResepDetailState())
    val state: StateFlow<ResepDetailState> = _state.asStateFlow()

    init {
        load()
        // Muat ulang setelah resep diubah dari layar form (kecuali sedang menghapus)
        viewModelScope.launch {
            repo.changes.collect { if (!_state.value.busy && !_state.value.deleted) load() }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.resep == null, error = null) }
            when (val r = repo.get(id)) {
                is ApiResult.Success -> _state.update { it.copy(resep = r.data, loading = false) }
                is ApiResult.Failure -> _state.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    // Hanya ADMIN yang diizinkan backend; tombolnya juga hanya tampil untuk ADMIN
    fun verify() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, actionError = null) }
            when (val r = repo.verify(id)) {
                is ApiResult.Success -> _state.update { it.copy(busy = false, resep = r.data) }
                is ApiResult.Failure -> _state.update { it.copy(busy = false, actionError = r.message) }
            }
        }
    }

    fun delete() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, actionError = null) }
            when (val r = repo.delete(id)) {
                is ApiResult.Success -> _state.update { it.copy(busy = false, deleted = true) }
                is ApiResult.Failure -> _state.update { it.copy(busy = false, actionError = r.message) }
            }
        }
    }
}