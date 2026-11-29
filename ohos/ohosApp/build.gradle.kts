// 鸿蒙端构建（独立于根构建）。版本线 CPF-KMP-CMP 1.2.0 批次：
// Kotlin 2.2.21-1.2.0-04 / Compose 1.9.2-1.2.0-08 / Skiko 0.9.22.2-1.2.0-10（由 compose 传递）。
// 三者必须与 ArkTS 侧 HAR 同步升降，不一致运行时黑屏。

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    // 2.2.1-1.1.0-01 是唯一发布了 ohos 变体的线；主构建的 2.3.2 没有。
    alias(libs.plugins.sqldelight)
}

sqldelight {
    // 必须关：默认会给 native 产物加 -lsqlite3，鸿蒙 sysroot 里没有 sqlite。
    linkSqlite.set(false)
    databases {
        create("NexioDatabase") {
            packageName.set("com.haooz.chedule.data.db")
            // 直接指向 :core 的 .sq，不复制
            srcDirs.setFrom(rootProject.file("../core/src/commonMain/sqldelight"))
            // 鸿蒙线没有历史基线库，迁移正确性由主构建的 verifyMigrations 守
            verifyMigrations.set(false)
        }
    }
}

// 上游 C++ 宿主胶水（编法见 third_party/compose_arkui_utils/build.sh）
val arkuiUtilsLib = rootProject.file("third_party/compose_arkui_utils/lib/arm64-v8a/libcompose_arkui_utils.a")
require(arkuiUtilsLib.isFile) {
    "缺少 $arkuiUtilsLib —— 先跑 ohos/third_party/compose_arkui_utils/build.sh arm64-v8a"
}

// ── Rust 像素算子（鸿蒙） ────────────────────────────────────────────────
// 与 Android / iOS / 桌面同一份 crate；编成 aarch64-unknown-linux-ohos 静态库后经 cinterop 链接。
val rustCrateDir = rootProject.file("../native/nexio-native")
val rustCargoBinary: String? = sequenceOf(
    System.getenv("CARGO_HOME")?.let { File(it, "bin/cargo") },
    File(System.getProperty("user.home"), ".cargo/bin/cargo"),
).filterNotNull().firstOrNull { it.canExecute() }?.absolutePath

val ohosNativeSdk: File? = sequenceOf(
    System.getenv("DEVECO_SDK_HOME")?.let { File(it, "default/openharmony/native") },
    System.getenv("OHOS_NDK_HOME")?.let { File(it) },
    File("/Applications/DevEco-Studio.app/Contents/sdk/default/openharmony/native"),
    File(System.getProperty("user.home"), "Library/Huawei/Sdk/openharmony/native"),
).filterNotNull().firstOrNull { File(it, "llvm/bin/aarch64-unknown-linux-ohos-clang").isFile }

val rustOhosTarget = "aarch64-unknown-linux-ohos"
val rustOhosLibDir = File(rustCrateDir, "target/$rustOhosTarget/release")

val buildRustOhos = tasks.register<Exec>("buildRustOhos") {
    group = "rust"
    description = "cargo 编译 libnexio_native.a（$rustOhosTarget）"
    workingDir = rustCrateDir
    inputs.dir(File(rustCrateDir, "src"))
    inputs.file(File(rustCrateDir, "Cargo.toml"))
    outputs.file(File(rustOhosLibDir, "libnexio_native.a"))
    val sdk = ohosNativeSdk
        ?: error("缺少 OHOS 原生工具链：设置 DEVECO_SDK_HOME，或安装 DevEco Studio")
    val clang = File(sdk, "llvm/bin/aarch64-unknown-linux-ohos-clang")
    environment("CARGO_TARGET_AARCH64_UNKNOWN_LINUX_OHOS_LINKER", clang.absolutePath)
    environment("CC_aarch64_unknown_linux_ohos", clang.absolutePath)
    commandLine(
        rustCargoBinary ?: error("缺少 cargo，无法编译鸿蒙端 Rust 像素算子"),
        "build", "--release", "--lib", "--target", rustOhosTarget,
    )
}

// 生成类必须与主构建同名同包，资源目录也指向 ui-shared 那一份。
compose.resources {
    packageOfResClass = "com.haooz.chedule.uishared.resources"
    publicResClass = true
    customDirectory("commonMain", provider { layout.projectDirectory.dir("../../ui-shared/src/commonMain/composeResources") })
}

