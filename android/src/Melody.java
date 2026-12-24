package studio.keys.nocturne;
import java.io.*;
import java.util.*;
final class Melody {
 static int[] features(List<int[]> rows,int i){
  int[] a=rows.get(i);int pitch=a[2],dur=a[1]-a[0];
  int hi=0,lo=0,upper=0,lower=0,near=0,prev=24,next=24,high=pitch,low=pitch,above=0,below=0,maxdur=0,sum=0;
  for(int j=Math.max(0,i-70);j<Math.min(rows.size(),i+71);j++){
   int[] b=rows.get(j);int dt=b[0]-a[0],d=b[2]-pitch;
   if(Math.abs(dt)>150||j==i)continue;
   sum+=d;near++;high=Math.max(high,b[2]);low=Math.min(low,b[2]);
   if(d>0)upper++;else if(d<0)lower++;
   if(Math.abs(dt)<=5){if(d>0)hi++;else if(d<0)lo++;maxdur=Math.max(maxdur,b[1]-b[0]);}
   else{
    if(dt<0)prev=Math.min(prev,Math.abs(d)+Math.abs(dt)/20);
    else next=Math.min(next,Math.abs(d)+dt/20);
    if(dt<0&&b[1]>a[0]+4){if(d>0)above++;else below++;}
   }
  }
  return new int[]{pitch,dur,hi,lo,upper,lower,near,prev,next,high-pitch,pitch-low,above,below,dur-maxdur,near==0?0:sum/near,a[3]};
 }
 final int[][] feature,left,right;
 final float[][] split,prob;
 Melody(InputStream source)throws IOException{
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(source))){
   int count=in.readInt();feature=new int[count][];left=new int[count][];right=new int[count][];split=new float[count][];prob=new float[count][];
   for(int i=0;i<count;i++){
    int n=in.readInt();feature[i]=new int[n];left[i]=new int[n];right[i]=new int[n];split[i]=new float[n];prob[i]=new float[n];
    for(int j=0;j<n;j++){
     feature[i][j]=in.readInt();left[i][j]=in.readInt();right[i][j]=in.readInt();split[i][j]=in.readFloat();prob[i][j]=in.readFloat();
    }
   }
  }
 }
 double predict(int[] f){
  double p=0;
  for(int t=0;t<feature.length;t++){
   int j=0;while(feature[t][j]>=0)j=f[feature[t][j]]<=split[t][j]?left[t][j]:right[t][j];
   p+=prob[t][j];
  }
  return p/feature.length;
 }
 void reduce(ArrayList<int[]> rows,float threshold)throws IOException{
  boolean contextual=!rows.isEmpty()&&rows.get(0).length>=6;
  int size=rows.size(),gap=threshold>.5?14:threshold<.4?7:10;
  int[] parent=new int[size];double[] best=new double[size];
  int old=-1,winner=-1;double max=-Double.MAX_VALUE;
  for(int i=0;i<size;i++){
   int[] a=rows.get(i);int[] f=features(rows,i);
   double p=predict(f);
   if(a.length>=6)p=.78*a[4]/1000.+.22*p;
   double weight=2.8*(p-(threshold>.5?.57:threshold<.4?.31:(a.length>=6?.61:.68)))+.005*(a[3]-81);
   weight+=Math.min(.18,(f[1]-10)*.014);
   if(f[2]==0&&f[3]>0)weight+=.28;
   if(f[2]==0&&f[3]==0&&f[11]==0&&f[12]==0&&a[3]>=74)weight=Math.max(weight,-.18);
   if(f[2]>0)weight-=.07;
   if(f[11]>0)weight-=.28;
   if(a[2]<49&&f[9]>12)weight-=.48;
   while(old+1<i&&a[0]-rows.get(old+1)[0]>95){
    old++;if(best[old]>max){max=best[old];winner=old;}
   }
   double prev=Math.max(0,max);int from=max>0?winner:-1;
   for(int j=i-1;j>old&&j>=i-200;j--){
    int[] b=rows.get(j);int dt=a[0]-b[0];if(dt<gap)continue;
    int leap=Math.abs(a[2]-b[2]);
    double edge=(.19-.073*Math.max(0,leap-3))*Math.min(1,(96-dt)/45.0);
    if(b[1]>a[0]+7)edge-=.32;
    if(dt<16)edge-=.12;
    if(best[j]+edge>prev){prev=best[j]+edge;from=j;}
   }
   best[i]=weight+prev;parent[i]=from;
  }
  for(int i=old+1;i<size;i++)if(best[i]>max){winner=i;max=best[i];}
  if(winner<0||max<=0){
   // An isolated vocal line can be quieter than the mixed-track classifier expects.
   ArrayList<int[]> solo=new ArrayList<>();
   for(int[] a:rows){
    if(a[1]-a[0]<13||a[3]<48)continue;
    if(!solo.isEmpty()){
     int[] prev=solo.get(solo.size()-1);
     if(a[0]-prev[0]<18)continue;
     prev[1]=Math.min(prev[1],a[0]-1);
    }
    solo.add(new int[]{a[0],a[1],Score.fold(a[2]),a[3]});
   }
   if(solo.size()<3)throw new IOException("主旋律不清晰");
   rows.clear();rows.addAll(solo);return;
  }
  ArrayList<int[]> seq=new ArrayList<>();
  for(int i=winner;i>=0;i=parent[i])seq.add(rows.get(i));
  Collections.reverse(seq);
  // Merge rapid re-triggers and reject short weak pitch flickers in a held note.
  ArrayList<int[]> clean=new ArrayList<>();
  for(int i=0;i<seq.size();i++){
   int[] a=seq.get(i);
   if(!clean.isEmpty()){
    int[] p=clean.get(clean.size()-1);
    if(a[2]==p[2]&&a[0]-p[0]<17&&a[0]-p[1]<=4){
     p[1]=Math.max(p[1],a[1]);continue;
    }
    if(i+1<seq.size()){
     int[] n=seq.get(i+1);
     if(p[2]==n[2]&&Math.abs(a[2]-p[2])<=2&&n[0]-a[0]<=14
        &&a[3]<Math.min(p[3],n[3])&&a[0]-p[1]<=4)continue;
    }
   }
   clean.add(a.clone());
  }
  seq=clean;
  // Choose the octave per note. Preserve in-range pitches and penalize broken intervals.
  if(contextual){
   int count=seq.size();int[][] via=new int[count][3];double[] prev=new double[3];
   for(int i=0;i<count;i++){
    int[] a=seq.get(i);double[] cost=new double[3];
    for(int k=0;k<3;k++){
     int pitch=48+a[2]%12+12*k;
     double lowest=i==0?0:Double.POSITIVE_INFINITY;
     if(i>0){
      int[] b=seq.get(i-1);
      for(int j=0;j<3;j++){
       int jump=pitch-(48+b[2]%12+12*j);
       double edge=Math.min(14,Math.abs(jump-(a[2]-b[2])))+.6*Math.max(0,Math.abs(jump)-7);
       double value=prev[j]+(a[0]-b[1]>65?0:edge);
       if(value<lowest){lowest=value;via[i][k]=j;}
      }
     }
     cost[k]=lowest+.95*Math.abs(pitch-a[2]);
    }
    prev=cost;
   }
   int k=0;for(int j=1;j<3;j++)if(prev[j]<prev[k])k=j;
   for(int i=count-1;i>=0;i--){int[] a=seq.get(i);a[2]=48+a[2]%12+12*k;k=via[i][k];}
  }
  int shift=0,min=Integer.MAX_VALUE;
  for(int s:new int[]{0,-12,12,-24,24,-36,36}){
   int loss=0;
   for(int[] n:seq){int pitch=n[2]+s;loss+=Math.max(0,Math.max(48-pitch,pitch-83));}
   if(loss<min){min=loss;shift=s;}
  }
  rows.clear();
  for(int i=0;i<seq.size();i++){
   int[] a=seq.get(i);int k=a[2]+shift;
   while(k<48)k+=12;while(k>83)k-=12;
   int end=i+1==seq.size()?a[1]:Math.min(a[1],seq.get(i+1)[0]-1);
   rows.add(new int[]{a[0],end,k,a[3]});
  }
 }
}
