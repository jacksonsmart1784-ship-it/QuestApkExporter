package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class UpdateManager {
    private static final String RELEASES = "https://api.github.com/repos/jacksonsmart1784-ship-it/QuestApkExporter/releases/latest";
    private static final ExecutorService worker = Executors.newSingleThreadExecutor();

    private UpdateManager() {}

    public static void check(Activity activity, boolean showNoUpdate) {
        worker.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(RELEASES).openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("User-Agent", "Carchiver-Updater");
                int response = connection.getResponseCode();
                if (response != HttpURLConnection.HTTP_OK) throw new Exception("GitHub returned HTTP " + response);
                StringBuilder json = new StringBuilder();
                try (InputStream in = connection.getInputStream()) {
                    byte[] buffer = new byte[4096];
                    int count;
                    while ((count = in.read(buffer)) != -1) json.append(new String(buffer, 0, count, "UTF-8"));
                }
                JSONObject release = new JSONObject(json.toString());
                String tag = release.optString("tag_name", "");
                if (tag.isEmpty()) throw new Exception("Release tag is missing");
                String latest = tag.replaceFirst("^[vV]", "");
                String current = BuildConfig.VERSION_NAME.replaceFirst("^[vV]", "");
                JSONArray assets = release.optJSONArray("assets");
                String apkUrl = null;
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject asset = assets.getJSONObject(i);
                        String name = asset.optString("name", "");
                        String candidate = asset.optString("browser_download_url", "");
                        if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".apk") && candidate.startsWith("https://")) {
                            apkUrl = candidate;
                            break;
                        }
                    }
                }
                final String downloadUrl = apkUrl;
                activity.runOnUiThread(() -> {
                    if (downloadUrl == null) {
                        if (showNoUpdate) new AlertDialog.Builder(activity).setTitle("Carchiver updates")
                                .setMessage("Release " + tag + " does not contain an APK file.")
                                .setPositiveButton("OK", null).show();
                        return;
                    }
                    if (compareVersions(latest, current) > 0) {
                        new AlertDialog.Builder(activity).setTitle("Update available")
                                .setMessage("Installed: " + BuildConfig.VERSION_NAME + "\nLatest: " + tag + "\n\nDownload and install?")
                                .setNegativeButton("Later", null)
                                .setPositiveButton("Update", (dialog, which) -> downloadAndInstall(activity, downloadUrl))
                                .show();
                    } else if (showNoUpdate) {
                        new AlertDialog.Builder(activity).setTitle("Carchiver is up to date")
                                .setMessage("Installed version: " + BuildConfig.VERSION_NAME + "\nLatest release: " + tag)
                                .setPositiveButton("OK", null).show();
                    }
                });
            } catch (Exception error) {
                String message = error.getMessage() == null ? error.toString() : error.getMessage();
                activity.runOnUiThread(() -> {
                    if (showNoUpdate) Toast.makeText(activity, "Update check failed: " + message, Toast.LENGTH_LONG).show();
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private static int compareVersions(String left, String right) {
        String[] a = left.split("[.-]");
        String[] b = right.split("[.-]");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int av = i < a.length ? number(a[i]) : 0;
            int bv = i < b.length ? number(b[i]) : 0;
            if (av != bv) return Integer.compare(av, bv);
        }
        return 0;
    }

    private static int number(String value) {
        try { return Integer.parseInt(value.replaceAll("[^0-9].*$", "")); }
        catch (Exception ignored) { return 0; }
    }

    private static void downloadAndInstall(Activity activity, String downloadUrl) {
        ProgressDialog progress = new ProgressDialog(activity);
        progress.setTitle("Carchiver updater");
        progress.setMessage("Downloading update…");
        progress.setIndeterminate(true);
        progress.setCancelable(false);
        progress.show();

        worker.execute(() -> {
            File apk = new File(activity.getCacheDir(), "carchiver-update.apk");
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(downloadUrl).openConnection();
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(45000);
                connection.setRequestProperty("User-Agent", "Carchiver-Updater");
                connection.setInstanceFollowRedirects(true);
                int response = connection.getResponseCode();
                if (response != HttpURLConnection.HTTP_OK) throw new Exception("APK download returned HTTP " + response);
                try (InputStream input = connection.getInputStream(); FileOutputStream output = new FileOutputStream(apk)) {
                    byte[] buffer = new byte[16384];
                    int count;
                    while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                    output.flush();
                }
                if (!apk.isFile() || apk.length() < 100000) throw new Exception("Downloaded APK appears incomplete");
                Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".files", apk);
                Intent install = new Intent(Intent.ACTION_VIEW);
                install.setDataAndType(uri, "application/vnd.android.package-archive");
                install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                activity.runOnUiThread(() -> {
                    if (progress.isShowing()) progress.dismiss();
                    try {
                        activity.startActivity(install);
                    } catch (Exception e) {
                        Toast.makeText(activity, "Installer could not open: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Exception error) {
                String message = error.getMessage() == null ? error.toString() : error.getMessage();
                activity.runOnUiThread(() -> {
                    if (progress.isShowing()) progress.dismiss();
                    Toast.makeText(activity, "Update download failed: " + message, Toast.LENGTH_LONG).show();
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }
}
