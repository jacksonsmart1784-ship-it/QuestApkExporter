package com.example.questapkexporter;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

public class DashboardActivity extends Activity {
    private static final int BG = 0xFF0B1115;
    private static final int SURFACE = 0xFF121D23;
    private static final int SURFACE_2 = 0xFF17262D;
    private static final int ACCENT = 0xFF82E6B2;
    private static final int TEXT = 0xFFF1F7F4;
    private static final int MUTED = 0xFF9BAEB0;
    private TextView shizukuStatus;
    private TextView aiStatus;
    private EditText prompt;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        buildDashboard();
        showVersionNotice();
    }

    @Override protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void buildDashboard() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(14), dp(18), dp(28));
        scroll.addView(page);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(0, dp(4), 0, dp(16));
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        TextView name = text("CARCHIVER", 23, TEXT, true);
        name.setLetterSpacing(0.08f);
        brand.addView(name);
        brand.addView(text("DEVICE FILES  /  APK TOOLS  /  AI", 10, MUTED, true));
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView version = text("1.3", 12, ACCENT, true);
        version.setGravity(Gravity.CENTER);
        version.setBackground(shape(SURFACE_2, dp(12), 0, 0));
        top.addView(version, new LinearLayout.LayoutParams(dp(48), dp(32)));
        page.addView(top);

        TextView welcome = text("Your files,\nunder control.", 31, TEXT, true);
        welcome.setLineSpacing(dp(1), 1f);
        page.addView(welcome);
        TextView intro = text("A cleaner workspace for your Android device.", 14, MUTED, false);
        LinearLayout.LayoutParams introLp = new LinearLayout.LayoutParams(-1, -2);
        introLp.topMargin = dp(5);
        introLp.bottomMargin = dp(19);
        page.addView(intro, introLp);

        LinearLayout hero = card(SURFACE_2, 20);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(17), dp(17), dp(17), dp(17));
        LinearLayout heroTop = new LinearLayout(this);
        heroTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = text("YOUR PRIMARY WORKSPACE", 10, ACCENT, true);
        label.setLetterSpacing(0.1f);
        heroTop.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        TextView badge = text("01  /  FILES", 10, MUTED, true);
        heroTop.addView(badge);
        hero.addView(heroTop);

        TextView heroTitle = text("Shizuku Files", 25, TEXT, true);
        LinearLayout.LayoutParams htlp = new LinearLayout.LayoutParams(-1, -2);
        htlp.topMargin = dp(13);
        hero.addView(heroTitle, htlp);
        TextView heroDesc = text("Browse your device from one simple place. Open folders, inspect files, copy paths and manage items with Shizuku access.", 13, MUTED, false);
        heroDesc.setLineSpacing(dp(3), 1.0f);
        LinearLayout.LayoutParams hdlp = new LinearLayout.LayoutParams(-1, -2);
        hdlp.topMargin = dp(5);
        hero.addView(heroDesc, hdlp);

        shizukuStatus = text("CHECKING SHIZUKU…", 11, ACCENT, true);
        shizukuStatus.setPadding(dp(11), dp(8), dp(11), dp(8));
        shizukuStatus.setBackground(shape(0xFF203D34, dp(9), 0, 0));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, -2);
        slp.topMargin = dp(14);
        hero.addView(shizukuStatus, slp);

        Button openFiles = primaryButton("OPEN SHIZUKU FILES  →");
        openFiles.setOnClickListener(v -> startActivity(new Intent(this, ShizukuFileActivity.class)));
        LinearLayout.LayoutParams oflp = new LinearLayout.LayoutParams(-1, dp(52));
        oflp.topMargin = dp(14);
        hero.addView(openFiles, oflp);
        page.addView(hero);

        LinearLayout ai = card(SURFACE, 18);
        ai.setOrientation(LinearLayout.VERTICAL);
        ai.setPadding(dp(16), dp(15), dp(16), dp(16));
        LinearLayout aiHead = new LinearLayout(this);
        aiHead.setGravity(Gravity.CENTER_VERTICAL);
        aiHead.addView(text("CARCHIVER AI", 11, ACCENT, true), new LinearLayout.LayoutParams(0, -2, 1));
        aiHead.addView(text("GEMINI 2.5 FLASH", 9, MUTED, true));
        ai.addView(aiHead);
        TextView aiTitle = text("What can I help you with?", 20, TEXT, true);
        LinearLayout.LayoutParams ailp = new LinearLayout.LayoutParams(-1, -2);
        ailp.topMargin = dp(9);
        ai.addView(aiTitle, ailp);
        ai.addView(text("Ask about Android, files, APKs or code. Your Gemini key stays on this device.", 12, MUTED, false));
        prompt = new EditText(this);
        prompt.setSingleLine(true);
        prompt.setTextSize(14);
        prompt.setTextColor(TEXT);
        prompt.setHintTextColor(0xFF71868A);
        prompt.setHint("Ask Carchiver AI…");
        prompt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        prompt.setPadding(dp(13), 0, dp(13), 0);
        prompt.setBackground(shape(0xFF0C151A, dp(11), 0xFF2A4148, dp(1)));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, dp(49));
        plp.topMargin = dp(13);
        ai.addView(prompt, plp);
        Button ask = primaryButton("ASK AI  ↗");
        ask.setOnClickListener(v -> openAi());
        LinearLayout.LayoutParams askLp = new LinearLayout.LayoutParams(-1, dp(47));
        askLp.topMargin = dp(9);
        ai.addView(ask, askLp);
        aiStatus = text("", 10, MUTED, false);
        LinearLayout.LayoutParams ast = new LinearLayout.LayoutParams(-1, -2);
        ast.topMargin = dp(8);
        ai.addView(aiStatus, ast);
        LinearLayout.LayoutParams ail = new LinearLayout.LayoutParams(-1, -2);
        ail.topMargin = dp(14);
        page.addView(ai, ail);

        LinearLayout quickLabel = new LinearLayout(this);
        quickLabel.setGravity(Gravity.CENTER_VERTICAL);
        TextView tools = text("QUICK ACCESS", 11, MUTED, true);
        tools.setLetterSpacing(0.1f);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(-1, -2);
        qlp.topMargin = dp(21);
        qlp.bottomMargin = dp(9);
        page.addView(tools, qlp);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.addView(actionTile("APK Exporter", "Back up installed apps", "APK", () -> startActivity(new Intent(this, MainActivity.class))), weighted());
        View gap = new View(this);
        row1.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        row1.addView(actionTile("Notes & Credits", "Release notes and project info", "NOTES", () -> startActivity(new Intent(this, NotesCreditsActivity.class))), weighted());
        page.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(-1, -2);
        r2lp.topMargin = dp(10);
        row2.addView(actionTile("Shizuku Setup", "Connect and grant access", "ACCESS", () -> startActivity(new Intent(this, ShizukuActivity.class))), weighted());
        View gap2 = new View(this);
        row2.addView(gap2, new LinearLayout.LayoutParams(dp(10), 1));
        row2.addView(actionTile("Check Updates", "Find the latest build", "UPDATE", () -> UpdateManager.check(this, true)), weighted());
        page.addView(row2);

        TextView footer = text("CARCHIVER  •  BUILT FOR ANDROID", 9, 0xFF62777B, true);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, dp(35));
        flp.topMargin = dp(17);
        page.addView(footer, flp);

        setContentView(scroll);
        refreshStatus();
    }

