package studio.keys.nocturne;

enum GameChannel {
 OFFICIAL("com.netease.dwrg","网易官服"),
 HUAWEI("com.netease.dwrg.huawei","华为渠道服"),
 OPPO("com.netease.dwrg.nearme.gamecenter","OPPO 渠道服"),
 VIVO("com.netease.dwrg.vivo","vivo 渠道服"),
 XIAOMI("com.netease.dwrg.mi","小米渠道服"),
 BILIBILI("com.netease.dwrg.bili","B 站渠道服"),
 TENCENT_APP_STORE("com.tencent.tmgp.dwrg","应用宝渠道服"),
 MEIZU("com.netease.dwrg.mz","魅族渠道服"),
 GLOBAL("com.netease.idv.googleplay","国际服"),
 IDV("com.netease.idv","国际服"),
 IDENTITYV("com.netease.identityv","国际服");

 final String pkg,label;
 GameChannel(String pkg,String label){this.pkg=pkg;this.label=label;}

 static GameChannel find(CharSequence pkg){
  if(pkg!=null)for(GameChannel c:values())if(c.pkg.contentEquals(pkg))return c;
  return null;
 }

 String caption(GameChannel selected){
  return "当前游戏："+label+(selected==null||selected==this?"":" · 已选："+selected.label);
 }
}
