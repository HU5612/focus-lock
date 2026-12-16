# 锁 · FOCUS LOCK（安卓原生版）

真正跑在手机上的锁机 App：开一段专注，时间不到，别的 App 全被一层全屏遮罩盖住。
唯一的出口是三重验证 —— 每一重都在问你同一个问题：**真的吗？**

纯 Java + 无任何第三方依赖（不用 AndroidX、不用 Kotlin），所以构建链极短、包很小（约 200KB）、不容易因为依赖版本炸掉。

---

## ⚠️ 先说清楚：需要你自己编译一次

我这台机器上没有 JDK / Android SDK，也没有外网，**没法直接生成 APK 文件**。工程是完整可编译的，下面两种方式二选一，都是点几下的事：

| 方式 | 需要什么 | 耗时 |
|---|---|---|
| **A. GitHub 网页构建**（推荐，不用装任何东西） | 一个 GitHub 账号 | 约 5 分钟 |
| B. Android Studio | 装一个 Android Studio（约 1GB） | 约 20 分钟 |

### A. GitHub 网页构建（不用命令行、不用装 git）

1. 打开 <https://github.com>，注册或登录。
2. 右上角 `+` → **New repository** → 名字填 `focus-lock` → Private 或 Public 都行 → **Create repository**。
3. 在新仓库页面点 **uploading an existing file**（或 `Add file` → `Upload files`）。
4. 打开本机的 `focus-lock-android` 文件夹，**把里面的所有内容**拖进网页上传区。
   > 注意：`.github` 是隐藏文件夹。在资源管理器里先勾选「查看 → 显示 → 隐藏的项目」，
   > 一定要把 `.github/workflows/build-apk.yml` 一起传上去，自动构建全靠它。
5. 底部 **Commit changes**。
6. 点仓库顶部的 **Actions** 标签 → 左侧选 **Build APK** → 等待 2~4 分钟（黄点变绿勾）。
7. 点进这次运行 → 页面底部 **Artifacts** → 下载 `focus-lock-apk.zip` → 解压得到 **`app-debug.apk`**。

这个 APK 就是成品，传到手机安装即可。以后想改文案/数值，改完重新上传，Actions 会再给你一个。

### B. Android Studio

1. 装 Android Studio（<https://developer.android.com/studio>）。
2. `Open` → 选中 `focus-lock-android` 文件夹（是**整个工程目录**，不是里面的 `app`）。
3. 等右下角 Gradle sync 跑完（首次会自动下载 Gradle 和 SDK，需要联网）。
4. 菜单 **Build → Build Bundle(s)/APK(s) → Build APK(s)**。
5. 弹窗里点 **locate**，APK 在 `app/build/outputs/apk/debug/app-debug.apk`。
   也可以直接连手机点 ▶ 运行。

---

## 安装与授权（一次性）

1. 把 `app-debug.apk` 传到手机（微信文件传输助手 / USB / 网盘都行），点开安装；系统提示「未知来源」时允许。
2. 打开 App，首页有三项权限，逐个点「去开启」：

| 权限 | 在哪 | 为什么 |
|---|---|---|
| **显示在其他应用上层**（悬浮窗）| 设置 → 应用 → 特殊权限 | **必填**。没有它就只能锁住自己，锁不住别的 App |
| **无障碍服务**「锁 · 专注守护」| 设置 → 无障碍 → 已下载的服务 | 保险。切换应用时把遮罩立刻顶回去 |
| **电池优化豁免** | 设置 → 电池 → 不优化 | 防止后台被系统杀掉，计时中断 |

> 国产 ROM 额外注意：小米/红米在「自启动」和「后台弹出界面」里也要给权限；
> 华为/荣耀在「应用启动管理」里改成手动管理；OPPO/vivo 在「耗电管理」里允许后台运行。

---

## 它怎么锁

