# 用 GitHub 编译 APK · 详细步骤

**不用装任何软件**，全程在浏览器里点，大约 15 分钟（其中 10 分钟是等云端编译）。

---

## 开始之前

1. 有 GitHub 账号（没有的话见「附录一」）
2. 网络能打开 github.com
3. 手边有 `LumaGA-Coui-src.zip`（11 MB）

---

# 路线 A：纯网页版（推荐）

全程只用浏览器，一条命令都不用打。

## A1. 新建一个空仓库

1. 浏览器打开 <https://github.com/new>
2. **Repository name** 填 `LumaGA-Coui`
3. 勾选 **Private**（代码只有你能看）
4. 下面三个「Initialize this repository with...」的勾**全部不要勾**
5. 点绿色 **Create repository**

创建完会跳到一个「Quick setup」页面，先不管它。

## A2. 上传源码压缩包

1. 在仓库页面点 **Add file** 下拉 → **Upload files**
2. 把 `LumaGA-Coui-src.zip` **拖进**页面中间（或点 choose your files 选择）
3. 等进度条走完（11 MB，视网络 1–3 分钟）
4. 页面下方 **Commit changes** 保持默认，点绿色按钮

> ⚠️ **文件名必须保持 `LumaGA-Coui-src.zip`**，不要改。编译脚本靠这个名字找压缩包。

## A3. 添加编译配置

这一步是告诉 GitHub「怎么编」。

1. 在仓库页面点 **Add file** → **Create new file**
2. 在文件名输入框里**完整输入**这串（斜杠会自动建成文件夹）：
   ```
   .github/workflows/build-apk.yml
   ```

3. 光标跳到下面的大编辑框，把本工程包里  
   `.github/workflows/build-apk.yml` 的**全部内容**复制粘贴进去  
   （用记事本打开那个文件，Ctrl+A 全选，Ctrl+C 复制）
4. 页面下方点 **Commit changes** → 再点一次绿色按钮

> 粘贴后可以在页面右上角切到 **Preview** 看一眼，格式正常就行。  
> 注意 YAML 对缩进敏感，**粘贴时不要手动改缩进**。

## A4. 启动编译

1. 点仓库顶部标签栏的 **Actions**
2. 如果看到 *"Workflows aren't being run on this repository"*，  
   点旁边的 **I understand my workflows, go ahead and enable them**
3. 左侧点 **Build LumaGA COUI APK**
4. 右侧 **Run workflow** 下拉 → 确认分支是 `main` → 点绿色 **Run workflow**
5. 刷新页面，出现一条黄色圆点的运行记录，说明开始跑了

跳到下面的 **「下载 APK」**。

---

# 路线 B：GitHub Desktop（以后要频繁改代码再用）

如果只是想编一次，路线 A 就够了。路线 B 的好处是后续改文件、提交、推送都是点鼠标，  
不用每次重新传 zip。

## B1. 安装并登录

1. <https://desktop.github.com> 下载安装
2. 打开后点 **Sign in to GitHub.com**，浏览器弹出授权页点 **Authorize desktop**

## B2. 解压工程

把 `LumaGA-Coui-src.zip` 解压到比如 `D:\LumaGA-Coui`。

**检查一件事**：进文件夹后要能看到 `.github` 这个目录。  
看不到的话，资源管理器 → 查看 → 勾选「隐藏的项目」。

## B3. 导入并发布

1. GitHub Desktop → 菜单 **File → Add local repository...**
2. **Choose...** 选中 `D:\LumaGA-Coui`
3. 提示 *"this directory does not appear to be a Git repository"* 时，  
   点下面的 **create a repository**
4. 弹窗里：
   - **Name**：`LumaGA-Coui`
   - **Local path**：保持默认
   - **勾选 `Private`**
   - **不勾** `Initialize with a README`
5. 点 **Create repository**
6. 等左侧出现 **895 changed files**（含 18 MB 的 so 库，扫描要一会儿）
7. 左下角 **Summary** 填 `initial commit`，点 **Commit to main**
8. 顶部点 **Publish repository**，确认 **Keep this code private** 已勾选，点 **Publish repository**

上传完会自动触发一次编译，也可以按下面 A4 的步骤手动再触发一次。

---

# 下载 APK（两条路线共用）

1. 进 **Actions** 页面，点进那条运行记录
2. 能看到一串步骤在跑，正常 **8–15 分钟**（首次要下载 Gradle 和依赖，慢一些）
3. 全部变绿勾后，页面**最下方**有 **Artifacts** 区域
4. 点 **LumaGA-COUI-apk** 下载（拿到的是个 zip）
5. 解压那个 zip，里面就是 **`app-release.apk`**

