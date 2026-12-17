package com.opticpro.app.ui.resep

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opticpro.app.data.remote.ResepDto
import com.opticpro.app.ui.common.ErrorBox
import com.opticpro.app.ui.common.LoadingBox
import com.opticpro.app.ui.common.formatTanggal
import com.opticpro.app.ui.common.formatUkuran
import com.opticpro.app.ui.pdf.PdfSaveSection
import com.opticpro.app.ui.pdf.PdfViewModel

@Composable
fun ResepDetailScreen(
    isAdmin: Boolean,
    onEdit: (Int) -> Unit,
    onBack: () -> Unit,
    vm: ResepDetailViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val pdf: PdfViewModel = hiltViewModel()
    val pdfState by pdf.state.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(s.deleted) { if (s.deleted) onBack() }

    val resep = s.resep
    when {
        s.loading -> LoadingBox()
        resep == null -> ErrorBox(s.error ?: "Resep tidak ditemukan", vm::load)
        else -> Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTanggal(resep.tanggalPeriksa), style = MaterialTheme.typography.headlineSmall)
                StatusBadge(resep.terverifikasi, resep.statusVerifikasi)
            }
            if (isAdmin) Text("Pelanggan: ${resep.namaPelanggan}")

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TableRow("", "SPH", "CYL", "AXIS", bold = true)
                    TableRow("OD (kanan)", formatUkuran(resep.odSph), formatUkuran(resep.odCyl), resep.odAxis?.toString() ?: "-")
                    TableRow("OS (kiri)", formatUkuran(resep.osSph), formatUkuran(resep.osCyl), resep.osAxis?.toString() ?: "-")
                }
            }
            Text("ADD: ${resep.addValue?.let { formatUkuran(it) } ?: "-"}")
            Text("PD: ${resep.pd} mm")
            Text("Diperiksa oleh: ${resep.namaPemeriksa ?: "belum diverifikasi"}")
            if (!resep.catatan.isNullOrBlank()) Text("Catatan: ${resep.catatan}")

            if (!resep.terverifikasi && !isAdmin) {
                Text(
                    "Resep ini menunggu verifikasi Admin dan belum dapat dipakai untuk memesan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            s.actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Actions(resep, isAdmin, s.busy, onVerify = vm::verify, onEdit = { onEdit(resep.id) }, onDelete = { confirm = true })
            if (resep.terverifikasi) {
                PdfSaveSection("Simpan Kartu Resep (PDF)", pdfState) { pdf.saveKartuResep(resep) }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Hapus resep ini?") },
            text = { Text("Data resep akan dihapus permanen.") },
            confirmButton = { TextButton(onClick = { confirm = false; vm.delete() }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } },
        )
    }
}

@Composable
private fun Actions(
    resep: ResepDto,
    isAdmin: Boolean,
    busy: Boolean,
    onVerify: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val canModify = isAdmin || !resep.terverifikasi
    if (!canModify) {
        Text("Resep terverifikasi hanya dapat diubah oleh Admin.", style = MaterialTheme.typography.bodySmall)
        return
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isAdmin && !resep.terverifikasi) Button(onClick = onVerify, enabled = !busy) { Text("Verifikasi") }
        OutlinedButton(onClick = onEdit, enabled = !busy) { Text("Ubah") }
        Button(
            onClick = onDelete,
            enabled = !busy,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Hapus") }
    }
}

@Composable
private fun TableRow(label: String, sph: String, cyl: String, axis: String, bold: Boolean = false) {
    val weight = if (bold) FontWeight.Bold else FontWeight.Normal
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1.4f), fontWeight = weight)
        Text(sph, Modifier.weight(1f), fontWeight = weight)
        Text(cyl, Modifier.weight(1f), fontWeight = weight)
        Text(axis, Modifier.weight(1f), fontWeight = weight)
    }
}