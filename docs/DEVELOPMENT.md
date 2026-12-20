# 开发与构建

JDK 17、Android SDK Platform 35、Build Tools 35.0.0、Gradle Wrapper 8.9。Windows 使用 `gradlew.bat`。本机 SDK 路径写入未跟踪的 `local.properties` 或设置 `ANDROID_HOME`。

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
./gradlew connectedDebugAndroidTest
```

只在一次性模拟器上运行设备测试。测试会临时修改模拟器的无障碍开关，使用单独测试包作为购物应用，结束时恢复服务列表。

- `core/ShoppingRules.kt` 负责入口去重、旧设置兼容、手填价格和分享解析。
- `service/ShoppingService.kt` 核实窗口焦点和包名，确认匹配立即显示。缺失包名时合并窗口事件，100 ms 后在后台读取一次根节点包名，回主线程再次核对前台 ID。
- `service/PauseTileService.kt` 在系统面板可见时观察同一份设置和连接状态。应用内与下拉面板共用暂停开关。
- `data/` 沿用版本 1 的 Room 数据库、原偏好文件和可选 WorkManager 通知。

正式签名使用 `PAUSECART_KEYSTORE`、`PAUSECART_STORE_PASSWORD`、`PAUSECART_KEY_PASSWORD`，别名 `pausecart`。仓库的 Signed APK 工作流只在 main 手动触发。不要提交密钥、密码或将其附加到 Release。
