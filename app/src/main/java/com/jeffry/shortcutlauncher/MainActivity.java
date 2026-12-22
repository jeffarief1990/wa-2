package com.jeffry.shortcutlauncher;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    static final String PREF="shortcut_vessel";
    static final int COUNT=6;
    private static final int BG=0xfff4f7f5, INK=0xff17382c, GREEN=0xff177743, MUTED=0xff62756a, LINE=0xffdce6df;
    private static final String PREPARE="com.jeffry.shortcutlauncher.PREPARE";
    private final Handler main=new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private LinearLayout root;
    private boolean admin=false,awaiting=false,paused=false,photoPending=false,holdActive=false;
    private int photoSlot=-1,probes=0;
    private long lastLaunch=-20000;
    private AlertDialog pinDialog;
    private final Runnable probe=new Runnable(){
        @Override public void run(){
            if(!awaiting||!paused)return;
            if(probes++>=12){awaiting=false;log("Sinyal PREPARE selesai; hasil panggilan lihat log Automate.");return;}
            sendBroadcast(new Intent(PREPARE).setPackage("com.llamalab.automate"));
            if(probes==1)log("PREPARE dikirim");
            main.postDelayed(this,650);
        }
    };
    private final Runnable openPin=()->{if(holdActive&&!admin){holdActive=false;showPin();}};
    private BroadcastReceiver screenOff=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){cancelProbe();closePin();admin=false;main.removeCallbacks(openPin);}};
    static boolean permitted(String pkg){return "com.whatsapp".equals(pkg)||"com.whatsapp.w4b".equals(pkg);}
    static String key(int i,String k){return "slot"+i+"_"+k;}
    static boolean occupied(SharedPreferences p,int i){return permitted(p.getString(key(i,"pkg"),""))&&!p.getString(key(i,"id"),"").isEmpty();}
    static String name(SharedPreferences p,int i){return p.getString(key(i,"name"),"Kontak "+(i+1));}
    static void store(Context c,int i,ShortcutInfo info){
        SharedPreferences p=c.getSharedPreferences(PREF,MODE_PRIVATE);
        String label=info.getShortLabel()==null?"Shortcut WhatsApp":info.getShortLabel().toString();
        SharedPreferences.Editor e=p.edit();
        if(!info.getId().equals(p.getString(key(i,"id"),""))||!info.getPackage().equals(p.getString(key(i,"pkg"),""))){
            String old=p.getString(key(i,"photo"),"");if(!old.isEmpty())c.deleteFile(old);e.remove(key(i,"photo"));
        }
        e.putString(key(i,"pkg"),info.getPackage()).putString(key(i,"id"),info.getId())
            .putString(key(i,"original"),label).putString(key(i,"name"),label).commit();
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);prefs=getSharedPreferences(PREF,MODE_PRIVATE);
        if(!occupied(prefs,0)&&permitted(prefs.getString("pkg",""))&&!prefs.getString("id","").isEmpty()){
            prefs.edit().putString(key(0,"pkg"),prefs.getString("pkg","")).putString(key(0,"id"),prefs.getString("id",""))
                .putString(key(0,"name"),prefs.getString("name","Kontak")).putString(key(0,"original"),prefs.getString("name","Kontak")).remove("pkg").remove("id").remove("name").apply();
        }
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(screenOff,new IntentFilter(Intent.ACTION_SCREEN_OFF),Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(screenOff,new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }
    @Override protected void onResume(){super.onResume();paused=false;cancelProbe();if(!photoPending)render();}
    @Override protected void onPause(){super.onPause();paused=true;holdActive=false;main.removeCallbacks(openPin);closePin();if(awaiting){main.removeCallbacks(probe);main.postDelayed(probe,350);}if(!photoPending)admin=false;}
    @Override protected void onDestroy(){cancelProbe();main.removeCallbacks(openPin);closePin();unregisterReceiver(screenOff);super.onDestroy();}
    @Override public void onBackPressed(){if(admin){admin=false;render();}else if(pinDialog!=null)closePin();else render();}
    private void cancelProbe(){awaiting=false;main.removeCallbacks(probe);}
    private void log(String s){
        String old=prefs.getString("log","");
        String stamp=new SimpleDateFormat("HH:mm:ss",Locale.getDefault()).format(new Date());
        String line=stamp+" "+s+"\n"+old;
        if(line.length()>8000)line=line.substring(0,8000);
        prefs.edit().putString("log",line).apply();
        android.util.Log.i("EasyCallLauncher",s);
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    private TextView text(String s,int sp,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void gap(LinearLayout l,int h){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}
    private Button button(String label,boolean green,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextSize(16);b.setTextColor(green?Color.WHITE:INK);b.setBackground(bg(green?GREEN:Color.WHITE,12,green?0:LINE));b.setPadding(dp(10),dp(8),dp(10),dp(8));b.setOnClickListener(v->action.run());return b;}
    private void addButton(LinearLayout l,String label,boolean green,Runnable action){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(52));p.topMargin=dp(8);l.addView(button(label,green,action),p);}
    private boolean launcherActive(){LauncherApps a=getSystemService(LauncherApps.class);return a!=null&&a.hasShortcutHostPermission();}
    private boolean automateInstalled(){try{getPackageManager().getPackageInfo("com.llamalab.automate",0);return true;}catch(Exception e){return false;}}
    private void render(){if(admin)renderSettings();else renderHome();}
    private void base(boolean scrollable){
        root=vertical();root.setPadding(dp(12),dp(10),dp(12),dp(12));root.setBackgroundColor(BG);
        if(scrollable){ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);scroll.addView(root);setContentView(scroll);}else setContentView(root);
    }
    private void renderHome(){
        base(true);
        LinearLayout top=horizontal(); TextView status=text(!launcherActive()?"● Launcher belum aktif":(!automateInstalled()?"● Automate belum terpasang":"● Launcher aktif"),13,launcherActive()&&automateInstalled()?GREEN:0xffa44428,true);
        top.addView(status,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout gear=vertical();gear.setGravity(Gravity.CENTER);gear.setPadding(dp(6),0,dp(6),0);
        TextView icon=text("⚙",27,INK,true);icon.setGravity(Gravity.CENTER);gear.addView(icon);
        TextView hint=text("Tekan 3 detik",11,MUTED,false);hint.setGravity(Gravity.CENTER);gear.addView(hint);
        gear.setContentDescription("Pengaturan, tekan tahan tiga detik");gear.setOnTouchListener((v,event)->{
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN:holdActive=true;main.postDelayed(openPin,3000);return true;
                case MotionEvent.ACTION_MOVE:if(event.getX()<0||event.getY()<0||event.getX()>v.getWidth()||event.getY()>v.getHeight()){holdActive=false;main.removeCallbacks(openPin);}return true;
                case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:holdActive=false;main.removeCallbacks(openPin);return true;
            }return true;
        });
        top.addView(gear,new LinearLayout.LayoutParams(dp(90),dp(58)));root.addView(top);gap(root,8);
        ArrayList<Integer> shown=new ArrayList<>();
        for(int i=0;i<COUNT;i++)if(occupied(prefs,i))shown.add(i);
        if(shown.isEmpty()){TextView t=text("Belum ada shortcut. Tekan gear 3 detik untuk mulai.",20,MUTED,false);t.setPadding(dp(8),dp(24),dp(8),0);root.addView(t);return;}
        int available=(int)(getResources().getDisplayMetrics().heightPixels/getResources().getDisplayMetrics().density)-142;
        int medium=Math.max(105,Math.min(157,(available-24)/3));
        for(int j=0;j<shown.size();){
            int idx=shown.get(j++);String size=prefs.getString(key(idx,"size"),"Sedang");
            LinearLayout row=horizontal();row.setGravity(Gravity.TOP);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.bottomMargin=dp(9);
            if(size.equals("Besar")){row.addView(tile(idx,Math.max(168,medium+22)),new LinearLayout.LayoutParams(-1,dp(Math.max(168,medium+22))));}
            else{
                int h=size.equals("Kecil")?Math.max(88,medium-25):medium;
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(h),1);p.rightMargin=dp(4);row.addView(tile(idx,h),p);
                if(j<shown.size()&&!prefs.getString(key(shown.get(j),"size"),"Sedang").equals("Besar")){
                    int second=shown.get(j++);int h2=prefs.getString(key(second,"size"),"Sedang").equals("Kecil")?Math.max(88,medium-25):medium;
                    LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,dp(h2),1);q.leftMargin=dp(4);row.addView(tile(second,h2),q);
                }else row.addView(new View(this),new LinearLayout.LayoutParams(0,dp(h),1));
            }root.addView(row,rp);
        }
    }
    private View tile(int idx,int height){
        LinearLayout card=vertical();card.setGravity(Gravity.CENTER);card.setPadding(dp(6),dp(5),dp(6),dp(5));card.setBackground(bg(Color.WHITE,18,LINE));
        int imageDp=Math.max(36,Math.min(82,height-65));ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(bg(0xffe2eee6,12,0));iv.setClipToOutline(true);
        Bitmap photo=getPhoto(idx);
        if(photo!=null)iv.setImageBitmap(photo);else{iv.setImageDrawable(new AvatarDrawable());iv.setScaleType(ImageView.ScaleType.FIT_CENTER);}
        card.addView(iv,new LinearLayout.LayoutParams(dp(imageDp),dp(imageDp)));
        TextView t=text(name(prefs,idx),height<100?18:22,INK,true);t.setGravity(Gravity.CENTER);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);card.addView(t);
        TextView phone=text("☎",17,GREEN,true);phone.setGravity(Gravity.CENTER);card.addView(phone);card.setContentDescription("Telepon "+name(prefs,idx));card.setOnClickListener(v->launch(idx));return card;
    }
    private class AvatarDrawable extends Drawable{
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        @Override public void draw(Canvas c){Rect b=getBounds();float x=b.exactCenterX(),y=b.exactCenterY(),r=Math.min(b.width(),b.height());p.setColor(GREEN);c.drawCircle(x,y-r*.17f,r*.15f,p);c.drawRoundRect(x-r*.28f,y+r*.04f,x+r*.28f,y+r*.32f,r*.13f,r*.13f,p);}
        @Override public void setAlpha(int a){p.setAlpha(a);}
        @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    private Bitmap getPhoto(int i){String file=prefs.getString(key(i,"photo"),"");return file.isEmpty()?null:BitmapFactory.decodeFile(new File(getFilesDir(),file).getAbsolutePath());}
    private void launch(int i){
        if(!launcherActive()){Toast.makeText(this,"Jadikan launcher utama dulu.",Toast.LENGTH_SHORT).show();return;}
        if(!automateInstalled()){Toast.makeText(this,"Automate belum terpasang.",Toast.LENGTH_LONG).show();return;}
        long now=SystemClock.elapsedRealtime();if(now-lastLaunch<10000){Toast.makeText(this,"Tunggu sebentar sebelum menelepon lagi.",Toast.LENGTH_SHORT).show();return;}
        LauncherApps a=getSystemService(LauncherApps.class);
        try{
            cancelProbe();lastLaunch=now;awaiting=true;probes=0;log("Shortcut ditekan (slot "+(i+1)+")");
            a.startShortcut(prefs.getString(key(i,"pkg"),""),prefs.getString(key(i,"id"),""),null,null,android.os.Process.myUserHandle());
            main.postDelayed(()->{if(awaiting&&!paused){cancelProbe();log("Shortcut tidak membuka layar lain.");}},2500);
        }catch(RuntimeException e){cancelProbe();lastLaunch=-20000;log("Shortcut gagal: "+e.getClass().getSimpleName());Toast.makeText(this,"Shortcut gagal. Tambahkan ulang dari WhatsApp.",Toast.LENGTH_LONG).show();}
    }
    private void closePin(){if(pinDialog!=null){AlertDialog d=pinDialog;pinDialog=null;View f=d.getCurrentFocus();if(f!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(f.getWindowToken(),0);d.dismiss();}}
    private void showPin(){
        if(pinDialog!=null)return;
        String pin=prefs.getString("pin","1234");
        LinearLayout content=vertical();content.setPadding(dp(22),dp(8),dp(22),dp(6));
        content.addView(text("PIN: "+pin,22,INK,true));TextView countdown=text("Waktu tersisa: 10 detik",15,MUTED,false);content.addView(countdown);
        EditText input=new EditText(this);input.setHint("Masukkan 4 angka");input.setInputType(InputType.TYPE_CLASS_NUMBER);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});content.addView(input);
        content.setFocusableInTouchMode(true);content.requestFocus();
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Buka pengaturan").setView(content).setNegativeButton("BATAL",(v,w)->closePin()).setPositiveButton("OK",null).create();
        pinDialog=d;d.setOnDismissListener(v->{if(pinDialog==d)pinDialog=null;});
        d.show();d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);
        long deadline=SystemClock.elapsedRealtime()+10000;
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{if(SystemClock.elapsedRealtime()>=deadline){closePin();return;}
            if(pin.equals(input.getText().toString())){closePin();admin=true;renderSettings();}else input.setError("PIN tidak sesuai");});
        main.post(new Runnable(){public void run(){if(pinDialog!=d)return;long remaining=deadline-SystemClock.elapsedRealtime();if(remaining<=0){closePin();return;}countdown.setText("Waktu tersisa: "+((remaining+999)/1000)+" detik");main.postDelayed(this,200);}});
    }
    private void renderSettings(){
        base(true);root.addView(text("Pengaturan",26,INK,true));gap(root,4);root.addView(text("Edit kontak dan susun posisi. Halaman utama terkunci.",14,MUTED,false));
        addButton(root,"✓ Selesai — kembali ke launcher",true,()->{admin=false;renderHome();});gap(root,8);
        for(int i=0;i<COUNT;i++){
            final int idx=i;LinearLayout row=horizontal();row.setBackground(bg(Color.WHITE,12,LINE));row.setPadding(dp(8),dp(6),dp(8),dp(6));
            TextView handle=text("⠿",27,MUTED,true);handle.setContentDescription("Tahan untuk memindahkan posisi");
            handle.setOnLongClickListener(v->v.startDragAndDrop(ClipData.newPlainText("slot",String.valueOf(idx)),new View.DragShadowBuilder(v),idx,0));
            row.addView(handle,new LinearLayout.LayoutParams(dp(34),dp(48)));
            LinearLayout info=vertical();info.addView(text(occupied(prefs,i)?name(prefs,i):"Slot kosong",18,INK,true));info.addView(text("Slot "+(i+1)+" · "+prefs.getString(key(i,"size"),"Sedang"),12,MUTED,false));row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            Button up=button("↑",false,()->swap(idx,idx-1));up.setEnabled(i>0);row.addView(up,new LinearLayout.LayoutParams(dp(42),dp(46)));
            Button down=button("↓",false,()->swap(idx,idx+1));down.setEnabled(i<COUNT-1);row.addView(down,new LinearLayout.LayoutParams(dp(42),dp(46)));
            Button edit=button(occupied(prefs,i)?"Edit":"Tambah",false,()->editSlot(idx));row.addView(edit,new LinearLayout.LayoutParams(dp(78),dp(46)));
            row.setOnDragListener((v,event)->{
                if(event.getAction()==DragEvent.ACTION_DRAG_STARTED)return event.getLocalState() instanceof Integer;
                if(event.getAction()==DragEvent.ACTION_DRAG_ENTERED){row.setBackground(bg(0xffd7efdf,12,GREEN));return true;}
                if(event.getAction()==DragEvent.ACTION_DRAG_EXITED||event.getAction()==DragEvent.ACTION_DRAG_ENDED){row.setBackground(bg(Color.WHITE,12,LINE));return true;}
                if(event.getAction()==DragEvent.ACTION_DROP&&event.getLocalState() instanceof Integer){swap((Integer)event.getLocalState(),idx);return true;}return true;
            });
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.bottomMargin=dp(6);root.addView(row,rp);
        }
        gap(root,5);root.addView(text("Status sistem",19,INK,true));
        root.addView(text("Launcher: "+(launcherActive()?"aktif":"belum aktif")+"\nAutomate: "+(automateInstalled()?"terpasang — status flow belum terverifikasi":"belum terpasang")+"\nJalankan Flow 2, 3 dan 4. Izin floating tidak diperlukan.",14,MUTED,false));
        addButton(root,"Buka Automate",false,()->openApp("com.llamalab.automate"));
        addButton(root,"Ubah PIN",false,this::changePin);
        addButton(root,"Buka aplikasi lain",false,this::appList);
        addButton(root,"Diagnostik / log",false,this::showLog);
        addButton(root,"Pengaturan HP",false,()->startActivity(new Intent(Settings.ACTION_SETTINGS)));
        addButton(root,"Keluar launcher / pilih launcher utama",false,()->new AlertDialog.Builder(this).setTitle("Ganti launcher utama?").setMessage("Pilih launcher bawaan HP di pengaturan Android. Launcher ini tidak akan dihapus.").setNegativeButton("Batal",null).setPositiveButton("Buka pengaturan",(d,w)->homeSettings()).show());
        gap(root,8);root.addView(text("Versi 0.4 • Satu tekan untuk menelepon",12,MUTED,false));
    }
    private void swap(int a,int b){if(a==b||a<0||b<0||a>=COUNT||b>=COUNT)return;SharedPreferences.Editor e=prefs.edit();for(String k:new String[]{"pkg","id","name","original","size","photo"}){String x=prefs.getString(key(a,k),null),y=prefs.getString(key(b,k),null);if(y==null)e.remove(key(a,k));else e.putString(key(a,k),y);if(x==null)e.remove(key(b,k));else e.putString(key(b,k),x);}e.apply();renderSettings();}
    private void editSlot(int i){
        if(!occupied(prefs,i)){new AlertDialog.Builder(this).setTitle("Tambah shortcut WhatsApp").setMessage("Buka chat kontak di WhatsApp, tekan ⋮ > More > Add shortcut. Pilih slot "+(i+1)+" saat launcher meminta tempat shortcut. Pastikan launcher ini menjadi launcher utama.").setNeutralButton("Batal",null).setNegativeButton("WhatsApp",(d,w)->openApp("com.whatsapp")).setPositiveButton("WhatsApp Business",(d,w)->openApp("com.whatsapp.w4b")).show();return;}
        LinearLayout l=vertical();l.setPadding(dp(16),dp(4),dp(16),dp(8));l.addView(text("Shortcut asli: "+prefs.getString(key(i,"original"),""),14,MUTED,false));
        EditText n=new EditText(this);n.setSingleLine(true);n.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});n.setText(name(prefs,i));n.setHint("Nama tombol");l.addView(n);
        l.addView(text("Ukuran tombol",14,MUTED,true));Spinner sizes=new Spinner(this);String[] opts={"Kecil","Sedang","Besar"};ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,opts);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);sizes.setAdapter(adapter);sizes.setSelection(Arrays.asList(opts).indexOf(prefs.getString(key(i,"size"),"Sedang")));l.addView(sizes);
        Runnable save=()->{String val=n.getText().toString().trim();if(val.isEmpty())val=prefs.getString(key(i,"original"),"Kontak");prefs.edit().putString(key(i,"name"),val).putString(key(i,"size"),opts[sizes.getSelectedItemPosition()]).apply();};
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Edit slot "+(i+1)).setView(l).setNegativeButton("Batal",null).setPositiveButton("Simpan",(x,w)->{save.run();renderSettings();}).create();
        addButton(l,"Pilih foto",false,()->{save.run();d.dismiss();pickPhoto(i);});
        addButton(l,"Hapus foto",false,()->{save.run();deletePhoto(i);d.dismiss();renderSettings();});
        addButton(l,"Hapus shortcut",false,()->{d.dismiss();new AlertDialog.Builder(this).setTitle("Kosongkan slot ini?").setMessage("Chat WhatsApp tetap aman.").setNegativeButton("Batal",null).setPositiveButton("Hapus",(x,w)->{deletePhoto(i);SharedPreferences.Editor e=prefs.edit();for(String k:new String[]{"pkg","id","name","original","size","photo"})e.remove(key(i,k));e.apply();renderSettings();}).show();});
        d.show();
    }
    private void pickPhoto(int i){photoSlot=i;photoPending=true;Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("image/*");try{startActivityForResult(intent,101);}catch(Exception e){photoPending=false;Toast.makeText(this,"Pemilih foto tidak tersedia.",Toast.LENGTH_SHORT).show();}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=101)return;photoPending=false;admin=true;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&photoSlot>=0){try{
        Uri uri=data.getData();BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
        try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}
        int sample=1;while(Math.max(opt.outWidth,opt.outHeight)/sample>900)sample*=2;opt.inJustDecodeBounds=false;opt.inSampleSize=sample;
        Bitmap image;try(InputStream in=getContentResolver().openInputStream(uri)){image=BitmapFactory.decodeStream(in,null,opt);}if(image==null)throw new IOException();
        String filename="photo_"+UUID.randomUUID()+".jpg";try(FileOutputStream out=openFileOutput(filename,MODE_PRIVATE)){if(!image.compress(Bitmap.CompressFormat.JPEG,88,out))throw new IOException();}image.recycle();
        deletePhoto(photoSlot);prefs.edit().putString(key(photoSlot,"photo"),filename).apply();
    }catch(Exception e){Toast.makeText(this,"Foto gagal dibuka.",Toast.LENGTH_SHORT).show();}}photoSlot=-1;renderSettings();}
    private void deletePhoto(int i){String old=prefs.getString(key(i,"photo"),"");if(!old.isEmpty())deleteFile(old);prefs.edit().remove(key(i,"photo")).apply();}
    private void changePin(){EditText e=new EditText(this);e.setText(prefs.getString("pin","1234"));e.setInputType(InputType.TYPE_CLASS_NUMBER);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        AlertDialog d=new AlertDialog.Builder(this).setTitle("PIN tetap (4 angka)").setMessage("PIN selalu terlihat saat membuka gear.").setView(e).setNegativeButton("Batal",null).setPositiveButton("Simpan",null).create();d.show();d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{if(e.length()!=4){e.setError("Harus 4 angka");return;}prefs.edit().putString("pin",e.getText().toString()).apply();d.dismiss();});}
    private void showLog(){ScrollView s=new ScrollView(this);TextView t=text(prefs.getString("log","Belum ada log."),14,INK,false);t.setPadding(dp(16),dp(10),dp(16),dp(10));s.addView(t);new AlertDialog.Builder(this).setTitle("Log launcher").setMessage("Hasil panggilan dan Auto Home tersedia pada log Flow Automate.").setView(s).setNeutralButton("Buka Automate",(d,w)->openApp("com.llamalab.automate")).setPositiveButton("Tutup",null).show();}
    private void homeSettings(){try{startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));}catch(Exception e){startActivity(new Intent(Settings.ACTION_SETTINGS));}}
    private void openApp(String pkg){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null)startActivity(i);else Toast.makeText(this,"Aplikasi tidak ditemukan.",Toast.LENGTH_SHORT).show();}
    private void appList(){
        LauncherApps apps=getSystemService(LauncherApps.class);List<LauncherActivityInfo> list=apps.getActivityList(null,android.os.Process.myUserHandle());
        list.sort(Comparator.comparing(a->a.getLabel().toString().toLowerCase(Locale.ROOT)));String[] labels=new String[list.size()];for(int i=0;i<labels.length;i++)labels[i]=list.get(i).getLabel().toString();
        new AlertDialog.Builder(this).setTitle("Buka aplikasi").setItems(labels,(d,w)->{try{apps.startMainActivity(list.get(w).getComponentName(),android.os.Process.myUserHandle(),null,null);}catch(Exception e){Toast.makeText(this,"Tidak dapat membuka aplikasi.",Toast.LENGTH_SHORT).show();}}).setNegativeButton("Batal",null).show();
    }
}
