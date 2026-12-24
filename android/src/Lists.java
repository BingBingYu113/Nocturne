package studio.keys.nocturne;
import android.app.*;
import android.content.*;
import android.widget.*;
import java.util.*;
import org.json.*;
final class Lists {
 static final String FAV="收藏",QUEUE="播放列表";
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("sets",0);}
 static List<String> get(Context c,String key){
  List<String> a=new ArrayList<>();
  try{JSONArray j=new JSONArray(prefs(c).getString(key,"[]"));for(int i=0;i<j.length();i++)a.add(j.getString(i));}catch(Exception ignored){}
  return a;
 }
 static void put(Context c,String key,List<String> a){prefs(c).edit().putString(key,new JSONArray(a).toString()).apply();}
 static void toggle(Context c,String key,String n){
  List<String> a=get(c,key);boolean add=!a.remove(n);if(add)a.add(n);put(c,key,a);
  Toast.makeText(c,(add?"已加入":"已移出")+key,Toast.LENGTH_SHORT).show();
 }
 static void manage(Home c,String key){
  List<String> a=get(c,key);List<String> all=Home.songs(c);all.addAll(Library.count,Home.catalog(c));a.retainAll(all);put(c,key,a);
  LinearLayout body=new LinearLayout(c);body.setOrientation(1);int d=Home.dp(c,16);body.setPadding(d,0,d,0);
  body.addView(Home.label(c,a.isEmpty()?"在曲库长按歌曲即可添加":"点歌选曲，长按调整顺序或移除",14,Home.GOLD));
  ListView list=new ListView(c);body.addView(list,-1,Home.dp(c,270));
  list.setAdapter(new ArrayAdapter<String>(c,android.R.layout.simple_list_item_1,a));
  AlertDialog dlg=new AlertDialog.Builder(c).setTitle(key+" · "+a.size()).setView(body).setPositiveButton("关闭",null).create();
  list.setOnItemClickListener((p,v,i,l)->{String n=a.get(i);int id=all.indexOf(n);
   if(Player.instance!=null)Player.instance.chooseTrack(id,n,key);
   else prefs(c).edit().putString("pending",n).putString("pendingList",key).apply();
   dlg.dismiss();Toast.makeText(c,"已选 "+n,Toast.LENGTH_SHORT).show();
  });
  list.setOnItemLongClickListener((p,v,i,l)->{
   new AlertDialog.Builder(c).setTitle(a.get(i)).setItems(new String[]{"移到最前","上移","下移","移出"+key},(dd,k)->{
    String n=a.remove(i);if(k<3)a.add(k==0?0:k==1?Math.max(0,i-1):Math.min(i+1,a.size()),n);
    put(c,key,a);dlg.dismiss();manage(c,key);
   }).show();return true;
  });dlg.show();
 }
 static void actions(Home c,String n,boolean local){
  String[] labels={(get(c,FAV).contains(n)?"取消":"添加")+"收藏",(get(c,QUEUE).contains(n)?"移出":"加入")+QUEUE,"删除本地副本"};
  new AlertDialog.Builder(c).setTitle(n).setItems(Arrays.copyOf(labels,local?3:2),(dd,k)->{
   if(k<2){toggle(c,k==0?FAV:QUEUE,n);return;}
   new AlertDialog.Builder(c).setTitle("删除本地副本？").setMessage(n).setPositiveButton("删除",(dialog,id)->{
    if(c.deleteFile(n)){for(String key:new String[]{FAV,QUEUE}){List<String> a=get(c,key);a.remove(n);put(c,key,a);}c.render();}
   }).setNegativeButton("取消",null).show();
  }).show();
 }
}
