package com.jeffry.quickcall;

import android.Manifest;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

/** Uses Android's contacts integration, without automation or private WhatsApp storage. */
final class CallEngine {
    static final String WA = "com.whatsapp", BUSINESS = "com.whatsapp.w4b";
    static final String PREFIX = "vnd.android.cursor.item/vnd.";
    static final String VOICE = PREFIX + WA + ".voip.call";
    static final String VIDEO = PREFIX + WA + ".video.call";
    static final String BUSINESS_VOICE = PREFIX + BUSINESS + ".voip.call";
    static final String BUSINESS_VIDEO = PREFIX + BUSINESS + ".video.call";
    private static final String[] TYPES = {VOICE, VIDEO, BUSINESS_VOICE, BUSINESS_VIDEO};
    private static final String[] PROJECTION = {
            ContactsContract.Data._ID, ContactsContract.Data.DISPLAY_NAME,
            ContactsContract.Data.MIMETYPE, ContactsContract.Data.DATA1};
    static final String TOKEN = "saved_selection";
    private CallEngine() {}

    static final class Target {
        final long id;
        final String name, mime, address;
        Target(long id, String name, String mime, String address) {
            this.id = id; this.name = name; this.mime = mime; this.address = address;
        }
        String pkg() { return mime.startsWith(PREFIX + BUSINESS + ".") ? BUSINESS : WA; }
        String kind() { return mime.endsWith(".video.call") ? "Video" : "Suara"; }
        String description() { return name + " · " + kind() + (pkg().equals(BUSINESS) ? " · Business" : ""); }
    }

    static boolean has(Context c, String perm) {
        return c.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }
    static boolean installed(Context c, String pkg) {
        try { c.getPackageManager().getPackageInfo(pkg, 0); return true; }
        catch (PackageManager.NameNotFoundException e) { return false; }
    }

    static Target readRow(Cursor c) {
        String name = c.getString(1), mime = c.getString(2), addr = c.getString(3);
        if (addr == null || addr.trim().isEmpty()) return null;
        if (name == null || name.trim().isEmpty()) name = "Kontak WhatsApp";
        return new Target(c.getLong(0), name, mime, addr);
    }

    static List<Target> contacts(Context context) {
        if (!has(context, Manifest.permission.READ_CONTACTS)) throw new SecurityException("Izin Kontak belum diberikan.");
        List<Target> results = new ArrayList<>();
        HashSet<String> seen = new HashSet<>();
        try (Cursor c = context.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                PROJECTION, ContactsContract.Data.MIMETYPE + " IN (?,?,?,?)", TYPES, null)) {
            if (c == null) throw new IllegalStateException("Kontak Android tidak memberikan hasil.");
            while (c.moveToNext()) {
                Target t = readRow(c);
                if (t != null && seen.add(t.mime + "\n" + t.address)) results.add(t);
            }
        }
        results.sort(Comparator.comparing((Target t) -> t.name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(t -> t.kind()).thenComparing(t -> t.pkg()));
        return results;
    }

