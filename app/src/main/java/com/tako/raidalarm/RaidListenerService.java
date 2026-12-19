package com.tako.raidalarm;

import android.app.Notification;
import android.content.ComponentName;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.Locale;

/**
 * Android bu servisi kendisi ayakta tutar (bildirim erişimi verildiği sürece).
 * Rust+ bildirimi düşünce alarmı başlatır.
 */
public class RaidListenerService extends NotificationListenerService {

    static boolean isRustPackage(String pkg) {
        if (pkg == null) return false;
        String p = pkg.toLowerCase(Locale.ROOT);
        return p.startsWith("com.facepunch")
                || p.contains("rust.companion")
                || p.contains("rustplus")
                || p.contains(".rust.");
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        // Sistem bağlantıyı koparırsa tekrar bağlanmayı iste
        try {
            requestRebind(new ComponentName(this, RaidListenerService.class));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || !isRustPackage(sbn.getPackageName())) return;
        Notification n = sbn.getNotification();
        if (n == null) return;
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

        Bundle ex = n.extras;
        String title = ex != null ? str(ex.getCharSequence(Notification.EXTRA_TITLE)) : "";
        String text = ex != null ? str(ex.getCharSequence(Notification.EXTRA_TEXT)) : "";
        String big = ex != null ? str(ex.getCharSequence(Notification.EXTRA_BIG_TEXT)) : "";
        String all = (title + " | " + text + (big.isEmpty() || big.equals(text) ? "" : " | " + big)).trim();

        Prefs.setLastSeen(this, all);
        if (!Prefs.enabled(this)) return;

        String kw = Prefs.keyword(this).trim();
        if (!kw.isEmpty()
                && !all.toLowerCase(Locale.ROOT).contains(kw.toLowerCase(Locale.ROOT))) {
            return;
        }

        Prefs.setLastTriggered(this, all);
        AlarmPlayer.start(this, all.isEmpty() ? "Rust+ bildirimi" : all);
    }

    private static String str(CharSequence cs) {
        return cs == null ? "" : cs.toString();
    }
}
