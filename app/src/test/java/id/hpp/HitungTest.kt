package id.hpp

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class HitungTest {
    private val dasar = Hitungan(
        hasil = 20.0, hasilBulan = 500.0, untung = 50.0,
        biaya = listOf(Biaya(nama = "Bahan", total = 200000.0)),
        bulanan = listOf(BiayaBulanan(nama = "Sewa", biaya = 1500000.0)),
    )

    @Test fun angkaTerbacaCaraIndonesia() {
        assertEquals(1500.0, bacaUang("1.500"), 0.0)
        assertEquals(1500000.0, bacaUang("1.500.000"), 0.0)
        assertEquals(1500.5, bacaUang("Rp1.500,5"), 0.0)
        assertEquals(1500.0, bacaJumlah("1.500"), 0.0)
        assertEquals(1500000.0, bacaJumlah("1.500.000"), 0.0)
        assertEquals(2.5, bacaJumlah("2.5"), 0.0)
        assertEquals(2.5, bacaJumlah("2,5"), 0.0)
        assertEquals(0.125, bacaJumlah("0.125"), 0.0)
        assertEquals(0.0, bacaJumlah("."), 0.0)
        for (v in listOf(0.0, 1.5, 1500.0, 0.001, 123456789.25)) {
            assertEquals(v, bacaUang(teksAngka(v)), 0.0)
            assertEquals(v, bacaJumlah(teksAngka(v)), 0.0)
        }
        assertEquals("Rp1.500.000", rp(1500000.0))
        assertEquals("Rp3,5", rp(3.5))
        assertEquals("-Rp500", rp(-500.0))
    }

    @Test fun hppHargaDanImpas() {
        val x = hitung(dasar)
        assertEquals(13000.0, x.hpp, 1e-6)
        assertEquals(19500.0, x.jual.harga, 1e-6)
        assertEquals(6500.0, x.jual.untung, 1e-6)
        assertEquals(260000.0, x.total, 1e-6)
        assertEquals(14.0, x.jual.impas, 0.0) // 260.000 / 19.500 = 13,3
        assertEquals(x.total, x.baris.sumOf { it.biaya }, 1e-6)
    }

    @Test fun potonganTidakMengurangiUntung() {
        val x = hitung(dasar.copy(potongan = 10.0))
        assertEquals(6500.0, x.jual.untung, 1e-6)
        assertEquals(19500.0 / 0.9, x.jual.harga, 1e-6)
        assertTrue(hitung(dasar.copy(potongan = 100.0)).potonganSalah)
    }

    @Test fun kasusTepi() {
        val kosong = hitung(Hitungan())
        assertEquals(0.0, kosong.hpp, 0.0)
        assertTrue(kosong.kurangHasil)
        assertTrue(hitung(dasar.copy(hasilBulan = 0.0)).kurangHasilBulan)
        assertEquals(20.0, hitung(dasar.copy(untung = 0.0)).jual.impas, 0.0)
        val rugi = jualDi(12000.0, 13000.0, 260000.0, 20.0, 0.0)
        assertEquals(0.0, rugi.impas, 0.0)
        assertEquals(3000.0, Biaya(dariBeli = true, beliJumlah = 1000.0, beliHarga = 60000.0, pakai = 50.0).nilai, 1e-9)
    }

    private val lama = """{"sample":false,"aktif":"r1","banding":"","bahan":[{"id":"b1","nama":"Minyak","satuan":"ml","harga":1500}],
        "resep":[{"id":"r1","nama":"Semprot","hasil":20,"satuan":"botol","susut":5,"margin":50,"hargaManual":15000,
        "items":[{"id":"i1","bahanId":"b1","qty":60}],"lain":[{"id":"l1","nama":"Ongkir","biaya":10000}]}]}"""

    @Test fun dataLamaPindahDenganHppSama() {
        val h = Berkas.baca(lama).hitungan.single()
        assertEquals((90000 * 1.05 + 10000) / 20, hitung(h).hpp, 1e-9)
        assertEquals(50.0, h.untung, 0.0)
        assertEquals(15000.0, h.hargaCek, 0.0)
    }

    @Test fun simpanMuatDanBerkasRusak() {
        val dir = Files.createTempDirectory("hpp").toFile()
        val utama = File(dir, "hpp.json")
        val store = Store(dir)
        assertNull(store.muat().state)

        utama.writeText(lama)
        val s = store.muat().state!!
        assertTrue(File(dir, "hpp-versi-0.1.json").exists())
        assertTrue(store.simpan(s))
        assertEquals(s, store.muat().state)
        val s2 = s.copy(aktif = "x", sembunyi = setOf("r1"))
        assertTrue(store.simpan(s2))
        assertEquals(s2, store.muat().state)

        utama.writeText("{rusak")
        val m = store.muat()
        assertEquals(s, m.state)
        assertNotNull(m.pesan)
        assertTrue(dir.listFiles()!!.any { it.name.startsWith("hpp-rusak-") && it.readText() == "{rusak" })
    }

    @Test fun contohMasukAkal() {
        contohState().hitungan.forEach { assertTrue(hitung(it).hpp in 1000.0..20000.0) }
        assertEquals(contohState(), Berkas.baca(Berkas.tulis(contohState())))
    }
}
