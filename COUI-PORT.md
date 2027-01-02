# LumaGA · COUI 改造说明

把 LumaGA（NGA Android 第三方客户端）的视觉层替换为 COUI-Kit（ColorOS 17「凝光视效」），
业务逻辑、Rust 后端与数据层完全未改动。

- 基线版本：LumaGA 1.1.19（commit e8d6ffe）
- COUI 版本：`io.github.itoseo:coui:17.0.3`（Maven Central；2026-12-29 从 `0.0.1-alpha17` 升级到 `17.0.2`，2027-01-03 升级到 `17.0.3`）
- 目标设备：Android 16 及以上（本机为 Android 17）

---

## 一、工具链变化（首次同步会下载较久）

| 项目 | 改造前 | 改造后 | 原因 |
| --- | --- | --- | --- |
| AGP | 8.13.2 | 9.5.2 | COUI 的 `aarMetadata` 要求 `minAgpVersion=9.1.0` |
| Gradle | 9.5.0 | 9.8.2 | 匹配 AGP 9.5 |
| compileSdk | 36 | 37（minor 1） | COUI 要求 `minCompileSdk=37.1` |
| minSdk | 26 | 36 | 自用设备为 Android 17，按需求上调 |
| targetSdk | 36 | 37 | 与 compileSdk 对齐 |
| Kotlin 插件 | `kotlin-android` | 无（AGP 9 内建 Kotlin） | AGP 9 起内建 Kotlin 支持 |

AGP 9 的两处结构性变化已经按官方迁移指引处理：

1. **移除 `org.jetbrains.kotlin.android` 插件**。AGP 9 默认启用内建 Kotlin，
   再应用该插件会报 `Cannot add extension with name 'kotlin'`。
2. **`compileSdk` 改用新 DSL**（`compileSdk { version = release(37) { minorApiLevel = 1 } }`），
   旧写法无法表达 minor 版本，会卡在 COUI 的 `minCompileSdk` 校验。

根 `build.gradle.kts` 额外用 `buildscript` 把 Kotlin Gradle 插件钉在 2.4.21，
避免 AGP 内建的 2.2.10 与 Compose 编译器插件版本不一致。

---

## 二、视觉层改造

### 主题

`ui/theme/Theme.kt` 重写为 ColorOS 17 的中性灰色板：

- 浅色：页面底 `#F0F1F2`、卡片纯白、分割线 `#E4E6E9`
- 深色：页面底纯黑、卡片 `#1E1E1E`、次级容器 `#2A2A2A`
- 强调色仍由原有的 `ThemeColor` 决定，深浅模式切换、NGA 经典黄配色都保留

关键机制：COUI 的 `CouiMaterial3Style` 是**从 `MaterialTheme.colorScheme` 反推**它自己的
配色，所以改这一份色板会同时驱动 Material 组件和 COUI 组件，不需要两套主题。
`LumaGATheme` 里额外提供 `LocalCouiDarkTheme`，COUI 才能知道当前是深色还是浅色
（它不会从自定义色板去猜）。

`LumaGAApplication.onCreate()` 增加了 `Coui.initialize(defaultStyle = CouiMaterial3Style())`，
必须在任何 Compose UI 创建之前调用，且全进程只能调用一次。

### 外壳

| 组件 | 数量 | 处理方式 |
| --- | --- | --- |
| `Scaffold` | 19 | 全部换成 `AppScaffold`（COUI `Scaffold`），获得正文背景采样 |
| `TopAppBar` | 19 | 换成 `AppTopAppBar`，获得渐进模糊玻璃顶栏 |
| `AlertDialog` | 16 | 换成 `AppDialog`（COUI `Dialog`），底部升起的平滑圆角卡片 |
| `ModalBottomSheet` | 4 | 换成 `AppBottomSheet`（COUI `BottomSheet`），带玻璃材质与退场动画 |
| 设置分组 | 全部 | `GroupedList`/`GroupedRow` 改用 COUI 卡片 + `Item` 行 |
| `Switch` | 3 | 换成 COUI `Switch` |

