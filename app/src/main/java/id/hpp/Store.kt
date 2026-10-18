package id.hpp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Simpan data ke satu berkas JSON di penyimpanan aplikasi. Tidak ada yang dikirim ke internet. */
object Store {
    private const val NAME = "hpp.json"

    fun load(c: Context): AppState? = try {
        val f = File(c.filesDir, NAME)
        if (f.exists()) fromJson(JSONObject(f.readText())) else null
    } catch (e: Exception) {
        null
    }

    fun save(c: Context, s: AppState) {
        try {
            val tmp = File(c.filesDir, "$NAME.tmp")
            tmp.writeText(toJson(s).toString())
            val dst = File(c.filesDir, NAME)
            if (!tmp.renameTo(dst)) {
                dst.delete()
                tmp.renameTo(dst)
            }
        } catch (e: Exception) {
            // Gagal menyimpan tidak boleh menutup aplikasi.
        }
    }

    private fun <T> JSONArray?.mapObjs(f: (JSONObject) -> T): List<T> {
        val a = this ?: return emptyList()
        val out = ArrayList<T>()
        for (i in 0 until a.length()) out.add(f(a.getJSONObject(i)))
        return out
    }

    private fun fromJson(o: JSONObject): AppState = AppState(
        sample = o.optBoolean("sample", false),
        aktif = o.optString("aktif", ""),
        banding = o.optString("banding", ""),
        bahan = o.optJSONArray("bahan").mapObjs {
            Bahan(it.optString("id"), it.optString("nama"), it.optString("satuan"), it.optDouble("harga", 0.0))
        },
        resep = o.optJSONArray("resep").mapObjs { r ->
            Resep(
                id = r.optString("id"),
                nama = r.optString("nama"),
                hasil = r.optDouble("hasil", 0.0),
                satuan = r.optString("satuan"),
                susut = r.optDouble("susut", 0.0),
                margin = r.optDouble("margin", 0.0),
                jam = r.optDouble("jam", 0.0),
                tarif = r.optDouble("tarif", 0.0),
                items = r.optJSONArray("items").mapObjs {
                    ItemResep(it.optString("id"), it.optString("bahanId"), it.optDouble("qty", 0.0))
                },
                lain = r.optJSONArray("lain").mapObjs {
                    BiayaLain(it.optString("id"), it.optString("nama"), it.optDouble("biaya", 0.0))
                },
            )
        },
    )

    private fun toJson(s: AppState): JSONObject {
        val o = JSONObject()
        o.put("sample", s.sample)
        o.put("aktif", s.aktif)
        o.put("banding", s.banding)
        val bahan = JSONArray()
        for (b in s.bahan) {
            bahan.put(JSONObject().put("id", b.id).put("nama", b.nama).put("satuan", b.satuan).put("harga", b.harga))
        }
        o.put("bahan", bahan)
        val resep = JSONArray()
        for (r in s.resep) {
            val items = JSONArray()
            for (i in r.items) items.put(JSONObject().put("id", i.id).put("bahanId", i.bahanId).put("qty", i.qty))
            val lain = JSONArray()
            for (l in r.lain) lain.put(JSONObject().put("id", l.id).put("nama", l.nama).put("biaya", l.biaya))
            resep.put(
                JSONObject()
                    .put("id", r.id).put("nama", r.nama).put("hasil", r.hasil).put("satuan", r.satuan)
                    .put("susut", r.susut).put("margin", r.margin).put("jam", r.jam).put("tarif", r.tarif)
                    .put("items", items).put("lain", lain)
            )
        }
        o.put("resep", resep)
        return o
    }
}
