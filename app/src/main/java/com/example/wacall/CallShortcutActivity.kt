package com.example.wacall

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

/** Tanpa UI. Dijalankan oleh shortcut di layar utama. */
class CallShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getLongExtra(WaCall.EXTRA_ID, -1L)
        val name = intent.getStringExtra(WaCall.EXTRA_NAME) ?: ""
        val result = WaCall.start(this, id, name)
        if (result != WaCall.OK) {
            Toast.makeText(this, result, Toast.LENGTH_LONG).show()
        }
        finish()
    }
}
