package com.opticpro.app.ui.pesanan

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.remote.PesananDto
import com.opticpro.app.data.repository.ApiResult
import com.opticpro.app.data.repository.PesananRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PesananDetailState(
    val pesanan: PesananDto? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val deleted: Boolean = false,
    val actionError: String? = null,
)

@HiltViewModel
class PesananDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: PesananRepository,
) : ViewModel() {
    private val id: Int = checkNotNull(savedStateHandle["id"])
    private val _state = MutableStateFlow(PesananDetailState())
    val state: StateFlow<PesananDetailState> = _state.asStateFlow()

    init {
        load()
        // Muat ulang setelah pesanan diubah dari layar form (kecuali sedang menjalankan aksi di layar ini)
        viewModelScope.launch {
            repo.changes.collect { if (!_state.value.busy && !_state.value.deleted) load() }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.pesanan == null, error = null) }
            when (val r = repo.get(id)) {
                is ApiResult.Success -> _state.update { it.copy(pesanan = r.data, loading = false) }
                is ApiResult.Failure -> _state.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun setStatus(status: String) = act { repo.setStatus(id, status) }

    fun setPembayaran(status: String) = act { repo.setPembayaran(id, status) }

    // Menjalankan satu aksi pada pesanan; hasil terbaru dari server langsung dipakai sebagai data layar
    private fun act(call: suspend () -> ApiResult<PesananDto>) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, actionError = null) }
            when (val r = call()) {
                is ApiResult.Success -> _state.update { it.copy(busy = false, pesanan = r.data) }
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