# Miftah Equalizer Pro 2.2

Aplikasi Android native berbasis Java untuk pengaturan equalizer dan efek audio bawaan Android.

## Build APK melalui GitHub Actions
1. Upload seluruh isi repository ke branch `main` (pertahankan folder `.github/workflows`).
2. Buka tab **Actions**.
3. Pilih **Build Miftah Equalizer Pro APK**.
4. Tunggu sampai job `build` bertanda centang hijau.
5. Buka halaman run tersebut, lalu pada bagian **Artifacts** unduh `Miftah-Equalizer-Pro-APK`.
6. Ekstrak ZIP artifact untuk memperoleh `app-debug.apk` dan file checksum `.sha256`.

## Perubahan 2.2
- UI equalizer 10-band menggunakan slider vertikal dan panel horizontal yang dapat digeser.
- Preset suara, Bass Boost, Virtualizer, dan visualizer tetap tersedia.
- Nilai 10 band dipetakan dengan interpolasi ke jumlah band hardware yang benar-benar disediakan HP (misalnya 5 band).
- Audio service berjalan setelah pengguna menekan START; tombol STOP tersedia di aplikasi dan notifikasi.
- Visualizer hanya berjalan saat layar aplikasi terlihat dan dilepas ketika aplikasi diminimize.
- Meminta izin notifikasi Android 13+ agar kontrol STOP di notifikasi dapat ditampilkan.

## Baterai dan latar belakang
Service tidak menjalankan animasi visualizer di latar belakang. Efek DSP hanya diaktifkan sesuai pengaturan; efek yang bernilai nol dilepas. Walaupun begitu, konsumsi daya dan suhu tetap bergantung pada perangkat, sistem Android, volume, dan implementasi audio vendor.

## Kompatibilitas audio (penting)
Aplikasi memakai `android.media.audiofx` dan audio session 0 untuk mencoba menerapkan efek ke output audio. Dukungan pemrosesan global berbeda antar merek/versi Android. Beberapa perangkat membatasi atau mengabaikan efek global; aplikasi tidak dapat menjamin equalizer memengaruhi semua aplikasi pemutar musik. Uji dengan pemutar musik dan perangkat Anda.

## Privasi dan keamanan
- Tidak meminta izin INTERNET dan tidak menyertakan iklan, analitik, login, atau SDK runtime pihak ketiga.
- Backup Android dinonaktifkan.
- Izin RECORD_AUDIO digunakan untuk visualizer saat layar aplikasi dibuka; izin dapat ditolak tanpa sengaja mematikan service equalizer.
- Workflow menghasilkan checksum SHA-256 untuk membantu memeriksa integritas file hasil unduhan. Checksum bukan sertifikasi bebas malware.
- APK debug bukan rilis Play Store dan Android mungkin menampilkan peringatan instalasi dari sumber luar. Jangan mematikan Play Protect untuk memasangnya.

## Ikon aplikasi
Ikon foto pribadi belum diganti pada paket ini. Tambahkan file foto yang disetujui pemilik sebagai aset launcher sebelum build final.


## Ikon aplikasi
Ikon launcher menggunakan foto yang diberikan pemilik aplikasi. Resource tersedia untuk density mdpi sampai xxxhdpi serta adaptive icon Android 8.0+.
