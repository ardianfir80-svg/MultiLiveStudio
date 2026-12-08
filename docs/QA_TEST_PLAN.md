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

## Pemeriksaan audio campuran
- [ ] Uji volume video 0%, 50%, dan 100% tanpa mengubah volume musik.
- [ ] Uji volume musik 0%, 50%, dan 100% tanpa mengubah volume video.
- [ ] Uji video tanpa track audio; musik tetap harus terdengar.
- [ ] Uji file dengan sample rate atau jumlah kanal berbeda dan pastikan aplikasi menolak dengan pesan jelas.
- [ ] Uji sinkronisasi, clipping, looping, dan kestabilan siaran minimal 60 menit.
- [ ] Uji beberapa codec dan perangkat Android fisik.
