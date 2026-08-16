# 理想家 (IdealHome)

一款面向个人生活的 Android 管理 App，把 **记账 · 记时间 · 记物 · AI 助手 · 日历** 整合在一个清爽的界面里。

> 当前版本：v0.8.7 ｜ 技术栈：Kotlin + Jetpack Compose ｜ 许可证：个人项目（使用请联系作者）

---

## ✨ 功能特性

- **今天**：每日概览，待办清单与专注计时一目了然
- **日历**：按日期回顾当天所有记录
- **记时间**：仿「爱时间」的 24 小时时间轴圆环，直观呈现每天的时间段分布；支持语音 / 手动记录，并与圆环、日历、首页三向联动
- **AI 助手**：底部凸起的 ✦ 入口，语音或文字输入，自动识别意图并归类到对应模块（记账 / 记时间 / 待办 / 资产…）
- **记账**：多账本管理、收支分类、统计报表
- **记物**：资产登记与分类管理
- **菜单**：设置、账本管理、数据备份与恢复（WebDAV / JSON 导出导入）
- **账号与云同步**：登录任意 WebDAV（坚果云等）即开启账号级云同步——进前台自动拉取合并、退后台自动备份，多设备数据自动跟随；支持自动同步开关、同步状态显示与手动「立即同步」。数据存于你自己的网盘，不经任何第三方。

---

## 📱 截图

> 截图待补充。运行 App 后将主要界面截图放入 `docs/` 目录并在此更新。

---

## 🛠 技术栈

| 分类 | 选型 |
| --- | --- |
| 语言 | Kotlin |
| UI | Jetpack Compose (Material 3) |
| 架构 | MVVM + Repository |
| 本地存储 | Room (SQLite) |
| 异步 | Kotlin Coroutines / Flow |
| 语音识别 | 讯飞语音听写 (Xunfei IAT) |
| AI 能力 | 可接入云端大模型（设置中配置 API Key / 端点） |

---

## 📂 目录结构

```
app/src/main/java/com/idealhome/app/
├── ai/            # AI 意图识别与云端调用 (IntentRouter, CloudAi)
├── data/          # Room 数据库、DAO、实体、默认数据
├── ui/            # Compose 界面（今天 / 日历 / 记时间 / AI / 菜单 / 统计 / 资产 / 设置）
├── vm/            # ViewModel 与全局状态
├── voice/         # 讯飞语音识别封装
└── MainActivity.kt
```

---

## 🚀 构建

### 环境要求
- Android SDK（编译目标 API 34+）
- JDK 17
- Gradle（项目自带 wrapper，无需单独安装）

### 步骤
```bash
git clone https://github.com/laoang001/idealhome-android.git
cd idealhome-android
./gradlew assembleDebug       # 生成调试包
# 或 ./gradlew assembleRelease  # 正式包，需自行配置签名
```

> 讯飞语音与云端 AI 的密钥均在 App 内「设置」中填写，不会硬编码进源码。

---

## 📦 安装

前往 [Releases](https://github.com/laoang001/idealhome-android/releases) 下载最新 APK 直接安装。

---

## 🗺 路线图

- [ ] 多语言支持
- [ ] 桌面 / 小组件
- [ ] 更丰富的统计图表
- [x] 账号与云同步（基于 WebDAV 自动同步，v0.8.7）
- [ ] 云同步（非 WebDAV 的专属账号体系，如需更强冲突合并）

---

⭐ 如果这个项目对你有帮助，欢迎 Star。
