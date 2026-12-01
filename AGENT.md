# AGENT.md — 工程实现与协作约定

面向开发者与 AI 代理：模块划分、构建方式、编码红线、已知坑。
功能与使用说明见 [README.md](README.md)。

---

## 1. 工程结构

主构建是 **4 个 Gradle 模块**，另有 2 套独立构建（iOS、鸿蒙）。

```text
NexioSchedule/
├── androidApp/     Android 宿主（APK）：Single Activity、桌面小部件、课程提醒、Shizuku、穿戴同步、本地 MCP 服务
├── ui-shared/      共享 UI：页面、组件、主题、动效、天气、AI 教务导入、i18n（android + jvm + ios）
├── core/           共享数据层：SQLDelight 实体表、仓库、备份/导入导出编解码、节假日、WebDAV、平台接口
├── desktopApp/     桌面宿主（Compose Desktop / JVM）
├── native/         Rust 像素算子（libnexio_native）：Android 走 JNI，iOS 走 cinterop
├── iosApp/         iOS 宿主（Xcode 工程）+ CourseWidget
├── ohos/           鸿蒙宿主（独立 Gradle 构建，见 §3.4）
└── docs/           官网静态页（index / license / privacy）+ 截图素材
```

依赖方向是单向的，不要反向引入：

```text
androidApp ──┐
desktopApp ──┼──> ui-shared ──> core
iosApp ──────┤
ohos ────────┘
```

四个宿主都只依赖 `ui-shared`（`ui-shared` 再依赖 `core`），没有任何一条反向边。

| 模块 | 关键事实 |
|---|---|
| `core` | 纯数据层，**不含任何 UI**。KMP：android + jvm + iOS（默认关闭） |
| `ui-shared` | 页面与组件都在这里，**宿主只做装配**。KMP：android + jvm + iOS（默认关闭） |
| `androidApp` | 唯一的 Android 应用模块，`applicationId = com.haooz.chedule` |
| `desktopApp` | 极薄的宿主，只有 3 个文件：窗口、桌面原生能力（JNA）、`ViewModelStoreOwner` 兜底 |

包结构约定：

- `core`：`data/{model,repo,storage,backup,holiday,ai,mcp,platform,util,school,appearance}`
- `ui-shared`：`ui/{activities,screens,components,theme,navigation,glass,effects,web}` + `viewmodel/` + `i18n/` + `weather/`
- `androidApp`：`{ui,data,reminder,shizuku,widget,wearable,mcp,provider,calendar,platform,i18n}`

---

## 2. 依赖与版本

### 2.1 版本只有一处来源

**所有依赖版本写在 `gradle/libs.versions.toml`，构建脚本只引用 `libs.*`。** 不要在 `build.gradle.kts` 里写死版本号，也不要为了绕过一个冲突去 `force` 单个模块。

升级依赖时同步改两处：`libs.versions.toml` 与本文件 §2.3 的对照表。

### 2.2 两个独立库：SoftGlass 与 NexioUI

柔光玻璃与控件库是独立仓库，不在本仓库内：

| 库 | 坐标 | 说明 |
|---|---|---|
| SoftGlass | `com.github.HaoZai000.SoftGlass:softglass` | 模糊 / 折射 / 边缘光 |
| NexioUI | `com.github.HaoZai000.NexioUI:nexioui` | Switch / Card / Scaffold / TextField 等全部控件 |

`settings.gradle.kts` 里的 `includeLocalBuild()` 会在同级目录存在源码时自动切到复合构建：

```kotlin
includeLocalBuild("../softglass", "com.github.HaoZai000.SoftGlass:softglass", ":")
includeLocalBuild("../nexioui", "com.github.HaoZai000.NexioUI:nexioui", ":nexioui")
```

- 有 `../softglass/build.gradle.kts` → 编本地源码，改库即改即测；
- 没有 → 回落到 JitPack 制品。

**AGP 版本必须与这两个库一致**，否则复合构建会因为插件版本冲突直接失败。`libs.versions.toml` 里 `agp` 那行有注释标着这条约束。

### 2.3 关键版本

以 `libs.versions.toml` 为准，下表只用于快速对照：

