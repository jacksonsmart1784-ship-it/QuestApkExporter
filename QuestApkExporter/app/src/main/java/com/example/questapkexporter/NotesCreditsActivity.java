package com.example.questapkexporter;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class NotesCreditsActivity extends Activity {
    private static final int BG=0xFF0B1115,SURFACE=0xFF121D23,ACCENT=0xFF82E6B2,TEXT=0xFFF1F7F4,MUTED=0xFF9BAEB0;
    @Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);show();}
    private void show(){
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(BG);
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(18),dp(15),dp(18),dp(26));scroll.addView(page);
        TextView back=text("‹  HOME",11,ACCENT,true);back.setPadding(0,dp(7),0,dp(9));back.setOnClickListener(v->finish());page.addView(back);
        page.addView(text("NOTES & CREDITS",23,TEXT,true));
        TextView subtitle=text("RELEASE HISTORY  ·  THANKS  ·  INFO",9,MUTED,true);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(3);page.addView(subtitle,sp);
        add(page,section("LATEST RELEASE NOTES","Carchiver redesign · Shizuku-first home","• Shizuku Files is the primary home workspace\n• Rebuilt APK exporter screen with app search and selected-app focus\n• Reworked Shizuku setup steps and live permission status\n• Gemini assistant prompt now lives on the home screen\n• Removed the old standalone File Manager shortcut\n• Notes & Credits are available directly from home\n• New-version notice appears once after each app version is installed"));
        add(page,section("PREVIOUS RELEASE","Dashboard refresh","• Dark interface with green accent\n• Shizuku status badge\n• Gemini API configuration stored locally\n• APK export destination remembered\n• Update checker and signed APK installer"));
        add(page,section("CREDITS","Project and integrations","Carchiver · project and UI integration\nShizuku · Android service bridge\nGemini · AI assistant API\nAndroid · platform and document picker\nOpen-source libraries · see project build files and licenses"));
        add(page,section("SAFETY & PERMISSIONS","A quick reminder","Carchiver only uses permissions you approve. Shizuku permission is separate from Android storage permissions. Review any file action before confirming, and keep your API key private."));
        setContentView(scroll);
    }
    private void add(LinearLayout page,LinearLayout card){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(11);page.addView(card,p);}
    private LinearLayout section(String title,String subtitle,String body){LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(14),dp(14),dp(14));card.setBackground(shape(SURFACE,dp(15)));card.addView(text(title,11,ACCENT,true));TextView sub=text(subtitle,15,TEXT,true);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.topMargin=dp(8);card.addView(sub,sl);TextView b=text(body,12,MUTED,false);b.setLineSpacing(dp(3),1f);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2);bl.topMargin=dp(8);card.addView(b,bl);return card;}
    private GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(r);d.setStroke(dp(1),0xFF26383E);return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
}