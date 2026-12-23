package id.hpp

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val FieldShape = RoundedCornerShape(12.dp)
val CardShape = RoundedCornerShape(16.dp)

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
fun Judul(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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

/** Menulis titik ribuan saat mengetik rupiah, tanpa mengganggu kursor. */
private object TitikRibuan : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val asli = text.text
        val n = asli.substringBefore(',').length
        fun titikSetelah(i: Int) = i in 1 until n && (n - i) % 3 == 0
        val hasil = buildString {
            asli.forEachIndexed { i, c ->
                if (titikSetelah(i)) append('.')
                append(c)
            }
        }
        val peta = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = offset + (1 until offset).count { titikSetelah(it) }
            override fun transformedToOriginal(offset: Int): Int =
                (asli.length downTo 0).first { originalToTransformed(it) <= offset }
        }
        return TransformedText(AnnotatedString(hasil), peta)
    }
}

@Composable
private fun KolomAngka(
    label: String,
    value: Double,
    onValue: (Double) -> Unit,
    modifier: Modifier,
    suffix: String?,
    uang: Boolean,
) {
    val baca = if (uang) ::bacaUang else ::bacaJumlah
    val saring = if (uang) ::saringUang else ::saringJumlah
    var isi by remember { mutableStateOf(TextFieldValue(teksAngka(value))) }
    // Nilai berubah dari luar (pindah hitungan, buka cadangan): tulis ulang isi kolom.
    if (baca(isi.text) != value) isi = TextFieldValue(teksAngka(value))
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = isi,
        onValueChange = { t ->
            val teks = saring(t.text)
            val kursor = saring(t.text.take(t.selection.end)).length.coerceAtMost(teks.length)
            isi = if (teks == t.text) t else TextFieldValue(teks, TextRange(kursor))
            onValue(baca(teks))
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = { Text("0") },
        prefix = if (uang) ({ Text("Rp") }) else null,
        suffix = if (suffix.isNullOrBlank()) null else ({ Text(suffix) }),
        // Titik bisa berarti ribuan atau desimal, jadi tunjukkan bagaimana angkanya terbaca.
        supportingText = if (!uang && '.' in isi.text) ({ Text("Terbaca: ${fmtNum(value)}") }) else null,
        singleLine = true,
        shape = FieldShape,
        visualTransformation = if (uang) TitikRibuan else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        modifier = modifier.fillMaxWidth().gulirKeAtasKeyboard(),
    )
}

/** Kolom rupiah dengan titik ribuan otomatis. */
@Composable
fun UangInput(label: String, value: Double, onValue: (Double) -> Unit, modifier: Modifier = Modifier) =
    KolomAngka(label, value, onValue, modifier, null, uang = true)

/** Kolom jumlah atau persen; boleh desimal. */
@Composable
fun NumInput(label: String, value: Double, onValue: (Double) -> Unit, modifier: Modifier = Modifier, suffix: String? = null) =
    KolomAngka(label, value, onValue, modifier, suffix, uang = false)

/** Baris yang bisa digulir ke samping, untuk deretan chip. */
@Composable
fun BarisGeser(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun Catatan(text: String, salah: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (salah) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

