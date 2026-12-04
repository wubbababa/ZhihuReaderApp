# 知乎 PC 阅读版 (ZhihuReaderApp)

一个轻量级 Android WebView 应用：使用 **PC 桌面端 Chrome User-Agent** 访问知乎网页版，并通过注入响应式 Viewport 与 CSS/JS 脚本，将原本面向宽屏桌面设计的知乎页面优化为适合手机单手阅读的流式排版。

## 核心特性

1. **PC 浏览器 UA 伪装**：默认配置 Windows Chrome 桌面端 UA，绕过知乎移动端网页的强制跳转 App 限制与折叠截断。
2. **手机端排版自适应优化**：
   - 自动注入 `viewport` meta，解决桌面端页面在手机上整体缩放过小的问题。
   - 隐藏右侧边栏、信息流广告与冗余悬浮按钮。
   - 将固定宽度主容器（`1000px`）重排为 `100%` 流式布局，优化正文字号与行高。
   - 限制图片、视频、代码块与表格最大宽度，避免页面左右滑动溢出。
3. **防跳转拦截与弹窗处理**：
   - 拦截 `zhihu://` 和 `intent://` 协议，防止频繁提示拉起知乎客户端。
   - 页面首次加载时自动关闭强制登录遮罩弹窗，保留手动点击登录的能力。
4. **底部快捷工具栏**：支持后退、前进、回首页、下拉/按钮刷新，以及一键开关「排版优化」。

## 使用方式

1. 使用 **Android Studio**（推荐 Hedgehog / Iguana / Jellyfish 或更新版本）打开解压后的 `ZhihuReaderApp` 目录。
2. 等待 Gradle Sync 完成。
3. 连接 Android 手机或启动模拟器，点击 **Run** 编译安装即可。

## 自动编译与 Release

推送到 `main` 分支或推送 `v*` tag 时，GitHub Actions（`.github/workflows/android-release.yml`）会自动用 JDK 17 + Gradle 8.7 编译 release APK，并上传到 GitHub Release（`v1.0`，tag 推送时用对应 tag 名）。

注意：本项目没有配置正式签名，CI 产出的 APK 为 Gradle 默认的 release 产物；如需上架或分发，请自行配置签名。
