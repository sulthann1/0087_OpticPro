package com.opticpro.app.ui.resep

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opticpro.app.data.remote.CustomerDto
import com.opticpro.app.data.repository.ApiResult
import com.opticpro.app.data.repository.AuthRepository
import com.opticpro.app.data.repository.ResepInput
import com.opticpro.app.data.repository.ResepRepository
import com.opticpro.app.ui.common.todayIso
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private val DATE_RE = Regex("""^\d{4}-\d{2}-\d{2}$""")

private fun String.keepSigned() = filter { it.isDigit() || it == '-' || it == '+' || it == '.' || it == ',' }
private fun String.keepDigits() = filter { it.isDigit() }
private fun String.isDecimal() = trim().replace(',', '.').toDoubleOrNull() != null
private fun Double.asInput() = if (this % 1.0 == 0.0) toLong().toString() else toString()

data class ResepFormState(
    val isAdmin: Boolean = false,
    val tanggal: String = todayIso(),
    val odSph: String = "",
    val odCyl: String = "",
    val odAxis: String = "",
    val osSph: String = "",
    val osCyl: String = "",
    val osAxis: String = "",
    val addValue: String = "",
    val pd: String = "",
    val catatan: String = "",
    val ownerName: String? = null,
    val customerQuery: String = "",
    val customers: List<CustomerDto> = emptyList(),
    val selected: CustomerDto? = null,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val saved: Boolean = false,
)

@HiltViewModel
class ResepFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: ResepRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    private val id: Int? = savedStateHandle.get<Int>("id")
    val isEdit = id != null

    private val _state = MutableStateFlow(ResepFormState(loading = id != null))
    val state: StateFlow<ResepFormState> = _state.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            val admin = auth.session.first()?.role == "ADMIN"
            _state.update { it.copy(isAdmin = admin) }
            if (id == null && admin) loadCustomers("")
        }
        if (id != null) viewModelScope.launch {
            when (val r = repo.get(id)) {
                is ApiResult.Success -> {
                    val d = r.data
                    _state.update {
                        it.copy(
                            tanggal = d.tanggalPeriksa,
                            odSph = d.odSph.asInput(), odCyl = d.odCyl.asInput(), odAxis = d.odAxis?.toString().orEmpty(),
                            osSph = d.osSph.asInput(), osCyl = d.osCyl.asInput(), osAxis = d.osAxis?.toString().orEmpty(),
                            addValue = d.addValue?.asInput().orEmpty(), pd = d.pd.toString(), catatan = d.catatan.orEmpty(),
                            ownerName = d.namaPelanggan, loading = false,
                        )
                    }
                }
                is ApiResult.Failure -> _state.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    private suspend fun loadCustomers(q: String) {
        val r = repo.customers(q)
        if (r is ApiResult.Success) _state.update { it.copy(customers = r.data) }
    }

    fun onCustomerQuery(q: String) {
        _state.update { it.copy(customerQuery = q) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(400)
            loadCustomers(q)
        }
    }

    fun onSelectCustomer(c: CustomerDto) =
        _state.update { it.copy(selected = c, error = null, fieldErrors = it.fieldErrors - "user_id") }

    private fun edit(field: String, block: (ResepFormState) -> ResepFormState) =
        _state.update { block(it).copy(error = null, fieldErrors = it.fieldErrors - field) }

    fun onTanggal(v: String) = edit("tanggal_periksa") { it.copy(tanggal = v) }
    fun onOdSph(v: String) = edit("od_sph") { it.copy(odSph = v.keepSigned()) }
    fun onOdCyl(v: String) = edit("od_cyl") { it.copy(odCyl = v.keepSigned()) }
    fun onOdAxis(v: String) = edit("od_axis") { it.copy(odAxis = v.keepDigits()) }
    fun onOsSph(v: String) = edit("os_sph") { it.copy(osSph = v.keepSigned()) }
    fun onOsCyl(v: String) = edit("os_cyl") { it.copy(osCyl = v.keepSigned()) }
    fun onOsAxis(v: String) = edit("os_axis") { it.copy(osAxis = v.keepDigits()) }
    fun onAdd(v: String) = edit("add_value") { it.copy(addValue = v.keepSigned()) }
    fun onPd(v: String) = edit("pd") { it.copy(pd = v.keepDigits()) }
    fun onCatatan(v: String) = edit("catatan") { it.copy(catatan = v) }

    // Pemeriksaan ringan di sisi klien; aturan lengkap (rentang, kelipatan, AXIS) ditegakkan backend
    private fun validate(s: ResepFormState): Map<String, String> = buildMap {
        if (s.isAdmin && !isEdit && s.selected == null) put("user_id", "Pilih pelanggan")
        if (!DATE_RE.matches(s.tanggal.trim())) put("tanggal_periksa", "Format tanggal YYYY-MM-DD")
        if (!s.odSph.isDecimal()) put("od_sph", "Angka tidak valid")
        if (!s.odCyl.isDecimal()) put("od_cyl", "Angka tidak valid")
        if (!s.osSph.isDecimal()) put("os_sph", "Angka tidak valid")
        if (!s.osCyl.isDecimal()) put("os_cyl", "Angka tidak valid")
        if (s.pd.isBlank()) put("pd", "PD wajib diisi")
    }

    fun submit() {
        val s = _state.value
        if (s.saving || s.loading) return
        val errors = validate(s)
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }
        val input = ResepInput(
            userId = if (s.isAdmin && !isEdit) s.selected?.id else null,
            tanggal = s.tanggal,
            odSph = s.odSph, odCyl = s.odCyl, odAxis = s.odAxis,
            osSph = s.osSph, osCyl = s.osCyl, osAxis = s.osAxis,
            addValue = s.addValue, pd = s.pd, catatan = s.catatan,
        )
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            when (val r = repo.save(id, input)) {
                is ApiResult.Success -> _state.update { it.copy(saving = false, saved = true) }
                is ApiResult.Failure -> _state.update { it.copy(saving = false, error = r.message, fieldErrors = r.fieldErrors) }
            }
        }
    }
}