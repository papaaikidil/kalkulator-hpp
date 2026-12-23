package id.hpp

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun HitungScreen(vm: HppViewModel, wide: Boolean) {
    val h = vm.state.terpilih
    val hasil = remember(h) { h?.let { hitung(it) } }
    var hapus by remember { mutableStateOf(false) }

    if (wide && h != null && hasil != null) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LazyColumn(
                Modifier.weight(1.1f),
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                kepala(vm, h)
                isian(vm, h)
                item(key = "aksi") { Aksi(vm, h) { hapus = true } }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(top = 20.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) { Hasilnya(vm, h, hasil) }
        }
    } else {
        val daftar = rememberLazyListState()
        val scope = rememberCoroutineScope()
        Column(Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.weight(1f),
                state = daftar,
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                kepala(vm, h)
                if (h == null || hasil == null) {
                    item(key = "kosong") {
                        Panel {
                            Catatan("Belum ada hitungan. Buat satu untuk produk pertama Anda.")
                            Button(onClick = { vm.baru() }) { Text("Buat hitungan") }
                        }
                    }
                } else {
                    isian(vm, h)
                    item(key = "hasil") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Hasilnya(vm, h, hasil) }
                    }
                    item(key = "aksi") { Aksi(vm, h) { hapus = true } }
                }
            }
            if (h != null && hasil != null) {
                Ringkas(h, hasil) {
                    scope.launch { daftar.animateScrollToItem((daftar.layoutInfo.totalItemsCount - 2).coerceAtLeast(0)) }
                }
            }
        }
    }

    if (hapus && h != null) {
        Tanya("Hapus hitungan?", "\"${h.judul}\" akan dihapus.", "Hapus", { hapus = false }) { vm.hapus(h.id) }
    }
}

@Composable
private fun Tanya(judul: String, isi: String, ya: String, tutup: () -> Unit, lakukan: () -> Unit) {
    AlertDialog(
        onDismissRequest = tutup,
        title = { Text(judul) },
        text = { Text(isi) },
        confirmButton = { TextButton(onClick = { lakukan(); tutup() }) { Text(ya) } },
        dismissButton = { TextButton(onClick = tutup) { Text("Batal") } },
    )
}

private fun LazyListScope.kepala(vm: HppViewModel, h: Hitungan?) {
    item(key = "kepala") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Hitung HPP",
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            MenuCadangan(vm)
        }
    }
    if (vm.state.contoh) item(key = "contoh") { KartuContoh(vm) }
    if (h != null) item(key = "chip") {
        BarisGeser {
            vm.state.hitungan.forEach {
                FilterChip(selected = it.id == h.id, onClick = { vm.pilih(it.id) }, label = { Text(it.judul) })
            }
            FilterChip(selected = false, onClick = { vm.baru() }, label = { Text("+ Baru") })
        }
    }
}

@Composable
private fun MenuCadangan(vm: HppViewModel) {
    var buka by remember { mutableStateOf(false) }
    var tanya by remember { mutableStateOf(false) }
    val simpan = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) vm.simpanCadangan(it)
    }
    val pilih = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) vm.bukaCadangan(it)
    }
    Box {
        IconButton(onClick = { buka = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Menu cadangan") }
        DropdownMenu(expanded = buka, onDismissRequest = { buka = false }) {
            DropdownMenuItem(
                text = { Text("Simpan cadangan") },
                onClick = { buka = false; simpan.launch("cadangan-hpp.json") },
            )
            DropdownMenuItem(text = { Text("Buka cadangan") }, onClick = { buka = false; tanya = true })
        }
    }
    if (tanya) {
        Tanya(
            "Buka cadangan?",
            "Semua hitungan yang ada sekarang akan diganti dengan isi cadangan.",
            "Pilih berkas",
            { tanya = false },
        ) { pilih.launch(arrayOf("*/*")) }
    }
}

@Composable
private fun KartuContoh(vm: HppViewModel) {
    var tanya by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = CardShape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            "Ada data contoh di sini. Harganya hanya ilustrasi.",
            Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(Modifier.padding(horizontal = 4.dp)) {
            TextButton(onClick = { tanya = true }) { Text("Mulai dari kosong") }
            TextButton(onClick = { vm.tutupContoh() }) { Text("Tutup") }
        }
    }
    if (tanya) {
        Tanya("Hapus semua hitungan?", "Semua hitungan akan dihapus, termasuk yang sudah Anda ubah.", "Hapus semua", { tanya = false }) {
            vm.kosongkan()
        }
    }
}

