package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CodingAssistantActivity extends Activity {
    private static final String PREF="carchiver_ai";
    private static final String MODEL="gemini-2.5-flash";
    private static final String SAVED="saved_chats";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private JSONArray messages=new JSONArray();
    private LinearLayout conversation;
    private EditText input;
    private TextView status;
    private String apiKey;
    private String chatTitle="New chat";
    @Override public void onCreate(Bundle b){super.onCreate(b);apiKey=getSharedPreferences(PREF,MODE_PRIVATE).getString("key","");build();String initial=getIntent().getStringExtra("initial_prompt");if(initial!=null&&!initial.trim().isEmpty())input.setText(initial.trim());if(apiKey.isEmpty())keyDialog();}
    private void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(10),dp(8),dp(10),dp(8));root.setBackgroundColor(0xFF151719);
        TextView title=new TextView(this);title.setText("CARCHIVER AI • GEMINI CODING ASSISTANT");title.setTextColor(0xFF8BC34A);title.setTextSize(18);title.setGravity(Gravity.CENTER_VERTICAL);root.addView(title,new LinearLayout.LayoutParams(-1,dp(48)));
        status=new TextView(this);status.setText("Gemini free tier • Code copying • Syntax highlighting • Saved chats");status.setTextColor(0xFFAAAAAA);root.addView(status,new LinearLayout.LayoutParams(-1,dp(34)));
        LinearLayout top=new LinearLayout(this);Button saved=new Button(this);saved.setText("Saved chats");saved.setOnClickListener(v->showSavedChats());top.addView(saved,new LinearLayout.LayoutParams(0,dp(42),1));Button fresh=new Button(this);fresh.setText("New chat");fresh.setOnClickListener(v->newChat());top.addView(fresh,new LinearLayout.LayoutParams(0,dp(42),1));root.addView(top);
        ScrollView scroll=new ScrollView(this);conversation=new LinearLayout(this);conversation.setOrientation(1);conversation.setPadding(dp(4),dp(4),dp(4),dp(4));scroll.addView(conversation);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bar=new LinearLayout(this);bar.setOrientation(0);input=new EditText(this);input.setHint("Ask about code…");input.setTextColor(0xFFFFFFFF);input.setHintTextColor(0xFF888888);input.setBackgroundColor(0xFF282B2D);bar.addView(input,new LinearLayout.LayoutParams(0,dp(52),1));
        Button send=new Button(this);send.setText("Send");send.setOnClickListener(v->send());bar.addView(send,new LinearLayout.LayoutParams(dp(82),dp(52)));root.addView(bar);
        Button key=new Button(this);key.setText("Set / change Gemini API key");key.setOnClickListener(v->keyDialog());root.addView(key,new LinearLayout.LayoutParams(-1,dp(42)));
        setContentView(root);
    }
    private void keyDialog(){EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);e.setHint("Gemini API key");e.setText(apiKey);new AlertDialog.Builder(this).setTitle("Gemini API key").setMessage("Uses Gemini API free tier when available. Your key is saved locally in app preferences. Free quotas and Google's data-use terms apply.").setView(e).setNegativeButton("Later",null).setPositiveButton("Save",(d,w)->{apiKey=e.getText().toString().trim();getSharedPreferences(PREF,MODE_PRIVATE).edit().putString("key",apiKey).apply();status.setText(apiKey.isEmpty()?"No API key set.":"Gemini API key saved locally.");}).show();}
    private void send(){String prompt=input.getText().toString().trim();if(prompt.isEmpty())return;if(apiKey.isEmpty()){keyDialog();return;}input.setText("");addBubble("You",prompt,false);appendMessage("user",prompt);autoSave();status.setText("Gemini is thinking…");worker.execute(()->{try{String answer=request();runOnUiThread(()->{appendMessage("assistant",answer);addBubble("Carchiver AI",answer,true);autoSave();status.setText("Ready • Gemini "+MODEL);});}catch(Exception ex){runOnUiThread(()->status.setText("Request failed: "+ex.getMessage()));}});}
    private void appendMessage(String role,String content){try{messages.put(new JSONObject().put("role",role).put("content",content));}catch(org.json.JSONException ignored){}}
    private String request()throws Exception{
        HttpURLConnection conn=(HttpURLConnection)new URL("https://generativelanguage.googleapis.com/v1beta/models/"+MODEL+":generateContent").openConnection();
        conn.setRequestMethod("POST");conn.setConnectTimeout(20000);conn.setReadTimeout(60000);conn.setDoOutput(true);conn.setRequestProperty("x-goog-api-key",apiKey);conn.setRequestProperty("Content-Type","application/json");
        JSONObject body=new JSONObject();body.put("systemInstruction",new JSONObject().put("parts",new JSONArray().put(new JSONObject().put("text","You are Carchiver AI, a practical Android and software coding assistant. Help debug, explain, and write code. Be concise, safety-aware, and provide complete code when requested. Put code in fenced markdown blocks with language labels."))));
        JSONArray contents=new JSONArray();for(int i=0;i<messages.length();i++){JSONObject m=messages.getJSONObject(i);String role=m.getString("role").equals("assistant")?"model":"user";contents.put(new JSONObject().put("role",role).put("parts",new JSONArray().put(new JSONObject().put("text",m.getString("content")))));}
        body.put("contents",contents);try(OutputStream os=conn.getOutputStream()){os.write(body.toString().getBytes("UTF-8"));}
        int code=conn.getResponseCode();InputStream stream=code>=400?conn.getErrorStream():conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=stream){byte[]buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}
        String json=out.toString("UTF-8");if(code>=400)throw new IOException("HTTP "+code+": "+json);JSONObject parsed=new JSONObject(json);JSONArray parts=parsed.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts");StringBuilder answer=new StringBuilder();for(int i=0;i<parts.length();i++){JSONObject part=parts.getJSONObject(i);if(part.has("text"))answer.append(part.getString("text"));}return answer.toString();
    }
    private void addBubble(String who,String text,boolean ai){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(10),dp(8),dp(10),dp(8));box.setBackgroundColor(ai?0xFF243126:0xFF26292B);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(4),0,dp(4));conversation.addView(box,lp);
        TextView label=new TextView(this);label.setText(who);label.setTextColor(ai?0xFF8BC34A:0xFFBBBBBB);label.setTextSize(12);box.addView(label);
        renderTextAndCode(box,text);
        Button copyAll=new Button(this);copyAll.setText("Copy message");copyAll.setOnClickListener(v->copy(text));box.addView(copyAll,new LinearLayout.LayoutParams(-1,dp(38)));
    }
    private void renderTextAndCode(LinearLayout box,String message){
        Pattern fence=Pattern.compile("```([a-zA-Z0-9_+-]*)\\s*\\n([\\s\\S]*?)```");Matcher matcher=fence.matcher(message);int pos=0;
        while(matcher.find()){String before=message.substring(pos,matcher.start());if(!before.isEmpty())addText(box,before);String lang=matcher.group(1);String code=matcher.group(2);TextView codeView=new TextView(this);codeView.setText(highlight(code,lang));codeView.setTextIsSelectable(true);codeView.setTextSize(12);codeView.setTypeface(android.graphics.Typeface.MONOSPACE);codeView.setPadding(dp(8),dp(8),dp(8),dp(8));codeView.setBackgroundColor(0xFF101820);box.addView(codeView,new LinearLayout.LayoutParams(-1,-2));TextView langLabel=new TextView(this);langLabel.setText(lang.isEmpty()?"CODE":lang.toUpperCase());langLabel.setTextColor(0xFF8BC34A);box.addView(langLabel);Button copyCode=new Button(this);copyCode.setText("Copy code");copyCode.setOnClickListener(v->copy(code));box.addView(copyCode,new LinearLayout.LayoutParams(-1,dp(38)));pos=matcher.end();}
        String tail=message.substring(pos);if(!tail.isEmpty())addText(box,tail);
    }
    private void addText(LinearLayout box,String text){TextView t=new TextView(this);t.setText(text);t.setTextColor(0xFFECECEC);t.setTextSize(14);t.setTextIsSelectable(true);t.setPadding(0,dp(4),0,dp(4));box.addView(t);}
    private SpannableString highlight(String code,String lang){
        SpannableString s=new SpannableString(code);int keyword=0xFF80CBC4,string=0xFFFFCC80,comment=0xFF9E9E9E,number=0xFFB39DDB;
        String words="\\b(class|public|private|protected|static|final|void|int|long|float|double|boolean|char|byte|new|return|if|else|for|while|switch|case|break|continue|try|catch|throw|throws|import|package|extends|implements|interface|enum|this|super|const|var|let|function|async|await|def|print|true|false|null|None)\\b";
        colorMatches(s,words,keyword);colorMatches(s,"\"([^\\\\\"]*)\"|'([^\\\\']*)'",string);colorMatches(s,"//[^\\n]*|/\\*[\\s\\S]*?\\*/|#[^\\n]*",comment);colorMatches(s,"\\b[0-9]+(\\.[0-9]+)?\\b",number);return s;
    }
    private void colorMatches(SpannableString s,String regex,int color){Matcher m=Pattern.compile(regex).matcher(s);while(m.find())s.setSpan(new ForegroundColorSpan(color),m.start(),m.end(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);}
    private void copy(String text){android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(android.content.ClipData.newPlainText("Carchiver code",text));Toast.makeText(this,"Copied to clipboard",Toast.LENGTH_SHORT).show();}
    private void autoSave(){if(messages.length()==0)return;try{JSONArray chats=getSaved();String title=chatTitle;if("New chat".equals(title)){for(int i=0;i<messages.length();i++){JSONObject m=messages.getJSONObject(i);if("user".equals(m.getString("role"))){title=m.getString("content");if(title.length()>42)title=title.substring(0,42)+"…";break;}}chatTitle=title;}JSONObject entry=new JSONObject().put("title",title).put("messages",messages).put("updated",System.currentTimeMillis());int found=-1;for(int i=0;i<chats.length();i++){if(chats.getJSONObject(i).optString("title").equals(title)){found=i;break;}}if(found>=0)chats.put(found,entry);else chats.put(entry);getSharedPreferences(PREF,MODE_PRIVATE).edit().putString(SAVED,chats.toString()).apply();}catch(Exception ignored){}}
    private JSONArray getSaved(){try{return new JSONArray(getSharedPreferences(PREF,MODE_PRIVATE).getString(SAVED,"[]"));}catch(Exception e){return new JSONArray();}}
    private void showSavedChats(){JSONArray chats=getSaved();if(chats.length()==0){new AlertDialog.Builder(this).setMessage("No saved chats yet. Chats are saved automatically after messages.").setPositiveButton("OK",null).show();return;}String[] titles=new String[chats.length()];for(int i=0;i<chats.length();i++)titles[i]=chats.optJSONObject(i).optString("title","Chat "+(i+1));new AlertDialog.Builder(this).setTitle("Saved chats").setItems(titles,(d,which)->{String[] actions={"Load","Delete","Cancel"};new AlertDialog.Builder(this).setTitle(titles[which]).setItems(actions,(dd,action)->{if(action==0)loadChat(chats.optJSONObject(which));else if(action==1)deleteChat(which);}).show();}).setNegativeButton("Close",null).show();}
    private void loadChat(JSONObject entry){messages=entry.optJSONArray("messages");if(messages==null)messages=new JSONArray();chatTitle=entry.optString("title","Loaded chat");conversation.removeAllViews();for(int i=0;i<messages.length();i++){JSONObject m=messages.optJSONObject(i);if(m!=null)addBubble("assistant".equals(m.optString("role"))?"Carchiver AI":"You",m.optString("content"),"assistant".equals(m.optString("role")));}status.setText("Loaded saved conversation.");}
    private void deleteChat(int index){JSONArray chats=getSaved();if(index>=0&&index<chats.length())chats.remove(index);getSharedPreferences(PREF,MODE_PRIVATE).edit().putString(SAVED,chats.toString()).apply();Toast.makeText(this,"Saved chat deleted",Toast.LENGTH_SHORT).show();}
    private void newChat(){autoSave();messages=new JSONArray();chatTitle="New chat";conversation.removeAllViews();status.setText("New conversation started.");}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
