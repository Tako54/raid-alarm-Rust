package com.tako.raidalarm;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Kilit ekranında açılan büyük kırmızı DURDUR ekranı. */
public class AlarmActivity extends Activity {
    private TextView reasonView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.rgb(170, 20, 20));
        int p = dp(24);
        root.setPadding(p, p, p, p);

        TextView title = new TextView(this);
        title.setText("RAID!");
        title.setTextSize(64);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        reasonView = new TextView(this);
        reasonView.setTextSize(18);
        reasonView.setTextColor(Color.WHITE);
        reasonView.setGravity(Gravity.CENTER);
        root.addView(reasonView);
        updateReason(getIntent());

        Button stop = new Button(this);
        stop.setText("DURDUR");
        stop.setTextSize(30);
        stop.setOnClickListener(v -> {
            AlarmPlayer.stop(this);
            finish();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(130));
        lp.topMargin = dp(48);
        root.addView(stop, lp);

        TextView hint = new TextView(this);
        hint.setText("Ses tuşuna basarak da durdurabilirsin");
        hint.setTextColor(Color.WHITE);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(16), 0, 0);
        root.addView(hint);

        setContentView(root);
        AlarmPlayer.setStopListener(this::finish);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        updateReason(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!AlarmPlayer.isRinging()) finish();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            AlarmPlayer.stop(this);
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        AlarmPlayer.setStopListener(null);
        super.onDestroy();
    }

    private void updateReason(Intent i) {
        String r = i != null ? i.getStringExtra("reason") : null;
        reasonView.setText(r != null ? r : "");
    }

    private int dp(int x) {
        return Math.round(x * getResources().getDisplayMetrics().density);
    }
}
