# TikTok Video Live Studio

Aplikasi Android untuk menyiarkan **video dari galeri dan file musik** ke satu tujuan TikTok LIVE melalui RTMP/RTMPS manual. Aplikasi tidak menggunakan kamera atau mikrofon.

## Ruang lingkup aplikasi

- Hanya satu tujuan streaming: TikTok LIVE.
- Memilih satu video lokal dan satu file musik lokal.
- Video dan musik diputar berulang sebagai sumber streaming terpisah.
- Streaming dilakukan di foreground service Android dan dapat dihentikan melalui notifikasi.
- Pratinjau video lokal dan pemutaran musik lokal.
- Pengaturan Server URL dan Stream Key TikTok disimpan terenkripsi dengan Android Keystore.
- Aplikasi tidak meminta password akun TikTok dan tidak mengimplementasikan OAuth/API resmi TikTok.

## Batasan versi saat ini

- Sumber audio streaming adalah file musik yang dipilih. **Audio asli yang tertanam di video belum dicampur ke musik**.
- Kontrol volume yang tampil di layar utama mengatur pratinjau/pemutaran lokal; belum mengubah level audio encoder LIVE.
- Equalizer untuk audio encoder, playlist musik bergilir, sinkronisasi lintas file, dan kontrol volume stream terpisah belum diimplementasikan.
- Format media yang dapat diputar bergantung pada decoder Android di perangkat.
- Akun TikTok harus memiliki akses LIVE RTMP/Stream Key. Akses ini ditentukan oleh TikTok dan tidak dapat dibuka oleh aplikasi.
- RTMP biasa tidak mengenkripsi aliran data. Gunakan RTMPS jika TikTok menyediakan endpoint tersebut.
- Build yang berhasil tidak membuktikan streaming LIVE berjalan pada semua perangkat. Pengujian fisik dan pengujian penerimaan di TikTok LIVE tetap diperlukan.

## Build

Workflow GitHub Actions: tab **Actions** → **Android Pull Request Checks** untuk PR, atau **Build Multi Live Studio APK** untuk build manual pada branch yang diizinkan.

Untuk membuat APK release bertanda tangan dan AAB, atur repository secrets:
- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Tanpa signing secrets, workflow hanya menghasilkan APK debug untuk pengujian internal. APK debug bukan APK produksi.

## Repository dan perubahan

- [Repository](https://github.com/ardianfir80-svg/MultiLiveStudio)
- [Pull Request TikTok-only](https://github.com/ardianfir80-svg/MultiLiveStudio/pull/4)
- [Rencana pengujian perangkat](docs/QA_TEST_PLAN.md)
- [Checklist kesiapan rilis](docs/RELEASE_READINESS.md)
- [Kebijakan Privasi Indonesia](privacy-id.html)
- [Ketentuan Penggunaan Indonesia](terms-id.html)

## Lisensi

Komponen pihak ketiga tetap tunduk pada lisensi masing-masing. Lihat [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
