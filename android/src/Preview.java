package studio.keys.nocturne;

import android.content.Context;
import android.media.*;
import android.os.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import static studio.keys.nocturne.Home.*;

final class Preview {
 private final Handler ui=new Handler(Looper.getMainLooper());
 private MediaPlayer player;
 private String active,cacheId;
 private byte[] cache;
 private boolean prepared,playing,dragging;
 private int generation;
 private BaseAdapter adapter;
 private SeekBar seek;
 private TextView timer;
 private final Runnable pulse=new Runnable(){
  public void run(){
   if(!prepared||player==null)return;
   if(!dragging&&seek!=null&&timer!=null){
    int t=player.getCurrentPosition();
    seek.setProgress(t);timer.setText(time(t)+" / "+time(seek.getMax()));
   }
   if(playing)ui.postDelayed(this,350);
  }
 };
 private static String time(int ms){return String.format(Locale.ROOT,"%d:%02d",ms/60000,ms/1000%60);}
 private void redraw(){if(adapter!=null)adapter.notifyDataSetChanged();}
 private void release(){
  generation++;ui.removeCallbacks(pulse);
  if(player!=null){player.release();player=null;}
  prepared=playing=dragging=false;active=null;timer=null;seek=null;
 }
 void clear(){release();cache=null;cacheId=null;redraw();}
 byte[] cached(Search.Hit hit){return hit.id.equals(cacheId)?cache:null;}
 private void fail(Context c,String msg){release();redraw();Toast.makeText(c,msg,Toast.LENGTH_SHORT).show();}
 private void playPause(Context c){
  try{
   if(playing)player.pause();else player.start();
   playing=!playing;redraw();ui.removeCallbacks(pulse);ui.post(pulse);
  }catch(RuntimeException ex){fail(c,"系统无法试听这份 MIDI，仍可下载");}
 }
 void toggle(Context c,Search.Hit hit){
  if(hit.id.equals(active)){
   if(prepared)playPause(c);else{release();redraw();}
   return;
  }
  release();active=hit.id;redraw();
  int tag=generation;
  byte[] reuse=cached(hit);
  new Thread(()->{
   try{
    byte[] bytes=reuse!=null?reuse:Search.fetch(hit);
    Music.parse(bytes);
    ui.post(()->{
     if(tag!=generation)return;
     cacheId=hit.id;cache=bytes;
     prepare(c,bytes);
    });
   }catch(Exception e){ui.post(()->{if(tag==generation)fail(c,"试听加载失败，请检查网络或重新打开曲库");});}
  },"community-preview").start();
 }
 private void prepare(Context c,byte[] bytes){
  File tmp=null;
  try{
   tmp=File.createTempFile("community-",".mid",c.getCacheDir());
   try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);}
   player=new MediaPlayer();
   player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
   try(FileInputStream in=new FileInputStream(tmp)){player.setDataSource(in.getFD());}
   player.setOnPreparedListener(p->{if(p==player){prepared=true;playPause(c);}});
   player.setOnCompletionListener(p->{if(p==player){release();redraw();}});
   player.setOnErrorListener((p,w,e)->{if(p==player)fail(c,"系统无法试听这份 MIDI，仍可下载");return true;});
   player.prepareAsync();
  }catch(Exception e){fail(c,"系统无法试听这份 MIDI，仍可下载");}
  finally{if(tmp!=null)tmp.delete();}
 }
 interface Action {void download(Search.Hit hit);}
 ArrayAdapter<String> rows(Context c,List<String> names,List<Search.Hit> remote,boolean compact,Action action){
  ArrayAdapter<String> result=new ArrayAdapter<String>(c,android.R.layout.simple_list_item_1,names){
   public int getViewTypeCount(){return 2;}
   public int getItemViewType(int i){return remote.isEmpty()?0:1;}
   public View getView(int i,View old,ViewGroup parent){
    if(remote.isEmpty()){
     if(!compact)return super.getView(i,old,parent);
     TextView row=old instanceof TextView?(TextView)old:label(c,"",14,WHITE);
     row.setMaxLines(3);row.setEllipsize(TextUtils.TruncateAt.END);row.setMinHeight(dp(c,41));row.setText(getItem(i));return row;
    }
    Search.Hit hit=remote.get(i);
    boolean current=hit.id.equals(active);
    LinearLayout panel=new LinearLayout(c);panel.setOrientation(LinearLayout.VERTICAL);
    panel.setPadding(0,dp(c,4),0,dp(c,4));panel.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
    LinearLayout line=new LinearLayout(c);line.setGravity(Gravity.CENTER_VERTICAL);panel.addView(line,-1,-2);
    LinearLayout desc=new LinearLayout(c);desc.setOrientation(LinearLayout.VERTICAL);
    TextView title=label(c,hit.title,compact?14:16,current?GOLD:WHITE);
    title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);desc.addView(title);
    TextView by=label(c,hit.artist+" · "+hit.style,12,GRAY);by.setSingleLine();by.setEllipsize(TextUtils.TruncateAt.END);desc.addView(by);
    desc.addView(label(c,hit.when,11,GRAY));line.addView(desc,new LinearLayout.LayoutParams(0,-2,1));
    String state=!current?"试听":!prepared?"取消":playing?"暂停":"继续";
    TextView listen=button(c,state,true,v->toggle(c,hit));
    TextView download=button(c,"下载",false,v->action.download(hit));
    for(TextView b:new TextView[]{listen,download}){
     b.setTextSize(13);b.setFocusable(false);b.setContentDescription(b.getText()+" "+hit.title);
     LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(c,compact?46:52),dp(c,44));lp.leftMargin=dp(c,4);line.addView(b,lp);
    }
    if(current&&prepared){
     LinearLayout progress=new LinearLayout(c);progress.setGravity(Gravity.CENTER_VERTICAL);
     SeekBar bar=new SeekBar(c);bar.setMax(Math.max(1,player.getDuration()));bar.setProgress(player.getCurrentPosition());
     TextView stamp=label(c,time(bar.getProgress())+" / "+time(bar.getMax()),11,GOLD);
     seek=bar;timer=stamp;dragging=false;
     bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onStartTrackingTouch(SeekBar b){if(b==seek)dragging=true;}
      public void onProgressChanged(SeekBar b,int val,boolean user){if(user)stamp.setText(time(val)+" / "+time(b.getMax()));}
      public void onStopTrackingTouch(SeekBar b){if(b==seek&&prepared){dragging=false;player.seekTo(b.getProgress());}}
     });
     progress.addView(bar,new LinearLayout.LayoutParams(0,dp(c,30),1));progress.addView(stamp);panel.addView(progress,-1,-2);
    }
    return panel;
   }
  };
  adapter=result;return result;
 }
}
