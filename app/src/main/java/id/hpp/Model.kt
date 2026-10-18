package id.hpp

import java.text.NumberFormat
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil

fun newId(): String = UUID.randomUUID().toString().take(8)

data class Bahan(
    val id: String = newId(),
    val nama: String = "",
    val satuan: String = "ml",
    val harga: Double = 0.0,
)

data class ItemResep(
    val id: String = newId(),
    val bahanId: String = "",
    val qty: Double = 0.0,
)

data class BiayaLain(
    val id: String = newId(),
    val nama: String = "",
    val biaya: Double = 0.0,
)

data class Resep(
    val id: String = newId(),
    val nama: String = "Resep baru",
    val hasil: Double = 10.0,
    val satuan: String = "botol",
    val susut: Double = 5.0,
    val margin: Double = 50.0,
    val hargaManual: Double = 0.0,
    val items: List<ItemResep> = emptyList(),
    val lain: List<BiayaLain> = emptyList(),
)

data class AppState(
    val sample: Boolean = false,
    val aktif: String = "",
    val banding: String = "",
    val bahan: List<Bahan> = emptyList(),
    val resep: List<Resep> = emptyList(),
)

enum class Kelompok { Bahan, Susut, Lain }

/** Satu baris biaya dengan namanya sendiri, supaya tidak ada biaya yang digabung. */
data class BarisBiaya(
    val kelompok: Kelompok,
    val nama: String,
    val detail: String,
    val biaya: Double,
)

data class Hasil(
    val bahan: Double,
    val susut: Double,
    val lain: Double,
    val total: Double,
    val qty: Double,
    val hpp: Double,
    val harga: Double,
    val untung: Double,
    val bep: Int,
    val untungBatch: Double,
    val baris: List<BarisBiaya>,
)

/** Hitung HPP satu batch. Margin dihitung dari HPP (markup), susut dari biaya bahan. */
fun hitung(r: Resep, bahan: List<Bahan>): Hasil {
    val map = bahan.associateBy { it.id }
    val baris = ArrayList<BarisBiaya>()
    var biayaBahan = 0.0
    for (item in r.items) {
        val b = map[item.bahanId] ?: continue
        val biaya = item.qty * b.harga
        biayaBahan += biaya
        baris.add(
            BarisBiaya(Kelompok.Bahan, b.nama.ifBlank { "Bahan tanpa nama" }, "${fmtNum(item.qty)} ${b.satuan}".trim(), biaya)
        )
    }
    val susut = biayaBahan * r.susut / 100.0
    if (r.susut > 0) baris.add(BarisBiaya(Kelompok.Susut, "Susut bahan", "${fmtNum(r.susut)}%", susut))
    for (l in r.lain) baris.add(BarisBiaya(Kelompok.Lain, l.nama.ifBlank { "Biaya tanpa nama" }, "", l.biaya))
    val lain = r.lain.sumOf { it.biaya }
    val total = biayaBahan + susut + lain
    val qty = maxOf(r.hasil, 0.0)
    val hpp = if (qty > 0) total / qty else 0.0
    val harga = hpp * (1 + r.margin / 100.0)
    val untung = harga - hpp
    val bep = if (harga > 0 && qty > 0) ceil(total / harga - 1e-9).toInt() else 0
    return Hasil(biayaBahan, susut, lain, total, qty, hpp, harga, untung, bep, untung * qty, baris)
}

/** Hasil analisis bila Anda menjual di harga tertentu (harga di lapangan). */
data class AnalisaHarga(
    val harga: Double,
    val untung: Double,
    val marginHpp: Double,
    val marginJual: Double,
    val untungBatch: Double,
    val bep: Int,
)

/** Margin dari HPP = untung / HPP. Margin dari harga jual = untung / harga jual. */
fun analisaHarga(h: Hasil, harga: Double): AnalisaHarga {
    val untung = harga - h.hpp
    val mHpp = if (h.hpp > 0) untung / h.hpp * 100.0 else 0.0
    val mJual = if (harga > 0) untung / harga * 100.0 else 0.0
    val bep = if (harga > 0 && h.qty > 0 && untung > 0) ceil(h.total / harga - 1e-9).toInt() else 0
    return AnalisaHarga(harga, untung, mHpp, mJual, untung * h.qty, bep)
}

private val rupiahFormat: NumberFormat =
    NumberFormat.getIntegerInstance(Locale("id", "ID")).apply { isGroupingUsed = true }

fun fmt1(v: Double): String = String.format(Locale("id", "ID"), "%.1f", v)

fun pct(v: Double): String = fmt1(v) + "%"

fun rpBertanda(v: Double): String =
    (if (v > 0.5) "+" else if (v < -0.5) "-" else "") + rp(kotlin.math.abs(v))

fun rp(v: Double): String = "Rp" + rupiahFormat.format(Math.round(v))

fun fmtNum(d: Double): String =
    if (d == d.toLong().toDouble()) d.toLong().toString() else d.toString()

/** Data contoh supaya layar tidak kosong. Harga hanya ilustrasi. */
fun sampleState(): AppState = AppState(
    sample = true,
    aktif = "r1",
    banding = "r2",
    bahan = listOf(
        Bahan("b1", "Minyak atsiri jeruk purut", "ml", 1500.0),
        Bahan("b2", "Alkohol 96%", "ml", 60.0),
        Bahan("b3", "Pelarut nabati", "ml", 90.0),
        Bahan("b4", "Air bersih", "ml", 3.0),
        Bahan("b5", "Botol semprot 100 ml", "pcs", 2500.0),
        Bahan("b6", "Label stiker", "pcs", 400.0),
    ),
    resep = listOf(
        Resep(
            id = "r1", nama = "Pengusir semut, pakai alkohol", hasil = 20.0, satuan = "botol",
            susut = 5.0, margin = 50.0, hargaManual = 15000.0,
            items = listOf(
                ItemResep("i1", "b1", 60.0), ItemResep("i2", "b2", 1000.0), ItemResep("i3", "b4", 940.0),
                ItemResep("i4", "b5", 20.0), ItemResep("i5", "b6", 20.0),
            ),
            lain = listOf(BiayaLain("l1", "Ongkos kirim bahan", 10000.0)),
        ),
        Resep(
            id = "r2", nama = "Pengusir semut, tanpa alkohol", hasil = 20.0, satuan = "botol",
            susut = 5.0, margin = 50.0,
            items = listOf(
                ItemResep("j1", "b1", 60.0), ItemResep("j2", "b3", 1000.0), ItemResep("j3", "b4", 940.0),
                ItemResep("j4", "b5", 20.0), ItemResep("j5", "b6", 20.0),
            ),
            lain = listOf(BiayaLain("m1", "Ongkos kirim bahan", 10000.0)),
        ),
    ),
)