# 装到手机

1. 把 apk 传到手机（微信文件传输助手 / QQ / USB 都行）
2. 手机上点开安装，提示「未知来源应用」时允许
3. 如果手机上装着官方原版 LumaGA，签名不同，**需要先卸载原版**再装这个

---

# 常见问题

## 先学会看错误在哪一步

页面上的 `Annotations`（那两条 Node.js / setup-java 的弃用提示）**只是提醒，不是失败原因**，
不用管。真正的原因要这样找：

1. 进 **Actions** → 点进失败的那次运行
2. 中间会列出全部步骤，找到打**红叉 ✗** 的那一步
3. 点它展开日志
4. 从上往下找这几类关键字：
   - `error:`（Kotlin 编译错误）
   - `What went wrong:`（Gradle 失败总结）
   - `FAILURE:`
   - `Could not`、`Failed to`
5. 把那一小段（十几行就够）发给本鲸

## 已知的高频原因

| 日志里出现 | 原因 | 处理 |
| --- | --- | --- |
| `replace ./.github/workflows/build-apk.yml? [y]es, [n]o...` 后跟 `EOF or read error` | 解压时压缩包内文件与仓库同名，`unzip` 在等交互输入，CI 里没人回答就退出 1 | 解压命令必须带 `-o`（覆盖）：`unzip -q -o LumaGA-Coui-src.zip -d . -x 'LumaGA-Coui/.github/*'` |
| `Failed to find package platforms;android-37.1` | cmdline-tools 版本太旧，包索引里没有 37.1 | 用本仓库最新版 workflow（已改成手动下载最新命令行工具） |
| `minCompileSdk (37.1)` 相关报错 | 同上，SDK 没装对 | 同上 |
| `SDK location not found` | `ANDROID_HOME` 没设上 | 检查 workflow 里 `Install Android command-line tools` 这一步是否成功 |
| `Permission denied: ./gradlew` | 少了执行权限 | workflow 里已有 `chmod +x ./gradlew` |
| `Unsupported class file major version` | JDK 版本不匹配 | 确认 `Set up JDK 17` 那步成功 |
| `既没有源码也没有压缩包` | zip 文件名被改了 | 改回 `LumaGA-Coui-src.zip` |

## Actions 页面看不到 workflow

说明 A3 那一步没做对。回到仓库首页，确认能看到 `.github` 文件夹，  
点进去应该依次是 `workflows` → `build-apk.yml`。

### 编译失败，日志里写 `minCompileSdk 37.1`

SDK 装错版本了。检查 `build-apk.yml` 里这一行是不是 **37.1**（不是 37.0）：

```yaml
sdkmanager "platforms;android-37.1" "build-tools;37.0.0" "platform-tools"
```

### 编译失败，日志里写找不到源码

`Prepare source` 那一步会打印它走了哪个分支。如果是  
「既没有源码也没有压缩包」，说明 zip 文件名被改了，改回 `LumaGA-Coui-src.zip`。

### 编译失败，报签名错误

确认仓库里有 `app/debug.keystore`。走路线 A 的话它在 zip 里面，正常应该有。

### 私有仓库要钱吗

不要。私有仓库的 Actions 每月免费 2000 分钟，这个工程一次约 10 分钟，  
一个月能跑将近 200 次。

### 上传很慢

主要是在传 18 MB 的 `liblogic.so`。正常网络 1–3 分钟，卡住通常是网络问题。

---

# 附录一：注册 GitHub

1. <https://github.com/signup>
2. 填邮箱 → 密码 → 用户名（建议英文）
3. 收邮件验证码，填入
4. 完成人机验证

---

# 附录二：命令行方式（熟悉 Git 用）

```bash
cd D:\LumaGA-Coui
git init
git add .
git commit -m "initial commit"
git branch -M main
git remote add origin https://github.com/你的用户名/LumaGA-Coui.git
git push -u origin main
```

`git push` 要认证，密码不能用账号密码，要用 **Personal Access Token**：

1. GitHub 头像 → **Settings** → 左侧最下 **Developer settings**
2. **Personal access tokens → Tokens (classic) → Generate new token**
3. 勾选 **repo** 权限，生成后复制
4. push 时用户名填 GitHub 用户名，密码粘贴这串 token

---

# 附录三：以后改了代码怎么办

- **路线 A**：重新打包成 `LumaGA-Coui-src.zip`（同名），在仓库里点旧 zip →  
  右上角铅笔图标删除 → 再上传新的 → commit。会自动触发编译。
- **路线 B**：改完文件回 GitHub Desktop，填一句说明 → **Commit to main** →  
  右上角 **Push origin**，自动触发。
