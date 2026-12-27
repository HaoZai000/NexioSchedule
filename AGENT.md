# AGENT.md — 工程实现与协作约定

面向开发者与 AI 代理：模块划分、构建方式、编码红线、已知坑。功能说明见 [README.md](README.md)。

## 1. 工程结构

主构建 **4 个 Gradle 模块**，另有 2 套独立构建（iOS、鸿蒙）。

| 目录 | 职责 |
|---|---|
| `androidApp/` | Android 宿主：Single Activity、小部件、课程提醒、Shizuku、穿戴同步、本地 MCP 服务 |
| `ui-shared/` | 共享 UI：页面、组件、主题、动效、天气、AI 教务导入、i18n（android + jvm + ios） |
| `core/` | 共享数据层：SQLDelight 表、仓库、备份编解码、节假日、WebDAV、平台接口 |
| `desktopApp/` | 桌面宿主（Compose Desktop / JVM），只有 3 个文件：窗口、JNA 原生能力、`ViewModelStoreOwner` |
| `native/` | Rust 算子 `libnexio_native`：像素金字塔、模糊、行拷贝、原始像素缓存、顶栏主色、AI 信封加密；Android 走 JNI，其余走 C ABI |
| `iosApp/` | iOS 宿主（Xcode 工程）+ CourseWidget |
| `ohos/` | 鸿蒙宿主（独立 Gradle 构建，见 §3.4） |
| `docs/` | 官网静态页（index / license / privacy）+ 截图素材 |

依赖单向：`androidApp / desktopApp / iosApp / ohos → ui-shared → core`，没有任何反向边。**宿主只做装配**，页面在 `ui-shared`，数据在 `core`。

包结构：`core` 按 `data/{ai,appearance,backup,campus,holiday,mcp,model,platform,repo,school,storage,util}` 分；`ui-shared` 按 `ui/{activities,ai,basic,components,data,effects,glass,navigation,screens,theme,utils,web}` + `viewmodel/` + `i18n/` + `weather/` 分。

## 2. 依赖与版本

### 2.1 版本只有一处来源

所有版本写在 `gradle/libs.versions.toml`，构建脚本只引用 `libs.*`。不要在 `build.gradle.kts` 里写死版本号，也不要为了绕过冲突去 `force` 单个模块。

### 2.2 两个独立库：SoftGlass 与 NexioUI

柔光玻璃（`softglass`）与控件库（`nexioui`）是独立仓库，不在本仓库内。`settings.gradle.kts` 的 `includeLocalBuild()` 会在同级目录存在源码时自动切到复合构建，否则回落 JitPack 制品。**AGP 版本必须与这两个库一致**，否则复合构建因插件冲突直接失败。**改了库源码要发库新版并同步 `libs.versions.toml`**：本地复合构建看不到版本差异，但 CI / 无本地源码的机器会落回 JitPack 旧制品。

### 2.3 关键版本

以 `libs.versions.toml` 为准，下表只用于快速对照：

| 层 | 版本 |
|---|---|
| Kotlin / AGP / Gradle | `2.5.0` / `9.5.3` / `9.9.3` |
| Compose Multiplatform | `1.13.0` |
| Android Compose BOM / Material3 | `2026.12.00` / `1.5.0` |
| NexioUI / SoftGlass | `0.1.13` / `0.1.11` |
| SQLDelight | `2.4.1` |
| kotlinx-serialization / datetime / Gson | `1.13.0` / `0.8.0` / `2.15.0` |
| OkHttp（仅 androidMain） | `5.5.1` |
| Shizuku | `13.1.5` |
| Android SDK compile / target / min | `37.1` / `37` / `26` |

### 2.4 两条硬约束

- **kotlinx-datetime 全应用只能有一个版本**：不同版本的 `LocalDate` 是不同类，链接期必炸。根 `build.gradle.kts` 用 `resolutionStrategy.force` 锁死；鸿蒙独立构建用定制版，不走这里。
- **不要引 Ktor**：会带进自己的 coroutines / datetime 版本，直接破坏上一条。网络统一走 `HttpService` 门面（Android = OkHttp，JVM = `HttpURLConnection`，iOS = `NSURLSession`）。

## 3. 构建

### 3.1 前置条件