| 层 | 选型 | 版本 |
|---|---|---|
| 语言 / 构建 | Kotlin / AGP / Gradle | `2.4.21` / `9.4.0` / `9.9.2` |
| 跨端 UI | Compose Multiplatform | `1.12.0` |
| Android Compose | BOM + Material3 | `2026.05.01` / `1.5.0-alpha19` |
| 控件库 | NexioUI | `0.1.2` |
| 柔光玻璃 | SoftGlass | `0.1.4` |
| 本地数据 | SQLDelight | `2.4.1` |
| 序列化 | kotlinx-serialization-json / kotlinx-datetime / Gson | `1.13.0` / `0.8.0` / `2.15.0` |
| 网络 | OkHttp（仅 androidMain） | `5.5.1` |
| 系统特权 | Shizuku | `13.1.5` |
| Android SDK | compile / target / min | `37` / `37` / `26` |

### 2.4 两条硬约束

- **kotlinx-datetime 全应用只能有一个版本**：不同版本的 `LocalDate` 是不同类，链接期必炸。根 `build.gradle.kts` 用 `resolutionStrategy.force` 锁死，鸿蒙独立构建用自己的定制版，不走这里。
- **Ktor 不要引**：会带进自己的 coroutines / datetime 版本，直接破坏上一条。网络统一走 `HttpService` 门面（Android = OkHttp，JVM = `HttpURLConnection`，iOS = `NSURLSession`）。

---

## 3. 构建

### 3.1 前置条件

| 依赖 | 用途 | 缺失后果 |
|---|---|---|
| JDK 25 | Gradle toolchain | foojay 会尝试自动下载；下不到就在配置阶段失败 |
| Android SDK 37 | 编译 | 配置阶段失败 |
| Rust + `cargo-ndk` + Android NDK | `libnexio_native.so` | **`preBuild` 抛异常，Android 完全编不了** |

Rust 那条是硬门槛：`androidApp/build.gradle.kts` 在缺工具链时会把 `buildRustJniLibs` 置为 disabled，并在 `preBuild` 里直接 `throw GradleException`。Rust 源码在 `native/nexio-native/`，产物写入构建目录，不落源码树。

### 3.2 常用命令

```bash
# Android 调试包
./gradlew :androidApp:assembleDebug

# Release（含 R8 压缩与混淆）
./gradlew :androidApp:minifyReleaseWithR8

# 桌面端
./gradlew :desktopApp:compileKotlinJvm
./gradlew :desktopApp:run

# 共享层快检：改过 ui-shared / core 后先过这条
./gradlew :ui-shared:compileKotlinJvm
```

### 3.3 门禁清单

提交前跑全套（已验证任务名有效）：

```bash
./gradlew checkKmpPurity checkMirroredDrawables \
  :core:jvmTest :ui-shared:check \
  :desktopApp:compileKotlinJvm :androidApp:assembleDebug
```

| 任务 | 检查什么 |
|---|---|
| `checkKmpPurity` | `core` / `ui-shared` 的 `commonMain` + `skikoMain` 里有没有 JVM 专有 API（见 §4.1） |
| `checkMirroredDrawables` | `composeResources/drawable` 与 `androidApp/res/drawable` 的手绘 vector 副本有没有漂移 |
| `:core:jvmTest` | 数据层回归，用真 Gson 对拍编解码、真 SQLite 验行表 |
| `:ui-shared:check` | Compose 编译 + shader 冒烟测试（需要 Skia 运行时编译器） |

`checkKmpPurity` 与 `checkMirroredDrawables` 已挂到各子项目的 `check` 上，`./gradlew check` 会自动带上。

### 3.4 iOS 与鸿蒙

**iOS 默认不参与构建**，要显式打开：

```bash
./gradlew -Pnexio.ios=true :ui-shared:linkDebugFrameworkIosSimulatorArm64
```

打开后会额外做两件事：给 `core` 编 `applesysctl` cinterop，给 `ui-shared` 用 `cargo build --release` 编 `libnexio_native.a`（`rustIosTasks`，link 任务自动依赖）。

**鸿蒙是另一套 Gradle 构建**，有自己的 `ohos/gradlew` 与 `settings.gradle.kts`，不参与主构建。它通过 `srcDir` 直接编 `ui-shared/src/portable/kotlin`，因此能访问 `internal` 成员 —— 这也是那段代码放在 `portable` 而不是 `commonMain` 的原因。

---

## 4. 编码约定

### 4.1 commonMain 不许出现 JVM 专有 API

`commonMain` 能编过不等于 iOS 能编过。`checkKmpPurity` 会扫描并拦下这些：

