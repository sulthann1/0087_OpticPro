package com.opticpro.app.ui.frame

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
import androidx.compose.ui.focus.FocusOrder
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opticpro.app.ui.common.ErrorBox
import com.opticpro.app.ui.common.LoadingBox
import com.opticpro.app.ui.common.formatRupiah

@Composable
fun FrameDetailScreen(
    isAdmin: Boolean,
    onEdit: (Int) -> Unit,
    onBack: () -> Unit,
    onOrder: ((Int) -> Unit)? = null,
    vm: FrameDetailViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(s.deleted) { if (s.deleted) onBack() }

    val frame = s.frame
    when {
        s.loading -> LoadingBox()
        frame == null -> ErrorBox(s.error ?: "Frame tidak ditemukan", vm::load)
        else -> Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FrameImage(frame.gambarUrl, Modifier.fillMaxWidth().height(240.dp))
            Text(frame.merk, style = MaterialTheme.typography.labelLarge)
            Text(frame.namaModel, style = MaterialTheme.typography.headlineSmall)
            Text(formatRupiah(frame.harga), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(if (frame.stok > 0) "Stok tersedia: ${frame.stok}" else "Stok habis")
            Text("Bahan: ${frame.bahan}")
            Text("Jenis bingkai: ${frame.jenisBingkai}")
            Text("Warna: ${frame.warna}")
            if (!frame.deskripsi.isNullOrBlank()) Text(frame.deskripsi)
            if (!isAdmin && onOrder != null) {
                Button(onClick = { onOrder(frame.id) }, enabled = frame.stok > 0, modifier = Modifier.fillMaxWidth()) {
                    Text(if (frame.stok > 0) "Pesan frame ini" else "Stok habis")
                }
            }

            s.deleteError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (isAdmin) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onEdit(frame.id) }, enabled = !s.deleting) { Text("Ubah") }
                    Button(
                        onClick = { confirm = true },
                        enabled = !s.deleting,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) { Text("Hapus") }
                }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Hapus frame ini?") },
            text = { Text("Data dan fotonya akan dihapus permanen.") },
            confirmButton = { TextButton(onClick = { confirm = false; vm.delete() }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } },
        )
    }
}