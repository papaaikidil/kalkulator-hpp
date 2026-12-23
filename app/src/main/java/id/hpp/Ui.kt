package id.hpp

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp

enum class Tab(val label: String, val icon: ImageVector) {
    Hitung("Hitung", Icons.Outlined.Calculate),
    Bandingkan("Bandingkan", Icons.Outlined.BarChart),
}

@Composable
fun HppApp(vm: HppViewModel) {
    HppTheme {
        var tab by rememberSaveable { mutableStateOf(Tab.Hitung) }
        // Layar selebar 600dp ke atas (tablet) memakai menu samping dan dua kolom.
        val wide = LocalConfiguration.current.screenWidthDp >= 600
        val focus = LocalFocusManager.current
        // Saat keyboard terbuka, bar menu bawah disembunyikan. Dengan begitu Scaffold memakai
        // tinggi keyboard sebagai batas bawah isi, dan kolom yang sedang diisi tergulir ke atas keyboard.
        val keyboardTerbuka = WindowInsets.ime.getBottom(LocalDensity.current) > 0

        vm.pesan?.let { p ->
            AlertDialog(
                onDismissRequest = { vm.tutupPesan() },
                text = { Text(p) },
                confirmButton = { TextButton(onClick = { vm.tutupPesan() }) { Text("Mengerti") } },
            )
        }

        Scaffold(
            // Ketuk area kosong di mana saja: kursor hilang dan keyboard menutup.
            // Ketukan pada kolom, tombol, atau chip sudah diproses komponen itu lebih dulu.
            modifier = Modifier.pointerInput(Unit) {
                detectTapGestures(onTap = { focus.clearFocus() })
            },
            containerColor = MaterialTheme.colorScheme.background,
            // Isi layar menyusut setinggi keyboard, supaya kolom yang diisi selalu ada di atas keyboard.
            contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.ime),
            bottomBar = {
                if (!wide && !keyboardTerbuka) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                        Tab.values().forEach { t ->
                            NavigationBarItem(
                                selected = tab == t,
                                onClick = { tab = t },
                                icon = { Icon(t.icon, contentDescription = null) },
                                label = { Text(t.label) },
                            )
                        }
                    }
                }
            },
        ) { pad ->
            Row(Modifier.fillMaxSize().padding(pad)) {
                if (wide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                    ) {
                        Tab.values().forEach { t ->
                            NavigationRailItem(
                                selected = tab == t,
                                onClick = { tab = t },
                                icon = { Icon(t.icon, contentDescription = null) },
                                label = { Text(t.label) },
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    AnimatedContent(
                        targetState = tab,
                        modifier = Modifier.widthIn(max = 1100.dp),
                        transitionSpec = {
                            (fadeIn(tween(320)) + slideInVertically(tween(320)) { it / 20 }) togetherWith fadeOut(tween(140))
                        },
                        label = "layar",
                    ) { t ->
                        when (t) {
                            Tab.Hitung -> HitungScreen(vm, wide)
                            Tab.Bandingkan -> BandingkanScreen(vm) { tab = Tab.Hitung }
                        }
                    }
                }
            }
        }
    }
}
