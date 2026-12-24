package studio.keys.nocturne;
import java.io.*;
import java.nio.*;
import java.util.*;
import ai.onnxruntime.*;

final class Stem implements AutoCloseable {
 // 22050 Hz mono: half of Spleeter's FFT length and hop yield the same bins.
 static final int N=2048,H=512,B=1024,F=512,L=F*B,STEP=480*H,LEFT=16*H;
 final float[] pcm=new float[F*H+N],mag=new float[L*2],rx=new float[N],ix=new float[N],win=new float[N],cos=new float[N],sin=new float[N],sum=new float[STEP];
 final OrtEnvironment env=OrtEnvironment.getEnvironment();
 final OrtSession voice,other;
 final Score lead,bed;
 float gate;
 // Energy per eight analysis frames, used to reject faint instrumental bleed.
 final double[] voicePower=new double[13000],bedPower=new double[13000];
 int used=LEFT+N/2,seen,emitted;
 Stem(File dir,Score s,Score backing)throws Exception{
  lead=s;bed=backing;
  for(int j=0;j<N;j++){double a=Math.PI*2*j/N;sin[j]=(float)Math.sin(a);cos[j]=(float)Math.cos(a);win[j]=.5f-.5f*cos[j];}
  try(OrtSession.SessionOptions op=new OrtSession.SessionOptions()){
   op.setIntraOpNumThreads(2);op.setCPUArenaAllocator(false);op.setMemoryPatternOptimization(false);
   voice=env.createSession(new File(dir,"vocals.fp16.onnx").getPath(),op);
   try{other=env.createSession(new File(dir,"accompaniment.fp16.onnx").getPath(),op);}catch(Exception e){voice.close();throw e;}
  }
 }
 void sample(float x)throws Exception{
  if(++seen>22050*1200)throw new IOException("音频超过 20 分钟");
  pcm[used++]=x;if(used==pcm.length)block();
 }
 void finish()throws Exception{
  while(emitted<seen){Arrays.fill(pcm,used,pcm.length,0);block();}
  if(bed!=null){
   bed.flush();lead.flush();lead.backing=bed.notes;
   if(!bed.notes.isEmpty())lead.notes.removeIf(n->!Arrangement.vocal(n,voicePower,bedPower));
  }
 }
 void fft(boolean inv){
  for(int i=1,j=0;i<N;i++){
   int bit=N>>1;while((j&bit)!=0){j^=bit;bit>>=1;}j^=bit;
   if(i<j){float tmp=rx[i];rx[i]=rx[j];rx[j]=tmp;tmp=ix[i];ix[i]=ix[j];ix[j]=tmp;}
  }
  for(int size=2;size<=N;size*=2){
   int half=size/2,inc=N/size;
   for(int j=0;j<N;j+=size)for(int a=j,k=0;a<j+half;a++,k+=inc){
    int b=a+half;float c=cos[k],s=inv?sin[k]:-sin[k],r=c*rx[b]-s*ix[b],im=c*ix[b]+s*rx[b];
    rx[b]=rx[a]-r;ix[b]=ix[a]-im;rx[a]+=r;ix[a]+=im;
   }
  }
 }
 void spectrum(int t){for(int i=0;i<N;i++)rx[i]=pcm[t*H+i]*win[i];Arrays.fill(ix,0);fft(false);}
 float[] run(OrtSession session,OnnxTensor input)throws Exception{
  if(Thread.interrupted())throw new InterruptedException();
  try(OrtSession.Result result=session.run(Collections.singletonMap(session.getInputNames().iterator().next(),input))){
   FloatBuffer buf=((OnnxTensor)result.get(0)).getFloatBuffer();float[] out=new float[L];buf.get(out);for(int i=0;i<L;i++)out[i]=.5f*(out[i]+buf.get());return out;
  }
 }
 void block()throws Exception{
  for(int t=0;t<F;t++){spectrum(t);for(int k=0;k<B;k++)mag[t*B+k]=2*(float)Math.sqrt(rx[k]*rx[k]+ix[k]*ix[k]);}
  System.arraycopy(mag,0,mag,L,L);float[] v,a;
  try(OnnxTensor input=OnnxTensor.createTensor(env,FloatBuffer.wrap(mag),new long[]{2,1,F,B})){v=run(voice,input);a=run(other,input);}
  Arrays.fill(sum,0);
  for(int t=14;t<499;t++){
   spectrum(t);rx[B]=ix[B]=0;
   for(int k=0;k<B;k++){
    int j=t*B+k;float vv=v[j]*v[j],aa=a[j]*a[j],mask=(vv+5e-11f)/(vv+aa+1e-10f);
    rx[k]*=mask;ix[k]*=mask;if(k>0){rx[N-k]=rx[k];ix[N-k]=-ix[k];}
   }
   fft(true);int offset=t*H-LEFT-N/2;
   for(int j=Math.max(0,-offset);j<Math.min(N,STEP-offset);j++)sum[j+offset]+=rx[j]*win[j]/(N*1.5f);
  }
  int out=Math.min(STEP,seen-emitted);
  for(int j=0;j<out;j++){
   float rest=pcm[LEFT+N/2+j]-sum[j];
   int bin=(emitted+j)/2048;
   voicePower[bin]+=sum[j]*sum[j];bedPower[bin]+=rest*rest;
  }
  for(int j=0;j<out;j++){
   int bin=(emitted+j)/2048;
   float original=pcm[LEFT+N/2+j];
   boolean singing=voicePower[bin]>0.00002&&voicePower[bin]>.012*bedPower[bin];
   gate+=.01f*((singing?1f:0f)-gate);
   lead.sample(gate*sum[j]);
   if(bed!=null)bed.sample(original-gate*sum[j]);
  }
  emitted+=out;used=pcm.length-STEP;System.arraycopy(pcm,STEP,pcm,0,used);
 }
 public void close()throws OrtException{try{voice.close();}finally{other.close();}}
}
