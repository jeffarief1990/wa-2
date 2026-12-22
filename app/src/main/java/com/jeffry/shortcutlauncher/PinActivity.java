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
        new AlertDialog.Builder(this).setTitle("Tambahkan shortcut asli?")
            .setMessage(info.getShortLabel()+"\nSlot uji ini akan menggantikan shortcut sebelumnya.")
            .setPositiveButton("Tambahkan",(d,w)->{
                try{
                    if(req.accept()){MainActivity.store(this,info);Toast.makeText(this,"Shortcut tersimpan. Tekan Home untuk melihatnya.",Toast.LENGTH_LONG).show();}
                    else Toast.makeText(this,"Android menolak shortcut.",Toast.LENGTH_LONG).show();
                }catch(RuntimeException e){Toast.makeText(this,"Gagal: "+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show();}
                finish();
            }).setNegativeButton("Batal",(d,w)->finish()).setOnCancelListener(d->finish()).show();
    }
}
