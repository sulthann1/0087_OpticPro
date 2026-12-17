package com.opticpro.app.ui.jadwal

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opticpro.app.ui.common.EmptyBox
import com.opticpro.app.ui.common.ErrorBox
import com.opticpro.app.ui.common.LoadingBox

@Composable
fun JadwalListScreen(
    isAdmin: Boolean,
    onOpen: (Int) -> Unit,
    onAdd: () -> Unit,
    vm: JadwalListViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= s.items.size - 3
        }
    }
    LaunchedEffect(nearEnd, s.items.size) { if (nearEnd && s.items.isNotEmpty()) vm.loadMore() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = s.query,
                onValueChange = vm::onQuery,
                label = { Text(if (isAdmin) "Cari nama pelanggan, tanggal, atau status" else "Cari tanggal (YYYY-MM-DD) atau status") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = s.status == null, onClick = { vm.onStatus(null) }, label = { Text("Semua") })
                JADWAL_STATUS_FILTERS.forEach { status ->
                    FilterChip(selected = s.status == status, onClick = { vm.onStatus(status) }, label = { Text(status) })
                }
            }
            when {
                s.loading -> LoadingBox()
                s.error != null && s.items.isEmpty() -> ErrorBox(s.error.orEmpty(), vm::refresh)
                s.items.isEmpty() -> EmptyBox(if (s.query.isBlank() && s.status == null) "Belum ada jadwal" else "Jadwal tidak ditemukan")
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(s.items, key = { it.id }) { jadwal ->
                        JadwalCard(jadwal, showOwner = isAdmin, onClick = { onOpen(jadwal.id) })
                    }
                    item {
                        if (s.loadingMore) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (s.error != null) TextButton(onClick = vm::retryMore) { Text("Gagal memuat. Coba lagi") }
                    }
                }
            }
        }
        if (!isAdmin) {
            FloatingActionButton(onClick = onAdd, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Buat jadwal")
            }
        }
    }
}