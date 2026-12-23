package id.hpp

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Membuka layar sungguhan, mengetik, dan memotretnya ke build/foto. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xhdpi")
class LayarTest {
    @get:Rule val rule = createComposeRule()

    private fun buka(): HppViewModel {
        val vm = HppViewModel(ApplicationProvider.getApplicationContext<Application>())
        rule.setContent { HppApp(vm) }
        return vm
    }

    private fun foto(nama: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/foto/$nama.png")
    }

    @Test fun hp() {
        val vm = buka()
        foto("hp-1-atas")
        val daftar = rule.onAllNodes(hasScrollToNodeAction()).onFirst()
        daftar.performScrollToNode(hasText("Biaya tetap per bulan (opsional)"))
        foto("hp-2-tengah")
        daftar.performScrollToNode(hasText("Salin untuk dibandingkan"))
        foto("hp-3-hasil")
        rule.onNodeWithText("Bandingkan").performClick()
        rule.mainClock.advanceTimeBy(1000)
        foto("hp-4-banding")
        assertEquals(2, vm.state.hitungan.size)
    }

    @Test fun ketikRupiahDenganTitik() {
        val vm = buka()
        rule.runOnIdle { vm.kosongkan(); vm.baru(); vm.ubah(vm.state.aktif) { it.copy(biaya = listOf(Biaya("b", "Bahan"))) } }
        val daftar = rule.onAllNodes(hasScrollToNodeAction()).onFirst()
        daftar.performScrollToNode(hasText("Biaya sekali produksi") and hasSetTextAction())
        val kolom = rule.onNode(hasText("Biaya sekali produksi") and hasSetTextAction())
        "1.500.000".forEach { c -> kolom.performTextInput(c.toString()) }
        rule.runOnIdle { assertEquals(1500000.0, vm.state.hitungan[0].biaya[0].total, 0.0) }
        foto("hp-5-ketik")
    }

    /** HP sempit, isi seperti pemakaian sungguhan: 2,9 kg dengan biaya Rp1.058.000. */
    @Test @Config(qualifiers = "w360dp-h760dp-xhdpi")
    fun hargaJualDiketik() {
        val vm = buka()
        rule.runOnIdle {
            vm.kosongkan(); vm.baru()
            vm.ubah(vm.state.aktif) { it.copy(hasil = 2.9, satuan = "kg", biaya = listOf(Biaya("b", "Bahan", total = 1058000.0))) }
        }
        val daftar = rule.onAllNodes(hasScrollToNodeAction()).onFirst()
        daftar.performScrollToNode(hasText("Harga jual per kg"))
        rule.onNode(hasText("Harga jual per kg") and hasSetTextAction()).performTextInput("500.000")
        rule.runOnIdle { assertEquals(500000.0, vm.state.hitungan[0].harga, 0.0) }
        foto("hp-6-harga")
    }

    @Test @Config(qualifiers = "w1000dp-h700dp-xhdpi")
    fun tablet() {
        buka()
        foto("tablet-1")
    }

    @Test @Config(qualifiers = "w400dp-h860dp-night-xhdpi")
    fun gelap() {
        buka()
        rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Salin untuk dibandingkan"))
        foto("gelap")
    }
}