private val SaranBiaya = listOf("Bahan baku", "Kemasan", "Upah sendiri", "Gas dan listrik", "Ongkos kirim")
private val SaranBulanan = listOf("Sewa tempat", "Gaji tetap", "Listrik dan internet", "Penyusutan alat")

/** Chip tambah biaya. Nama yang sudah ada tidak ditawarkan lagi. */
@Composable
private fun Tambah(saran: List<String>, sudah: List<String>, onTambah: (String) -> Unit) {
    BarisGeser {
        AssistChip(onClick = { onTambah("") }, label = { Text("+ Tambah biaya", fontWeight = FontWeight.SemiBold) })
        saran.filter { s -> sudah.none { it.equals(s, ignoreCase = true) } }.forEach { s ->
            AssistChip(onClick = { onTambah(s) }, label = { Text(s) })
        }
    }
}

@Composable
private fun BarisNama(nama: String, onNama: (String) -> Unit, onHapus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextInput("Nama biaya", nama, onNama, Modifier.weight(1f))
        IconButton(onClick = onHapus) { Icon(Icons.Filled.Close, contentDescription = "Hapus biaya") }
    }
}

private fun LazyListScope.isian(vm: HppViewModel, h: Hitungan) {
    item(key = "produk") {
        Panel {
            TextInput("Nama hitungan", h.nama, { v -> vm.ubah(h.id) { it.copy(nama = v) } })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumInput("Sekali produksi jadi", h.hasil, { v -> vm.ubah(h.id) { it.copy(hasil = v) } }, Modifier.weight(1.3f))
                TextInput("Satuan", h.satuan, { v -> vm.ubah(h.id) { it.copy(satuan = v) } }, Modifier.weight(1f), "pcs")
            }
            Catatan("Isi jumlah yang layak jual saja. Yang rusak atau gagal jangan dihitung.")
        }
    }

    item(key = "judul-biaya") { Judul("Biaya sekali produksi", Modifier.padding(top = 8.dp)) }
    items(h.biaya, key = { "${h.id}-${it.id}" }) { b ->
        KartuBiaya(b, Modifier.animateItem(), { f -> vm.ubahBiaya(h.id, b.id, f) }) {
            vm.ubah(h.id) { x -> x.copy(biaya = x.biaya.filter { it.id != b.id }) }
        }
    }
    item(key = "tambah-biaya") {
        val adaUpah = (h.biaya.map { it.nama } + h.bulanan.map { it.nama })
            .any { n -> listOf("upah", "gaji", "tenaga").any { n.contains(it, ignoreCase = true) } }
        Column {
            Tambah(SaranBiaya, h.biaya.map { it.nama }) { n ->
                vm.ubah(h.id) { it.copy(biaya = it.biaya + Biaya(nama = n)) }
            }
            if (!adaUpah) Catatan("Upah belum dihitung. Tenaga Anda sendiri juga biaya.")
        }
    }

    item(key = "judul-bulanan") { Judul("Biaya tetap per bulan (opsional)", Modifier.padding(top = 8.dp)) }
    items(h.bulanan, key = { "${h.id}-${it.id}" }) { b ->
        Panel(Modifier.animateItem()) {
            BarisNama(b.nama, { v -> vm.ubahBulanan(h.id, b.id) { it.copy(nama = v) } }) {
                vm.ubah(h.id) { x -> x.copy(bulanan = x.bulanan.filter { it.id != b.id }) }
            }
            UangInput("Biaya per bulan", b.biaya, { v -> vm.ubahBulanan(h.id, b.id) { it.copy(biaya = v) } })
        }
    }
    if (h.bulanan.isNotEmpty()) item(key = "hasil-bulan") {
        Panel {
            NumInput("Produksi sebulan jadi", h.hasilBulan, { v -> vm.ubah(h.id) { it.copy(hasilBulan = v) } }, suffix = h.unit)
            Catatan("Biaya bulanan dibagi dengan jumlah ini. Kalau produknya lebih dari satu, isi hanya bagian biaya untuk produk ini.")
        }
    }
    item(key = "tambah-bulanan") {
        Tambah(SaranBulanan, h.bulanan.map { it.nama }) { n ->
            vm.ubah(h.id) { it.copy(bulanan = it.bulanan + BiayaBulanan(nama = n)) }
        }
    }
}