kotlin {
    // 不能声明 jvm()：适配版只发布 AndroidJVM 与 native 变体，加 jvm 会去要 ui-desktop。

    // 真机与 Apple Silicon 上的模拟器都是 arm64
    ohosArm64 {
        binaries {
            sharedLib {
                baseName = "nexioohos"
                // 与上游 compose_arkui_utils.def 一致：静态库引用到的系统库
                linkerOpts(
                    "-limage_source", "-lpixelmap", "-lpixelmap_ndk.z", "-lnative_buffer",
                    "-ldeviceinfo_ndk.z", "-lhiappevent_ndk.z", "-lnative_drawing", "-lnative_window",
                    // OhosAssetReader 读 rawfile 用的 `OH_ResourceManager_*`
                    "-lrawfile.z",
                    // `OH_ResourceManager_GetMediaData` 只在 libohresmgr.so；缺这条时 GOT 槽留脏值，
                    // 首次调用跳到链接期地址（SIGSEGV，pc 落在 .plt）。
                    "-lohresmgr"
                )
                // sqlite3 静态库：只给 `-L`，native-driver 的 cinterop 自带 -lsqlite3，重复会 duplicate symbol
                linkerOpts(
                    "-L${rootProject.file("third_party/sqlite/lib/arm64-v8a").absolutePath}"
                )
                // libskikobridge 进 DT_NEEDED：compose_arkui_utils 的 C++ 通过 GOT 调 skikobridge_*
                linkerOpts(
                    "-L${rootProject.file("third_party/compose_arkui_utils/skikobridge/lib/arm64-v8a").absolutePath}",
                    "-lskikobridge"
                )
                // Rust 静态库（与 Android / iOS / 桌面同一份 crate）
                linkerOpts("-L${rustOhosLibDir.absolutePath}", "-lnexio_native")
                // Rust std 依赖的系统库
                linkerOpts("-ldl", "-lpthread", "-lm")
                // 诊断开关，平时关：打开后未定义符号在加载期就报名字，但只要还剩一个 App 就起不来。
                // linkerOpts("-z", "now")
            }
        }

        compilations.getByName("main").cinterops.create("nexio") {
            defFile = rootProject.file("../ui-shared/src/nativeInterop/cinterop/nexio.def")
            includeDirs(File(rustCrateDir, "include"))
            extraOpts("-libraryPath", rustOhosLibDir.absolutePath)
        }
    }

    sourceSets {
        // ohos 分组不在默认层级模板里，手工建
        val ohosMain by creating { dependsOn(commonMain.get()) }
        ohosArm64Main { dependsOn(ohosMain) }

        // C ABI 转发层必须编进本模块：库 klib 里的 @CName 不算导出根，会被 DCE 掉。
        ohosMain.kotlin.srcDir(rootProject.file("third_party/compose_export/commonMain"))
        ohosMain.kotlin.srcDir(rootProject.file("third_party/compose_export/ohosMain"))

        // 与主构建同一份源码，这里再编一次成 ohosArm64 klib。
        // expect 进 commonMain、actual 进 ohosMain，混在一起会报同一模块内 expect/actual。
        // -Pnexio.ohos.shared=false 可临时关掉。
        if ((project.findProperty("nexio.ohos.shared") as? String)?.toBoolean() != false) {
            getByName("commonMain").kotlin.srcDir(rootProject.file("../ui-shared/src/portable/kotlin"))
            getByName("commonMain").kotlin.srcDir(rootProject.file("../ui-shared/src/commonMain/kotlin"))
            getByName("commonMain").kotlin.srcDir(rootProject.file("../core/src/commonMain/kotlin"))
            // 课程色板要 Hct 换算；上游 materialkolor 没有 ohos 变体，取 vendored 源码
            getByName("commonMain").kotlin.srcDir(
                rootProject.file("third_party/miuix-vendor/commonMain/com/materialkolor/hct"),
            )
            getByName("commonMain").kotlin.srcDir(
                rootProject.file("third_party/miuix-vendor/commonMain/com/materialkolor/utils"),
            )
            // 关于页的纹理模糊：上游 miuix-blur 只有 android 变体，vendored 源码 + 自带 ohos actual
            getByName("commonMain").kotlin.srcDir(
                rootProject.file("third_party/miuix-vendor/commonMain/top"),
            )
            ohosMain.kotlin.srcDir(rootProject.file("third_party/miuix-vendor/ohosMain"))
            // 访问密钥：与 core/build.gradle.kts 同一套二选一规则
            val accessKeySecret = rootProject.file("../core/src/accessKeySecret/kotlin")
            getByName("commonMain").kotlin.srcDir(
                if (accessKeySecret.exists()) accessKeySecret else rootProject.file("../core/src/accessKeyFallback/kotlin"),
            )
            // 柔光玻璃的 Skiko 后端（与桌面 / iOS 同一份 actual），鸿蒙也走 Skia
            ohosMain.kotlin.srcDir(rootProject.file("../ui-shared/src/skikoMain/kotlin"))
            // 需要被共享代码看见的平台实现只能进 commonMain 源根
            getByName("commonMain").kotlin.srcDir("src/ohosSharedCommon/kotlin")
            ohosMain.kotlin.srcDir("src/ohosSharedCore/kotlin")
        }

        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            // 共享页面用的 Res / painterResource
            api(compose.components.resources)
            // 版本都取 1.2.0 批次里发布了 ohos 变体的那条线，写上游版本会解析失败
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.native.driver)
            // 液态玻璃的 ohos 变体（玻璃在鸿蒙上降级为纯色，API 面与 Android 一致）
            api(project(":sharedBackdrop"))
            // NexioUI 通用控件与图标（ohos 变体复用 skikoMain）
            api(project(":nexioui"))
        }
    }

    // 转发层要 opt-in 的内部 API。必须挂在源集上：languageSettings 只对编译该源集自身生效。
    sourceSets.getByName("ohosMain").languageSettings.apply {
        optIn("androidx.compose.ui.InternalComposeUiApi")
        optIn("androidx.compose.ui.annotation.InternalComposeApi")
        optIn("kotlin.experimental.ExperimentalNativeApi")
        optIn("kotlinx.cinterop.ExperimentalForeignApi")
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile>().configureEach {
    // cinterop 引用的静态库与最终链接都来自这个任务
    dependsOn(buildRustOhos)
    compilerOptions.freeCompilerArgs.addAll(
        // kotlinx-datetime 0.7.x 把 Clock/Instant 挪进了 kotlin.time（实验 API）
        "-opt-in=kotlin.time.ExperimentalTime",
        "-opt-in=androidx.compose.ui.InternalComposeUiApi",
        "-opt-in=androidx.compose.ui.annotation.InternalComposeApi",
        "-opt-in=kotlin.experimental.ExperimentalNativeApi",
        "-opt-in=kotlinx.cinterop.ExperimentalForeignApi",
        // vendored miuix-blur 用了 Kotlin 2.2 的 context parameters
        "-Xcontext-parameters",
        // 静态库整包塞进 .so；只能走编译任务，NativeBinary.freeCompilerArgs 不生效。
        "-include-binary", arkuiUtilsLib.absolutePath
    )
}

tasks.matching { it.name.startsWith("cinterop") }.configureEach {
    dependsOn(buildRustOhos)
}

// compose resources → HAP rawfile：路径必须带 package 一层，少一层打开页面即闪退。
// hvigor 只认 harmonyApp/entry/src/main/resources/rawfile，所以由 Gradle 拷。
val syncComposeResources = tasks.register<Copy>("syncComposeResourcesToHarmony") {
    group = "compose resources"
    description = "把 compose resources 拷进 HAP 的 rawfile（带 package 目录层）"
    dependsOn("prepareComposeResourcesTaskForCommonMain")
    from(layout.buildDirectory.dir("generated/compose/resourceGenerator/preparedResources/commonMain/composeResources")) {
        into("com.haooz.chedule.uishared.resources")
    }
    into(rootProject.file("../harmonyApp/entry/src/main/resources/rawfile/composeResources"))
}

// 产物同步：Kotlin 编出来的 .so 交给 ArkTS 宿主，谁生成谁负责搬。
// debug / release 各一个：宿主只有一个 libs 路径，所以出哪个包必须先链哪个变体。
val publishToHarmonyApp by tasks.registering(Copy::class) {
    from(layout.buildDirectory.dir("bin/ohosArm64/debugShared")) {
        include("libnexioohos.so")
    }
    into(rootProject.file("../harmonyApp/entry/libs/arm64-v8a"))
}

tasks.matching { it.name == "linkDebugSharedOhosArm64" }.configureEach {
    finalizedBy(publishToHarmonyApp)
}

val publishReleaseToHarmonyApp by tasks.registering(Copy::class) {
    from(layout.buildDirectory.dir("bin/ohosArm64/releaseShared")) {
        include("libnexioohos.so")
    }
    into(rootProject.file("../harmonyApp/entry/libs/arm64-v8a"))
    // 永远执行：两边链接都可能 UP-TO-DATE，靠增量判断会在「调试/发布来回切」时留下另一变体的库。
    // 包内体积不受影响 —— 符号表由 hvigor 打包时自己 strip（实测入库 84.6MB → 包内 61.9MB）。
    outputs.upToDateWhen { false }
}

tasks.matching { it.name == "linkReleaseSharedOhosArm64" }.configureEach {
    finalizedBy(publishReleaseToHarmonyApp)
}

// 链接完顺手把 compose resources 也搬过去（与变体无关）
publishToHarmonyApp.configure {
    finalizedBy(syncComposeResources)
}
publishReleaseToHarmonyApp.configure {
    finalizedBy(syncComposeResources)
}
