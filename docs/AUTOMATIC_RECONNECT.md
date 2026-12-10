# Sambung ulang siaran otomatis

MultiLiveStudio mencoba menyambungkan kembali setiap tujuan RTMP/RTMPS secara terpisah ketika koneksi gagal atau terputus.

## Perilaku

- Percobaan ulang menggunakan jeda bertahap: 2, 4, 8, 16, 32, lalu 60 detik.
- Maksimal enam percobaan untuk setiap tujuan sampai koneksi berhasil.
- Ketika tujuan berhasil tersambung, penghitung percobaan tujuan itu direset.
- Tujuan lain tetap berjalan; kegagalan satu tujuan tidak sengaja menghentikan semua tujuan.
- Menghentikan siaran membatalkan seluruh tugas sambung ulang yang tertunda.
- URL RTMP dan Stream Key tidak dimasukkan ke notifikasi atau pesan kesalahan.

## Batasan

Fitur ini menyambungkan ulang endpoint RTMP/RTMPS yang sebelumnya telah dimasukkan pengguna. Ini bukan login otomatis ke akun YouTube, TikTok, Facebook, atau Instagram dan tidak mengambil Stream Key dari platform.

Koneksi akun resmi memerlukan dukungan API/OAuth dari masing-masing platform, konfigurasi aplikasi di portal developer, redirect/callback yang terdaftar, persetujuan akses, serta backend aman untuk pertukaran dan penyimpanan token. Ketersediaan API siaran langsung berbeda pada tiap platform dan dapat memerlukan persetujuan/kelayakan akun.

## Pengujian wajib

- Putuskan jaringan sementara saat siaran aktif; pastikan tujuan mencoba tersambung ulang.
- Pastikan tujuan yang sehat tetap aktif ketika tujuan lain gagal.
- Pulihkan jaringan dan pastikan status tujuan berubah menjadi TERHUBUNG.
- Hentikan siaran saat timer retry tertunda; pastikan tidak ada koneksi baru setelah berhenti.
- Uji pada perangkat Android fisik dan jaringan seluler/Wi-Fi. Build sukses saja tidak membuktikan streaming stabil.
