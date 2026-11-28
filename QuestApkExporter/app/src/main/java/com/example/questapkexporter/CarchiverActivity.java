package com.example.questapkexporter;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.documentfile.provider.DocumentFile;
import java.io.*;
import java.util.*;
import java.util.zip.*;

public class CarchiverActivity extends Activity {
    private static final int PICK_STORAGE=5101, PICK_DEST=5102;
    private static final String PREFS="carchiver", KEY_TREE="tree_uri";
    private DocumentFile tree, folder;
    private final List<DocumentFile> all=new ArrayList<>(), filtered=new ArrayList<>();
    private final Set<String> selected=new LinkedHashSet<>();
    private ArrayAdapter<DocumentFile> adapter;
    private TextView location,summary;
    private Button upButton, selectButton;
    private EditText searchBox;
    private boolean selecting=false;
    private String pendingOperation="";
    private int accent=0xFF8BC34A, bg=0xFF17191B, panel=0xFF242729, rowBg=0xFF1D2022, textMain=0xFFF1F3F4, textMuted=0xFF9EA5A8, glow=0xFFB2D879;
    private String themeName="ALIEN NEON";

    @Override public void onCreate(Bundle b){super.onCreate(b);
        String saved=getSharedPreferences(PREFS,MODE_PRIVATE).getString(KEY_TREE,null);
        if(saved!=null){tree=DocumentFile.fromTreeUri(this,Uri.parse(saved));folder=tree;}else{tree=DocumentFile.fromFile(getFilesDir());folder=tree;}
        loadTheme(); buildUi(); reload(); showStartupShizuku();
    }
    private void loadTheme(){ String preset=getSharedPreferences(PREFS,MODE_PRIVATE).getString("theme","ALIEN NEON"); themeName=preset; switch(preset){ case "ZARCHIVER GREEN":accent=0xFF8BC34A;bg=0xFF17191B;panel=0xFF242729;rowBg=0xFF1D2022;textMain=0xFFF1F3F4;textMuted=0xFF9EA5A8;glow=0xFFB2D879;break; case "CYBERPUNK":accent=0xFFFF4FD8;bg=0xFF100713;panel=0xFF24102A;rowBg=0xFF170C1D;textMain=0xFFFFE8FA;textMuted=0xFFB58AAE;glow=0xFF40E0FF;break; case "PLASMA":accent=0xFFFF8A3D;bg=0xFF100B08;panel=0xFF26170D;rowBg=0xFF191008;textMain=0xFFFFF0E2;textMuted=0xFFB99B7C;glow=0xFFFFD166;break; case "ARCTIC":accent=0xFF63BFFF;bg=0xFF07111A;panel=0xFF102334;rowBg=0xFF0A1926;textMain=0xFFE7F7FF;textMuted=0xFF81A7BE;glow=0xFF9D7BFF;break; case "CUSTOM":accent=getSharedPreferences(PREFS,MODE_PRIVATE).getInt("custom_accent",0xFF8BC34A);bg=0xFF17191B;panel=0xFF242729;rowBg=0xFF1D2022;textMain=0xFFF1F3F4;textMuted=0xFF9EA5A8;glow=0xFFB2D879;break; default:accent=0xFF8BC34A;bg=0xFF17191B;panel=0xFF242729;rowBg=0xFF1D2022;textMain=0xFFF1F3F4;textMuted=0xFF9EA5A8;glow=0xFFB2D879;break; }}
    private void buildUi(){
        LinearLayout page=new LinearLayout(this); page.setOrientation(1); page.setPadding(dp(6),dp(6),dp(6),dp(4)); page.setBackgroundColor(bg);
        LinearLayout header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(dp(8),dp(5),dp(8),dp(5)); header.setBackgroundColor(panel);
        TextView logo=label("C",20,0xFF17191B,true); logo.setGravity(Gravity.CENTER); logo.setBackgroundColor(accent); header.addView(logo,new LinearLayout.LayoutParams(dp(44),dp(44)));
        LinearLayout heading=new LinearLayout(this); heading.setOrientation(1); heading.setPadding(dp(12),0,0,0);
        heading.addView(label("Carchiver",20,textMain,true)); heading.addView(label("File manager",12,textMuted,false));
        header.addView(heading,new LinearLayout.LayoutParams(0,dp(48),1)); Button overflow=btn("⋮"); overflow.setOnClickListener(v->moreMenu()); header.addView(overflow,new LinearLayout.LayoutParams(dp(46),dp(42)));
        page.addView(header,new LinearLayout.LayoutParams(-1,dp(54)));
        LinearLayout pathBar=new LinearLayout(this); pathBar.setGravity(Gravity.CENTER_VERTICAL); pathBar.setPadding(dp(8),dp(4),dp(8),dp(4)); pathBar.setBackgroundColor(panel); pathBar.setBackgroundTintList(null);
        upButton=addButton(pathBar,"‹",()->goUp()); location=label("Internal storage",14,textMain,true);location.setSingleLine(true);pathBar.addView(location,new LinearLayout.LayoutParams(0,dp(40),1));addButton(pathBar,"↻",()->reload());page.addView(pathBar);
        LinearLayout shortcuts=new LinearLayout(this); shortcuts.setPadding(0,dp(3),0,dp(3));
        addButton(shortcuts,"Storage",()->chooseStorage());addButton(shortcuts,"Favorites",()->favoritesDialog());addButton(shortcuts,"Recent",()->recentDialog());addButton(shortcuts,"New folder",()->createFolder());addButton(shortcuts,"Shizuku files",()->startActivity(new Intent(this,ShizukuFileActivity.class)));addButton(shortcuts,"APK Exporter",()->startActivity(new Intent(this,MainActivity.class)));page.addView(shortcuts);
        LinearLayout infoTabs=new LinearLayout(this);infoTabs.setPadding(0,dp(2),0,dp(3));addButton(infoTabs,"Patch notes",()->showPatchNotes());addButton(infoTabs,"Credits",()->showCredits());page.addView(infoTabs);
        searchBox=new EditText(this); searchBox.setSingleLine(true);searchBox.setHint("Search files");searchBox.setHintTextColor(textMuted);searchBox.setTextColor(textMain);searchBox.setPadding(dp(12),0,dp(12),0);searchBox.setBackgroundColor(panel);page.addView(searchBox,new LinearLayout.LayoutParams(-1,dp(44)));
        LinearLayout actions=new LinearLayout(this);actions.setPadding(0,dp(3),0,dp(2));selectButton=addButton(actions,"Select",()->toggleSelect());addButton(actions,"Copy",()->batchCopyMove("copy"));addButton(actions,"Move",()->batchCopyMove("move"));addButton(actions,"Delete",()->batchDelete());page.addView(actions);
        LinearLayout tools=new LinearLayout(this);tools.setPadding(0,0,0,dp(3));addButton(tools,"Compress",()->createZip());addButton(tools,"Extract",()->extractSelectedZip());addButton(tools,"Sort",()->sortDialog());addButton(tools,"Storage",()->storageInfo());page.addView(tools);
        ListView rows=new ListView(this);rows.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);rows.setDivider(new android.graphics.drawable.ColorDrawable(panel));rows.setDividerHeight(dp(1));rows.setBackgroundColor(rowBg);
        adapter=new ArrayAdapter<DocumentFile>(this,android.R.layout.simple_list_item_1,filtered){
            @Override public View getView(int pos,View old,ViewGroup parent){DocumentFile item=getItem(pos);String name=item.getName()==null?"(unnamed)":item.getName();boolean mark=selected.contains(item.getUri().toString());
                LinearLayout row=new LinearLayout(CarchiverActivity.this);row.setOrientation(0);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(6),dp(2),dp(6),dp(2));row.setBackgroundColor(mark?panel:rowBg);
                TextView icon=label(fileGlyph(item),22,item.isDirectory()?glow:fileColor(item),true);icon.setGravity(Gravity.CENTER);row.addView(icon,new LinearLayout.LayoutParams(dp(38),dp(52)));
                LinearLayout detail=new LinearLayout(CarchiverActivity.this);detail.setOrientation(1);detail.setGravity(Gravity.CENTER_VERTICAL);detail.addView(label((mark?"✓  ":"")+name,15,textMain,false));
                String sub=item.isDirectory()?"Folder":ext(name).toUpperCase(Locale.ROOT)+" · "+readable(item.length());detail.addView(label(sub,12,textMuted,false));row.addView(detail,new LinearLayout.LayoutParams(0,dp(52),1));
                TextView more=label("⋮",20,textMuted,false);more.setGravity(Gravity.CENTER);row.addView(more,new LinearLayout.LayoutParams(dp(26),dp(48)));return row;
            }};
        rows.setAdapter(adapter);rows.setOnItemClickListener((p,v,pos,id)->{DocumentFile f=filtered.get(pos);if(selecting)toggleItem(f);else if(f.isDirectory()){folder=f;reload();}else fileActions(f);});
        rows.setOnItemLongClickListener((p,v,pos,id)->{if(!selecting){selecting=true;selectButton.setText("Done");}toggleItem(filtered.get(pos));return true;});page.addView(rows,new LinearLayout.LayoutParams(-1,0,1));
        summary=label("SYSTEM READY  •  SELECT STORAGE TO SCAN",10,textMuted,false);page.addView(summary,new LinearLayout.LayoutParams(-1,dp(24)));setContentView(page);
        searchBox.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){filter(s.toString());}public void afterTextChanged(Editable e){}});
    }

    private void showStartupShizuku(){
        if(getSharedPreferences(PREFS,MODE_PRIVATE).getBoolean("startup_shizuku_seen",false))return;
        getSharedPreferences(PREFS,MODE_PRIVATE).edit().putBoolean("startup_shizuku_seen",true).apply();
        new AlertDialog.Builder(this).setTitle("Shizuku access")
          .setMessage("Use Shizuku for the extended file browser? Start or connect Shizuku first, then grant Carchiver permission. Access depends on Android's restrictions.")
          .setNegativeButton("Later",null)
          .setNeutralButton("Shizuku setup",(d,w)->startActivity(new Intent(this,ShizukuActivity.class)))
          .setPositiveButton("Open Shizuku files",(d,w)->startActivity(new Intent(this,ShizukuFileActivity.class))).show();
    }
    private void themeDialog(){
        String[] themes={"ZARCHIVER GREEN","CYBERPUNK","PLASMA","ARCTIC","CUSTOM"};
        new AlertDialog.Builder(this).setTitle("Choose theme").setItems(themes,(d,w)->{
          getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("theme",themes[w]).apply();
          if("CUSTOM".equals(themes[w])){int[] colors={0xFF8BC34A,0xFFFF4FD8,0xFFFF8A3D,0xFF63BFFF,0xFFFF3030};String[] names={"Green","Pink","Orange","Blue","Red"};new AlertDialog.Builder(this).setTitle("Accent color").setItems(names,(cd,cw)->getSharedPreferences(PREFS,MODE_PRIVATE).edit().putInt("custom_accent",colors[cw]).apply()).setPositiveButton("Done",null).show();}
          recreate();
        }).show();
    }
    private void showPatchNotes(){new AlertDialog.Builder(this).setTitle("PATCH NOTES • 1.2").setMessage("File manager-first startup\nShizuku shortcut\nPatch Notes and Credits tabs\nFile browsing, ZIP tools, favorites, recents, search and bulk actions").setPositiveButton("Close",null).show();}
    private void showCredits(){new AlertDialog.Builder(this).setTitle("CREDITS").setMessage("Carchiver\nFile manager and APK exporter\n\nCredit: catosun / Cathtooblack\nShizuku API by RikkaApps").setNeutralButton("Open profile",(d,w)->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/catosun/Cathtooblack")))).setPositiveButton("Close",null).show();}
    private void moreMenu(){new AlertDialog.Builder(this).setTitle("CARCHIVER // CONTROL").setItems(new String[]{"Choose storage","Favorites","Recent files","Sort","Storage info","Patch notes","Credits","Themes","APK Exporter","Check for updates","Shizuku files","Clear selection","Refresh"},(d,w)->{switch(w){case 0:chooseStorage();break;case 1:favoritesDialog();break;case 2:recentDialog();break;case 3:sortDialog();break;case 4:storageInfo();break;case 5:showPatchNotes();break;case 6:showCredits();break;case 7:themeDialog();break;case 8:startActivity(new Intent(this,MainActivity.class));break;case 9:UpdateManager.check(this,true);break;case 10:startActivity(new Intent(this,ShizukuFileActivity.class));break;case 11:clearSelection();break;case 12:reload();break;}}).show();}
    private String fileGlyph(DocumentFile f){if(f.isDirectory())return "📁";String e=ext(f.getName()).toLowerCase(Locale.ROOT);if(e.equals("apk"))return "⬇";if(e.equals("zip")||e.equals("rar")||e.equals("7z"))return "▣";if(Arrays.asList("jpg","jpeg","png","gif","webp").contains(e))return "▧";if(Arrays.asList("mp4","mkv","mov").contains(e))return "▶";if(Arrays.asList("mp3","wav","ogg").contains(e))return "♫";if(Arrays.asList("txt","md","json","xml","js","java").contains(e))return "≡";return "•";}
    private int fileColor(DocumentFile f){String e=ext(f.getName()).toLowerCase(Locale.ROOT);if(e.equals("apk"))return 0xFF72D19B;if(e.equals("zip")||e.equals("rar")||e.equals("7z"))return 0xFFFFC36A;if(Arrays.asList("jpg","jpeg","png","gif","webp").contains(e))return 0xFF75B8FF;return 0xFFB8BBC4;}
    private Button addButton(LinearLayout parent,String text,Runnable action){Button b=btn(text);b.setOnClickListener(v->action.run());parent.addView(b,new LinearLayout.LayoutParams(0,dp(44),1));return b;}
    private Button addButton(ViewGroup parent,String text,Runnable action){Button b=btn(text);b.setOnClickListener(v->action.run());parent.addView(b,new LinearLayout.LayoutParams(-1,dp(44)));return b;}
    private void toggleSelect(){selecting=!selecting;selectButton.setText(selecting?"Done":"Select");if(!selecting)clearSelection();else toast("Tap files to select them.");}
    private void toggleItem(DocumentFile f){String key=f.getUri().toString();if(selected.contains(key))selected.remove(key);else selected.add(key);adapter.notifyDataSetChanged();updateSummary();}
    private void clearSelection(){selected.clear();selecting=false;if(selectButton!=null)selectButton.setText("Select");if(adapter!=null)adapter.notifyDataSetChanged();updateSummary();}
    private List<DocumentFile> selectedFiles(){List<DocumentFile> out=new ArrayList<>();for(DocumentFile f:all)if(selected.contains(f.getUri().toString()))out.add(f);return out;}
    private void chooseStorage(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,PICK_STORAGE);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();int flags=data.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try{getContentResolver().takePersistableUriPermission(uri,flags);}catch(Exception ignored){}
        if(request==PICK_STORAGE){tree=DocumentFile.fromTreeUri(this,uri);folder=tree;getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString(KEY_TREE,uri.toString()).apply();reload();}
        else if(request==PICK_DEST){DocumentFile dest=DocumentFile.fromTreeUri(this,uri);performTransfer(dest);}
    }
    private void reload(){all.clear();if(folder!=null&&folder.isDirectory()){DocumentFile[] fs=folder.listFiles();if(fs!=null)Collections.addAll(all,fs);}sortFiles("name");filter(searchBox==null?"":searchBox.getText().toString());if(location!=null)location.setText(folder==null?"No folder selected":folder.getName());if(upButton!=null)upButton.setEnabled(folder!=null&&folder.getParentFile()!=null&&!folder.getUri().equals(tree.getUri()));updateSummary();}
    private void filter(String query){filtered.clear();String q=query.toLowerCase(Locale.ROOT).trim();for(DocumentFile f:all){String n=String.valueOf(f.getName()).toLowerCase(Locale.ROOT);if(q.isEmpty()||n.contains(q))filtered.add(f);}if(adapter!=null)adapter.notifyDataSetChanged();updateSummary();}
    private void updateSummary(){if(summary!=null)summary.setText(filtered.size()+" displayed / "+all.size()+" items • "+selected.size()+" selected");}
    private void sortFiles(String mode){Comparator<DocumentFile> cmp=(a,b)->{if(a.isDirectory()!=b.isDirectory())return a.isDirectory()?-1:1;switch(mode){case "date":return Long.compare(b.lastModified(),a.lastModified());case "size":return Long.compare(b.length(),a.length());case "type":return ext(a.getName()).compareToIgnoreCase(ext(b.getName()));default:return String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName()));}};all.sort(cmp);}
    private void sortDialog(){new AlertDialog.Builder(this).setTitle("Sort by").setItems(new String[]{"Name","Date modified","Size","File type"},(d,w)->{sortFiles(new String[]{"name","date","size","type"}[w]);filter(searchBox.getText().toString());}).show();}
    private void goUp(){if(folder==null||tree==null||folder.getUri().equals(tree.getUri()))return;DocumentFile p=folder.getParentFile();if(p!=null){folder=p;reload();}}
    private void createFolder(){if(folder==null||!folder.canWrite()){toast("Select writable storage.");return;}EditText input=new EditText(this);input.setHint("Folder name");new AlertDialog.Builder(this).setTitle("Create folder").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Create",(d,w)->{String n=input.getText().toString().trim();if(!n.isEmpty())toast(folder.createDirectory(n)==null?"Failed":"Folder created");reload();}).show();}
    private void fileActions(DocumentFile f){String[] items=f.isDirectory()?new String[]{"Open folder","Copy to…","Move to…","Rename","Delete","Properties","Add favorite"}:new String[]{"Preview inside app","Open with external app","Copy to…","Move to…","Rename","Delete","Properties","Add favorite","APK details/install","Browse ZIP"};
        new AlertDialog.Builder(this).setTitle(f.getName()).setItems(items,(d,w)->{switch(items[w]){case "Open folder":folder=f;reload();break;case "Preview inside app":previewFile(f);break;case "Open with external app":openFile(f);break;case "Copy to…":pendingOperation="copy-single";pendingFile=f;chooseDestination();break;case "Move to…":pendingOperation="move-single";pendingFile=f;chooseDestination();break;case "Rename":rename(f);break;case "Delete":deleteOne(f);break;case "Properties":info(f);break;case "Add favorite":saveFavorite(f);break;case "APK details/install":apkInfo(f);break;case "Browse ZIP":browseZip(f);break;}}).show();}
    private DocumentFile pendingFile;
    private void previewFile(DocumentFile f){
        String name=String.valueOf(f.getName());String e=ext(name).toLowerCase(Locale.ROOT);
        try{
            if(Arrays.asList("png","jpg","jpeg","gif","webp","bmp").contains(e)){
                android.graphics.Bitmap bitmap;
                try(InputStream in=getContentResolver().openInputStream(f.getUri())){bitmap=android.graphics.BitmapFactory.decodeStream(in);}
                if(bitmap==null){toast("Image preview unavailable");return;}
                ImageView image=new ImageView(this);image.setImageBitmap(bitmap);image.setAdjustViewBounds(true);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                ScrollView sc=new ScrollView(this);sc.addView(image);new AlertDialog.Builder(this).setTitle(name).setView(sc).setPositiveButton("Close",null).setNeutralButton("Open externally",(d,w)->openFile(f)).show();addRecent(f);return;
            }
            if(Arrays.asList("txt","md","json","xml","html","htm","log","csv","js","java","css","ini","cfg").contains(e)){
                StringBuilder out=new StringBuilder();try(InputStream in=getContentResolver().openInputStream(f.getUri());Reader reader=new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)){char[] buffer=new char[4096];int n;while((n=reader.read(buffer))>0){if(out.length()+n>1024*1024){out.append("\\n\\n[Preview truncated at 1 MB]");break;}out.append(buffer,0,n);}}
                TextView text=label(out.toString(),14,textMain,false);text.setPadding(dp(12),dp(10),dp(12),dp(10));text.setGravity(Gravity.TOP);text.setTextIsSelectable(true);ScrollView sc=new ScrollView(this);sc.addView(text);new AlertDialog.Builder(this).setTitle(name).setView(sc).setPositiveButton("Close",null).setNeutralButton("Open externally",(d,w)->openFile(f)).show();addRecent(f);return;
            }
            toast("No in-app preview for this file type.");
        }catch(Exception ex){toast("Preview failed: "+ex.getMessage());}
    }
    private void openFile(DocumentFile f){try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(f.getUri(),f.getType()==null?"*/*":f.getType());i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Open file"));addRecent(f);}catch(Exception e){toast("No compatible app found.");}}
    private void chooseDestination(){if(tree==null){toast("Choose storage first.");return;}showInternalDestinationPicker(tree);}
    private void showInternalDestinationPicker(DocumentFile start){final DocumentFile[] current={start};final AlertDialog[] dlg={null};final ListView list=new ListView(this);final ArrayAdapter<String> names=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<String>());list.setAdapter(names);
        Runnable refresh=()->{names.clear();names.add("📁  "+(current[0].getName()==null?"Storage root":current[0].getName()));DocumentFile[] children=current[0].listFiles();if(children!=null){Arrays.sort(children,(a,b)->{if(a.isDirectory()!=b.isDirectory())return a.isDirectory()?-1:1;return String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName()));});for(DocumentFile f:children)if(f.isDirectory())names.add("📂  "+f.getName());}names.notifyDataSetChanged();};
        list.setOnItemClickListener((p,v,pos,id)->{if(pos==0)return;String selectedName=names.getItem(pos).substring(3);DocumentFile child=current[0].findFile(selectedName);if(child!=null&&child.isDirectory()){current[0]=child;refresh.run();}});
        list.setOnItemLongClickListener((p,v,pos,id)->{if(pos>0){String selectedName=names.getItem(pos).substring(3);DocumentFile child=current[0].findFile(selectedName);if(child!=null){current[0]=child;refresh.run();return true;}}return false;});
        refresh.run();dlg[0]=new AlertDialog.Builder(this).setTitle("Choose destination").setView(list).setNeutralButton("Up",null).setNegativeButton("Cancel",null).setPositiveButton("Use this folder",(d,w)->performTransfer(current[0])).create();dlg[0].setOnShowListener(x->dlg[0].getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{DocumentFile parent=current[0].getParentFile();if(parent!=null){current[0]=parent;refresh.run();}}));dlg[0].show();}
    private void batchCopyMove(String op){List<DocumentFile> items=selectedFiles();if(items.isEmpty()){toast("Select files first (long press or Select).");return;}pendingOperation=op;chooseDestination();}
    private void performTransfer(DocumentFile dest){if(dest==null||!dest.canWrite()){toast("Destination isn't writable.");return;}List<DocumentFile> items=pendingFile==null?selectedFiles():Collections.singletonList(pendingFile);int ok=0;for(DocumentFile item:items){try{DocumentFile copy=copyRec(item,dest);if(copy!=null){ok++;if(pendingOperation.startsWith("move"))deleteRec(item);}}catch(Exception ex){toast("Transfer error: "+ex.getMessage());}}pendingFile=null;clearSelection();reload();toast(ok+" item(s) transferred.");}
    private DocumentFile copyRec(DocumentFile src,DocumentFile dest)throws Exception{if(src.isDirectory()){DocumentFile d=dest.findFile(src.getName());if(d==null)d=dest.createDirectory(src.getName());if(d==null)throw new IOException("create directory failed");DocumentFile[] children=src.listFiles();if(children!=null)for(DocumentFile child:children)copyRec(child,d);return d;}DocumentFile target=dest.findFile(src.getName());if(target!=null)target.delete();target=dest.createFile(src.getType()==null?"application/octet-stream":src.getType(),src.getName());if(target==null)throw new IOException("create file failed");try(InputStream in=getContentResolver().openInputStream(src.getUri());OutputStream out=getContentResolver().openOutputStream(target.getUri(),"w")){if(in==null||out==null)throw new IOException("stream unavailable");byte[] buf=new byte[65536];int n;while((n=in.read(buf))>0)out.write(buf,0,n);}return target;}
    private boolean deleteRec(DocumentFile f){if(f.isDirectory()){DocumentFile[] children=f.listFiles();if(children!=null)for(DocumentFile c:children)deleteRec(c);}return f.delete();}
    private void batchDelete(){List<DocumentFile> items=selectedFiles();if(items.isEmpty()){toast("Select items first.");return;}new AlertDialog.Builder(this).setTitle("Delete "+items.size()+" items?").setMessage("This action cannot be undone.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{int n=0;for(DocumentFile f:items)if(deleteRec(f))n++;clearSelection();reload();toast(n+" deleted.");}).show();}
    private void deleteOne(DocumentFile f){new AlertDialog.Builder(this).setTitle("Delete "+f.getName()+"?").setMessage("This cannot be undone.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{toast(deleteRec(f)?"Deleted":"Delete failed");reload();}).show();}
    private void rename(DocumentFile f){EditText input=new EditText(this);input.setText(f.getName());new AlertDialog.Builder(this).setTitle("Rename").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{String n=input.getText().toString().trim();toast(!n.isEmpty()&&f.renameTo(n)?"Renamed":"Rename failed");reload();}).show();}
    private void info(DocumentFile f){new AlertDialog.Builder(this).setTitle("Properties").setMessage("Name: "+f.getName()+"\nType: "+(f.getType()==null?"Unknown":f.getType())+"\nSize: "+readable(f.length())+"\nModified: "+new Date(f.lastModified())+"\nLocation: "+f.getUri()).setPositiveButton("OK",null).show();}
    private void createZip(){List<DocumentFile> items=selectedFiles();if(items.isEmpty()){if(folder==null){toast("Choose a folder first");return;}items=new ArrayList<>();DocumentFile[] children=folder.listFiles();if(children!=null)Collections.addAll(items,children);}final List<DocumentFile> source=new ArrayList<>(items);EditText name=new EditText(this);name.setText("archive.zip");new AlertDialog.Builder(this).setTitle("Create ZIP").setView(name).setNegativeButton("Cancel",null).setPositiveButton("Create",(d,w)->{String n=name.getText().toString().trim();if(!n.toLowerCase(Locale.ROOT).endsWith(".zip"))n+=".zip";createZipFile(source,n);}).show();}
    private void createZipFile(List<DocumentFile> src,String name){if(folder==null||!folder.canWrite()){toast("Folder isn't writable");return;}DocumentFile outFile=folder.findFile(name);if(outFile!=null)outFile.delete();outFile=folder.createFile("application/zip",name);if(outFile==null){toast("Can't create ZIP");return;}try(OutputStream raw=getContentResolver().openOutputStream(outFile.getUri());ZipOutputStream zip=new ZipOutputStream(raw)){for(DocumentFile f:src)zipRec(f,zip,f.getName());toast("ZIP created: "+name);}catch(Exception e){outFile.delete();toast("ZIP error: "+e.getMessage());}clearSelection();reload();}
    private void zipRec(DocumentFile f,ZipOutputStream zip,String path)throws Exception{if(f.isDirectory()){zip.putNextEntry(new ZipEntry(path.endsWith("/")?path:path+"/"));zip.closeEntry();DocumentFile[] c=f.listFiles();if(c!=null)for(DocumentFile x:c)zipRec(x,zip,path+"/"+x.getName());}else{zip.putNextEntry(new ZipEntry(path));try(InputStream in=getContentResolver().openInputStream(f.getUri())){byte[] buf=new byte[65536];int n;while((n=in.read(buf))>0)zip.write(buf,0,n);}zip.closeEntry();}}
    private void extractSelectedZip(){DocumentFile zip=selectedFiles().stream().filter(f->!f.isDirectory()&&f.getName().toLowerCase(Locale.ROOT).endsWith(".zip")).findFirst().orElse(null);if(zip==null){toast("Select a ZIP file first.");return;}if(folder==null||!folder.canWrite()){toast("Folder is read-only");return;}new AlertDialog.Builder(this).setTitle("Extract "+zip.getName()+"?").setMessage("Extract contents into current folder.").setNegativeButton("Cancel",null).setPositiveButton("Extract",(d,w)->unzip(zip,folder)).show();}
    private void unzip(DocumentFile zip,DocumentFile dest){int count=0;try(InputStream raw=getContentResolver().openInputStream(zip.getUri());ZipInputStream in=new ZipInputStream(raw)){ZipEntry e;while((e=in.getNextEntry())!=null){String safe=e.getName().replace("\\","/");if(safe.startsWith("/")||safe.contains("../")){in.closeEntry();continue;}DocumentFile target=dest;String[] parts=safe.split("/");for(int j=0;j<parts.length;j++){if(parts[j].isEmpty())continue;DocumentFile child=target.findFile(parts[j]);if(j==parts.length-1&&!e.isDirectory()){if(child!=null)child.delete();child=target.createFile("application/octet-stream",parts[j]);if(child==null)throw new IOException("Unable to create "+parts[j]);try(OutputStream out=getContentResolver().openOutputStream(child.getUri())){byte[] buf=new byte[65536];int n;while((n=in.read(buf))>0)out.write(buf,0,n);}count++;}else{if(child==null)child=target.createDirectory(parts[j]);if(child==null)throw new IOException("Directory creation failed");target=child;}}in.closeEntry();}toast("Extracted "+count+" file(s)");}catch(Exception e){toast("Extract failed: "+e.getMessage());}reload();}
    private void browseZip(DocumentFile f){if(!f.getName().toLowerCase(Locale.ROOT).endsWith(".zip")){toast("ZIP archive browser only.");return;}List<String> names=new ArrayList<>();try(InputStream raw=getContentResolver().openInputStream(f.getUri());ZipInputStream z=new ZipInputStream(raw)){ZipEntry e;while((e=z.getNextEntry())!=null){names.add((e.isDirectory()?"📁 ":"📄 ")+e.getName()+"   "+(e.isDirectory()?"":readable(e.getSize())));z.closeEntry();}}catch(Exception e){toast("Archive read failed");return;}new AlertDialog.Builder(this).setTitle(f.getName()+" • "+names.size()+" entries").setItems(names.toArray(new String[0]),null).setPositiveButton("OK",null).show();}
    private void saveFavorite(DocumentFile f){String key=f.getUri().toString(),name=f.getName();String existing=getSharedPreferences(PREFS,MODE_PRIVATE).getString("favorites","");if(!existing.contains(key)){getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("favorites",existing+(existing.isEmpty()?"":"\n")+key+"|"+name).apply();toast("Favorite saved");}else toast("Already favorite");}
    private void favoritesDialog(){String raw=getSharedPreferences(PREFS,MODE_PRIVATE).getString("favorites","");String[] entries=raw.isEmpty()?new String[]{"No favorites"}:raw.split("\n");new AlertDialog.Builder(this).setTitle("Favorites").setItems(entries,(d,w)->{if(raw.isEmpty())return;String[] part=entries[w].split("\\|",2);try{DocumentFile fav=DocumentFile.fromSingleUri(this,Uri.parse(part[0]));if(fav!=null){folder=fav.isDirectory()?fav:fav.getParentFile();reload();}}catch(Exception ignored){}}).setPositiveButton("Close",null).show();}
    private void addRecent(DocumentFile f){String raw=getSharedPreferences(PREFS,MODE_PRIVATE).getString("recent","");String item=f.getUri().toString()+"|"+f.getName();List<String> r=new ArrayList<>();r.add(item);for(String x:raw.split("\n"))if(!x.isEmpty()&&!x.equals(item)&&r.size()<20)r.add(x);getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("recent",String.join("\n",r)).apply();}
    private void recentDialog(){String raw=getSharedPreferences(PREFS,MODE_PRIVATE).getString("recent","");String[] entries=raw.isEmpty()?new String[]{"No recent files"}:raw.split("\n");new AlertDialog.Builder(this).setTitle("Recent files").setItems(entries,(d,w)->{if(raw.isEmpty())return;String[] p=entries[w].split("\\|",2);openFile(DocumentFile.fromSingleUri(this,Uri.parse(p[0])));}).setPositiveButton("Close",null).show();}
    private void storageInfo(){long bytes=0;for(DocumentFile f:all)bytes+=sizeRec(f);new AlertDialog.Builder(this).setTitle("Folder usage").setMessage("Items: "+all.size()+"\nCalculated size: "+readable(bytes)+"\nFolder: "+(folder==null?"none":folder.getName())).setPositiveButton("OK",null).show();}
    private long sizeRec(DocumentFile f){if(!f.isDirectory())return f.length();long n=0;DocumentFile[] c=f.listFiles();if(c!=null)for(DocumentFile x:c)n+=sizeRec(x);return n;}
    private void apkInfo(DocumentFile f){if(!f.getName().toLowerCase(Locale.ROOT).endsWith(".apk")){toast("Selected file is not an APK");return;}try{android.content.pm.PackageInfo pi=getPackageManager().getPackageArchiveInfo(f.getUri().getPath(),0);String details="APK: "+f.getName()+"\nFile size: "+readable(f.length());if(pi!=null)details+="\nPackage: "+pi.packageName+"\nVersion: "+pi.versionName;new AlertDialog.Builder(this).setTitle("APK details").setMessage(details).setPositiveButton("Install", (d,w)->{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(f.getUri(),"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivity(i);}catch(Exception e){toast("Installer unavailable");}}).setNegativeButton("Close",null).show();}catch(Exception e){toast("APK details unavailable");}}
    private String ext(String name){int i=name==null?-1:name.lastIndexOf('.');return i<0?"":name.substring(i+1);}
    private String readable(long b){if(b<1024)return b+" B";if(b<1048576)return String.format(Locale.ROOT,"%.1f KB",b/1024.0);if(b<1073741824L)return String.format(Locale.ROOT,"%.1f MB",b/1048576.0);return String.format(Locale.ROOT,"%.1f GB",b/1073741824.0);}
    private Button btn(String s){Button b=new Button(this);b.setText(s);b.setTextColor(bg);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));return b;}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);if(bold)t.setTypeface(null,android.graphics.Typeface.BOLD);return t;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}