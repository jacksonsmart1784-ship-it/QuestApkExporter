package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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

public class FileManagerActivity extends Activity {
    private static final int PICK_TREE = 4201;
    private static final String PREFS = "export_settings";
    private static final String PREF_BROWSER = "browser_uri";
    private final List<DocumentFile> entries = new ArrayList<>();
    private ArrayAdapter<DocumentFile> adapter;
    private DocumentFile rootTree, current;
    private TextView path;
    private Button up;
    private ListView list;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString(PREF_BROWSER, null);
        if (saved != null) {
            rootTree = DocumentFile.fromTreeUri(this, Uri.parse(saved));
            current = rootTree;
        }
        buildUi();
        refresh();
    }

    private void buildUi() {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(14), dp(12), dp(14), dp(12));
        shell.setBackgroundColor(0xFF101010);

        TextView title = text("FILE MANAGER", 23, 0xFFFF3030, true);
        shell.addView(title, new LinearLayout.LayoutParams(-1, dp(42)));
        path = text("Choose a folder to browse", 12, 0xFFFF7777, false);
        shell.addView(path, new LinearLayout.LayoutParams(-1, dp(34)));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        Button choose = button(rootTree == null ? "Choose folder" : "Change folder");
        choose.setOnClickListener(v -> pickTree());
        buttons.addView(choose, new LinearLayout.LayoutParams(0, dp(48), 1));
        up = button("Up");
        up.setOnClickListener(v -> goUp());
        buttons.addView(up, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button mkdir = button("+ Folder");
        mkdir.setOnClickListener(v -> makeFolder());
        buttons.addView(mkdir, new LinearLayout.LayoutParams(0, dp(48), 1));
        shell.addView(buttons);

        list = new ListView(this);
        list.setDivider(new android.graphics.drawable.ColorDrawable(0xFF333333));
        list.setDividerHeight(dp(1));
        adapter = new ArrayAdapter<DocumentFile>(this, android.R.layout.simple_list_item_1, entries) {
            @Override public View getView(int pos, View recycled, ViewGroup parent) {
                TextView row = (TextView) super.getView(pos, recycled, parent);
                DocumentFile item = getItem(pos);
                row.setText((item.isDirectory() ? "▸  " : "•  ") + item.getName() + (item.isDirectory() ? "/" : ""));
                row.setTextColor(item.isDirectory() ? 0xFFFF7070 : 0xFFE4E4E4);
                row.setTextSize(15);
                row.setPadding(dp(14), dp(12), dp(14), dp(12));
                row.setBackgroundColor(0xFF1B1B1B);
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, position, id) -> {
            DocumentFile f = entries.get(position);
            if (f.isDirectory()) { current = f; refresh(); }
            else actions(f);
        });
        list.setOnItemLongClickListener((p, v, position, id) -> { actions(entries.get(position)); return true; });
        shell.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        Button back = button("Back to app");
        back.setOnClickListener(v -> finish());
        shell.addView(back, new LinearLayout.LayoutParams(-1, dp(48)));
        setContentView(shell);
    }

    private void pickTree() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, PICK_TREE);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_TREE || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try { getContentResolver().takePersistableUriPermission(uri, flags); } catch (SecurityException ignored) {}
        rootTree = DocumentFile.fromTreeUri(this, uri);
        current = rootTree;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(PREF_BROWSER, uri.toString()).apply();
        refresh();
    }

    private void refresh() {
        entries.clear();
        if (current != null && current.isDirectory()) {
            DocumentFile[] children = current.listFiles();
            if (children != null) Collections.addAll(entries, children);
            entries.sort((a, b) -> {
                if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
                String an = a.getName() == null ? "" : a.getName();
                String bn = b.getName() == null ? "" : b.getName();
                return an.compareToIgnoreCase(bn);
            });
        }
        if (adapter != null) adapter.notifyDataSetChanged();
        if (path != null) path.setText(current == null ? "Choose a folder to browse" : current.getName());
        if (up != null) up.setEnabled(current != null && current.getParentFile() != null);
    }

    private void goUp() {
        if (current == null) return;
        DocumentFile parent = current.getParentFile();
        if (parent != null) { current = parent; refresh(); }
    }

    private void makeFolder() {
        if (current == null || !current.canWrite()) { toast("Choose a writable folder first."); return; }
        EditText input = new EditText(this);
        input.setHint("Folder name");
        new AlertDialog.Builder(this).setTitle("New folder").setView(input)
            .setNegativeButton("Cancel", null).setPositiveButton("Create", (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) return;
                toast(current.createDirectory(name) == null ? "Create failed." : "Folder created.");
                refresh();
            }).show();
    }

    private void actions(DocumentFile f) {
        String[] options = f.isDirectory() ? new String[]{"Rename", "Delete", "Details"} : new String[]{"Rename", "Copy here", "Delete", "Details"};
        new AlertDialog.Builder(this).setTitle(f.getName()).setItems(options, (d, which) -> {
            String a = options[which];
            if (a.equals("Rename")) rename(f);
            else if (a.equals("Copy here")) copy(f);
            else if (a.equals("Delete")) delete(f);
            else details(f);
        }).show();
    }

    private void rename(DocumentFile f) {
        EditText input = new EditText(this);
        input.setText(f.getName());
        new AlertDialog.Builder(this).setTitle("Rename").setView(input).setNegativeButton("Cancel", null)
            .setPositiveButton("Rename", (d, w) -> {
                String name = input.getText().toString().trim();
                toast(name.isEmpty() ? "Name required." : (f.renameTo(name) ? "Renamed." : "Rename failed."));
                refresh();
            }).show();
    }

    private void copy(DocumentFile f) {
        if (f.isDirectory()) { toast("Folder copying isn't supported in this build."); return; }
        if (current == null || !current.canWrite()) { toast("Current folder is read-only."); return; }
        String name = f.getName() == null ? "copy" : "copy_" + f.getName();
        DocumentFile target = current.createFile(f.getType(), name);
        if (target == null) { toast("Could not create destination file."); return; }
        try (InputStream in = getContentResolver().openInputStream(f.getUri());
             OutputStream out = getContentResolver().openOutputStream(target.getUri(), "w")) {
            if (in == null || out == null) throw new IllegalStateException("File provider refused access.");
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            out.flush();
            toast("Copied: " + name);
        } catch (Exception ex) {
            target.delete();
            toast("Copy error: " + ex.getMessage());
        }
        refresh();
    }

    private void delete(DocumentFile f) {
        new AlertDialog.Builder(this).setTitle("Delete " + f.getName() + "?").setMessage("Remove this item from the selected folder?")
            .setNegativeButton("Cancel", null).setPositiveButton("Delete", (d, w) -> {
                toast(f.delete() ? "Deleted." : "Delete failed.");
                refresh();
            }).show();
    }

    private void details(DocumentFile f) {
        String message = "Name: " + f.getName() + "\nType: " + (f.getType() == null ? "Unknown" : f.getType()) +
            "\nSize: " + f.length() + " bytes\nModified: " + f.lastModified();
        new AlertDialog.Builder(this).setTitle("Details").setMessage(message).setPositiveButton("OK", null).show();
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
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
