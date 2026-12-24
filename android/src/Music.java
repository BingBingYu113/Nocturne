package studio.keys.nocturne;
import java.io.*;
import java.util.*;
import java.nio.*;

final class Music {
 static final int LIMIT=4194304;
 static final int[] X={502,652,808,959,1115,1421,1571,1728,1878,2034,2185,2341};
 static int key(int n){return n<48? n%12:n>83?24+n%12:n-48;}
 static int y(int k){int x=k%12;return (x==1||x==3||x==6||x==8||x==10?new int[]{1017,793,559}:new int[]{1124,904,683})[k/12];}
 static class Beat {
  long ms; TreeSet<Integer> keys=new TreeSet<>();
  Beat(long t){ms=t;}
 }
 ArrayList<Beat> beats=new ArrayList<>();
 void add(long t,int n){
  Beat b=beats.isEmpty()?null:beats.get(beats.size()-1);
  if(b==null||t-b.ms>16){b=new Beat(t);beats.add(b);}
  b.keys.add(key(n));
 }
 static Music demo(int id){
  Music m=new Music();int[] tones={60,62,64,65,67,69,71};
  String score=id==0?"1234567":id==1?"1451":"1155665-4433221-5544332-5544332-1155665-4433221-";
  for(int i=0;i<score.length();i++){
   if(score.charAt(i)=='-')continue;
   int n=tones[score.charAt(i)-'1'];long t=i*(id==1?950:600);
   m.add(t,n);if(id==1){m.add(t,n+4);m.add(t,n+7);}
  }return m;
 }
 static byte[] read(InputStream stream)throws IOException{
  try(InputStream in=stream){
   ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
   while((n=in.read(buf))!=-1){check(out.size()+n<=LIMIT,"文件超过 4 MB");out.write(buf,0,n);}
   return out.toByteArray();
  }
 }
 static void check(boolean b,String msg){if(!b)throw new IllegalArgumentException(msg);}
 static int vl(ByteBuffer b){
  int v=0;for(int i=0;i<4;i++){int a=b.get()&255;v=v*128+(a&127);if(a<128)return v;}
  throw new IllegalArgumentException("MIDI 时间码错误");
 }
 static Music parse(byte[] data){
  try{return decode(ByteBuffer.wrap(data));}catch(BufferUnderflowException e){throw new IllegalArgumentException("MIDI 文件不完整");}
 }
 static Music decode(ByteBuffer b){
  check(b.getInt()==0x4d546864,"请选择标准 MIDI 文件");
  int len=b.getInt();check(len>=6&&len<=b.remaining(),"文件头错误");
  int fmt=b.getShort()&65535,tracks=b.getShort()&65535,ppq=b.getShort();
  check(fmt<=1&&ppq>0&&tracks>0&&tracks<=512,"仅支持 MIDI 0/1 型，PPQ 计时，最多 512 轨");
  b.position(8+len);
  List<long[]> events=new ArrayList<>();
  for(int i=0;i<tracks;i++){
   check(b.getInt()==0x4d54726b,"音轨标记错误");int size=b.getInt();
   check(size>=0&&size<=b.remaining(),"音轨长度错误");
   ByteBuffer t=b.slice();t.limit(size);b.position(b.position()+size);
   long tick=0;int last=0;
   while(t.hasRemaining()){
    tick+=vl(t);int s=t.get()&255;
    if(s<128){check(last>=128,"缺少 MIDI 状态");t.position(t.position()-1);s=last;}
    if(s>=240){
     check(s==255||s==240||s==247,"不支持的系统事件");
     int type=s==255?t.get()&255:-1;int l=vl(t);check(l<=t.remaining(),"事件长度错误");
     if(type==81&&l==3){int tempo=((t.get()&255)<<16)|((t.get()&255)<<8)|(t.get()&255);check(tempo>0,"速度错误");events.add(new long[]{tick,-tempo});}
     else t.position(t.position()+l);
     if(type==47)break;
    }else{
     last=s;int op=s>>4,n=t.get()&255,v=(op==12||op==13)?0:t.get()&255;
     check(n<128&&v<128,"音符数据错误");
     if(op==9&&v>0&&(s&15)!=9)events.add(new long[]{tick,n});
    }
    check(events.size()<=100000,"曲谱过大");
   }
  }
  events.sort((a,c)->Long.compare(a[0],c[0]));
  double us=0;long tick=0,tempo=500000;Music m=new Music();long origin=-1;
  for(long[] e:events){
   us+=(e[0]-tick)*(double)tempo/ppq;tick=e[0];
   if(e[1]<0)tempo=-e[1];else{
    long time=Math.round(us/1000);if(origin<0)origin=time;
    check(time-origin<=3600000,"曲目超过一小时");m.add(time-origin,(int)e[1]);
   }
  }
  check(!m.beats.isEmpty(),"未找到非打击乐音符");return m;
 }
 static class Clock {
  long start,position;boolean playing;int index;
  long at(long now){return playing?position+(now-start):position;} void play(long now){playing=true;start=now;}
  void pause(long now){if(playing)position=at(now);playing=false;}
  void seek(Music m,long ms){position=ms;int lo=0,hi=m.beats.size();while(lo<hi){int mid=(lo+hi)>>>1;if(m.beats.get(mid).ms<ms)lo=mid+1;else hi=mid;}index=lo;}
  void reset(){playing=false;position=0;index=0;}
 }
}
