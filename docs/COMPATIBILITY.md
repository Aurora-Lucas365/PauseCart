# 系统与平台

2.0 支持 Android 8.0 起，minSdk 26，compileSdk / targetSdk 35。普通 APK 安装，通过用户授权的系统无障碍服务及快捷设置磁贴工作，无需 Root、常驻通知或普通悬浮窗权限。

| 平台 | 标准包名 |
| --- | --- |
| 淘宝 | `com.taobao.taobao` |
| 京东 | `com.jingdong.app.mall` |
| 拼多多 | `com.xunmeng.pinduoduo` |

仅在进入所选平台时提醒。已移除结算页识别。真实三平台的具体版本仍需实机验证，未覆盖极速版、分身、工作资料或分屏。系统后台管理可能影响服务连接，应用不能强制系统持续运行。

荣耀 400 / MagicOS 10 / Android 16 旧版曾报告打开后偶发 3～5 秒延迟。2.0 去除了入口的固定等待和页面内容变化订阅，尚未在这台手机测得真实耗时。

[自动测试范围](VALIDATION.md) · [实机核对](TESTING.md)