@Composable
private fun KartuBiaya(b: Biaya, modifier: Modifier, ubah: ((Biaya) -> Biaya) -> Unit, onHapus: () -> Unit) {
    Panel(modifier) {
        BarisNama(b.nama, { v -> ubah { it.copy(nama = v) } }, onHapus)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !b.dariBeli, onClick = { ubah { it.copy(dariBeli = false) } }, label = { Text("Isi total") })
            FilterChip(selected = b.dariBeli, onClick = { ubah { it.copy(dariBeli = true) } }, label = { Text("Dari harga beli") })
        }
        if (!b.dariBeli) {
            UangInput("Biaya sekali produksi", b.total, { v -> ubah { it.copy(total = v) } })
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumInput("Beli berapa", b.beliJumlah, { v -> ubah { it.copy(beliJumlah = v) } }, Modifier.weight(1f))
                TextInput("Satuan", b.satuan, { v -> ubah { it.copy(satuan = v) } }, Modifier.weight(1f), "kg, ml, pcs")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UangInput("Harga beli", b.beliHarga, { v -> ubah { it.copy(beliHarga = v) } }, Modifier.weight(1f))
                NumInput("Dipakai", b.pakai, { v -> ubah { it.copy(pakai = v) } }, Modifier.weight(1f), b.satuan)
            }
            if (b.beliJumlah <= 0 && b.beliHarga > 0) Catatan("Isi dulu \"Beli berapa\".", salah = true)
            else KeyValueRow("Biaya sekali produksi", rp(b.nilai), strong = true)
        }
    }
}

@Composable
private fun Aksi(vm: HppViewModel, h: Hitungan, onHapus: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = { vm.salin(h.id) }) { Text("Salin untuk dibandingkan") }
        TextButton(onClick = onHapus) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
    }
}

