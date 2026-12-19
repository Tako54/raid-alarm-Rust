package com.tako.raidalarm;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AlarmPlayer.ensureChannel(this);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        root.setPadding(p, p, p, p);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Rust+ Raid Alarm");
        title.setTextSize(26);
        root.addView(title);

        root.addView(text("Rust+ bildirimi gelince telefonun ALARM ses seviyesinde alarm çalar. "
                + "Sen durdurana kadar (en fazla " + AlarmPlayer.AUTO_STOP_MINUTES + " dk) susmaz."));

        status = new TextView(this);
        status.setTextSize(14);
        status.setPadding(0, dp(12), 0, dp(12));
        root.addView(status);

        Switch enabledSwitch = new Switch(this);
        enabledSwitch.setText("Alarm aktif");
        enabledSwitch.setChecked(Prefs.enabled(this));
        enabledSwitch.setOnCheckedChangeListener((v, on) ->
                Prefs.get(this).edit().putBoolean(Prefs.KEY_ENABLED, on).apply());
        root.addView(enabledSwitch);

        Switch sirenSwitch = new Switch(this);
        sirenSwitch.setText("Siren sesi kullan (kapalıysa telefonun alarm sesi)");
        sirenSwitch.setChecked(Prefs.useSiren(this));
        sirenSwitch.setOnCheckedChangeListener((v, on) ->
                Prefs.get(this).edit().putBoolean(Prefs.KEY_SIREN, on).apply());
        root.addView(sirenSwitch);

        root.addView(text("Anahtar kelime (BOŞ bırakırsan her Rust+ bildiriminde çalar):"));
        EditText keyword = new EditText(this);
        keyword.setSingleLine(true);
        keyword.setHint("ör. RAID");
        keyword.setText(Prefs.keyword(this));
        root.addView(keyword);
        root.addView(button("Kelimeyi kaydet", v -> {
            Prefs.get(this).edit().putString(Prefs.KEY_KEYWORD, keyword.getText().toString().trim()).apply();
            toast("Kaydedildi");
            refresh();
        }));

        root.addView(header("Kurulum (sırayla)"));
        root.addView(button("1) Bildirim erişimi ver",
                v -> open(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
        root.addView(button("2) Pil kısıtlamasını kaldır", v -> requestBattery()));
        root.addView(button("3) Uygulama ayarları (Otomatik başlatma, kilit ekranında göster)",
                v -> open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())))));
        if (Build.VERSION.SDK_INT >= 34) {
            root.addView(button("4) Tam ekran alarm izni",
                    v -> open(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            Uri.parse("package:" + getPackageName())))));
        }

        root.addView(header("Test"));
        root.addView(button("Alarmı test et", v -> AlarmPlayer.start(this, "Test alarmı")));
        root.addView(button("Alarmı durdur", v -> AlarmPlayer.stop(this)));
        root.addView(button("Durumu yenile", v -> refresh()));

        setContentView(scroll);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (listenerEnabled()) {
            try {
                NotificationListenerService.requestRebind(new ComponentName(this, RaidListenerService.class));
            } catch (Exception ignored) {
            }
        }
        refresh();
    }

    private void refresh() {
        StringBuilder s = new StringBuilder();
        s.append(listenerEnabled()
                ? "✅ Bildirim erişimi açık\n"
                : "❌ Bildirim erişimi KAPALI (1. butona bas)\n");
        if (Build.VERSION.SDK_INT >= 33) {
            s.append(checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                    ? "✅ Bildirim gösterme izni var\n"
                    : "⚠️ Bildirim gösterme izni yok (DURDUR butonu görünmez)\n");
        }
        PowerManager pm = getSystemService(PowerManager.class);
        s.append(pm != null && pm.isIgnoringBatteryOptimizations(getPackageName())
                ? "✅ Pil kısıtlaması yok\n"
                : "⚠️ Pil kısıtlaması var (2. butona bas)\n");
        if (Build.VERSION.SDK_INT >= 34) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            s.append(nm != null && nm.canUseFullScreenIntent()
                    ? "✅ Tam ekran alarm izni var\n"
                    : "⚠️ Tam ekran alarm izni yok (4. butona bas)\n");
        }
        AudioManager am = getSystemService(AudioManager.class);
        if (am != null) {
            int vol = am.getStreamVolume(AudioManager.STREAM_ALARM);
            int max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM);
            s.append(vol == 0
                    ? "❌ Alarm ses seviyesi 0! Telefonun alarm sesini aç\n"
                    : "🔊 Alarm ses seviyesi: " + vol + "/" + max + "\n");
        }
        s.append("\nSon görülen Rust+ bildirimi:\n").append(Prefs.lastSeen(this)).append("\n");
        s.append("\nSon çalan alarm:\n").append(Prefs.lastTriggered(this));
        status.setText(s.toString());
    }

    private boolean listenerEnabled() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return flat != null && flat.contains(getPackageName());
    }

    private void requestBattery() {
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            open(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
    }

    private void open(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            toast("Bu ekran açılamadı, ayarlardan elle bul");
        }
    }

    private TextView text(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(15);
        v.setPadding(0, dp(8), 0, dp(4));
        return v;
    }

    private TextView header(String t) {
        TextView v = text(t);
        v.setTextSize(19);
        v.setPadding(0, dp(22), 0, dp(4));
        return v;
    }

    private Button button(String t, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        return b;
    }

    private int dp(int x) {
        return Math.round(x * getResources().getDisplayMetrics().density);
    }

    private void toast(String t) {
        Toast.makeText(this, t, Toast.LENGTH_SHORT).show();
    }
}
