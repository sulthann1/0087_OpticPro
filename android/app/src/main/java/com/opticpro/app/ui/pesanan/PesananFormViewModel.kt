package com.opticpro.app.ui.pesanan

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.remote.FrameDto
import com.opticpro.app.data.remote.HargaLensaDto
import com.opticpro.app.data.remote.PesananDto
import com.opticpro.app.data.remote.PesananRequest
import com.opticpro.app.data.remote.ResepDto
import com.opticpro.app.data.repository.ApiResult
import com.opticpro.app.data.repository.FrameRepository
import com.opticpro.app.data.repository.PesananRepository
import com.opticpro.app.data.repository.ResepRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PesananFormState(
    val frames: List<FrameDto> = emptyList(),
    val reseps: List<ResepDto> = emptyList(),
    val harga: HargaLensaDto? = null,
    val frameId: Int? = null,
    val resepId: Int? = null,
    val jenisLensa: String = "Single Vision",
    val coating: String = "Tanpa",
    val catatan: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val saved: Boolean = false,
) {
    val perkiraan: Int?
        get() = hitungPerkiraan(frames.firstOrNull { it.id == frameId }?.harga, jenisLensa, coating, harga)
}

@HiltViewModel
class PesananFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: PesananRepository,
    private val frameRepo: FrameRepository,
    private val resepRepo: ResepRepository,
) : ViewModel() {
    private val id: Int? = savedStateHandle.get<Int>("id")
    private val presetFrame: Int? = savedStateHandle.get<Int>("frameId")?.takeIf { it > 0 }
    val isEdit = id != null

    private val _state = MutableStateFlow(PesananFormState())
    val state: StateFlow<PesananFormState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val frames = frameRepo.listAll()
            val reseps = resepRepo.listVerified()
            val harga = repo.hargaLensa()
            if (frames !is ApiResult.Success || reseps !is ApiResult.Success || harga !is ApiResult.Success) {
                val message = listOf(frames, reseps, harga).filterIsInstance<ApiResult.Failure>().first().message
                _state.update { it.copy(loading = false, error = message) }
                return@launch
            }
            var existing: PesananDto? = null
            if (id != null) {
                when (val e = repo.get(id)) {
                    is ApiResult.Success -> existing = e.data
                    is ApiResult.Failure -> {
                        _state.update { it.copy(loading = false, error = e.message) }
                        return@launch
                    }
                }
            }
            _state.update {
                it.copy(
                    frames = frames.data.items,
                    reseps = reseps.data,
                    harga = harga.data,
                    frameId = existing?.frameId ?: presetFrame,
                    resepId = existing?.resepId ?: reseps.data.singleOrNull()?.id,
                    jenisLensa = existing?.jenisLensa ?: it.jenisLensa,
                    coating = existing?.coating ?: it.coating,
                    catatan = existing?.catatan.orEmpty(),
                    loading = false,
                )
            }
        }
    }

    private fun edit(field: String, block: (PesananFormState) -> PesananFormState) =
        _state.update { block(it).copy(error = null, fieldErrors = it.fieldErrors - field) }

    fun onFrame(v: Int) = edit("frame_id") { it.copy(frameId = v) }
    fun onResep(v: Int) = edit("resep_id") { it.copy(resepId = v) }
    fun onJenis(v: String) = edit("jenis_lensa") { it.copy(jenisLensa = v) }
    fun onCoating(v: String) = edit("coating") { it.copy(coating = v) }
    fun onCatatan(v: String) = edit("catatan") { it.copy(catatan = v) }

    fun submit() {
        val s = _state.value
        if (s.saving || s.loading) return
        val resep = s.reseps.firstOrNull { it.id == s.resepId }
        val errors = buildMap {
            if (s.frameId == null) put("frame_id", "Pilih frame")
            if (resep == null) put("resep_id", "Pilih resep terverifikasi")
            if (resep != null && s.jenisLensa in JENIS_BUTUH_ADD && resep.addValue == null) {
                put("jenis_lensa", "Lensa ${s.jenisLensa} membutuhkan nilai ADD pada resep")
            }
        }
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }
        val frameId = s.frameId ?: return
        val resepId = resep?.id ?: return
        val body = PesananRequest(resepId, frameId, s.jenisLensa, s.coating, s.catatan.trim().ifEmpty { null })
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            when (val r = repo.save(id, body)) {
                is ApiResult.Success -> _state.update { it.copy(saving = false, saved = true) }
                is ApiResult.Failure -> _state.update { it.copy(saving = false, error = r.message, fieldErrors = r.fieldErrors) }
            }
        }
    }
}