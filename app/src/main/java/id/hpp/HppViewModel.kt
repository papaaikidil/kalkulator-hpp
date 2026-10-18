package id.hpp

import android.app.Application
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

    var state by mutableStateOf(Store.load(app) ?: sampleState())
        private set

    private var saveJob: Job? = null

    private fun update(block: (AppState) -> AppState) {
        state = block(state)
        scheduleSave()
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(500)
            val snapshot = state
            withContext(Dispatchers.IO) { Store.save(getApplication(), snapshot) }
        }
    }

    fun saveNow() {
        saveJob?.cancel()
        Store.save(getApplication(), state)
    }

    override fun onCleared() {
        saveNow()
    }

    // ---- bahan ----
    fun tambahBahan() = update { it.copy(bahan = it.bahan + Bahan()) }

    fun ubahBahan(id: String, f: (Bahan) -> Bahan) =
        update { s -> s.copy(bahan = s.bahan.map { if (it.id == id) f(it) else it }) }

    fun hapusBahan(id: String) = update { s ->
        s.copy(
            bahan = s.bahan.filter { it.id != id },
            resep = s.resep.map { r -> r.copy(items = r.items.filter { it.bahanId != id }) },
        )
    }

    fun jumlahResepPakai(bahanId: String): Int =
        state.resep.count { r -> r.items.any { it.bahanId == bahanId } }

    // ---- resep ----
    fun resepBaru() {
        val r = Resep()
        update { it.copy(resep = it.resep + r, aktif = r.id) }
    }

    fun salinResep(id: String) {
        val src = state.resep.firstOrNull { it.id == id } ?: return
        val copy = src.copy(
            id = newId(),
            nama = src.nama + " (salinan)",
            items = src.items.map { it.copy(id = newId()) },
            lain = src.lain.map { it.copy(id = newId()) },
        )
        update { it.copy(resep = it.resep + copy, aktif = copy.id) }
    }

    fun hapusResep(id: String) = update { s ->
        val sisa = s.resep.filter { it.id != id }
        s.copy(
            resep = sisa,
            aktif = if (s.aktif == id) sisa.firstOrNull()?.id ?: "" else s.aktif,
            banding = if (s.banding == id) "" else s.banding,
        )
    }

    fun ubahResep(id: String, f: (Resep) -> Resep) =
        update { s -> s.copy(resep = s.resep.map { if (it.id == id) f(it) else it }) }

    fun pilih(id: String) = update { it.copy(aktif = id) }

    fun pilihBanding(id: String) = update { it.copy(banding = id) }

    // ---- data contoh ----
    fun tutupContoh() = update { it.copy(sample = false) }

    fun kosongkan() = update { AppState() }
}
