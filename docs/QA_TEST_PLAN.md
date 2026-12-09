# Rencana Pengujian — TikTok Video Live Studio

## Pemeriksaan build
- [ ] Jalankan `gradle testDebugUnitTest assembleDebug`.
- [ ] Pastikan APK terpasang pada perangkat Android minimum API 23 dan perangkat Android terbaru.
- [ ] Periksa permission aplikasi: tidak meminta CAMERA atau RECORD_AUDIO.

## Pemutaran lokal
- [ ] Pilih video dari galeri.
- [ ] Pastikan video tampil dan dapat diputar berulang.
- [ ] Pilih file musik.
- [ ] Pastikan musik diputar dan kontrol notifikasi berfungsi.
- [ ] Uji file video dan audio dengan codec berbeda.

## Streaming TikTok
- [ ] Gunakan akun yang memang memiliki akses TikTok LIVE RTMP.
- [ ] Masukkan Server URL dan Stream Key dari TikTok LIVE Center.
- [ ] Uji RTMPS jika tersedia.
- [ ] Pastikan gambar video sampai ke LIVE.
- [ ] Pastikan suara asli video dan musik latar terdengar bersamaan di LIVE.
- [ ] Pastikan loop video dan musik tetap stabil.
- [ ] Uji jaringan lambat, putus-sambung, dan Stream Key tidak valid.
- [ ] Hentikan siaran dari aplikasi dan notifikasi.
- [ ] Minimalkan aplikasi saat LIVE dan pastikan siaran tetap berlangsung.
- [ ] Matikan layar perangkat selama LIVE dan pastikan video/audio tetap diterima.
- [ ] Uji setelah 15, 30, dan 60 menit dengan layar mati.
- [ ] Uji pada mode hemat baterai dan dokumentasikan pembatasan khusus tiap merek perangkat.
- [ ] Pastikan Wake Lock dilepas setelah LIVE dihentikan.

## Pemeriksaan audio campuran
- [ ] Uji volume video 0%, 50%, dan 100% tanpa mengubah volume musik.
- [ ] Uji volume musik 0%, 50%, dan 100% tanpa mengubah volume video.
- [ ] Uji video tanpa track audio; musik tetap harus terdengar.
- [ ] Uji file dengan sample rate berbeda dan kombinasi mono/stereo; pastikan normalisasi PCM menghasilkan audio yang stabil.
- [ ] Uji file dengan codec tidak didukung atau track audio rusak; pastikan aplikasi menampilkan kegagalan tanpa crash.
- [ ] Uji sinkronisasi, clipping, looping, dan kestabilan siaran minimal 60 menit.
- [ ] Uji beberapa codec dan perangkat Android fisik.
