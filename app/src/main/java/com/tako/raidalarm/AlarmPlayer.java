package com.tako.raidalarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;

/** Alarmı çalan/durduran tek yer. Ses her zaman ALARM ses akışından çalar. */
final class AlarmPlayer {
    static final String CHANNEL_ID = "raid_alarm_v1";
    static final int NOTIF_ID = 1001;
    static final int AUTO_STOP_MINUTES = 10;

    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static Context appCtx;
    private static boolean ringing;
    private static MediaPlayer player;
    private static ToneGenerator tone;
    private static Vibrator vibrator;
    private static PowerManager.WakeLock wakeLock;
    private static Runnable stopListener;

    private static final Runnable autoStop = () -> {
        if (appCtx != null) stop(appCtx);
    };

    private AlarmPlayer() {}

    static synchronized boolean isRinging() { return ringing; }

    static synchronized void setStopListener(Runnable r) { stopListener = r; }

    static synchronized void start(Context ctx, String reason) {
        appCtx = ctx.getApplicationContext();
        ensureChannel(appCtx);
        showNotification(appCtx, reason);
        if (ringing) return;
        ringing = true;
        acquireWakeLock(appCtx);
        startSound(appCtx);
        startVibration(appCtx);
        handler.removeCallbacks(autoStop);
        handler.postDelayed(autoStop, AUTO_STOP_MINUTES * 60_000L);
    }

    static synchronized void stop(Context ctx) {
        Context c = ctx.getApplicationContext();
        handler.removeCallbacks(autoStop);
        ringing = false;
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            player.release();
            player = null;
        }
        if (tone != null) {
            try { tone.stopTone(); } catch (Exception ignored) {}
            tone.release();
            tone = null;
        }
        if (vibrator != null) {
            try { vibrator.cancel(); } catch (Exception ignored) {}
            vibrator = null;
        }
        if (wakeLock != null) {
            try { if (wakeLock.isHeld()) wakeLock.release(); } catch (Exception ignored) {}
            wakeLock = null;
        }
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(NOTIF_ID);
        Runnable l = stopListener;
        if (l != null) handler.post(l);
    }

    // ---- ses ----

    private static void startSound(Context c) {
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        for (Uri uri : soundCandidates(c)) {
            if (uri == null) continue;
            MediaPlayer mp = new MediaPlayer();
            try {
                mp.setAudioAttributes(attrs);
                mp.setDataSource(c, uri);
                mp.setLooping(true);
                mp.prepare();
                mp.start();
                player = mp;
                return;
            } catch (Exception e) {
                mp.release();
            }
        }
        // Hiçbir ses dosyası açılamazsa: yine alarm akışından bip sesi
        try {
            tone = new ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME);
            tone.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK);
        } catch (Exception ignored) {
            tone = null;
        }
    }

    private static List<Uri> soundCandidates(Context c) {
        Uri siren = Uri.parse("android.resource://" + c.getPackageName() + "/" + R.raw.siren);
        List<Uri> list = new ArrayList<>();
        if (Prefs.useSiren(c)) list.add(siren);
        list.add(Settings.System.DEFAULT_ALARM_ALERT_URI);
        list.add(RingtoneManager.getActualDefaultRingtoneUri(c, RingtoneManager.TYPE_ALARM));
        list.add(Settings.System.DEFAULT_RINGTONE_URI);
        if (!Prefs.useSiren(c)) list.add(siren);
        return list;
    }

    private static void startVibration(Context c) {
        try {
            Vibrator v;
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager vm = c.getSystemService(VibratorManager.class);
                v = vm != null ? vm.getDefaultVibrator() : null;
            } else {
                v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (v == null || !v.hasVibrator()) return;
            long[] pattern = {0, 900, 500};
            AudioAttributes va = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build();
            v.vibrate(VibrationEffect.createWaveform(pattern, 0), va);
            vibrator = v;
        } catch (Exception ignored) {
        }
    }

    private static void acquireWakeLock(Context c) {
        try {
            PowerManager pm = c.getSystemService(PowerManager.class);
            if (pm == null) return;
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RaidAlarm:ring");
            wakeLock.acquire(AUTO_STOP_MINUTES * 60_000L + 5_000L);
        } catch (Exception ignored) {
        }
    }

    // ---- bildirim ----

    static void ensureChannel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "Raid alarmı", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Rust+ raid bildirimi gelince çalan alarm");
        ch.setSound(null, null);       // sesi kendimiz çalıyoruz
        ch.enableVibration(false);     // titreşimi kendimiz yapıyoruz
        ch.setBypassDnd(true);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }

    private static void showNotification(Context c, String reason) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        if (reason != null && reason.length() > 200) reason = reason.substring(0, 200) + "…";

        PendingIntent stopPi = PendingIntent.getBroadcast(
                c, 1, new Intent(c, StopReceiver.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Intent full = new Intent(c, AlarmActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("reason", reason);
        PendingIntent fullPi = PendingIntent.getActivity(
                c, 2, full, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification n = new Notification.Builder(c, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_alarm)
                .setContentTitle("RAID! Üssüne saldırı var")
                .setContentText(reason)
                .setStyle(new Notification.BigTextStyle().bigText(reason))
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setFullScreenIntent(fullPi, true)
                .setContentIntent(fullPi)
                .setDeleteIntent(stopPi)
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(c, R.drawable.ic_stat_alarm), "DURDUR", stopPi).build())
                .build();
        try {
            nm.notify(NOTIF_ID, n);
        } catch (Exception ignored) {
            // bildirim izni yoksa ses yine de çalar
        }
    }
}
