package com.example.questapkexporter;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

public class ShizukuActivity extends Activity {
    private static final int REQUEST_CODE = 4103;
    private TextView status;
    private final Shizuku.OnBinderReceivedListener received = this::refresh;
    private final Shizuku.OnBinderDeadListener dead = this::refresh;
    private final Shizuku.OnRequestPermissionResultListener resultListener = (code, result) -> {
        if (code == REQUEST_CODE) refresh();
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Shizuku.addBinderReceivedListenerSticky(received);
        Shizuku.addBinderDeadListener(dead);
        Shizuku.addRequestPermissionResultListener(resultListener);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(18), dp(16), dp(18), dp(16));
        layout.setBackgroundColor(0xFF101010);
        TextView heading = text("SHIZUKU", 24, 0xFFFF3030, true);
        layout.addView(heading, new LinearLayout.LayoutParams(-1, dp(48)));
        status = text("Checking connection…", 16, 0xFFFF7777, true);
        layout.addView(status, new LinearLayout.LayoutParams(-1, dp(60)));
        TextView explanation = text("This screen detects the Shizuku service and requests its permission for this app. The file manager still uses Android's selected-folder permissions; Shizuku permission does not automatically unlock every storage path.", 13, 0xFFB8B8B8, false);
        layout.addView(explanation, new LinearLayout.LayoutParams(-1, dp(150)));
        Button request = button("Request Shizuku permission");
        request.setOnClickListener(v -> requestPermission());
        layout.addView(request, new LinearLayout.LayoutParams(-1, dp(52)));
        Button refresh = button("Refresh");
        refresh.setOnClickListener(v -> refresh());
        layout.addView(refresh, new LinearLayout.LayoutParams(-1, dp(52)));
        Button launch = button("Open Shizuku");
        launch.setOnClickListener(v -> {
            Intent i = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
            if (i != null) startActivity(i);
            else Toast.makeText(this, "Shizuku manager isn't installed.", Toast.LENGTH_LONG).show();
        });
        layout.addView(launch, new LinearLayout.LayoutParams(-1, dp(52)));
        Button back = button("Back");
        back.setOnClickListener(v -> finish());
        layout.addView(back, new LinearLayout.LayoutParams(-1, dp(52)));
        setContentView(layout);
        refresh();
    }

    private void refresh() {
        if (status == null) return;
        runOnUiThread(() -> {
            if (!Shizuku.pingBinder()) {
                status.setText("NOT RUNNING");
                return;
            }
            if (Shizuku.isPreV11()) {
                status.setText("CONNECTED • API VERSION TOO OLD");
                return;
            }
            status.setText(Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                ? "CONNECTED • PERMISSION GRANTED" : "CONNECTED • PERMISSION NOT GRANTED");
        });
    }

    private void requestPermission() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Start Shizuku first, then refresh.", Toast.LENGTH_LONG).show();
            return;
        }
        if (Shizuku.isPreV11()) {
            Toast.makeText(this, "Requires Shizuku API v11 or newer.", Toast.LENGTH_LONG).show();
            return;
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Permission already granted.", Toast.LENGTH_SHORT).show();
            refresh();
        } else {
            Shizuku.requestPermission(REQUEST_CODE);
        }
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB51F26));
        return b;
    }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD);
        return t;
    }
    private int dp(int x) { return Math.round(x * getResources().getDisplayMetrics().density); }

    @Override protected void onDestroy() {
        Shizuku.removeBinderReceivedListener(received);
        Shizuku.removeBinderDeadListener(dead);
        Shizuku.removeRequestPermissionResultListener(resultListener);
        super.onDestroy();
    }
}