    /** Re-resolve the actual row by persisted address + MIME; never trust a stale numeric row ID. */
    static Target fresh(Context context, Target old) {
        if (!has(context, Manifest.permission.READ_CONTACTS)) throw new SecurityException("Izin Kontak belum diberikan.");
        try (Cursor c = context.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                PROJECTION, ContactsContract.Data.MIMETYPE + "=? AND " + ContactsContract.Data.DATA1 + "=?",
                new String[]{old.mime, old.address}, null)) {
            if (c != null && c.moveToFirst()) {
                Target current = readRow(c);
                if (current != null && old.mime.equals(current.mime) && old.address.equals(current.address))
                    return current;
            }
        }
        throw new IllegalStateException("Entri panggilan sudah berubah/hilang. Buat shortcut baru setelah sinkronisasi kontak.");
    }

    static Intent callIntent(Target t) {
        Uri row = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, t.id);
        return new Intent(Intent.ACTION_VIEW).setDataAndType(row, t.mime)
                .setPackage(t.pkg()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }

    static ComponentName handler(Context c, Target t) {
        Intent i = callIntent(t);
        ResolveInfo r = c.getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
        if (r == null || r.activityInfo == null || !r.activityInfo.exported ||
                !t.pkg().equals(r.activityInfo.packageName)) return null;
        return new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
    }

    static boolean voice(Target t) { return "Suara".equals(t.kind()); }
    static String internationalNumber(Target target) {
        String v = target.address.trim();
        if (v.endsWith("@s.whatsapp.net")) v = v.substring(0, v.indexOf('@'));
        else if (v.endsWith("@c.us")) v = v.substring(0, v.indexOf('@'));
        if (!v.matches("[+0-9 ()-]+")) throw new IllegalStateException("Nomor kontak WhatsApp tidak dikenali; gunakan panggilan langsung untuk kontak ini.");
        String n = v.replaceAll("[^0-9]", "");
        if (!n.matches("[1-9][0-9]{6,14}")) throw new IllegalStateException("Nomor internasional kontak tidak tersedia.");
        return n;
    }
    static void call(Context c, Target old) {
        if (!voice(old)) { directCall(c, old); return; }
        if (!VoiceAssistService.ready()) throw new IllegalStateException("Aktifkan bantuan panggilan WA Quick Call di Pengaturan Aksesibilitas terlebih dahulu.");
        if (!installed(c, old.pkg())) throw new IllegalStateException("WhatsApp yang sesuai belum terpasang.");
        Target t = fresh(c, old);
        String number = internationalNumber(t);
        boolean unique = true;
        for (Target other : contacts(c)) {
            if (other.pkg().equals(t.pkg()) && other.name.equalsIgnoreCase(t.name) &&
                    !other.address.equals(t.address)) { unique = false; break; }
        }
        Intent chat = new Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://send?phone=" + number)).setPackage(t.pkg());
        if (chat.resolveActivity(c.getPackageManager()) == null)
            chat = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + number)).setPackage(t.pkg());
        if (chat.resolveActivity(c.getPackageManager()) == null)
            throw new IllegalStateException("WhatsApp tidak menyediakan pembuka chat pada perangkat ini.");
        if (!VoiceAssistService.arm(t.pkg(), t.name, number, unique))
            throw new IllegalStateException("Layanan Aksesibilitas belum siap.");
        try { c.startActivity(chat); }
        catch (RuntimeException e) { VoiceAssistService.cancel(); throw e; }
    }
    static void directCall(Context c, Target old) {
        if (!has(c, Manifest.permission.READ_CONTACTS)) throw new SecurityException("Izin Kontak belum diberikan.");
        if (!has(c, Manifest.permission.CALL_PHONE)) throw new SecurityException("Izin Telepon belum diberikan.");
        if (!installed(c, old.pkg())) throw new IllegalStateException("WhatsApp yang sesuai belum terpasang.");
        Target t = fresh(c, old);
        ComponentName component = handler(c, t);
        if (component == null)
            throw new IllegalStateException("Handler panggilan langsung WhatsApp tidak ditemukan. Versi WhatsApp/Android mungkin tidak kompatibel.");
        // Never issue a cellular ACTION_CALL or silently replace a voice call with chat.
        c.startActivity(callIntent(t).setComponent(component));
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("selected_calls", Context.MODE_PRIVATE); }

    static String save(Context c, Target target) {
        String token = UUID.randomUUID().toString();
        prefs(c).edit().putString(token + ".name", target.name).putString(token + ".mime", target.mime)
                .putString(token + ".address", target.address).apply();
        return token;
    }

    static Target load(Context c, String token) {
        if (token == null || token.length() != 36) return null;
        SharedPreferences p = prefs(c);
        String name = p.getString(token + ".name", null), mime = p.getString(token + ".mime", null),
                address = p.getString(token + ".address", null);
        if (name == null || address == null) return null;
        boolean allowed = false;
        for (String type : TYPES) if (type.equals(mime)) allowed = true;
        return allowed ? new Target(-1L, name, mime, address) : null;
    }

    static Intent savedCallIntent(Context c, String token) {
        return new Intent(c, CallActivity.class).setAction("com.jeffry.quickcall.OPEN_SAVED_CALL")
                .setData(Uri.parse("quickcall-local://selection/" + token)).putExtra(TOKEN, token);
    }

    static void assignWidget(Context c, int id, String token) {
        prefs(c).edit().putString("widget." + id, token).apply();
    }
    static String widgetToken(Context c, int id) { return prefs(c).getString("widget." + id, null); }
    static void removeWidget(Context c, int id) {
        String token = widgetToken(c, id);
        SharedPreferences.Editor e = prefs(c).edit().remove("widget." + id);
        if (token != null) e.remove(token + ".name").remove(token + ".mime").remove(token + ".address");
        e.apply();
    }
}
