package com.opticpro.app.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.opticpro.app.ui.navigation.UserSession
import androidx.compose.material3.OutlinedButton

@Composable
fun ProfileScreen(user: UserSession, onLogout: () -> Unit, onOpenFiles: () -> Unit, onOpenJadwal: (() -> Unit)? = null) {
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text("Profil", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(user.nama, style = MaterialTheme.typography.titleMedium)
                Text(user.email, style = MaterialTheme.typography.bodyMedium)
                Text(if (user.isAdmin) "Peran: Admin" else "Peran: Customer", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(24.dp))
        if (onOpenJadwal != null) {
            OutlinedButton(onClick = onOpenJadwal, modifier = Modifier.fillMaxWidth()) { Text("Jadwal Kunjungan") }
            Spacer(Modifier.height(8.dp))
        }
        OutlinedButton(onClick = onOpenFiles, modifier = Modifier.fillMaxWidth()) { Text("File Tersimpan") }
        Spacer(Modifier.height(8.dp))
        Button(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) { Text("Logout") }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Keluar dari akun?") },
            text = { Text("Anda perlu login kembali untuk memakai aplikasi.") },
            confirmButton = { TextButton(onClick = { confirm = false; onLogout() }) { Text("Keluar") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } },
        )
    }
}