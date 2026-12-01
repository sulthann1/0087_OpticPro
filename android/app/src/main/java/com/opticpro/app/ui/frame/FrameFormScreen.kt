package com.opticpro.app.ui.frame

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
fun FrameFormScreen(onDone: () -> Unit, vm: FrameFormViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(s.saved) { if (s.saved) onDone() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.onPhoto(uri)
    }

    if (s.loading) {
        LoadingBox()
        return
    }
    val busy = s.saving
    Column(
        Modifier.verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(if (vm.isEdit) "Ubah Frame" else "Tambah Frame", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        FormField(s.merk, vm::onMerk, "Merk", s.fieldErrors["merk"], enabled = !busy)
        FormField(s.namaModel, vm::onModel, "Nama model", s.fieldErrors["nama_model"], enabled = !busy)
        ChoiceRow("Bahan", BAHAN_OPTIONS, s.bahan, s.fieldErrors["bahan"], vm::onBahan)
        ChoiceRow("Jenis bingkai", JENIS_OPTIONS, s.jenisBingkai, s.fieldErrors["jenis_bingkai"], vm::onJenis)
        FormField(s.warna, vm::onWarna, "Warna", s.fieldErrors["warna"], enabled = !busy)
        FormField(s.harga, vm::onHarga, "Harga (Rupiah)", s.fieldErrors["harga"], enabled = !busy, keyboardType = KeyboardType.Number)
        FormField(s.stok, vm::onStok, "Stok", s.fieldErrors["stok"], enabled = !busy, keyboardType = KeyboardType.Number)
        FormField(s.deskripsi, vm::onDeskripsi, "Deskripsi (opsional)", s.fieldErrors["deskripsi"], enabled = !busy)

        Text("Foto (opsional)", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        FrameImage(s.photoUri ?: s.existingPhotoUrl, Modifier.fillMaxWidth().height(180.dp))
        s.fieldErrors["foto"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        OutlinedButton(
            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            enabled = !busy,
        ) { Text(if (s.photoUri != null || s.existingPhotoUrl != null) "Ganti foto" else "Pilih foto") }

        s.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp)) }
        Spacer(Modifier.height(8.dp))
        Button(onClick = vm::submit, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Simpan")
        }
        TextButton(onClick = onDone, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Batal") }
    }
}

@Composable
private fun ChoiceRow(label: String, options: List<String>, selected: String, error: String?, onSelect: (String) -> Unit) {
    Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(option) })
        }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
}