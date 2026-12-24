package studio.keys.nocturne;
import java.util.*;
final class Arrangement {
 // Input times are 256-sample frames at 22050 Hz. Keep independent bass attacks.
 static void light(ArrayList<int[]> melody,List<int[]> source,boolean separated){
  if(melody.isEmpty())return;
  ArrayList<int[]> add=new ArrayList<>();
  int i=0,last=-100,lastPitch=-1;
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
    int dt=Math.abs(b[0]-nearest),at=dt<=3?nearest:b[0];
    if(dt>3&&dt<10)continue;
    int k=Score.fold(b[2]),dur=b[1]-b[0];
    if(b[2]>(separated?59:55)||dur<10||b[3]<(separated?54:65))continue;
    if(k>a[2]-7||at-last<(dt<=3?42:32)||(k==lastPitch&&at-last<48))continue;
    int stop=b[0]+Math.min(40,dur);
    for(int r=i+1;r<melody.size()&&melody.get(r)[0]<=stop;r++){
     int[] n=melody.get(r);
     if(n[2]-k<7)stop=n[0]-1;
    }
    if(stop-at<9)continue;
    double v=b[3]+Math.min(30,dur)*.6-.7*Math.abs(k-52)-.65*Math.max(0,b[2]-45);
    if(v>best){
     best=v;pick=new int[]{at,stop,k,Math.min(58,Math.min(b[3],a[3]*3/5))};
    }
   }
   if(pick!=null){
    if(!add.isEmpty())add.get(add.size()-1)[1]=Math.min(add.get(add.size()-1)[1],pick[0]-1);
    add.add(pick);last=pick[0];lastPitch=pick[2];
   }
  }
  melody.addAll(add);melody.sort(Comparator.comparingInt(a->a[0]));
 }
}