| 禁用 | 改用 |
|---|---|
| `@Volatile`（无限定） | `import kotlin.concurrent.Volatile` |
| `synchronized` | `synchronizedOn`（见 §4.2） |
| `Dispatchers.IO` | `ioDispatcher` |
| `import java.*` / `kotlin.jvm.*`（`JvmInline` 除外） | 抽 `expect/actual` |
| `System.currentTimeMillis` / `nanoTime` | `Clock.System.now()` |
| `String.format` / `"…".format(…)` | `padStart`，或 `Float.formatOneDecimal()`（`core/.../util/NumberFormat.kt`） |
| `String.toByteArray()` | `encodeToByteArray()` |
| `java.util.UUID` | `randomUuidV4()`（`core/.../data/platform/AppInfo.kt`） |
| `::class.java` | 平台中立写法 |
| `Thread` / `ThreadLocal` | 协程调度器 |

规则定义在根 `build.gradle.kts` 的 `CheckKmpPurityTask`，扫描时**跳过注释行**，所以 KDoc 里提到这些词不会误报。

### 4.2 平台分叉只有一处

所有平台能力都收在 `core/src/commonMain/kotlin/com/haooz/chedule/data/platform/Platform.kt` 的 `expect` 声明里：

```kotlin
expect fun <T> synchronizedOn(lock: Any, block: () -> T): T
expect val ioDispatcher: CoroutineDispatcher
expect fun compareByChineseCollator(a: String, b: String): Int
expect fun showToast(message: String, longDuration: Boolean = false)
expect fun currentDeviceInfo(): DeviceInfo
expect fun stableDeviceId(): String
```

加新能力先想能不能在这里表达，**不要往业务代码里塞 `if (isAndroid)`**。

各平台 `actual` 的实现差异是有意为之，改之前先读 KDoc：

- `synchronizedOn`：Android / JVM 是真监视器锁；Native 用 `NSRecursiveLock` 按对象身份分发（需要递归，`edit{}` 会嵌套取锁）。
- `ioDispatcher`：Native 用 `Dispatchers.Default`，因为 `Dispatchers.IO` 在 Native 上是 internal。
- `compareByChineseCollator`：Native 退化为码点比较，是已知降级，不是 bug。

### 4.3 五语言字符串

所有用户可见文案走 `ui-shared/.../i18n/` 下的 `L()`，**不要硬编码中英文**：

```kotlin
fun L(zh: String, en: String, zhTw: String = zh, zhHk: String = zh, ja: String = en): L10n
```

- 只写 `zh` + `en` 时，繁台 / 繁港自动跟随 `zh`，日文跟随 `en`；
- 中文有简繁差异时把 `zhTw` / `zhHk` 显式写出来（两岸用词不同，别混用）；
- 英文有单复数时用 `Lp(zh, enOne, enOther)`，按第一个数字参数是否为 1 取值；
- 占位符按顺序替换 `%s` / `%d`，也支持 `%1$s` 位置索引与 `%%` 转义。

按语言分文件组织：`McpStr`、`HolidayStr`、`ReminderStr`…… 每个文件一个功能域，新增文案放对应域里，不要新建散装对象。

### 4.4 注释是设计文档

这个项目的注释密度是刻意的：**关键实现旁边写的是「为什么这么写」，不是「这行在做什么」**。

- 改动涉及数据安全、并发、平台差异时，注释要说明取舍和被否决的方案；
- 不要批量删注释来「精简」；也不要写「获取课程列表」这种复述代码的废话；
- 修改行为时同步改注释，注释与代码不一致比没注释更糟。

### 4.5 数据只有一份真相

- 单个 SQLite 库 `nexio.db`，课程、课表、作息、设置项、键值存储全在里头；
- **课程行表是唯一真相**（`CourseStorage.rows`）：读失败按空表处理，界面宁可空也不能崩；写操作要落表，不能只改内存缓存；
- 课表行上的设置值同样以行为准，行不存在就返回 `null`，不要拿缓存兜底；
- 三端共用同一个 `SqlDriverBackend`，schema 与迁移在 `core/src/commonMain/sqldelight/`（`Schedule.sq` + `*.sqm`），加表结构前先跑 `generateCommonMainNexioDatabaseSchema` 更新基线。

### 4.6 平台能力注入：Bridge 模式

`ui-shared` 不能直接碰 Android API，需要宿主能力的入口用 Bridge：

