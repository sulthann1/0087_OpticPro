package com.opticpro.app.ui.frame

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.local.ImageCompressor
import com.opticpro.app.data.repository.ApiResult
import com.opticpro.app.data.repository.FrameInput
import com.opticpro.app.data.repository.FrameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

val BAHAN_OPTIONS = listOf("Plastik", "Metal", "Titanium")
val JENIS_OPTIONS = listOf("Full Rim", "Half Rim", "Rimless")

data class FrameFormState(
    val merk: String = "",
    val namaModel: String = "",
    val bahan: String = BAHAN_OPTIONS.first(),
    val jenisBingkai: String = JENIS_OPTIONS.first(),
    val warna: String = "",
    val harga: String = "",
    val stok: String = "",
    val deskripsi: String = "",
    val existingPhotoUrl: String? = null,
    val photoUri: Uri? = null,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val saved: Boolean = false,
)

@HiltViewModel
class FrameFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: FrameRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val id: Int? = savedStateHandle.get<Int>("id")
    val isEdit = id != null

    private val _state = MutableStateFlow(FrameFormState(loading = id != null))
    val state: StateFlow<FrameFormState> = _state.asStateFlow()

    init {
        if (id != null) viewModelScope.launch {
            when (val r = repo.get(id)) {
                is ApiResult.Success -> {
                    val f = r.data
                    _state.update {
                        it.copy(
                            merk = f.merk, namaModel = f.namaModel, bahan = f.bahan, jenisBingkai = f.jenisBingkai,
                            warna = f.warna, harga = f.harga.toString(), stok = f.stok.toString(),
                            deskripsi = f.deskripsi.orEmpty(), existingPhotoUrl = f.gambarUrl, loading = false,
                        )
                    }
                }
                is ApiResult.Failure -> _state.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    private fun edit(field: String, block: (FrameFormState) -> FrameFormState) =
        _state.update { block(it).copy(error = null, fieldErrors = it.fieldErrors - field) }

    fun onMerk(v: String) = edit("merk") { it.copy(merk = v) }
    fun onModel(v: String) = edit("nama_model") { it.copy(namaModel = v) }
    fun onBahan(v: String) = edit("bahan") { it.copy(bahan = v) }
    fun onJenis(v: String) = edit("jenis_bingkai") { it.copy(jenisBingkai = v) }
    fun onWarna(v: String) = edit("warna") { it.copy(warna = v) }
    fun onHarga(v: String) = edit("harga") { it.copy(harga = v.filter { c -> c.isDigit() }) }
    fun onStok(v: String) = edit("stok") { it.copy(stok = v.filter { c -> c.isDigit() }) }
    fun onDeskripsi(v: String) = edit("deskripsi") { it.copy(deskripsi = v) }
    fun onPhoto(uri: Uri) = edit("foto") { it.copy(photoUri = uri) }

    private fun validate(s: FrameFormState): Map<String, String> = buildMap {
        if (s.merk.isBlank()) put("merk", "Merk wajib diisi")
        if (s.namaModel.isBlank()) put("nama_model", "Nama model wajib diisi")
        if (s.warna.isBlank()) put("warna", "Warna wajib diisi")
        if ((s.harga.toLongOrNull() ?: 0L) < 1L) put("harga", "Harga harus lebih dari 0")
        if (s.stok.isBlank()) put("stok", "Stok wajib diisi (boleh 0)")
    }

    fun submit() {
        val s = _state.value
        if (s.saving || s.loading) return
        val errors = validate(s)
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            var bytes: ByteArray? = null
            if (s.photoUri != null) {
                bytes = withContext(Dispatchers.IO) { ImageCompressor.compress(context, s.photoUri) }
                if (bytes == null) {
                    _state.update { it.copy(saving = false, fieldErrors = it.fieldErrors + ("foto" to "Foto tidak dapat dibaca")) }
                    return@launch
                }
            }
            val input = FrameInput(s.merk, s.namaModel, s.bahan, s.jenisBingkai, s.warna, s.harga, s.stok, s.deskripsi)
            when (val r = repo.save(id, input, bytes)) {
                is ApiResult.Success -> _state.update { it.copy(saving = false, saved = true) }
                is ApiResult.Failure -> _state.update { it.copy(saving = false, error = r.message, fieldErrors = r.fieldErrors) }
            }
        }
    }
}