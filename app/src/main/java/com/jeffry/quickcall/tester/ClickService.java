package com.jeffry.quickcall.tester;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.*;

public class ClickService extends AccessibilityService {
    private static ClickService live;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Runnable tick=this::inspect;
    private String pkg,title;
    private long expires;
    private boolean autoOff;
    private boolean sawHomeOrOther;
    private String last="Menunggu shortcut.", details="Belum ada";
    static boolean ready(){return live!=null;}
    static boolean arm(String pkg,String title,boolean autoOff){
        ClickService s=live; if(s==null)return false;
        s.clear();
        s.pkg=pkg;s.title=norm(title);s.autoOff=autoOff;s.expires=SystemClock.elapsedRealtime()+25000;
        s.sawHomeOrOther=true;s.last="Menunggu shortcut WhatsApp.";s.details="Belum ada";s.store();
        s.main.postDelayed(s.tick,450);return true;
    }
    static boolean turnOff(){
        ClickService s=live;if(s==null)return false;
        s.clear(); live=null; s.disableSelf();return true;
    }
    static void cancelRequest(){
        if(live!=null&&live.pkg!=null)live.finish("Tes dibatalkan.");
    }
    @Override protected void onServiceConnected(){super.onServiceConnected();live=this;}
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { /* polling is bounded; no background event processing */ }
    @Override public void onInterrupt(){clear();}
    @Override public void onDestroy(){clear();if(live==this)live=null;super.onDestroy();}
    private void clear(){main.removeCallbacks(tick);pkg=null;title=null;expires=0;}
    private void store(){getSharedPreferences("result",MODE_PRIVATE).edit().putString("status",last).putString("details",details).apply();}
    private void finish(String s){boolean off=autoOff;clear();last=s;store();Toast.makeText(this,s,Toast.LENGTH_LONG).show();if(off){live=null;disableSelf();}}
    private static String norm(CharSequence s){return s==null?"":s.toString().trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
    private static void walk(AccessibilityNodeInfo n,List<AccessibilityNodeInfo> nodes){
        if(n==null||nodes.size()>=500)return; nodes.add(n);
        for(int i=0;i<n.getChildCount()&&nodes.size()<500;i++)walk(n.getChild(i),nodes);
    }
    private boolean voice(AccessibilityNodeInfo n) {
        String d=norm(n.getContentDescription()),t=norm(n.getText()),id=norm(n.getViewIdResourceName());
        List<String> labels=Arrays.asList("voice call","audio call","panggilan suara","panggilan audio","telepon suara","call voice","voice call contact");
        return labels.contains(d)||labels.contains(t)||id.endsWith("/voice_call_btn")||id.endsWith("/voice_call_button")||id.endsWith("/voice_call");
    }
    private AccessibilityNodeInfo clickable(AccessibilityNodeInfo n){
        if(n.isClickable()&&n.isEnabled())return n;
        AccessibilityNodeInfo p=n.getParent();
        if(p!=null&&p.isClickable()&&p.isEnabled()){
            Rect a=new Rect(),b=new Rect();n.getBoundsInScreen(a);p.getBoundsInScreen(b);
            float density=getResources().getDisplayMetrics().density;
            if(b.width()<=a.width()+72*density&&b.height()<=a.height()+56*density)return p;
        }
        return null;
    }
    private void inspect(){
        if(pkg==null)return;
        if(SystemClock.elapsedRealtime()>=expires){finish("Gagal: "+last);return;}
        try{
            AccessibilityNodeInfo root=getRootInActiveWindow();
            if(root==null||root.getPackageName()==null){main.postDelayed(tick,350);return;}
            if(!pkg.contentEquals(root.getPackageName())){
                sawHomeOrOther=true; last="Menunggu WhatsApp.";main.postDelayed(tick,350);return;
            }
            if(!sawHomeOrOther){last="Menunggu perpindahan dari aplikasi tester.";main.postDelayed(tick,350);return;}
            Rect screen=new Rect();root.getBoundsInScreen(screen);
            float density=getResources().getDisplayMetrics().density;
            if(screen.height()<=0||screen.width()<=0){main.postDelayed(tick,350);return;}
            List<AccessibilityNodeInfo> nodes=new ArrayList<>();walk(root,nodes);
            ArrayList<Rect> names=new ArrayList<>();
            LinkedHashSet<AccessibilityNodeInfo> buttons=new LinkedHashSet<>();
            LinkedHashSet<String> observed=new LinkedHashSet<>();
            for(AccessibilityNodeInfo n:nodes){
                if(!n.isVisibleToUser())continue;
                Rect r=new Rect();n.getBoundsInScreen(r);
                if(r.isEmpty()||r.centerY()>screen.top+Math.min(screen.height()*.25f,180*density))continue;
                String d=norm(n.getContentDescription()),t=norm(n.getText()),id=norm(n.getViewIdResourceName());
                if(title.equals(t)||title.equals(d))names.add(r);
                if(voice(n)){AccessibilityNodeInfo c=clickable(n);if(c!=null)buttons.add(c);}
                // Diagnostics only capture known call-related toolbar labels and resource IDs, not message content.
                if((d.equals("call")||d.equals("panggilan")||d.equals("telepon")||d.equals("video call")||d.equals("panggilan video")||voice(n)||id.contains("call_btn")||id.contains("call_button")||id.contains("voice_call"))&& observed.size()<10){
                    String safeLabel=(d.equals("call")||d.equals("panggilan")||d.equals("telepon")||d.equals("video call")||d.equals("panggilan video")||voice(n))?d:"";
                    observed.add((id.isEmpty()?"(tanpa ID)":id)+(safeLabel.isEmpty()?"":" | "+safeLabel));
                }
            }
            details=observed.isEmpty()?"Tidak ada elemen tombol panggilan yang dikenali.":String.join("\n",observed);
            if(names.isEmpty())last="WhatsApp terbuka, judul kontak belum cocok.";
            else if(buttons.isEmpty())last="Judul kontak cocok, tombol voice call belum dikenali.";
            else{
                ArrayList<AccessibilityNodeInfo> verified=new ArrayList<>();
                for(AccessibilityNodeInfo b:buttons){Rect r=new Rect();b.getBoundsInScreen(r);
                    for(Rect n:names)if(n.centerX()<r.centerX()&&Math.abs(n.centerY()-r.centerY())<60*density){verified.add(b);break;}}
                if(verified.size()==1){
                    AccessibilityNodeInfo b=verified.get(0);
                    clear(); boolean accepted=false;
                    try{accepted=b.performAction(AccessibilityNodeInfo.ACTION_CLICK);}catch(RuntimeException ignored){}
                    finish(accepted?"Klik Voice Call diterima. Periksa apakah panggilan benar-benar mulai.":"Tombol ditemukan tetapi klik ditolak.");
                    return;
                }
                last="Judul cocok, tetapi tombol suara pada toolbar tidak dapat dipastikan.";
            }
            store();
        }catch(RuntimeException ex){last="Tidak bisa membaca layar WhatsApp.";}
        main.postDelayed(tick,350);
    }
}
