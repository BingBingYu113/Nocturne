## Android 构建

1. 准备 Windows PowerShell 7、JDK 17、Android API 35 和 Android Build Tools 35。将工具放入 `sdk/`，目录名分别为 `jdk17*`、`android-35`（含 `android.jar`）及 `android-15`（含构建工具）。
2. 将构建所用的 ONNX Runtime Android AAR 解出的 `classes.jar` 和 `jni/` 放入仓库根目录的 `ort/`。
3. 从团队有权使用的本地副本准备 `android/assets/`。构建需要曲目索引、MIDI、转谱模型、试听对照和相应声明。已有的资产构建目录也可放到根目录的 `book-assets/`。设置 `BOOK_READY=1` 可复用该目录，并准备已有的 `book-test/` Java 编译产物供构建末尾校验。
4. 将环境变量 `NOCTURNE_COMMUNITY_URL` 设置为团队测试空间的 HTTPS 云函数地址。运行 `./android/build.ps1`，安装包输出到 `outputs/`。本地临时签名由脚本生成。发布签名由维护者在本机设置 `NOCTURNE_KEYS`。

## 2.0 离线转谱

仓库随附由 POP909 分轨 MIDI 训练的旋律分类器 `models/lead.dat` 和双向 LSTM `models/phrase.onnx`。后者每次读取 128 个音符的 20 维特征，为每个音符输出旋律和低音两项分数。训练数据按歌曲划分为 728 首训练、91 首验证、90 首测试。低音目标由时值、音区与间距规则筛选。数据集声明见 [POP909-LICENSE.txt](models/POP909-LICENSE.txt)。

构建时会将这两个文件和声明复制到打包目录，复用缓存时也会更新。本地仍需准备曲库、`model.onnx`、`stems.zip` 及相应声明。请将发布签名放在构建目录之外，使用 NOCTURNE_KEYS 指向已有签名目录。

## 渠道服回归检查

在仓库根目录运行 `node scripts/test-identityv-packages.js`。使用 JDK 17 运行以下测试。

```powershell
javac --release 8 -encoding UTF-8 -d build200/test android/src/GameChannel.java android/GameChannelTest.java android/src/Music.java android/src/Library.java android/Test.java
java -ea -cp build200/test studio.keys.nocturne.GameChannelTest
java -ea -cp build200/test studio.keys.nocturne.Test
```

真机检查时分别以自动识别和手动选择进入横屏自由演奏，核对实际渠道、播放和暂停。切到其他应用或竖屏时，确认演奏停止、悬浮窗隐藏。
