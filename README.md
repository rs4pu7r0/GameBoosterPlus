# Game Booster + (Kotlin, Jetpack Compose)

## Cara jadi APK
**Android Studio:** File > Open > pilih folder ini > tunggu Gradle Sync > Run, atau Build > Build APK(s).
APK ada di `app/build/outputs/apk/debug/app-debug.apk`.

**Tanpa laptop:** upload isi folder ini ke repo GitHub (termasuk folder `.github`) > tab Actions > Build APK >
setelah selesai, unduh `GameBoosterPlus-debug` di bagian Artifacts.

## Status fitur
| Fitur | Status |
|---|---|
| GFX Tool | Per game: kunci refresh rate (berjalan otomatis), skala resolusi via perintah ADB, profil FPS/grafis tersimpan |
| My games | Buka game dari aplikasi ini, Game Booster aktif sampai tekan Stop |
| RAM Booster | Info RAM asli + bersihkan proses latar belakang (sangat terbatas di Android 14+) |
| Game HUD | Overlay jam, RAM, baterai, suhu, waktu main. Posisi, ukuran, warna bisa diatur |
| Auto clear & boost | Bersihkan saat game dibuka / tiap 5-15 menit, crosshair otomatis, Jangan Ganggu |
| Aim assist / crosshair | Overlay asli (izinkan "Tampil di atas aplikasi lain") |
| Game category settings | Membaca aplikasi di HP, toggle + cari. Berlaku di dalam app ini saja |
| Key remapping | Profil + pilihan tombol tersimpan. Belum diterapkan ke game (butuh akses sistem/root) |
| Gamepad Touch Mapping | Profil + posisi tombol tersimpan. Belum mengirim sentuhan (butuh Shizuku/ADB) |
| CPU and GPU Settings | Pengaturan per game tersimpan. Belum mengubah hardware (butuh akses sistem/root) |
| Game Intro Fast-Forward | Preferensi tersimpan saja (butuh akses sistem) |

## Beda dari gambar
- Ikon digambar ulang, latar preview reticle memakai gradasi (bukan artwork game asli).
- Font mengikuti font sistem HP.
- Layar yang tidak ada di gambar (daftar profil, touch mapping, fast-forward, daftar game) didesain dengan gaya yang sama.
- Kode sudah dicek sintaksnya, tetapi belum di-compile dengan Android SDK atau diuji di HP.