| 依赖 | 缺失后果 |
|---|---|
| JDK 25 | foojay 会尝试自动下载；下不到就在配置阶段失败 |
| Android SDK 37 | 配置阶段失败 |
| Rust + `cargo-ndk` + Android NDK | **`preBuild` 抛异常，Android 完全编不了** |

Rust 是硬门槛：`androidApp/build.gradle.kts` 在缺工具链时把 `buildRustJniLibs` 置为 disabled 并在 `preBuild` 抛异常。源码在 `native/nexio-native/`，产物只写构建目录，不落源码树。

### 3.2 常用命令

```bash
./gradlew :androidApp:assembleDebug          # 调试包
./gradlew :androidApp:minifyReleaseWithR8    # Release（含 R8 压缩与混淆）
./gradlew :desktopApp:compileKotlinJvm       # 桌面端
./gradlew :ui-shared:compileKotlinJvm        # 改过 ui-shared / core 后先过这条

cd native/nexio-native && cargo test         # 算子单测（host 目标，不碰 NDK）
cd native/nexio-native && cargo bench --bench ops   # 算子基线，改算法前后各跑一次
```

### 3.3 门禁清单

```bash
./gradlew checkKmpPurity checkMirroredDrawables \
  :core:jvmTest :ui-shared:check \
  :desktopApp:compileKotlinJvm :androidApp:assembleDebug
```

| 任务 | 检查什么 |
|---|---|
| `checkKmpPurity` | `commonMain` / `skikoMain` 里有没有 JVM 专有 API（见 §4.1） |
| `checkMirroredDrawables` | `composeResources/drawable` 与 `androidApp/res/drawable` 的手绘 vector 有没有漂移 |
| `:core:jvmTest` | 数据层回归：真 Gson 对拍编解码、真 SQLite 验行表 |
| `:ui-shared:check` | Compose 编译 + shader 冒烟（需 Skia 运行时编译器） |

前两条已挂到子项目的 `check`，`./gradlew check` 会自动带上。

### 3.4 iOS 与鸿蒙

**iOS 默认不参与构建**，要显式打开：`./gradlew -Pnexio.ios=true :ui-shared:linkDebugFrameworkIosSimulatorArm64`。打开后会给 `core` 编 `applesysctl` 与 `nexio` 两个 cinterop，给 `ui-shared` 编 `libnexio_native.a`（link 任务自动依赖）。`nexio.def` 放在 crate 目录，core / ui-shared / 鸿蒙三处引用同一份。

**鸿蒙是另一套 Gradle 构建**（`ohos/gradlew`），不参与主构建。它用 `srcDir` 直接编 `ui-shared/src/portable/kotlin`，因此能访问 `internal` 成员 —— 那段代码放 `portable` 而非 `commonMain` 就是这个原因。

## 4. 编码约定

### 4.1 commonMain 不许出现 JVM 专有 API

`commonMain` 能编过不等于 iOS 能编过，`checkKmpPurity` 会拦下这些：

| 禁用 | 改用 |
|---|---|
| `@Volatile`（无限定） | `import kotlin.concurrent.Volatile` |
| `synchronized` / `Thread` / `ThreadLocal` | copy-on-write 缓存或 `synchronizedOn`（见 §4.2）/ 协程调度器 |
| `Dispatchers.IO` | `ioDispatcher` |
| `import java.*` / `kotlin.jvm.*`（`JvmInline` 除外） | 抽 `expect/actual` |
| `System.currentTimeMillis` / `nanoTime` / `getenv` / `getProperty` / `arraycopy` | `Clock.System.now()` / 抽 `expect/actual` |
| `String.format` / `"…".format(…)` | `padStart`，或 `Float.formatOneDecimal()` |
| `String.toByteArray()` | `encodeToByteArray()` |
| `java.util.UUID` | `randomUuidV4()` |
| `java.io.*` | `ByteArray` + 下标，或抽 `expect/actual` 文件接口 |
| `::class.java` | 平台中立写法 |

规则在根 `build.gradle.kts` 的 `CheckKmpPurityTask`，扫描**跳过注释行**，KDoc 里提到这些词不会误报。

### 4.2 平台分叉只有一处

平台能力全部收在 `core/.../data/platform/Platform.kt` 的 `expect` 声明里（`synchronizedOn`、`ioDispatcher`、`compareByChineseCollator`、`showToast`、`currentDeviceInfo`、`currentSdkLevel`、`stableDeviceId`）。加新能力先想能不能在这里表达，**不要往业务代码里塞 `if (isAndroid)`**。

