package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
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
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.documentfile.provider.DocumentFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int REQUEST_FOLDER = 4101;
    private static final String PREFS = "export_settings";
    private static final String PREF_FOLDER = "folder_uri";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final List<AppEntry> allApps = new ArrayList<>();
    private final List<AppEntry> visibleApps = new ArrayList<>();

    private ArrayAdapter<AppEntry> adapter;
    private TextView selectedText;
    private TextView folderText;
    private TextView statusText;
    private Button exportButton;
    private ProgressBar progressBar;
    private AppEntry selectedApp;
    private AppEntry pendingExport;
    private Uri destinationTree;
    private boolean accessDialogShowing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        destinationTree = readSavedFolder();
        buildUi();
        refreshFolderLabel();
        loadApps();
        UpdateManager.check(this, false);
        requestAllFilesAccess();
    }


    private void requestAllFilesAccess() {
        if (android.os.Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()) return;
        if (accessDialogShowing) return;
        accessDialogShowing = true;
        new AlertDialog.Builder(this)
                .setTitle("Allow access to all files")
                .setMessage("Carchiver needs All files access to browse and manage files across shared storage. Android will open its permission screen; enable the access switch for Carchiver to continue.")
                .setCancelable(false)
                .setNegativeButton("Not now", (d, w) -> accessDialogShowing = false)
                .setPositiveButton("Grant access", (d, w) -> {
                    accessDialogShowing = false;
                    try {
                        Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                    } catch (Exception e) {
                        Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                        startActivity(intent);
                    }
                }).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (android.os.Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
            requestAllFilesAccess();
        }
    }

    private void buildUi() {
        int pad = dp(16);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(0xFF101010);

        TextView title = new TextView(this);
        title.setText("CARCHIVER");
        title.setTextSize(24);
        title.setTextColor(0xFFFF3030);
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(44)));

        TextView subtitle = new TextView(this);
        subtitle.setText("APK EXPORTER  •  FILES  •  UPDATES");
        subtitle.setTextSize(14);
        subtitle.setTextColor(0xFFB8B8B8);
        root.addView(subtitle, new LinearLayout.LayoutParams(-1, dp(34)));

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        Button fileManager = new Button(this);
        fileManager.setText("Carchiver");
        fileManager.setTextColor(0xFFFFFFFF);
        fileManager.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB51F26));
        fileManager.setOnClickListener(v -> startActivity(new Intent(this, CarchiverActivity.class)));
        tools.addView(fileManager, new LinearLayout.LayoutParams(0, dp(46), 1f));
        Button shizuku = new Button(this);
        shizuku.setText("Shizuku");
        shizuku.setTextColor(0xFFFFFFFF);
        shizuku.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB51F26));
        shizuku.setOnClickListener(v -> startActivity(new Intent(this, ShizukuActivity.class)));
        tools.addView(shizuku, new LinearLayout.LayoutParams(0, dp(46), 1f));
        Button updates = new Button(this);
        updates.setText("Updates");
        updates.setTextColor(0xFFFFFFFF);
        updates.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB51F26));
        updates.setOnClickListener(v -> UpdateManager.check(this, true));
        tools.addView(updates, new LinearLayout.LayoutParams(0, dp(46), 1f));
        root.addView(tools);
        Button codingAI = new Button(this); codingAI.setText("AI Coding Assistant"); codingAI.setTextColor(0xFFFFFFFF); codingAI.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF8BC34A)); codingAI.setOnClickListener(v -> startActivity(new Intent(this, CodingAssistantActivity.class))); root.addView(codingAI, new LinearLayout.LayoutParams(-1, dp(46)));

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Search installed apps");
        search.setTextColor(0xFFEAEAEA);
        search.setHintTextColor(0xFF8A8A8A);
        search.setBackgroundColor(0xFF222222);
        root.addView(search, new LinearLayout.LayoutParams(-1, dp(52)));

        ListView listView = new ListView(this);
        adapter = new ArrayAdapter<AppEntry>(this, android.R.layout.simple_list_item_1, visibleApps) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView row = (TextView) super.getView(position, convertView, parent);
                AppEntry entry = getItem(position);
                row.setText(entry.label + "\n" + entry.packageName);
                row.setTextSize(14);
                row.setPadding(dp(12), dp(10), dp(12), dp(10));
                row.setTextColor(entry == selectedApp ? 0xFFFF5A5A : 0xFFE5E5E5);
                row.setBackgroundColor(entry == selectedApp ? 0xFF3A1717 : 0xFF1B1B1B);
                return row;
            }
        };
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            selectedApp = visibleApps.get(position);
            selectedText.setText("Selected: " + selectedApp.label + "\n" + selectedApp.packageName);
            exportButton.setEnabled(true);
            adapter.notifyDataSetChanged();
        });
        root.addView(listView, new LinearLayout.LayoutParams(-1, 0, 1f));

        selectedText = new TextView(this);
        selectedText.setText("Select an app from the list.");
        selectedText.setTextSize(13);
        selectedText.setTextColor(0xFFE0E0E0);
        selectedText.setPadding(0, dp(8), 0, dp(8));
        root.addView(selectedText);

        folderText = new TextView(this);
        folderText.setTextSize(12);
        folderText.setTextColor(0xFFAAAAAA);
        root.addView(folderText);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        Button chooseFolder = new Button(this);
        chooseFolder.setText("Choose folder");
        chooseFolder.setTextColor(0xFFFFFFFF);
        chooseFolder.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB51F26));
        chooseFolder.setOnClickListener(v -> chooseFolder());
        buttons.addView(chooseFolder, new LinearLayout.LayoutParams(0, dp(52), 1f));

        exportButton = new Button(this);
        exportButton.setText("Export APK");
        exportButton.setTextColor(0xFFFFFFFF);
        exportButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB51F26));
        exportButton.setEnabled(false);
        exportButton.setOnClickListener(v -> beginExport());
        buttons.addView(exportButton, new LinearLayout.LayoutParams(0, dp(52), 1f));
        root.addView(buttons);

        progressBar = new ProgressBar(this);
        progressBar.setVisibility(View.GONE);
        root.addView(progressBar, new LinearLayout.LayoutParams(-1, dp(6)));

        statusText = new TextView(this);
        statusText.setText("Loading installed apps...");
        statusText.setTextSize(12);
        statusText.setTextColor(0xFFB8B8B8);
        root.addView(statusText, new LinearLayout.LayoutParams(-1, dp(38)));

        setContentView(root);

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterApps(s.toString());
            }
            @Override public void afterTextChanged(Editable s) { }
        });
    }

    private void loadApps() {
        statusText.setText("Reading installed apps...");
        executor.execute(() -> {
            List<AppEntry> found = new ArrayList<>();
            PackageManager pm = getPackageManager();
            try {
                List<ApplicationInfo> installed = pm.getInstalledApplications(PackageManager.GET_META_DATA);
                for (ApplicationInfo info : installed) {
                    if (getPackageName().equals(info.packageName)) continue;
                    if (pm.getLaunchIntentForPackage(info.packageName) == null) continue;

                    CharSequence label;
                    try {
                        label = pm.getApplicationLabel(info);
                    } catch (RuntimeException ex) {
                        label = info.packageName;
                    }
                    found.add(new AppEntry(String.valueOf(label), info.packageName, info));
                }
                Collections.sort(found, Comparator.comparing(a -> a.label.toLowerCase(Locale.ROOT)));
            } catch (SecurityException ex) {
                runOnUiThread(() -> statusText.setText("Android blocked access to the installed-app list."));
                return;
            }

            runOnUiThread(() -> {
                allApps.clear();
                allApps.addAll(found);
                filterApps("");
                statusText.setText(found.size() + " launchable apps found.");
            });
        });
    }

    private void filterApps(String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        visibleApps.clear();
        for (AppEntry app : allApps) {
            if (q.isEmpty()
                    || app.label.toLowerCase(Locale.ROOT).contains(q)
                    || app.packageName.toLowerCase(Locale.ROOT).contains(q)) {
                visibleApps.add(app);
            }
        }
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private void beginExport() {
        if (selectedApp == null) {
            Toast.makeText(this, "Select an app first.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (destinationTree == null) {
            pendingExport = selectedApp;
            chooseFolder();
        } else {
            confirmExport(selectedApp);
        }
    }

    private void confirmExport(AppEntry app) {
        new AlertDialog.Builder(this)
                .setTitle("Export " + app.label + "?")
                .setMessage("Copy the base APK and any split APK files into a folder named "
                        + safeName(app.label) + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Export", (dialog, which) -> exportApp(app))
                .show();
    }

    private void chooseFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_FOLDER);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_FOLDER || resultCode != RESULT_OK
                || data == null || data.getData() == null) return;

        destinationTree = data.getData();
        int flags = data.getFlags()
                & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            getContentResolver().takePersistableUriPermission(destinationTree, flags);
        } catch (SecurityException ignored) {
            // Some document providers do not offer persistable permissions.
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(PREF_FOLDER, destinationTree.toString()).apply();
        refreshFolderLabel();

        if (pendingExport != null) {
            AppEntry app = pendingExport;
            pendingExport = null;
            confirmExport(app);
        }
    }

    private Uri readSavedFolder() {
        String value = getSharedPreferences(PREFS, MODE_PRIVATE).getString(PREF_FOLDER, null);
        return value == null ? null : Uri.parse(value);
    }

    private void refreshFolderLabel() {
        folderText.setText(destinationTree == null
                ? "Export destination: not selected"
                : "Export destination: folder selected");
    }

    private void exportApp(AppEntry app) {
        exportButton.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        statusText.setText("Exporting " + app.label + "...");
        executor.execute(() -> {
            String message;
            try {
                DocumentFile root = DocumentFile.fromTreeUri(this, destinationTree);
                if (root == null || !root.canWrite()) {
                    throw new IllegalStateException("The selected folder is not writable. Choose it again.");
                }

                String folderName = safeName(app.label);
                DocumentFile appFolder = root.findFile(folderName);
                if (appFolder != null && !appFolder.isDirectory()) {
                    appFolder.delete();
                    appFolder = null;
                }
                if (appFolder == null) appFolder = root.createDirectory(folderName);
                if (appFolder == null) throw new IllegalStateException("Could not create the app folder.");

                int count = copyApk(new File(app.info.sourceDir), appFolder, "base.apk");
                String[] splits = app.info.splitSourceDirs;
                if (splits != null) {
                    for (int i = 0; i < splits.length; i++) {
                        String name = String.format(Locale.ROOT, "split_%02d.apk", i + 1);
                        count += copyApk(new File(splits[i]), appFolder, name);
                    }
                }
                message = "Export complete: " + count + " APK file(s) saved in " + folderName + ".";
            } catch (Exception ex) {
                String detail = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                message = "Export failed: " + detail;
            }

            String result = message;
            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                exportButton.setEnabled(selectedApp != null);
                statusText.setText(result);
                Toast.makeText(this, result, Toast.LENGTH_LONG).show();
            });
        });
    }

    private int copyApk(File source, DocumentFile destinationFolder, String outputName) throws Exception {
        if (!source.isFile() || !source.canRead()) {
            throw new IllegalStateException("Android did not allow reading " + source.getName());
        }

        DocumentFile old = destinationFolder.findFile(outputName);
        if (old != null) old.delete();
        DocumentFile target = destinationFolder.createFile(
                "application/vnd.android.package-archive", outputName);
        if (target == null) throw new IllegalStateException("Could not create " + outputName);

        try (InputStream input = new FileInputStream(source);
             OutputStream output = getContentResolver().openOutputStream(target.getUri(), "w")) {
            if (output == null) throw new IllegalStateException("Could not open the destination file.");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
            output.flush();
        } catch (Exception ex) {
            target.delete();
            throw ex;
        }
        return 1;
    }

    private String safeName(String value) {
        String cleaned = value.replaceAll("[^A-Za-z0-9._ -]", "_").trim();
        return cleaned.isEmpty() ? "ExportedApp" : cleaned;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    private static class AppEntry {
        final String label;
        final String packageName;
        final ApplicationInfo info;

        AppEntry(String label, String packageName, ApplicationInfo info) {
            this.label = label;
            this.packageName = packageName;
            this.info = info;
        }

        @Override
        public String toString() {
            return label + " (" + packageName + ")";
        }
    }
}
