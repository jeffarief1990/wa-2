package com.jeffry.quickcall;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.os.Bundle;

/** Foreground trampoline: only a saved, locally generated shortcut token is accepted. */
public class CallActivity extends Activity {
    private CallEngine.Target target;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        target = CallEngine.load(this, getIntent().getStringExtra(CallEngine.TOKEN));
        if (target == null) { fail("Shortcut tidak valid. Buat ulang dari WA Quick Call."); return; }
        if (!CallEngine.has(this, Manifest.permission.READ_CONTACTS) ||
                (!CallEngine.voice(target) && !CallEngine.has(this, Manifest.permission.CALL_PHONE))) {
            new AlertDialog.Builder(this).setTitle("Izin diperlukan")
                    .setMessage("Untuk melakukan panggilan WhatsApp ke " + target.name +
                            ", berikan izin Kontak dan Telepon. Aplikasi tidak melakukan panggilan SIM.")
                    .setPositiveButton("Berikan izin", (d,w) -> requestPermissions(
                            new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE}, 1))
                    .setNegativeButton("Batal", (d,w) -> finish()).setOnCancelListener(d -> finish()).show();
        } else launch();
    }
    @Override public void onRequestPermissionsResult(int request, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(request, perms, grants);
        if (request == 1) launch();
    }
    private void launch() {
        try { CallEngine.call(this, target); finish(); }
        catch (RuntimeException e) { fail(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()); }
    }
    private void fail(String message) {
        new AlertDialog.Builder(this).setTitle("Panggilan tidak dimulai").setMessage(message)
                .setPositiveButton("Tutup", (d,w) -> finish()).setOnCancelListener(d -> finish()).show();
    }
}
