package com.jeffry.quickcall;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private int widgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private List<CallEngine.Target> all = new ArrayList<>();
    private final List<CallEngine.Target> visible = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private TextView status;
    private EditText search;
    private boolean loading;
    private boolean startedPermissionRequest;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (AppWidgetManager.ACTION_APPWIDGET_CONFIGURE.equals(getIntent().getAction())) {
            widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID);
            setResult(RESULT_CANCELED, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
            if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return; }
        }
        createUi();
        reload();
    }

    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private boolean configuringWidget() { return widgetId != AppWidgetManager.INVALID_APPWIDGET_ID; }
    private TextView text(String value, float size, int color) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color); return t;
    }
    private Button button(String label, View.OnClickListener listener) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setOnClickListener(listener);
        return b;
    }
    private void createUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(237,246,248));
        root.setPadding(dp(16), dp(16), dp(16), dp(12));
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, i) -> {
                Insets bars = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                Insets ime = i.getInsets(WindowInsets.Type.ime());
                v.setPadding(dp(16)+bars.left, dp(16)+bars.top, dp(16)+bars.right,
                        dp(12)+Math.max(bars.bottom, ime.bottom));
                return i;
            });
        }
        TextView title = text(configuringWidget() ? "Pilih kontak widget" : "WA Quick Call", 28, Color.rgb(16,62,74));
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);
        TextView intro = text(configuringWidget() ? "Pilih kontak dan jenis panggilan untuk home screen." :
                "Pilih kontak untuk menguji panggilan atau membuat shortcut.", 15, Color.rgb(55,87,96));
        intro.setPadding(0,dp(4),0,dp(10)); root.addView(intro);
        status = text("Memeriksa kontak…", 14, Color.rgb(16,62,74));
        status.setPadding(0,dp(4),0,dp(6)); root.addView(status);

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.addView(button("Izin", v -> askPermissions()), new LinearLayout.LayoutParams(0, -2, 1));
        tools.addView(button("Refresh", v -> reload()), new LinearLayout.LayoutParams(0, -2, 1));
        tools.addView(button("Diagnostik", v -> diagnostics()), new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(tools);
        root.addView(button("Aktifkan bantuan Aksesibilitas", v -> {
            new AlertDialog.Builder(this).setTitle("Bantuan panggilan suara")
                .setMessage("Layanan hanya mencari tombol panggilan pada chat kontak yang Anda pilih, selama maksimal 15 detik. Nama atau nomor tujuan harus cocok. Tidak merekam pesan atau mengirim data.")
                .setPositiveButton("Buka pengaturan", (d,w) -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton("Batal", null).show();
        }));

        search = new EditText(this); search.setSingleLine(true); search.setHint("Cari nama kontak");
        search.setTextSize(17);
        root.addView(search, new LinearLayout.LayoutParams(-1, -2));
        ListView list = new ListView(this);
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, rowId) -> {
            if (position < visible.size()) select(visible.get(position));
        });
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(); }
            @Override public void afterTextChanged(Editable e) {}
        });
        setContentView(root);
    }
    private void reload() {
        if (loading) return;
        if (!CallEngine.has(this, Manifest.permission.READ_CONTACTS)) {
            all = new ArrayList<>(); filter();
            status.setText("Izin Kontak belum diberikan. Tekan Izin.");
            return;
        }
        loading = true;
        status.setText("Membaca entri WhatsApp di Kontak Android…");
        new Thread(() -> {
            List<CallEngine.Target> found;
            try { found = CallEngine.contacts(this); }
            catch (RuntimeException e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    loading = false; all = new ArrayList<>(); filter();
                    status.setText("Tidak bisa membaca kontak: " + e.getClass().getSimpleName());
                });
                return;
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                loading = false; all = found; filter(); updateStatus();
            });
        }, "contact-scan").start();
    }
    private void updateStatus() {
        if (all.isEmpty()) {
            status.setText("Tidak ada entri panggilan WhatsApp. Periksa izin sinkronisasi kontak dan apakah kontak memiliki opsi panggilan WA di aplikasi Kontak.");
        } else {
            status.setText(all.size() + " pilihan panggilan ditemukan."
                    + (CallEngine.has(this, Manifest.permission.CALL_PHONE) ? " Izin Telepon aktif." : " Izin Telepon belum aktif."));
        }
    }
    private void filter() {
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        visible.clear(); adapter.setNotifyOnChange(false); adapter.clear();
        for (CallEngine.Target t : all) {
            if (t.name.toLowerCase(Locale.ROOT).contains(q)) {
                visible.add(t); adapter.add(t.description());
            }
        }
        adapter.notifyDataSetChanged();
    }
    private void askPermissions() {
        if (startedPermissionRequest) return;
        List<String> needed = new ArrayList<>();
        if (!CallEngine.has(this, Manifest.permission.READ_CONTACTS)) needed.add(Manifest.permission.READ_CONTACTS);
        if (!CallEngine.has(this, Manifest.permission.CALL_PHONE)) needed.add(Manifest.permission.CALL_PHONE);
        if (needed.isEmpty()) { reload(); return; }
        new AlertDialog.Builder(this).setTitle("Izin panggilan WhatsApp")
                .setMessage("Kontak: mencari entri panggilan WhatsApp. Telepon: diperlukan untuk meluncurkan panggilan melalui handler WhatsApp. Tidak ada panggilan SIM atau pengiriman kontak.")
                .setPositiveButton("Lanjut", (d,w) -> {
                    startedPermissionRequest = true;
                    requestPermissions(needed.toArray(new String[0]), 10);
                }).setNegativeButton("Batal", null).show();
    }
    @Override public void onRequestPermissionsResult(int request, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(request, perms, grants);
        if (request == 10) {
            startedPermissionRequest = false; reload();
            if (!CallEngine.has(this, Manifest.permission.READ_CONTACTS) ||
                    !CallEngine.has(this, Manifest.permission.CALL_PHONE)) {
                Toast.makeText(this, "Jika izin ditolak permanen, buka Pengaturan > Aplikasi > WA Quick Call > Izin.", Toast.LENGTH_LONG).show();
            }
        }
    }
    private void select(CallEngine.Target target) {
        if (configuringWidget()) {
            new AlertDialog.Builder(this).setTitle(target.description())
                    .setMessage("Tambahkan widget yang akan memanggil kontak ini ketika disentuh?")
                    .setPositiveButton("Tambahkan", (d,w) -> addWidget(target))
                    .setNegativeButton("Batal", null).show();
            return;
        }
        String[] options = {"Uji panggilan sekarang", "Buat shortcut home screen", "Lihat handler", "Uji metode langsung (lama)"};
        new AlertDialog.Builder(this).setTitle(target.description())
                .setItems(options, (d,n) -> {
                    if (n == 0) test(target);
                    else if (n == 1) pin(target);
                    else if (n == 2) showHandler(target); else testDirect(target);
                }).setNegativeButton("Batal", null).show();
    }
    private void test(CallEngine.Target t) {
        if (!CallEngine.voice(t) && !CallEngine.has(this, Manifest.permission.CALL_PHONE)) { askPermissions(); return; }
        try {
            CallEngine.call(this, t);
            status.setText("Permintaan dikirim. Jika gagal, buka Diagnostik untuk status terakhir.");
        } catch (RuntimeException e) { failure(e); }
    }
    private void testDirect(CallEngine.Target t) {
        try { CallEngine.directCall(this, t); }
        catch (RuntimeException e) { failure(e); }
    }
    private void showHandler(CallEngine.Target t) {
        try {
            ComponentName handler = CallEngine.handler(this, CallEngine.fresh(this, t));
            new AlertDialog.Builder(this).setTitle("Handler panggilan")
                    .setMessage("MIME: " + t.mime + "\n\n" + (handler == null ? "Tidak ditemukan." : handler.flattenToShortString()) +
                            "\n\nHandler ditemukan tidak berarti panggilan telah tersambung.")
                    .setPositiveButton("Tutup", null).show();
        } catch (RuntimeException e) { failure(e); }
    }
    private void pin(CallEngine.Target t) {
        ShortcutManager manager = getSystemService(ShortcutManager.class);
        if (manager == null || !manager.isRequestPinShortcutSupported()) {
            error("Launcher HP tidak mendukung pin shortcut. Coba widget melalui menu Widget home screen.");
            return;
        }
        try {
            CallEngine.Target current = CallEngine.fresh(this, t);
            if (!CallEngine.voice(current) && CallEngine.handler(this, current) == null) {
                error("Handler langsung tidak ditemukan. Periksa diagnostik dahulu."); return;
            }
            String token = CallEngine.save(this, current);
            ShortcutInfo shortcut = new ShortcutInfo.Builder(this, "call-" + token)
                    .setShortLabel(t.name + " · " + t.kind())
                    .setLongLabel(t.description())
                    .setIcon(Icon.createWithResource(this, R.drawable.ic_call))
                    .setIntent(CallEngine.savedCallIntent(this, token))
                    .build();
            boolean requested = manager.requestPinShortcut(shortcut, null);
            if (requested) Toast.makeText(this, "Setujui penambahan shortcut di launcher.", Toast.LENGTH_LONG).show();
            else error("Launcher menolak permintaan shortcut.");
        } catch (RuntimeException e) { failure(e); }
    }
    private void addWidget(CallEngine.Target t) {
        try {
            CallEngine.Target current = CallEngine.fresh(this, t);
            if (!CallEngine.voice(current) && CallEngine.handler(this, current) == null) {
                error("Handler WhatsApp tidak ditemukan. Coba diagnostik."); return;
            }
            CallEngine.removeWidget(this, widgetId);
            CallEngine.assignWidget(this, widgetId, CallEngine.save(this, current));
            CallWidget.render(this, widgetId);
            setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
            finish();
        } catch (RuntimeException e) { failure(e); }
    }
    private void diagnostics() {
        int voice = 0, video = 0;
        for (CallEngine.Target t : all) {
            if (t.kind().equals("Suara")) voice++; else video++;
        }
        boolean pin = false;
        ShortcutManager sm = getSystemService(ShortcutManager.class);
        if (sm != null) pin = sm.isRequestPinShortcutSupported();
        String message = "Android SDK: " + Build.VERSION.SDK_INT +
                "\nBantuan Aksesibilitas aktif: " + yes(VoiceAssistService.ready()) +
                "\nStatus otomatisasi terakhir: " + getSharedPreferences("assist_status", MODE_PRIVATE).getString("last", "Belum diuji") +
                "\nWhatsApp: " + yes(CallEngine.installed(this, CallEngine.WA)) +
                "\nWA Business: " + yes(CallEngine.installed(this, CallEngine.BUSINESS)) +
                "\nIzin Kontak: " + yes(CallEngine.has(this, Manifest.permission.READ_CONTACTS)) +
                "\nIzin Telepon: " + yes(CallEngine.has(this, Manifest.permission.CALL_PHONE)) +
                "\nEntri suara: " + voice + "\nEntri video: " + video +
                "\nPin shortcut: " + yes(pin) +
                "\n\nPilih kontak > Lihat handler untuk memeriksa komponen WhatsApp. Jangan bagikan data kontak pribadi.";
        new AlertDialog.Builder(this).setTitle("Diagnostik perangkat").setMessage(message)
                .setPositiveButton("Tutup", null).show();
    }
    private String yes(boolean b) { return b ? "Ya" : "Tidak"; }
    private void failure(RuntimeException e) {
        String m = e.getMessage();
        error(m == null ? "Kesalahan: " + e.getClass().getSimpleName() : m);
    }
    private void error(String message) {
        new AlertDialog.Builder(this).setTitle("Belum berhasil").setMessage(message)
                .setPositiveButton("Tutup", null).show();
    }
}
