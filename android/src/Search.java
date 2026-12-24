package studio.keys.nocturne;
import java.util.*;
import java.util.concurrent.*;
import java.net.*;
import java.io.*;
import org.json.*;

final class Search {

 static final class Hit {
  String id,title,artist,style,when;
  Hit(JSONObject o)throws Exception{id=o.getString("_id");title=o.getString("title");artist=o.getString("artist");style=o.getString("style");when=new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.CHINA).format(new Date(o.getLong("created")));}
  String display(){return "↓ "+title+" · "+artist+" · "+style+"\n"+when+" 上传";}
 }
 static class Reject extends IOException {Reject(String s){super(s);}}
 static JSONObject call(JSONObject body)throws Exception{
  String endpoint=BuildConfig.COMMUNITY_URL;
  if(endpoint.isEmpty())throw new Reject("请在开发环境配置社区曲库地址");
  HttpURLConnection c=(HttpURLConnection)new URL(endpoint).openConnection();
  try{
   c.setRequestMethod("POST");c.setDoOutput(true);c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(18000);
   c.setRequestProperty("Content-Type","application/json; charset=utf-8");
   try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes("UTF-8"));}
   int code=c.getResponseCode();InputStream stream=code>=400?c.getErrorStream():c.getInputStream();
   if(stream==null)throw new IOException();
   JSONObject r=new JSONObject(new String(Music.read(stream),"UTF-8"));
   if(code!=200||r.has("error"))throw new Reject(r.optString("error","社区曲库暂不可用"));
   return r;
  }finally{c.disconnect();}
 }
 static final class Page {
  final List<Hit> hits=new ArrayList<>(); final JSONObject next;
  Page(JSONObject response)throws Exception{
   next=response.optJSONObject("next");
   JSONArray rows=response.getJSONArray("items");
   for(int i=0;i<rows.length();i++)hits.add(new Hit(rows.getJSONObject(i)));
  }
 }
 static Page find(String q,JSONObject cursor)throws Exception{
  return new Page(call(new JSONObject().put("action","search").put("q",q.trim()).put("cursor",cursor)));
 }
 static byte[] fetch(Hit hit)throws Exception{
  byte[] bytes=android.util.Base64.decode(call(new JSONObject().put("action","get").put("id",hit.id)).getString("midi"),0);
  StringBuilder id=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(bytes))id.append(String.format(Locale.ROOT,"%02x",b&255));
  if(!id.toString().equals(hit.id))throw new IOException();
  return bytes;
 }
 static boolean submit(String title,String artist,String style,byte[] data)throws Exception{
  if(data.length>131072)throw new Reject("曲谱超过 128 KiB");
  JSONObject r=call(new JSONObject().put("action","submit").put("title",title).put("artist",artist).put("style",style).put("publishNow",true)
    .put("rights",true).put("share",true).put("midi",android.util.Base64.encodeToString(data,2)));
  if(!"approved".equals(r.optString("status")))throw new IOException();
  return r.optBoolean("duplicate",false);
 }
 static String store(File dir,String title,byte[] data)throws Exception{
  Music.parse(data);
  String base=title.replaceAll("[^\\p{L}\\p{N} _.-]","_").trim();
  if(base.length()>54)base=base.substring(0,54);if(base.isEmpty())base="在线曲目";
  synchronized(Music.class){
   File dest=new File(dir,base+".mid");int i=2;
   while(dest.exists()){
    if(Arrays.equals(data,Music.read(new FileInputStream(dest))))return dest.getName();
    dest=new File(dir,base+" ("+(i++)+").mid");
   }
   File tmp=File.createTempFile("score",".tmp",dir);
   try{
    try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);}
    if(!tmp.renameTo(dest))throw new IOException("无法保存文件");
   }finally{if(tmp.exists())tmp.delete();}
   return dest.getName();
  }
 }
}
