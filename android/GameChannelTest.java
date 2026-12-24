package studio.keys.nocturne;

public class GameChannelTest {
 public static void main(String[] args){
  for(GameChannel c:GameChannel.values()){
   if(GameChannel.find(new StringBuilder(c.pkg))!=c)throw new AssertionError(c.pkg);
   if(!c.caption(null).equals("当前游戏："+c.label)||!c.caption(c).equals(c.caption(null)))
    throw new AssertionError(c.label);
  }
  if(!GameChannel.VIVO.caption(GameChannel.OFFICIAL).equals("当前游戏：vivo 渠道服 · 已选：网易官服"))
   throw new AssertionError("mismatch");
  for(String p:new String[]{null,"","com.netease.dwrg.unknown","com.netease.dwrg.vivo.fake","com.android.settings"})
   if(GameChannel.find(p)!=null)throw new AssertionError(p);
  System.out.println("PASS: exact foreground packages, actual and preferred channel captions");
 }
}
