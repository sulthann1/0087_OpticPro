package com.opticpro.app.ui.resep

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
import com.opticpro.app.data.remote.ResepDto
import com.opticpro.app.ui.common.formatTanggal
import com.opticpro.app.ui.common.formatUkuran

@Composable
fun StatusBadge(terverifikasi: Boolean, text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = if (terverifikasi) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
    )
}

@Composable
fun ResepCard(resep: ResepDto, showOwner: Boolean, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTanggal(resep.tanggalPeriksa), style = MaterialTheme.typography.titleMedium)
                StatusBadge(resep.terverifikasi, resep.statusVerifikasi)
            }
            if (showOwner) Text(resep.namaPelanggan, style = MaterialTheme.typography.bodyMedium)
            Text(
                "OD ${formatUkuran(resep.odSph)} / ${formatUkuran(resep.odCyl)}  |  OS ${formatUkuran(resep.osSph)} / ${formatUkuran(resep.osCyl)}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text("PD ${resep.pd} mm", style = MaterialTheme.typography.bodySmall)
        }
    }
}