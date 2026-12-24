package studio.keys.nocturne;
import android.app.*;
import android.content.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.*;

public class Convert extends Activity {
 static final int DARK=0xff111a2b,PANEL=0xff213147,GOLD=0xffffce8e,WHITE=0xfff4f2ec,SOFT=0xffbbcadc;
 LinearLayout page;TextView file,status,run,save,pick;ProgressBar progress;RadioGroup levels,mode;
 TextView preview,add,retry;CheckBox share;EditText publicTitle,publicArtist;boolean sending,published;CheckBox isolate;File modelDir,temp;MediaPlayer player;String outputName;boolean added;
 void actions(boolean available){enable(preview,available);enable(add,available&&!added);enable(save,available);if(!available){share.setChecked(false);published=false;retry.setVisibility(View.GONE);}enable(share,available&&!sending&&!published);}
 TextView reference,change;int chosen=-1;boolean playingRef,ready;int[] cursor={0,0}; SeekBar scrub;
 final Handler ui=new Handler(Looper.getMainLooper());
 final Runnable pulse=new Runnable(){public void run(){if(player!=null&&ready){scrub.setProgress(player.getCurrentPosition());ui.postDelayed(this,300);}}};
 void chooseReference(){
  stopPreview();java.util.List<String> titles=Home.catalog(this);
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);
  EditText query=new EditText(this);query.setSingleLine();query.setHint("按歌名、歌手或编号查找");panel.addView(query);
  ListView list=new ListView(this);panel.addView(list,-1,dp(260));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("选择流行库原谱").setView(panel).setNegativeButton("取消",null).create();
  ArrayAdapter<String> rows=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new java.util.ArrayList<>(titles));list.setAdapter(rows);
  query.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(android.text.Editable s){}
   public void onTextChanged(CharSequence s,int a,int b,int c){
    String q=s.toString().trim().toLowerCase(java.util.Locale.ROOT);rows.setNotifyOnChange(false);rows.clear();
    for(String n:titles)if(n.toLowerCase(java.util.Locale.ROOT).contains(q))rows.add(n);rows.notifyDataSetChanged();list.setSelection(0);
   }
  });
  list.setOnItemClickListener((p,v,pos,id)->{String label=rows.getItem(pos);chosen=titles.indexOf(label);change.setText("更换对照曲 · "+label);cursor[1]=0;dialog.dismiss();preview(true);});
  dialog.show();
 }
 void stopPreview(){
  ui.removeCallbacks(pulse);if(player!=null&&ready)try{cursor[playingRef?1:0]=player.getCurrentPosition();}catch(Exception ignored){}
  ready=false;scrub.setVisibility(8);reference.setText("试听流行库原谱");
  if(player!=null){player.release();player=null;}
  if(temp!=null){temp.delete();temp=null;}
  if(preview!=null)preview.setText("试听转谱结果");
 }
 void preview(boolean ref){
  if(ref&&chosen<0){chooseReference();return;}
  if(player!=null){boolean same=playingRef==ref;stopPreview();if(same)return;}
  playingRef=ref;TextView control=ref?reference:preview;int ix=ref?1:0;
  try{
   temp=File.createTempFile("preview",".mid",getCacheDir());
   try(FileOutputStream out=new FileOutputStream(temp)){out.write(ref?Music.read(getAssets().open("listen"+chosen+".ref")):midi);}
   player=new MediaPlayer();
   player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
   try(FileInputStream in=new FileInputStream(temp)){player.setDataSource(in.getFD());}
   player.setOnPreparedListener(p->{if(p==player){ready=true;scrub.setVisibility(0);scrub.setMax(Math.max(1,p.getDuration()));if(cursor[ix]>0&&cursor[ix]<p.getDuration())p.seekTo(cursor[ix]);p.start();control.setText("暂停试听");ui.post(pulse);}});
   player.setOnCompletionListener(p->{if(p==player){stopPreview();cursor[ix]=0;}});
   player.setOnErrorListener((p,w,e)->{stopPreview();status.setText("系统无法试听 MIDI，仍可加入本地");return true;});
   player.prepareAsync();control.setText("取消试听");
  }catch(Exception e){stopPreview();status.setText("试听失败，仍可保存");}
 }
 Uri input;byte[] midi;String name;volatile Thread worker;volatile boolean closed;
 int dp(int i){return Math.round(getResources().getDisplayMetrics().density*i);}
 <T extends View>T row(T v,int h,int margin){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,h<0?h:dp(h));p.topMargin=dp(margin);page.addView(v,p);return v;
 }
 TextView label(String s,int size,int color,int gap){
  TextView v=new TextView(this);v.setText(s);v.setTextColor(color);v.setTextSize(size);return row(v,-2,gap);
 }
 TextView button(String s,boolean gold,View.OnClickListener listener){
  TextView v=label(s,16,gold?DARK:WHITE,14);v.setGravity(Gravity.CENTER);v.setPadding(0,dp(14),0,dp(14));
  GradientDrawable bg=new GradientDrawable();bg.setColor(gold?GOLD:PANEL);bg.setCornerRadius(dp(14));v.setBackground(bg);v.setOnClickListener(listener);return v;
 }
 void enable(View v,boolean on){v.setEnabled(on);v.setAlpha(on?1:.43f);}
 public void onCreate(Bundle b){
  super.onCreate(b);ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(DARK);page=new LinearLayout(this);page.setOrientation(1);scroll.addView(page);setContentView(scroll);
  int p=dp(22);scroll.setOnApplyWindowInsetsListener((v,w)->{page.setPadding(p,p+w.getSystemWindowInsetTop(),p,p+w.getSystemWindowInsetBottom());return w;});
  label("‹   返回夜奏琴谱",16,GOLD,4).setOnClickListener(v->onBackPressed());label("音频转琴谱",31,WHITE,6);
  label("在本机识别音频，试听满意后再加入本地曲库。支持三排琴键和黑键，超出 C3–B5 的音按八度折回。",15,SOFT,10);
  pick=button("选择 MP3 或其他音频",false,v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"),1));
  file=label("MP3、WAV、M4A、AAC、FLAC 等，取决于系统解码支持。最长 20 分钟。",14,SOFT,10);
  modelDir=new File(getFilesDir(),"spleeter-v1");
  isolate=row(new CheckBox(this),-2,10);isolate.setTextColor(WHITE);isolate.setText("人声分离 · 抒情模式分别识别人声和伴奏");isolate.setChecked(getPreferences(0).getBoolean("separate",true));
  isolate.setOnCheckedChangeListener((v,on)->getPreferences(0).edit().putBoolean("separate",on).apply());
  label("已内置离线模型，首次使用会自动准备，约需 40 MB 额外空间。纯音乐请关闭，和弦模式直接分析原音频。",13,SOFT,6);
  label("演奏方式",18,WHITE,16);mode=row(new RadioGroup(this),-2,4);mode.setOrientation(0);
  for(int k=0;k<3;k++){RadioButton r=new RadioButton(this);r.setId(100+k);r.setText(new String[]{"主旋律","抒情","和弦"}[k]);r.setTextColor(WHITE);mode.addView(r,new LinearLayout.LayoutParams(0,-2,1));}mode.check(101);mode.setOnCheckedChangeListener((g,id)->isolate.setEnabled(id!=102));
  label("抒情保留旋律和少量原曲低音，最多两键同弹。主旋律只弹单音，和弦保留多音。",14,SOFT,6);
  label("识别灵敏度",18,WHITE,22);levels=row(new RadioGroup(this),-2,6);levels.setOrientation(0);
  int j=0;for(String s:new String[]{"精简","均衡","灵敏"}){RadioButton r=new RadioButton(this);r.setId(++j);r.setText(s);r.setTextColor(WHITE);levels.addView(r,new LinearLayout.LayoutParams(0,-2,1));}levels.check(2);
  run=button("开始转换",true,v->{if(worker!=null){worker.interrupt();status.setText("正在取消…");}else convert();});
  progress=row(new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal),10,16);progress.setMax(100);
  status=label("等待选择文件",14,GOLD,8);
  preview=button("试听转谱结果",false,v->preview(false));
  reference=button("试听流行库原谱",false,v->preview(true));
  change=button("选择对照曲",false,v->chooseReference());
  scrub=row(new SeekBar(this),38,4);scrub.setVisibility(8);
  scrub.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar b){ui.removeCallbacks(pulse);}
   public void onProgressChanged(SeekBar b,int n,boolean user){}
   public void onStopTrackingTouch(SeekBar b){if(ready&&player!=null){player.seekTo(b.getProgress());ui.postDelayed(pulse,300);}}
  });
  label("两段试听分别记住进度，可拖到相同段落交替比较。原谱保留原音域，游戏内按 36 键演奏。",13,SOFT,8);
  share=row(new CheckBox(this),-2,16);share.setTextColor(WHITE);share.setSaveEnabled(false);
  share.setText("保存时分享至社区曲库（我有权公开此谱）");
  TextView note=label("勾选后，加入本地或另存成功就会直接公开下方信息和 MIDI，其他人可搜索下载。原音频不会上传。",13,SOFT,4);
  publicTitle=row(new EditText(this),-2,6);publicArtist=row(new EditText(this),-2,4);
  publicTitle.setHint("公开曲名");publicArtist.setHint("歌手或作者（选填）");
  for(EditText e:new EditText[]{publicTitle,publicArtist}){
   e.setSingleLine();e.setTextColor(WHITE);e.setHintTextColor(SOFT);e.setSaveEnabled(false);
   e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)});
   e.setVisibility(View.GONE);
  }
  note.setVisibility(View.GONE);
  share.setOnCheckedChangeListener((box,on)->{
   if(!on)retry.setVisibility(View.GONE);
   int visible=on?View.VISIBLE:View.GONE;note.setVisibility(visible);publicTitle.setVisibility(visible);publicArtist.setVisibility(visible);
   if(on&&publicTitle.length()==0)publicTitle.setText(name.replace("<","").replace(">","").trim());
  });
  retry=button("重试分享",false,v->{if(share.isChecked())publish();});retry.setVisibility(View.GONE);
  add=button("加入本地曲库",true,v->{
   try{String f=Search.store(getFilesDir(),outputName,midi);added=true;enable(add,false);status.setText("已加入本地 · "+f);
    if(share.isChecked())publish();
    if(Player.instance!=null)Player.instance.select(Home.END,f);
   }catch(Exception e){status.setText("未保存 · "+e.getMessage());}
  });
  save=button("另存 MIDI 文件",false,v->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/midi").putExtra(Intent.EXTRA_TITLE,outputName+".mid"),2));

  enable(run,false);actions(false);
  label("加入曲库后，在游戏悬浮窗的「本地」页选择歌曲即可播放。",14,SOFT,16);
  label("建议选用清晰的钢琴独奏。人声、鼓点或复杂混音可能产生错音。转换时请保持此页面打开。",13,SOFT,14);
  label("离线模型   Basic Pitch   /   Spleeter   /   ONNX Runtime",12,SOFT,18);
 }
 protected void onActivityResult(int req,int result,Intent intent){
  super.onActivityResult(req,result,intent);if(result!=RESULT_OK||intent==null||intent.getData()==null)return;
  Uri uri=intent.getData();

  if(req==2){
   try(OutputStream out=getContentResolver().openOutputStream(uri)){out.write(midi);}
   catch(Exception e){status.setText("保存失败，请换一个文件夹");return;}
   status.setText("已另存 MIDI 文件");if(share.isChecked())publish();return;
  }
  stopPreview();cursor[0]=cursor[1]=0;chosen=-1;change.setText("选择对照曲");actions(false);input=uri;name="新琴谱";
  try(android.database.Cursor cur=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
   if(cur!=null&&cur.moveToFirst())name=cur.getString(0).replaceFirst("[.][^.]+$","");
  }catch(Exception ignored){}
  file.setText(name);midi=null;enable(save,false);enable(run,true);progress.setProgress(0);status.setText("已就绪");
 }
 @Override public void onBackPressed(){
  if(worker==null){
   if(midi!=null&&!added){new AlertDialog.Builder(this).setTitle("还未加入本地曲库，确定返回？").setNegativeButton("继续试听",null).setPositiveButton("返回",(d,w)->finish()).show();return;}
   finish();return;}
  new AlertDialog.Builder(this).setTitle("取消转谱并返回？").setMessage("未完成的曲谱不会保存。").setNegativeButton("继续转换",null).setPositiveButton("取消并返回",(d,w)->{if(worker!=null)worker.interrupt();finish();}).show();
 }
 void convert(){
  stopPreview();cursor[0]=0;actions(false);added=false;
  final int style=mode.getCheckedRadioButtonId()-100;
  final boolean single=style!=2,separate=single&&isolate.isChecked();
  isolate.setEnabled(false);
  publicTitle.setText("");publicArtist.setText("");
  outputName=(new String[]{"主旋律","抒情","和弦"})[style]+" - "+name;
  for(int i=0;i<3;i++)enable(mode.getChildAt(i),false);
  final float threshold=new float[]{.60f,.43f,.3f}[levels.getCheckedRadioButtonId()-1];
  enable(save,false);enable(pick,false);for(int i=0;i<3;i++)enable(levels.getChildAt(i),false);
  run.setText("取消转换");progress.setProgress(0);status.setText("正在加载离线模型…");page.setKeepScreenOn(true);midi=null;
  worker=new Thread(()->{
   try(InputStream in=getAssets().open("model.onnx")){
    ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)bytes.write(buf,0,n);
    try(Score s=new Score(bytes.toByteArray(),threshold)){
     if(single)s.lead=new Melody(getAssets().open("lead.dat"));
     s.light=style==1;
     if(separate){
      if(!Models.installed(modelDir)){
       runOnUiThread(()->status.setText("首次使用，正在准备内置人声模型…"));
       Models.install(getAssets().open("stems.zip"),modelDir);
       runOnUiThread(()->status.setText("正在分离人声并识别音符…"));
      }
      try(Score bed=s.light?new Score(bytes.toByteArray(),threshold):null;Stem sep=new Stem(modelDir,s,bed)){
       if(bed!=null)bed.lead=s.lead;
       decode(s,sep);sep.finish();s.flush();if(s.notes.isEmpty())throw new IOException("没有检测到清晰人声，关闭人声分离后重试");
      }
     }else decode(s,null);
     byte[] result=s.finish();if(Thread.interrupted())throw new InterruptedException();
     finishJob(result,outputName+" · "+s.notes.size()+" 个音符，可试听后保存");
    }
   }catch(InterruptedException e){finishJob(null,"已取消");}
   catch(OutOfMemoryError oom){finishJob(null,"内存不足，请关闭人声分离后重试");}
   catch(Exception|LinkageError e){finishJob(null,"转换失败 · "+(e.getMessage()==null?"请换用 MP3 或 WAV 音频":e.getMessage()));}
  });worker.start();
 }
 void finishJob(byte[] result,String msg){
  runOnUiThread(()->{if(closed)return;worker=null;isolate.setEnabled(mode.getCheckedRadioButtonId()!=102);for(int i=0;i<3;i++)enable(mode.getChildAt(i),true);page.setKeepScreenOn(false);enable(pick,true);run.setText("重新转换");for(int i=0;i<3;i++)enable(levels.getChildAt(i),true);
   midi=result;actions(midi!=null);progress.setProgress(midi==null?0:100);status.setText(msg);});
 }
 void decode(Score score,Stem stem)throws Exception{
  MediaExtractor ext=new MediaExtractor();MediaCodec codec=null;
  try{
   ext.setDataSource(this,input,null);MediaFormat fmt=null;
   for(int i=0;i<ext.getTrackCount();i++){MediaFormat f=ext.getTrackFormat(i);if(f.getString(MediaFormat.KEY_MIME).startsWith("video/"))throw new IOException("请仅选择音频文件");if(fmt==null&&f.getString(MediaFormat.KEY_MIME).startsWith("audio/")){fmt=f;ext.selectTrack(i);}}
   if(fmt==null)throw new IOException("没有找到音轨");
   if(fmt.getInteger("sample-rate")<4000||fmt.getInteger("channel-count")<1)throw new IOException("音频格式无效");long length=fmt.containsKey(MediaFormat.KEY_DURATION)?fmt.getLong(MediaFormat.KEY_DURATION):0;
   if(length>1200000000L)throw new IOException("请截取 20 分钟以内的片段");
   codec=MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));codec.configure(fmt,null,null,0);codec.start();
   MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();boolean sent=false;int rate=fmt.getInteger("sample-rate"),ch=fmt.getInteger("channel-count"),enc=2;
   double phase=0;float prev=0;long last=0,active=SystemClock.elapsedRealtime();
   while(true){
    if(Thread.interrupted())throw new InterruptedException();
    if(!sent){int id=codec.dequeueInputBuffer(10000);if(id>=0){
     int n=ext.readSampleData(codec.getInputBuffer(id),0);sent=n<0;
     codec.queueInputBuffer(id,0,sent?0:n,sent?0:ext.getSampleTime(),sent?MediaCodec.BUFFER_FLAG_END_OF_STREAM:0);if(!sent)ext.advance();
    }}
    int id=codec.dequeueOutputBuffer(info,10000);
    if(id==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
     MediaFormat f=codec.getOutputFormat();rate=f.getInteger("sample-rate");ch=f.getInteger("channel-count");enc=f.containsKey("pcm-encoding")?f.getInteger("pcm-encoding"):2;
     if((enc!=2&&enc!=4)||rate<4000||ch<1||ch>32)throw new IOException("不支持此音频编码");continue;
    }
    if(id<0){if(SystemClock.elapsedRealtime()-active>30000)throw new IOException("解码超时");continue;}
    if(info.size>0){
     ByteBuffer b=codec.getOutputBuffer(id).order(ByteOrder.nativeOrder());b.position(info.offset);b.limit(info.offset+info.size);
     while(b.remaining()>=ch*(enc==4?4:2)){
      float x=0;for(int j=0;j<ch;j++)x+=enc==4?b.getFloat():b.getShort()/32768f;x/=ch;
      while(phase<1){float val=(float)(prev+(x-prev)*phase);if(stem==null)score.sample(val);else stem.sample(val);phase+=rate/22050.0;}phase-=1;prev=x;
     }
    }
    codec.releaseOutputBuffer(id,false);active=SystemClock.elapsedRealtime();
    if(active-last>=300){last=active;int sec=score.samples/22050;int pct=length>0?(int)Math.min(99,score.samples*100000000L/22050/length):0;
     runOnUiThread(()->{progress.setProgress(pct);status.setText("已处理 "+sec+" 秒"+(length>0?"   ·   "+pct+"%":""));});}
    if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;
   }
  }finally{if(codec!=null)codec.release();ext.release();}
 }
 protected void onStop(){stopPreview();super.onStop();}
 protected void onDestroy(){closed=true;stopPreview();if(worker!=null)worker.interrupt();super.onDestroy();}

 void publish(){
  if(midi==null||sending||published)return;
  final byte[] score=midi;
  final String style=outputName.split(" - ",2)[0],title=publicTitle.getText().toString().trim();
  String author=publicArtist.getText().toString().trim();
  final String artist=author.isEmpty()?"佚名":author;
  share.setChecked(false);retry.setVisibility(View.GONE);
  if(title.isEmpty()||title.contains("<")||title.contains(">")||artist.contains("<")||artist.contains(">")){
   status.setText("已保存，未分享。请填写曲名，避免使用尖括号。");share.setChecked(true);retry.setVisibility(View.VISIBLE);return;
  }
  sending=true;enable(share,false);status.setText("已保存，正在分享至社区…");
  new Thread(()->{
   String message;boolean ok=false;
   try{
    boolean duplicate=Search.submit(title,artist,style,score);
    message=duplicate?"已保存，社区已有相同曲谱":"已保存并公开分享至社区";ok=true;
   }catch(Search.Reject e){message="已保存，分享失败 · "+e.getMessage();}
   catch(Exception e){message="已保存，未能确认分享结果，可重试";}
   final boolean success=ok;final String result=message;
   runOnUiThread(()->{
    sending=false;if(closed)return;
    if(midi==score){
     published=success;status.setText(result);
     if(!success){retry.setVisibility(View.VISIBLE);share.setChecked(true);}
    }else Toast.makeText(this,title+" · "+result,Toast.LENGTH_LONG).show();
    enable(share,midi!=null&&!published);
   });
  }).start();
 }
}
