# TikTok Video Live Studio

Aplikasi Android untuk menyiarkan **video dari galeri dan file musik** ke satu tujuan TikTok LIVE melalui RTMP/RTMPS manual. Aplikasi tidak menggunakan kamera atau mikrofon.

## Fitur

- Satu tujuan streaming: TikTok LIVE.
- Memilih video lokal dan satu file musik lokal.
- Video dan musik diputar berulang; audio asli video dicampur dengan musik latar pada jalur PCM encoder.
- Penyesuaian sample rate serta konversi kanal mono/stereo ke format keluaran encoder.
- Volume suara video dan musik dapat diatur terpisah saat LIVE.
- Equalizer LIVE 5-band (60 Hz, 250 Hz, 1 kHz, 4 kHz, 10 kHz) dengan rentang -12 sampai +12 dB.
- Soft-knee limiter untuk membantu mengurangi clipping saat audio dicampur.
- Streaming berjalan melalui Android foreground service dan dapat dihentikan dari notifikasi.
- Pengaturan Server URL dan Stream Key disimpan terenkripsi menggunakan Android Keystore.
- Aplikasi tidak meminta password akun TikTok dan tidak menggunakan kamera, mikrofon, atau screen capture.

## Batasan yang belum selesai diverifikasi

- Kualitas campuran audio, sinkronisasi, equalizer, looping, dan stabilitas streaming masih harus diuji pada perangkat Android fisik.
- Dukungan codec dan format media bergantung pada decoder perangkat. File rusak atau codec yang tidak didukung dapat gagal diputar.
- Playlist musik bergilir/berurutan belum tersedia; versi ini menggunakan satu file musik yang dipilih.
- Akun TikTok harus sudah memiliki akses LIVE RTMP/Stream Key. Aplikasi tidak dapat memberikan akses tersebut.
- Aplikasi belum mengimplementasikan OAuth, Login Kit, atau API resmi TikTok.
- RTMP biasa tidak mengenkripsi lalu lintas streaming. Gunakan RTMPS jika TikTok menyediakan endpoint tersebut.
- Build berhasil tidak membuktikan LIVE diterima TikTok atau stabil di semua perangkat.

## Build

GitHub Actions workflow: **Build Multi Live Studio APK**. Build release bertanda tangan dan Android App Bundle dibuat jika repository secrets berikut tersedia:
- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Tanpa signing secrets, workflow hanya membuat APK debug untuk pengujian internal. APK debug bukan APK produksi.

## Dokumen

- [Repository](https://github.com/ardianfir80-svg/MultiLiveStudio)
- [Pull Request TikTok-only](https://github.com/ardianfir80-svg/MultiLiveStudio/pull/4)
- [Kebijakan Privasi Indonesia](privacy-id.html)
- [Privacy Policy](privacy-policy.html)
- [Ketentuan Penggunaan Indonesia](terms-id.html)
- [Terms of Service](terms.html)
- [Rencana Pengujian Perangkat](docs/QA_TEST_PLAN.md)
- [Checklist Kesiapan Rilis](docs/RELEASE_READINESS.md)

## Lisensi

Komponen pihak ketiga tetap tunduk pada lisensi masing-masing. Lihat [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