/** Ringkasan yang selalu terlihat di HP, juga saat mengetik. */
@Composable
private fun Ringkas(h: Hitungan, x: Hasil, onKlik: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = "Lihat hasil", onClick = onKlik).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("HPP per ${h.unit}", style = MaterialTheme.typography.labelMedium)
                Text(rp(x.hpp), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Harga jual", style = MaterialTheme.typography.labelMedium)
                Text(rp(x.jual.harga), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Hasilnya(vm: HppViewModel, h: Hitungan, x: Hasil) {
    KartuHpp(h, x)
    KartuJual(vm, h, x)
    KartuImpas(h, x)
    KartuCekHarga(vm, h, x)
    KartuRincian(x)
}

@Composable
private fun KartuHpp(h: Hitungan, x: Hasil) {
    val gerak by animateFloatAsState(x.hpp.toFloat(), tween(500), label = "hpp")
    // Setelah gerak selesai, tampilkan nilai aslinya karena Float tidak cukup teliti untuk angka besar.
    val tampil = if (abs(gerak - x.hpp) <= abs(x.hpp) * 1e-6) x.hpp else gerak.toDouble()
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("HPP per ${h.unit}", style = MaterialTheme.typography.titleMedium)
            Text(rp(tampil), fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold)
            Text(
                when {
                    x.kurangHasil -> "Isi dulu sekali produksi jadi berapa."
                    x.kurangHasilBulan -> "Biaya bulanan belum masuk. Isi dulu produksi sebulan."
                    x.bulananUnit > 0 -> "Produksi ${rp(x.produksiUnit)} + biaya bulanan ${rp(x.bulananUnit)}"
                    else -> "${rp(x.total)} dibagi ${fmtNum(x.qty)} ${h.unit}"
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun KartuJual(vm: HppViewModel, h: Hitungan, x: Hasil) {
    Panel {
        Judul("Harga jual")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumInput("Untung dari HPP", h.untung, { v -> vm.ubah(h.id) { it.copy(untung = v) } }, Modifier.weight(1f), "%")
            NumInput("Potongan jual", h.potongan, { v -> vm.ubah(h.id) { it.copy(potongan = v) } }, Modifier.weight(1f), "%")
        }
        Catatan("Potongan untuk biaya marketplace atau komisi. Kosongkan kalau tidak ada.")
        if (x.potonganSalah) {
            Catatan("Potongan harus di bawah 100%.", salah = true)
            return@Panel
        }
        Text(rp(x.jual.harga), fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        if (x.jual.potongan > 0) KeyValueRow("Potongan per ${h.unit}", rp(x.jual.potongan))
        KeyValueRow("Untung per ${h.unit}", rp(x.jual.untung))
        KeyValueRow("Untung dari harga jual", pct(x.jual.persenJual))
        KeyValueRow("Untung sekali produksi", rp(x.jual.untungProduksi), strong = true)
    }
}

@Composable
private fun KartuImpas(h: Hitungan, x: Hasil) {
    Panel {
        Judul("Batas impas")
        if (x.jual.impas <= 0) {
            Catatan("Isi biaya dan jumlah jadi untuk melihat batas impas.")
        } else {
            Text("${fmtNum(x.jual.impas)} ${h.unit}", fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
            Catatan("Dari ${fmtNum(x.qty)} ${h.unit} sekali produksi, biaya ${rp(x.total)} kembali setelah laku sebanyak ini.")
        }
    }
}

/** Bandingkan dengan harga yang benar-benar dipakai di lapangan. */
@Composable
private fun KartuCekHarga(vm: HppViewModel, h: Hitungan, x: Hasil) {
    Panel {
        Judul("Cek harga lain (opsional)")
        UangInput("Kalau dijual seharga", h.hargaCek, { v -> vm.ubah(h.id) { it.copy(hargaCek = v) } })
        if (h.hargaCek > 0 && x.hpp > 0 && !x.potonganSalah) {
            val j = jualDi(h.hargaCek, x.hpp, x.total, x.qty, h.potongan)
            if (j.untung < -1e-6) {
                Catatan("Rugi ${rp(-j.untung)} per ${h.unit}. Harga ini tidak menutup HPP.", salah = true)
            } else {
                KeyValueRow("Untung per ${h.unit}", rp(j.untung))
                KeyValueRow("Untung dari HPP", pct(j.persenHpp), strong = true)
                KeyValueRow("Batas impas", "${fmtNum(j.impas)} ${h.unit}")
            }
        }
    }
}

private val Palet = listOf(
    Color(0xFF2C6B4E), Color(0xFF3F8FB5), Color(0xFFD9A441), Color(0xFFC8664A),
    Color(0xFF7A62B8), Color(0xFF8AA64A), Color(0xFF4FA6A0), Color(0xFF9A8F7E),
)

@Composable
private fun KartuRincian(x: Hasil) {
    if (x.total <= 0) return
    Panel {
        Judul("Rincian sekali produksi")
        Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))) {
            x.baris.forEachIndexed { i, b ->
                val porsi = (b.biaya / x.total).toFloat()
                if (porsi > 0.001f) Box(Modifier.weight(porsi).fillMaxHeight().background(Palet[i % Palet.size]))
            }
        }
        x.baris.forEachIndexed { i, b ->
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.padding(top = 5.dp).size(10.dp).clip(RoundedCornerShape(3.dp)).background(Palet[i % Palet.size]))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(b.nama, style = MaterialTheme.typography.bodyMedium)
                    if (b.detail.isNotEmpty()) Text(
                        b.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(rp(b.biaya), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        pct(b.biaya / x.total * 100),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        KeyValueRow("Total", rp(x.total), strong = true)
    }
}
