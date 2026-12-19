package com.tako.raidalarm;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class Prefs {
    static final String KEY_ENABLED = "enabled";
    static final String KEY_KEYWORD = "keyword";
    static final String KEY_SIREN = "use_siren";
    static final String KEY_LAST_SEEN = "last_seen";
    static final String KEY_LAST_TRIGGERED = "last_triggered";

    private Prefs() {}

    static SharedPreferences get(Context c) {
        return c.getApplicationContext().getSharedPreferences("raid_alarm", Context.MODE_PRIVATE);
    }

    static boolean enabled(Context c) { return get(c).getBoolean(KEY_ENABLED, true); }

    static String keyword(Context c) { return get(c).getString(KEY_KEYWORD, ""); }

    static boolean useSiren(Context c) { return get(c).getBoolean(KEY_SIREN, true); }

    static String lastSeen(Context c) { return get(c).getString(KEY_LAST_SEEN, "(henüz yok)"); }

    static String lastTriggered(Context c) { return get(c).getString(KEY_LAST_TRIGGERED, "(henüz yok)"); }

    static void setLastSeen(Context c, String v) { get(c).edit().putString(KEY_LAST_SEEN, stamp(v)).apply(); }

    static void setLastTriggered(Context c, String v) { get(c).edit().putString(KEY_LAST_TRIGGERED, stamp(v)).apply(); }

    private static String stamp(String v) {
        String time = new SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault()).format(new Date());
        return time + "  " + v;
    }
}
