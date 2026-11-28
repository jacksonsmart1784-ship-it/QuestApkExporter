package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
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
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ShizukuFileActivity extends Activity {
    private String current="/storage/emulated/0";
    private final List<String> names=new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private TextView path,status;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();

    @Override public void onCreate(Bundle b){super.onCreate(b);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(10),dp(10),dp(10),dp(8));root.setBackgroundColor(0xFF101010);
        TextView title=new TextView(this);title.setText("SHIZUKU FILE ACCESS");title.setTextColor(0xFFFF4545);title.setTextSize(21);root.addView(title);
        path=new TextView(this);path.setTextColor(0xFFFFFFFF);path.setTextSize(13);root.addView(path);
        LinearLayout bar=new LinearLayout(this);Button up=button("Up");up.setOnClickListener(v->goUp());bar.addView(up,new LinearLayout.LayoutParams(0,dp(46),1));
        Button pathBtn=button("Path");pathBtn.setOnClickListener(v->enterPath());bar.addView(pathBtn,new LinearLayout.LayoutParams(0,dp(46),1));
        Button refresh=button("Refresh");refresh.setOnClickListener(v->load());bar.addView(refresh,new LinearLayout.LayoutParams(0,dp(46),1));root.addView(bar);
        ListView list=new ListView(this);adapter=new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,names){public android.view.View getView(int pos,android.view.View old,android.view.ViewGroup parent){TextView t=(TextView)super.getView(pos,old,parent);t.setTextColor(0xFFEDEDED);t.setPadding(dp(12),dp(12),dp(12),dp(12));t.setBackgroundColor(0xFF1B1B1B);return t;}};list.setAdapter(adapter);
        list.setOnItemClickListener((p,v,pos,id)->{String n=names.get(pos);if(n.equals(".."))goUp();else open(n);});root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        status=new TextView(this);status.setTextColor(0xFFAAAAAA);root.addView(status);
        Button back=button("Back");back.setOnClickListener(v->finish());root.addView(back,new LinearLayout.LayoutParams(-1,dp(46)));
        setContentView(root);load();
    }
    private void load(){path.setText(current);status.setText("Loading…");if(!Shizuku.pingBinder()||Shizuku.checkSelfPermission()!=android.content.pm.PackageManager.PERMISSION_GRANTED){status.setText("Shizuku not connected or permission not granted.");return;}
        worker.execute(()->{List<String> result=runShell("ls -1A "+quote(current));Collections.sort(result,String.CASE_INSENSITIVE_ORDER);runOnUiThread(()->{names.clear();if(!current.equals("/"))names.add("..");names.addAll(result);adapter.notifyDataSetChanged();status.setText(result.size()+" entries • Shell access");});});
    }
    private void open(String name){String next=current.equals("/")?"/"+name:current+"/"+name;worker.execute(()->{List<String> test=runShell("if [ -d "+quote(next)+" ]; then echo DIR; else echo FILE; fi");boolean dir=!test.isEmpty()&&test.get(0).equals("DIR");if(dir)runOnUiThread(()->{current=next;load();});else runOnUiThread(()->fileMenu(next));});}
    private void fileMenu(String file){new AlertDialog.Builder(this).setTitle(file.substring(file.lastIndexOf('/')+1)).setItems(new String[]{"Copy path","Delete"},(d,w)->{if(w==0){android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(android.content.ClipData.newPlainText("Path",file));toast("Path copied");}else confirmDelete(file);}).show();}
    private void confirmDelete(String f){new AlertDialog.Builder(this).setTitle("Delete file?").setMessage(f).setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->worker.execute(()->{runShell("rm -f "+quote(f));runOnUiThread(()->{toast("Delete command sent");load();});})).show();}
    private void enterPath(){EditText e=new EditText(this);e.setText(current);e.setSingleLine(true);new AlertDialog.Builder(this).setTitle("Go to path").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Go",(d,w)->{String p=e.getText().toString().trim();if(p.startsWith("/")){current=p;load();}}).show();}
    private void goUp(){if(current.equals("/"))return;int i=current.lastIndexOf('/');current=i<=0?"/":current.substring(0,i);load();}
    private List<String> runShell(String cmd){List<String> out=new ArrayList<>();try{java.lang.reflect.Method m=Shizuku.class.getDeclaredMethod("newProcess",String[].class,String[].class,String.class);m.setAccessible(true);Process p=(Process)m.invoke(null,new String[]{"sh","-c",cmd},null,null);try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream()))){String line;while((line=r.readLine())!=null)out.add(line);}try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getErrorStream()))){String line;while((line=r.readLine())!=null)out.add("! "+line);}p.waitFor();}catch(Exception e){out.add("ERROR: Shizuku shell failed: "+e.getMessage());}return out;}
    private String quote(String s){return "'"+s.replace("'","'\\''")+"'";}
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextColor(0xFFFFFFFF);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB51F26));return b;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
