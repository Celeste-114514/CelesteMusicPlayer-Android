# CelesteMusicAndroid

**CelesteMusicPlayer** 原生 Android（Kotlin + Jetpack Compose + Media3 + Room）版本，基于 Windows 仓库 [Celeste-114514/CelesteMusicPlayer](https://github.com/Celeste-114514/CelesteMusicPlayer) 的架构与功能体系移植构建。

## 核心特性（与 Windows 版对齐）

- **Symfonium 五层外观引擎与 6 套播放页风格**：支持深色 / AMOLED 纯黑 / 浅色 / 跟随系统、`Palette` 封面动态取色、3 种表面材质、可调卡片圆角、4 种艺术家头像形状、Layer-4 主页模块开关与排序、**Apple Music / TIDAL / Samsung Music / Stellar Material / Spotie / Qobuz** 6 套正在播放界面、4 种进度条风格、Symfonium 动态音质字符串模板引擎及 JSON 完整配置导入导出。
- **BiliPai 液态玻璃悬浮播放条与桌面小组件**：`Box` 叠层悬浮架构与底部安全留白，支持一键拉起全屏播放页与可编辑队列；内置 4×1 桌面播控小组件（`CelesteWidgetProvider`）。
- **Room SQLite 持久化与增强播控引擎**：曲库、歌单、网络源与播放队列快照自动持久化并在重启后恢复；支持 5 种播放顺序（顺序 / 列表循环 / 单曲循环 / 随机 / 单曲播完停止）、5 星评分、播放次数统计、队列重排/移除/追加、定时睡眠（含“播完本首停止”）及 Media3 `MediaSessionService` 锁屏/通知栏控制。
- **本地曲库、CUE 分轨与多协议网络曲库**：`MediaStore` 全量扫描（全部曲目 / 专辑 / 艺术家 / 流派 / 文件夹）、同目录 `.cue` 自动分轨（配合 Media3 `ClippingConfiguration` 精准区间播放）、严格 JAS Hi-Res 判定、7 视图持久化 `SymfoniumSortBar` 排序、专辑/艺术家二级详情页，以及 **WebDAV / Subsonic (Navidrome) / Jellyfin (Emby)** 多协议网络流式曲库。
- **歌词系统与桌面悬浮歌词**：支持同目录 `.lrc` 同步歌词、双语译文与 `.romaji.lrc` 罗马音展示，并提供基于 `SYSTEM_ALERT_WINDOW` 的可拖拽/锁定系统悬浮歌词服务（`FloatingLyricsService`）。
- **Mp3tag 风格标签工作台**：支持单曲与批量修改标题、艺术家、专辑、专辑艺术家、年份与流派，支持“文件名提取标签”、正则批量替换标题以及撤销快照回滚。
- **FluidEQ 音效模块（暂留待后续迭代）**：保留已有 `CelesteDspController` 与 `DspScreen` 基础结构，按当前计划暂未调整 DSP 板块。

## 使用 Android Studio 编译运行

1. 使用 **Android Studio Ladybug (2024.2) 或更新版本** 打开本仓库根目录。
2. 等待 Gradle 自动同步依赖（项目配置为 AGP `8.8.0` / Kotlin `2.1.0` / KSP `2.1.0-1.0.29` / Gradle `8.11.1` / `compileSdk 35` / `minSdk 26`）。
3. 连接 Android 真机或启动模拟器，点击 **Run 'app'** 或通过菜单 `Build -> Build Bundle(s) / APK(s) -> Build APK(s)` 生成安装包。
