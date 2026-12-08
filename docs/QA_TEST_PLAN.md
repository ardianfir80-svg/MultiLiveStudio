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
- [ ] Pastikan audio musik sampai ke LIVE.
- [ ] Pastikan loop video dan musik tetap stabil.
- [ ] Uji jaringan lambat, putus-sambung, dan Stream Key tidak valid.
- [ ] Hentikan siaran dari aplikasi dan notifikasi.

## Batasan yang harus diuji atau dikembangkan
- Audio asli video belum dicampur dengan musik.
- Kontrol volume UI belum mengubah gain audio stream.
- Equalizer dan playlist bergilir belum tersedia.
- Sinkronisasi audio-video dan orientasi portrait harus diverifikasi pada beberapa model HP.
- Perangkat fisik dan penerimaan LIVE TikTok wajib diuji sebelum rilis publik.
