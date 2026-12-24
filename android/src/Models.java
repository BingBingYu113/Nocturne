package studio.keys.nocturne;
import java.io.*;
import java.security.MessageDigest;
import java.util.zip.*;
final class Models{
 static final String[] names={"vocals.fp16.onnx","accompaniment.fp16.onnx"};
 static final String[] hashes={"24cef84aedcd1fe87c0b743ef3370ad34dc1fabf6c9014d6128a75a538c7b668","d14cea55793cc531a5875f5f4da08207d1c5ab9292e8e0099a104eecb014fcc0"};
 static boolean installed(File dir){return new File(dir,names[0]).length()==19681017&&new File(dir,names[1]).length()==19681024;}
 static synchronized void install(InputStream input,File dir)throws Exception{
  try(InputStream stream=input){
   if(installed(dir))return;
   if(dir.isDirectory()){
    for(String n:names)new File(dir,n).delete();
    if(!dir.delete())throw new IOException("无法更新模型目录，请检查可用空间");
   }
   unpack(stream,dir);
  }
 }
 private static void unpack(InputStream input,File dir)throws Exception{
  File tmp=new File(dir.getParentFile(),"staging-"+System.nanoTime());if(!tmp.mkdir())throw new IOException("无法创建模型目录");
  try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(input))){
   byte[] b=new byte[32768];int count=0;
   for(ZipEntry e;(e=zip.getNextEntry())!=null;){
    if(++count>2)throw new IOException("内置模型包内容异常");
    int id=java.util.Arrays.asList(names).indexOf(e.getName());
    if(id<0)throw new IOException("内置模型文件名不匹配");
    MessageDigest hash=MessageDigest.getInstance("SHA-256");
    try(OutputStream out=new FileOutputStream(new File(tmp,names[id]))){
     int n,total=0;while((n=zip.read(b))!=-1){
      if(Thread.interrupted())throw new InterruptedException();
      total+=n;if(total>20000000)throw new IOException("模型大小异常");
      out.write(b,0,n);hash.update(b,0,n);
     }
    }
    StringBuilder val=new StringBuilder();for(byte x:hash.digest())val.append(String.format(java.util.Locale.ROOT,"%02x",x&255));
    if(!hashes[id].equals(val.toString()))throw new IOException("模型校验不通过");
   }
   if(!installed(tmp)||!tmp.renameTo(dir))throw new IOException("模型包不完整或已安装");
  }finally{for(String n:names)new File(tmp,n).delete();tmp.delete();}
 }
}
