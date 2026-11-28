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

    @Override public void onCreate(Bundle b){super.onCreate(b);
        String saved=getSharedPreferences(PREFS,MODE_PRIVATE).getString(KEY_TREE,null);
        if(saved!=null){tree=DocumentFile.fromTreeUri(this,Uri.parse(saved));folder=tree;}
        buildUi(); reload();
    }
    private void buildUi(){
        LinearLayout page=new LinearLayout(this); page.setOrientation(1); page.setPadding(dp(12),dp(10),dp(12),dp(8)); page.setBackgroundColor(0xFF0C0C0D);
        page.addView(label("CARCHIVER FILE MANAGER",22,0xFFFF4040,true),new LinearLayout.LayoutParams(-1,dp(46)));
        location=label("No folder selected",13,0xFFFF8A8A,false); page.addView(location,new LinearLayout.LayoutParams(-1,dp(34)));
        LinearLayout top=new LinearLayout(this); top.setOrientation(0);
        addButton(top,"Storage",()->chooseStorage()); upButton=addButton(top,"Up",()->goUp());
        addButton(top,"New folder",()->createFolder()); addButton(top,"Refresh",()->reload()); page.addView(top);
        LinearLayout tools=new LinearLayout(this); tools.setOrientation(0);
        selectButton=addButton(tools,"Select",()->toggleSelect());
        addButton(tools,"Copy",()->batchCopyMove("copy")); addButton(tools,"Move",()->batchCopyMove("move"));
        addButton(tools,"Delete",()->batchDelete()); page.addView(tools);
        LinearLayout tools2=new LinearLayout(this); tools2.setOrientation(0);
        addButton(tools2,"ZIP",()->createZip()); addButton(tools2,"Extract",()->extractSelectedZip());
        addButton(tools2,"Sort",()->sortDialog()); addButton(tools2,"★",()->favoritesDialog()); page.addView(tools2);
        LinearLayout tools3=new LinearLayout(this); tools3.setOrientation(0);
        addButton(tools3,"Recent",()->recentDialog()); addButton(tools3,"Storage",()->storageInfo());
        addButton(tools3,"Clear selection",()->clearSelection()); page.addView(tools3);
        searchBox=new EditText(this); searchBox.setSingleLine(true); searchBox.setHint("Search this folder");
        searchBox.setHintTextColor(0xFF77777D); searchBox.setTextColor(0xFFEDEDED); searchBox.setBackgroundColor(0xFF1D1D20);
        page.addView(searchBox,new LinearLayout.LayoutParams(-1,dp(46)));
        ListView rows=new ListView(this); rows.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
        rows.setDivider(new android.graphics.drawable.ColorDrawable(0xFF28282A)); rows.setDividerHeight(dp(1));
        adapter=new ArrayAdapter<DocumentFile>(this,android.R.layout.simple_list_item_1,filtered){
            @Override public View getView(int pos,View old,ViewGroup parent){
                TextView row=(TextView)super.getView(pos,old,parent); DocumentFile item=getItem(pos);
                String name=item.getName()==null?"(unnamed)":item.getName();
                boolean mark=selected.contains(item.getUri().toString());
                row.setText((mark?"✓  ":"")+(item.isDirectory()?"▰  ":"▱  ")+name+(item.isDirectory()?"/":"")+"   "+(item.isDirectory()?"":readable(item.length())));
                row.setTextColor(item.isDirectory()?0xFFFF7272:0xFFE4E4E7); row.setTextSize(16);
                row.setPadding(dp(12),dp(12),dp(12),dp(12)); row.setBackgroundColor(mark?0xFF402020:0xFF171719); return row;
            }
        }; rows.setAdapter(adapter);
        rows.setOnItemClickListener((p,v,pos,id)->{DocumentFile f=filtered.get(pos); if(selecting){toggleItem(f);} else if(f.isDirectory()){folder=f;reload();} else fileActions(f);});
        rows.setOnItemLongClickListener((p,v,pos,id)->{if(!selecting){selecting=true;selectButton.setText("Done");}toggleItem(filtered.get(pos));return true;});
        page.addView(rows,new LinearLayout.LayoutParams(-1,0,1));
        summary=label("Choose Storage to grant folder access",12,0xFF929298,false); page.addView(summary,new LinearLayout.LayoutParams(-1,dp(30)));
        addButton(page,"Close",()->finish()); setContentView(page);
        searchBox.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){filter(s.toString());}public void afterTextChanged(Editable e){}});
    }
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
    private void reload(){all.clear();if(folder!=null&&folder.isDirectory()){DocumentFile[] fs=folder.listFiles();if(fs!=null)Collections.addAll(all,fs);}sortFiles("name");filter(searchBox==null?"":searchBox.getText().toString());if(location!=null)location.setText(folder==null?"No folder selected":folder.getName());if(upButton!=null)upButton.setEnabled(folder!=null&&folder.getParentFile()!=null);updateSummary();}
    private void filter(String query){filtered.clear();String q=query.toLowerCase(Locale.ROOT).trim();for(DocumentFile f:all){String n=String.valueOf(f.getName()).toLowerCase(Locale.ROOT);if(q.isEmpty()||n.contains(q))filtered.add(f);}if(adapter!=null)adapter.notifyDataSetChanged();updateSummary();}
    private void updateSummary(){if(summary!=null)summary.setText(filtered.size()+" displayed / "+all.size()+" items • "+selected.size()+" selected");}
    private void sortFiles(String mode){Comparator<DocumentFile> cmp=(a,b)->{if(a.isDirectory()!=b.isDirectory())return a.isDirectory()?-1:1;switch(mode){case "date":return Long.compare(b.lastModified(),a.lastModified());case "size":return Long.compare(b.length(),a.length());case "type":return ext(a.getName()).compareToIgnoreCase(ext(b.getName()));default:return String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName()));}};all.sort(cmp);}
    private void sortDialog(){new AlertDialog.Builder(this).setTitle("Sort by").setItems(new String[]{"Name","Date modified","Size","File type"},(d,w)->{sortFiles(new String[]{"name","date","size","type"}[w]);filter(searchBox.getText().toString());}).show();}
    private void goUp(){if(folder==null)return;DocumentFile p=folder.getParentFile();if(p!=null){folder=p;reload();}}
    private void createFolder(){if(folder==null||!folder.canWrite()){toast("Select writable storage.");return;}EditText input=new EditText(this);input.setHint("Folder name");new AlertDialog.Builder(this).setTitle("Create folder").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Create",(d,w)->{String n=input.getText().toString().trim();if(!n.isEmpty())toast(folder.createDirectory(n)==null?"Failed":"Folder created");reload();}).show();}
    private void fileActions(DocumentFile f){String[] items=f.isDirectory()?new String[]{"Open","Copy to…","Move to…","Rename","Delete","Info","Add favorite"}:new String[]{"Open with…","Copy to…","Move to…","Rename","Delete","Info","Add favorite","APK details/install","Browse ZIP"};
        new AlertDialog.Builder(this).setTitle(f.getName()).setItems(items,(d,w)->{switch(items[w]){case "Open":folder=f;reload();break;case "Open with…":openFile(f);break;case "Copy to…":pendingOperation="copy-single";pendingFile=f;chooseDestination();break;case "Move to…":pendingOperation="move-single";pendingFile=f;chooseDestination();break;case "Rename":rename(f);break;case "Delete":deleteOne(f);break;case "Info":info(f);break;case "Add favorite":saveFavorite(f);break;case "APK details/install":apkInfo(f);break;case "Browse ZIP":browseZip(f);break;}}).show();}
    private DocumentFile pendingFile;
    private void openFile(DocumentFile f){try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(f.getUri(),f.getType()==null?"*/*":f.getType());i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Open file"));addRecent(f);}catch(Exception e){toast("No compatible app found.");}}
    private void chooseDestination(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,PICK_DEST);}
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
    private Button btn(String s){Button b=new Button(this);b.setText(s);b.setTextColor(0xFFFFFFFF);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB82028));return b;}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);if(bold)t.setTypeface(null,android.graphics.Typeface.BOLD);return t;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}