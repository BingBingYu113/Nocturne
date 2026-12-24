## Android 构建

1. 准备 Windows PowerShell 7、JDK 17、Android API 35 和 Android Build Tools 35。将工具放入 `sdk/`，目录名分别为 `jdk17*`、`android-35`（含 `android.jar`）及 `android-15`（含构建工具）。
2. 将构建所用的 ONNX Runtime Android AAR 解出的 `classes.jar` 和 `jni/` 放入仓库根目录的 `ort/`。
3. 从团队有权使用的本地副本准备 `android/assets/`。构建需要曲目索引、MIDI、转谱模型、试听对照和相应声明。已有的资产构建目录也可放到根目录的 `book-assets/`。设置 `BOOK_READY=1` 可复用该目录，并准备已有的 `book-test/` Java 编译产物供构建末尾校验。
4. 将环境变量 `NOCTURNE_COMMUNITY_URL` 设置为团队测试空间的 HTTPS 云函数地址。运行 `./android/build.ps1`，安装包输出到 `outputs/`。本地临时签名由脚本生成。发布签名由维护者在本机设置 `NOCTURNE_KEYS`。

仓库提供源码，完整构建所需的本地曲库和模型文件需由团队另行提供。