```kotlin
// core：默认实现是「不支持」，非 Android 平台自动隐藏入口
object McpServiceBridge {
    @Volatile var supported: Boolean = false
    @Volatile var start: (String) -> Unit = {}
    @Volatile var stop: () -> Unit = {}
    @Volatile var running: Boolean = false
}

// androidApp/NexioApplication：启动时装配
McpServiceBridge.supported = true
McpServiceBridge.start = { token -> McpForegroundService.start(this) }
McpServiceBridge.stop = { McpForegroundService.stop(this) }
```

新增同类能力时照这个形状做：**core 里放默认「不支持」的 `var` 装配点，宿主在 `NexioApplication` 里覆盖**。这样桌面 / iOS 不用写空实现，页面也能自动降级。

路由同理：`ui-shared` 定义 `AppRoute` 与各 `*Route` composable，平台能力（复制到剪贴板、打开系统设置等）由宿主的 `AppRouteContent` 以 lambda 注入。

---

## 5. 常见坑

| 坑 | 现象 | 处理 |
|---|---|---|
| Gradle 守护进程 | `./gradlew` 静默 exit 1，一行输出都没有 | 本机加 `--no-daemon` |
| `toolchainVersion` | 本机实测从 25 改成 21 后构建直接失败（只装了 JDK 25，21 下不下来） | 别动 `gradle/gradle-daemon-jvm.properties` |
| 本机 JDK 路径 | `gradle.properties` 里混进 `C:/Program Files/Java/...` | 绝对路径不进版本库，用 `JAVA_HOME` |
| JitPack 缓存 | 上游移动 release tag 后，JitPack 可能长期缓存旧的失败构建 | 换新 tag，或直接锁 commit hash |
| 中文项目名 | `compose.resources` 默认拿 Gradle 项目名拼包名，会生成非法类名 | 必须显式设 `packageOfResClass`（已设，别删） |
| R8 重复定义 | `miuix` 相关类被 NexioUI 传递引入 | `androidApp` 里已 `exclude` 掉 `miuix-ui-android` / `miuix-squircle`，别放开 |
| 手绘 vector 双份 | 改了一侧忘了另一侧 | 跑 `checkMirroredDrawables` |

---

## 6. 测试

| 位置 | 内容 |
|---|---|
| `core/src/commonTest` | 平台中立逻辑：模型、编解码、节假日计算 |
| `core/src/jvmTest` | 用真 Gson 对拍 `ScheduleCodec`、真 SQLite 验课程行表、备份往返 |
| `ui-shared/src/jvmTest` | Compose 侧：shader 冒烟、连续曲率几何对拍 |
| `androidApp/src/test` | 云端 MCP 客户端的拦截器单测（不发真实请求） |

`core` 有 3 个测试类依赖设备字段 / `Application` 生命周期，Android 宿主机测试跑不了，已在 `core/build.gradle.kts` 里排除：`PlatformInfoTest`、`StatsReporterPayloadTest`、`DataFetcherLogicTest`。

**测试里最容易踩的红线**：`::class.java`、`String.format`、`java.io.File` —— 这些在 `commonTest` 里一律编不过，JVM 专用测试放 `jvmTest`。

---

## 7. 发布

- 版本号在 `androidApp/build.gradle.kts` 的 `versionCode` / `versionName`，发版前手动改；
- 签名材料按 **Gradle property → 环境变量 → `keystore.properties`** 三级回落，三者都没有时 `assembleRelease` 会因 `storeFile` 为空失败；
- **debug 与 release 使用同一签名**，否则覆盖安装会丢 data；
- `release` 开了 `isMinifyEnabled` + `isShrinkResources`，混淆规则在 `androidApp/proguard-rules.pro`；
- 只打 `arm64-v8a`（`abiFilters`），Rust 算子也只有这一个 ABI。

---

## 8. 改代码前的检查清单

1. 改动是否落在正确的模块？UI 进 `ui-shared`，数据进 `core`，宿主只装配。
2. 有没有碰 `commonMain` 的 JVM 专有 API？跑 `checkKmpPurity`。
3. 新增文案是否走了 `L()`，五种语言是否都合理（至少确认繁中不是简体直出）。
4. 改了数据结构？同步 `ScheduleCodec`（JSON 编解码）、`core/src/commonMain/sqldelight` 的迁移文件，并**验证旧备份还能导入**。
5. 改了 `composeResources` 里的手绘 vector？同步 `androidApp/res`。
6. 提交前跑 §3.3 的全套门禁。
