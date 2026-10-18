package id.hpp

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val FieldShape = RoundedCornerShape(12.dp)
val CardShape = RoundedCornerShape(16.dp)
val Mono = FontFamily.Monospace

/**
 * Begitu kolom mendapat fokus, keyboard baru mulai terbuka dan daftar belum menyusut, jadi kolom
 * di bagian bawah layar dianggap masih terlihat. Tunggu keyboard selesai, lalu minta daftar
 * menggulir lagi supaya kolom itu berada di atas keyboard.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.gulirKeAtasKeyboard(): Modifier = composed {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    this
        .bringIntoViewRequester(requester)
        .onFocusChanged { state ->
            if (state.isFocused) {
                scope.launch {
                    delay(350)
                    requester.bringIntoView()
                }
            }
        }
}

@Composable
fun PageHead(title: String, sub: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = androidx.compose.ui.unit.TextUnit(0.8f, androidx.compose.ui.unit.TextUnitType.Sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
}

@Composable
fun TextInput(label: String, value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "") {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        placeholder = if (placeholder.isEmpty()) null else ({ Text(placeholder) }),
        singleLine = true,
        shape = FieldShape,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        modifier = modifier.fillMaxWidth().gulirKeAtasKeyboard(),
    )
}

/** Kolom angka. Teks disimpan lokal supaya mengetik "1." atau menghapus semua isi tidak mengganggu kursor. */
@Composable
fun NumInput(
    label: String,
    value: Double,
    onValue: (Double) -> Unit,
    modifier: Modifier = Modifier,
    key: Any = Unit,
    suffix: String? = null,
) {
    var text by remember(key) { mutableStateOf(if (value == 0.0) "" else fmtNum(value)) }
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = text,
        onValueChange = { t ->
            val clean = t.replace(',', '.')
            val parsed = clean.toDoubleOrNull()
            if (clean.isEmpty() || parsed != null) {
                text = t
                onValue(parsed ?: 0.0)
            }
        },
        label = { Text(label) },
        placeholder = { Text("0") },
        suffix = if (suffix.isNullOrEmpty()) null else ({ Text(suffix) }),
        singleLine = true,
        shape = FieldShape,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        textStyle = LocalTextStyle.current.copy(fontFamily = Mono),
        modifier = modifier.fillMaxWidth().gulirKeAtasKeyboard(),
    )
}

@Composable
fun BahanPicker(
    selectedId: String,
    bahan: List<Bahan>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val selected = bahan.firstOrNull { it.id == selectedId }
    Box(modifier) {
        OutlinedTextField(
            value = selected?.nama.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text("Bahan") },
            placeholder = { Text("Pilih bahan") },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            singleLine = true,
            shape = FieldShape,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.matchParentSize().clickable { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (bahan.isEmpty()) {
                DropdownMenuItem(text = { Text("Belum ada bahan, tambah di menu Bahan") }, onClick = { open = false })
            }
            bahan.forEach { b ->
                DropdownMenuItem(
                    text = { Text("${b.nama.ifBlank { "Tanpa nama" }} (${b.satuan})") },
                    onClick = {
                        onPick(b.id)
                        open = false
                    },
                )
            }
        }
    }
}

/** Baris chip pilihan resep; boleh digulir ke samping. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResepChips(
    resep: List<Resep>,
    aktifId: String,
    onPick: (String) -> Unit,
    onNew: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        resep.forEach { r ->
            FilterChip(
                selected = r.id == aktifId,
                onClick = { onPick(r.id) },
                label = { Text(r.nama.ifBlank { "Tanpa nama" }) },
            )
        }
        if (onNew != null) {
            FilterChip(selected = false, onClick = onNew, label = { Text("+ Resep baru") })
        }
    }
}

@Composable
fun KeyValueRow(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.padding(horizontal = 6.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = Mono,
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
fun SmallGap() = Spacer(Modifier.height(4.dp))

/** Setiap bahan dan biaya ditulis satu per satu dengan namanya, lalu total satu batch. */
@Composable
fun RincianBiaya(h: Hasil) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (h.baris.isEmpty()) {
            Text(
                "Belum ada biaya. Tambahkan bahan atau biaya lain di bawah.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        h.baris.forEachIndexed { i, b ->
            val judul = when (b.kelompok) {
                Kelompok.Bahan -> "Bahan"
                Kelompok.Lain -> "Biaya lain"
                Kelompok.Susut -> ""
            }
            val kelompokBaru = i == 0 || h.baris[i - 1].kelompok != b.kelompok
            if (kelompokBaru && judul.isNotEmpty()) {
                if (i > 0) Spacer(Modifier.height(4.dp))
                Eyebrow(judul)
            }
            KeyValueRow(if (b.detail.isEmpty()) b.nama else "${b.nama} (${b.detail})", rp(b.biaya))
        }
        Spacer(Modifier.height(2.dp))
        KeyValueRow("Total satu batch", rp(h.total), strong = true)
    }
}