适配层放在 `ui/coui/`：

- `CouiSurfaces.kt` —— `AppScaffold` / `AppTopAppBar`
- `CouiDialog.kt` —— `AppDialog`
- `CouiBottomSheet.kt` —— `AppBottomSheet`

这样做的原因是 COUI 的弹窗用 `CouiDialogAction`（纯文本 + 回调）描述按钮，和 Material 3
`AlertDialog` 的 composable 插槽不是一一对应。收敛到适配层后，页面代码只声明文案与回调。

`LoginSheet` 的顶栏**故意保留 Material 3**：它处在一个普通 `Dialog` 里，没有
`Scaffold` 提供的背景源，COUI 顶栏在那个上下文会直接抛异常。

### 表情包文件名

原仓库的表情包资源名含 `|`（如 `a2|doge.png`），Windows 文件系统不允许该字符，
导致在 Windows 上克隆后工作区是空的。处理方式：

- 242 个资源文件重命名为 `a2_doge.png`
- `StickerImages.model()` 在拼路径时做 `replace('|', '_')`
- 表情目录 `Stickers.all` 保持 `|` 原样，因为同一份清单还要生成 BBCode `[s:ac:goodbye]`

---

## 三、体积

原版 APK 实测 70.03 MB，解压后 107.22 MB，构成如下（用 `zipfile` 逐条目统计）：

| 组成 | 未压缩 | 说明 |
| --- | --- | --- |
| `lib/` 下的 so | 52.96 MB | 其中 `liblogic.so` 三个 ABI 合计 51.51 MB，且 APK 内以 stored 方式打包，压缩率为 0 |
| 4 个 `classesN.dex` | 51.68 MB | 压缩后 14.55 MB；方法数严重超出单 dex，正是 `material-icons-extended` 未裁剪的表现 |
| assets / res / arsc | 2.19 MB | 表情包 1.36 MB、资源表 0.64 MB |

`app/build.gradle.kts` 增加了 `abiFilters += listOf("arm64-v8a")`。x86 与 x86_64 两个模拟器
切片（33.5 MB）不再进包，**预期 APK 降到约 36 MB**。

代码压缩（R8）**当前是关闭的**（`isMinifyEnabled = false`）。实测在这台开发机上开启后
40 分钟仍未跑完 dex 优化阶段，为了先拿到可安装产物已回退。混淆规则（`app/proguard-rules.pro`
与 `logic/consumer-rules.pro`）已经写好，在性能更好的机器上把 `isMinifyEnabled` 和
`isShrinkResources` 改回 `true` 即可，预计 APK 可降到 27 MB 左右。

R8 的收益主要来自裁剪依赖库——尤其是 `material-icons-extended`（数千个图标，实际只用几十个）。
注意 `logic/consumer-rules.pro` 里有一条 `-keep class com.bugenzhao.mnga.** { *; }`：
Rust 侧通过 JNI 按精确类名/方法名查找这些类，这条不能删，否则运行时会出现
`NoSuchMethodError` 之类的崩溃。

另外 `lib/` 下除了 `liblogic.so`，Bugly 还带了 armeabi、armeabi-v7a、x86、x86_64 四个
ABI 的 `libBugly*.so`（约 1.4 MB），`abiFilters` 之后一并只剩 arm64 那一份。

---

## 四、怎么编译

前置：Android Studio 需要支持 AGP 9.5 的版本（旧版会拒绝打开工程）。

```bash
# 在工程根目录
./gradlew assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`

`release` 默认使用工程内自带的 debug keystore 签名（`app/debug.keystore`），
所以不配置 `app/release-keystore.properties` 也能直接安装。如果放了这个文件，
会优先用里面的正式签名配置。

首次构建会下载 Gradle 9.8.2、Android SDK Platform 37.1 与 Build-Tools，请留出磁盘空间。