各平台 `actual` 的差异是有意为之：`synchronizedOn` 在 Native 用 `NSRecursiveLock` 按对象身份分发（`edit{}` 会嵌套取锁）；`ioDispatcher` 在 Native 用 `Dispatchers.Default`（`Dispatchers.IO` 在 Native 上是 internal）；`compareByChineseCollator` 在 Native 退化为码点比较，是已知降级不是 bug。

### 4.3 五语言字符串

用户可见文案一律走 `ui-shared/.../i18n/` 的 `L(zh, en, zhTw = zh, zhHk = zh, ja = en)`，不要硬编码中英文。

- 只写 `zh` + `en` 时繁台 / 繁港跟随 `zh`、日文跟随 `en`；两岸用词有差异时显式写 `zhTw` / `zhHk`；
- 英文单复数用 `Lp(zh, enOne, enOther)`；占位符按顺序替换 `%s` / `%d`，也支持 `%1$s` 与 `%%`；
- 按功能域分文件（`McpStr`、`HolidayStr`、`ReminderStr`…），新文案放进对应域，不要新建散装对象。

### 4.4 注释写「为什么」

关键实现旁边写取舍与被否决的方案，不写「获取课程列表」这种复述代码的废话。**单条注释控制在两三行内**，长决策记进提交信息或本文件，不要堆在源码里。修改行为时同步改注释 —— 注释与代码不一致比没注释更糟。

### 4.5 数据只有一份真相

单库 `nexio.db`，课程、课表、作息、设置项、键值存储全在里头。**课程行表 `CourseStorage.rows` 是唯一真相**：读失败按空表处理，界面宁可空也不能崩；写操作必须落表，不能只改内存缓存。课表行上的设置值同样以行为准，行不存在返回 `null`。schema 与迁移在 `core/src/commonMain/sqldelight/`，改表结构前先跑 `generateCommonMainNexioDatabaseSchema` 更新基线。

### 4.6 平台能力注入：Bridge 模式

`ui-shared` 不能直接碰 Android API，需要宿主能力的入口用 Bridge：**core 里放默认「不支持」的 `@Volatile var` 装配点（`McpServiceBridge` 那种形状），宿主在 `NexioApplication` 里覆盖**。这样桌面 / iOS 不用写空实现，页面也能自动降级。路由同理：`ui-shared` 定义 `AppRoute` 与 `*Route` composable，平台能力（剪贴板、系统设置等）由宿主的 `AppRouteContent` 以 lambda 注入。

### 4.7 原生加密：Rust 一份，JCA 一份

AI 信封加密只有两套实现：iOS / 鸿蒙走 Rust（`native/nexio-native/src/ai_crypto.rs`），Android / 桌面走 JVM 自带的 JCA（`core/src/jvmShared/.../AiTransport.jvmShared.kt`）。Android 虽已带 `.so`，但链 `rsa` + `aes-gcm` 要多 50KB；桌面走 Rust 还得多一层 JNA 与动态库解压 —— 都不划算。

两套是否等价不靠注释约定，靠同一组向量：`ai_crypto.rs` 的 `aes_gcm_matches_server_vector` 与 `AiCryptoSessionTest` 的「与 Rust 实现共用同一组向量」。**不要再往这加第三套。**

### 4.8 什么该进 Rust

三条同时成立才值得：**逐像素/逐字节的大数组**、**纯函数不碰平台 API**、**每帧或每次进出页面都跑**。
不够就别搬 —— FFI 边界成本、失去断点、多一套构建，都会盖过那点算力收益。课表布局、日期解析、
备份 JSON、节假日存储都留在 Kotlin（对象小、语义绑 kotlinx-datetime）；光场在 GPU 上跑，Rust 更慢；
提醒调度与 MCP 服务卡在系统 API，不在算力。

落地三条：算子配 `cargo test` + `cargo bench --bench ops`；JNI 与 C ABI 必须调同一个 `pub fn`；
业务侧留降级（`.so` 缺失、色彩类型不支持时退回原行为）。

### 4.9 卡片顺序只有一份

