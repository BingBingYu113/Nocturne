package studio.keys.nocturne;
import android.os.*;
import java.io.*;
import java.util.*;

final class Finder {
 interface Show {void update(List<Search.Hit> hits,String message);}
 interface Saved {void done(String file,String error);}
 final Handler h=new Handler(Looper.getMainLooper());volatile int seq;boolean busy;
 private boolean loading,failed;
 private org.json.JSONObject cursor;
 private String query;
 private Show callback;
 private final List<Search.Hit> rows=new ArrayList<>();
 final Preview preview=new Preview();
 void cancel(){preview.clear();seq++;loading=false;failed=false;cursor=null;callback=null;rows.clear();}
 void attach(android.widget.ListView list){
  list.setOnScrollListener(new android.widget.AbsListView.OnScrollListener(){
   public void onScrollStateChanged(android.widget.AbsListView v,int state){
    if(state==SCROLL_STATE_TOUCH_SCROLL&&failed)retry();
   }
   public void onScroll(android.widget.AbsListView v,int first,int visible,int count){
    if(!failed&&cursor!=null&&visible>0&&first+visible>=count-2)more();
   }
  });
 }
 void retry(){if(failed)more();}
 void find(String q,Show show){
  cancel();int tag=seq;
  if(q.trim().length()>40){show.update(Collections.emptyList(),"请输入不超过 40 个字符");return;}
  query=q.trim();callback=show;
  show.update(Collections.emptyList(),query.isEmpty()?"正在加载最新分享…":"正在查询社区曲库…");
  h.postDelayed(()->{if(tag==seq)more();},query.isEmpty()?50:650);
 }
 private void more(){
  if(loading||callback==null)return;
  loading=true;failed=false;
  int tag=seq;String q=query;org.json.JSONObject after=cursor;
  new Thread(()->{
   try{
    if(tag!=seq)return;
    Search.Page page=Search.find(q,after);
    h.post(()->{
     if(tag!=seq)return;
     loading=false;cursor=page.next;rows.addAll(page.hits);
     String msg=rows.isEmpty()?(q.isEmpty()?"还没有公开分享的曲谱":"社区暂无匹配曲谱"):
       "最新上传 · "+rows.size()+" 首"+(cursor==null?" · 已全部显示":" · 下滑查看更多");
     callback.update(rows,msg);
    });
   }catch(Exception e){
    h.post(()->{if(tag==seq){loading=false;failed=true;callback.update(rows,rows.isEmpty()?"加载失败，请重新打开曲库":"加载失败，滑动重试");}});
   }
  }).start();
 }
 void download(File dir,Search.Hit hit,Saved cb){
  if(busy)return;busy=true;int tag=seq;byte[] data=preview.cached(hit);preview.clear();
  new Thread(()->{
   String file=null,error=null;
   try{file=Search.store(dir,hit.title+" - "+hit.artist,data==null?Search.fetch(hit):data);}catch(Exception e){error="下载或解析失败，请换一个版本";}
   String f=file,m=error;
   h.post(()->{busy=false;if(tag==seq)cb.done(f,m);});
  }).start();
 }
}
