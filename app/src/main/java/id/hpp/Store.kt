package id.hpp

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/** Ubah data ke teks JSON dan sebaliknya. Berkas versi 0.1 (bahan + resep) ikut terbaca. */
object Berkas {
    fun tulis(s: AppState): String = JSONObject()
        .put("versi", 2)
        .put("contoh", s.contoh)
        .put("aktif", s.aktif)
        .put("sembunyi", JSONArray(s.sembunyi.toList()))
        .put("hitungan", JSONArray(s.hitungan.map { h ->
            JSONObject()
                .put("id", h.id).put("nama", h.nama).put("hasil", h.hasil).put("satuan", h.satuan)
                .put("hasilBulan", h.hasilBulan).put("harga", h.harga)
                .put("biaya", JSONArray(h.biaya.map { b ->
                    JSONObject()
                        .put("id", b.id).put("nama", b.nama).put("dariBeli", b.dariBeli).put("total", b.total)
                        .put("beliJumlah", b.beliJumlah).put("beliHarga", b.beliHarga)
                        .put("satuan", b.satuan).put("pakai", b.pakai)
                }))
                .put("bulanan", JSONArray(h.bulanan.map { b ->
                    JSONObject().put("id", b.id).put("nama", b.nama).put("biaya", b.biaya)
                }))
        }))
        .toString()

    /** Melempar kesalahan bila isinya bukan data Kalkulator HPP. */
    fun baca(teks: String): AppState {
        val o = JSONObject(teks)
        return when {
            o.has("hitungan") -> bacaBaru(o)
            o.has("resep") -> bacaLama(o)
            else -> throw IllegalArgumentException("Bukan data Kalkulator HPP")
        }
    }

    private fun <T> JSONArray?.petakan(f: (JSONObject) -> T): List<T> =
        if (this == null) emptyList() else (0 until length()).map { f(getJSONObject(it)) }

    private fun JSONObject.id() = optString("id").ifBlank { newId() }
    private fun JSONObject.angka(k: String) = optDouble(k, 0.0).let { if (it.isNaN() || it.isInfinite()) 0.0 else it }

    private fun bacaBaru(o: JSONObject) = AppState(
        contoh = o.optBoolean("contoh"),
        aktif = o.optString("aktif"),
        sembunyi = o.optJSONArray("sembunyi")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }.orEmpty(),
        hitungan = o.getJSONArray("hitungan").petakan { h ->
            Hitungan(
                id = h.id(), nama = h.optString("nama"), hasil = h.angka("hasil"), satuan = h.optString("satuan"),
                hasilBulan = h.angka("hasilBulan"), harga = h.angka("harga"),
                biaya = h.optJSONArray("biaya").petakan {
                    Biaya(
                        it.id(), it.optString("nama"), it.optBoolean("dariBeli"), it.angka("total"),
                        it.angka("beliJumlah"), it.angka("beliHarga"), it.optString("satuan"), it.angka("pakai"),
                    )
                },
                bulanan = h.optJSONArray("bulanan").petakan { BiayaBulanan(it.id(), it.optString("nama"), it.angka("biaya")) },
            ).let { x ->
                if (h.has("harga")) x else x.copy(harga = hargaDariPersen(x, h.angka("hargaCek"), h.angka("untung"), h.angka("potongan")))
            }
        },
    )

    /** Versi sebelumnya menyimpan persen untung. Pakai harga yang pernah diketik; kalau tidak ada, hitung dari persennya. */
    private fun hargaDariPersen(h: Hitungan, diketik: Double, untung: Double, potongan: Double): Double = when {
        diketik > 0 -> diketik
        untung <= 0 || potongan >= 100 -> 0.0
        else -> (hitung(h).hpp * (1 + untung / 100) / (1 - potongan / 100)).let { if (it >= 100) Math.round(it).toDouble() else it }
    }

    /** Resep versi 0.1 dipindahkan tanpa mengubah HPP-nya. Susut menjadi satu baris biaya. */
    private fun bacaLama(o: JSONObject): AppState {
        val bahan = o.optJSONArray("bahan").petakan { it }.associateBy { it.optString("id") }
        return AppState(
            contoh = o.optBoolean("sample"),
            aktif = o.optString("aktif"),
            hitungan = o.getJSONArray("resep").petakan { r ->
                val dariBahan = r.optJSONArray("items").petakan { it }.mapNotNull { i ->
                    val b = bahan[i.optString("bahanId")] ?: return@mapNotNull null
                    Biaya(
                        id = i.id(), nama = b.optString("nama"), dariBeli = true, beliJumlah = 1.0,
                        beliHarga = b.angka("harga"), satuan = b.optString("satuan"), pakai = i.angka("qty"),
                    )
                }
                val susut = r.angka("susut")
                val biayaSusut = if (susut <= 0) emptyList() else listOf(
                    Biaya(nama = "Susut bahan ${fmtNum(susut)}%", total = dariBahan.sumOf { it.nilai } * susut / 100),
                )
                Hitungan(
                    id = r.id(), nama = r.optString("nama"), hasil = r.angka("hasil"), satuan = r.optString("satuan"),
                    biaya = dariBahan + biayaSusut + r.optJSONArray("lain").petakan {
                        Biaya(id = it.id(), nama = it.optString("nama"), total = it.angka("biaya"))
                    },
                ).let { it.copy(harga = hargaDariPersen(it, r.angka("hargaManual"), r.angka("margin"), 0.0)) }
            },
        )
    }
}

data class Muatan(val state: AppState?, val pesan: String? = null)

/**
 * Simpan data ke penyimpanan aplikasi. Tidak ada yang dikirim ke internet.
 * Berkas yang gagal dibaca tidak pernah ditimpa: berkas itu disisihkan, lalu salinan sebelumnya dipakai.
 */
class Store(private val dir: File) {
    private val utama = File(dir, "hpp.json")
    private val salinan = File(dir, "hpp.bak.json")
    private val lama = File(dir, "hpp-versi-0.1.json")

    @Synchronized
    fun muat(): Muatan {
        if (utama.exists()) {
            val teks = runCatching { utama.readText() }.getOrNull()
            val s = teks?.let { runCatching { Berkas.baca(it) }.getOrNull() }
            if (s != null) {
                if (!JSONObject(teks).has("hitungan") && !lama.exists()) runCatching { utama.copyTo(lama) }
                return Muatan(s)
            }
            utama.renameTo(File(dir, "hpp-rusak-${System.currentTimeMillis()}.json"))
        } else if (!salinan.exists()) {
            return Muatan(null)
        }
        val s = runCatching { Berkas.baca(salinan.readText()) }.getOrNull()
        return if (s != null) Muatan(s, "Data terakhir gagal dibaca, jadi salinan sebelumnya yang dibuka. Periksa lagi perubahan terakhir Anda.")
        else Muatan(AppState(), "Data tersimpan gagal dibaca. Berkasnya disisihkan, tidak dihapus. Kalau punya cadangan, buka lewat menu titik tiga.")
    }

    /** Mengembalikan false bila gagal, supaya pengguna bisa diberi tahu. */
    @Synchronized
    fun simpan(s: AppState): Boolean = runCatching {
        val tmp = File(dir, "hpp.tmp")
        FileOutputStream(tmp).use {
            it.write(Berkas.tulis(s).toByteArray())
            it.fd.sync()
        }
        if (utama.exists()) utama.copyTo(salinan, overwrite = true)
        check(tmp.renameTo(utama))
    }.isSuccess
}
