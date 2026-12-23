package id.hpp

import java.util.UUID
import kotlin.math.ceil

fun newId(): String = UUID.randomUUID().toString().take(8)

/**
 * Biaya sekali produksi. Bisa diisi totalnya langsung, atau dihitung dari harga beli:
 * beli 1.000 ml Rp60.000, dipakai 50 ml.
 */
data class Biaya(
    val id: String = newId(),
    val nama: String = "",
    val dariBeli: Boolean = false,
    val total: Double = 0.0,
    val beliJumlah: Double = 0.0,
    val beliHarga: Double = 0.0,
    val satuan: String = "",
    val pakai: Double = 0.0,
) {
    val nilai: Double
        get() = when {
            !dariBeli -> total
            beliJumlah > 0 -> beliHarga / beliJumlah * pakai
            else -> 0.0
        }
}

/** Biaya tetap yang keluar setiap bulan: sewa, gaji, listrik. */
data class BiayaBulanan(
    val id: String = newId(),
    val nama: String = "",
    val biaya: Double = 0.0,
)

data class Hitungan(
    val id: String = newId(),
    val nama: String = "",
    val hasil: Double = 0.0,
    val satuan: String = "pcs",
    val hasilBulan: Double = 0.0,
    val untung: Double = 0.0,
    val potongan: Double = 0.0,
    val hargaCek: Double = 0.0,
    val biaya: List<Biaya> = emptyList(),
    val bulanan: List<BiayaBulanan> = emptyList(),
) {
    val unit: String get() = satuan.ifBlank { "unit" }
    val judul: String get() = nama.ifBlank { "Tanpa nama" }
}

data class AppState(
    val contoh: Boolean = false,
    val aktif: String = "",
    /** Hitungan yang tidak ikut dibandingkan. */
    val sembunyi: Set<String> = emptySet(),
    val hitungan: List<Hitungan> = emptyList(),
) {
    val terpilih: Hitungan? get() = hitungan.firstOrNull { it.id == aktif } ?: hitungan.firstOrNull()
}

/** Satu baris biaya dalam sekali produksi, dengan namanya sendiri. */
data class Baris(val nama: String, val detail: String, val biaya: Double)

/** Hasil bila produk dijual di harga tertentu. */
data class Jual(
    val harga: Double,
    val potongan: Double,
    val untung: Double,
    val persenHpp: Double,
    val persenJual: Double,
    val untungProduksi: Double,
    /** Batas impas: berapa yang harus laku supaya biaya sekali produksi kembali. 0 = tidak tercapai. */
    val impas: Double,
)

data class Hasil(
    val produksiUnit: Double,
    val bulananUnit: Double,
    val hpp: Double,
    val total: Double,
    val qty: Double,
    val jual: Jual,
    val baris: List<Baris>,
    val kurangHasil: Boolean,
    val kurangHasilBulan: Boolean,
    val potonganSalah: Boolean,
)

fun hitung(h: Hitungan): Hasil {
    val qty = maxOf(h.hasil, 0.0)
    val produksi = h.biaya.sumOf { it.nilai }
    val bulanan = h.bulanan.sumOf { it.biaya }
    val adaBulanan = bulanan > 0 && h.hasilBulan > 0

    val produksiUnit = if (qty > 0) produksi / qty else 0.0
    val bulananUnit = if (qty > 0 && adaBulanan) bulanan / h.hasilBulan else 0.0
    val hpp = produksiUnit + bulananUnit
    val total = produksi + bulananUnit * qty

    val baris = h.biaya.map {
        Baris(
            it.nama.ifBlank { "Biaya tanpa nama" },
            if (it.dariBeli) "${fmtNum(it.pakai)} ${it.satuan}".trim() else "",
            it.nilai,
        )
    } + if (bulananUnit <= 0) emptyList() else h.bulanan.map {
        Baris(
            it.nama.ifBlank { "Biaya bulanan" },
            "bagian dari ${rp(it.biaya)} per bulan",
            it.biaya / h.hasilBulan * qty,
        )
    }

    val potonganSalah = h.potongan >= 100
    val harga = if (potonganSalah) 0.0 else hpp * (1 + h.untung / 100) / (1 - h.potongan / 100)
    return Hasil(
        produksiUnit, bulananUnit, hpp, total, qty,
        jualDi(harga, hpp, total, qty, h.potongan), baris,
        kurangHasil = qty <= 0,
        kurangHasilBulan = bulanan > 0 && h.hasilBulan <= 0,
        potonganSalah = potonganSalah,
    )
}

fun jualDi(harga: Double, hpp: Double, total: Double, qty: Double, persenPotongan: Double): Jual {
    val potongan = harga * persenPotongan / 100
    val bersih = harga - potongan
    val untung = bersih - hpp
    // Batas impas hanya ada kalau penjualan sekali produksi bisa menutup biayanya.
    val tercapai = bersih > 0 && qty > 0 && total > 0 && untung >= -1e-6
    // Hasil pecahan (mis. 2,5 kg) dibulatkan ke atas per 0,1; selain itu per satuan utuh.
    val langkah = if (qty % 1.0 != 0.0) 10.0 else 1.0
    val impas = if (tercapai) minOf(ceil(total / bersih * langkah - 1e-6) / langkah, qty) else 0.0
    return Jual(
        harga = harga,
        potongan = potongan,
        untung = untung,
        persenHpp = if (hpp > 0) untung / hpp * 100 else 0.0,
        persenJual = if (harga > 0) untung / harga * 100 else 0.0,
        untungProduksi = untung * qty,
        impas = impas,
    )
}

/** Data contoh supaya layar tidak kosong. Harga hanya ilustrasi. */
fun contohState(): AppState {
    val a = Hitungan(
        id = "c1", nama = "HPP 1: kemasan plastik", hasil = 50.0, satuan = "bungkus",
        hasilBulan = 600.0, untung = 50.0,
        biaya = listOf(
            Biaya("a1", "Singkong", true, 0.0, 1.0, 5000.0, "kg", 10.0),
            Biaya("a2", "Minyak goreng", true, 0.0, 2.0, 38000.0, "liter", 3.0),
            Biaya("a3", "Kemasan plastik", true, 0.0, 100.0, 40000.0, "lembar", 50.0),
            Biaya("a4", "Upah sendiri", total = 75000.0),
        ),
        bulanan = listOf(BiayaBulanan("t1", "Sewa tempat", 600000.0)),
    )
    val b = a.copy(
        id = "c2", nama = "HPP 2: kemasan berdiri",
        biaya = a.biaya.map {
            if (it.id == "a3") it.copy(nama = "Kemasan berdiri", beliHarga = 120000.0) else it
        },
    )
    return AppState(contoh = true, aktif = "c1", hitungan = listOf(a, b))
}
