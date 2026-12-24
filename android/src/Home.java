package studio.keys.nocturne;
import android.app.*;
import android.os.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.provider.*;
import java.io.*;
import java.util.*;

public class Home extends Activity {
 static final int INK=0xff101b2b,CARD=0xff1b2c42,GOLD=0xffffd393,WHITE=0xfff6f3ea,GRAY=0xffb8c9de;
 static int dp(Context c,int d){return Math.round(c.getResources().getDisplayMetrics().density*d);}
 static GradientDrawable bg(Context c,int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(c,r));return g;}
 static TextView label(Context c,String s,int size,int color){
  TextView v=new TextView(c);v.setText(s);v.setTextColor(color);v.setTextSize(size);v.setGravity(Gravity.CENTER_VERTICAL);return v;
 }
 static TextView button(Context c,String s,boolean primary,View.OnClickListener click){
  TextView v=label(c,s,15,primary?INK:WHITE);v.setGravity(Gravity.CENTER);
  v.setBackground(bg(c,primary?GOLD:CARD,12));v.setOnClickListener(click);v.setMinHeight(dp(c,44));return v;
 }
 static final int POP=909,REQUEST=Library.count+POP,END=REQUEST+1;
 static final String SPECIAL="願い～あの頃のキミへ～ · 把回忆拼好给你（改编）";
 static List<String> catalog(Context c){
  List<String> a=readList(c,"titles.txt");a.add(SPECIAL);return a;
 }
 static Music builtIn(Context c,int id)throws IOException{
  int slot=id-Library.count;
  String file=Book.file(slot);
  try{return Book.read(c.getAssets().open(file),slot);}
  catch(IOException first){
   try(java.util.zip.ZipFile zip=new java.util.zip.ZipFile(c.getApplicationInfo().sourceDir)){
    java.util.zip.ZipEntry e=zip.getEntry("assets/"+file);
    if(e==null)throw new IOException("安装包缺少 "+file);
    return Book.read(zip.getInputStream(e),slot);
   }
  }
 }
 static String errorText(Exception e){
  String msg=e.getMessage();return e.getClass().getSimpleName()+(msg==null?"":" · "+msg);
 }
 boolean checking;
 void checkBook(TextView button){
  if(checking)return;checking=true;button.setText("正在检查曲库…");
  new Thread(()->{
   int count=0;String failure=null;
   try{
    List<String> names=catalog(this);
    if(names.size()!=Book.COUNT)throw new IOException("目录数量 "+names.size());
    for(int i=0;i<Book.COUNT;i++){
     try{builtIn(this,i+Library.count);count++;}
     catch(Exception e){if(failure==null)failure=names.get(i)+" · "+errorText(e);}
     if(i%50==0){int pos=i+1;runOnUiThread(()->button.setText("检查中  "+pos+" / "+Book.COUNT));}
     if(isDestroyed())return;
    }
   }catch(Exception e){failure=errorText(e);}
   String result="可读取 "+count+" / "+Book.COUNT+(failure==null?"，所有内置曲谱校验通过。":"，首个错误为 "+failure);
   runOnUiThread(()->{checking=false;if(!isFinishing()&&!isDestroyed()){button.setText("曲库自检");new AlertDialog.Builder(this).setTitle("曲库自检").setMessage(result).setPositiveButton("确定",null).show();}});
  }).start();
 }
 static List<String> readList(Context c,String file){
  List<String> a=new ArrayList<>();
  try(java.io.BufferedReader r=new java.io.BufferedReader(new java.io.InputStreamReader(c.getAssets().open(file),"UTF-8"))){
   String line;while((line=r.readLine())!=null)a.add(line);
  }catch(IOException e){throw new IllegalStateException(e);}
  return a;
 }
 void browse(){
  List<String> titles=readList(this,"titles.txt");
  titles.add(0,SPECIAL);
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);
  EditText input=new EditText(this);input.setHint("歌名、歌手或编号");input.setSingleLine();panel.addView(input);
  ListView results=new ListView(this);panel.addView(results,new LinearLayout.LayoutParams(-1,dp(this,310)));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("流行歌曲 · 选择曲目").setView(panel).setNegativeButton("关闭",null).create();
  ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>(titles));results.setAdapter(a);
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int x,int y,int z){}
   public void afterTextChanged(android.text.Editable s){}
   public void onTextChanged(CharSequence s,int x,int y,int z){
    a.setNotifyOnChange(false);a.clear();String q=s.toString().trim().toLowerCase(Locale.ROOT);
    for(String n:titles)if(n.toLowerCase(Locale.ROOT).contains(q))a.add(n);
    a.notifyDataSetChanged();results.setSelection(0);
   }
  });
  results.setOnItemLongClickListener((p,v,i,l)->{Lists.actions(this,a.getItem(i),false);return true;});
  results.setOnItemClickListener((p,v,i,l)->{
   String song=a.getItem(i);int index=song.equals(SPECIAL)?REQUEST:Library.count+titles.indexOf(song)-1;
   getSharedPreferences("songs",0).edit().putInt("last",index).apply();
   if(Player.instance!=null)Player.instance.select(index,song);
   dialog.dismiss();Toast.makeText(this,"已选 "+song,Toast.LENGTH_SHORT).show();
  });
  dialog.show();
 }
 static List<String> songs(Context c){
  List<String> names=new ArrayList<>(Arrays.asList(Library.names));
  String[] files=c.fileList();Arrays.sort(files);for(String f:files)if(f.endsWith(".mid"))names.add(f);return names;
 }
 LinearLayout root;TextView status;boolean busy;
 void row(View v,int margin){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(this,margin);root.addView(v,p);
 }
 void line(String s,int size,int color,int margin){row(label(this,s,size,color),margin);}
 public void onCreate(Bundle b){
  super.onCreate(b);ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(INK);
  root=new LinearLayout(this);root.setOrientation(1);scroll.addView(root);setContentView(scroll);
  int pad=dp(this,22);scroll.setOnApplyWindowInsetsListener((v,w)->{root.setPadding(pad,pad+w.getSystemWindowInsetTop(),pad,pad+w.getSystemWindowInsetBottom());return w;});
 }
 protected void onResume(){super.onResume();render();}
 private Finder community;
 protected void onStop(){if(community!=null)community.preview.clear();super.onStop();}
 void lookup(){
  List<String> songs=songs(this);songs.addAll(Library.count,catalog(this));
  Finder finder=new Finder();community=finder;List<Search.Hit> remote=new ArrayList<>();List<String> names=new ArrayList<>();
  LinearLayout body=new LinearLayout(this);body.setOrientation(1);int pad=dp(this,14);body.setPadding(pad,0,pad,0);
  EditText input=new EditText(this);input.setHint("输入曲名或歌手");input.setSingleLine();body.addView(input);
  TextView msg=label(this,"本地无结果时将关键词发往社区",13,GOLD);body.addView(msg);
  ListView list=new ListView(this);body.addView(list,-1,dp(this,285));

  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("社区曲库 · 搜歌").setView(body).setNegativeButton("关闭",null).create();
  dialog.setOnDismissListener(d->{finder.cancel();if(community==finder)community=null;});
  ArrayAdapter<String> a=finder.preview.rows(this,names,remote,false,hit->{
   if(finder.busy)return;
   msg.setText("正在下载并验证 MIDI…");input.setEnabled(false);
   finder.download(getFilesDir(),hit,(file,error)->{
    input.setEnabled(true);if(error!=null){msg.setText(error);return;}
    if(Player.instance!=null)Player.instance.select(END,file);
    dialog.dismiss();done("已保存到本地 · "+file);
   });
  });
  list.setAdapter(a);finder.attach(list);msg.setOnClickListener(v->finder.retry());
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int i,int j,int k){}
   public void afterTextChanged(android.text.Editable s){}
   public void onTextChanged(CharSequence s,int i,int j,int k){
    finder.cancel();remote.clear();names.clear();String q=s.toString().trim().toLowerCase(Locale.ROOT);
    if(!q.isEmpty())for(String n:songs)if(n.toLowerCase(Locale.ROOT).contains(q))names.add(n);
    a.notifyDataSetChanged();msg.setText(q.isEmpty()?"本地无结果时将关键词发往社区":"本地找到 "+names.size()+" 项");
    list.setSelection(0);if(names.isEmpty())finder.find(q,(hits,message)->{
     if(!finder.busy)msg.setText(message);for(int n=remote.size();n<hits.size();n++){remote.add(hits.get(n));names.add(hits.get(n).display());}a.notifyDataSetChanged();
    });
   }
  });
  list.setOnItemLongClickListener((p,v,i,l)->{if(remote.isEmpty()&&i<names.size())Lists.actions(this,names.get(i),songs.indexOf(names.get(i))>=END);return true;});
  list.setOnItemClickListener((p,v,i,l)->{
   if(finder.busy||i>=names.size())return;
   if(remote.isEmpty()){
    String n=names.get(i);int id=songs.indexOf(n);if(id<END)getSharedPreferences("songs",0).edit().putInt("last",id).apply();
    if(Player.instance!=null)Player.instance.select(id,n);
    dialog.dismiss();Toast.makeText(this,"已选 "+n,Toast.LENGTH_SHORT).show();return;
   }
   finder.preview.toggle(this,remote.get(i));
  });
  dialog.show();input.setText("");
 }
 static GameChannel preferred(Context c){
  return GameChannel.find(c.getSharedPreferences("songs",0).getString("gamePackage",""));
 }
 void channelPicker(){
  line("第五人格版本",14,GRAY,4);
  List<GameChannel> channels=Arrays.asList(GameChannel.OFFICIAL,GameChannel.HUAWEI,GameChannel.OPPO,
    GameChannel.VIVO,GameChannel.XIAOMI,GameChannel.BILIBILI,GameChannel.TENCENT_APP_STORE,GameChannel.MEIZU);
  String[] names=new String[channels.size()+1];
  names[0]="自动识别";
  for(int i=0;i<channels.size();i++)names[i+1]=channels.get(i).label;
  GameChannel saved=preferred(this);
  Spinner picker=new Spinner(this,Spinner.MODE_DROPDOWN);
  picker.setContentDescription("第五人格版本");
  picker.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,names));
  picker.setSelection(channels.indexOf(saved)+1);
  picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
   public void onNothingSelected(AdapterView<?> p){}
   public void onItemSelected(AdapterView<?> p,View view,int i,long id){
    getSharedPreferences("songs",0).edit().putString("gamePackage",i==0?"":channels.get(i-1).pkg).apply();
   }
  });
  row(picker,12);
 }
 void render(){
  root.removeAllViews();line("NOCTURNE    /    36 KEYS",12,GOLD,6);line("夜奏琴谱",32,WHITE,4);
  line(Player.instance==null?"尚未连接无障碍服务":"服务已连接 · 游戏横屏时自动显示面板",15,GOLD,12);
  channelPicker();
  line("服务会检查前台包名，仅在第五人格中按你的指令模拟触控。社区搜索会发送关键词。保存时勾选分享会直接公开转谱 MIDI 和曲目信息，不上传原音频或窗口内容。请确认游戏允许自动演奏，用完可关闭服务。",14,GRAY,10);
  row(button(this,"打开无障碍设置",true,v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))),14);
  line("无需导入，直接进入自由演奏，保持黑键开启。拖动曲名移动面板，点曲名选歌。请先试弹，再播放全曲。离开琴键界面前请停止。",15,WHITE,18);
  row(button(this,"音频转谱   ·   MP3 等音频转 MIDI",false,v->startActivity(new Intent(this,Convert.class))),16);
  row(button(this,"搜歌   ·   本地与社区曲库",true,v->lookup()),18);
  line("点歌名试听，满意后点「下载」保存到本地。输入关键词优先查本地，找不到时再发往社区。",13,GRAY,8);
  LinearLayout shortcuts=new LinearLayout(this);
  for(String k:new String[]{Lists.FAV,Lists.QUEUE}){
   LinearLayout.LayoutParams param=new LinearLayout.LayoutParams(0,-2,1);param.setMargins(3,0,3,0);
   shortcuts.addView(button(this,k,false,v->Lists.manage(this,k)),param);
  }
  row(shortcuts,16);line("点列表中的歌开始选曲，长按可调整顺序。播放列表会依次演奏至末尾。",13,GRAY,8);
  line("离线曲库",22,WHITE,24);
  row(button(this,"流行歌曲    /    910 首",true,v->browse()),12);
  row(button(this,"曲库自检",false,v->checkBook((TextView)v)),10);
  line("流行首项为《願い》相关改编《把回忆拼好给你》（Snowie_Xuexuejian）。长按任意歌曲可收藏或加入播放列表。",13,GRAY,10);
  line("曲库来源    POP909 · Music X Lab。",12,GRAY,8);
  line("练习曲与本地文件",19,WHITE,18);
  row(button(this,busy?"正在解析…":"可选   ＋   添加自己的 MIDI",false,v->{if(!busy)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),8);}),12);
  line("支持 0 / 1 型 MIDI，单个文件最多 4 MB。忽略鼓轨，超出 C3–B5 的音按八度折回。和弦同步短按，最多 10 指。",13,GRAY,10);
  List<String> list=songs(this);
  for(int i=0;i<list.size();i++){
   String name=list.get(i);TextView t=label(this,(i<Library.count?"内置    ":"MIDI    ")+name,16,WHITE);t.setMinHeight(dp(this,44));row(t,4);
   boolean local=i>=Library.count;t.setOnLongClickListener(v->{Lists.actions(this,name,local);return true;});
  }
  line("长按可收藏、加入播放列表或删除本地副本。",13,GRAY,14);
 }
 protected void onActivityResult(int req,int result,Intent intent){
  super.onActivityResult(req,result,intent);if(result!=RESULT_OK||intent==null||intent.getData()==null)return;
  busy=true;
  new Thread(()->{
   try{
    ContentResolver r=getContentResolver();android.net.Uri uri=intent.getData();String name="新曲";
    try(android.database.Cursor cursor=r.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
     if(cursor!=null&&cursor.moveToFirst())name=cursor.getString(0);
    }
    name=name.replaceAll("(?i)\\.midi?$","").replaceAll("[^\\p{L}\\p{N} _.-]","_").trim();
    if(name.length()>46)name=name.substring(0,46);if(name.isEmpty())name="新曲";
    byte[] bytes=Music.read(r.openInputStream(uri));Music music=Music.parse(bytes);
    String f=name+".mid";int i=2;while(getFileStreamPath(f).exists())f=name+" ("+(i++)+").mid";
    File tmp=File.createTempFile("import",".tmp",getFilesDir());
    try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);}
    if(!tmp.renameTo(getFileStreamPath(f)))throw new IOException("保存失败");
    done("已导入 "+f+" · "+music.beats.size()+" 组音符");
   }catch(Exception e){done("导入失败 · "+e.getMessage());}
  }).start();
 }
 void done(String s){runOnUiThread(()->{busy=false;Toast.makeText(this,s,Toast.LENGTH_LONG).show();if(!isDestroyed())render();});}
}