- 点「开始锁定」要**连点两次**（第二次的按钮会变成红色确认），然后 App 自己退到后台。
- 立刻在**任何界面**之上盖一层全屏遮罩：大号倒计时 + 一句扎人的话 + 「我撑不住了，提前解锁」。
- 按 Home 键、切应用、回桌面，遮罩都会回来（无障碍服务兜底）。
- 通知栏常驻一个倒计时（系统通知不可屏蔽时能看到还剩多久）。
- 到点自动撤掉遮罩，记一次「完成」，连续天数 +1。

## 三重验证（唯一出口）

点「我撑不住了」→ 再点一次确认，进入：

| 关卡 | 内容 | 温和 | 标准 | 铁壁 |
|---|---|---|---|---|
| 冷静期 | 只能干坐着看数字 | 15 秒 | 45 秒 | 90 秒 |
| 一 · 复述 | 一字不差抄下当次的承诺句 | 同 | 同 | 同 |
| 二 · 冷却 | 再干坐一段（**切走就从头计时**）→ 写 ≥20 字「必须解锁的理由」+ 一道两位数加法 | 20 秒 | 45 秒 | 75 秒 |
| 三 · 代价 | 按住不放，松手清零；旁边列着你正在失去什么 | 4 秒 | 8 秒 | 12 秒 |

解锁的后果在按下去之前就写着：

- 连续天数**清零**
- 这次记为「放弃」，进历史
- **下一段锁定自动加时** 10 分钟（标准）/ 20 分钟（铁壁），可累积，上限 2 小时
- 你写的理由进 **借口墙**，下次打开首页就摆在最上面

重启手机不算逃课：开机广播会把没结束的会话接回来。

---

## 真出不来怎么办

三重验证永远可用，走完就能出来。如果连验证界面都进不去：

**设置 → 应用 → 锁 → 强行停止**（这会中断本次会话，也算一次放弃）。

这是最后的物理逃生门，故意留着 —— 一个能把自己永久锁死的 App 不是工具，是事故。

---

## 工程结构

```
focus-lock-android/
├─ settings.gradle / build.gradle / gradle.properties
├─ .github/workflows/build-apk.yml      # 一键出 APK
└─ app/
   ├─ build.gradle
   └─ src/main/
      ├─ AndroidManifest.xml
      ├─ java/com/focuslock/app/
      │  ├─ MainActivity.java            # 权限向导 + 设置 + 统计 + 借口墙
      │  ├─ LockService.java             # 前台服务：计时 + 全屏悬浮遮罩
      │  ├─ UnlockActivity.java          # 三重验证
      │  ├─ GuardAccessibilityService.java  # 切应用时把遮罩顶回去
      │  ├─ BootReceiver.java            # 重启后恢复会话
      │  ├─ SessionStore.java            # SharedPreferences 持久化 + 结算
      │  ├─ Rules.java                   # 三档难度参数（改这里调难度）
      │  ├─ Quotes.java                  # 锁屏文案 / 承诺句（改这里换句子）
      │  └─ Fmt.java                     # 时间格式化等小工具
      └─ res/                            # 布局、配色、图标
```

想改文案：`Quotes.java`。
想改难度：`Rules.java`。
想改配色：`res/values/colors.xml`。

---

## 已知边界

- **悬浮窗不是系统锁**：通知栏下拉、系统设置、厂商的「强行停止」仍能绕过。要真正做到不可绕过，需要 **Device Owner**（`adb shell dpm set-device-owner com.focuslock.app/.AdminReceiver`，一台手机只能设一个，且要先重置手机）—— 这一版没做，需要的话可以加。
- 部分 App（如银行、支付）会主动显示在悬浮窗之上，这是系统保护机制，锁不住它们。
- 省电策略激进的 ROM 可能杀掉前台服务，所以务必做电池豁免。

---

## 可以继续加

- Device Owner 防卸载 / Kiosk
- 白名单（锁定时仍可用电话、地图、扫码付款）
- 专注时长曲线、每周报告
- 紧急联系人一次性解锁码（发给朋友，让他决定放不放你）
