# JMComic-Enhanced

Xposed/LSPosed 模块，适用于 JMComic3（`com.a7m3p9xv.t6qk2z8.app` / `com.JMComic3.app`）。

## 功能
- 去除共享广告组件（隐藏 `advs`，强制 `memberInfo.ad_free=true`）
- 清空广告/交换链接数据（`first_links`/`second_links`、`adsList`/`adsContent`）
- 移除底部导航与首页 Banner 中「游戏」「电影」入口
- 移除 `/games`、`/movies`、`/movies/:id` 路由，并隐藏残留链接
- 跳过开屏广告与年龄确认
- 本地搜索/阅读记录等数据导入导出备份
- 小说作品标题日语转中文
- 网络错误弹窗「网页」按钮改为「切换路线」
- 顶栏左上角禁漫天堂 logo 改为「切换线路」
- 屏蔽音量键翻页
- 个人中心网络测速移除 10 秒冷却与每日 30 次限制
- 修复新版阅读观看记录不上报（去除图片源门控）
- 切换图源（阅读页与首页闪电图标弹窗）始终显示「快速通道」，首页选择后不会被阅读器/详情页重置
- 阅读页长按图片显示菜单：查看原图、下载原图（支持解扰还原全分辨率）

## 原理
Hook `AssetManager.open(String)` / `open(String,int)`，并在 OTA 热更新目录写入补丁，对 Capacitor 的
`public/index.html` 与 `public/static/js/*.js` 做内存补丁（不改 APK 文件）。

## 安装
1. 安装构建出的 APK（需已安装 LSPosed）
2. LSPosed 中启用「JMComic3 净化」，作用域勾选 JMComic3
3. 强行停止 JMComic3 后重新打开

## 构建
- AGP 8.7.3 / Gradle 8.11.1 / JDK 17+，compileSdk 35，minSdk 23
- Xposed API 82 以本地 jar 提供：`app/libs/xposed-api-82.jar`
- 本地构建：`./gradlew :app:assembleDebug`
- GitHub Actions 自动构建：`.github/workflows/build.yml`
- 构建产物为未签名 APK（`app-debug-unsigned.apk`）