---

## 五、已知限制

1. **本机只验证到编译阶段，没有走完打包**。开发机（无 Android Studio、C 盘空间紧张）
   借助临时工具链跑到了 `:app:compileReleaseKotlin` **通过**，说明代码与 API 用法正确；
   后续的 dex 合并阶段在这台机器上耗时过长，已转云端编译。云端构建步骤见 `CLOUD-BUILD.md`。
2. **玻璃材质已在 1.1.27-coui 启用**。COUI 的弹窗/面板材质需要「窗口级背景源」，
   根部按官方接法挂了 `ProvideCouiMenuBackdrop`（`isolateContent = false`，与官方 demo 一致），
   源挂在带不透明底色的正文节点上。取不到源或系统版本不满足时，`AppDialog` /
   `AppBottomSheet` 会自动退回纯色卡片/面板，不会崩。
3. **顶栏模糊需要真机确认**。ColorOS 对 AOSP 的模糊/轮廓光有自己的一套实现，
   模拟器和真机表现可能不同。
4. **`SegmentedButton` / `PullToRefresh` 仍然保留 Material 3**，
   配色跟随 COUI 色板。其中 COUI 已在 17.0.x 补齐 `Slider` 触感反馈开关、
   `SegmentedControl` 独立源与低版本分支，但切换组件本身涉及交互模型改动，
   仍按「风险高于收益」暂缓。

---

## 六、四项收益优化的落地情况

| 优化项 | 状态 | 说明 |
| --- | --- | --- |
| 1. 窗口背景源 | **已完成** | `LumaGARoot` 根部挂了 `ProvideCouiMenuBackdrop(isolateContent = false)`，弹窗与底部面板的玻璃材质有了采样来源；源只挂在不透明正文节点上，全局浮层（含内置浏览器）不进采样区 |
| 2. 底部面板 | **已完成** | 新增 `AppBottomSheet`，4 处 `ModalBottomSheet` 全部换成 COUI 面板，并保留退场动画 |
| 3. R8 压缩 | **已启用** | 代码压缩与资源压缩均已开启，APK 体积从约 37 MB 降至约 25 MB；编译已完全迁移到 GitHub Actions |
| 4. 菜单 | **已完成** | 17 处下拉菜单全部换成 COUI `Menu`（71 个条目），其中「筛选 / 排序 / 分享」三处嵌套菜单改用 COUI 的二级菜单 |

### 菜单适配层的做法

COUI 的 `Menu` 是数据驱动的（`List<CouiMenuItem<T>>`），而业务侧习惯的是
「每个条目自带回调」。适配层 `ui/coui/CouiMenu.kt` 用 `CouiMenuEntry` 收敛了
这两种风格：条目自己带 `onClick` 和图标，点击后由适配层统一收起菜单；
需要连续操作的条目可以传 `dismissOnClick = false` 保持菜单打开。

二级菜单用 `CouiMenuEntry.children` 表达，父项只负责展开、不提交业务值。
菜单顶部提示用 `headerText`（不参与选择），用来放「当前文件夹」「帖子 id」这类说明文字。

### 输入框适配层的做法

`ui/coui/CouiTextField.kt` 提供三个入口：`AppTextField`（无边框输入行）、
`AppUnderlinedTextField`（带下划线、清除键与字数计数）、以及由
`TextFieldState` 驱动的重载（贴图与 BBCode 工具栏需要程序化改写正文并摆放选区）。

### AppBottomSheet 的一个设计取舍

Material 3 的 `ModalBottomSheet` 是"调用即显示"，关掉就整块移除；COUI 的 `BottomSheet`
需要 `MutableState<Boolean>` 驱动，才能播退场动画。适配层里做法是：先置 `visible = false`
让 COUI 播动画，延迟 300ms 再回调宿主的 `onDismissRequest`。代价是宿主晚 300ms 卸载组件，
换来面板不会"啪"地消失。
