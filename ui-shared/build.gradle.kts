// 共享 UI 模块：commonMain 平台中立，Android / 桌面共用，iOS 走 framework。
@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

compose.resources {
    // 必须显式指定：默认会用 Gradle 项目名拼，本项目名是中文。
    packageOfResClass = "com.haooz.chedule.uishared.resources"
    // :androidApp 直接引用 Res，internal 会报无法访问。
    publicResClass = true
}

// 课程模型含 List/Map，默认会被判成不稳定，卡片在自身动画期间无法跳过重组。
composeCompiler {
    stabilityConfigurationFiles.set(
        listOf(project.layout.projectDirectory.file("compose-stability.conf"))
    )
}

// iOS 默认关闭（-Pnexio.ios=true 开启）。
val enableIos = (project.findProperty("nexio.ios") as? String)?.toBoolean() ?: false

// ── Rust 像素算子（iOS） ────────────────────────────────────────────────────

val rustCrateDir = rootProject.layout.projectDirectory.dir("native/nexio-native")
val rustCargoBinary: String? = sequenceOf(
    System.getenv("CARGO_HOME")?.let { File(it, "bin/cargo") },
    File(System.getProperty("user.home"), ".cargo/bin/cargo"),
).filterNotNull().firstOrNull { it.canExecute() }?.absolutePath

val rustIosTargets = mapOf(
    "iosArm64" to "aarch64-apple-ios",
    "iosSimulatorArm64" to "aarch64-apple-ios-sim",
)
val rustIosTasks = rustIosTargets.mapValues { (_, rustTarget) ->
    tasks.register<Exec>(
        "buildRustIos" + rustTarget.split('-').joinToString("") { it.replaceFirstChar(Char::uppercaseChar) },
    ) {
        group = "rust"
        description = "cargo 编译 libnexio_native.a（$rustTarget）"
        workingDir = rustCrateDir.asFile
        inputs.dir(rustCrateDir.dir("src"))
        inputs.file(rustCrateDir.file("Cargo.toml"))
        outputs.file(rustCrateDir.file("target/$rustTarget/release/libnexio_native.a"))
        commandLine(
            rustCargoBinary ?: error("缺少 cargo，无法编译 iOS 端 Rust 像素算子"),
            "build", "--release", "--target", rustTarget,
        )
    }
}
if (enableIos) {
    tasks.matching { it.name.startsWith("link") && it.name.contains("Ios") }.configureEach {
        dependsOn(rustIosTasks.values)
    }
}

kotlin {
    // 桌面 / iOS / 鸿蒙共用 Skiko 后端；Android 单独使用 androidMain。
    applyDefaultHierarchyTemplate {
        common {
            group("skiko") {
                withJvm()
                if (enableIos) withIos()
            }
        }
    }

    android {
        namespace = "com.haooz.chedule.uishared"
        // Compose 1.13 的 AAR 元数据要求 compileSdk ≥ 37.1
        compileSdk {
            version = release(37) {
                minorApiLevel = 1
            }
        }
        minSdk = 26
        // CMP 1.8+ 的 androidLibrary 必须显式开资源。
        androidResources.enable = true
        // commonTest 存在但没开 host test，AGP 会告警；开了才能在 JVM 上跑 common 测试。
        withHostTest {}
    }
    jvm()

    if (enableIos) {
        listOf(
            iosArm64() to "aarch64-apple-ios",
            iosSimulatorArm64() to "aarch64-apple-ios-sim",
        ).forEach { (target, rustTarget) ->
            target.binaries.framework {
                baseName = "NexioShared"
                isStatic = true
            }
            target.compilations.getByName("main").cinterops.create("nexio") {
                // def 与头文件一起放在 crate 目录：core / ui-shared / 鸿蒙三处 cinterop
                // 引用同一份，`staticLibraries` 里的库名不会各写各的。
                definitionFile = rustCrateDir.file("nexio.def").asFile
                includeDirs(rustCrateDir.dir("include").asFile)
                extraOpts(
                    "-libraryPath",
                    rustCrateDir.dir("target/$rustTarget/release").asFile.absolutePath,
                )
            }
        }
    }

    sourceSets {
        // 鸿蒙构建通过 srcDir 编这里，保持同一模块以维持 internal 可见性。
        commonMain {
            kotlin.srcDir("src/portable/kotlin")
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }

        // shader 冒烟测试需要 Skia 的运行时编译器。
        jvmTest.dependencies {
            implementation(libs.compose.ui)
            implementation(libs.compose.foundation)
        }

        commonMain.dependencies {
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            // Res / painterResource 被 :androidApp 直接引用，必须 api。
            api(libs.compose.components.resources)
            implementation(libs.compottie)
            api(libs.softglass)
            api(libs.nexioui)
            api(project(":core"))
            implementation(libs.materialKolor.utilities)

            // 仅关于页的纹理模糊使用；排除整套 miuix-ui。
            // catalog 依赖不可变，需 copy() 后才能追加 exclude。
            implementation(libs.miuix.blur.get().copy()) {
                exclude(group = "top.yukonga.miuix.kmp", module = "miuix-ui")
            }
            implementation(libs.jetbrains.lifecycle.viewmodel)
            implementation(libs.jetbrains.lifecycle.viewmodel.compose)
        }
    }
}

// Android 分享卡片读取 :androidApp 的 assets 版本，composeResources 这份只给 iOS / 鸿蒙。
tasks.configureEach {
    if (name == "copyAndroidMainComposeResourcesToAndroidAssets") {
        doLast {
            outputs.files.files.forEach { dir ->
                dir.resolve(
                    "composeResources/com.haooz.chedule.uishared.resources/drawable/share_card_template.png",
                ).delete()
            }
        }
    }
}

// skiko 用 System.load 加载本地库；JDK 24+ 不带这个开关会打 restricted method 警告。
tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}
