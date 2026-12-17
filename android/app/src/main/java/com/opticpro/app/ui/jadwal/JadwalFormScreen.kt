package com.opticpro.app.ui.jadwal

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opticpro.app.data.remote.SlotDto
import com.opticpro.app.ui.common.FormField
import com.opticpro.app.ui.common.LoadingBox
import java.time.LocalDate

@Composable
fun JadwalFormScreen(onDone: () -> Unit, vm: JadwalFormViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(s.saved) { if (s.saved) onDone() }

    if (s.loading) {
        LoadingBox()
        return
    }
    val busy = s.saving
    // Saat mengubah, slot milik jadwal ini sendiri tetap boleh dipilih pada tanggal aslinya
    val ownSlot = if (s.tanggal == s.originalTanggal) s.originalJam else null

    Column(
        Modifier.verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(if (vm.isEdit) "Ubah Jadwal" else "Buat Jadwal Cek Mata", style = MaterialTheme.typography.headlineSmall)
        Text("Jam buka 09.00 sampai 17.00, setiap slot 30 menit.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))

        FormField(s.tanggal, vm::onTanggal, "Tanggal (YYYY-MM-DD)", s.fieldErrors["tanggal"], enabled = !busy)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            quickDates(LocalDate.now()).forEach { (label, iso) ->
                FilterChip(selected = s.tanggal == iso, onClick = { vm.onTanggal(iso) }, enabled = !busy, label = { Text(label) })
            }
        }

        Text("Pilih jam", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
        s.fieldErrors["jam"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        when {
            s.slotsLoading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            s.slotsError != null -> {
                Text(s.slotsError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = vm::retrySlots) { Text("Coba lagi") }
            }
            s.slots.isEmpty() -> Text("Isi tanggal yang valid untuk melihat slot.", style = MaterialTheme.typography.bodySmall)
            else -> {
                SlotGrid(s.slots, selected = s.jam, ownSlot = ownSlot, enabled = !busy, onSelect = vm::onJam)
                if (s.slots.none { it.tersedia || it.jam == ownSlot }) {
                    Text("Semua slot pada tanggal ini sudah terisi atau lewat. Pilih tanggal lain.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        FormField(s.keluhan, vm::onKeluhan, "Keluhan (opsional)", s.fieldErrors["keluhan"], enabled = !busy)

        s.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp)) }
        Spacer(Modifier.height(8.dp))
        Button(onClick = vm::submit, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text(if (vm.isEdit) "Simpan perubahan" else "Buat jadwal")
        }
        TextButton(onClick = onDone, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Batal") }
    }
}

// Slot ditata empat per baris tanpa FlowRow agar tidak bergantung pada API eksperimental
@Composable
private fun SlotGrid(slots: List<SlotDto>, selected: String?, ownSlot: String?, enabled: Boolean, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slots.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { slot ->
                    FilterChip(
                        selected = slot.jam == selected,
                        onClick = { onSelect(slot.jam) },
                        enabled = enabled && (slot.tersedia || slot.jam == ownSlot),
                        label = { Text(slot.jam) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}