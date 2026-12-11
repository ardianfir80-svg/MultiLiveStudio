# MULTI LIVE STUDIO

Aplikasi Android untuk menyiapkan media lokal dan mengelola persiapan workflow live streaming.

## Status rilis

- Android application ID: `com.multilivestudio.app`
- Minimum Android: 6.0 (API 23)
- Target Android: 16 (API 36)
- Versi build mengikuti nomor GitHub Actions.
- Build otomatis menghasilkan APK rilis dan Android App Bundle (AAB) jika signing secrets tersedia.
- Tanpa signing secrets, workflow hanya menghasilkan APK debug untuk pengujian melalui artifact GitHub Actions; APK debug tidak diterbitkan sebagai rilis publik.

## Fitur yang tersedia pada build saat ini

- Pratinjau gambar dan video dari media perangkat.
- Pemutaran video berulang, kontrol putar/jeda, serta volume video terpisah (0–100% dan mute).
- Volume musik latar terpisah (0–100% dan mute), tersimpan sebagai preferensi perangkat.
- Pemutaran musik melalui foreground service sehingga musik dapat berlanjut saat aplikasi berada di latar belakang.
- Notifikasi Android untuk jeda, lanjutkan, dan hentikan musik.
- Pratinjau kamera lokal dengan pilihan kamera depan/belakang.
- Siaran RTMP/RTMPS manual ke beberapa tujuan sekaligus, menggunakan kamera dan mikrofon perangkat.
- Sambung ulang RTMP otomatis per tujuan saat koneksi gagal/terputus, dengan jeda bertahap dan batas percobaan agar tidak membuat loop tanpa henti.
- Foreground service untuk mempertahankan siaran ketika aplikasi diminimalkan, dengan kontrol berhenti dari notifikasi.
- Pengaturan pilihan platform YouTube, TikTok, Facebook, dan Instagram.
- TikTok Login Kit 2.4.0 dengan callback PKCE dan pertukaran token melalui backend Cloudflare (memerlukan konfigurasi developer dan secrets).
- Form penyimpanan URL RTMP dan Stream Key secara terenkripsi menggunakan AES-GCM dan Android Keystore.
- Opsi kunci aplikasi memakai kredensial layar perangkat.
- Pengaturan privasi perangkat dan penghapusan kredensial RTMP.

## Batasan penting

Build saat ini mendukung siaran RTMP/RTMPS manual ke beberapa tujuan yang dipilih pengguna, menggunakan encoder bersama. Pengguna bertanggung jawab memasukkan server dan Stream Key yang benar. Siaran manual menggunakan foreground service agar tetap berjalan ketika aplikasi diminimalkan. Integrasi OAuth TikTok disiapkan pada branch `feature/tiktok-login-kit-mainline`; build `main` belum menggunakan perubahan ini sampai PR ditinjau dan digabung. Login Kit memerlukan konfigurasi TikTok Developer Portal, redirect HTTPS, Cloudflare Worker, D1 dan secrets. Koneksi akun hanya dinyatakan berhasil setelah backend mengonfirmasi penyimpanan token terenkripsi. Login TikTok tidak otomatis memberi izin membuat siaran LIVE. Instagram dapat digunakan melalui RTMP manual jika akun memiliki akses Live Producer/streaming key yang disediakan Instagram; ketersediaan fitur bergantung pada kelayakan akun dan kebijakan Instagram.

Sambung ulang otomatis hanya berlaku untuk tujuan RTMP/RTMPS yang sudah dikonfigurasi; fitur ini tidak membuat login akun platform atau mengambil Stream Key secara otomatis. Integrasi OAuth resmi tetap memerlukan persetujuan Developer Portal, callback terdaftar, dan backend tepercaya. Mesin siaran RTMP manual sudah ada, tetapi belum boleh dianggap teruji untuk siaran komersial sebelum pengujian perangkat nyata, kestabilan jaringan, pengujian beban, dan pemeriksaan kebijakan platform selesai. Kontrol volume video dan musik saat ini hanya memengaruhi pemutaran lokal; keduanya belum dicampur ke audio encoder RTMP.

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
