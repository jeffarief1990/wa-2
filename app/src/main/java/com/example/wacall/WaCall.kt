package com.example.wacall

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract

/**
 * Logika inti: cari baris data "WhatsApp voice call" milik sebuah kontak,
 * lalu buka dengan ACTION_VIEW. WhatsApp langsung memulai panggilan suara.
 */
object WaCall {
    const val OK = "OK"
    const val EXTRA_ID = "contact_id"
    const val EXTRA_NAME = "contact_name"

    // Cocok untuk WhatsApp biasa (…whatsapp.voip.call) dan varian Business bila ada
    private const val MIME_PATTERN = "vnd.android.cursor.item/vnd.com.whatsapp%voip.call"

    val PERMISSIONS = arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE)

    fun hasPermission(ctx: Context): Boolean =
        PERMISSIONS.all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    /** Cari ID kontak berdasarkan nama (cocok sebagian, urut abjad). */
    fun findContactByName(ctx: Context, name: String): Long? {
        ctx.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts._ID),
            "${ContactsContract.Contacts.DISPLAY_NAME} LIKE ?",
            arrayOf("%$name%"),
            "${ContactsContract.Contacts.DISPLAY_NAME} ASC"
        )?.use { c ->
            if (c.moveToFirst()) return c.getLong(0)
        }
        return null
    }

    /** Kembalikan pasangan (id baris data, mimetype) untuk panggilan suara WA, atau null. */
    fun findCallRow(ctx: Context, contactId: Long): Pair<Long, String>? {
        ctx.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data._ID, ContactsContract.Data.MIMETYPE),
            "${ContactsContract.Data.CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE} LIKE ?",
            arrayOf(contactId.toString(), MIME_PATTERN),
            null
        )?.use { c ->
            if (c.moveToFirst()) return Pair(c.getLong(0), c.getString(1))
        }
        return null
    }

    /** Mulai panggilan. Mengembalikan OK bila intent terkirim, selain itu pesan masalah. */
    fun start(ctx: Context, contactId: Long, name: String): String {
        if (!hasPermission(ctx)) return "Izin Kontak dan Telepon belum diberikan. Buka aplikasi dan izinkan keduanya."

        var row: Pair<Long, String>? = if (contactId > 0) findCallRow(ctx, contactId) else null
        if (row == null && name.isNotBlank()) {
            val id = findContactByName(ctx, name)
            if (id != null) row = findCallRow(ctx, id)
        }
        val found = row
            ?: return "Kontak \"$name\" tidak punya entri panggilan WhatsApp. " +
                "Pastikan nomornya terdaftar di WhatsApp dan kontak sudah tersinkron."

        val pkg = if (found.second.contains("w4b")) "com.whatsapp.w4b" else "com.whatsapp"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("content://com.android.contacts/data/${found.first}"), found.second)
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            ctx.startActivity(intent)
            OK
        } catch (e: Exception) {
            "Gagal membuka WhatsApp: ${e.message}"
        }
    }
}
