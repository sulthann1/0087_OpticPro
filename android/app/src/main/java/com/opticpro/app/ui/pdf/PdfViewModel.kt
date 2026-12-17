package com.opticpro.app.ui.pdf

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.local.FileStore
import com.opticpro.app.data.local.PdfGenerator
import com.opticpro.app.data.local.PdfNames
import com.opticpro.app.data.remote.PesananDto
import com.opticpro.app.data.remote.ResepDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

data class SavedPdf(val name: String, val uri: Uri)

data class PdfUiState(
    val busy: Boolean = false,
    val saved: SavedPdf? = null,
    val error: String? = null,
)

@HiltViewModel
class PdfViewModel @Inject constructor(private val files: FileStore) : ViewModel() {
    private val _state = MutableStateFlow(PdfUiState())
    val state: StateFlow<PdfUiState> = _state.asStateFlow()

    fun saveKartuResep(resep: ResepDto) = save(PdfNames.kartuResep(resep.id, resep.tanggalPeriksa)) { PdfGenerator.kartuResep(resep) }

    fun saveNota(pesanan: PesananDto) = save(PdfNames.nota(pesanan.kodePesanan)) { PdfGenerator.nota(pesanan) }

    // REQ-FIL-07: pembuatan dan penyimpanan PDF berjalan di luar main thread
    private fun save(name: String, render: () -> ByteArray) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, saved = null) }
            try {
                val uri = withContext(Dispatchers.IO) { files.savePdf(name, render()) }
                _state.update { it.copy(busy = false, saved = SavedPdf(name, uri)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = "Gagal menyimpan PDF: ${e.message ?: "kesalahan tak dikenal"}") }
            }
        }
    }
}