\n    private void showVersionNotice() {\n        String version = BuildConfig.VERSION_NAME;\n        android.content.SharedPreferences prefs = getSharedPreferences("release_notice", MODE_PRIVATE);\n        if (version.equals(prefs.getString("seen_version", ""))) return;\n        prefs.edit().putString("seen_version", version).apply();\n        new android.app.AlertDialog.Builder(this)\n            .setTitle("⚠ NEW CARCHIVER UPDATE")\n            .setMessage("Version " + version + " installed\\n\\nNEW IN THIS UPDATE\\n• Shizuku-first home workspace\\n• Redesigned APK exporter and Shizuku setup\\n• File Manager removed from home and app navigation\\n• Notes & Credits added to home\\n• New-version notice appears once per version\\n\\nOpen Notes & Credits to read the full release notes.")\n            .setPositiveButton("VIEW NOTES", (dialog, which) -> startActivity(new Intent(this, NotesCreditsActivity.class)))\n            .setNegativeButton("OK", null).show();\n    }\n\n    private void openAi() {
        String question = prompt.getText().toString().trim();
        Intent intent = new Intent(this, CodingAssistantActivity.class);
        if (!question.isEmpty()) intent.putExtra("initial_prompt", question);
        startActivity(intent);
    }

    private void refreshStatus() {
        if (shizukuStatus != null) {
            if (!Shizuku.pingBinder()) shizukuStatus.setText("●  SHIZUKU NOT RUNNING  ·  TAP SETUP BELOW");
            else if (Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) shizukuStatus.setText("●  CONNECTED  ·  PERMISSION GRANTED");
            else shizukuStatus.setText("●  CONNECTED  ·  PERMISSION NEEDED");
        }
        if (aiStatus != null) {
            boolean configured = !getSharedPreferences("carchiver_ai", MODE_PRIVATE).getString("key", "").isEmpty();
            aiStatus.setText(configured ? "Gemini API key saved on this device." : "Add a Gemini API key in AI chat to start using the assistant.");
        }
    }

    private LinearLayout actionTile(String title, String description, String tag, Runnable action) {
        LinearLayout box = card(SURFACE, 15);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(13), dp(13), dp(12), dp(13));
        TextView marker = text(tag, 9, ACCENT, true);
        marker.setLetterSpacing(0.1f);
        box.addView(marker);
        TextView heading = text(title, 16, TEXT, true);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.topMargin = dp(10);
        box.addView(heading, hlp);
        TextView sub = text(description, 11, MUTED, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(3);
        box.addView(sub, slp);
        box.setOnClickListener(v -> action.run());
        box.setForeground(ripple());
        return box;
    }

    private LinearLayout.LayoutParams weighted() { return new LinearLayout.LayoutParams(0, -2, 1); }
    private LinearLayout card(int color, int radius) {
        LinearLayout l = new LinearLayout(this);
        l.setBackground(shape(color, dp(radius), 0xFF24363C, dp(1)));
        return l;
    }
    private Button primaryButton(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(0xFF092018);
        b.setBackground(shape(ACCENT, dp(12), 0, 0));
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
    private GradientDrawable shape(int color, int radius, int strokeColor, int strokeWidth) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        if (strokeWidth > 0) d.setStroke(strokeWidth, strokeColor);
        return d;
    }
    private android.graphics.drawable.Drawable ripple() {
        android.util.TypedValue out = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, out, true);
        return getDrawable(out.resourceId);
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}