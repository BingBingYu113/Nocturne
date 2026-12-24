package studio.keys.nocturne;
import java.util.*;
final class Arrangement {
 // Input times are 256-sample frames at 22050 Hz. Keep independent bass attacks.
 static void light(ArrayList<int[]> melody,List<int[]> source,boolean separated){
  if(melody.isEmpty())return;
  ArrayList<int[]> add=new ArrayList<>();
  int i=0,last=-200,lastPitch=-1,lastIndex=-4;
  for(int j=0;j<source.size();){
   int t=source.get(j)[0],end=j+1;
   while(end<source.size()&&source.get(end)[0]<=t+3)end++;
   int[] pick=null;double best=Double.NEGATIVE_INFINITY;
   for(;j<end;j++){
    int[] b=source.get(j);
    while(i+1<melody.size()&&melody.get(i+1)[0]<=b[0])i++;
    int[] a=melody.get(i),next=i+1<melody.size()?melody.get(i+1):null;
    if(next!=null&&next[0]-b[0]<b[0]-a[0]&&a[1]<=b[0])a=next;
    if(b[0]<melody.get(0)[0]||b[0]-a[1]>65||a[0]-b[0]>65)continue;
    int nearest=melody.get(i)[0];
    if(next!=null&&next[0]-b[0]<b[0]-nearest)nearest=next[0];
    int dt=Math.abs(b[0]-nearest),at=dt<=4?nearest:b[0];
    if(dt>4&&dt<18)continue;
    int k=Score.fold(b[2]),dur=b[1]-b[0];
    if(b.length>=6&&b[5]<370)continue;
    if(b[2]>(separated?56:55)||dur<15||b[3]<63)continue;
    if(k>a[2]-9||at-last<112||i-lastIndex<4||(k==lastPitch&&at-last<155))continue;
    int stop=b[0]+Math.min(40,dur);
    for(int r=i+1;r<melody.size()&&melody.get(r)[0]<=stop;r++){
     int[] n=melody.get(r);
     if(n[2]-k<7)stop=n[0]-1;
    }
    if(stop-at<9)continue;
    double v=(b.length>=6?b[5]*.07:0)+b[3]+Math.min(30,dur)*.6-.7*Math.abs(k-52)-.65*Math.max(0,b[2]-45);
    if(v>best){
     best=v;pick=new int[]{at,stop,k,Math.min(58,Math.min(b[3],a[3]*3/5))};
    }
   }
   if(pick!=null){
    if(!add.isEmpty())add.get(add.size()-1)[1]=Math.min(add.get(add.size()-1)[1],pick[0]-1);
    add.add(pick);last=pick[0];lastPitch=pick[2];lastIndex=i;
   }
  }
  melody.addAll(add);melody.sort(Comparator.comparingInt(a->a[0]));
 }
 // Require some vocal energy near the detected note, relative to the residual.
 static boolean vocal(int[] n,double[] voice,double[] rest){
  for(int b=n[0]/8;b<voice.length&&b*8<n[1];b++)
   if(voice[b]>0.00002&&voice[b]>.012*rest[b])return true;
  return false;
 }

 // Keep breaths shorter than about 1.9 s inside the same sung phrase.
 static void sections(ArrayList<int[]> melody,List<int[]> source){
  ArrayList<int[]> out=new ArrayList<>();
  int pos=0;
  for(int i=0;i<melody.size();){
   int j=i+1,tail=melody.get(i)[1];
   while(j<melody.size()&&melody.get(j)[0]-tail<164){
    tail=Math.max(tail,melody.get(j)[1]);j++;
   }
   int start=melody.get(i)[0],first=pos;
   while(pos<source.size()&&source.get(pos)[0]<start)pos++;
   instrumental(out,source,first,pos,start-1);
   first=pos;
   while(pos<source.size()&&source.get(pos)[0]<tail)pos++;
   ArrayList<int[]> phrase=new ArrayList<>(melody.subList(i,j));
   light(phrase,source.subList(first,pos),true);
   for(int[] n:phrase){
    if(n[1]>tail)n[1]=tail;
    if(n[1]>n[0])out.add(n);
   }
   i=j;
  }
  instrumental(out,source,pos,source.size(),Integer.MAX_VALUE);
  melody.clear();melody.addAll(out);
 }

 // Follow one continuous line. Allow lower notes only on strong, spaced attacks.
 static void instrumental(ArrayList<int[]> out,List<int[]> src,int from,int to,int limit){
  int last=-200,chord=-200,prev=out.size(),pitch=-1;
  for(int i=from;i<to;){
   int t=src.get(i)[0],j=i+1;
   while(j<to&&src.get(j)[0]<=t+4)j++;
   if(t-last<19||limit-t<13||(prev>0&&t-out.get(prev-1)[0]<12)){i=j;continue;}
   int first=i,top=-1,score=Integer.MIN_VALUE;
   for(;i<j;i++){
    int[] b=src.get(i);int dur=b[1]-b[0],key=Score.fold(b[2]);
    if(dur<10||b[3]<57)continue;
    int leap=pitch<0||t-last>75?0:Math.max(0,Math.abs(key-pitch)-4);
    int s=(b.length>=6?b[4]/22:0)+b[3]+Math.min(30,dur)+Math.min(22,key-48)-leap*3;
    if(b[2]<48||b[2]>83)s-=15;
    if(s>score){score=s;top=i;}
   }
   if(top<0)continue;
   int[] main=src.get(top);int key=Score.fold(main[2]);
   if(key==pitch&&t-last<26)continue;
   for(int p=prev;p<out.size();p++){
    int[] n=out.get(p);n[1]=Math.min(n[1],t-1);
   }
   prev=out.size();last=t;pitch=key;
   out.add(new int[]{t,Math.min(limit,main[1]),key,Math.min(100,main[3])});
   if(t-chord<100||main[1]-main[0]<17||main[3]<67)continue;
   int[] support=null;
   for(int r=first;r<j;r++){
    int[] b=src.get(r);int d=key-Score.fold(b[2]);
    if(d<5||d%12<3||d%12>9||d%12==6||b[1]-b[0]<15||b[3]<62||b[2]>=main[2])continue;
    if(b.length>=6&&b[5]<340)continue;
    if(support==null||b[3]+(b.length>=6?b[5]/12:0)>support[3]+(support.length>=6?support[5]/12:0))support=b;
   }
   if(support!=null){
    out.add(new int[]{t,Math.min(limit,support[1]),Score.fold(support[2]),Math.min(56,support[3])});
    chord=t;
   }
  }
 }
}
