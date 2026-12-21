package com.jeffry.quickcall.tester;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    private TextView status;
    private EditText contact;
    private CheckBox autoOff;
    private RadioGroup type;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20),dp(20),dp(20),dp(20));
        root.setBackgroundColor(Color.rgb(237,246,248));
        scroll.addView(root);
        TextView heading = text("WA Click Tester", 28);
        heading.setTypeface(null, android.graphics.Typeface.BOLD); root.addView(heading);
        root.addView(text("Tes satu tombol saja: membuka chat memakai shortcut WhatsApp asli, lalu tester menekan tombol suara.",16));
        status=text("",16); status.setPadding(0,dp(12),0,dp(12)); root.addView(status);
        root.addView(button("Aktifkan aksesibilitas", () -> new AlertDialog.Builder(this)
                .setTitle("Aksesibilitas WA Click Tester")
                .setMessage("Layanan hanya memeriksa layar WhatsApp selama tes yang Anda mulai. Tidak mengakses bank, tidak mengirim data, tidak menekan tombol pada chat yang judulnya berbeda.")
                .setPositiveButton("Buka pengaturan",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton("Batal",null).show()));
        root.addView(text("Nama kontak persis seperti judul chat WhatsApp:",16));
        contact=new EditText(this); contact.setSingleLine(true); contact.setHint("Contoh: Anak 1");
        root.addView(contact);
        type=new RadioGroup(this); type.setOrientation(RadioGroup.VERTICAL);
        RadioButton wa=new RadioButton(this); wa.setId(101); wa.setText("WhatsApp");
        RadioButton biz=new RadioButton(this); biz.setId(102); biz.setText("WhatsApp Business");
        type.addView(wa);type.addView(biz);type.check(101);root.addView(type);
        autoOff=new CheckBox(this);autoOff.setText("Matikan aksesibilitas otomatis setelah tes");
        autoOff.setChecked(true); root.addView(autoOff);
        root.addView(button("MULAI TES — kembali ke Home", this::startTest));
        root.addView(button("Lihat hasil / diagnostik", this::showResult));
        root.addView(button("Batalkan tes", () -> { ClickService.cancelRequest(); refresh(); }));
        root.addView(button("Matikan aksesibilitas", () -> {
            if (!ClickService.turnOff()) startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            refresh();
        }));
        root.addView(text("Setelah mulai, segera tekan shortcut WhatsApp asli yang membuka kontak tersebut. Batas waktu 25 detik. Pilih kontak unik, jangan gunakan nama duplikat. Tes dapat benar-benar menelepon.",14));
        setContentView(scroll);
    }
    @Override public void onResume() { super.onResume(); if(status!=null) refresh(); }
    private void startTest() {
        String title=contact.getText().toString().trim();
        if(title.isEmpty()) { contact.setError("Masukkan judul chat yang ingin diuji"); return; }
        if(!ClickService.ready()) { new AlertDialog.Builder(this).setMessage("Aktifkan WA Click Tester di menu Aksesibilitas dulu.").setPositiveButton("Pengaturan",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Batal",null).show();return;}
        new AlertDialog.Builder(this).setTitle("Uji panggilan " + title + "?")
                .setMessage("Setelah tekan Mulai, pilih shortcut WhatsApp asli milik kontak ini di home screen. Tester hanya akan mencoba satu kali klik pada tombol suara setelah judul chat cocok.")
                .setPositiveButton("Mulai",(d,w)-> {
                    String pkg = type.getCheckedRadioButtonId()==102 ? "com.whatsapp.w4b" : "com.whatsapp";
                    if (!ClickService.arm(pkg,title,autoOff.isChecked())) { refresh(); return; }
                    Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try { startActivity(home); } catch(RuntimeException ex) { ClickService.cancelRequest(); refresh(); }
                }).setNegativeButton("Batal",null).show();
    }
    private int dp(int i){return Math.round(i*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.rgb(16,62,74));return t;}
    private Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());return b;}
    private void refresh(){status.setText("Aksesibilitas: "+(ClickService.ready()?"AKTIF":"NONAKTIF")+"\nHasil terakhir: "+getSharedPreferences("result",MODE_PRIVATE).getString("status","Belum diuji"));}
    private void showResult(){
        String result=getSharedPreferences("result",MODE_PRIVATE).getString("status","Belum diuji");
        String observed=getSharedPreferences("result",MODE_PRIVATE).getString("details","Belum ada");
        new AlertDialog.Builder(this).setTitle("Hasil tes").setMessage(result+"\n\nElemen terkait panggilan di toolbar:\n"+observed).setPositiveButton("Tutup",null).show();
    }
}
