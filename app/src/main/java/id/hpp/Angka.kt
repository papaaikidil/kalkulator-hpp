package id.hpp

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/*
 * Aturan angka Indonesia: titik = ribuan, koma = desimal.
 */

private const val MAKS_DIGIT = 13
private val Indonesia = Locale("id", "ID")

private fun format(desimal: Int): NumberFormat =
    NumberFormat.getNumberInstance(Indonesia).apply {
        isGroupingUsed = true
        minimumFractionDigits = 0
        maximumFractionDigits = desimal
    }

fun fmtNum(v: Double): String = format(3).format(v)

fun pct(v: Double): String = format(1).format(v) + "%"

/** Nilai di bawah Rp100 ditulis dengan desimal, supaya HPP per ml atau per gram tidak hilang. */
fun rp(v: Double): String {
    val teks = format(if (abs(v) < 100) 2 else 0).format(abs(v))
    return (if (v < 0 && teks != "0") "-" else "") + "Rp" + teks
}

/** Isi awal kolom ketik: tanpa titik ribuan, desimal memakai koma. */
fun teksAngka(v: Double): String =
    if (v == 0.0) "" else BigDecimal.valueOf(v).stripTrailingZeros().toPlainString().replace('.', ',')

private fun saring(t: String, bolehTitik: Boolean): String {
    val out = StringBuilder()
    var digit = 0
    var koma = false
    for (c in t) when {
        c in '0'..'9' -> if (digit < MAKS_DIGIT) { out.append(c); digit++ }
        c == ',' && !koma -> { out.append(c); koma = true }
        c == '.' && bolehTitik && !koma -> out.append(c)
    }
    return out.toString()
}

/** Kolom rupiah: titik diabaikan karena ditulis otomatis, jadi 1.500 selalu seribu lima ratus. */
fun saringUang(t: String): String = saring(t, bolehTitik = false)

fun bacaUang(t: String): Double = saringUang(t).replace(',', '.').toDoubleOrNull() ?: 0.0

fun saringJumlah(t: String): String = saring(t, bolehTitik = true)

private val Ribuan = Regex("[1-9]\\d{0,2}\\.\\d{3}")

/** Kolom jumlah: 1.500 = seribu lima ratus, sedangkan 2.5 dan 2,5 sama-sama dua setengah. */
fun bacaJumlah(t: String): Double {
    val s = saringJumlah(t)
    val titik = s.count { it == '.' }
    val bersih = when {
        ',' in s -> s.replace(".", "").replace(',', '.')
        titik > 1 || Ribuan.matches(s) -> s.replace(".", "")
        else -> s
    }
    return bersih.toDoubleOrNull() ?: 0.0
}
