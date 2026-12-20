# 缓购 · PauseCart 2.0

打开购物应用时，先给自己几秒钟。可以把想买的东西记下来，也可以继续逛。

**[下载 Android 安装包](https://github.com/Aurora-Lucas365/PauseCart/releases/download/v2.0.0/PauseCart-2.0.0.apk)**　·　[版本与校验文件](https://github.com/Aurora-Lucas365/PauseCart/releases/tag/v2.0.0)　·　[安装与使用](docs/GUIDE.md)

Android 8.0 起 · 无需 Root · 无账号、广告或互联网权限

<p>
  <img src="docs/images/remind.png" alt="缓购首页和系统开关入口" width="235" />
  <img src="docs/images/entry.png" alt="在单独的模拟购物应用上显示提醒" width="235" />
  <img src="docs/images/list.png" alt="冷静清单示例" width="235" />
</p>

Android 15 模拟器截图。中间为独立测试应用，商品为示例数据。

## 只在打开时提醒

- **选平台**　淘宝、京东、拼多多标准版可分别开关。进入选中的应用后出现提醒，切走后收起。
- **随时暂停**　在首页点「添加到系统下拉面板」，用「缓购提醒」快捷开关暂停或恢复。
- **少打扰**　每次访问只提醒一次。离开满 30 秒再进算新一次，也可单独给某个平台放行 15 分钟。
- **记下来**　手动输入或分享商品文字，等 1、24 或 72 小时再决定。可选到期通知。

2.0 移除了试验性的结算页和订单金额识别。使用旧版的朋友可直接覆盖安装，原来选择下单前提醒的平台会自动改为打开时提醒。请勿先卸载，以免丢失清单。

## 首次开启

选择购物应用后，按提示在系统无障碍设置中开启「缓购 · 购物提醒」。仅使用清单无需授权。系统授予服务读取窗口的能力，缓购通过前台窗口与包名判断应用切换，不扫描页面文字，不自动点击或付款。

缓购使用 Android 提供的无障碍窗口和快捷设置入口，作为普通 APK 安装。部分系统的后台限制、分身或多窗口可能影响提醒。荣耀 400 / MagicOS 10 和真实购物应用仍待实机验证。

[权限与隐私](PRIVACY.md) · [兼容性](docs/COMPATIBILITY.md) · [测试记录](docs/VALIDATION.md) · [更新记录](CHANGELOG.md) · [开发指南](docs/DEVELOPMENT.md) · [反馈](https://github.com/Aurora-Lucas365/PauseCart/issues)

[MIT License](LICENSE) · [依赖许可](licenses/Apache-2.0.txt)
