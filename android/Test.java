package studio.keys.nocturne;
import java.io.*;
import java.util.*;
public class Test {
 static byte[] midi(String... tracks)throws Exception{
  ByteArrayOutputStream raw=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(raw);
  o.writeInt(0x4d546864);o.writeInt(6);o.writeShort(tracks.length==1?0:1);o.writeShort(tracks.length);o.writeShort(96);
  for(String s:tracks){s=s.replace(" ","")+"00ff2f00";o.writeInt(0x4d54726b);o.writeInt(s.length()/2);
   for(int i=0;i<s.length();i+=2)o.writeByte(Integer.parseInt(s.substring(i,i+2),16));}
  return raw.toByteArray();
 }
 public static void main(String[] args)throws Exception{
  byte[] song=midi("00ff510307a120 60ff51030f4240","00903c50 004050 004350 303c00 004000 004300 303e50 303e00 304150 304100","00992470");
  Music m=Music.parse(song);
  assert m.beats.size()==3;assert m.beats.get(0).keys.toString().equals("[12, 16, 19]");
  assert m.beats.get(1).ms==500&&m.beats.get(2).ms==1500;
  assert Music.parse(midi("00903c50 81403e40")).beats.get(1).ms==1000;
  for(int n=0;n<128;n++)assert Music.key(n)>=0&&Music.key(n)<36&&Music.key(n)%12==n%12;
  for(int i=0;i<song.length;i++){try{Music.parse(Arrays.copyOf(song,i));throw new AssertionError();}catch(IllegalArgumentException ok){}}
  for(int i=0;i<Library.count;i++){Music q=Library.get(i);assert !q.beats.isEmpty();long last=-1;for(Music.Beat b:q.beats){assert b.ms>last && b.keys.first()>=0 && b.keys.last()<36;last=b.ms;}System.out.println(i+" : "+q.beats.size()+" beats");} assert Music.demo(2).beats.size()==42;
  for(Music.Beat b:Music.demo(1).beats)assert b.keys.size()==3;
  Music.Clock c=new Music.Clock();c.play(100);c.index=1;c.pause(300);c.play(5000);assert c.at(5000)==200&&c.at(5300)==500&&c.index==1;c.reset();assert !c.playing&&c.index==0;
  System.out.println("PASS: MIDI 0/1, chords, running status, tempo, drum skip, truncation, clock, demos");
 }
}
