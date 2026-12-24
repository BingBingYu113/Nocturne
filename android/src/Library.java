package studio.keys.nocturne;
final class Library {
 static final String[] names={"小星星","欢乐颂","卡农 · 和弦变奏","致爱丽丝 · 主题","生日快乐","两只老虎","铃儿响叮当 · 副歌","十字面包","玛丽有只小羊羔","伦敦桥","划船歌","小蜜蜂","试弹 · 中音 1–7","试弹 · 三指和弦"};
 static final int count=names.length;
 static Music get(int i){
  if(i>=count-2)return Music.demo(i-count+2);
  if(i==0)return Music.demo(2);
  if(i==2)return canon();
  String s;int unit;
  switch(i){
   case 1:unit=225;s="3-3-4-5-5-4-3-2-1-1-2-3-3--22---3-3-4-5-5-4-3-2-1-1-2-3-2--11---2-2-3-1-2-343-1-2-343-2-1-2-50--3-3-4-5-5-4-3-2-1-1-2-3-2--11---";break;
   case 3:unit=218;s="cxcxc7ba6--0136 7--0357 a--03cxcxc7ba6--0136 7--03a76---0 cxcxc7ba6--0136 7--0357 a--03cxcxc7ba6--0136 7--03a76---";break;
   case 4:unit=145;s="5--56---5---a---7-------5--56---5---b---a-------5--5e---c---a---7---6---d--dc---a---b---a-------";break;
   case 5:unit=235;s="1-2-3-1-1-2-3-1-3-4-5---3-4-5---56543-1-56543-1-1-L-1---1-L-1---";break;
   case 6:unit=195;s="3-3-3---3-3-3---3-5-1--23-------4-4-4--44-3-3-333-2-2-3-2---5---3-3-3---3-3-3---3-5-1--23-------4-4-4--44-3-3-335-5-4-2-1-------";break;
   case 7:unit=240;s="3-2-1---3-2-1---111122223-2-1---";break;
   case 8:unit=225;s="3-2-1-2-3-3-3---2-2-2---3-5-5---3-2-1-2-3-3-3-3-2-2-3-2-1-------";break;
   case 9:unit=205;s="5--65-4-3-4-5---2-3-4---3-4-5---5--65-4-3-4-5---2---5---3-1-----";break;
   case 10:unit=160;s="1--1--1-23--3-23-45-----aaa5553331115--4--3--2--1-----";break;
   case 11:unit=275;s="5-543-2-1-235-5-5-543-2-1-351---2-222-343-333-455-543-2-1-351---";break;
   default:throw new IllegalArgumentException();
  }
  Music m=new Music();int t=0;
  int[] pitches={60,62,64,65,67,69,71,72,74,76,77,79,75,68,55};
  for(char c:s.replace(" ","").toCharArray()){
   if(c!='-'&&c!='0')m.add(t,pitches["1234567abcdexyL".indexOf(c)]);
   t+=unit;
  }return m;
 }
 static Music canon(){
  int[][] chords={{48,64,67,72},{55,62,67,71},{57,60,64,69},{52,59,64,67},{53,60,65,69},{48,60,64,67},{53,60,65,69},{55,62,67,71}};
  Music m=new Music();int t=0;
  for(int pass=0;pass<3;pass++)for(int[] a:chords){
   m.add(t,a[0]);m.add(t,a[3]);
   if(pass==0){m.add(t,a[1]);m.add(t,a[2]);}
   if(pass==1){m.add(t+300,a[1]);m.add(t+600,a[2]);m.add(t+900,a[1]);}
   if(pass==2){int j=0;for(int p:new int[]{1,2,3,2,1,2,1})m.add(t+150*(++j),a[p]);}
   t+=1200;
  }
  for(int n:new int[]{48,64,67,72})m.add(t,n);
  return m;
 }
}
