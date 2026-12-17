package com.opticpro.app.ui.jadwal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.opticpro.app.data.remote.JadwalDto
import com.opticpro.app.ui.common.formatTanggal
import com.opticpro.app.ui.pesanan.statusColor

@Composable
fun JadwalStatusBadge(status: String) {
    Text(status, style = MaterialTheme.typography.labelMedium, color = statusColor(status))
}

@Composable
fun JadwalCard(jadwal: JadwalDto, showOwner: Boolean, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${formatTanggal(jadwal.tanggal)}, ${jadwal.jam}", style = MaterialTheme.typography.titleMedium)
                JadwalStatusBadge(jadwal.status)
            }
            if (showOwner) Text(jadwal.namaPelanggan, style = MaterialTheme.typography.bodyMedium)
            if (!jadwal.keluhan.isNullOrBlank()) {
                Text(jadwal.keluhan, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
        }
    }
}