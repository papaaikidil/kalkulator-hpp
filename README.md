# Kalkulator HPP

Aplikasi Android untuk menghitung harga pokok produksi (HPP) usaha apa pun.
Bekerja offline, tanpa izin apa pun.

- **Hitung**: isi biaya sekali produksi dan biaya tetap per bulan, lalu lihat HPP per satuan, harga jual, dan batas impas.
- **Bandingkan**: lihat beberapa hitungan berdampingan.

Rumus:

- HPP per satuan = biaya sekali produksi / jumlah jadi + biaya bulanan / produksi sebulan
- Harga jual = HPP x (1 + untung%) / (1 - potongan%)
- Batas impas = biaya satu kali produksi / harga jual bersih, dibulatkan ke atas

Penulisan angka: titik untuk ribuan, koma untuk desimal.

APK dirakit otomatis oleh GitHub (Actions, "Rakit APK") setiap ada perubahan di cabang main, lalu terbit di Releases.
Cabang `uji/...` hanya diuji, tidak terbit.
