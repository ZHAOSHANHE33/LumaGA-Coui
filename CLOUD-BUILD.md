# 云端编译指南

这份工程是 LumaGA 1.1.19 换成 COUI（ColorOS 17）视觉层的版本。本文件只讲一件事：
**怎么把它编成可安装的 APK**。

---

## 一、环境要求（版本必须对齐，否则会在配置阶段报错）

| 项目 | 要求 | 说明 |
| --- | --- | --- |
| JDK | **17**（21 也可） | AGP 9 要求 17 及以上 |
| Gradle | **9.6+** | 工程自带 wrapper，指向 9.8.2，CI 会自动下载 |
| Android SDK Platform | **android-37.1** | COUI 的 aarMetadata 硬性要求，缺了会报 `minCompileSdk 37.1` |
| Build-Tools | **37.0.0** | |
| 内存 | 建议 4 GB 以上 | 关闭 R8 时约 2 GB 足够 |

三个最容易被忽略的点：

1. **必须是 37.1，不是 37.0**。Android 16 起 SDK 有 minor 版本，`platforms;android-37.0` 和
   `platforms;android-37.1` 是两个不同的包，装错会在依赖解析阶段失败。
2. **不需要 `local.properties`**。CI 环境用 `ANDROID_HOME` 环境变量即可；打包时已经排除了
   本机路径版本的 `local.properties`。
3. **签名用工程自带的 debug keystore**。`app/debug.keystore` 已在包内，`release` 构建在
   没有 `app/release-keystore.properties` 时会自动用它签名，产物可直接安装。

---

## 二、方式一：GitHub Actions（最省事）

工程内已放好 `.github/workflows/build-apk.yml`，推到 GitHub 后开箱可用。

```bash
git init
git add .
git commit -m "LumaGA with COUI"
git remote add origin <你的仓库地址>
git push -u origin main
```

推送后在仓库的 **Actions** 页面就能看到 `Build LumaGA COUI APK` 在跑，完成后在
该次运行的 Artifacts 里下载 `LumaGA-COUI-apk`。

也可以在 Actions 页面手动触发（`workflow_dispatch`）。

---

## 三、方式二：任意 Linux 云主机 / 其他 CI

```bash
# 1. JDK 17
export JAVA_HOME=/path/to/jdk-17

# 2. Android SDK
export ANDROID_HOME=/path/to/android-sdk
export ANDROID_SDK_ROOT=$ANDROID_HOME

# 3. 安装必需的 SDK 组件
yes | $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --licenses
$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager \
    "platforms;android-37.1" "build-tools;37.0.0" "platform-tools"

# 4. 构建
chmod +x ./gradlew
./gradlew :app:assembleRelease --no-daemon
```

产物：`app/build/outputs/apk/release/app-release.apk`

> Linux 上 `gradlew` 的可执行位在 zip 解压后可能丢失，记得先 `chmod +x`。

---

## 四、方式三：本地 Android Studio

用**支持 AGP 9.5 的新版** Android Studio 打开工程目录即可（旧版会直接拒绝打开）。
首次同步会自动下载 Gradle 9.8.2 和缺失的 SDK 组件。

需要手动补一个 `local.properties`：

```properties
sdk.dir=C:/Users/你的用户名/AppData/Local/Android/Sdk
```

**注意用正斜杠**。反斜杠在 `.properties` 里是转义符，写成 `C\:\\...` 或 `C:\...` 都会
被吞掉一部分，然后报"文件名、目录名或卷标语法不正确"。

---

## 五、关于体积：AGP 9 的一个行为变化

当前 `app/build.gradle.kts` 里是：

```kotlin
isMinifyEnabled = false
isShrinkResources = false

packaging {
    resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    dex {
        useLegacyPackaging = true
    }
}
```

**`dex { useLegacyPackaging = true }` 这行很重要**。AGP 9 起默认值是 `false`，
dex 会以 STORED（完全不压缩）方式进包。本项目未开 R8 时 dex 有 55 MB，
原样塞进去 APK 就是 77 MB——比改造前的原版还大。

实测数据（同一份代码）：

| 配置 | dex 处理方式 | APK 大小 |
| --- | --- | --- |
| AGP 9 默认（`useLegacyPackaging = false`） | STORED，55 MB 原样 | **76.8 MB** |
| 加 `useLegacyPackaging = true` | DEFLATE，压到约 15 MB | 约 36 MB |
| 再加 `isMinifyEnabled = true` | R8 裁剪后更小 | 约 27 MB |

R8 当前是关的。开启后虽然能再省 9 MB，但 dex 优化阶段在低配机器上要跑很久
（本机实测 40 分钟未完成；GitHub 的 runner 通常 5–10 分钟）。

混淆规则已经写好（`app/proguard-rules.pro` + `logic/consumer-rules.pro`），
开启时改成 `isMinifyEnabled = true` / `isShrinkResources = true` 即可。
如果开 R8 后崩溃，优先检查 `com.bugenzhao.mnga.**` 的 keep 规则有没有被改动——
Rust 侧通过 JNI 按精确类名/方法名查找这些类，不能混淆。

---

## 六、这次改造修掉的两个编译错误（供排错参考）

1. `ComposeFoundationFlags.isPausableCompositionInPrefetchEnabled` 在新版 Compose 已被移除，
   相关兼容代码已删除（上游修复已包含在新版本里）。
2. 改名 `TopAppBar → AppTopAppBar` 后，`return@CenterAlignedTopAppBar` 这类 lambda 标签
   失效，已改为 `return@AppTopAppBar`。

如果自己再改组件名，记得同步搜一遍 `return@原函数名`。

---

## 七、产物与体积预期

| 场景 | 预期 APK 大小 |
| --- | --- |
| 当前配置（关 R8，仅 arm64） | 约 36 MB |
| 开启 R8 + 资源压缩 | 约 27 MB |
| 原版（三 ABI、无 R8） | 70 MB |

体积主要来自 `liblogic.so`（arm64 单份 18 MB，APK 内不压缩）与未裁剪的
`material-icons-extended`。x86 / x86_64 的 so 已从工程移除（备份在
`F:\android-toolchain\so-backup`），所以**这个包不能跑模拟器，只能装真机**。
