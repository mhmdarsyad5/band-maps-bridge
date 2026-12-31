# Band Maps Bridge (Huawei Band 11 / 11 Pro)

Aplikasi Android ringan (Native Kotlin) untuk meneruskan navigasi *turn-by-turn* dari **Google Maps** ke **Huawei Band 11 / Band 11 Pro** melalui Huawei Health.

## Cara Build `.apk` Otomatis via GitHub Actions (Gratis)
1. Buat repository baru di GitHub (bisa **Public** atau **Private**).
2. Upload/push seluruh isi folder proyek ini ke branch `main` atau `master`:
   ```bash
   git remote add origin https://github.com/<username>/<repo-anda>.git
   git push -u origin master
   ```
3. Buka tab **Actions** di halaman repository GitHub Anda, tunggu ~2–4 menit sampai workflow **Build Android APK** selesai (centang hijau).
4. Klik workflow tersebut, lalu download file **`BandMapsBridge-debug-apk`** di bagian **Artifacts**, ekstrak ZIP-nya, dan install `app-debug.apk` di HP Android Anda.

## Cara Pakai di HP + Huawei Band 11 / 11 Pro
1. Buka aplikasi **Band Maps** di HP, lalu berikan izin:
   * **Akses Notifikasi** (*Notification Access*) untuk `Band Maps Listener`.
   * **Izin Notifikasi HP** (Android 13+).
2. Buka aplikasi **Huawei Health** → **Perangkat** → pilih **Huawei Band 11 / 11 Pro** → **Notifikasi** → aktifkan **Band Maps**.
3. Tekan tombol **Tes Kirim ke Band 11** di aplikasi Band Maps untuk memastikan notifikasi langsung muncul & bergetar di jam.
4. *(Sangat disarankan)* Di pengaturan baterai HP Android Anda, set baterai aplikasi **Band Maps** dan **Huawei Health** ke **Tidak Dibatasi / Unrestricted** agar tidak dimatikan sistem saat layar HP mati.
