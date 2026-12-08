# TIKTOK LIVE STUDIO

Aplikasi Android untuk menyiapkan media lokal dan mengelola siaran LIVE ke **TikTok saja** melalui RTMP/RTMPS manual.

## Status rilis

- Android application ID: `com.multilivestudio.app`
- Minimum Android: 6.0 (API 23)
- Target Android: 16 (API 36)
- Versi build mengikuti nomor GitHub Actions.
- Build otomatis menghasilkan APK rilis dan Android App Bundle (AAB) jika signing secrets tersedia.
- Tanpa signing secrets, workflow hanya menghasilkan APK debug untuk pengujian melalui artifact GitHub Actions; APK debug tidak diterbitkan sebagai rilis publik.

## Fitur yang tersedia pada build saat ini

- Pratinjau gambar dan video dari media perangkat.
- Pemutaran video berulang, kontrol putar/jeda, serta volume video lokal terpisah (0–100% dan mute).
- Pemilihan musik dari penyimpanan dan pemutaran musik latar melalui foreground service.
- Kontrol volume musik lokal terpisah (0–100% dan mute).
- Notifikasi Android untuk jeda, lanjutkan, dan hentikan musik.
- Pratinjau kamera lokal dengan pilihan kamera depan/belakang.
- Tujuan siaran dibatasi hanya ke satu konfigurasi TikTok RTMP/RTMPS.
- Mode siaran kamera/mikrofon dan mode siaran layar Android.
- Foreground service untuk mempertahankan siaran ketika aplikasi diminimalkan, dengan kontrol berhenti dari notifikasi.
- Penyimpanan Server URL dan Stream Key TikTok secara terenkripsi menggunakan AES-GCM dan Android Keystore.
- Opsi kunci aplikasi memakai kredensial layar perangkat.

## Batasan penting

Aplikasi ini hanya menargetkan TikTok. Siaran menggunakan Server URL dan Stream Key yang dimasukkan sendiri oleh pengguna dari TikTok LIVE Center jika akun memenuhi syarat. Aplikasi tidak meminta password TikTok, tidak melakukan OAuth, dan belum memakai API resmi TikTok. Membuka TikTok LIVE Center di browser bukan berarti akun telah terhubung ke aplikasi.

Pemilihan video dan musik saat ini mendukung pratinjau/pemutaran lokal. **Audio video dan musik latar belum dicampur ke encoder RTMP**, sehingga jangan menganggap musik lokal otomatis terdengar oleh penonton LIVE. Jalur siaran kamera dan layar juga harus diuji pada perangkat nyata dan penerima LIVE TikTok sebelum digunakan secara publik.

Mesin siaran RTMP/RTMPS belum boleh dianggap siap untuk siaran komersial sebelum pengujian perangkat nyata, kestabilan jaringan, pengujian beban, dan pemeriksaan kebijakan TikTok selesai. Ketersediaan Server URL/Stream Key ditentukan oleh TikTok dan dapat berbeda menurut akun/fitur.

## Membuat build

Workflow GitHub Actions berjalan otomatis setiap ada push ke branch `main`, atau dapat dijalankan manual dari tab Actions.

Untuk membuat APK rilis bertanda tangan dan AAB, atur GitHub Actions repository secrets berikut:

- `ANDROID_KEYSTORE_BASE64`: isi file keystore dalam format Base64.
- `ANDROID_KEYSTORE_PASSWORD`: password keystore.
- `ANDROID_KEY_ALIAS`: alias key.
- `ANDROID_KEY_PASSWORD`: password key.

Simpan keystore dan password dengan aman. Jangan commit file keystore atau password ke repository. Kehilangan keystore rilis dapat menghambat pembaruan aplikasi yang sudah dipublikasikan.

Tanpa keempat secrets tersebut, workflow hanya membuat APK debug untuk uji coba internal dan tidak menerbitkannya ke GitHub Releases. APK debug bukan versi produksi dan tidak boleh dipakai sebagai jalur pembaruan bagi instalasi release.

## Unduh

APK release bertanda tangan akan tersedia pada halaman [GitHub Releases](https://github.com/ardianfir80-svg/MultiLiveStudio/releases) setelah signing key disiapkan dan build release berhasil. APK debug untuk pengujian tersedia sebagai artifact pada workflow build yang berhasil dan memiliki masa simpan terbatas. AAB Google Play juga tersedia sebagai artifact setelah signing key disiapkan.

## Pengujian dan rilis

- [Rencana pengujian perangkat](docs/QA_TEST_PLAN.md)
- [Checklist kesiapan rilis](docs/RELEASE_READINESS.md)
- [Worksheet Data safety Play Store](docs/PLAY_STORE_DATA_SAFETY_WORKSHEET.md)

## Kebijakan dan ketentuan

- [Kebijakan Privasi (Bahasa Indonesia)](privacy-id.html)
- [Privacy Policy (English)](privacy.html)
- [Ketentuan Penggunaan (Bahasa Indonesia)](terms-id.html)
- [Terms of Service (English)](terms.html)
- [Third-party notices](THIRD_PARTY_NOTICES.md)

Dokumen kebijakan harus diperbarui jika fitur baru seperti iklan, analitik, akun cloud, integrasi platform, atau streaming diaktifkan.
