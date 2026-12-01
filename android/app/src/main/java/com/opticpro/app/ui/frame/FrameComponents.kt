package com.opticpro.app.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.opticpro.app.data.remote.FrameDto
import com.opticpro.app.ui.common.formatRupiah

// model: URL (String), Uri, atau null. Tanpa foto tampil kotak abu-abu
@Composable
fun FrameImage(model: Any?, modifier: Modifier = Modifier) {
    if (model == null || (model is String && model.isBlank())) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Text("Tanpa foto", style = MaterialTheme.typography.bodySmall)
        }
    } else {
        AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    }
}

@Composable
fun FrameCard(frame: FrameDto, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FrameImage(frame.gambarUrl, Modifier.size(88.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(frame.merk, style = MaterialTheme.typography.labelMedium)
                Text(frame.namaModel, style = MaterialTheme.typography.titleMedium)
                Text("${frame.bahan} | ${frame.jenisBingkai}", style = MaterialTheme.typography.bodySmall)
                Text(formatRupiah(frame.harga), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(
                    if (frame.stok > 0) "Stok ${frame.stok}" else "Stok habis",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (frame.stok > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}