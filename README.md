# BYD 真实续航估算

比亚迪原车的续航里程显示计算，自我感觉不准，搓一个app来读取电量和启动里程进行预估真实可用里程，需要开启车机ADB权限。
已在秦L EV车机上验证车辆数据读取。控制器版本23.1.124，理论所有23控制器的车型都可以使用，其他车型未经测试。
不同车型和系统版本的私有接口、返回值语义及权限可能不同，不能据此保证所有 DiLink 设备兼容。

面向比亚迪 DiLink 的 Android 应用，通过本机无线 ADB 读取车辆 SOC、原车续航和本次启动累计里程，学习实际行驶效率并估算剩余可行驶距离。界面使用 Jetpack Compose 和 Material 3。

## 安装与使用

在本仓库 Releases 下载 APK 并安装。车机需要开启无线 ADB，默认连接 `127.0.0.1:5555`，首次连接需在车机上允许 RSA 调试授权。打开应用后自动采样。

- 设置学习区间：1%–10%，默认 5%。较小区间容易受 SOC 取整和短时波动影响。
- 设置预留电量：预测距离以剩余电量下降到预留值为终点。
- 填写电池包容量（kWh）：用于估算本次行程电耗，支持小数；留空则不显示有效电耗值。
- 允许悬浮窗后，按 Home 离开应用可查看预测距离；设置中可控制开机自动采样。
- 当前区间进度持续显示，首个有效区间完成后首次学习进度隐藏。

首次有效学习完成前显示“学习中”。预测反映已采集工况，不代表车辆保证可行驶的距离。

## 实现原理

详见 [车辆读取与计算原理](docs/implementation.md)。原车续航仅用于对照，预测不以它为基准；没有实时功率接口，也没有直接测量电池剩余 kWh。

## 构建

需要 JDK 21、Gradle 9.6.0、Android SDK Platform 37。安装所需 SDK 后，在本地 `local.properties` 中配置 `sdk.dir`，或使用 Android Studio 的 SDK 配置。项目使用 AGP 9.5.0，最低 Android 8.0（API 26）。

```powershell
gradle assembleDebug
```

APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。源码使用本机构建环境生成的 debug 签名；Release 附件是当前车机测试使用的 debug APK，沿用维护者已有签名，私钥不包含在仓库中。自行构建的 APK 通常不能覆盖安装维护者签名的版本。卸载会删除应用数据。

## 计算测试

在仓库根目录运行：

```powershell
javac -encoding UTF-8 -d work/tests app/src/main/java/dev/encore/bydspeed/RangeEstimator.java app/src/main/java/dev/encore/bydspeed/TripConsumption.java tests/RangeEstimatorTest.java tests/IntervalTest.java tests/TripConsumptionTest.java
java -cp work/tests RangeEstimatorTest
java -cp work/tests IntervalTest
java -cp work/tests TripConsumptionTest
```

## 代码结构

| 文件 | 职责 |
|---|---|
| `AdbClient.java` | ADB 协议、RSA 认证和 shell 通道 |
| `DiagnosticRunner.java` | 启动 shell 采样进程、管理 ADB 密钥 |
| `VehicleProbe.java` | 反射调用车机 SDK、输出 JSON |
| `RangeService.java` | 后台采样、重连、历史保存与显示平滑 |
| `RangeEstimator.java` | 区间学习与剩余距离估算 |
| `TripConsumption.java` | 已采集行程的电耗估算 |
| `RangeDashboard.kt` / `RangeSettings.kt` | 主界面与设置 |
| `RangeOverlay.java` / `BootReceiver.java` | 悬浮窗与开机启动 |
