package com.jeffry.shortcutlauncher;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final String PREF="shortcut_vessel";
    private LinearLayout root;
    public static boolean permitted(String pkg){return "com.whatsapp".equals(pkg)||"com.whatsapp.w4b".equals(pkg);}
    static void store(Context context,ShortcutInfo info){
        context.getSharedPreferences(PREF,MODE_PRIVATE).edit()
           .putString("pkg",info.getPackage()).putString("id",info.getId())
           .putString("name",info.getShortLabel()==null?"Shortcut WhatsApp":info.getShortLabel().toString()).commit();
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);}
    @Override public void onResume(){super.onResume();render();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void render(){
        ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(20),dp(16),dp(20));root.setBackgroundColor(Color.rgb(238,246,243));scroll.addView(root);
        TextView title=new TextView(this);title.setText("Shortcut Launcher Test");title.setTextColor(Color.rgb(20,63,48));title.setTextSize(24);title.setTypeface(null,android.graphics.Typeface.BOLD);root.addView(title);
        LauncherApps apps=getSystemService(LauncherApps.class);
        boolean host=apps!=null&&apps.hasShortcutHostPermission();
        TextView status=new TextView(this);status.setText(host?"Launcher aktif":"Belum menjadi launcher utama");status.setTextSize(16);status.setPadding(0,dp(12),0,dp(12));root.addView(status);
        SharedPreferences p=getSharedPreferences(PREF,MODE_PRIVATE);
        String pkg=p.getString("pkg",""),id=p.getString("id",""),name=p.getString("name","");
        if(permitted(pkg)&&!id.isEmpty()){
            Button large=new Button(this);large.setAllCaps(false);large.setText(name);large.setTextSize(28);large.setTextColor(Color.WHITE);
            GradientDrawable bg=new GradientDrawable();bg.setColor(Color.rgb(26,116,72));bg.setCornerRadius(dp(18));large.setBackground(bg);
            root.addView(large,new LinearLayout.LayoutParams(-1,dp(156)));
            large.setOnClickListener(v->{
                try{if(!apps.hasShortcutHostPermission())throw new SecurityException("Jadikan launcher utama dulu.");apps.startShortcut(pkg,id,null,null,android.os.Process.myUserHandle());}
                catch(RuntimeException e){Toast.makeText(this,"Shortcut gagal: "+e.getClass().getSimpleName()+". Tambahkan ulang dari WhatsApp.",Toast.LENGTH_LONG).show();}
            });
        }else{
            TextView empty=new TextView(this);empty.setText("Belum ada shortcut.\nBuka WhatsApp, masuk chat, lalu pilih More > Add shortcut.");empty.setTextSize(21);empty.setPadding(0,dp(24),0,dp(24));root.addView(empty);
        }
        add("Pilih / ganti launcher utama",()->{
            try{startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));}catch(RuntimeException e){startActivity(new Intent(Settings.ACTION_SETTINGS));}
        });
        add("Buka WhatsApp",()->open("com.whatsapp"));add("Buka WhatsApp Business",()->open("com.whatsapp.w4b"));
        add("Pengaturan HP",()->startActivity(new Intent(Settings.ACTION_SETTINGS)));
        TextView note=new TextView(this);note.setText("Versi tes: 1 slot, shortcut asli, posisi tetap. Tambahkan ulang shortcut dari WhatsApp setelah launcher ini dipilih. Home untuk kembali. Tidak melakukan panggilan otomatis.");note.setTextSize(14);note.setPadding(0,dp(16),0,0);root.addView(note);
        setContentView(scroll);
    }
    private void add(String label,Runnable run){Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setOnClickListener(v->run.run());root.addView(b);}
    private void open(String pkg){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null)startActivity(i);else Toast.makeText(this,"Aplikasi belum terpasang.",Toast.LENGTH_SHORT).show();}
}
