# WA Quick Call v0.1 (prototipe)

Aplikasi Android sederhana dengan daftar kontak panggilan WhatsApp, tombol pengujian, shortcut yang bisa dipasang ke home screen, dan widget satu kontak yang bisa diubah ukurannya. Aplikasi ini memiliki desain dan kode sendiri; tidak mengandung kode, ikon, atau aset milik aplikasi referensi.

## Build APK menggunakan GitHub (tanpa Android Studio)

1. Ekstrak ZIP ke folder kosong. Jangan upload ZIP itu sendiri ke repository.
2. Buat repository baru (disarankan private) di GitHub.
3. Upload **isi** folder hasil ekstraksi, bukan folder pembungkus. File `settings.gradle`, `build.gradle`, folder `app`, dan folder tersembunyi `.github` harus ada di root repo. Bila Explorer melewatkan folder bertitik, buat file `.github/workflows/build.yml` melalui menu Add file > Create new file dan salin isi file YAML yang disertakan.
4. Commit ke branch main. Buka tab Actions > Build APK; bila build otomatis belum berjalan pilih Run workflow. Tunggu sampai selesai.
5. Download artifact **WaCallShortcut-apk**, ekstrak ZIP artifact, dan instal `app-debug.apk`.
6. APK debug ini belum diuji pada HP fisik. Pada proyek ini tidak tersedia Android SDK atau Gradle, sehingga build pertama harus dilakukan oleh GitHub Actions.

Jika sudah pernah menginstal APK build debug dari workflow GitHub pada perangkat, signature build berikutnya bisa berbeda karena debug keystore sementara. Uninstall versi lama sebelum instalasi jika signature berbeda (ini juga menghapus shortcut/data konfigurasi), atau gunakan signing key milik sendiri untuk build lanjutan.

## Uji pertama
1. Siapkan WhatsApp/WA Business yang sudah login dan sebuah kontak yang sudah dikenal dan boleh Anda telepon. Pastikan kontak itu terlihat di aplikasi Kontak Android.
2. Buka WA Quick Call, tekan Izin, izinkan Kontak dan Telepon. Jika penolakan permanen, buka pengaturan aplikasi Android dan ubah izin.
3. Tekan Refresh. Daftar hanya menampilkan baris panggilan suara/video WhatsApp yang tersedia di provider Kontak Android, bukan semua kontak.
4. Pilih kontak dengan label **Suara** > **Lihat handler**. Bila handler tersedia, catat nama komponennya tanpa membagikan nomor pribadi.
5. Pilih kontak yang sama > **Uji panggilan sekarang**. Periksa bahwa WhatsApp benar-benar menunjukkan layar panggilan, bukan sekadar chat. Pengujian ini memulai panggilan nyata.
6. Jika berhasil: pilih kontak > **Buat shortcut home screen**, setujui permintaan launcher. Coba dari home screen.
7. Widget: tekan lama home screen > Widgets > WA Quick Call > pilih kontak dan jenis panggilan > Tambahkan.
8. Ulangi saat aplikasi WA Quick Call sudah ditutup. Bila gagal, ambil screenshot Diagnostik dan Lihat handler (hindari informasi pribadi), lalu sebutkan model HP, versi Android, versi WhatsApp dan apa yang muncul.

## Mekanisme fungsional yang dikonfirmasi dari APK referensi

Analisis statis DEX dan manifest dari XAPK WhatsApp Call Widget versi 1.0.5 menemukan:
* membaca `ContactsContract.Data` dan memilih MIME panggilan WhatsApp,
* menyusun URI data dengan `ContentUris.withAppendedId`,
* membangun `Intent.ACTION_VIEW` dan memasangkan URI + MIME dengan `setDataAndType`,
* membatasi paket ke WhatsApp/WA Business, mencari komponen activity yang diekspor, dan menjalankannya dengan `startActivity`,
* meminta izin READ_CONTACTS dan CALL_PHONE,
* menyimpan shortcut yang menjalankan activity penghubung,
* memiliki fallback membuka chat ketika direct call gagal (prototipe ini sengaja tidak melakukan fallback diam-diam, supaya pengujian panggilan tidak memberi hasil positif yang keliru).

Prototipe menggunakan antarmuka Android tersebut secara independen. Tidak meminta izin Internet, root, accessibility, overlay atau panggilan seluler. Identitas entri kontak yang dipilih disimpan lokal; baris diperiksa ulang sesuai alamat WhatsApp dan MIME setiap sebelum panggilan agar tidak mengandalkan ID baris lama.

## Batasan
* APK referensi menyatakan minimum SDK 32 (Android 12L). Prototipe dipasang pada Android 8.0/API 26 atau lebih baru secara desain, tetapi metode panggilan WhatsApp dan launcher belum teruji pada perangkat dengan API lebih lama.
* Tidak ada jaminan satu sentuhan melewatkan konfirmasi WhatsApp. Hal itu dikendalikan versi WhatsApp, Android, izin, data sinkronisasi dan launcher.
* Panggilan video bergantung pada entri video terpisah.
* Jika provider Kontak tidak memunculkan entri MIME panggilan, aplikasi ini tidak mencoba menebak nomor atau melakukan otomatisasi klik.
* Belum ada foto kontak, pengaturan ikon/warna/widget lanjutan, impor kontak manual, atau sinkronisasi akun tambahan.
* Tidak ada hubungan resmi dengan WhatsApp/Meta atau QuickDoc.