网格、时间轴、今日页、展开浮层叠着的卡，顺序全部来自 `ui-shared/.../ui/utils/CourseCardLayering.kt`：
`cardLayerRanksOf` 算「底 → 顶」层级喂 `zIndex`，`cardLayerDisplayComparatorBy` 取它的镜像给摊开层排版，
`pickCardRepresentative` 决定同一格折叠时露哪一张（**必须是这摞的顶层**，否则课表里看到的那张和摊开后
最前面那张是两门课，形变动画也会从用户没见过的卡上飞出去）。视图只查表，不许再写 `compareBy(...)`。
按时间顺序排的（今日页列表、并排列几何）是另一回事，可以自己排。

### 4.10 校园功能

- `core/.../data/campus` 实现共享协议。包解析看 `CampusPack`、`CampusExtension`、`CampusQueryParam`，求值看 `CampusExpr`，请求和会话看 `CampusPackRuntime`，行映射和合并看 `CampusTimetable`。
- `ui-shared/.../activities/campus` 管登录、查询和展示。用语义键和控件类型驱动界面，文案放 `CampusStr`。校名、域名、接口、字段和学期编码只进学校 JSON。
- 标准包可独立同步。独立认证组不读取标准账号或其他组的数据。配置、调试会话、来源和同步目标保持隔离。验证码只扩展通用算子和预处理，解码走 `Platform.kt`。
- 改协议时同步包仓库的文档、校验和合成样例。改表达式还要同步 `campus_expr.py` 和 `examples/expressions.json`。先发布应用支持，再分发依赖新功能的包。
- 两仓同级时运行下方命令。缺少 `CAMPUS_PACKS_DIR` 会跳过包验收。仅使用合成响应，禁止提交凭据。

```bash
export CAMPUS_PACKS_DIR="$(cd ../edu-ai-dock/campus-packs && pwd)"
./gradlew :core:jvmTest --tests '*campus.*' :ui-shared:jvmTest --tests '*campus.*'
```

### 4.11 浮层与弹层：可见性、返回手势、采样源

- **退场动画归弹层自己管**：`BlurBottomSheet` / `BlurBottomSheetTablet` / `OverlayDialog` 的 `show=false` 只是触发退场，内部 `visibleState` 要等动画播完才结束；`HostedOverlay(active)` 的 `active` 只表达调用方「要不要这一层」。`HostedOverlay` 已把子树里就地绘制弹层的可见期（`DialogLayout` 回退路径向 `NexioInlineDialogPresence` 上报，见 NexioUI `overlaydialog/`）并入放置条件 `presented = active || hasVisibleDialogs`。**不要**用 `delay(动画时长)` 延时撤层，也不要另套一层提前截断放置的可见性门。
- **预测性返回开关必须接**：所有跟随返回手势进度的组件都要读 `LocalNexioPredictiveBackEnabled`（用 `rememberUpdatedState` 取值，开关在组件存活期间切换也能生效）。开关只控制是否跟手，返回键仍由 `backState.handler` 消费并走普通退场。
- **弹窗采样源**：添加课程弹窗只采 `fullScreenBackdrop`（主界面整屏，含顶栏 / 底栏）；编辑课程 / 日程弹窗才用 `rememberCombinedBackdrop(fullScreenBackdrop, expandOverlayBackdrop)` 叠采展开浮层。`hideDialog()` 会在同帧清空 `editingCourse` / `editingAgenda`，采样来源须在弹窗打开期间锁存，避免退场 320ms 内中途切换。

## 5. 常见坑

