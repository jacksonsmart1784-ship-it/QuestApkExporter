package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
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
import androidx.documentfile.provider.DocumentFile;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class CarchiverActivity extends Activity {
    private static final int PICK_STORAGE = 5101;
    private static final String PREFS = "carchiver";
    private static final String KEY_TREE = "tree_uri";
    private DocumentFile tree, folder;
    private final List<DocumentFile> all = new ArrayList<>(), filtered = new ArrayList<>();
    private ArrayAdapter<DocumentFile> adapter;
    private TextView location, summary;
    private Button upButton;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_TREE, null);
        if (saved != null) { tree = DocumentFile.fromTreeUri(this, Uri.parse(saved)); folder = tree; }
        ui();
        reload();
    }

    private void ui() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(12), dp(16), dp(10));
        page.setBackgroundColor(0xFF0C0C0D);

        TextView brand = label("CARCHIVER", 26, 0xFFFF3333, true);
        page.addView(brand, new LinearLayout.LayoutParams(-1, dp(44)));
        TextView tagline = label("FILE BROWSER", 12, 0xFF8F8F98, true);
        page.addView(tagline, new LinearLayout.LayoutParams(-1, dp(24)));

        location = label("No folder selected", 13, 0xFFFF7777, false);
        page.addView(location, new LinearLayout.LayoutParams(-1, dp(34)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button pick = btn("Storage");
        pick.setOnClickListener(v -> chooseStorage());
        actions.addView(pick, new LinearLayout.LayoutParams(0, dp(46), 1));
        upButton = btn("Up");
        upButton.setOnClickListener(v -> goUp());
        actions.addView(upButton, new LinearLayout.LayoutParams(0, dp(46), 1));
        Button newFolder = btn("+ Folder");
        newFolder.setOnClickListener(v -> createFolder());
        actions.addView(newFolder, new LinearLayout.LayoutParams(0, dp(46), 1));
        Button refresh = btn("Refresh");
        refresh.setOnClickListener(v -> reload());
        actions.addView(refresh, new LinearLayout.LayoutParams(0, dp(46), 1));
        page.addView(actions);

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Filter current folder");
        search.setHintTextColor(0xFF77777D);
        search.setTextColor(0xFFEDEDED);
        search.setBackgroundColor(0xFF1D1D20);
        search.setPadding(dp(12), 0, dp(12), 0);
        page.addView(search, new LinearLayout.LayoutParams(-1, dp(48)));

        ListView rows = new ListView(this);
        rows.setDivider(new android.graphics.drawable.ColorDrawable(0xFF27272A));
        rows.setDividerHeight(dp(1));
        adapter = new ArrayAdapter<DocumentFile>(this, android.R.layout.simple_list_item_1, filtered) {
            @Override public View getView(int pos, View old, ViewGroup parent) {
                TextView row = (TextView) super.getView(pos, old, parent);
                DocumentFile item = getItem(pos);
                String name = item.getName() == null ? "(unnamed)" : item.getName();
                row.setText((item.isDirectory() ? "▰  " : "▱  ") + name + (item.isDirectory() ? "/" : "") +
                        (item.isDirectory() ? "" : "    " + readable(item.length())));
                row.setTextColor(item.isDirectory() ? 0xFFFF6B6B : 0xFFE4E4E7);
                row.setTextSize(15);
                row.setPadding(dp(14), dp(14), dp(12), dp(14));
                row.setBackgroundColor(0xFF171719);
                return row;
            }
        };
        rows.setAdapter(adapter);
        rows.setOnItemClickListener((parent, view, pos, id) -> {
            DocumentFile item = filtered.get(pos);
            if (item.isDirectory()) { folder = item; reload(); search.setText(""); }
            else fileActions(item);
        });
        rows.setOnItemLongClickListener((p, v, pos, id) -> { fileActions(filtered.get(pos)); return true; });
        page.addView(rows, new LinearLayout.LayoutParams(-1, 0, 1));

        summary = label("Select Storage to begin", 12, 0xFF929298, false);
        page.addView(summary, new LinearLayout.LayoutParams(-1, dp(32)));
        Button close = btn("Close");
        close.setOnClickListener(v -> finish());
        page.addView(close, new LinearLayout.LayoutParams(-1, dp(44)));
        setContentView(page);

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int before, int count) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable e) {}
        });
    }

    private void chooseStorage() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, PICK_STORAGE);
    }

    @Override protected void onActivityResult(int r, int result, Intent data) {
        super.onActivityResult(r, result, data);
        if (r != PICK_STORAGE || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try { getContentResolver().takePersistableUriPermission(uri, flags); } catch (Exception ignored) {}
        tree = DocumentFile.fromTreeUri(this, uri);
        folder = tree;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_TREE, uri.toString()).apply();
        reload();
    }

    private void reload() {
        all.clear();
        if (folder != null && folder.isDirectory()) {
            DocumentFile[] files = folder.listFiles();
            if (files != null) Collections.addAll(all, files);
            all.sort((a,b) -> {
                if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
                return String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName()));
            });
        }
        filter("");
        if (location != null) location.setText(folder == null ? "No folder selected" : folder.getName());
        if (summary != null) summary.setText(all.size() + " items • tap folders to open • long press for actions");
        if (upButton != null) upButton.setEnabled(folder != null && folder.getParentFile() != null);
    }

    private void filter(String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        filtered.clear();
        for (DocumentFile f : all) {
            String name = String.valueOf(f.getName()).toLowerCase(Locale.ROOT);
            if (q.isEmpty() || name.contains(q)) filtered.add(f);
        }
        if (adapter != null) adapter.notifyDataSetChanged();
        if (summary != null) summary.setText(filtered.size() + " shown • " + all.size() + " total");
    }

    private void goUp() {
        if (folder == null) return;
        DocumentFile parent = folder.getParentFile();
        if (parent != null) { folder = parent; reload(); }
    }

    private void createFolder() {
        if (folder == null || !folder.canWrite()) { toast("Select a writable folder first."); return; }
        EditText input = new EditText(this); input.setHint("Folder name");
        new AlertDialog.Builder(this).setTitle("Create folder").setView(input)
                .setNegativeButton("Cancel", null).setPositiveButton("Create", (d,w) -> {
                    String n = input.getText().toString().trim();
                    if (!n.isEmpty()) toast(folder.createDirectory(n) == null ? "Create failed" : "Folder created");
                    reload();
                }).show();
    }

    private void fileActions(DocumentFile f) {
        String[] choices = f.isDirectory() ? new String[]{"Open","Rename","Delete","Info"} : new String[]{"Open with…","Copy here","Rename","Delete","Info"};
        new AlertDialog.Builder(this).setTitle(f.getName()).setItems(choices, (d,which) -> {
            String choice = choices[which];
            if (choice.equals("Open")) { folder=f; reload(); }
            else if (choice.equals("Open with…")) openFile(f);
            else if (choice.equals("Copy here")) copyFile(f);
            else if (choice.equals("Rename")) rename(f);
            else if (choice.equals("Delete")) delete(f);
            else info(f);
        }).show();
    }

    private void openFile(DocumentFile f) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(f.getUri(), f.getType() == null ? "*/*" : f.getType());
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Open file"));
        } catch (Exception e) { toast("No compatible app found."); }
    }

    private void copyFile(DocumentFile f) {
        if (f.isDirectory()) { toast("Directory copy isn't included yet."); return; }
        if (folder == null || !folder.canWrite()) { toast("Current location is read-only."); return; }
        String targetName = "copy_" + f.getName();
        DocumentFile target = folder.createFile(f.getType(), targetName);
        if (target == null) { toast("Couldn't create copy."); return; }
        try (InputStream in = getContentResolver().openInputStream(f.getUri());
             OutputStream out = getContentResolver().openOutputStream(target.getUri(), "w")) {
            if (in == null || out == null) throw new Exception("File provider unavailable");
            byte[] buf = new byte[32768]; int n;
            while ((n=in.read(buf))!=-1) out.write(buf,0,n);
            out.flush(); toast("Copied " + targetName);
        } catch (Exception e) { target.delete(); toast("Copy failed: " + e.getMessage()); }
        reload();
    }

    private void rename(DocumentFile f) {
        EditText input = new EditText(this); input.setText(f.getName());
        new AlertDialog.Builder(this).setTitle("Rename item").setView(input).setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d,w) -> {
                    String n=input.getText().toString().trim();
                    toast(n.isEmpty() ? "Name required" : (f.renameTo(n) ? "Renamed" : "Rename failed"));
                    reload();
                }).show();
    }

    private void delete(DocumentFile f) {
        new AlertDialog.Builder(this).setTitle("Delete " + f.getName() + "?")
                .setMessage("This removes the selected item from the chosen folder.")
                .setNegativeButton("Cancel", null).setPositiveButton("Delete", (d,w) -> {
                    toast(f.delete() ? "Deleted" : "Delete failed"); reload();
                }).show();
    }

    private void info(DocumentFile f) {
        String msg = "Name: " + f.getName() + "\nType: " + (f.getType()==null ? "Unknown" : f.getType()) +
                "\nSize: " + readable(f.length()) + "\nLast modified: " + f.lastModified();
        new AlertDialog.Builder(this).setTitle("Item info").setMessage(msg).setPositiveButton("OK",null).show();
    }

    private String readable(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024*1024) return String.format(Locale.ROOT,"%.1f KB",bytes/1024.0);
        if (bytes < 1024L*1024*1024) return String.format(Locale.ROOT,"%.1f MB",bytes/(1024.0*1024));
        return String.format(Locale.ROOT,"%.1f GB",bytes/(1024.0*1024*1024));
    }

    private Button btn(String s) {
        Button b = new Button(this); b.setText(s); b.setTextColor(0xFFFFFFFF);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB82028)); return b;
    }
    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD); return t;
    }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
