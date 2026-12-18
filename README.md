# Novia Sari Professional Hub
Aplikasi pribadi (PWA + Android via Capacitor). Data tersimpan lokal (IndexedDB) dan dapat disinkronkan lewat repositori GitHub privat, terenkripsi di perangkat (termasuk dokumen).

## Membangun APK (debug)
1. Unggah seluruh isi folder ini ke repositori GitHub (termasuk folder tersembunyi `.github`).
2. Tab **Actions** -> **Build Android APK** akan berjalan otomatis (atau **Run workflow**).
3. Setelah centang hijau, unduh **Artifacts -> novia-sari-hub-debug-apk**, ekstrak, pasang `app-debug.apk`.

## Perintah lokal (opsional)
`bash build-android.sh` (butuh Node 20, JDK 17, Android SDK).

## Situs web (opsional)
Settings -> Pages -> Source: GitHub Actions, lalu Actions -> *Deploy website* -> Run workflow. Repositori kode harus publik (tidak berisi data pribadi).

## Widget layar utama (Android)
Tekan lama layar utama HP -> Widget -> **Agenda Novia Sari**. Menampilkan agenda 7 hari ke depan (maks. 4 baris); ketuk untuk membuka aplikasi. Sesi konseling hanya tampil sebagai "Sesi privat" tanpa nama. Widget diperbarui setiap data berubah (saat aplikasi dibuka) dan tiap sekitar 30 menit.
Kode native ada di `native/widget/` dan disuntik otomatis oleh `build-android.sh`. Jika build dengan widget gagal, build diulang tanpa widget supaya APK tetap jadi; status ada di berkas `widget-status.txt` dalam artifact (Actions).

## Widget kalender (Android)
Tekan lama layar utama -> Widget -> **Kalender Novia Sari** (disarankan ukuran 4x3). Kiri: kalender bulan (Senin-Minggu, Minggu merah, hari ini kotak gelap, titik = ada agenda). Kanan: agenda tanggal terpilih lengkap dengan baris pengingat sesuai pilihan saat input agenda (mis. "08:30 · 30 mnt sebelum"). Ketuk tanggal untuk memilih, panah untuk pindah bulan (1 bulan ke belakang, 5 ke depan), ketuk nama bulan untuk kembali ke hari ini, ketuk panel kanan untuk membuka aplikasi. Tampilan kembali ke hari ini setiap ganti hari. Sesi konseling tetap tampil sebagai "Sesi privat".
Notifikasi pengingat tetap dijadwalkan aplikasi (LocalNotifications) dari pilihan Pengingat di form agenda; widget hanya menampilkannya. Data widget diperbarui setiap aplikasi dibuka atau data berubah, jadi buka aplikasi sesekali supaya jendela data (bulan lalu s.d. 6 bulan ke depan) tetap segar.

## Sinkronisasi
Buat repositori **privat** kosong untuk data, buat token fine-grained (hanya repositori itu, izin Contents: Read and write), lalu isi di Pengaturan tiap perangkat dengan kata sandi enkripsi yang sama.
Daftar kegiatan/agenda/metadata dokumen ada di `hub.enc`; isi tiap dokumen terenkripsi terpisah di `att/<id>.enc`. Dokumen diunggah dan diunduh otomatis; dokumen yang dihapus ikut terhapus di perangkat lain. Batas ukuran per dokumen mengikuti Pengaturan (default 10 MB). Riwayat git repo data tetap menyimpan versi terenkripsi dokumen yang sudah dihapus.

## Keterbatasan
Sinkron dokumen memakai kuota data (sinkron pertama paling besar). Jika dua perangkat mengedit data yang sama sebelum sempat sinkron, versi yang lebih lama disimpan sebagai salinan "(salinan konflik ...)". APK debug ditandatangani kunci debug; untuk rilis dibutuhkan keystore sendiri (jangan di-commit).
