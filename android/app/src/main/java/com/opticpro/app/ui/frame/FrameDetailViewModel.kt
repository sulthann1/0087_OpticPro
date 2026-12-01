package com.opticpro.app.ui.frame

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.remote.FrameDto
import com.opticpro.app.data.repository.ApiResult
import com.opticpro.app.data.repository.FrameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FrameDetailState(
    val frame: FrameDto? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val deleting: Boolean = false,
    val deleted: Boolean = false,
    val deleteError: String? = null,
)

@HiltViewModel
class FrameDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: FrameRepository,
) : ViewModel() {
    private val id: Int = checkNotNull(savedStateHandle["id"])
    private val _state = MutableStateFlow(FrameDetailState())
    val state: StateFlow<FrameDetailState> = _state.asStateFlow()

    init {
        load()
        // Setelah frame diubah dari layar form, muat ulang (kecuali sedang menghapus)
        viewModelScope.launch {
            repo.changes.collect { if (!_state.value.deleting && !_state.value.deleted) load() }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.frame == null, error = null) }
            when (val r = repo.get(id)) {
                is ApiResult.Success -> _state.update { it.copy(frame = r.data, loading = false) }
                is ApiResult.Failure -> _state.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun delete() {
        if (_state.value.deleting) return
        viewModelScope.launch {
            _state.update { it.copy(deleting = true, deleteError = null) }
            when (val r = repo.delete(id)) {
                is ApiResult.Success -> _state.update { it.copy(deleting = false, deleted = true) }
                is ApiResult.Failure -> _state.update { it.copy(deleting = false, deleteError = r.message) }
            }
        }
    }
}