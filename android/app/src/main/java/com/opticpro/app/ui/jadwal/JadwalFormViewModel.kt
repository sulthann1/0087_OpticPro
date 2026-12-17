package com.opticpro.app.ui.jadwal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.remote.JadwalRequest
import com.opticpro.app.data.remote.SlotDto
import com.opticpro.app.data.repository.ApiResult
import com.opticpro.app.data.repository.JadwalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class JadwalFormState(
    val tanggal: String = "",
    val jam: String? = null,
    val keluhan: String = "",
    val originalTanggal: String? = null,
    val originalJam: String? = null,
    val slots: List<SlotDto> = emptyList(),
    val slotsLoading: Boolean = false,
    val slotsError: String? = null,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val saved: Boolean = false,
)

@HiltViewModel
class JadwalFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: JadwalRepository,
) : ViewModel() {
    private val id: Int? = savedStateHandle.get<Int>("id")
    val isEdit = id != null

    private val _state = MutableStateFlow(JadwalFormState(loading = id != null))
    val state: StateFlow<JadwalFormState> = _state.asStateFlow()
    private var slotsJob: Job? = null

    init {
        if (id != null) {
            viewModelScope.launch {
                when (val r = repo.get(id)) {
                    is ApiResult.Success -> {
                        val j = r.data
                        _state.update {
                            it.copy(
                                tanggal = j.tanggal, jam = j.jam, keluhan = j.keluhan.orEmpty(),
                                originalTanggal = j.tanggal, originalJam = j.jam, loading = false,
                            )
                        }
                        loadSlots(j.tanggal, immediate = true)
                    }
                    is ApiResult.Failure -> _state.update { it.copy(loading = false, error = r.message) }
                }
            }
        } else {
            val first = quickDates(LocalDate.now()).first().second
            _state.update { it.copy(tanggal = first) }
            loadSlots(first, immediate = true)
        }
    }

    fun onTanggal(v: String) {
        val clean = v.filter { it.isDigit() || it == '-' }.take(10)
        if (clean == _state.value.tanggal) return
        _state.update {
            it.copy(
                tanggal = clean, jam = null, slots = emptyList(), slotsError = null, error = null,
                fieldErrors = it.fieldErrors - "tanggal" - "jam",
            )
        }
        loadSlots(clean, immediate = false)
    }

    fun onJam(v: String) = _state.update { it.copy(jam = v, error = null, fieldErrors = it.fieldErrors - "jam") }

    fun onKeluhan(v: String) = _state.update { it.copy(keluhan = v.take(300), error = null, fieldErrors = it.fieldErrors - "keluhan") }

    fun retrySlots() = loadSlots(_state.value.tanggal, immediate = true)

    // Hanya tanggal yang valid yang diminta ke server; jawaban untuk tanggal yang sudah diganti diabaikan
    private fun loadSlots(tanggal: String, immediate: Boolean) {
        slotsJob?.cancel()
        if (!isValidDate(tanggal)) {
            _state.update { it.copy(slotsLoading = false) }
            return
        }
        slotsJob = viewModelScope.launch {
            if (!immediate) delay(300)
            _state.update { it.copy(slotsLoading = true, slotsError = null) }
            when (val r = repo.slots(tanggal)) {
                is ApiResult.Success -> _state.update {
                    if (it.tanggal == tanggal) it.copy(slots = r.data, slotsLoading = false) else it
                }
                is ApiResult.Failure -> _state.update {
                    if (it.tanggal == tanggal) it.copy(slotsLoading = false, slotsError = r.message) else it
                }
            }
        }
    }

    fun submit() {
        val s = _state.value
        if (s.saving || s.loading) return
        val errors = buildMap {
            if (!isValidDate(s.tanggal)) put("tanggal", "Isi tanggal yang valid (YYYY-MM-DD)")
            if (s.jam == null) put("jam", "Pilih jam")
        }
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }
        val jam = s.jam ?: return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            when (val r = repo.save(id, JadwalRequest(s.tanggal, jam, s.keluhan.trim().ifEmpty { null }))) {
                is ApiResult.Success -> _state.update { it.copy(saving = false, saved = true) }
                is ApiResult.Failure -> {
                    val slotTaken = "jam" in r.fieldErrors
                    _state.update {
                        it.copy(saving = false, error = r.message, fieldErrors = r.fieldErrors, jam = if (slotTaken) null else it.jam)
                    }
                    if (slotTaken) loadSlots(s.tanggal, immediate = true) // slot direbut orang lain: segarkan
                }
            }
        }
    }
}