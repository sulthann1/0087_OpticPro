package com.opticpro.app.ui.resep

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opticpro.app.ui.common.FormField
import com.opticpro.app.ui.common.LoadingBox

@Composable
fun ResepFormScreen(onDone: () -> Unit, vm: ResepFormViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(s.saved) { if (s.saved) onDone() }

    if (s.loading) {
        LoadingBox()
        return
    }
    val busy = s.saving
    val e = s.fieldErrors
    Column(
        Modifier.verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            when {
                vm.isEdit -> "Ubah Resep"
                s.isAdmin -> "Tambah Resep"
                else -> "Ajukan Resep"
            },
            style = MaterialTheme.typography.headlineSmall,
        )
        if (!vm.isEdit && !s.isAdmin) {
            Text(
                "Resep yang Anda ajukan perlu diverifikasi Admin sebelum dapat dipakai untuk memesan.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(8.dp))

        if (s.isAdmin && !vm.isEdit) {
            Text("Pelanggan", style = MaterialTheme.typography.labelLarge)
            FormField(s.customerQuery, vm::onCustomerQuery, "Cari nama atau email pelanggan", e["user_id"], enabled = !busy)
            s.selected?.let {
                Text("Terpilih: ${it.namaLengkap} (${it.email})", color = MaterialTheme.colorScheme.primary)
            }
            s.customers.forEach { c ->
                TextButton(onClick = { vm.onSelectCustomer(c) }, enabled = !busy) { Text("${c.namaLengkap}  -  ${c.email}") }
            }
        } else if (vm.isEdit && s.isAdmin) {
            Text("Pelanggan: ${s.ownerName.orEmpty()}")
        }

        FormField(s.tanggal, vm::onTanggal, "Tanggal periksa (YYYY-MM-DD)", e["tanggal_periksa"], enabled = !busy)
        EyeSection("OD (mata kanan)", "od", s.odSph, s.odCyl, s.odAxis, e, !busy, vm::onOdSph, vm::onOdCyl, vm::onOdAxis)
        EyeSection("OS (mata kiri)", "os", s.osSph, s.osCyl, s.osAxis, e, !busy, vm::onOsSph, vm::onOsCyl, vm::onOsAxis)

        Text("Lainnya", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        FormField(s.addValue, vm::onAdd, "ADD (opsional, mis. 1.5)", e["add_value"], enabled = !busy)
        FormField(s.pd, vm::onPd, "PD (mm, 40-80)", e["pd"], enabled = !busy, keyboardType = KeyboardType.Number)
        FormField(s.catatan, vm::onCatatan, "Catatan (opsional)", e["catatan"], enabled = !busy)

        s.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp)) }
        Spacer(Modifier.height(8.dp))
        Button(onClick = vm::submit, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Simpan")
        }
        TextButton(onClick = onDone, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Batal") }
    }
}

@Composable
private fun EyeSection(
    title: String,
    prefix: String,
    sph: String,
    cyl: String,
    axis: String,
    errors: Map<String, String>,
    enabled: Boolean,
    onSph: (String) -> Unit,
    onCyl: (String) -> Unit,
    onAxis: (String) -> Unit,
) {
    Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
    FormField(sph, onSph, "SPH (mis. -2.25)", errors["${prefix}_sph"], enabled = enabled)
    FormField(cyl, onCyl, "CYL (mis. -0.75; isi 0 bila tidak ada)", errors["${prefix}_cyl"], enabled = enabled)
    FormField(axis, onAxis, "AXIS 0-180 (kosong bila CYL 0)", errors["${prefix}_axis"], enabled = enabled, keyboardType = KeyboardType.Number)
}