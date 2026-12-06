# Draft Google Play Store Listing — Bahasa Indonesia

> Draft ini sengaja menjelaskan kemampuan build saat ini dengan jujur. Jangan mengaktifkan publikasi sampai seluruh pengujian perangkat dan deklarasi Play Console selesai.

## Nama aplikasi
MULTI LIVE STUDIO

## Deskripsi singkat
Kelola media, pratinjau kamera, musik latar, dan siaran RTMP manual.

## Deskripsi lengkap
MULTI LIVE STUDIO membantu Anda menyiapkan media dari perangkat Android dalam satu tempat.

FITUR YANG TERSEDIA
- Galeri gambar dan video dengan tampilan thumbnail.
- Library video cepat untuk berpindah klip tanpa membuka ulang daftar media.
- Pemutar video dengan kontrol putar dan jeda.
- Pratinjau kamera depan dan belakang.
- Pemutaran musik latar yang dapat berlanjut saat aplikasi berada di latar belakang.
- Kontrol musik melalui notifikasi Android (memerlukan izin notifikasi).
- Pengaturan perangkat dan opsi kunci aplikasi menggunakan keamanan layar perangkat.
- Penyimpanan lokal alamat RTMP dan Stream Key dengan enkripsi Android Keystore.
- Siaran manual RTMP/RTMPS ke beberapa tujuan yang dipilih pengguna secara bersamaan.
- Siaran dapat tetap berjalan saat aplikasi diminimalkan melalui foreground service dan notifikasi kontrol.

INFORMASI PENTING
Build saat ini mendukung siaran RTMP/RTMPS manual ke beberapa tujuan yang dimasukkan pengguna. Pengguna harus memasukkan URL server dan Stream Key sendiri. Build ini belum memiliki integrasi akun atau API resmi YouTube, TikTok, dan Facebook. Siaran latar belakang menggunakan notifikasi layanan; izin notifikasi membantu menampilkan kontrol berhenti.

Privasi media: akses galeri dan kamera hanya digunakan setelah izin Android diberikan. Media pilihan diproses untuk pratinjau atau pemutaran lokal.

## Kategori yang disarankan
Video Players & Editors

## Catatan sebelum listing dipublikasikan
- Tambahkan email dukungan yang benar dan dapat dihubungi.
- Ikon aplikasi 512 × 512 px dan feature graphic 1024 × 500 px dibuat dari SVG di `store-assets/source/` dan dirender oleh workflow CI sebagai artifact `MultiLiveStudio-PLAY-STORE-ASSETS-vN`.
- Ambil screenshot asli dari aplikasi yang sudah diuji di perangkat.
- Lengkapi Data safety berdasarkan SDK dan perilaku APK final.
- Lengkapi content rating dan target audiens.
- Pastikan URL kebijakan privasi dapat diakses publik.
- Jelaskan fitur siaran yang tersedia sebagai siaran manual RTMP/RTMPS; jangan mengklaim integrasi akun/API resmi YouTube, TikTok, atau Facebook.
