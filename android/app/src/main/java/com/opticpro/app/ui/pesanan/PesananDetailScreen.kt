package com.opticpro.app.ui.pesanan

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opticpro.app.data.remote.PesananDto
import com.opticpro.app.ui.common.ErrorBox
import com.opticpro.app.ui.common.LoadingBox
import com.opticpro.app.ui.common.formatRupiah
import com.opticpro.app.ui.common.formatTanggal
import com.opticpro.app.ui.common.formatTanggalIso
import com.opticpro.app.ui.common.formatUkuran
import com.opticpro.app.ui.frame.FrameImage
import com.opticpro.app.ui.pdf.PdfSaveSection
import com.opticpro.app.ui.pdf.PdfViewModel

private enum class ConfirmAction { CANCEL, DELETE }

@Composable
fun PesananDetailScreen(
    isAdmin: Boolean,
    onEdit: (Int) -> Unit,
    onBack: () -> Unit,
    vm: PesananDetailViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val pdf: PdfViewModel = hiltViewModel()
    val pdfState by pdf.state.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf<ConfirmAction?>(null) }
    LaunchedEffect(s.deleted) { if (s.deleted) onBack() }

    val p = s.pesanan
    when {
        s.loading -> LoadingBox()
        p == null -> ErrorBox(s.error ?: "Pesanan tidak ditemukan", vm::load)
        else -> Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(p.kodePesanan, style = MaterialTheme.typography.headlineSmall)
            Text("Dibuat ${formatTanggalIso(p.createdAt)}", style = MaterialTheme.typography.bodySmall)
            StatusSteps(p.statusPengerjaan)
            if (isAdmin) InfoRow("Pelanggan", p.namaPelanggan)

            Row(verticalAlignment = Alignment.CenterVertically) {
                FrameImage(p.frameGambarUrl, Modifier.size(96.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(p.frameMerk, style = MaterialTheme.typography.labelLarge)
                    Text(p.frameNamaModel, style = MaterialTheme.typography.titleMedium)
                }
            }
            ResepRingkas(p)
            InfoRow("Jenis lensa", p.jenisLensa)
            InfoRow("Coating", p.coating)

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    InfoRow("Harga frame", formatRupiah(p.hargaFrame))
                    InfoRow("Harga lensa", formatRupiah(p.hargaLensa))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", fontWeight = FontWeight.Bold)
                        Text(formatRupiah(p.totalHarga), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            InfoRow("Pembayaran", p.statusPembayaran)
            if (!p.catatan.isNullOrBlank()) InfoRow("Catatan", p.catatan)
            if (p.tanggalSelesai != null) InfoRow("Selesai pada", formatTanggalIso(p.tanggalSelesai))

            s.actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (isAdmin) {
                AdminActions(
                    p, s.busy,
                    onSetStatus = vm::setStatus,
                    onSetPembayaran = vm::setPembayaran,
                    onCancel = { confirm = ConfirmAction.CANCEL },
                    onDelete = { confirm = ConfirmAction.DELETE },
                )
            } else {
                CustomerActions(
                    p, s.busy,
                    onEdit = { onEdit(p.id) },
                    onCancel = { confirm = ConfirmAction.CANCEL },
                    onDelete = { confirm = ConfirmAction.DELETE },
                )
            }
            PdfSaveSection("Simpan Nota (PDF)", pdfState) { pdf.saveNota(p) }
        }
    }

    when (confirm) {
        ConfirmAction.CANCEL -> ConfirmDialog(
            title = "Batalkan pesanan ini?",
            text = "Stok frame akan dikembalikan dan pesanan tidak dapat dilanjutkan.",
            confirmLabel = "Batalkan pesanan",
            onConfirm = { confirm = null; vm.setStatus("Dibatalkan") },
            onDismiss = { confirm = null },
        )
        ConfirmAction.DELETE -> ConfirmDialog(
            title = "Hapus pesanan ini?",
            text = "Data pesanan akan dihapus permanen.",
            confirmLabel = "Hapus",
            onConfirm = { confirm = null; vm.delete() },
            onDismiss = { confirm = null },
        )
        null -> Unit
    }
}

@Composable
private fun ConfirmDialog(title: String, text: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kembali") } },
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.padding(start = 16.dp))
    }
}

@Composable
private fun ResepRingkas(p: PesananDto) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Resep ${formatTanggal(p.resepTanggal)}", style = MaterialTheme.typography.labelLarge)
            Text("OD: ${formatUkuran(p.odSph)} / ${formatUkuran(p.odCyl)} / ${p.odAxis ?: "-"}", style = MaterialTheme.typography.bodySmall)
            Text("OS: ${formatUkuran(p.osSph)} / ${formatUkuran(p.osCyl)} / ${p.osAxis ?: "-"}", style = MaterialTheme.typography.bodySmall)
            Text("PD ${p.pd} mm | ADD ${p.addValue?.let { formatUkuran(it) } ?: "-"}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

// Empat langkah alur pengerjaan; Dibatalkan ditampilkan terpisah
@Composable
fun StatusSteps(current: String) {
    if (current == "Dibatalkan") {
        Text("Dibatalkan", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
        return
    }
    val index = STATUS_STEPS.indexOf(current)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        STATUS_STEPS.forEachIndexed { i, step ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (i <= index) "●" else "○",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (i <= index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                )
                Text(step, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun AdminActions(
    p: PesananDto,
    busy: Boolean,
    onSetStatus: (String) -> Unit,
    onSetPembayaran: (String) -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    Text("Kelola pesanan", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
    val next = nextStatus(p.statusPengerjaan)
    if (next != null) {
        Button(onClick = { onSetStatus(next) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(nextStatusLabel(p.statusPengerjaan).orEmpty())
        }
    }
    Text("Status pembayaran", style = MaterialTheme.typography.labelLarge)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PEMBAYARAN_OPTIONS.forEach { option ->
            FilterChip(
                selected = option == p.statusPembayaran,
                onClick = { if (option != p.statusPembayaran) onSetPembayaran(option) },
                enabled = !busy && p.statusPengerjaan != "Dibatalkan",
                label = { Text(option) },
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (adminCanCancel(p.statusPengerjaan)) OutlinedButton(onClick = onCancel, enabled = !busy) { Text("Batalkan pesanan") }
        if (canDelete(p.statusPengerjaan)) DeleteButton(onDelete, busy)
    }
}

@Composable
private fun CustomerActions(p: PesananDto, busy: Boolean, onEdit: () -> Unit, onCancel: () -> Unit, onDelete: () -> Unit) {
    if (customerCanModify(p.statusPengerjaan)) {
        Text("Pesanan dapat diubah atau dibatalkan selama Menunggu Konfirmasi.", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onEdit, enabled = !busy) { Text("Ubah") }
            OutlinedButton(onClick = onCancel, enabled = !busy) { Text("Batalkan pesanan") }
        }
    } else if (p.statusPengerjaan != "Dibatalkan") {
        Text("Pesanan sudah diproses toko sehingga tidak dapat diubah atau dibatalkan.", style = MaterialTheme.typography.bodySmall)
    }
    if (canDelete(p.statusPengerjaan)) DeleteButton(onDelete, busy)
}

@Composable
private fun DeleteButton(onClick: () -> Unit, busy: Boolean) {
    Button(
        onClick = onClick,
        enabled = !busy,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
    ) { Text("Hapus") }
}