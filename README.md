# WA Quick Call v0.2
Prototipe aksesibilitas untuk membantu pengguna yang sulit menjangkau tombol telepon WhatsApp.

1. Instal APK debug. Bila Android menolak update akibat tanda tangan berbeda, hapus v0.1 dahulu.
2. Buka WA Quick Call, berikan izin kontak, lalu pilih Aktifkan bantuan Aksesibilitas.
3. Di pengaturan Android, aktifkan WA Quick Call – bantuan panggilan. Kembali ke aplikasi.
4. Pilih kontak dengan jenis Suara, lalu Uji panggilan sekarang. Aplikasi membuka chat yang dituju melalui nomor WhatsApp dan mencari tombol suara pada judul chat yang cocok. Layanan hanya aktif mencari selama 15 detik setelah pilihan pengguna. Tidak ada klik koordinat otomatis, tidak membaca atau mengirim data pesan ke server, dan tidak mengulang klik.
5. Bila berhasil, buat shortcut atau widget. Shortcut suara memakai metode bantuan aksesibilitas; video tetap metode langsung v0.1.
6. Jika gagal, buka Diagnostik dan periksa status otomatisasi terakhir. Nama/nomor yang berbeda dari judul chat, tombol dengan label tak dikenal, atau dialog konfirmasi WhatsApp dapat menghalangi panggilan. Tidak ada jaminan WhatsApp melewati konfirmasi.
7. Untuk perbandingan, menu Uji metode langsung (lama) tersedia.

Min SDK 26 (Android 8), compile/target SDK 34 untuk workflow repo. APK debug belum diuji pada perangkat fisik. Nonaktifkan layanan dari pengaturan Aksesibilitas kapan saja. Tidak meminta izin Internet.

Build menggunakan workflow .github/workflows/build.yml yang sudah ada di branch. Project ini independen, tidak berafiliasi dengan WhatsApp/Meta atau QuickDoc.
