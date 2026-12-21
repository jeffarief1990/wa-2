package com.jeffry.quickcall;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** One foreground, explicitly requested, recipient-verified semantic click. No coordinate gestures. */
public class VoiceAssistService extends AccessibilityService {
    private static VoiceAssistService active;
    private final Handler main = new Handler(Looper.getMainLooper());
    private String pkg, expectedName, expectedPhone;
    private boolean uniqueName;
    private long deadline;
    private String observation;
    private final Runnable tick = this::inspect;
    static boolean ready() { return active != null; }
    static boolean arm(String pkg, String name, String number, boolean uniqueName) {
        VoiceAssistService s = active;
        if (s == null) return false;
        s.clear();
        s.pkg = pkg;
        s.expectedName = normalize(name);
        s.expectedPhone = number;
        s.uniqueName = uniqueName;
        s.deadline = SystemClock.elapsedRealtime() + 15000;
        s.observation = "Menunggu layar WhatsApp.";
        s.status(s.observation);
        s.main.postDelayed(s.tick, 450);
        return true;
    }
    static void cancel() { if (active != null) active.clear(); }
    private void clear() {
        main.removeCallbacks(tick);
        pkg = expectedName = expectedPhone = null;
        deadline = 0;
    }
    private void status(String text) {
        getSharedPreferences("assist_status", MODE_PRIVATE).edit().putString("last", text).apply();
    }
    private void finishRequest(String text) {
        clear();
        status(text);
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
    @Override protected void onServiceConnected() {
        super.onServiceConnected(); active = this;
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        // The bounded poll begins only after a user request; events do not extend its deadline.
    }
    @Override public void onInterrupt() { clear(); }
    @Override public void onDestroy() { clear(); if (active == this) active = null; super.onDestroy(); }
    private static String normalize(CharSequence value) {
        return value == null ? "" : value.toString().trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
    private static String digits(CharSequence value) {
        if (value == null) return "";
        String v = value.toString().trim();
        if (!v.matches("[+0-9 ()-]+")) return "";
        return v.replaceAll("[^0-9]", "");
    }
    private static boolean voiceLabel(AccessibilityNodeInfo n) {
        String label = normalize(n.getContentDescription());
        String txt = normalize(n.getText());
        String id = normalize(n.getViewIdResourceName());
        return label.equals("voice call") || label.equals("audio call") ||
                label.equals("panggilan suara") || label.equals("panggilan audio") ||
                txt.equals("voice call") || txt.equals("panggilan suara") ||
                (id.endsWith("/voice_call_btn") || id.endsWith("/voice_call_button"));
    }
    private boolean recipientLabel(AccessibilityNodeInfo n) {
        String a = normalize(n.getText()), b = normalize(n.getContentDescription());
        if (uniqueName && expectedName != null && !expectedName.isEmpty() &&
                (expectedName.equals(a) || expectedName.equals(b))) return true;
        return expectedPhone != null && !expectedPhone.isEmpty() &&
                (expectedPhone.equals(digits(n.getText())) || expectedPhone.equals(digits(n.getContentDescription())));
    }
    private static void flatten(AccessibilityNodeInfo node, List<AccessibilityNodeInfo> nodes) {
        if (node == null || nodes.size() >= 500) return;
        nodes.add(node);
        for (int i = 0; i < node.getChildCount() && nodes.size() < 500; i++) flatten(node.getChild(i), nodes);
    }
    private AccessibilityNodeInfo clickable(AccessibilityNodeInfo n) {
        if (n.isClickable() && n.isEnabled()) return n;
        AccessibilityNodeInfo p = n.getParent();
        if (p != null && p.isClickable() && p.isEnabled()) {
            Rect child = new Rect(), parent = new Rect();
            n.getBoundsInScreen(child); p.getBoundsInScreen(parent);
            // Never click a broad content container on the basis of a tiny label.
            if (parent.width() <= child.width() + 96 * getResources().getDisplayMetrics().density &&
                    parent.height() <= child.height() + 64 * getResources().getDisplayMetrics().density) return p;
        }
        return null;
    }
    private void inspect() {
        if (pkg == null) return;
        if (SystemClock.elapsedRealtime() >= deadline) {
            finishRequest("Tidak menelepon: " + observation); return;
        }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null && root.getPackageName() != null && pkg.contentEquals(root.getPackageName())) {
            try {
                Rect screen = new Rect(); root.getBoundsInScreen(screen);
                if (screen.width() <= 0 || screen.height() <= 0) { main.postDelayed(tick, 350); return; }
                List<AccessibilityNodeInfo> nodes = new ArrayList<>();
                flatten(root, nodes);
                List<Rect> names = new ArrayList<>();
                List<AccessibilityNodeInfo> buttons = new ArrayList<>();
                for (AccessibilityNodeInfo n : nodes) {
                    if (!n.isVisibleToUser()) continue;
                    Rect r = new Rect(); n.getBoundsInScreen(r);
                    if (r.isEmpty() || r.centerY() > screen.top + screen.height() * .25f) continue;
                    if (recipientLabel(n)) names.add(r);
                    if (voiceLabel(n)) {
                        AccessibilityNodeInfo b = clickable(n);
                        if (b != null && !buttons.contains(b)) buttons.add(b);
                    }
                }
                if (names.isEmpty()) observation = "Judul kontak belum cocok.";
                else if (buttons.isEmpty()) observation = "Judul cocok, tombol suara tidak dikenali.";
                else {
                    List<AccessibilityNodeInfo> verified = new ArrayList<>();
                    for (AccessibilityNodeInfo button : buttons) {
                        Rect r = new Rect(); button.getBoundsInScreen(r);
                        for (Rect n : names) {
                            if (n.centerX() < r.centerX() &&
                                    Math.abs(n.centerY() - r.centerY()) < 60 * getResources().getDisplayMetrics().density) {
                                verified.add(button); break;
                            }
                        }
                    }
                    if (verified.size() == 1) {
                        AccessibilityNodeInfo b = verified.get(0);
                        // Disarm first even if CLICK fails: no automated second call.
                        clear();
                        boolean accepted;
                        try { accepted = b.performAction(AccessibilityNodeInfo.ACTION_CLICK); }
                        catch (RuntimeException ignored) { accepted = false; }
                        finishRequest(accepted ? "Tombol panggilan suara ditekan. Periksa layar panggilan." :
                                "Tombol ditemukan tetapi WhatsApp menolak klik.");
                        return;
                    }
                    observation = "Tombol suara tidak dapat dipastikan pada judul kontak.";
                }
            } catch (RuntimeException e) { observation = "Layar WhatsApp belum tersedia."; }
        } else observation = "Menunggu chat WhatsApp.";
        main.postDelayed(tick, 350);
    }
}
