# LumaGA · COUI 版

<p align="center">
  <img src="docs/logo.png" width="128" alt="LumaGA logo">
</p>

[English](README.md) | **简体中文**

NGA（bbs.nga.cn）论坛的 Android 第三方客户端，[MNGA](https://github.com/BugenZhao/MNGA) 的 Android 移植版。UI 使用 **Jetpack Compose** 构建，核心业务逻辑复用 MNGA 的 **Rust** 后端，通过 JNI 以 `liblogic.so` 方式接入。

本仓库是 [Duzc01/LumaGA](https://github.com/Duzc01/LumaGA) 的个人定制分支，把视觉层替换为 **COUI-Kit（ColorOS 17「凝光视效」）** 风格，业务逻辑、Rust 后端与数据层保持上游实现。版本号的 `-coui` 后缀用于和官方原版区分。

> 本分支要求 Android 16（API 36）及以上，最低不支持更低版本。

## 关于本仓库

上游 LumaGA 面向 NGA 论坛的日常浏览，本分支沿用它的全部功能，改动集中在「COUI 视觉改造」「Material You 动态取色」「体验修复」「应用内自更新」四块。上游发布新版本时按下方「同步上游」合入，本仓库的改动会重新套到新基线上。

## 本仓库相对上游的改动

### 新增功能

- **应用内自更新**：设置 →「检查更新」指向本仓库的 Release，检测到新版本可一键下载并覆盖安装。下载支持多源加速（ghfast.top / ghproxy.net / gh-proxy.com / moeyy.xyz + 官方直连兜底）：并发探测各镜像实测吞吐、按速度排序、慢速自动换源、断网保留 `.part` 断点续传，慢网下也能看清当前速度与来源。
- **Material You 动态取色**：设置新增「跟随壁纸取色」开关，开启后主题色取自系统壁纸（Android 12+），关闭时回退到手动选择的主题色；两者严格互斥，不会互相干扰。
- **帖子列表 ColorOS 排版**：列表项去掉头像，改为圆角卡片 + 更舒展的间距，信息密度更贴近 ColorOS 原生观感。
- **字体大小独立调节**（同步自上游 1.1.21）：设置 →「字体大小」可分别调整帖子列表和帖子内容的字号（80%–150%），带实时预览与一键恢复默认，与系统字体大小叠加生效。
- **跳页面板重做**：帖子详情底部跳转改为 COUI `Slider` + `SegmentedControl`，页码/楼层从 1 起算，输入与拖动精确跳转，超长帖子不再卡死。

### 视觉改造

- **COUI 外壳**：`Scaffold`、`TopAppBar`、`AlertDialog`、`ModalBottomSheet`、设置分组、`Switch` 全部替换为 COUI 组件，统一为 ColorOS 17 的中性灰色板（浅色页面底 `#F0F1F2`，深色纯黑），顶栏渐进模糊、弹窗底部升起平滑圆角卡片。
- **主题色与背景染色**：动态色与主题色互斥；浅色背景按 15%、卡片按 6% 混入主题色，整体更统一。

### 问题修复

- **登录闪退**：COUI `Primary` 操作必须显式提供 colors，适配层统一补齐，登录弹窗不再崩溃。
- **设置弹窗闪退**：COUI Dialog 自带滚动，移除内层多余的 `verticalScroll`，避免无限高度约束崩溃。
- **刷新按钮位置**：帖子列表的刷新 FAB 显式定位到右下角（COUI `Scaffold` 不会自动摆放 FAB）。
- **APK 体积**：AGP 9 默认不压缩 dex 导致包体从 36 MB 涨到 77 MB，重新开启 `dex.useLegacyPackaging` 后回到约 38 MB；同时只保留 arm64-v8a 原生库。
- **图片查看器序号**（同步自上游 1.1.20）：左右滑动后左上角图片序号不更新的问题。

### 构建与发布

- **GitHub Actions 云端编译**：`.github/workflows/build-apk.yml` 支持「仓库内直接放源码」或「只放 `LumaGA-Coui-src.zip` 源码包」两种方式，自动安装新版 cmdline-tools 与 `platforms;android-37.1`，构建后上传 APK 产物。
- **源码包规范化**：`gradlew` 在打包时统一转为 LF 行尾并设置可执行位，避免 CI 里 `bash\r` / `exit 126` 的问题。

## 同步上游

上游 [Duzc01/LumaGA](https://github.com/Duzc01/LumaGA) 发布新版本时：

1. GitHub 网页 `Sync fork` → `Update branch`，或直接把上游新提交合进 `main`；
2. 把本仓库的 COUI 适配层（`ui/coui/`）、主题文件、动态取色开关、自更新指向等改动重新套到新基线；
3. 递增 `app/build.gradle.kts` 的 `versionCode` / `versionName`（保留 `-coui` 后缀），推送后 CI 自动编译；
4. 在 Releases 页面发布带 APK 的新版本，应用内「检查更新」即可覆盖安装。

## 功能与特色（继承自上游）

- **首页版块列表**：宫格布局、收藏置顶、分类折叠、收藏/全部过滤
- **帖子列表**：多种排序、下拉刷新、滑动收藏
- **帖子详情**：楼层展示、点赞/点踩/引用回复、楼中楼、附件与图片查看、只看作者、跳楼定位
- **登录**：内置 WebView 扫码登录，自动读取 Cookie
- **收藏 / 短消息 / 通知 / 搜索 / 浏览历史**
- **个性化**：深浅色、主题色、字号、图片缩放、内容屏蔽
- **其他**：缓存管理、`mnga://` 深链、剪贴板链接跳转

## 安装

从本仓库的 [Releases](https://github.com/ZHAOSHANHE33/LumaGA-Coui/releases) 页面下载最新 APK：

- `app-release.apk` —— 正式版（推荐）
- CI 产物 —— 每次 push 由 GitHub Actions 构建，在 Actions 页面下载

首次安装需允许「安装未知应用」；应用内自更新从本仓库 Release 拉取 APK，之后可直接覆盖安装。若从官方原版或其他签名版本切换过来，因签名不同需先卸载再安装。

## 示例

主页 | 列表页 | 帖子页 | 帖子页
--- | --- | --- | ---
![主页](docs/screenshots/mnga_home.jpg) | ![列表页](docs/screenshots/lumaga_list.jpg) | ![帖子页](docs/screenshots/lumaga_post.jpg) | ![帖子页](docs/screenshots/lumaga_post_2.jpg)

## 目录结构

```
LumaGA-Coui/
├── app/                      # Compose UI（移植自 MNGA 的 SwiftUI 界面）
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── java/com/bugenzhao/mnga/
│           ├── ui/coui/      # COUI 组件适配层（本分支新增）
│           ├── ui/           # 各界面（forumlist、topiclist、topicdetails…）
│           ├── model/        # 状态与业务模型（含应用内自更新）
│           ├── storage/      # 本地存储（偏好、认证、收藏、屏蔽词）
│           └── util/         # 工具类（AppUpdate 多源加速）
├── logic/                    # Android 逻辑接入模块
├── rust/                     # 生成 liblogic.so 的 Rust workspace（从 MNGA 引入）
├── gradle/                   # Gradle wrapper 与版本目录
└── .github/workflows/        # build-apk.yml（云端编译 APK）
```

## 从源码构建

```bash
./gradlew :app:assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`。需要 JDK 17、AGP 9.5 兼容的 Android Studio、Android SDK Platform 37.1 与 Build-Tools 37。

Gradle 不构建 Rust 部分：`liblogic.so` 已提交在 `logic/src/main/jniLibs/`，普通 Gradle 构建无需 NDK / Rust 工具链。修改 `rust/` 后需重新生成并提交：

```bash
rust/build-jni-libs.sh      # arm64-v8a / x86_64 / x86
rust/gen-kotlin-protos.sh   # 仅当 rust/protos/ 变化
```

更详细的云端构建步骤见 [CLOUD-BUILD.md](CLOUD-BUILD.md)，COUI 改造的技术细节见 [COUI-PORT.md](COUI-PORT.md)。

## 开源致谢

本项目基于 [Duzc01/LumaGA](https://github.com/Duzc01/LumaGA) 二次开发，而 LumaGA 是 [MNGA](https://github.com/BugenZhao/MNGA) 的 Android 移植版。感谢原作者 **Duzc01**、**BugenZhao** 以及所有上游贡献者——没有他们的工作就没有这个项目。

- [Duzc01/LumaGA](https://github.com/Duzc01/LumaGA)：本分支的直接上游，NGA 客户端的完整功能与 Rust 逻辑后端均来自这里。
- [BugenZhao/MNGA](https://github.com/BugenZhao/MNGA)：LumaGA 的原始项目，iOS/macOS 平台的 NGA 客户端。
- [COUI-Kit](https://github.com/itoseo/coui)：ColorOS 17「凝光视效」组件库，本分支视觉改造的基础。

MNGA 上游未附带 LICENSE 文件，其 README 保留所有权利，因此本移植项目（含 `rust/` 下的 Rust 源码）在其作者授权前不可再分发。`rust/logic/sled/` 下的 sled 保留其 MIT/Apache-2.0 许可文件。

本项目仅供学习交流使用，请遵守 NGA 用户协议与相关法律法规。

---

LumaGA-COUI · 基于 LumaGA（Duzc01）· 原创项目 MNGA（BugenZhao）
