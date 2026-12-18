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

## Sinkronisasi
Buat repositori **privat** kosong untuk data, buat token fine-grained (hanya repositori itu, izin Contents: Read and write), lalu isi di Pengaturan tiap perangkat dengan kata sandi enkripsi yang sama.
Daftar kegiatan/agenda/metadata dokumen ada di `hub.enc`; isi tiap dokumen terenkripsi terpisah di `att/<id>.enc`. Dokumen diunggah dan diunduh otomatis; dokumen yang dihapus ikut terhapus di perangkat lain. Batas ukuran per dokumen mengikuti Pengaturan (default 10 MB). Riwayat git repo data tetap menyimpan versi terenkripsi dokumen yang sudah dihapus.

## Keterbatasan
Sinkron dokumen memakai kuota data (sinkron pertama paling besar). Jika dua perangkat mengedit data yang sama sebelum sempat sinkron, versi yang lebih lama disimpan sebagai salinan "(salinan konflik ...)". Widget layar utama belum ada. APK debug ditandatangani kunci debug; untuk rilis dibutuhkan keystore sendiri (jangan di-commit).
