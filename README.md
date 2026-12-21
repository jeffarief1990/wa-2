# WA Call Shortcut

Satu shortcut di layar utama yang langsung memulai panggilan suara WhatsApp ke satu kontak.
Tanpa root, minSdk 26, ditargetkan untuk Android 11. Hanya memakai API platform (tanpa library tambahan).

## Cara kerja
1. Cari baris data WhatsApp milik kontak: MIME `vnd.android.cursor.item/vnd.com.whatsapp.voip.call`
   di `ContactsContract.Data`.
2. Buka `ACTION_VIEW` dengan data `content://com.android.contacts/data/<id>`, MIME itu, dan
   package `com.whatsapp`.
3. ID baris dicari ulang setiap shortcut diketuk, karena bisa berubah saat sinkronisasi.

Ini cara tidak resmi. Perilakunya bisa berbeda di versi WhatsApp tertentu, jadi uji di perangkat Anda.

## Build tanpa Android Studio (GitHub Actions)
1. Buat repo GitHub (boleh privat), unggah seluruh isi folder ini.
2. Tab **Actions** -> workflow **Build APK** (jalan otomatis saat push).
3. Setelah hijau, unduh artifact **WaCallShortcut-debug** -> `app-debug.apk`.

## Build dengan Android Studio
Buka folder ini, tunggu sync, lalu **Build > Build APK(s)**. Perlu JDK 17.

## Memakai
1. Pasang APK, buka aplikasi, izinkan akses kontak.
2. Ketik nama kontak atau tekan **Pilih dari buku kontak**.
3. **Tes panggilan sekarang**. Bila berhasil, lanjut.
4. **Buat shortcut di layar utama** -> setujui dialog sistem.

## Jika tidak berhasil
Layar status di aplikasi menunjukkan salah satu dari:
- "tidak punya entri panggilan WhatsApp": nomor belum terdaftar di WhatsApp atau kontak belum tersinkron.
  Buka WhatsApp sebentar, tarik untuk refresh daftar kontak, coba lagi.
- Tidak terjadi apa-apa setelah entri ditemukan: WhatsApp versi Anda mungkin mengabaikan intent ini.
  Beri tahu versi WhatsApp dan model HP.
