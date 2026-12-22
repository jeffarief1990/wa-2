package com.jeffry.quickcall.intenttest;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int NOTICE=402;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private Spinner contacts;
    private TextView status;
    private List<CallEngine.Target> targets=new ArrayList<>();
    private Runnable scheduled;
    private PendingIntent noticeCall;
    private boolean armed=false, left=false;
    private NotificationManager nm;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("calltest","Tes panggilan",NotificationManager.IMPORTANCE_DEFAULT));
        ScrollView scroll=new ScrollView(this);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(24,24,24,24);scroll.addView(root);
        root.addView(label("WA Intent Tester",26));
        root.addView(label("Tanpa Accessibility Service. Pilih kontak, lalu gunakan shortcut WhatsApp asli.",16));
        root.addView(button("Izinkan kontak & telepon / muat ulang",this::permissions));
        contacts=new Spinner(this);root.addView(contacts);
        status=label("Pilih kontak untuk menguji Voice Call Intent.",16);root.addView(status);
        root.addView(button("TES A — setelah buka chat (notifikasi)",()->confirm(false)));
        root.addView(button("TES B — otomatis setelah 10 detik",()->confirm(true)));
        root.addView(button("Batalkan tes",()->cancel("Tes dibatalkan.")));
        root.addView(label("A: buka shortcut asli kontak, lalu tarik notifikasi dan tekan tes panggilan. B: buka shortcut asli sebelum 10 detik; aplikasi akan mengirim satu Intent untuk kontak terpilih. B tidak dapat memeriksa halaman chat dan mungkin ditolak Android. Tes dapat benar-benar memulai panggilan.",15));
        setContentView(scroll);load();
    }
    private TextView label(String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(Color.rgb(16,62,74));v.setPadding(8,12,8,12);return v;}
    private Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());return b;}
    private boolean allowed(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED;}
    private void permissions(){List<String> p=new ArrayList<>();if(!allowed(Manifest.permission.READ_CONTACTS))p.add(Manifest.permission.READ_CONTACTS);if(!allowed(Manifest.permission.CALL_PHONE))p.add(Manifest.permission.CALL_PHONE);if(Build.VERSION.SDK_INT>=33&&!allowed(Manifest.permission.POST_NOTIFICATIONS))p.add(Manifest.permission.POST_NOTIFICATIONS);if(p.isEmpty())load();else requestPermissions(p.toArray(new String[0]),1);}
    @Override public void onRequestPermissionsResult(int a,String[] p,int[] g){super.onRequestPermissionsResult(a,p,g);load();}
    private void load(){
        targets.clear();List<String> names=new ArrayList<>();
        if(allowed(Manifest.permission.READ_CONTACTS)){
            try{targets=CallEngine.contacts(this);for(CallEngine.Target t:targets)names.add(t.description()+" · "+t.address);status.setText(targets.isEmpty()?"Tidak ada entri Voice Call WhatsApp di kontak Android.":"Ditemukan "+targets.size()+" entri Voice Call.");}
            catch(RuntimeException e){status.setText("Gagal membaca kontak: "+e.getClass().getSimpleName());}
        }else status.setText("Izinkan kontak untuk memuat daftar.");
        ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names);contacts.setAdapter(a);
    }
    private void confirm(boolean timer){
        if(!allowed(Manifest.permission.READ_CONTACTS)||!allowed(Manifest.permission.CALL_PHONE)){permissions();return;}
        int i=contacts.getSelectedItemPosition();if(i<0||i>=targets.size()){status.setText("Pilih kontak dulu.");return;}
        if(!timer&&!nm.areNotificationsEnabled()){status.setText("Izinkan notifikasi untuk Tes A.");permissions();return;}
        CallEngine.Target t=targets.get(i);
        new AlertDialog.Builder(this).setTitle("Tes panggilan "+t.name+"?").setMessage(timer?"Dalam 10 detik, Intent akan dikirim ke kontak ini walaupun chat belum terbuka. Segera tekan shortcut asli kontak ini.":"Buka shortcut asli kontak ini. Setelah chat benar, tarik notifikasi WA Intent Tester dan ketuk notifikasi sekali.").setPositiveButton("Mulai",(d,w)->arm(t,timer)).setNegativeButton("Batal",null).show();
    }
    private Intent make(CallEngine.Target selected){
        CallEngine.Target current=CallEngine.fresh(this,selected);
        ComponentName component=CallEngine.handler(this,current);
        if(component==null)throw new IllegalStateException("Handler Voice Call tidak ditemukan.");
        return CallEngine.callIntent(current).setComponent(component);
    }
    private void arm(CallEngine.Target t,boolean timer){
        cancel("");left=false;
        try{
            Intent intent=make(t);
            status.setText("Handler: "+intent.getComponent().getClassName()+"\n"+(timer?"Menunggu 10 detik.":"Notifikasi disiapkan."));
            armed=true;
            if(timer){
                scheduled=()->{
                    scheduled=null;if(!armed)return;armed=false;
                    try{Intent call=make(t);startActivity(call);status.setText("Intent dikirim. Belum tentu diterima WhatsApp; periksa apakah panggilan benar-benar mulai.");}
                    catch(RuntimeException e){status.setText("Intent gagal: "+e.getMessage());}
                };
                handler.postDelayed(scheduled,10000);
            }else{
                noticeCall=PendingIntent.getActivity(this,NOTICE,intent,PendingIntent.FLAG_ONE_SHOT|PendingIntent.FLAG_CANCEL_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                Notification n=new Notification.Builder(this,"calltest").setSmallIcon(android.R.drawable.ic_menu_call).setContentTitle("Tes Voice Call")
                    .setContentText("Ketuk setelah chat "+t.name+" terbuka").setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(noticeCall).setAutoCancel(true).setTimeoutAfter(60000).build();
                nm.notify(NOTICE,n);
                scheduled=()->cancel("Tes notifikasi berakhir.");
                handler.postDelayed(scheduled,60000);
            }
            startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }catch(RuntimeException e){cancel("Tidak dapat memulai: "+e.getMessage());}
    }
    private void cancel(String msg){
        armed=false;if(scheduled!=null)handler.removeCallbacks(scheduled);scheduled=null;
        if(noticeCall!=null){noticeCall.cancel();noticeCall=null;}if(nm!=null)nm.cancel(NOTICE);
        if(status!=null&&!msg.isEmpty())status.setText(msg);
    }
    @Override protected void onStop(){super.onStop();if(armed)left=true;}
    @Override protected void onResume(){super.onResume();if(left&&armed)cancel("Tes dibatalkan saat kembali ke aplikasi.");}
    @Override protected void onDestroy(){cancel("");super.onDestroy();}
}
