package id.hpp

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = Store(app.filesDir)
    private val muatan = store.muat()

    var state by mutableStateOf(muatan.state ?: contohState())
        private set

    /** Pemberitahuan untuk pengguna; null bila tidak ada. */
    var pesan by mutableStateOf(muatan.pesan)
        private set

    private var saveJob: Job? = null
    private var tersimpan: AppState? = muatan.state
    private var sudahDiberiTahu = false

    fun tutupPesan() { pesan = null }

    private fun update(block: (AppState) -> AppState) {
        state = block(state)
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(500)
            val s = state
            catat(s, withContext(Dispatchers.IO) { store.simpan(s) })
        }
    }

    private fun catat(s: AppState, berhasil: Boolean) {
        if (berhasil) {
            tersimpan = s
            sudahDiberiTahu = false
        } else if (!sudahDiberiTahu) {
            sudahDiberiTahu = true
            pesan = "Data gagal disimpan. Periksa sisa penyimpanan perangkat."
        }
    }

    fun saveNow() {
        saveJob?.cancel()
        val s = state
        if (s != tersimpan) catat(s, store.simpan(s))
    }

    override fun onCleared() = saveNow()

    // ---- hitungan ----
    private fun namaBaru(): String {
        val dipakai = state.hitungan.map { it.nama }
        return generateSequence(1) { it + 1 }.map { "HPP $it" }
            .first { n -> dipakai.none { it == n || it.startsWith("$n:") } }
    }

    fun baru() {
        val h = Hitungan(nama = namaBaru())
        update { it.copy(hitungan = it.hitungan + h, aktif = h.id) }
    }

    fun salin(id: String) {
        val asal = state.hitungan.firstOrNull { it.id == id } ?: return
        val h = asal.copy(
            id = newId(),
            nama = namaBaru(),
            biaya = asal.biaya.map { it.copy(id = newId()) },
            bulanan = asal.bulanan.map { it.copy(id = newId()) },
        )
        update { it.copy(hitungan = it.hitungan + h, aktif = h.id) }
    }

    fun hapus(id: String) = update { s ->
        val sisa = s.hitungan.filter { it.id != id }
        s.copy(
            hitungan = sisa,
            sembunyi = s.sembunyi - id,
            aktif = if (s.aktif == id) sisa.firstOrNull()?.id.orEmpty() else s.aktif,
        )
    }

    fun pilih(id: String) = update { it.copy(aktif = id) }

    fun ubah(id: String, f: (Hitungan) -> Hitungan) =
        update { s -> s.copy(hitungan = s.hitungan.map { if (it.id == id) f(it) else it }) }

    fun ubahBiaya(id: String, biayaId: String, f: (Biaya) -> Biaya) =
        ubah(id) { h -> h.copy(biaya = h.biaya.map { if (it.id == biayaId) f(it) else it }) }

    fun ubahBulanan(id: String, biayaId: String, f: (BiayaBulanan) -> BiayaBulanan) =
        ubah(id) { h -> h.copy(bulanan = h.bulanan.map { if (it.id == biayaId) f(it) else it }) }

    fun ikutBanding(id: String, ikut: Boolean) =
        update { it.copy(sembunyi = if (ikut) it.sembunyi - id else it.sembunyi + id) }

    // ---- data contoh ----
    fun tutupContoh() = update { it.copy(contoh = false) }

    fun kosongkan() = update { AppState() }

    // ---- cadangan ----
    fun simpanCadangan(uri: Uri) {
        val teks = Berkas.tulis(state)
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!
                        .use { it.write(teks.toByteArray()) }
                }.isSuccess
            }
            pesan = if (ok) "Cadangan tersimpan." else "Cadangan gagal disimpan. Coba pilih tempat lain."
        }
    }

    fun bukaCadangan(uri: Uri) {
        viewModelScope.launch {
            val s = withContext(Dispatchers.IO) {
                runCatching {
                    Berkas.baca(
                        getApplication<Application>().contentResolver.openInputStream(uri)!!
                            .use { it.readBytes().decodeToString() },
                    )
                }.getOrNull()
            }
            if (s == null) {
                pesan = "Berkas ini bukan cadangan Kalkulator HPP. Data Anda tidak berubah."
            } else {
                update { s }
                pesan = "Cadangan dibuka: ${s.hitungan.size} hitungan."
            }
        }
    }
}