| 坑 | 现象 | 处理 |
|---|---|---|
| Gradle 守护进程 | `./gradlew` 静默 exit 1，一行输出都没有 | 加 `--no-daemon` |
| `toolchainVersion` | 改成 21 后构建直接失败（本机只装了 JDK 25） | 别动 `gradle/gradle-daemon-jvm.properties` |
| 本机 JDK 路径 | `gradle.properties` 混进 `C:/Program Files/Java/...` | 绝对路径不进版本库，用 `JAVA_HOME` |
| JitPack 缓存 | 上游移动 release tag 后可能长期缓存旧的失败构建 | 换新 tag，或锁 commit hash |
| 中文项目名 | `compose.resources` 拿项目名拼包名会生成非法类名 | 必须显式设 `packageOfResClass`（已设，别删） |
| R8 重复定义 | `miuix` 相关类被 NexioUI 传递引入 | 已 `exclude` `miuix-ui-android` / `miuix-squircle`，别放开 |
| 手绘 vector 双份 | 改了一侧忘了另一侧 | 跑 `checkMirroredDrawables` |
| `runCatching` 当语句用 | Kotlin 2.5 起报「返回值未使用」（`RETURN_VALUE_NOT_USED`） | 改 `data.util.ignoreFailure { ... }`：语义一致，取消仍照常上抛；**别**用 `runCatching` 的结果去接 |
| `inline` 跨模块内联 | `:core` 按 toolchain 25 编、Android 宿主按 17 编，内联进低版本字节码直接编译失败 | 公共工具别标 `inline`；只在同模块内部用的才加 |
| 同一个库目录并发跑两个构建 | App 与 NexioUI/SoftGlass 单独构建会同时写同一个 `build/`，出现 `NoSuchFileException: .../classes/kotlin/jvm/main/com`、`NoClassDefFoundError` | 一次只跑一个；坏了先 `./gradlew :<module>:clean`（不要手删 `build/`） |
| `HostedOverlay(active = 弹窗show)` | 自带退场动画的弹层在 `show=false` 当帧整层停止放置，动画白播，表现成闪现消失 | `HostedOverlay` 已并入就地弹层可见期自动保持放置；别用固定 `delay` 撤层（见 §4.11） |
| 预测性返回开关漏接 | 设置里关闭「预测性返回动画」后某组件仍被手势拖动 | 组件补读 `LocalNexioPredictiveBackEnabled`（见 §4.11） |
| 弹窗玻璃采样源混用 | 添加弹窗采到展开浮层，或编辑弹窗采不到浮层底色 | 按 §4.11 区分：添加仅 `fullScreenBackdrop`，编辑叠采 `expandOverlayBackdrop` |
| `Configuration.setVisible` 废弃 | SQLDelight 2.4.1（Maven Central 最新版）的 `SqlDelightDatabase` 构造里还在调 | 只能等上游修；别为它开 `--warning-mode=none` |

## 6. 测试

| 位置 | 内容 |
|---|---|
| `core/src/commonTest` | 平台中立逻辑：模型、编解码、节假日计算 |
| `core/src/jvmTest` | 真 Gson 对拍 `ScheduleCodec`、真 SQLite 验行表、备份往返 |
| `ui-shared/src/jvmTest` | shader 冒烟、连续曲率几何对拍 |
| `androidApp/src/test` | 云端 MCP 客户端拦截器单测（不发真实请求） |
| `native/nexio-native`（`cargo test`） | 算子纯计算逻辑：模糊对拍朴素实现、缓存格式往返、主色取值与滞回 |

`core` 有 3 个测试类依赖设备字段 / `Application` 生命周期，已在 `core/build.gradle.kts` 排除：`PlatformInfoTest`、`StatsReporterPayloadTest`、`DataFetcherLogicTest`。`commonTest` 里 `::class.java`、`String.format`、`java.io.File` 一律编不过，JVM 专用测试放 `jvmTest`。

## 7. 发布

- 版本号在 `androidApp/build.gradle.kts` 的 `versionCode` / `versionName`，发版前手动改；
- 签名材料按 **Gradle property → 环境变量 → `keystore.properties`** 三级回落，都没有时 `assembleRelease` 因 `storeFile` 为空失败；
- **debug 与 release 使用同一签名**，否则覆盖安装会丢 data；
- `release` 开了 `isMinifyEnabled` + `isShrinkResources`，规则在 `androidApp/proguard-rules.pro`；
- 只打 `arm64-v8a`，Rust 算子也只有这一个 ABI。

## 8. 改代码前的检查清单

1. 改动落在正确的模块？UI 进 `ui-shared`，数据进 `core`，宿主只装配。
2. 有没有碰 `commonMain` 的 JVM 专有 API？跑 `checkKmpPurity`。
3. 新增文案走 `L()` 了吗？五种语言都合理（至少确认繁中不是简体直出）。
4. 改了数据结构？同步 `ScheduleCodec` 与 sqldelight 迁移，并**验证旧备份还能导入**。
5. 改了手绘 vector？同步 `androidApp/res`。
6. 动过弹层 / 返回手势？确认退场可见性、预测性返回开关、采样源按 §4.11 接入；动过 NexioUI / SoftGlass 源码还要同步发版并升 `libs.versions.toml`。
7. 提交前跑 §3.3 的全套门禁。
