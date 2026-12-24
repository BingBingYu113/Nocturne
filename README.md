# Nocturne · 夜奏琴谱

夜奏琴谱是一款集 AI 音频转谱、自动演奏及社区曲库于一体的安卓应用。

目前仓库收录社区曲库 1.9.2 的 uni-app 工程、支付宝云函数和数据库结构。安卓客户端 1.9.3 只有本地安装包，无法从本仓库构建 APK。

## 第五人格渠道服识别

已整理官服及主流渠道服包名清单和首页版本选择、横屏识别悬浮窗的功能规格，见 [渠道服识别方案](docs/game-channel-selection.md) 和 [包名目录](config/identityv-packages.json)。

注意，仓库当前没有安卓客户端源码，因此该目录和规格可供客户端接入，尚未改变现有 APK 的行为，也不能据此构建新版客户端。

## 本地测试

使用 Node.js 18 或更新版本，在仓库根目录执行以下命令。

```powershell
node scripts/test-identityv-packages.js
Set-Location community
node test.js
```

测试使用内存数据库和 test.mid，覆盖发布、查重、搜索分页、下载、举报和下架。无需连接线上服务。

## 开发与部署

从新克隆的仓库开发时，将 community/manifest.example.json 复制为同目录的 manifest.json，在 HBuilderX 中导入 community 并配置自己的 AppID。已有本地配置时保留原文件。

云函数位于 [nocturne](community/uniCloud-alipay/cloudfunctions/nocturne/index.js)，数据结构见 [nocturne_scores](community/uniCloud-alipay/database/nocturne_scores.schema.json)。请使用独立测试空间联调。当前接口缺少身份验证和专门的限流，公开部署前需补齐。私有仓库不会限制已部署接口的访问。

从 main 创建 feature/ 或 fix/ 分支，测试通过后提交合并请求。发布时按组件记录版本，见[更新日志](CHANGELOG.md)。
