# SafeBrowser Android - 安全浏览器

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-blue" alt="Android Version">
  <img src="https://img.shields.io/badge/Kotlin-1.9-orange" alt="Kotlin Version">
  <img src="https://img.shields.io/badge/License-MIT-green" alt="License">
</p>

> 🚀 基于 WebView 的高性能 Android 安全浏览器，支持视频播放、阅读模式和下载管理

## ✨ 功能特性

### 🧭 基础浏览功能
- **智能地址栏** - 自动识别 URL 和搜索词
- **导航控制** - 前进、后退、刷新
- **进度显示** - 实时页面加载进度条
- **手势支持** - 滑动手势导航
- **分享功能** - 一键分享当前页面
- **桌面模式** - 切换到桌面版网站

### 🔒 安全特性
- **URL 验证** - 自动验证下载链接
- **HTTPS 强制** - 自动将 HTTP 转换为 HTTPS
- **广告拦截** - 拦截常见广告网络
- **追踪器拦截** - 阻止追踪脚本
- **恶意网站拦截** - 保护用户安全

### 📥 下载管理
- **视频下载** - 一键下载页面视频
- **后台下载** - 支持后台下载
- **下载通知** - 实时下载进度通知

### 📖 阅读模式
- **智能文章检测** - 自动识别新闻文章和博客
- **个性化设置**
  - 字体大小调整
  - 三种主题模式（浅色、羊皮纸、深色）
  - 设置自动保存

### 📚 书签与历史
- **书签管理** - 添加、删除、搜索书签
- **历史记录** - 浏览历史管理
- **数据持久化** - Room 数据库存储

## 🛠 技术栈

### 核心框架
- **Kotlin** - 编程语言
- **Jetpack Compose** - 现代 UI 框架
- **Material Design 3** - 设计系统
- **Android WebView** - 浏览器引擎
- **Hilt** - 依赖注入
- **Room** - 本地数据库
- **Coroutines** - 异步编程
- **ExoPlayer** - 视频播放
- **OkHttp** - 网络请求

### 架构设计
```
app/src/main/java/com/safechrome/browser/
├── di/                    # 依赖注入
├── data/                  # 数据层
│   ├── local/             # Room 数据库
│   └── repository/        # 仓库实现
├── domain/                # 领域层
│   ├── model/             # 业务模型
│   └── repository/       # 仓库接口
├── presentation/          # 表现层
│   ├── browser/          # 浏览器界面
│   ├── bookmark/         # 书签界面
│   └── history/          # 历史界面
├── webview/               # WebView 封装
├── download/              # 下载服务
└── security/              # 安全策略
```

## 🚀 快速开始

### 环境要求
- Android Studio Hedgehog (2023.1.1) 或更高版本
- Android SDK 34
- Kotlin 1.9.20
- Gradle 8.2

### 构建项目

1. **克隆项目**
   ```bash
   cd android
   ```

2. **同步 Gradle**
   ```bash
   ./gradlew sync
   ```

3. **构建 Debug 版本**
   ```bash
   ./gradlew assembleDebug
   ```

4. **安装到设备**
   ```bash
   ./gradlew installDebug
   ```

### 使用 Android Studio

1. 打开 Android Studio
2. 选择 "Open an existing project"
3. 选择 `android` 文件夹
4. 等待 Gradle 同步完成
5. 点击 Run 按钮运行

## 📱 与 iOS 版本的对比

| 功能 | iOS 版本 | Android 版本 |
|-----|---------|-------------|
| 浏览器引擎 | WKWebView | Android WebView |
| UI 框架 | UIKit | Jetpack Compose |
| 数据存储 | UserDefaults | Room 数据库 |
| 视频播放 | AVKit | ExoPlayer |
| 下载 | URLSession | OkHttp + Service |
| 画中画 | AVPlayerViewController | Android PiP API |

## 🔧 配置说明

### 最低支持版本
- Android 8.0 (API 26)
- 推荐 Android 10+ (API 29) 以获得最佳体验

### 权限说明
- `INTERNET` - 网络访问
- `ACCESS_NETWORK_STATE` - 网络状态检测
- `FOREGROUND_SERVICE` - 后台下载
- `POST_NOTIFICATIONS` (Android 13+) - 下载通知

## 🤝 贡献指南

欢迎提交 Issue 和 Pull Request！

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 创建 Pull Request

## 📄 许可证

本项目采用 MIT 许可证 - 详见 [LICENSE](LICENSE) 文件

---

<p align="center">
  使用 SafeBrowser，享受安全、快速的移动浏览体验 🚀
</p>
