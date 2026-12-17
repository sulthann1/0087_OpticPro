package com.opticpro.app.ui.pdf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.local.FileStore
import com.opticpro.app.data.local.SavedFile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class FilesState(
    val files: List<SavedFile> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class FilesViewModel @Inject constructor(private val store: FileStore) : ViewModel() {
    private val _state = MutableStateFlow(FilesState())
    val state: StateFlow<FilesState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { runCatching { store.list() } }
            _state.update {
                list.fold(
                    onSuccess = { files -> it.copy(files = files, loading = false, error = null) },
                    onFailure = { e -> it.copy(loading = false, error = "Gagal membaca file: ${e.message}") },
                )
            }
        }
    }

    fun delete(file: SavedFile) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { store.delete(file) }
            if (!ok) _state.update { it.copy(error = "File tidak dapat dihapus") }
            refresh()
        }
    }
}