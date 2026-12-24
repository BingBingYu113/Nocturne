package studio.keys.nocturne;
import ai.onnxruntime.*;
import java.io.*;
import java.nio.*;
import java.util.*;

final class Score implements AutoCloseable {
 final OrtEnvironment env=OrtEnvironment.getEnvironment();
 final OrtSession session;
 final float[] audio=new float[43844];
 int used=3840,frames=0,samples=0;
 final int[] start=new int[88],quiet=new int[88];
 final float[] peaks=new float[88],previous=new float[88];
 final ArrayList<int[]> notes=new ArrayList<>();
 boolean light; List<int[]> backing; Melody lead;int rawCount; final float threshold;
 Score(byte[] model,float level)throws Exception{
  threshold=level;Arrays.fill(start,-1);
  try(OrtSession.SessionOptions opts=new OrtSession.SessionOptions()){
   opts.setIntraOpNumThreads(2);session=env.createSession(model,opts);
  }
 }
 static int fold(int n){return n<48?48+n%12:n>83?72+n%12:n;}
 void sample(float x)throws Exception{
  if(++samples>22050*1200)throw new IOException("单次最多处理 20 分钟，请截取片段");
  audio[used++]=x;if(used==audio.length)window();
 }
 void window()throws Exception{
  if(Thread.interrupted())throw new InterruptedException();
  float peak=0;for(float x:audio)peak=Math.max(peak,Math.abs(x));
  if(peak<0.0001f){
   for(int t=0;t<142&&frames*256<samples;t++)frame(new float[88],new float[88]);
  }else try(OnnxTensor input=OnnxTensor.createTensor(env,FloatBuffer.wrap(audio),new long[]{1,audio.length,1});
   OrtSession.Result result=session.run(Collections.singletonMap(session.getInputNames().iterator().next(),input),new HashSet<>(Arrays.asList("StatefulPartitionedCall:1","StatefulPartitionedCall:2")))){
   float[][] n=((float[][][])result.get("StatefulPartitionedCall:1").get().getValue())[0];
   float[][] o=((float[][][])result.get("StatefulPartitionedCall:2").get().getValue())[0];
   for(int t=15;t<157&&frames*256<samples;t++)frame(n[t],o[t]);
  }
  used=audio.length-142*256;System.arraycopy(audio,142*256,audio,0,used);
 }
 void frame(float[] n,float[] onset){
  float[] power=new float[88],attack=new float[88];
  for(int j=0;j<88;j++){
   int key=lead==null?fold(j+21)-48:j;power[key]=Math.max(power[key],n[j]);attack[key]=Math.max(attack[key],onset[j]);
  }
  for(int k=0;k<(lead==null?36:88);k++){
   boolean hit=attack[k]>=threshold&&previous[k]<threshold&&power[k]>.16;
   previous[k]=attack[k];
   if(start[k]>=0){
    quiet[k]=power[k]<threshold*.52f?quiet[k]+1:0;
    if(quiet[k]>=5||(hit&&frames-start[k]>=9))end(k,frames-quiet[k]);
   }
   if(start[k]<0&&(hit||power[k]>threshold+.11f)){start[k]=frames;peaks[k]=0;quiet[k]=0;}
   if(start[k]>=0)peaks[k]=Math.max(peaks[k],power[k]);
  }
  frames++;
 }
 void end(int k,int at){
  if(start[k]>=0&&at-start[k]>=(threshold<.4f?6:9))notes.add(new int[]{start[k],at,k+(lead==null?48:21),Math.min(120,38+(int)(peaks[k]*80))});
  start[k]=-1;
 }
 static void vl(DataOutputStream out,int n)throws IOException{
  if(n>127)vlMore(out,n>>7);out.writeByte(n&127);
 }
 static void vlMore(DataOutputStream out,int v)throws IOException{
  if(v>127)vlMore(out,v>>7);out.writeByte(128|(v&127));
 }
 void flush()throws Exception{
  while(frames*256<samples){Arrays.fill(audio,used,audio.length,0);window();}
  for(int k=0;k<(lead==null?36:88);k++)end(k,frames);
  notes.sort(Comparator.comparingInt(a->a[0]));
 }
 byte[] finish()throws Exception{
  flush();
  boolean adaptive=light&&backing!=null&&!backing.isEmpty();
  if(notes.isEmpty()&&!adaptive)throw new IOException("未识别到清晰音符，请换用更清晰的音频");
  if(notes.size()>95000||(adaptive&&backing.size()>95000))throw new IOException("音符过多，请缩短音频");
  List<int[]> ev=new ArrayList<>();
  notes.sort(Comparator.comparingInt(a->a[0]));
  rawCount=notes.size();
  if(lead!=null){
   boolean separated=backing!=null;if(light&&!separated){backing=new ArrayList<>();for(int[] n:notes)backing.add(n.clone());}
   if(adaptive){
    if(!notes.isEmpty()){
     try{lead.reduce(notes,threshold);}
     catch(IOException unclear){notes.clear();}
    }
    Arrangement.sections(notes,backing);
    if(notes.isEmpty())throw new IOException("没有清晰旋律或伴奏，请换用更清晰的音频");
   }else{
    lead.reduce(notes,threshold);
    if(light)Arrangement.light(notes,backing,separated);
   }
  }
  else if(threshold>=.4f){
   for(int i=notes.size()-1;i>=0;i--){
    int[] low=notes.get(i);if(low[1]-low[0]>14)continue;
    for(int j=i+1;j<notes.size()&&notes.get(j)[0]<=low[0]+2;j++){
     int[] hi=notes.get(j);
     if(hi[2]==low[2]+12&&hi[1]>low[1]+12&&hi[3]>low[3]+8){notes.remove(i);break;}
    }
   }
  }int anchor=-10;
  for(int[] n:notes){
   if(light||n[0]-anchor>3)anchor=n[0];
   ev.add(new int[]{anchor,144,n[2],n[3]});ev.add(new int[]{n[1],128,n[2],0});
  }
  ev.sort((a,b)->a[0]!=b[0]?a[0]-b[0]:a[1]-b[1]);
  ByteArrayOutputStream raw=new ByteArrayOutputStream();DataOutputStream track=new DataOutputStream(raw);
  track.write(new byte[]{0,-1,81,3,7,-95,32,0,-64,0});
  int last=0;
  for(int[] e:ev){
   int tick=(int)Math.round(e[0]*256.0*960/22050);
   vl(track,tick-last);last=tick;track.writeByte(e[1]);track.writeByte(e[2]);track.writeByte(e[3]);
  }
  track.write(new byte[]{0,-1,47,0});
  ByteArrayOutputStream data=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(data);
  out.writeInt(0x4d546864);out.writeInt(6);out.writeShort(0);out.writeShort(1);out.writeShort(480);out.writeInt(0x4d54726b);out.writeInt(raw.size());raw.writeTo(out);return data.toByteArray();
 }
 public void close()throws OrtException{session.close();}
}
