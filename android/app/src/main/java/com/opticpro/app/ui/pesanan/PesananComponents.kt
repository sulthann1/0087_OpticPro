package com.opticpro.app.ui.pesanan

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.opticpro.app.data.remote.PesananDto
import com.opticpro.app.ui.common.formatRupiah
import com.opticpro.app.ui.common.formatTanggalIso

@Composable
fun statusColor(status: String): Color = when (status) {
    "Selesai" -> MaterialTheme.colorScheme.secondary
    "Dibatalkan" -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.primary
}

@Composable
fun PesananStatusBadge(status: String) {
    Text(status, style = MaterialTheme.typography.labelMedium, color = statusColor(status))
}

@Composable
fun PesananCard(pesanan: PesananDto, showOwner: Boolean, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(pesanan.kodePesanan, style = MaterialTheme.typography.titleMedium)
                PesananStatusBadge(pesanan.statusPengerjaan)
            }
            if (showOwner) Text(pesanan.namaPelanggan, style = MaterialTheme.typography.bodyMedium)
            Text("${pesanan.frameMerk} ${pesanan.frameNamaModel}", style = MaterialTheme.typography.bodyMedium)
            Text("${pesanan.jenisLensa} | ${pesanan.coating}", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatRupiah(pesanan.totalHarga), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text("${pesanan.statusPembayaran} | ${formatTanggalIso(pesanan.createdAt)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}