package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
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
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(RELEASES).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("User-Agent", "Carchiver-Updater");
                if (c.getResponseCode() != 200) throw new Exception("GitHub release check failed (HTTP " + c.getResponseCode() + ")");
                StringBuilder json = new StringBuilder();
                try (java.io.InputStream in = c.getInputStream()) {
                    byte[] b = new byte[4096]; int n;
                    while ((n = in.read(b)) != -1) json.append(new String(b, 0, n, "UTF-8"));
                }
                c.disconnect();
                JSONObject release = new JSONObject(json.toString());
                String tag = release.optString("tag_name", "");
                String latest = tag.replaceFirst("^[vV]", "");
                String current = BuildConfig.VERSION_NAME.replaceFirst("^[vV]", "");
                JSONArray assets = release.optJSONArray("assets");
                String apkUrl = null;
                if (assets != null) {
                    for (int i=0;i<assets.length();i++) {
                        JSONObject a=assets.getJSONObject(i);
                        String name=a.optString("name","");
                        if (name.toLowerCase().endsWith(".apk")) { apkUrl=a.optString("browser_download_url",null); break; }
                    }
                }
                String download = apkUrl;
                activity.runOnUiThread(() -> {
                    if (download == null || download.isEmpty()) {
                        if (showNoUpdate) new AlertDialog.Builder(activity).setTitle("Carchiver updates")
                                .setMessage("Latest release (" + tag + ") has no APK asset attached yet.")
                                .setPositiveButton("OK",null).show();
                        return;
                    }
                    if (compareVersions(latest,current) > 0) {
                        new AlertDialog.Builder(activity).setTitle("Update available")
                                .setMessage("Installed: " + BuildConfig.VERSION_NAME + "\nLatest: " + tag + "\n\nDownload and install the update?")
                                .setNegativeButton("Later",null)
                                .setPositiveButton("Update", (d,w) -> downloadAndInstall(activity, download))
                                .show();
                    } else if (showNoUpdate) {
                        new AlertDialog.Builder(activity).setTitle("Carchiver is up to date")
                                .setMessage("Installed version: " + BuildConfig.VERSION_NAME + "\nLatest release: " + tag)
                                .setPositiveButton("OK",null).show();
                    }
                });
            } catch (Exception ex) {
                activity.runOnUiThread(() -> {
                    if (showNoUpdate) Toast.makeText(activity, "Update check failed: " + ex.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private static int compareVersions(String a, String b) {
        String[] x=a.split("[.-]"), y=b.split("[.-]");
        for (int i=0;i<Math.max(x.length,y.length);i++) {
            int xi=i<x.length?number(x[i]):0, yi=i<y.length?number(y[i]):0;
            if (xi != yi) return Integer.compare(xi,yi);
        }
        return 0;
    }
    private static int number(String s) {
        try { return Integer.parseInt(s.replaceAll("[^0-9].*$","")); } catch (Exception e) { return 0; }
    }

    private static void downloadAndInstall(Activity activity, String url) {
        worker.execute(() -> {
            File apk = new File(activity.getCacheDir(), "carchiver-update.apk");
            try {
                HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
                c.setConnectTimeout(15000); c.setReadTimeout(30000);
                c.setRequestProperty("User-Agent","Carchiver-Updater");
                if (c.getResponseCode()!=200) throw new Exception("Download failed (HTTP "+c.getResponseCode()+")");
                try (java.io.InputStream in=c.getInputStream(); FileOutputStream out=new FileOutputStream(apk)) {
                    byte[] buffer=new byte[8192]; int n; while((n=in.read(buffer))!=-1) out.write(buffer,0,n);
                }
                c.disconnect();
                Uri uri=FileProvider.getUriForFile(activity, activity.getPackageName()+".files", apk);
                Intent install=new Intent(Intent.ACTION_VIEW);
                install.setDataAndType(uri,"application/vnd.android.package-archive");
                install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.runOnUiThread(() -> {
                    try { activity.startActivity(install); }
                    catch(Exception e){ Toast.makeText(activity,"Could not open package installer: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
                });
            } catch(Exception e) {
                activity.runOnUiThread(() -> { progress.dismiss(); Toast.makeText(activity,"Update download failed: "+e.getMessage(),Toast.LENGTH_LONG).show(); });
            } finally {
                if(apk.exists()) apk.deleteOnExit();
            }
        });
    }
}
