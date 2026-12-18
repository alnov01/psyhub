# Novia Sari Professional Hub
Aplikasi pribadi (PWA + Android via Capacitor). Data tersimpan lokal (IndexedDB) dan dapat disinkronkan lewat repositori GitHub privat, terenkripsi di perangkat.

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

## Keterbatasan
Dokumen tidak ikut sinkron (pakai cadangan). Jika dua perangkat mengedit data yang sama sebelum sempat sinkron, versi yang lebih lama disimpan sebagai salinan "(salinan konflik ...)". Widget layar utama belum ada. APK debug ditandatangani kunci debug; untuk rilis dibutuhkan keystore sendiri (jangan di-commit).
