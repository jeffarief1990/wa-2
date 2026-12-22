package com.jeffry.shortcutlauncher;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import android.net.Uri;
import android.view.*;
import android.graphics.PixelFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final String PREF="shortcut_vessel";
    private LinearLayout root;
    private final Handler main=new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private View overlay;
    private boolean awaiting=false, stopped=false;
    private final Runnable showTask=this::showOverlay;
    private final Runnable expireTask=this::hideOverlay;
    private final Runnable callTask=()->{
        sendBroadcast(new Intent("com.jeffry.shortcutlauncher.CALL").setPackage("com.llamalab.automate"));
    };
    public static boolean permitted(String pkg){return "com.whatsapp".equals(pkg)||"com.whatsapp.w4b".equals(pkg);}
    static void store(Context context,ShortcutInfo info){
        context.getSharedPreferences(PREF,MODE_PRIVATE).edit()
           .putString("pkg",info.getPackage()).putString("id",info.getId())
           .putString("name",info.getShortLabel()==null?"Shortcut WhatsApp":info.getShortLabel().toString()).commit();
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);}
    @Override public void onResume(){super.onResume();stopped=false;hideOverlay();main.removeCallbacks(callTask);render();}
    @Override protected void onStop(){super.onStop();stopped=true;}
    @Override protected void onDestroy(){hideOverlay();main.removeCallbacks(callTask);super.onDestroy();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void render(){
        ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(20),dp(16),dp(20));root.setBackgroundColor(Color.rgb(238,246,243));scroll.addView(root);
        TextView title=new TextView(this);title.setText("Shortcut Launcher Overlay");title.setTextColor(Color.rgb(20,63,48));title.setTextSize(24);title.setTypeface(null,android.graphics.Typeface.BOLD);root.addView(title);
        LauncherApps apps=getSystemService(LauncherApps.class);
        boolean host=apps!=null&&apps.hasShortcutHostPermission();
        TextView status=new TextView(this);status.setText((host?"Launcher aktif":"Belum menjadi launcher utama")+"\nTampil di atas aplikasi: "+(Settings.canDrawOverlays(this)?"Diizinkan":"Belum diizinkan"));status.setTextSize(16);status.setPadding(0,dp(12),0,dp(12));root.addView(status);
        SharedPreferences p=getSharedPreferences(PREF,MODE_PRIVATE);
        String pkg=p.getString("pkg",""),id=p.getString("id",""),name=p.getString("name","");
        if(permitted(pkg)&&!id.isEmpty()){
            Button large=new Button(this);large.setAllCaps(false);large.setText(name);large.setTextSize(28);large.setTextColor(Color.WHITE);
            GradientDrawable bg=new GradientDrawable();bg.setColor(Color.rgb(26,116,72));bg.setCornerRadius(dp(18));large.setBackground(bg);
            root.addView(large,new LinearLayout.LayoutParams(-1,dp(156)));
            large.setOnClickListener(v->{
                try{
                    if(!apps.hasShortcutHostPermission())throw new SecurityException("Jadikan launcher utama dulu.");
                    if(!Settings.canDrawOverlays(this)){allowOverlay();return;}
                    hideOverlay();
                    apps.startShortcut(pkg,id,null,null,android.os.Process.myUserHandle());
                    awaiting=true;main.postDelayed(showTask,1000);
                }
                catch(RuntimeException e){Toast.makeText(this,"Shortcut gagal: "+e.getClass().getSimpleName()+". Tambahkan ulang dari WhatsApp.",Toast.LENGTH_LONG).show();}
            });
        }else{
            TextView empty=new TextView(this);empty.setText("Belum ada shortcut.\nBuka WhatsApp, masuk chat, lalu pilih More > Add shortcut.");empty.setTextSize(21);empty.setPadding(0,dp(24),0,dp(24));root.addView(empty);
        }
        add("Izinkan tombol mengambang",this::allowOverlay);
        add("Pilih / ganti launcher utama",()->{
            try{startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));}catch(RuntimeException e){startActivity(new Intent(Settings.ACTION_SETTINGS));}
        });
        add("Buka WhatsApp",()->open("com.whatsapp"));add("Buka WhatsApp Business",()->open("com.whatsapp.w4b"));
        add("Pengaturan HP",()->startActivity(new Intent(Settings.ACTION_SETTINGS)));
        TextView note=new TextView(this);note.setText("Versi tes: 1 slot shortcut asli. Jalankan flow Broadcast receive Automate terlebih dahulu. Tambahkan ulang shortcut dari WhatsApp. Tombol muncul setelah shortcut membuka layar; periksa chat sebelum menekan. Home atau Batal untuk menutup tombol. Tidak menelepon otomatis.");note.setTextSize(14);note.setPadding(0,dp(16),0,0);root.addView(note);
        setContentView(scroll);
    }
    private void allowOverlay(){
        try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
        catch(RuntimeException e){startActivity(new Intent(Settings.ACTION_SETTINGS));}
    }
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private void hideOverlay(){
        awaiting=false;main.removeCallbacks(showTask);main.removeCallbacks(expireTask);
        if(overlay!=null){
            try{wm.removeViewImmediate(overlay);}catch(RuntimeException ignored){}
            overlay=null;
        }
    }
    private void showOverlay(){
        if(!awaiting||!stopped||!Settings.canDrawOverlays(this)){hideOverlay();return;}
        awaiting=false;
        try{
            Context ctx=getApplicationContext();
            wm=(WindowManager)ctx.getSystemService(Context.WINDOW_SERVICE);
            LinearLayout panel=new LinearLayout(ctx);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(10),dp(10),dp(10),dp(8));
            panel.setBackground(shape(Color.rgb(248,252,249),20));panel.setElevation(dp(8));
            Button call=new Button(ctx);call.setAllCaps(false);call.setText("TELEPON");call.setTextSize(30);call.setTypeface(null,android.graphics.Typeface.BOLD);call.setTextColor(Color.WHITE);call.setBackground(shape(Color.rgb(21,120,67),14));
            panel.addView(call,new LinearLayout.LayoutParams(-1,dp(120)));
            Button cancel=new Button(ctx);cancel.setAllCaps(false);cancel.setText("Batal");cancel.setTextSize(18);cancel.setTextColor(Color.rgb(20,63,48));panel.addView(cancel,new LinearLayout.LayoutParams(-1,dp(52)));
            call.setOnClickListener(v->{if(overlay==null)return;hideOverlay();main.removeCallbacks(callTask);main.postDelayed(callTask,400);});
            cancel.setOnClickListener(v->hideOverlay());
            int width=Math.min(dp(284),getResources().getDisplayMetrics().widthPixels-dp(32));
            WindowManager.LayoutParams lp=new WindowManager.LayoutParams(width,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
            lp.gravity=Gravity.CENTER;
            wm.addView(panel,lp);overlay=panel;main.postDelayed(expireTask,30000);
        }catch(RuntimeException e){hideOverlay();Toast.makeText(this,"Tombol mengambang gagal: "+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show();}
    }
    private void add(String label,Runnable run){Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setOnClickListener(v->run.run());root.addView(b);}
    private void open(String pkg){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null)startActivity(i);else Toast.makeText(this,"Aplikasi belum terpasang.",Toast.LENGTH_SHORT).show();}
}
