package com.opticpro.app.ui.jadwal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.remote.JadwalDto
import com.opticpro.app.data.repository.ApiResult
import com.opticpro.app.data.repository.JadwalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class JadwalDetailState(
    val jadwal: JadwalDto? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val deleted: Boolean = false,
    val actionError: String? = null,
)

@HiltViewModel
class JadwalDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: JadwalRepository,
) : ViewModel() {
    private val id: Int = checkNotNull(savedStateHandle["id"])
    private val _state = MutableStateFlow(JadwalDetailState())
    val state: StateFlow<JadwalDetailState> = _state.asStateFlow()

    init {
        load()
        // Muat ulang setelah jadwal diubah dari layar form (kecuali sedang menjalankan aksi di layar ini)
        viewModelScope.launch {
            repo.changes.collect { if (!_state.value.busy && !_state.value.deleted) load() }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.jadwal == null, error = null) }
            when (val r = repo.get(id)) {
                is ApiResult.Success -> _state.update { it.copy(jadwal = r.data, loading = false) }
                is ApiResult.Failure -> _state.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    // catatanAdmin wajib untuk penolakan dan pembatalan oleh Admin (dijaga backend)
    fun setStatus(status: String, catatanAdmin: String? = null) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, actionError = null) }
            when (val r = repo.setStatus(id, status, catatanAdmin)) {
                is ApiResult.Success -> _state.update { it.copy(busy = false, jadwal = r.data) }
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