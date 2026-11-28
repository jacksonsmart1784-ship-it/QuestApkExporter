package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CodingAssistantActivity extends Activity {
    private static final String PREF="carchiver_ai";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private JSONArray messages=new JSONArray();
    private LinearLayout conversation;
    private EditText input;
    private TextView status;
    private String apiKey;
    @Override public void onCreate(Bundle b){super.onCreate(b);apiKey=getSharedPreferences(PREF,MODE_PRIVATE).getString("key","");build();if(apiKey.isEmpty())keyDialog();}
    private void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(10),dp(8),dp(10),dp(8));root.setBackgroundColor(0xFF151719);
        TextView title=new TextView(this);title.setText("CARCHIVER AI • CODING ASSISTANT");title.setTextColor(0xFF8BC34A);title.setTextSize(18);title.setGravity(Gravity.CENTER_VERTICAL);root.addView(title,new LinearLayout.LayoutParams(-1,dp(48)));
        status=new TextView(this);status.setText("Ask coding questions, debug errors, or request snippets.");status.setTextColor(0xFFAAAAAA);root.addView(status,new LinearLayout.LayoutParams(-1,dp(34)));
        ScrollView scroll=new ScrollView(this);conversation=new LinearLayout(this);conversation.setOrientation(1);conversation.setPadding(dp(4),dp(4),dp(4),dp(4));scroll.addView(conversation);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bar=new LinearLayout(this);bar.setOrientation(0);input=new EditText(this);input.setHint("Ask about code…");input.setTextColor(0xFFFFFFFF);input.setHintTextColor(0xFF888888);input.setBackgroundColor(0xFF282B2D);bar.addView(input,new LinearLayout.LayoutParams(0,dp(52),1));
        Button send=new Button(this);send.setText("Send");send.setOnClickListener(v->send());bar.addView(send,new LinearLayout.LayoutParams(dp(82),dp(52)));root.addView(bar);
        Button key=new Button(this);key.setText("Set / change API key");key.setOnClickListener(v->keyDialog());root.addView(key,new LinearLayout.LayoutParams(-1,dp(42)));
        Button clear=new Button(this);clear.setText("New chat");clear.setOnClickListener(v->{messages=new JSONArray();conversation.removeAllViews();status.setText("New conversation started.");});root.addView(clear,new LinearLayout.LayoutParams(-1,dp(42)));
        setContentView(root);
    }
    private void keyDialog(){EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);e.setHint("OpenAI API key");e.setText(apiKey);new AlertDialog.Builder(this).setTitle("Coding assistant API key").setMessage("Uses OpenAI API. Your key is saved locally in this app's preferences. API usage may incur charges.").setView(e).setNegativeButton("Later",null).setPositiveButton("Save", (d,w)->{apiKey=e.getText().toString().trim();getSharedPreferences(PREF,MODE_PRIVATE).edit().putString("key",apiKey).apply();status.setText(apiKey.isEmpty()?"No API key set.":"API key saved locally.");}).show();}
    private void send(){String prompt=input.getText().toString().trim();if(prompt.isEmpty())return;if(apiKey.isEmpty()){keyDialog();return;}input.setText("");addBubble("You",prompt,false);messages.put(new JSONObject().put("role","user").put("content",prompt));status.setText("Thinking…");worker.execute(()->{try{String answer=request();runOnUiThread(()->{messages.put(new JSONObject().put("role","assistant").put("content",answer));addBubble("Carchiver AI",answer,true);status.setText("Ready");});}catch(Exception ex){runOnUiThread(()->status.setText("Request failed: "+ex.getMessage()));}});}
    private String request()throws Exception{HttpURLConnection conn=(HttpURLConnection)new URL("https://api.openai.com/v1/chat/completions").openConnection();conn.setRequestMethod("POST");conn.setConnectTimeout(20000);conn.setReadTimeout(60000);conn.setDoOutput(true);conn.setRequestProperty("Authorization","Bearer "+apiKey);conn.setRequestProperty("Content-Type","application/json");JSONObject body=new JSONObject();body.put("model","gpt-4o-mini");JSONArray chatMessages=new JSONArray();chatMessages.put(new JSONObject().put("role","system").put("content","You are Carchiver AI, a practical Android and software coding assistant. Help debug, explain, and write code. Be concise, safety-aware, and provide complete code when requested."));for(int i=0;i<messages.length();i++)chatMessages.put(messages.getJSONObject(i));body.put("messages",chatMessages);try(OutputStream os=conn.getOutputStream()){os.write(body.toString().getBytes("UTF-8"));}int code=conn.getResponseCode();InputStream stream=code>=400?conn.getErrorStream():conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=stream){byte[]buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}String json=out.toString("UTF-8");if(code>=400)throw new IOException("HTTP "+code+": "+json);JSONObject parsed=new JSONObject(json);return parsed.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");}
    private void addBubble(String who,String text,boolean ai){TextView bubble=new TextView(this);bubble.setText(who+"\n"+text);bubble.setTextColor(0xFFECECEC);bubble.setTextSize(14);bubble.setPadding(dp(10),dp(8),dp(10),dp(8));bubble.setBackgroundColor(ai?0xFF243126:0xFF26292B);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,dp(4));conversation.addView(bubble,lp);}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
