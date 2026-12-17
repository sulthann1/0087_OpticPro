package com.opticpro.app.ui.jadwal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opticpro.app.data.remote.JadwalDto
import com.opticpro.app.ui.common.ErrorBox
import com.opticpro.app.ui.common.LoadingBox
import com.opticpro.app.ui.common.formatTanggal

private enum class ConfirmKind { CUSTOMER_CANCEL, DELETE }

@Composable
fun JadwalDetailScreen(
    isAdmin: Boolean,
    onEdit: (Int) -> Unit,
    onBack: () -> Unit,
    vm: JadwalDetailViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf<ConfirmKind?>(null) }
    var reasonAction by remember { mutableStateOf<JadwalAction?>(null) }
    var reason by remember { mutableStateOf("") }
    LaunchedEffect(s.deleted) { if (s.deleted) onBack() }

    val j = s.jadwal
    when {
        s.loading -> LoadingBox()
        j == null -> ErrorBox(s.error ?: "Jadwal tidak ditemukan", vm::load)
        else -> Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${formatTanggal(j.tanggal)}, ${j.jam}", style = MaterialTheme.typography.headlineSmall)
                JadwalStatusBadge(j.status)
            }
            if (isAdmin) Text("Pelanggan: ${j.namaPelanggan}")
            Text("Keluhan: ${j.keluhan?.takeIf { it.isNotBlank() } ?: "-"}")
            if (!j.catatanAdmin.isNullOrBlank()) {
                Text("Catatan Admin: ${j.catatanAdmin}", color = MaterialTheme.colorScheme.error)
            }
            if (!isAdmin) Text(statusInfo(j.status), style = MaterialTheme.typography.bodySmall)

            s.actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (isAdmin) {
                AdminActions(
                    j, s.busy,
                    onAction = { action ->
                        if (action.needsReason) reasonAction = action else vm.setStatus(action.target)
                    },
                    onDelete = { confirm = ConfirmKind.DELETE },
                )
            } else {
                CustomerActions(
                    j, s.busy,
                    onEdit = { onEdit(j.id) },
                    onCancel = { confirm = ConfirmKind.CUSTOMER_CANCEL },
                    onDelete = { confirm = ConfirmKind.DELETE },
                )
            }
        }
    }

    when (confirm) {
        ConfirmKind.CUSTOMER_CANCEL -> ConfirmDialog(
            title = "Batalkan jadwal ini?",
            text = "Slot akan dibebaskan untuk pelanggan lain.",
            confirmLabel = "Batalkan jadwal",
            onConfirm = { confirm = null; vm.setStatus("Dibatalkan") },
            onDismiss = { confirm = null },
        )
        ConfirmKind.DELETE -> ConfirmDialog(
            title = "Hapus jadwal ini?",
            text = "Data jadwal akan dihapus permanen.",
            confirmLabel = "Hapus",
            onConfirm = { confirm = null; vm.delete() },
            onDismiss = { confirm = null },
        )
        null -> Unit
    }

    // Admin wajib menulis alasan saat menolak atau membatalkan (REQ-JDW-04)
    reasonAction?.let { action ->
        AlertDialog(
            onDismissRequest = { reasonAction = null },
            title = { Text(action.label) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(300) },
                    label = { Text("Alasan (wajib)") },
                    minLines = 2,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = reason.isNotBlank(),
                    onClick = {
                        vm.setStatus(action.target, reason.trim())
                        reasonAction = null
                        reason = ""
                    },
                ) { Text("Kirim") }
            },
            dismissButton = { TextButton(onClick = { reasonAction = null; reason = "" }) { Text("Kembali") } },
        )
    }
}

private fun statusInfo(status: String) = when (status) {
    "Menunggu" -> "Menunggu konfirmasi Admin. Anda dapat mengubah atau membatalkan jadwal ini."
    "Dikonfirmasi" -> "Jadwal dikonfirmasi. Datanglah sesuai jam yang tertera."
    "Selesai" -> "Pemeriksaan selesai."
    else -> "Jadwal ini dibatalkan."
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
private fun AdminActions(j: JadwalDto, busy: Boolean, onAction: (JadwalAction) -> Unit, onDelete: () -> Unit) {
    val actions = adminActionsFor(j.status)
    if (actions.isNotEmpty()) Text("Kelola jadwal", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.forEach { action ->
            // Aksi yang membatalkan memakai tombol berbingkai agar tidak terlihat sebagai langkah maju
            if (action.needsReason) {
                OutlinedButton(onClick = { onAction(action) }, enabled = !busy) { Text(action.label) }
            } else {
                Button(onClick = { onAction(action) }, enabled = !busy) { Text(action.label) }
            }
        }
    }
    if (jadwalCanDelete(j.status)) DeleteButton(onDelete, busy)
}

@Composable
private fun CustomerActions(j: JadwalDto, busy: Boolean, onEdit: () -> Unit, onCancel: () -> Unit, onDelete: () -> Unit) {
    if (jadwalCustomerCanModify(j.status)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onEdit, enabled = !busy) { Text("Ubah") }
            OutlinedButton(onClick = onCancel, enabled = !busy) { Text("Batalkan jadwal") }
        }
    }
    if (jadwalCanDelete(j.status)) DeleteButton(onDelete, busy)
}

@Composable
private fun DeleteButton(onClick: () -> Unit, busy: Boolean) {
    Button(
        onClick = onClick,
        enabled = !busy,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
    ) { Text("Hapus") }
}