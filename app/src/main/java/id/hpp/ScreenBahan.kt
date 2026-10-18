package id.hpp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun BahanScreen(vm: HppViewModel, wide: Boolean) {
    val s = vm.state
    var hapus by remember { mutableStateOf<Bahan?>(null) }
    var kosongkan by remember { mutableStateOf(false) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 340.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "kepala", span = { GridItemSpan(maxLineSpan) }) {
            PageHead(
                "Daftar bahan",
                "Isi sekali. Kalau harga berubah, ubah di sini dan semua resep ikut terhitung ulang.",
            )
        }
        if (s.sample) {
            item(key = "contoh", span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = CardShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Ini data contoh. Harga hanya ilustrasi, ganti dengan harga Anda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
                    )
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                        TextButton(onClick = { kosongkan = true }) { Text("Mulai dari kosong") }
                        TextButton(onClick = { vm.tutupContoh() }) { Text("Tutup") }
                    }
                }
            }
        }
        items(s.bahan, key = { it.id }) { b ->
            Panel(Modifier.animateItem()) {
                Row(verticalAlignment = Alignment.Top) {
                    TextInput(
                        label = "Nama bahan",
                        value = b.nama,
                        onValue = { v -> vm.ubahBahan(b.id) { it.copy(nama = v) } },
                        modifier = Modifier.weight(1f),
                        placeholder = "mis. Minyak atsiri",
                    )
                    IconButton(onClick = {
                        if (vm.jumlahResepPakai(b.id) > 0) hapus = b else vm.hapusBahan(b.id)
                    }) { Icon(Icons.Filled.Close, contentDescription = "Hapus bahan") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextInput(
                        label = "Satuan",
                        value = b.satuan,
                        onValue = { v -> vm.ubahBahan(b.id) { it.copy(satuan = v) } },
                        modifier = Modifier.weight(1f),
                    )
                    NumInput(
                        label = "Harga per satuan (Rp)",
                        value = b.harga,
                        onValue = { v -> vm.ubahBahan(b.id) { it.copy(harga = v) } },
                        modifier = Modifier.weight(1.4f),
                        key = b.id,
                    )
                }
            }
        }
        if (s.bahan.isEmpty()) {
            item(key = "kosong", span = { GridItemSpan(maxLineSpan) }) {
                Panel {
                    Text(
                        "Belum ada bahan. Tambahkan bahan pertama Anda.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item(key = "tambah", span = { GridItemSpan(maxLineSpan) }) {
            Button(onClick = { vm.tambahBahan() }) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tambah bahan")
            }
        }
    }

    hapus?.let { b ->
        val n = vm.jumlahResepPakai(b.id)
        AlertDialog(
            onDismissRequest = { hapus = null },
            title = { Text("Hapus bahan?") },
            text = { Text("${b.nama.ifBlank { "Bahan ini" }} dipakai di $n resep. Menghapusnya juga mengeluarkannya dari resep itu.") },
            confirmButton = {
                TextButton(onClick = { vm.hapusBahan(b.id); hapus = null }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { hapus = null }) { Text("Batal") } },
        )
    }
    if (kosongkan) {
        AlertDialog(
            onDismissRequest = { kosongkan = false },
            title = { Text("Hapus semua data contoh?") },
            text = { Text("Semua bahan dan resep contoh akan dihapus. Anda bisa mulai mengisi data sendiri.") },
            confirmButton = {
                TextButton(onClick = { vm.kosongkan(); kosongkan = false }) { Text("Hapus semua") }
            },
            dismissButton = { TextButton(onClick = { kosongkan = false }) { Text("Batal") } },
        )
    }
}
