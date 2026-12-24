package studio.keys.nocturne;
import java.util.*;
import ai.onnxruntime.*;
import java.io.*;
import java.nio.*;
final class Phrase implements AutoCloseable {
 static final int DIM=20;
 static float[] input(List<int[]> rows,int i){
  int[] a=rows.get(i),f=Melody.features(rows,i);
  float[] z=new float[DIM];
  z[0]=(a[2]-60)/18f;
  for(int j=1;j<15;j++)z[j]=Math.max(-2,Math.min(2,f[j]/(j==1||j==13?32f:j==2||j==3||j==11||j==12?2f:12f)));
  for(int d=0;d<2;d++){
   int k=i+(d==0?-1:1);
   if(k>=0&&k<rows.size()){
    int[] b=rows.get(k);z[15+2*d]=Math.min(2,Math.abs(a[0]-b[0])/28f);
    z[16+2*d]=Math.max(-2,Math.min(2,(b[2]-a[2])/12f));
   }
  }
  z[19]=1;return z;
 }
 final OrtEnvironment env=OrtEnvironment.getEnvironment();
 final OrtSession session;
 Phrase(InputStream model)throws Exception{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(InputStream in=model){
   byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)bytes.write(b,0,n);
  }
  try(OrtSession.SessionOptions opts=new OrtSession.SessionOptions()){
   opts.setIntraOpNumThreads(1);session=env.createSession(bytes.toByteArray(),opts);
  }
 }
 static int probability(float v){return (int)Math.round(1000/(1+Math.exp(-v)));}
 void apply(List<int[]> rows)throws Exception{
  // Give the middle 80 events both left and right context; overlap at edges.
  int size=rows.size(),pos=0;
  while(pos<size){
   if(Thread.interrupted())throw new InterruptedException();
   int start=Math.max(0,Math.min(size-128,pos-24)),end=Math.min(size,start+128);
   int stop=end==size?end:end-24;
   float[] buf=new float[128*DIM];
   for(int i=start;i<end;i++)System.arraycopy(input(rows,i),0,buf,(i-start)*DIM,DIM);
   try(OnnxTensor x=OnnxTensor.createTensor(env,FloatBuffer.wrap(buf),new long[]{1,128,DIM});
       OrtSession.Result res=session.run(Collections.singletonMap("notes",x))){
    float[][] y=((float[][][])res.get(0).getValue())[0];
    for(int i=pos;i<stop;i++){
     int[] a=Arrays.copyOf(rows.get(i),6);
     a[4]=probability(y[i-start][0]);a[5]=probability(y[i-start][1]);rows.set(i,a);
    }
   }
   pos=stop;
  }
 }
 public void close()throws OrtException{session.close();}
}
