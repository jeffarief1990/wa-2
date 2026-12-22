package com.jeffry.shortcutlauncher;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.Bundle;
import android.widget.Toast;
public class PinActivity extends Activity {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        LauncherApps apps=getSystemService(LauncherApps.class);
        LauncherApps.PinItemRequest req=apps.getPinItemRequest(getIntent());
        if(req==null||!req.isValid()||req.getRequestType()!=LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT){finish();return;}
        ShortcutInfo info=req.getShortcutInfo();
        if(info==null||!MainActivity.permitted(info.getPackage())||!android.os.Process.myUserHandle().equals(info.getUserHandle())){Toast.makeText(this,"Hanya shortcut WhatsApp pada profil ini.",Toast.LENGTH_LONG).show();finish();return;}
        SharedPreferences p=getSharedPreferences(MainActivity.PREF,MODE_PRIVATE);
        String[] labels=new String[MainActivity.COUNT];
        for(int i=0;i<labels.length;i++)labels[i]="Slot "+(i+1)+" — "+(MainActivity.occupied(p,i)?MainActivity.name(p,i):"Kosong");
        new AlertDialog.Builder(this).setTitle("Tempatkan shortcut: "+info.getShortLabel()).setItems(labels,(d,slot)->{
            if(MainActivity.occupied(p,slot))new AlertDialog.Builder(this).setTitle("Ganti isi slot "+(slot+1)+"?").setNegativeButton("Batal",(x,w)->finish()).setPositiveButton("Ganti",(x,w)->accept(req,info,slot)).setOnCancelListener(x->finish()).show();
            else accept(req,info,slot);
        }).setNegativeButton("Batal",(d,w)->finish()).setOnCancelListener(d->finish()).show();
    }
    private void accept(LauncherApps.PinItemRequest req,ShortcutInfo info,int slot){
        try{if(req.accept()){MainActivity.store(this,slot,info);Toast.makeText(this,"Shortcut tersimpan. Tekan Home.",Toast.LENGTH_LONG).show();}else Toast.makeText(this,"Android menolak shortcut.",Toast.LENGTH_LONG).show();}
        catch(RuntimeException e){Toast.makeText(this,"Shortcut gagal: "+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show();}finish();
    }
}
