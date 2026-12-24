# 第五人格渠道服选择与识别

首页的“第五人格版本”默认自动识别。选择官服或渠道服后，应用会将对应包名保存在本机。选择用于核对，切换游戏无需重新设置。国际服沿用自动识别。

横屏时，Player 读取活动窗口包名。活动窗口根节点为空时，尝试读取获得焦点的应用窗口。GameChannel 精确匹配[包名目录](../config/identityv-packages.json)中的八个包名和原有三个国际服包名。未收录的后缀不会自动获准触控。未识别、切回桌面或竖屏时隐藏面板。不会把前台包名发给社区服务。

## 真机验收

1. 分别选择八个版本，重启应用确认选项保留，再横屏打开对应客户端，检查“当前游戏”标签。
2. 选择网易官服后打开 vivo 渠道服，应显示“当前游戏：vivo 渠道服 · 已选：网易官服”。切回自动识别后仅显示实际渠道。
3. 切换游戏、进入搜索再退出、返回桌面及旋转屏幕，检查标签更新和播放暂停。
4. 包名来自协作者提供的清单，尚待真机逐一核对。若面板未出现，核实实际前台包名和系统是否提供活动窗口根节点。手选版本不会绕过前台核验。

## 本地测试

在仓库根目录运行以下命令。

```powershell
node scripts/test-identityv-packages.js
javac --release 8 -encoding UTF-8 -d .local/check android/src/GameChannel.java android/GameChannelTest.java
java -cp .local/check studio.keys.nocturne.GameChannelTest
```
