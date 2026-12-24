package studio.keys.nocturne;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
public class Pack {
 static String path(int i){
  if(i==909)return "request.mid";
  return String.format(Locale.ROOT,"pop/%03d.mid",i+1);
 }
 static byte[] encode(Music m,int slot)throws Exception {
  ByteArrayOutputStream buf=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(buf);
  out.writeInt(0x4e4f5431);out.writeInt(slot);out.writeInt(m.beats.size());long prev=0;
  for(Music.Beat b:m.beats){
   int diff=(int)(b.ms-prev);prev=b.ms;
   out.writeShort(Math.min(diff,65535));if(diff>=65535)out.writeInt(diff);
   out.writeByte(b.keys.size());for(int k:b.keys)out.writeByte(k);
  }
  CRC32 crc=new CRC32();crc.update(buf.toByteArray());out.writeInt((int)crc.getValue());return buf.toByteArray();
 }
 public static void main(String[] args)throws Exception{
  Path out=Paths.get(args[0]);boolean check=args.length>1;
  ZipFile apk=check?new ZipFile(args[1]):null;
  if(!check){Files.createDirectories(out);
   for(File f:new File("assets").listFiles())if(!f.getName().startsWith("MAESTRO")&&!f.getName().equals("classic.txt")&&f.isFile()&&!f.getName().endsWith(".mid"))
    Files.copy(f.toPath(),out.resolve(f.getName()),StandardCopyOption.REPLACE_EXISTING);
  }
  int total=0;List<String> names=Files.readAllLines(Paths.get("assets/titles.txt"));names.add("special");
  if(names.size()!=Book.COUNT)throw new AssertionError();
  for(int i=0;i<Book.COUNT;i++){
   String source=path(i);if(i!=909&&!names.get(i).startsWith(source.substring(source.indexOf('/')+1,source.indexOf('.'))+" "))throw new AssertionError(i);
   Music original=Music.parse(Files.readAllBytes(Paths.get("assets",source)));
   String file=Book.file(i);
   if(!check){Files.copy(Paths.get("assets",source),out.resolve("listen"+i+".ref"),StandardCopyOption.REPLACE_EXISTING);Files.write(out.resolve(file),encode(original,i));total+=original.beats.size();continue;}
   Music actual=Book.read(apk.getInputStream(apk.getEntry("assets/"+file)),i);
   if(actual.beats.size()!=original.beats.size())throw new AssertionError(i);
   for(int j=0;j<actual.beats.size();j++){
    Music.Beat a=actual.beats.get(j),b=original.beats.get(j);
    if(a.ms!=b.ms||!a.keys.equals(b.keys))throw new AssertionError(i+" "+j);total++;
   }
  }
  if(check)apk.close();
  System.out.println((check?"Verified APK":"Packed")+" 910 scores, "+total+" groups");
 }
}
