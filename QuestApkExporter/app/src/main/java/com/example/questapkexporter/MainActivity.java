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
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
    private static final int REQUEST_FOLDER=4101;
    private static final String PREFS="export_settings", PREF_FOLDER="folder_uri";
    private static final int BG=0xFF0B1115, SURFACE=0xFF121D23, ACCENT=0xFF82E6B2, TEXT=0xFFF1F7F4, MUTED=0xFF9BAEB0;
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private final List<AppEntry> allApps=new ArrayList<>(), visibleApps=new ArrayList<>();
    private ArrayAdapter<AppEntry> adapter;
    private TextView selection,destination,status,count;
    private Button export;
    private ProgressBar progress;
    private AppEntry selected,pending;
    private Uri folder;
    private boolean accessDialogShowing;

    @Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);folder=readSavedFolder();buildUi();loadApps();requestAccess();}
    private void buildUi(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(12),dp(16),dp(12));root.setBackgroundColor(BG);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back=text("‹",29,ACCENT,true);back.setGravity(Gravity.CENTER);back.setOnClickListener(v->finish());header.addView(back,new LinearLayout.LayoutParams(dp(42),dp(42)));
        LinearLayout titleBox=new LinearLayout(this);titleBox.setOrientation(LinearLayout.VERTICAL);titleBox.setPadding(dp(5),0,0,0);
        titleBox.addView(text("APK EXPORTER",20,TEXT,true));titleBox.addView(text("BACKUP INSTALLED APPS",9,MUTED,true));header.addView(titleBox,new LinearLayout.LayoutParams(0,-2,1));
        TextView tag=text("EXPORT",10,ACCENT,true);tag.setGravity(Gravity.CENTER);tag.setPadding(dp(10),dp(7),dp(10),dp(7));tag.setBackground(shape(SURFACE,dp(9),0xFF294039));header.addView(tag);root.addView(header);
        LinearLayout intro=card(SURFACE,15);intro.setOrientation(LinearLayout.VERTICAL);intro.setPadding(dp(14),dp(12),dp(14),dp(12));
        intro.addView(text("Select an app to export its APK files.",14,TEXT,true));
        intro.addView(text("Exports include base.apk and available split APKs. Choose a destination folder once; it is remembered.",11,MUTED,false));
        LinearLayout.LayoutParams ilp=new LinearLayout.LayoutParams(-1,-2);ilp.topMargin=dp(10);root.addView(intro,ilp);
        EditText search=new EditText(this);search.setSingleLine(true);search.setTextColor(TEXT);search.setHintTextColor(0xFF71868A);search.setHint("Search apps or package names");search.setPadding(dp(12),0,dp(12),0);search.setBackground(shape(SURFACE,dp(11),0xFF263B41));LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,dp(47));slp.topMargin=dp(11);root.addView(search,slp);
        count=text("Loading installed apps…",10,MUTED,false);LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,dp(26));clp.topMargin=dp(4);root.addView(count,clp);
        ListView list=new ListView(this);list.setDivider(new android.graphics.drawable.ColorDrawable(0xFF203037));list.setDividerHeight(dp(1));list.setBackgroundColor(BG);
        adapter=new ArrayAdapter<AppEntry>(this,android.R.layout.simple_list_item_1,visibleApps){
            @Override public View getView(int position,View convert,ViewGroup parent){
                AppEntry app=getItem(position);LinearLayout row=new LinearLayout(MainActivity.this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(10),dp(5),dp(10),dp(5));
                TextView icon=text("APK",10,ACCENT,true);icon.setGravity(Gravity.CENTER);icon.setBackground(shape(0xFF203D34,dp(9),0));row.addView(icon,new LinearLayout.LayoutParams(dp(42),dp(42)));
                LinearLayout info=new LinearLayout(MainActivity.this);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(dp(10),0,0,0);TextView name=text(app.label,14,app==selected?ACCENT:TEXT,true);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(name);TextView pkg=text(app.packageName,10,MUTED,false);pkg.setSingleLine(true);pkg.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);info.addView(pkg);row.addView(info,new LinearLayout.LayoutParams(0,-2,1));TextView arrow=text(app==selected?"✓":"›",20,app==selected?ACCENT:MUTED,true);arrow.setGravity(Gravity.CENTER);row.addView(arrow,new LinearLayout.LayoutParams(dp(26),dp(42)));row.setBackgroundColor(app==selected?0xFF1A3029:BG);return row;
            }
        };
        list.setAdapter(adapter);list.setOnItemClickListener((p,v,pos,id)->{selected=visibleApps.get(pos);selection.setText("Selected  ·  "+selected.label);export.setEnabled(true);adapter.notifyDataSetChanged();});
        root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bottom=card(0xFF17262D,15);bottom.setOrientation(LinearLayout.VERTICAL);bottom.setPadding(dp(12),dp(10),dp(12),dp(11));
        selection=text("No app selected",12,TEXT,true);bottom.addView(selection);
        destination=text(folder==null?"Destination not selected":"Destination folder saved",10,MUTED,false);LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(-1,-2);dl.topMargin=dp(4);bottom.addView(destination,dl);
        LinearLayout actions=new LinearLayout(this);Button choose=button("DESTINATION",false);choose.setOnClickListener(v->chooseFolder());actions.addView(choose,new LinearLayout.LayoutParams(0,dp(47),1));
        export=button("EXPORT APK",true);export.setEnabled(false);export.setOnClickListener(v->beginExport());LinearLayout.LayoutParams el=new LinearLayout.LayoutParams(0,dp(47),1);el.leftMargin=dp(8);actions.addView(export,el);
        LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(-1,-2);al.topMargin=dp(9);bottom.addView(actions,al);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setVisibility(View.GONE);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(4));pp.topMargin=dp(8);bottom.addView(progress,pp);
        status=text("Choose an app, then export.",10,MUTED,false);LinearLayout.LayoutParams st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(7);bottom.addView(status,st);
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2);bl.topMargin=dp(9);root.addView(bottom,bl);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int c,int a){}public void onTextChanged(CharSequence s,int start,int before,int count){filter(s.toString());}public void afterTextChanged(Editable e){}});
        setContentView(root);
    }
    private void loadApps(){executor.execute(()->{List<AppEntry> found=new ArrayList<>();PackageManager pm=getPackageManager();try{for(ApplicationInfo info:pm.getInstalledApplications(PackageManager.GET_META_DATA)){if(getPackageName().equals(info.packageName)||pm.getLaunchIntentForPackage(info.packageName)==null)continue;String label;try{label=String.valueOf(pm.getApplicationLabel(info));}catch(Exception e){label=info.packageName;}found.add(new AppEntry(label,info.packageName,info));}Collections.sort(found,Comparator.comparing(a->a.label.toLowerCase(Locale.ROOT)));}catch(SecurityException e){runOnUiThread(()->status.setText("Android blocked installed-app access."));return;}runOnUiThread(()->{allApps.clear();allApps.addAll(found);filter("");count.setText(found.size()+" apps available  ·  Select one to export");});});}
    private void filter(String query){String q=query.trim().toLowerCase(Locale.ROOT);visibleApps.clear();for(AppEntry a:allApps)if(q.isEmpty()||a.label.toLowerCase(Locale.ROOT).contains(q)||a.packageName.toLowerCase(Locale.ROOT).contains(q))visibleApps.add(a);if(adapter!=null)adapter.notifyDataSetChanged();if(count!=null)count.setText(visibleApps.size()+" matching apps");}
    private void beginExport(){if(selected==null){toast("Select an app first");return;}if(folder==null){pending=selected;chooseFolder();}else confirm(selected);}
    private void confirm(AppEntry app){new AlertDialog.Builder(this).setTitle("Export "+app.label+"?").setMessage("Save base APK and split APKs in a folder named "+safeName(app.label)+".").setNegativeButton("Cancel",null).setPositiveButton("Export", (d,w)->exportApp(app)).show();}
    private void chooseFolder(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,REQUEST_FOLDER);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=REQUEST_FOLDER||result!=RESULT_OK||data==null||data.getData()==null)return;folder=data.getData();int flags=data.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);try{getContentResolver().takePersistableUriPermission(folder,flags);}catch(SecurityException ignored){}getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString(PREF_FOLDER,folder.toString()).apply();destination.setText("Destination folder saved");if(pending!=null){AppEntry app=pending;pending=null;confirm(app);}}
    private Uri readSavedFolder(){String value=getSharedPreferences(PREFS,MODE_PRIVATE).getString(PREF_FOLDER,null);return value==null?null:Uri.parse(value);}
    private void requestAccess(){if(android.os.Build.VERSION.SDK_INT<30||Environment.isExternalStorageManager()||accessDialogShowing)return;accessDialogShowing=true;new AlertDialog.Builder(this).setTitle("App list access").setMessage("Android requires special access to list installed applications. Enable it if prompted.").setNegativeButton("Later",(d,w)->accessDialogShowing=false).setPositiveButton("Settings",(d,w)->{accessDialogShowing=false;try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,Uri.parse("package:"+getPackageName())));}catch(Exception e){startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));}}).show();}
    private void exportApp(AppEntry app){export.setEnabled(false);progress.setVisibility(View.VISIBLE);status.setText("Exporting "+app.label+"…");executor.execute(()->{String result;try{DocumentFile root=DocumentFile.fromTreeUri(this,folder);if(root==null||!root.canWrite())throw new IllegalStateException("Destination is not writable; select it again.");String name=safeName(app.label);DocumentFile appDir=root.findFile(name);if(appDir!=null&&!appDir.isDirectory()){appDir.delete();appDir=null;}if(appDir==null)appDir=root.createDirectory(name);if(appDir==null)throw new IllegalStateException("Unable to create destination folder");int total=copy(new File(app.info.sourceDir),appDir,"base.apk");String[] splits=app.info.splitSourceDirs;if(splits!=null)for(int n=0;n<splits.length;n++)total+=copy(new File(splits[n]),appDir,String.format(Locale.ROOT,"split_%02d.apk",n+1));result="Export completed · "+total+" APK file(s) · "+name;}catch(Exception e){result="Export failed: "+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}String msg=result;runOnUiThread(()->{progress.setVisibility(View.GONE);export.setEnabled(selected!=null);status.setText(msg);Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});});}
    private int copy(File src,DocumentFile dst,String name)throws Exception{if(!src.isFile()||!src.canRead())throw new IllegalStateException("Cannot read "+src.getName());DocumentFile old=dst.findFile(name);if(old!=null)old.delete();DocumentFile target=dst.createFile("application/vnd.android.package-archive",name);if(target==null)throw new IllegalStateException("Could not create "+name);try(InputStream in=new FileInputStream(src);OutputStream out=getContentResolver().openOutputStream(target.getUri(),"w")){if(out==null)throw new IllegalStateException("Cannot open destination");byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);out.flush();}catch(Exception e){target.delete();throw e;}return 1;}
    private String safeName(String s){String v=s.replaceAll("[^A-Za-z0-9._ -]","_").trim();return v.isEmpty()?"AppExport":v;}
    private LinearLayout card(int c,int r){LinearLayout l=new LinearLayout(this);l.setBackground(shape(c,dp(r),0xFF26383E));return l;}
    private GradientDrawable shape(int c,int r,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    private Button button(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setTextSize(11);b.setAllCaps(false);b.setTypeface(null,Typeface.BOLD);b.setTextColor(primary?0xFF092018:TEXT);b.setBackground(shape(primary?ACCENT:SURFACE,dp(11),primary?0:0xFF294039));return b;}
    private TextView text(String s,int size,int c,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(c);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    @Override protected void onDestroy(){executor.shutdown();super.onDestroy();}
    private static class AppEntry{final String label,packageName;final ApplicationInfo info;AppEntry(String l,String p,ApplicationInfo i){label=l;packageName=p;info=i;}}
}