package studio.keys.nocturne;
import java.io.*;
import java.util.zip.*;
final class Book {
 static final int COUNT=910;
 static String file(int slot){
  if(slot<0||slot>=COUNT)throw new IllegalArgumentException("曲库编号无效 "+slot);
  return "score"+slot+".bin";
 }
 static Music read(InputStream source,int slot)throws IOException{
  byte[] raw=Music.read(source);
  if(raw.length<20)throw new IOException("曲谱不完整");
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));
  if(in.readInt()!=0x4e4f5431||in.readInt()!=slot)throw new IOException("曲谱编号不符");
  int count=in.readInt();if(count<1||count>100000)throw new IOException("音符数量异常");
  Music m=new Music();long time=0;
  for(int i=0;i<count;i++){
   int step=in.readUnsignedShort();
   if(step==65535)step=in.readInt();
   if(step<0||(step==0&&i>0)||(time+=step)>3600000)throw new IOException("时间数据异常");
   Music.Beat beat=new Music.Beat(time);
   int n=in.readUnsignedByte();if(n<1||n>36)throw new IOException("和弦数据异常");
   for(int j=0;j<n;j++){
    int k=in.readUnsignedByte();if(k>=36||!beat.keys.add(k))throw new IOException("琴键数据异常");
   }
   m.beats.add(beat);
  }
  CRC32 crc=new CRC32();crc.update(raw,0,raw.length-4);
  if(in.available()!=4||in.readInt()!=(int)crc.getValue())throw new IOException("曲谱校验失败");
  return m;
 }
}
