package id.hpp

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

@Composable
fun HasilScreen(vm: HppViewModel, wide: Boolean) {
    val s = vm.state
    val r = s.resep.firstOrNull { it.id == s.aktif } ?: s.resep.firstOrNull()

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 20.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "kepala") {
            PageHead("Hasil", "HPP, harga jual saran, dan titik balik modal untuk satu batch.")
        }
        item(key = "chip") {
            ResepChips(s.resep, r?.id.orEmpty(), onPick = { vm.pilih(it) })
        }
        if (r == null) {
            item(key = "kosong") {
                Panel { Text("Belum ada resep. Buat resep dulu di menu Resep.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            return@LazyColumn
        }
        val h = hitung(r, s.bahan)
        if (wide) {
            item(key = "dua-kolom") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { Utama(vm, r, h) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { Bandingkan(vm, r, s) }
                }
            }
        } else {
            item(key = "utama") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Utama(vm, r, h) }
            }
            item(key = "banding") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Bandingkan(vm, r, s) }
            }
        }
    }
}

@Composable
private fun Utama(vm: HppViewModel, r: Resep, h: Hasil) {
    Hero(r, h)
    Stats(r, h)
    HargaLapangan(vm, r, h)
    Komposisi(h)
}

/** Isi harga jual yang benar-benar dipakai di lapangan, lalu lihat margin riilnya. */
@Composable
private fun HargaLapangan(vm: HppViewModel, r: Resep, h: Hasil) {
    val u = r.satuan.ifBlank { "unit" }
    Panel {
        Eyebrow("Harga jual di lapangan")
        NumInput(
            label = "Harga jual per $u (Rp)",
            value = r.hargaManual,
            onValue = { v -> vm.ubahResep(r.id) { it.copy(hargaManual = v) } },
            key = r.id,
        )
        if (r.hargaManual <= 0) {
            Text(
                "Isi harga jual yang Anda pakai di lapangan untuk melihat margin riilnya. Harga saran: ${rp(h.harga)}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Panel
        }
        val a = analisaHarga(h, r.hargaManual)
        val rugi = a.untung < 0
        val warna = if (rugi) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Eyebrow("Margin riil dari HPP")
            Text(pct(a.marginHpp), fontFamily = Mono, fontSize = 36.sp, fontWeight = FontWeight.Medium, color = warna)
            val selisih = a.marginHpp - r.margin
            val banding = when {
                kotlin.math.abs(selisih) < 0.05 -> "sama dengan target ${fmtNum(r.margin)}%"
                selisih > 0 -> "${fmt1(selisih)} poin di atas target ${fmtNum(r.margin)}%"
                else -> "${fmt1(-selisih)} poin di bawah target ${fmtNum(r.margin)}%"
            }
            Text(banding, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KeyValueRow("Margin dari harga jual", pct(a.marginJual))
            KeyValueRow("Untung per $u", rp(a.untung))
            KeyValueRow("Untung satu batch", rp(a.untungBatch))
            KeyValueRow("Balik modal", if (a.untung > 0) "${a.bep} $u" else "-")
            KeyValueRow("Selisih dari harga saran", rpBertanda(r.hargaManual - h.harga))
        }
        if (rugi) {
            Text(
                "Harga jual di bawah HPP. Setiap $u rugi ${rp(-a.untung)}.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun Hero(r: Resep, h: Hasil) {
    val anim by animateFloatAsState(h.hpp.toFloat(), tween(600), label = "hpp")
    val ink = MaterialTheme.colorScheme.onPrimary
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "HPP PER ${r.satuan.ifBlank { "unit" }}".uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = ink.copy(alpha = 0.8f),
            )
            Text(rp(anim.toDouble()), fontFamily = Mono, fontSize = 44.sp, fontWeight = FontWeight.Medium, color = ink)
            Text(
                "Satu batch jadi ${fmtNum(r.hasil)} ${r.satuan}, total biaya ${rp(h.total)}",
                style = MaterialTheme.typography.bodyMedium,
                color = ink.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun Stats(r: Resep, h: Hasil) {
    val u = r.satuan.ifBlank { "unit" }
    val data = listOf(
        "Harga jual saran" to rp(h.harga),
        "Untung per $u" to rp(h.untung),
        "Balik modal" to (if (h.bep > 0) "${h.bep} $u" else "-"),
        "Untung satu batch" to rp(h.untungBatch),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        data.chunked(2).forEach { baris ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                baris.forEach { (judul, nilai) ->
                    Panel(Modifier.weight(1f)) {
                        Eyebrow(judul)
                        Text(nilai, fontFamily = Mono, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

private val Palet = listOf(
    Color(0xFF2C6B4E), Color(0xFF3F8FB5), Color(0xFFD9A441), Color(0xFFC8664A),
    Color(0xFF7A62B8), Color(0xFF8AA64A), Color(0xFF4FA6A0), Color(0xFF9A8F7E),
)

@Composable
private fun Komposisi(h: Hasil) {
    Panel {
        Eyebrow("Rincian biaya satu batch")
        if (h.baris.isEmpty() || h.total <= 0) {
            Text(
                "Belum ada biaya. Tambahkan bahan di menu Resep.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Panel
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.outlineVariant),
        ) {
            h.baris.forEachIndexed { i, b ->
                val frac by animateFloatAsState((b.biaya / h.total).toFloat(), tween(600), label = "frac$i")
                if (frac > 0.001f) {
                    Box(Modifier.weight(frac).fillMaxHeight().background(Palet[i % Palet.size]))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            h.baris.forEachIndexed { i, b ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier
                            .padding(top = 5.dp)
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Palet[i % Palet.size]),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(b.nama, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        if (b.detail.isNotEmpty()) {
                            Text(
                                b.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(rp(b.biaya), fontFamily = Mono, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${Math.round(b.biaya / h.total * 100)}%",
                            fontFamily = Mono,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        KeyValueRow("Total satu batch", rp(h.total), strong = true)
    }
}

@Composable
private fun Bandingkan(vm: HppViewModel, r: Resep, s: AppState) {
    Eyebrow("Bandingkan versi")
    val lain = s.resep.filter { it.id != r.id }
    if (lain.isEmpty()) {
        Panel {
            Text(
                "Buat satu resep lagi di menu Resep untuk membandingkan, misalnya versi dengan dan tanpa alkohol.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val o = lain.firstOrNull { it.id == s.banding } ?: lain.first()
    val a = hitung(r, s.bahan)
    val b = hitung(o, s.bahan)
    val u = r.satuan.ifBlank { "unit" }
    Panel {
        Text("Bandingkan dengan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ResepChips(lain, o.id, onPick = { vm.pilihBanding(it) })
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Spacer(Modifier.weight(1.25f))
            HeadCell(r.nama, Modifier.weight(1f))
            HeadCell(o.nama, Modifier.weight(1f))
            HeadCell("Selisih", Modifier.weight(1f))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        CmpRow("HPP per $u", a.hpp, b.hpp, ::rp, -1)
        CmpRow("Harga jual saran", a.harga, b.harga, ::rp, 0)
        CmpRow("Untung per $u", a.untung, b.untung, ::rp, 1)
        CmpRow("Total satu batch", a.total, b.total, ::rp, -1)
        CmpRow("Balik modal ($u)", a.bep.toDouble(), b.bep.toDouble(), { it.toLong().toString() }, -1)
        val dh = b.hpp - a.hpp
        if (abs(dh) >= 1 && a.hpp > 0) {
            Text(
                "Versi pembanding ${if (dh < 0) "lebih murah" else "lebih mahal"} ${rp(abs(dh))} per $u (${Math.round(abs(dh) / a.hpp * 100)}%).",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun HeadCell(text: String, modifier: Modifier) {
    Text(
        text,
        modifier = modifier.padding(start = 4.dp, bottom = 6.dp),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/** arah: -1 makin kecil makin baik, 1 makin besar makin baik, 0 netral. */
@Composable
private fun CmpRow(label: String, va: Double, vb: Double, fmt: (Double) -> String, arah: Int) {
    val d = vb - va
    val diam = abs(d) < 0.5
    val warna = when {
        diam || arah == 0 -> MaterialTheme.colorScheme.onSurface
        arah * d > 0 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1.25f), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(fmt(va), Modifier.weight(1f), fontFamily = Mono, fontSize = 12.sp, textAlign = TextAlign.End)
        Text(fmt(vb), Modifier.weight(1f), fontFamily = Mono, fontSize = 12.sp, textAlign = TextAlign.End)
        Text(
            if (diam) "0" else (if (d > 0) "+" else "-") + fmt(abs(d)),
            Modifier.weight(1f),
            fontFamily = Mono,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = warna,
            textAlign = TextAlign.End,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
