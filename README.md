# Waktu Salat

Widget Android 11+ untuk Mini 2×2, Ringkas 4×1, Jadwal 4×1, Sedang 4×2 dan Lengkap 4×3. Waktu salat dihitung lokal. Pencarian nama desa menggunakan geocoder Android. Akses semua file opsional hanya untuk wallpaper.

## Build lokal

Gunakan macOS dengan Android Studio JBR, Android SDK platform android-37.0 dan build-tools 36.0.0, Python 3, Node 22.12+, C++17 dan Sharp 0.35.5.

```sh
npm install --no-save --package-lock=false sharp@0.35.5
bash assets.sh
bash build.sh
python3 verify_widgets.py
```

Hasil build ada di out/Waktu.apk. Build pertama di lingkungan baru menghasilkan kunci uji lokal. Untuk memperbarui instalasi yang ada gunakan kunci yang sama. Jangan unggah folder .local atau data penandatanganan.

## Update

Buka aplikasi sekali untuk menjadwalkan pemeriksaan berkala. Check for Update mengambil rilis stabil terbaru dari GitHub Releases. Pemeriksaan otomatis memakai Wi-Fi atau data seluler sekitar setiap 12 jam, sesuai penjadwalan Android. Unduhan disimpan di ruang privat aplikasi. Izinkan notifikasi untuk membuka pemasang dari latar belakang. Instalasi tetap perlu persetujuan pengguna.

Untuk merilis, naikkan versionCode dan versionName, gunakan kunci sebelumnya, lalu buat GitHub Release publik dengan tag v diikuti versionName dan lampirkan Waktu-<versionName>.apk atau Waktu.apk. Contoh tag v1.9 dan Waktu-1.9.apk. Push kode saja tidak menerbitkan APK.
