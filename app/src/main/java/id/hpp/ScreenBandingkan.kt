package id.hpp

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

private val LebarLabel = 96.dp
private val KolomMin = 98.dp
private val KolomMaks = 180.dp

@Composable
fun BandingkanScreen(vm: HppViewModel, onHitung: () -> Unit) {
    val s = vm.state
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 20.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Bandingkan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        if (s.hitungan.size < 2) {
            item {
                Panel {
                    Catatan("Butuh minimal dua hitungan. Salin yang sudah ada, lalu ubah biayanya.")
                    val asal = s.terpilih
                    Button(onClick = { if (asal != null) vm.salin(asal.id) else vm.baru(); onHitung() }) {
                        Text(if (asal != null) "Salin ${asal.judul}" else "Buat hitungan")
                    }
                }
            }
            return@LazyColumn
        }
        item {
            BarisGeser {
                s.hitungan.forEach { h ->
                    val ikut = h.id !in s.sembunyi
                    FilterChip(selected = ikut, onClick = { vm.ikutBanding(h.id, !ikut) }, label = { Text(h.judul) })
                }
            }
        }
        item { Tabel(s.hitungan.filter { it.id !in s.sembunyi }) }
    }
}

@Composable
private fun Tabel(daftar: List<Hitungan>) {
    Panel {
        if (daftar.isEmpty()) {
            Catatan("Pilih hitungan yang mau dibandingkan.")
            return@Panel
        }
        val hasil = daftar.map { hitung(it) }
        val satuanSama = daftar.map { it.unit.trim().lowercase() }.distinct().size == 1
        // Yang belum terisi tidak ikut dinilai, supaya HPP Rp0 tidak dianggap paling murah.
        val sah = hasil.filter { it.hpp > 0 && !it.kurangHasilBulan }
        val bisaDinilai = satuanSama && sah.size > 1

        val terjual = sah.filter { it.jual.harga > 0 }

        fun terbaik(sah: List<Hasil>, nilai: (Hasil) -> Double, kecil: Boolean): (Hasil) -> Boolean {
            if (!satuanSama || sah.size < 2) return { false }
            val t = if (kecil) sah.minOf(nilai) else sah.maxOf(nilai)
            return if (sah.all { nilai(it) == t }) ({ false }) else ({ it in sah && nilai(it) == t })
        }
        val hppTerbaik = terbaik(sah, { it.hpp }, kecil = true)

        if (bisaDinilai) {
            val murah = sah.minOf { it.hpp }
            val mahal = sah.maxOf { it.hpp }
            if (mahal > murah) {
                Text(
                    "${daftar[hasil.indexOfFirst(hppTerbaik)].judul} paling hemat: ${rp(mahal - murah)} per ${daftar[0].unit} di bawah yang termahal.",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            } else Catatan("HPP-nya sama.")
        } else if (!satuanSama) {
            Catatan("Satuannya berbeda, jadi angkanya tidak bisa dibandingkan langsung.", salah = true)
        }
        if (sah.size < hasil.size) Catatan("Ada hitungan yang belum lengkap, jadi tidak ikut dinilai.")

        val geser = rememberScrollState()
        BarisTabel("", daftar.map { it.judul to false }, geser, kepala = true)
        BarisTabel("HPP", hasil.map { rp(it.hpp) to hppTerbaik(it) }, geser)
        BarisTabel("Harga jual", hasil.map { it.jika(it.jual.harga) to false }, geser)
        val untung = terbaik(terjual, { it.jual.untung }, kecil = false)
        BarisTabel("Untung per satuan", hasil.map { it.jika(it.jual.untung) to untung(it) }, geser)
        val persen = terbaik(terjual, { it.jual.persenJual }, kecil = false)
        BarisTabel("Untung dari harga jual", hasil.map { (if (it.jual.harga > 0) pct(it.jual.persenJual) else "-") to persen(it) }, geser)
        BarisTabel("Untung sekali produksi", hasil.map { it.jika(it.jual.untungProduksi) to false }, geser)
        BarisTabel(
            "Batas impas",
            hasil.mapIndexed { i, x -> (if (x.jual.impas > 0) "${fmtNum(x.jual.impas)} dari ${fmtNum(x.qty)} ${daftar[i].unit}" else "-") to false },
            geser,
        )
    }
}

/** Harga jual belum diisi: tampilkan tanda hubung, bukan Rp0. */
private fun Hasil.jika(v: Double): String = if (jual.harga > 0) rp(v) else "-"

/** Kolom label diam, kolom nilai digeser bersama. */
@Composable
private fun BarisTabel(label: String, sel: List<Pair<String, Boolean>>, geser: androidx.compose.foundation.ScrollState, kepala: Boolean = false) {
    Column {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                Modifier.width(LebarLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BoxWithConstraints(Modifier.weight(1f)) {
              // Kolom dibagi rata selama muat; kalau terlalu banyak, tabel digeser ke samping.
              val lebar = (maxWidth / sel.size).coerceIn(KolomMin, KolomMaks)
              Row(Modifier.horizontalScroll(geser)) {
                sel.forEach { (teks, unggul) ->
                    Text(
                        teks,
                        Modifier.width(lebar).padding(start = 8.dp),
                        style = if (kepala) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                        fontWeight = if (unggul || kepala) FontWeight.Bold else FontWeight.Normal,
                        color = if (unggul) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        maxLines = if (kepala) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
              }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
