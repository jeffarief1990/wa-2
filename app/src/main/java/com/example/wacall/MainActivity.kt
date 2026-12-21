package com.example.wacall

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.os.Bundle
import android.provider.ContactsContract
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var nameInput: EditText
    private lateinit var status: TextView
    private var pickedId = -1L
    private var pickedName = ""

    private val reqPick = 1
    private val reqPerm = 2

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("wa", Context.MODE_PRIVATE)
        pickedId = prefs.getLong("id", -1L)
        pickedName = prefs.getString("name", "") ?: ""

        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }

        root.addView(TextView(this).apply {
            text = "Shortcut Telepon WhatsApp  v" +
                packageManager.getPackageInfo(packageName, 0).versionName
            textSize = 22f
            gravity = Gravity.START
        })
        root.addView(TextView(this).apply {
            text = "Pilih satu kontak, lalu buat shortcut. Ketuk shortcut di layar utama untuk " +
                "langsung menelepon via WhatsApp tanpa membuka WhatsApp."
            setPadding(0, pad / 2, 0, pad / 2)
        })

        nameInput = EditText(this).apply {
            hint = "Nama kontak (sama dengan di buku kontak)"
            inputType = InputType.TYPE_CLASS_TEXT
            setText(pickedName)
        }
        root.addView(nameInput)

        root.addView(Button(this).apply {
            text = "Pilih dari buku kontak"
            setOnClickListener {
                startActivityForResult(
                    Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI), reqPick
                )
            }
        })
        root.addView(Button(this).apply {
            text = "Tes panggilan sekarang"
            setOnClickListener { testCall() }
        })
        root.addView(Button(this).apply {
            text = "Buat shortcut di layar utama"
            setOnClickListener { createShortcut() }
        })

        status = TextView(this).apply { setPadding(0, pad, 0, 0) }
        root.addView(status)

        setContentView(ScrollView(this).apply { addView(root) })

        if (!WaCall.hasPermission(this)) {
            requestPermissions(WaCall.PERMISSIONS, reqPerm)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != reqPick || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        contentResolver.query(
            uri,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME),
            null, null, null
        )?.use { c ->
            if (c.moveToFirst()) {
                pickedId = c.getLong(0)
                pickedName = c.getString(1) ?: ""
                nameInput.setText(pickedName)
                status.text = "Dipilih: $pickedName"
            }
        }
    }

    /** Tentukan kontak: pakai hasil pilihan bila namanya cocok, kalau tidak cari dari nama yang diketik. */
    private fun resolve(): Pair<Long, String>? {
        val name = nameInput.text.toString().trim()
        if (name.isEmpty()) {
            Toast.makeText(this, "Isi nama kontak dulu", Toast.LENGTH_SHORT).show()
            return null
        }
        if (!WaCall.hasPermission(this)) {
            requestPermissions(WaCall.PERMISSIONS, reqPerm)
            return null
        }
        val id = if (pickedId > 0 && name == pickedName) pickedId
        else WaCall.findContactByName(this, name) ?: -1L
        if (id <= 0) {
            status.text = "Kontak \"$name\" tidak ditemukan."
            return null
        }
        return Pair(id, name)
    }

    private fun testCall() {
        val (id, name) = resolve() ?: return
        val row = WaCall.findCallRow(this, id)
        status.text = if (row == null) {
            "Kontak ditemukan (id $id) tapi TIDAK ada entri panggilan WhatsApp."
        } else {
            "Entri panggilan ditemukan: data id ${row.first}\n${row.second}\nMemulai panggilan..."
        }
        val result = WaCall.start(this, id, name)
        if (result != WaCall.OK) status.text = result
    }

    private fun createShortcut() {
        val (id, name) = resolve() ?: return
        getSharedPreferences("wa", Context.MODE_PRIVATE).edit()
            .putLong("id", id).putString("name", name).apply()

        val sm = getSystemService(ShortcutManager::class.java)
        if (sm == null || !sm.isRequestPinShortcutSupported) {
            status.text = "Launcher ini tidak mendukung pin shortcut. Coba launcher lain."
            return
        }
        val launch = Intent(this, CallShortcutActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(WaCall.EXTRA_ID, id)
            putExtra(WaCall.EXTRA_NAME, name)
        }
        val info = ShortcutInfo.Builder(this, "wa_call_$id")
            .setShortLabel("Call $name")
            .setLongLabel("WhatsApp call $name")
            .setIcon(Icon.createWithBitmap(makeIcon(name)))
            .setIntent(launch)
            .build()
        sm.requestPinShortcut(info, null)
        status.text = "Konfirmasi penambahan shortcut di dialog sistem."
    }

    /** Ikon bulat hijau dengan inisial nama. */
    private fun makeIcon(name: String): Bitmap {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.parseColor("#25D366")
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        paint.color = Color.WHITE
        paint.textSize = size * 0.5f
        paint.textAlign = Paint.Align.CENTER
        val letter = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        val y = size / 2f - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(letter, size / 2f, y, paint)
        return bmp
    }
}
