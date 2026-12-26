# QuietWeb Android

Android 原生 WebView 自动化模块。安装 APK 后会注册为 HTTP/HTTPS 链接处理器，并在 `127.0.0.1:17321` 提供仅本机可访问的自动化接口。

```powershell
.\gradlew.bat :app:assembleDebug
```

Agent 可在 `ego-browser` 脚本中使用 `androidBrowser.snapshot()`、`navigate(url)`、`fill(ref, value)`、`click(ref)`、`wait(ref)` 和 `text()`。页面 DOM 更新后应重新获取快照引用。
