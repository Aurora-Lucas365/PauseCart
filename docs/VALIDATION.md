# 缓购 2.0.0 验证记录

[应用源码](https://github.com/Aurora-Lucas365/PauseCart/commit/abe3674a84536b238b5c0a3f21e1dba1accf3e04) · [构建与测试](https://github.com/Aurora-Lucas365/PauseCart/actions/runs/50626914284) · [正式签名](https://github.com/Aurora-Lucas365/PauseCart/actions/runs/50626980593)

8 项 JVM 测试通过，覆盖访问去重、平台独立放行、旧配置、冷静时间、金额与分享。Debug Lint 结果为 `0 errors, 14 warnings`，保留了依赖版本、目标 SDK 等提示。正式版构建和签名校验通过。

## 模拟器测试

| 系统 | 通过 | 按版本跳过 | 事件至添加窗口 |
| --- | ---: | ---: | ---: |
| Android 8 / API 26 | 7 | 1 | 260 ms |
| Android 13 / API 33 | 7 | 1 | 25 ms |
| Android 15 / API 35 | 8 | 0 | 13 ms |
| Android 16 / API 36 | 7 | 1 | 107 ms |

共通过 29 项设备测试。Android 8 首轮在提醒切换时由模拟器图形驱动报告 EGL_BAD_ALLOC，渲染线程中止。该环境的数据取自同一提交的独立重跑。仅在 Android 15 运行系统下拉开关操作测试，通过模拟器的 SystemUI 添加快捷开关并点击两次，核对暂停与恢复。其他三套环境跳过这一项，均检查了服务声明及绑定权限。

各版本都验证了无障碍未授权时的清单（含切换分组 5 轮）、开关快速切换、旧版下单模式兼容、独立模拟应用的进入和离开、暂停与放行、从提醒记入清单以及未选中时不显示。每个系统只记录一次独立测试应用的进入样本，从服务收到事件到添加窗口，不含系统派发前等待和屏幕绘制时间。

## 签名包检查

- 文件 `PauseCart-2.0.0.apk`，大小 6,848,565 字节，版本号 4。
- SHA-256 为 `cc8855bd24f0d2032e5fc53313ce481a51c7bb049f07b8c7d9fb554bf27f7c3d`。
- 与旧版 0.1.0-beta.1 和 0.2.0-beta.2 包名、签名证书一致。证书 SHA-256 为 `6011d9ce552aeb02ce9220153359748bbcc386512369256737c4016f38521374`。
- APK Signature Scheme v2 与 16 KB 对齐检查通过。无 INTERNET 权限，禁用自动备份和调试，正式包未包含测试页面。见 [清单与库检查](APK-inspection.json)。

## 适用范围

设备测试运行的是调试构建和模拟购物应用，未在荣耀 400 / MagicOS 10 或真实淘宝、京东、拼多多上测量延迟，未在用户手机上执行覆盖安装。签名和配置迁移分别验证。请参考[真机检查说明](TESTING.md)。
