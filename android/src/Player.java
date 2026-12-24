package studio.keys.nocturne;
import android.accessibilityservice.*;
import android.view.accessibility.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.os.*;
import java.util.*;
import static studio.keys.nocturne.Home.*;

public class Player extends AccessibilityService {
 static Player instance;
 Handler h=new Handler(Looper.getMainLooper());
 WindowManager wm;WindowManager.LayoutParams params;LinearLayout box,menu;
 final Finder finder=new Finder();List<Search.Hit> online=new ArrayList<>();
 SeekBar bar; TextView fav;String sequence="";boolean dragging,resume;boolean ended;
 TextView title,toggle,info;Point size=new Point();
 String name=Library.names[0];Music music=Library.get(0);Music.Clock clock=new Music.Clock();
 int version,load;boolean loading,visible;String loadError;
 int d(int v){return dp(this,v);}
 long now(){return SystemClock.uptimeMillis();}
 TextView channelLabel;
 GameChannel displayed,selection;
 GameChannel foreground(){
  AccessibilityNodeInfo root=getRootInActiveWindow();
  if(root==null){
   List<AccessibilityWindowInfo> windows=getWindows();
   try{
    for(AccessibilityWindowInfo w:windows){
     if(w.isFocused()&&w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION){
      root=w.getRoot();
      break;
     }
    }
   }finally{for(AccessibilityWindowInfo w:windows)w.recycle();}
  }
  if(root==null)return null;
  try{return GameChannel.find(root.getPackageName());}
  finally{root.recycle();}
 }
 boolean landscape(){
  wm.getDefaultDisplay().getRealSize(size);
  return size.x>size.y;
 }
 boolean game(){
  return visible&&displayed!=null&&landscape()&&foreground()==displayed;
 }
 public void onServiceConnected(){
  int saved=getSharedPreferences("songs",0).getInt("last",0);if(saved>=0&&saved<Library.count){name=Library.names[saved];music=Library.get(saved);}instance=this;wm=(WindowManager)getSystemService(WINDOW_SERVICE);
  box=new LinearLayout(this);box.setOrientation(1);box.setBackground(bg(this,0xf6101b2b,16));box.setPadding(d(8),d(4),d(8),d(6));
  channelLabel=label(this,"",12,GRAY);box.addView(channelLabel,-1,-2);
  title=label(this,"",15,GOLD);title.setSingleLine();title.setEllipsize(android.text.TextUtils.TruncateAt.END);box.addView(title,-1,d(36));
  params=new WindowManager.LayoutParams(d(280),-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
  params.gravity=Gravity.LEFT|Gravity.TOP;params.x=d(12);params.y=d(8);
  title.setOnClickListener(v->choose());
  title.setOnTouchListener(new View.OnTouchListener(){
   float x,y;int a,b;boolean drag;
   public boolean onTouch(View v,MotionEvent e){
    if(e.getAction()==0){x=e.getRawX();y=e.getRawY();a=params.x;b=params.y;drag=false;}
    else if(e.getAction()==2){
     int dx=(int)(e.getRawX()-x),dy=(int)(e.getRawY()-y);
     if(Math.abs(dx)+Math.abs(dy)>d(5))drag=true;
     if(drag){params.x=Math.max(0,Math.min(size.x-box.getWidth(),a+dx));params.y=Math.max(0,Math.min(size.y-box.getHeight(),b+dy));wm.updateViewLayout(box,params);}
    }else if(e.getAction()==1&&!drag)v.performClick();return true;
   }
  });
  menu=new LinearLayout(this);menu.setOrientation(1);box.addView(menu,-1,-2);menu.setVisibility(8);
  search=new EditText(this);search.setHint("歌名 / 歌手 / 编号");search.setTextSize(14);search.setSingleLine();search.setTextColor(WHITE);search.setHintTextColor(GRAY);
  search.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
  LinearLayout tabs=new LinearLayout(this);menu.addView(tabs,-1,d(35));
  for(int j=0;j<5;j++){final int k=j;tab[j]=button(this,new String[]{"流行","收藏","本地","社区","列表"}[j],false,v->switchTo(k));tabs.addView(tab[j],new LinearLayout.LayoutParams(0,-1,1));}
  menu.addView(search,-1,d(40));results=new ListView(this);menu.addView(results,-1,d(90));
  adapter=finder.preview.rows(this,filtered,online,true,hit->{
   if(finder.busy)return;
   info.setText("正在下载并验证…");
   finder.download(getFilesDir(),hit,(file,error)->{if(error!=null){info.setText(error);return;}closeMenu();select(END,file);});
  });results.setAdapter(adapter);finder.attach(results);
  results.setOnItemLongClickListener((p,v,i,l)->{if(online.isEmpty()&&i<filtered.size()){Lists.toggle(this,Lists.QUEUE,filtered.get(i));if(group==4)filter(search.getText().toString());}return true;});
  results.setOnItemClickListener((parent,v,pos,l)->{if(finder.busy||pos>=filtered.size())return;
   if(!online.isEmpty()){finder.preview.toggle(this,online.get(pos));return;}
   String n=filtered.get(pos);int id=all.indexOf(n);closeMenu();chooseTrack(id,n,group==4?Lists.QUEUE:group==1?Lists.FAV:"");});
  search.setOnTouchListener((v,e)->{
   if(e.getAction()==MotionEvent.ACTION_DOWN){
    params.flags&=~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
    params.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN;
    wm.updateViewLayout(box,params);search.requestFocus();
    search.postDelayed(()->{if(visible&&menu.getVisibility()==0)keyboard().showSoftInput(search,0);},150);
   }return false;
  });
  search.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(android.text.Editable s){}
   public void onTextChanged(CharSequence s,int a,int b,int c){filter(s.toString());}
  });
  LinearLayout controls=new LinearLayout(this);box.addView(controls);
  toggle=button(this,"播放",true,v->{if(clock.playing)pause();else play();});
  controls.addView(toggle,new LinearLayout.LayoutParams(0,d(42),1));
  controls.addView(button(this,"停止",false,v->stop()),new LinearLayout.LayoutParams(0,d(42),1));
  fav=button(this,"☆",false,v->{Lists.toggle(this,Lists.FAV,name);update();});
  controls.addView(fav,d(40),d(42));
  bar=new SeekBar(this);bar.setMax(10000);
  bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar b){resume=clock.playing;pause();dragging=true;}
   public void onProgressChanged(SeekBar b,int val,boolean user){
    if(!user||loading)return;long last=music.beats.get(music.beats.size()-1).ms;
    ended=false;clock.seek(music,Math.min(last,(last+36)*val/10000));info.setText(stamp(clock.position)+" / "+stamp(last+36));
   }
   public void onStopTrackingTouch(SeekBar b){dragging=false;update();if(resume)play();}
  });
  bar.setProgressTintList(android.content.res.ColorStateList.valueOf(GOLD));box.addView(bar,-1,d(30));
  info=label(this,"",12,GRAY);box.addView(info,-1,d(23));update();h.post(watch);
  String queued=Lists.prefs(this).getString("pending",null);
  if(queued!=null){Lists.prefs(this).edit().remove("pending").apply();List<String> entries=songs(this);entries.addAll(Library.count,catalog(this));int k=entries.indexOf(queued);if(k>=0){chooseTrack(k,queued,Lists.prefs(this).getString("pendingList",""));return;}}
  if(saved>=Library.count&&saved<END)select(saved,catalog(this).get(saved-Library.count));
 }
 EditText search;ListView results;ArrayAdapter<String> adapter;
 List<String> all=new ArrayList<>(),filtered=new ArrayList<>();
 android.view.inputmethod.InputMethodManager keyboard(){return (android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);}
 TextView[] tab=new TextView[5];int group=0;
 void switchTo(int g){
  group=g;
  for(int j=0;j<5;j++){tab[j].setBackground(bg(this,j==g?GOLD:CARD,9));tab[j].setTextColor(j==g?INK:WHITE);}
  search.setHint(g==3?"社区搜索 · 歌名或歌手":g==0?"歌名 / 歌手 / 编号":g==1||g==4?"搜索列表中的歌曲":"练习曲 / 本地 MIDI");
  if(search.length()==0)filter("");else search.setText("");results.setSelection(0);
 }
 void filter(String q){
  finder.cancel();online.clear();filtered.clear();q=q.trim().toLowerCase(Locale.ROOT);
  if(group==1||group==4)for(String n:Lists.get(this,group==1?Lists.FAV:Lists.QUEUE))if(all.contains(n)&&n.toLowerCase(Locale.ROOT).contains(q))filtered.add(n);
  if(group==0&&SPECIAL.toLowerCase(Locale.ROOT).contains(q))filtered.add(SPECIAL);
  for(int i=0;(group==0||group==2)&&i<all.size();i++){
   if(group==0&&(i<Library.count||i>=REQUEST))continue;

   if(group==2&&i>=Library.count&&i<END)continue;
   String n=all.get(i);if(n.toLowerCase(Locale.ROOT).contains(q))filtered.add(n);
  }
  if(filtered.isEmpty()&&!q.isEmpty()&&(group==0||group==2))for(String n:all)if(n.toLowerCase(Locale.ROOT).contains(q))filtered.add(n);
  if(group==3||(filtered.isEmpty()&&!q.isEmpty()&&group!=1&&group!=4)){
   adapter.notifyDataSetChanged();
   finder.find(q,(hits,msg)->{
    int start=online.size();
    for(int i=start;i<hits.size();i++){online.add(hits.get(i));filtered.add(hits.get(i).display());}
    adapter.notifyDataSetChanged();if(start==0)results.setSelection(0);if(!finder.busy)info.setText(msg);
   });return;
  }
  adapter.notifyDataSetChanged();results.setSelection(0);info.setText("找到 "+filtered.size()+" 项 · 点曲名收起");
 }
 void closeMenu(){
  if(menu.getVisibility()!=0)return;finder.cancel();bar.setVisibility(0);
  keyboard().hideSoftInputFromWindow(search.getWindowToken(),0);search.clearFocus();
  menu.setVisibility(8);params.flags|=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
  if(visible)wm.updateViewLayout(box,params);update();
 }
 void choose(){
  if(menu.getVisibility()==0){closeMenu();return;}
  pause();all=songs(this);all.addAll(Library.count,catalog(this));
  bar.setVisibility(8);switchTo(group);menu.setVisibility(0);
 }
 void select(int id,String n){chooseTrack(id,n,"");}
 void chooseTrack(int id,String n,String list){loadTrack(id,n,list,false);}
 void loadTrack(int id,String n,String list,boolean auto){
  sequence=list;bar.setEnabled(false);fav.setEnabled(false);
  stop();loadError=null;int token=++load;loading=true;toggle.setEnabled(false);bar.setProgress(0);title.setText("☰  "+n);info.setText("正在读取曲谱…");
  new Thread(()->{
   try{
    Music m=id<Library.count?Library.get(id):id<END?builtIn(this,id):Music.parse(Music.read(openFileInput(n)));
    h.post(()->{if(load==token){music=m;name=n;group=sequence.equals(Lists.QUEUE)?4:sequence.equals(Lists.FAV)?1:id>=END?2:0;if(id<END)getSharedPreferences("songs",0).edit().putInt("last",id).apply();loading=false;toggle.setEnabled(true);bar.setEnabled(true);fav.setEnabled(true);update();if(auto&&visible&&menu.getVisibility()!=0)play();}});
   }catch(Exception e){h.post(()->{if(load==token){loading=false;loadError=n+" · "+errorText(e);info.setText("读谱失败 · 点曲名重新选择");toggle.setText("不可用");android.widget.Toast.makeText(this,loadError,android.widget.Toast.LENGTH_LONG).show();}});}
  }).start();
 }
 static String stamp(long ms){return String.format(Locale.ROOT,"%02d:%02d",ms/60000,ms/1000%60);}
 void progress(){
  if(dragging||menu.getVisibility()==0||loading||loadError!=null)return;
  long duration=music.beats.get(music.beats.size()-1).ms+36;
  long t=ended?duration:Math.min(duration,clock.playing?Math.min(clock.at(now()),clock.index<music.beats.size()?music.beats.get(clock.index).ms+36:duration):clock.position);
  bar.setProgress((int)(10000*t/duration));
  info.setText((ended?"已完成":clock.playing?"播放中":clock.index>0?"已暂停":"待播放")+"   "+stamp(t)+" / "+stamp(duration)+"   "+(100*t/duration)+"%");
 }
 void update(){
  if(loadError!=null||loading)return;
  fav.setText(Lists.get(this,Lists.FAV).contains(name)?"★":"☆");title.setText("☰  "+name);toggle.setText(clock.playing?"暂停":clock.index>0?"继续":"播放");
  progress();
 }
 void pause(){version++;h.removeCallbacks(step);clock.pause(now());update();}
 void stop(){finder.preview.clear();ended=false;pause();clock.reset();update();}
 void play(){
  if(loading||loadError!=null||!game())return;
  closeMenu();
  if(Math.abs(size.x/(double)size.y-2844.0/1280)>0.045){info.setText("屏幕比例与预设不符");return;}
  ended=false;clock.play(now());update();h.post(step);
 }
 Runnable step=()->tick();
 void tick(){
  if(!clock.playing)return;
  if(clock.index>=music.beats.size()){stop();ended=true;progress();
   if(sequence.equals(Lists.QUEUE)&&visible&&game()){
    List<String> items=Lists.get(this,sequence);int at=items.indexOf(name);List<String> entries=songs(this);entries.addAll(Library.count,catalog(this));
    if(at>=0)for(int j=at+1;j<items.size();j++){String next=items.get(j);int id=entries.indexOf(next);if(id>=0){loadTrack(id,next,sequence,true);break;}}
   }return;}
  Music.Beat beat=music.beats.get(clock.index);
  long wait=beat.ms-clock.at(now());
  if(wait>0){h.postDelayed(step,wait);return;}
  if(!game()){pause();return;}
  if(wait< -60)clock.start-=wait;
  GestureDescription.Builder builder=new GestureDescription.Builder();
  int count=0;int[] loc=new int[2];box.getLocationOnScreen(loc);
  for(int k:beat.keys.descendingSet()){
   if(count++>=Math.min(10,GestureDescription.getMaxStrokeCount()))break;
   float x=Music.X[k%12]*size.x/2844f,y=Music.y(k)*size.y/1280f;
   if(x>=loc[0]&&x<loc[0]+box.getWidth()&&y>=loc[1]&&y<loc[1]+box.getHeight()){
    pause();info.setText("面板遮住琴键，请拖动曲名");return;
   }
   Path p=new Path();p.moveTo(x,y);builder.addStroke(new GestureDescription.StrokeDescription(p,0,36));
  }
  int token=version;
  boolean ok=dispatchGesture(builder.build(),new GestureResultCallback(){
   public void onCompleted(GestureDescription g){if(token==version){clock.index++;progress();h.post(step);}}
   public void onCancelled(GestureDescription g){if(token==version){pause();info.setText("触控中断，点播放重试");}}
  },h);
  if(!ok){pause();info.setText("触控失败，请检查服务");}
 }
 Runnable watch=new Runnable(){public void run(){sync();if(clock.playing)progress();h.postDelayed(this,clock.playing?250:650);}};
 void sync(){
  if(box==null)return;
  boolean wide=landscape();
  if(wide&&visible&&menu.getVisibility()==0&&(params.flags&WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)==0){
   AccessibilityNodeInfo r=getRootInActiveWindow();
   if(r!=null){String p=String.valueOf(r.getPackageName());r.recycle();if(p.equals(getPackageName()))return;}
  }
  GameChannel actual=wide?foreground():null;
  GameChannel chosen=preferred(this);
  if(actual!=displayed||chosen!=selection){
   if(visible&&actual!=null&&actual!=displayed)pause();
   displayed=actual;
   selection=chosen;
   if(actual!=null)channelLabel.setText(actual.caption(chosen));
  }
  boolean show=actual!=null;
  if(show==visible)return;
  if(show){wm.addView(box,params);visible=true;}
  else{closeMenu();pause();wm.removeView(box);visible=false;}
 }
 public void onAccessibilityEvent(AccessibilityEvent e){if(box!=null)sync();}
 public void onInterrupt(){finder.preview.clear();if(box!=null)pause();}
 public void onDestroy(){instance=null;finder.cancel();version++;load++;h.removeCallbacksAndMessages(null);if(visible)wm.removeView(box);super.onDestroy();}
}
