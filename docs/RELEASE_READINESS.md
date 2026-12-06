# MULTI LIVE STUDIO — Release Readiness Checklist

## Implementasi lokal (tanpa integrasi API platform)
- [x] Pemilihan media lokal dan galeri thumbnail gambar/video.
- [x] Library video cepat di layar utama.
- [x] Pratinjau kamera lokal dan pemilihan kamera depan/belakang.
- [x] Pemutaran musik melalui foreground service.
- [x] Kontrol volume video dan musik terpisah, termasuk mute dan penyimpanan preferensi.
- [x] Kontrol pemutaran dari notifikasi.
- [x] Enkripsi kredensial RTMP lokal dengan Android Keystore.
- [x] Opsi kunci aplikasi melalui kredensial perangkat.
- [x] Backup aplikasi dinonaktifkan; HTTP cleartext diblokir dan peringatan diberikan untuk RTMP non-TLS.
- [x] Permintaan izin notifikasi Android 13+ saat pengguna memulai musik.
- [x] Siaran RTMP/RTMPS manual ke beberapa tujuan dengan kamera dan mikrofon.
- [x] Foreground service kamera/mikrofon untuk mempertahankan siaran RTMP ketika aplikasi diminimalkan.
- [x] Kontrol penghentian siaran dari notifikasi foreground service.
- [ ] Uji fisik di beberapa perangkat Android dan versi OS.
- [ ] Verifikasi permintaan izin media Android 13 untuk gambar/video/audio dan akses media parsial Android 14+.
- [ ] Verifikasi kontrol volume video/musik, mute, pemisahan level, dan persistensi preferensi.
- [ ] Uji siaran RTMP/RTMPS ke satu tujuan dan beberapa tujuan nyata, termasuk kegagalan salah satu tujuan.
- [ ] Uji izin media penuh/parsial Android 14+.
- [ ] Uji pemutaran musik saat layar mati, aplikasi diminimalkan, dan setelah notifikasi ditolak.
- [ ] Uji rotasi, perubahan konfigurasi, memori rendah, serta pemulihan setelah proses aplikasi dihentikan.
- [ ] Uji penghentian siaran dari notifikasi saat aplikasi diminimalkan dan ketika salah satu server terputus.
- [ ] Pemeriksaan aksesibilitas, ukuran teks, dan layout berbagai ukuran layar.
- [ ] Audit keamanan independen sebelum menyebut aplikasi siap untuk penggunaan luas.

## Sengaja ditunda (permintaan pemilik)
- Integrasi API/OAuth YouTube, TikTok, Facebook.
- Login akun terintegrasi, sinkronisasi status siaran, dan kontrol platform melalui API.

## Persiapan Google Play yang masih memerlukan tindakan pemilik akun
- [ ] Pemilik memiliki akun Google Play Console terverifikasi.
- [ ] Buat aplikasi dan unggah AAB bertanda tangan.
- [ ] Lengkapi email dukungan dan detail kontak.
- [ ] Tambahkan ikon aplikasi Play Store 512 × 512 px, feature graphic 1024 × 500 px, dan screenshot perangkat asli.
- [ ] Lengkapi App content, Data safety, content rating, dan target audience berdasarkan worksheet awal di [PLAY_STORE_DATA_SAFETY_WORKSHEET.md](PLAY_STORE_DATA_SAFETY_WORKSHEET.md).
- [ ] Jalankan internal/closed testing sesuai persyaratan akun.
- [ ] Tinjau dan kirim rilis untuk pemeriksaan Google Play.

## Repository
- Repository: https://github.com/ardianfir80-svg/MultiLiveStudio
- Privacy policy (Indonesia): https://ardianfir80-svg.github.io/MultiLiveStudio/privacy-id.html
- Privacy policy (English): https://ardianfir80-svg.github.io/MultiLiveStudio/privacy.html
- Terms (Indonesia): https://ardianfir80-svg.github.io/MultiLiveStudio/terms-id.html
- Terms (English): https://ardianfir80-svg.github.io/MultiLiveStudio/terms.html

Catatan: repositori GitHub masih perlu diubah menjadi private secara manual oleh pemilik melalui Settings → General → Danger Zone → Change repository visibility. Jangan menaruh keystore atau password di dalam repository.
