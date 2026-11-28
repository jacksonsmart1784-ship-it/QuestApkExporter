package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import rikka.shizuku.Shizuku;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ShizukuFileActivity extends Activity {
    private static final int BG = 0xFF0B1115;
    private static final int SURFACE = 0xFF121D23;
    private static final int ACCENT = 0xFF82E6B2;
    private static final int TEXT = 0xFFF1F7F4;
    private static final int MUTED = 0xFF9BAEB0;

    private String current = "/storage/emulated/0";
    private final List<FileEntry> all = new ArrayList<>();
    private final List<FileEntry> visible = new ArrayList<>();
    private ArrayAdapter<FileEntry> adapter;
    private TextView path, status, connection;
    private EditText search;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        buildUi();
        load();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(12), dp(16), dp(9));
        root.setBackgroundColor(BG);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text("‹", 29, ACCENT, true);
        back.setGravity(Gravity.CENTER);
        back.setOnClickListener(v -> finish());
        top.addView(back, new LinearLayout.LayoutParams(dp(42), dp(44)));
        LinearLayout headings = new LinearLayout(this);
        headings.setOrientation(LinearLayout.VERTICAL);
        headings.setPadding(dp(6), 0, 0, 0);
        headings.addView(text("SHIZUKU FILES", 19, TEXT, true));
        headings.addView(text("DEVICE STORAGE WORKSPACE", 9, MUTED, true));
        top.addView(headings, new LinearLayout.LayoutParams(0, -2, 1));
        TextView home = text("HOME", 10, ACCENT, true);
        home.setGravity(Gravity.CENTER);
        home.setPadding(dp(10), dp(7), dp(10), dp(7));
        home.setBackground(shape(SURFACE, dp(9), 0xFF294039));
        home.setOnClickListener(v -> finish());
        top.addView(home);
        root.addView(top);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setPadding(dp(13), dp(10), dp(13), dp(10));
        statusCard.setBackground(shape(SURFACE, dp(13), 0xFF25383E));
        connection = text("CHECKING SHIZUKU…", 11, ACCENT, true);
        statusCard.addView(connection);
        statusCard.addView(text("Path access depends on Shizuku being active and permission being granted.", 10, MUTED, false));
        LinearLayout.LayoutParams sc = new LinearLayout.LayoutParams(-1, -2);
        sc.topMargin = dp(12);
        root.addView(statusCard, sc);

        LinearLayout pathCard = new LinearLayout(this);
        pathCard.setGravity(Gravity.CENTER_VERTICAL);
        pathCard.setPadding(dp(12), dp(8), dp(8), dp(8));
        pathCard.setBackground(shape(0xFF10191E, dp(11), 0xFF25383E));
        LinearLayout pathColumn = new LinearLayout(this);
        pathColumn.setOrientation(LinearLayout.VERTICAL);
        pathColumn.addView(text("CURRENT LOCATION", 9, MUTED, true));
        path = text(current, 12, TEXT, true);
        path.setSingleLine(true);
        path.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        pathColumn.addView(path);
        pathCard.addView(pathColumn, new LinearLayout.LayoutParams(0, -2, 1));
        Button go = smallButton("GO");
        go.setOnClickListener(v -> enterPath());
        pathCard.addView(go, new LinearLayout.LayoutParams(dp(58), dp(38)));
        LinearLayout.LayoutParams pcl = new LinearLayout.LayoutParams(-1, -2);
        pcl.topMargin = dp(10);
        root.addView(pathCard, pcl);

        LinearLayout tools = new LinearLayout(this);
        Button up = smallButton("↑  UP");
        up.setOnClickListener(v -> goUp());
        tools.addView(up, new LinearLayout.LayoutParams(0, dp(42), 1));
        Button refresh = smallButton("↻  REFRESH");
        refresh.setOnClickListener(v -> load());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, dp(42), 1);
        rlp.leftMargin = dp(8);
        tools.addView(refresh, rlp);
        Button setup = smallButton("SETUP");
        setup.setOnClickListener(v -> startActivity(new Intent(this, ShizukuActivity.class)));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(42), 1);
        slp.leftMargin = dp(8);
        tools.addView(setup, slp);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = dp(8);
        root.addView(tools, tlp);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setTextColor(TEXT);
        search.setHintTextColor(0xFF71868A);
        search.setHint("Filter this folder");
        search.setPadding(dp(13), 0, dp(13), 0);
        search.setBackground(shape(SURFACE, dp(10), 0xFF25383E));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(-1, dp(45));
        searchLp.topMargin = dp(10);
        root.addView(search, searchLp);

        ListView list = new ListView(this);
        list.setDivider(new android.graphics.drawable.ColorDrawable(0xFF1D2D33));
        list.setDividerHeight(dp(1));
        list.setBackgroundColor(BG);
        adapter = new ArrayAdapter<FileEntry>(this, android.R.layout.simple_list_item_1, visible) {
            @Override public View getView(int position, View convert, ViewGroup parent) {
                FileEntry entry = getItem(position);
                LinearLayout row = new LinearLayout(ShizukuFileActivity.this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(11), dp(6), dp(9), dp(6));
                TextView icon = text(entry.directory ? "▰" : "▤", 20, entry.directory ? ACCENT : 0xFF9CC9D8, true);
                icon.setGravity(Gravity.CENTER);
                row.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(48)));
                LinearLayout detail = new LinearLayout(ShizukuFileActivity.this);
                detail.setOrientation(LinearLayout.VERTICAL);
                detail.setGravity(Gravity.CENTER_VERTICAL);
                TextView title = text(entry.name, 14, TEXT, entry.directory);
                title.setSingleLine(true);
                title.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
                detail.addView(title);
                detail.addView(text(entry.directory ? "FOLDER  ·  OPEN" : "FILE  ·  ACTIONS", 9, MUTED, true));
                row.addView(detail, new LinearLayout.LayoutParams(0, -2, 1));
                TextView chevron = text(entry.directory ? "›" : "⋮", 21, MUTED, true);
                chevron.setGravity(Gravity.CENTER);
                row.addView(chevron, new LinearLayout.LayoutParams(dp(28), dp(48)));
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            FileEntry entry = visible.get(position);
            String target = current.equals("/") ? "/" + entry.name : current + "/" + entry.name;
            if (entry.directory) {
                current = target;
                load();
            } else {
                fileMenu(target);
            }
        });
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));

        status = text("Waiting for Shizuku…", 10, MUTED, false);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(-1, dp(25));
        statusLp.topMargin = dp(5);
        root.addView(status, statusLp);

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable e) { }
        });
        setContentView(root);
    }

    private void load() {
        path.setText(current);
        if (!hasAccess()) {
            connection.setText(Shizuku.pingBinder() ? "●  SHIZUKU CONNECTED  ·  PERMISSION NEEDED" : "●  SHIZUKU NOT RUNNING");
            all.clear();
            filter(search.getText().toString());
            status.setText("Open Setup to connect Shizuku and grant permission.");
            return;
        }
        connection.setText("●  SHIZUKU CONNECTED  ·  ACCESS READY");
        status.setText("Loading folder…");
        worker.execute(() -> {
            List<String> result = runShell("ls -1Ap " + quote(current));
            List<FileEntry> entries = new ArrayList<>();
            for (String line : result) {
                if (line.startsWith("! ") || line.startsWith("ERROR:") || line.isEmpty()) continue;
                boolean directory = line.endsWith("/");
                String name = directory ? line.substring(0, line.length() - 1) : line;
                if (!name.isEmpty() && !name.equals(".") && !name.equals("..")) entries.add(new FileEntry(name, directory));
            }
            Collections.sort(entries, (a, b) -> {
                if (a.directory != b.directory) return a.directory ? -1 : 1;
                return a.name.compareToIgnoreCase(b.name);
            });
            runOnUiThread(() -> {
                all.clear();
                all.addAll(entries);
                filter(search.getText().toString());
                status.setText(entries.size() + " items  ·  " + current);
            });
        });
    }

    private boolean hasAccess() {
        try {
            return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED;
        } catch (Exception e) {
            return false;
        }
    }

    private void filter(String query) {
        visible.clear();
        String q = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        for (FileEntry f : all) if (q.isEmpty() || f.name.toLowerCase(java.util.Locale.ROOT).contains(q)) visible.add(f);
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private void openFileMenu(String file) {
        String[] actions = {"Copy full path", "Delete"};
        new AlertDialog.Builder(this).setTitle(file.substring(file.lastIndexOf('/') + 1))
            .setItems(actions, (d, which) -> {
                if (which == 0) {
                    ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("Path", file));
                    toast("Path copied");
                } else confirmDelete(file);
            }).show();
    }

    private void fileMenu(String file) { openFileMenu(file); }

    private void confirmDelete(String file) {
        new AlertDialog.Builder(this).setTitle("Delete this file?")
            .setMessage("This cannot be undone.\n" + file)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete", (d, w) -> worker.execute(() -> {
                List<String> result = runShell("rm -f " + quote(file));
                runOnUiThread(() -> {
                    toast(result.stream().anyMatch(s -> s.startsWith("! ")) ? "Delete may have failed" : "Delete command completed");
                    load();
                });
            })).show();
    }

    private void enterPath() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(current);
        new AlertDialog.Builder(this).setTitle("Go to folder").setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Open", (d, w) -> {
                String value = input.getText().toString().trim();
                if (value.startsWith("/")) { current = value; load(); }
                else toast("Enter an absolute path starting with /");
            }).show();
    }

    private void goUp() {
        if (current.equals("/")) return;
        int i = current.lastIndexOf('/');
        current = i <= 0 ? "/" : current.substring(0, i);
        load();
    }

    private List<String> runShell(String command) {
        List<String> output = new ArrayList<>();
        try {
            java.lang.reflect.Method method = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            method.setAccessible(true);
            Process process = (Process) method.invoke(null, new String[]{"sh", "-c", command}, null, null);
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) output.add(line);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                String line;
                while ((line = reader.readLine()) != null) output.add("! " + line);
            }
            process.waitFor();
        } catch (Exception e) {
            output.add("ERROR: Shizuku shell failed: " + e.getMessage());
        }
        return output;
    }

    private String quote(String value) { return "'" + value.replace("'", "'\\''") + "'"; }

    private Button smallButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(10);
        b.setAllCaps(false);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(TEXT);
        b.setBackground(shape(SURFACE, dp(9), 0xFF294039));
        return b;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private GradientDrawable shape(int color, int radius, int strokeColor) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (strokeColor != 0) d.setStroke(dp(1), strokeColor);
        return d;
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }

    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }

    private static class FileEntry {
        final String name;
        final boolean directory;
        FileEntry(String name, boolean directory) { this.name = name; this.directory = directory; }
    }
}