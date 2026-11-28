package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

public class ShizukuActivity extends Activity {
    private static final int REQUEST_CODE=4103;
    private static final int BG=0xFF0B1115,SURFACE=0xFF121D23,ACCENT=0xFF82E6B2,TEXT=0xFFF1F7F4,MUTED=0xFF9BAEB0;
    private TextView status,detail;
    private final Shizuku.OnBinderReceivedListener received=this::refresh;
    private final Shizuku.OnBinderDeadListener dead=this::refresh;
    private final Shizuku.OnRequestPermissionResultListener listener=(code,result)->{if(code==REQUEST_CODE)refresh();};
    @Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);Shizuku.addBinderReceivedListenerSticky(received);Shizuku.addBinderDeadListener(dead);Shizuku.addRequestPermissionResultListener(listener);build();}
    private void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(13),dp(18),dp(20));root.setBackgroundColor(BG);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);TextView back=text("‹",29,ACCENT,true);back.setGravity(Gravity.CENTER);back.setOnClickListener(v->finish());top.addView(back,new LinearLayout.LayoutParams(dp(42),dp(44)));LinearLayout title=new LinearLayout(this);title.setOrientation(LinearLayout.VERTICAL);title.setPadding(dp(5),0,0,0);title.addView(text("SHIZUKU SETUP",20,TEXT,true));title.addView(text("CONNECTION & PERMISSIONS",9,MUTED,true));top.addView(title,new LinearLayout.LayoutParams(0,-2,1));root.addView(top);
        LinearLayout hero=card(0xFF17262D,18);hero.setOrientation(LinearLayout.VERTICAL);hero.setPadding(dp(16),dp(16),dp(16),dp(16));TextView cap=text("CONNECTION STATUS",10,ACCENT,true);hero.addView(cap);status=text("Checking Shizuku…",21,TEXT,true);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.topMargin=dp(10);hero.addView(status,sl);detail=text("Checking service and permission state.",12,MUTED,false);detail.setLineSpacing(dp(3),1f);LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(-1,-2);dl.topMargin=dp(5);hero.addView(detail,dl);Button refresh=button("REFRESH STATUS",false);refresh.setOnClickListener(v->refresh());LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(-1,dp(46));rl.topMargin=dp(14);hero.addView(refresh,rl);root.addView(hero);
        TextView steps=text("GET CONNECTED",10,ACCENT,true);LinearLayout.LayoutParams st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(20);root.addView(steps,st);
        root.addView(step("01","Install and open Shizuku","Install the Shizuku manager app, then start the service using the method supported by your device."),layoutMargin(10));
        root.addView(step("02","Start Shizuku service","Use wireless debugging or a supported root start method inside Shizuku. Carchiver cannot start the service by itself."),layoutMargin(8));
        root.addView(step("03","Grant Carchiver permission","When the service is active, tap the permission button below and approve the request in Shizuku."),layoutMargin(8));
        Button grant=button("REQUEST APP PERMISSION",true);grant.setOnClickListener(v->requestPermission());LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,dp(52));gp.topMargin=dp(16);root.addView(grant,gp);
        Button open=button("OPEN SHIZUKU MANAGER",false);open.setOnClickListener(v->{Intent i=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");if(i!=null)startActivity(i);else Toast.makeText(this,"Shizuku manager is not installed.",Toast.LENGTH_LONG).show();});LinearLayout.LayoutParams op=new LinearLayout.LayoutParams(-1,dp(48));op.topMargin=dp(8);root.addView(open,op);
        Button files=button("OPEN SHIZUKU FILES",false);files.setOnClickListener(v->startActivity(new Intent(this,ShizukuFileActivity.class)));LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,dp(48));fp.topMargin=dp(8);root.addView(files,fp);
        TextView foot=text("Shizuku access does not bypass every Android restriction. Some protected paths or actions may remain unavailable.",10,MUTED,false);foot.setLineSpacing(dp(3),1f);LinearLayout.LayoutParams fl=new LinearLayout.LayoutParams(-1,-2);fl.topMargin=dp(14);root.addView(foot,fl);setContentView(root);refresh();
    }
    private LinearLayout step(String num,String title,String body){LinearLayout box=card(SURFACE,14);box.setPadding(dp(12),dp(12),dp(12),dp(12));LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);TextView n=text(num,11,ACCENT,true);n.setGravity(Gravity.CENTER);n.setBackground(shape(0xFF203D34,dp(9),0));row.addView(n,new LinearLayout.LayoutParams(dp(38),dp(38)));LinearLayout copy=new LinearLayout(this);copy.setOrientation(LinearLayout.VERTICAL);copy.setPadding(dp(10),0,0,0);copy.addView(text(title,14,TEXT,true));TextView desc=text(body,11,MUTED,false);desc.setLineSpacing(dp(2),1f);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(3);copy.addView(desc,bp);row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));box.addView(row);return box;}
    private LinearLayout.LayoutParams layoutMargin(int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);return p;}
    private void refresh(){if(status==null)return;runOnUiThread(()->{if(!Shizuku.pingBinder()){status.setText("NOT RUNNING");detail.setText("Start Shizuku from its manager app. Then refresh this screen.");return;}if(Shizuku.isPreV11()){status.setText("API VERSION TOO OLD");detail.setText("Update Shizuku to API v11 or newer.");return;}boolean allowed=Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED;status.setText(allowed?"CONNECTED · PERMISSION GRANTED":"CONNECTED · PERMISSION NEEDED");detail.setText(allowed?"Carchiver is authorized. Open Shizuku Files to use the workspace.":"Service is active. Request Carchiver access and approve the prompt.");});}
    private void requestPermission(){if(!Shizuku.pingBinder()){new AlertDialog.Builder(this).setTitle("Shizuku is not running").setMessage("Start the Shizuku service first, then return here and refresh.").setPositiveButton("Open Shizuku",(d,w)->{Intent i=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");if(i!=null)startActivity(i);}).setNegativeButton("OK",null).show();return;}if(Shizuku.isPreV11()){Toast.makeText(this,"Update Shizuku to API v11 or newer.",Toast.LENGTH_LONG).show();return;}if(Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED){Toast.makeText(this,"Permission is already granted.",Toast.LENGTH_SHORT).show();refresh();}else Shizuku.requestPermission(REQUEST_CODE);}
    private LinearLayout card(int c,int r){LinearLayout l=new LinearLayout(this);l.setBackground(shape(c,dp(r),0xFF26383E));return l;}
    private GradientDrawable shape(int c,int r,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(r);if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    private Button button(String s,boolean p){Button b=new Button(this);b.setText(s);b.setTextSize(11);b.setAllCaps(false);b.setTypeface(null,Typeface.BOLD);b.setTextColor(p?0xFF092018:TEXT);b.setBackground(shape(p?ACCENT:SURFACE,dp(11),p?0:0xFF294039));return b;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    @Override protected void onDestroy(){Shizuku.removeBinderReceivedListener(received);Shizuku.removeBinderDeadListener(dead);Shizuku.removeRequestPermissionResultListener(listener);super.onDestroy();}
}