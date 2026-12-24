package studio.keys.nocturne;
import java.util.*;
final class Arrangement {
 // Use only detected accompanying notes; leave gaps if there is no credible bass.
 static void light(ArrayList<int[]> melody,List<int[]> source){
  ArrayList<int[]> add=new ArrayList<>();
  int lo=0,last=-100,lastPitch=-1;
  for(int[] a:melody){
   if(a[0]-last<38)continue;
   while(lo<source.size()&&source.get(lo)[0]<a[0]-8)lo++;
   int[] pick=null;double best=0;
   for(int j=lo;j<source.size();j++){
    int[] b=source.get(j);if(b[0]>a[0]+7)break;
    int dur=b[1]-b[0],k=Score.fold(b[2]);
    if(k>a[2]-5||b[2]>61||dur<10||b[3]<54||k%12==a[2]%12)continue;
    if(k==lastPitch&&a[0]-last<65)continue;
    double v=b[3]+Math.min(30,dur)*.6-2.5*Math.abs(a[0]-b[0])-.6*Math.abs(k-53);
    if(v>best){best=v;pick=b;}
   }
   if(pick==null)continue;
   last=a[0];lastPitch=Score.fold(pick[2]);int end=last+Math.min(32,pick[1]-pick[0]);
   add.add(new int[]{last,end,lastPitch,Math.min(59,(int)(a[3]*.6))});
  }
  for(int[] b:add){
   int pos=Collections.binarySearch(melody,b,Comparator.comparingInt(a->a[0]));
   for(int i=pos+1;i<melody.size()&&melody.get(i)[0]<=b[1];i++)if(melody.get(i)[2]==b[2])b[1]=melody.get(i)[0]-1;
  }
  melody.addAll(add);melody.sort(Comparator.comparingInt(a->a[0]));
 }
}
