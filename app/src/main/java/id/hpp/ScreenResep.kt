package id.hpp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ResepScreen(vm: HppViewModel, wide: Boolean, onLihatHasil: () -> Unit) {
    val s = vm.state
    val r = s.resep.firstOrNull { it.id == s.aktif } ?: s.resep.firstOrNull()
    var hapus by remember { mutableStateOf(false) }

    val head: LazyListScope.() -> Unit = {
        item(key = "kepala") {
            PageHead("Resep", "Pilih bahan, isi jumlah per batch, lalu isi berapa botol yang jadi.")
        }
        item(key = "chip") {
            ResepChips(s.resep, r?.id.orEmpty(), onPick = { vm.pilih(it) }, onNew = { vm.resepBaru() })
        }
    }

    if (r == null) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 20.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            head()
            item(key = "kosong") {
                Panel {
                    Text("Belum ada resep.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = { vm.resepBaru() }) { Text("Buat resep pertama") }
                }
            }
        }
        return
    }

    val hasil = hitung(r, s.bahan)

    if (wide) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LazyColumn(
                modifier = Modifier.weight(1.15f),
                contentPadding = PaddingValues(start = 16.dp, top = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                head()
                form(vm, r, s.bahan, onHapus = { hapus = true })
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 20.dp, end = 16.dp, bottom = 32.dp),
            ) {
                LiveCard(r, hasil, onLihatHasil)
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 20.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            head()
            item(key = "live") { LiveCard(r, hasil, onLihatHasil) }
            form(vm, r, s.bahan, onHapus = { hapus = true })
        }
    }

    if (hapus) {
        AlertDialog(
            onDismissRequest = { hapus = false },
            title = { Text("Hapus resep?") },
            text = { Text("\"${r.nama.ifBlank { "Resep ini" }}\" akan dihapus.") },
            confirmButton = { TextButton(onClick = { vm.hapusResep(r.id); hapus = false }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { hapus = false }) { Text("Batal") } },
        )
    }
}

private fun LazyListScope.form(vm: HppViewModel, r: Resep, bahan: List<Bahan>, onHapus: () -> Unit) {
    item(key = "detail-${r.id}") {
        Panel {
            TextInput("Nama resep", r.nama, { v -> vm.ubahResep(r.id) { it.copy(nama = v) } })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumInput("Jadi berapa", r.hasil, { v -> vm.ubahResep(r.id) { it.copy(hasil = v) } }, Modifier.weight(1f), r.id)
                TextInput("Satuan hasil", r.satuan, { v -> vm.ubahResep(r.id) { it.copy(satuan = v) } }, Modifier.weight(1f), "botol")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumInput("Susut bahan", r.susut, { v -> vm.ubahResep(r.id) { it.copy(susut = v) } }, Modifier.weight(1f), r.id, "%")
                NumInput("Margin dari HPP", r.margin, { v -> vm.ubahResep(r.id) { it.copy(margin = v) } }, Modifier.weight(1f), r.id, "%")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumInput("Jam kerja per batch", r.jam, { v -> vm.ubahResep(r.id) { it.copy(jam = v) } }, Modifier.weight(1f), r.id)
                NumInput("Tarif per jam (Rp)", r.tarif, { v -> vm.ubahResep(r.id) { it.copy(tarif = v) } }, Modifier.weight(1f), r.id)
            }
        }
    }

    item(key = "judul-bahan") { Eyebrow("Bahan per batch") }
    items(r.items, key = { it.id }) { item ->
        val b = bahan.firstOrNull { it.id == item.bahanId }
        Panel(Modifier.animateItem()) {
            Row(verticalAlignment = Alignment.Top) {
                BahanPicker(
                    selectedId = item.bahanId,
                    bahan = bahan,
                    onPick = { id -> vm.ubahResep(r.id) { rr -> rr.copy(items = rr.items.map { if (it.id == item.id) it.copy(bahanId = id) else it }) } },
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { vm.ubahResep(r.id) { rr -> rr.copy(items = rr.items.filter { it.id != item.id }) } }) {
                    Icon(Icons.Filled.Close, contentDescription = "Hapus baris")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                NumInput(
                    label = "Jumlah",
                    value = item.qty,
                    onValue = { v -> vm.ubahResep(r.id) { rr -> rr.copy(items = rr.items.map { if (it.id == item.id) it.copy(qty = v) else it }) } },
                    modifier = Modifier.weight(1f),
                    key = item.id,
                    suffix = b?.satuan,
                )
                Column(Modifier.weight(1f)) {
                    Eyebrow("Biaya")
                    Text(
                        rp(if (b != null) item.qty * b.harga else 0.0),
                        fontFamily = Mono,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                    )
                }
            }
        }
    }
    item(key = "tambah-bahan") {
        OutlinedButton(onClick = {
            vm.ubahResep(r.id) { it.copy(items = it.items + ItemResep()) }
        }) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Tambah bahan")
        }
    }

    item(key = "judul-lain") { Eyebrow("Biaya lain per batch") }
    items(r.lain, key = { it.id }) { l ->
        Panel(Modifier.animateItem()) {
            Row(verticalAlignment = Alignment.Top) {
                TextInput(
                    label = "Nama biaya",
                    value = l.nama,
                    onValue = { v -> vm.ubahResep(r.id) { rr -> rr.copy(lain = rr.lain.map { if (it.id == l.id) it.copy(nama = v) else it }) } },
                    modifier = Modifier.weight(1f),
                    placeholder = "mis. Gas, listrik",
                )
                IconButton(onClick = { vm.ubahResep(r.id) { rr -> rr.copy(lain = rr.lain.filter { it.id != l.id }) } }) {
                    Icon(Icons.Filled.Close, contentDescription = "Hapus baris")
                }
            }
            NumInput(
                label = "Biaya per batch (Rp)",
                value = l.biaya,
                onValue = { v -> vm.ubahResep(r.id) { rr -> rr.copy(lain = rr.lain.map { if (it.id == l.id) it.copy(biaya = v) else it }) } },
                key = l.id,
            )
        }
    }
    item(key = "tambah-lain") {
        OutlinedButton(onClick = {
            vm.ubahResep(r.id) { it.copy(lain = it.lain + BiayaLain()) }
        }) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Tambah biaya")
        }
    }

    item(key = "aksi") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { vm.salinResep(r.id) }) { Text("Salin resep") }
            TextButton(onClick = onHapus) { Text("Hapus resep", color = MaterialTheme.colorScheme.error) }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun LiveCard(r: Resep, h: Hasil, onLihatHasil: () -> Unit) {
    Panel {
        Eyebrow("HPP per ${r.satuan.ifBlank { "unit" }}")
        Text(rp(h.hpp), fontFamily = Mono, fontSize = 32.sp, fontWeight = FontWeight.Medium)
        Text(
            "Harga jual saran ${rp(h.harga)}, untung ${rp(h.untung)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KeyValueRow("Bahan", rp(h.bahan))
            KeyValueRow("Susut (${fmtNum(r.susut)}%)", rp(h.susut))
            KeyValueRow("Biaya lain", rp(h.lain))
            KeyValueRow("Tenaga kerja", rp(h.tenaga))
            KeyValueRow("Total satu batch", rp(h.total), strong = true)
        }
        Button(onClick = onLihatHasil, modifier = Modifier.fillMaxWidth()) { Text("Lihat hasil lengkap") }
    }
}
