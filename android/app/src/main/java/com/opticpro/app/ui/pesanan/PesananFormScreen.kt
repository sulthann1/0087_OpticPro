package com.opticpro.app.ui.pesanan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opticpro.app.ui.common.ErrorBox
import com.opticpro.app.ui.common.FormField
import com.opticpro.app.ui.common.LoadingBox
import com.opticpro.app.ui.common.formatRupiah
import com.opticpro.app.ui.common.formatTanggal
import com.opticpro.app.ui.common.formatUkuran
import com.opticpro.app.ui.frame.FrameImage

@Composable
fun PesananFormScreen(onSaved: () -> Unit, onCancel: () -> Unit, vm: PesananFormViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(s.saved) { if (s.saved) onSaved() }

    if (s.loading) {
        LoadingBox()
        return
    }
    val harga = s.harga
    if (harga == null) {
        ErrorBox(s.error ?: "Gagal memuat data", vm::load)
        return
    }
    val busy = s.saving
    Column(
        Modifier.verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(if (vm.isEdit) "Ubah Pesanan" else "Buat Pesanan", style = MaterialTheme.typography.headlineSmall)

        SectionTitle("1. Pilih frame", s.fieldErrors["frame_id"])
        s.frames.forEach { f ->
            // Frame yang stoknya habis tidak dapat dipilih, kecuali frame yang sedang dipakai pesanan ini
            val enabled = !busy && (f.stok > 0 || f.id == s.frameId)
            SelectableRow(selected = f.id == s.frameId, enabled = enabled, onClick = { vm.onFrame(f.id) }) {
                FrameImage(f.gambarUrl, Modifier.size(48.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("${f.merk} ${f.namaModel}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${formatRupiah(f.harga)} | ${if (f.stok > 0) "stok ${f.stok}" else "stok habis"}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        SectionTitle("2. Pilih resep", s.fieldErrors["resep_id"])
        if (s.reseps.isEmpty()) {
            Text(
                "Anda belum memiliki resep terverifikasi. Ajukan resep di tab Resep dan tunggu verifikasi Admin.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        s.reseps.forEach { r ->
            SelectableRow(selected = r.id == s.resepId, enabled = !busy, onClick = { vm.onResep(r.id) }) {
                Column {
                    Text(formatTanggal(r.tanggalPeriksa), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "OD ${formatUkuran(r.odSph)} | OS ${formatUkuran(r.osSph)} | PD ${r.pd}" +
                                (r.addValue?.let { " | ADD ${formatUkuran(it)}" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        SectionTitle("3. Jenis lensa", s.fieldErrors["jenis_lensa"])
        ChipRow(harga.jenisLensa, s.jenisLensa, plus = false, enabled = !busy, onSelect = vm::onJenis)
        SectionTitle("4. Coating", s.fieldErrors["coating"])
        ChipRow(harga.coating, s.coating, plus = true, enabled = !busy, onSelect = vm::onCoating)

        Spacer(Modifier.height(8.dp))
        FormField(s.catatan, vm::onCatatan, "Catatan (opsional)", s.fieldErrors["catatan"], enabled = !busy)

        Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text("Perkiraan total", style = MaterialTheme.typography.labelLarge)
                Text(
                    s.perkiraan?.let { formatRupiah(it) } ?: "-",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("Harga akhir dihitung server saat disimpan.", style = MaterialTheme.typography.bodySmall)
            }
        }

        s.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp)) }
        Spacer(Modifier.height(8.dp))
        Button(onClick = vm::submit, enabled = !busy && s.reseps.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text(if (vm.isEdit) "Simpan perubahan" else "Buat pesanan")
        }
        TextButton(onClick = onCancel, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Batal") }
    }
}

@Composable
private fun SectionTitle(title: String, error: String?) {
    Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
}

@Composable
private fun SelectableRow(selected: Boolean, enabled: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Spacer(Modifier.width(8.dp))
        content()
    }
}

@Composable
private fun ChipRow(options: Map<String, Int>, selected: String, plus: Boolean, enabled: Boolean, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (name, price) ->
            val label = if (price == 0) name else "$name (${if (plus) "+" else ""}${formatRupiah(price)})"
            FilterChip(selected = name == selected, onClick = { onSelect(name) }, enabled = enabled, label = { Text(label) })
        }
    }
}