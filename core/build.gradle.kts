// 跨平台共享数据层（KMP）。

import java.net.IDN
import java.util.zip.ZipFile
import org.gradle.api.tasks.testing.Test

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.sqldelight)
}

sqldelight {
    databases {
        create("NexioDatabase") {
            packageName.set("com.haooz.chedule.data.db")
            // 迁移基线：加新版本前先跑 generateCommonMainNexioDatabaseSchema。
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            // 迁移缺失时编译失败，避免运行时丢数据。
            verifyMigrations.set(true)
        }
    }
}

// 各端共享构建 JDK 自带的 Mozilla PSL（含私有后缀），无需联网下载或手工维护域名黑名单。
abstract class GenerateCampusSuffixes : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val database: RegularFileProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun generate() {
        val rules = sortedSetOf<String>()
        ZipFile(database.get().asFile).use { zip ->
            for (entry in zip.entries()) {
                zip.getInputStream(entry).bufferedReader().useLines { lines ->
                    // 每行首字节标识 ICANN 或私有规则。单段域由运行时统一拒绝。
                    lines.map { it.drop(1) }.filter { '.' in it }.forEach { rule ->
                        rules += IDN.toASCII(rule).lowercase()
                    }
                }
            }
        }
        check("edu.cn" in rules && "github.io" in rules && "*.ck" in rules)
        val file = output.file("CampusPublicSuffixes.kt").get().asFile
        file.bufferedWriter().use { out ->
            out.appendLine("// Mozilla Public Suffix List (https://publicsuffix.org/list/), MPL 2.0 https://mozilla.org/MPL/2.0/")
            out.appendLine("package com.haooz.chedule.data.campus")
            out.appendLine("internal val campusPublicSuffixes by lazy {")
            out.appendLine("    listOf(")
            // 控制每个字符串常量的大小，避免触发 JVM 常量池长度限制。
            for (chunk in rules.chunked(500)) {
                out.appendLine("        \"" + chunk.joinToString(" ") + "\",")
            }
            out.appendLine("    ).flatMapTo(hashSetOf()) { it.split(' ') }")
            out.appendLine("}")
        }
    }
}

val generateCampusSuffixes = tasks.register<GenerateCampusSuffixes>("generateCampusSuffixes") {
    database.set(file("${System.getProperty("java.home")}/lib/security/public_suffix_list.dat"))
    output.set(layout.buildDirectory.dir("generated/campusSuffixes"))
}

kotlin {
    compilerOptions {
        // AiClient / AiTransport 是 expect/actual class，Kotlin 仍标 Beta。
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    android {
        namespace = "com.haooz.chedule.core"
        // Compose 1.13 的 AAR 元数据要求 compileSdk ≥ 37.1
        compileSdk {
            version = release(37) {
                minorApiLevel = 1
            }
        }
        minSdk = 26
        withHostTest {}
    }
    jvm()

    // iOS 默认关闭（-Pnexio.ios=true 开启）。
    val enableIos = (project.findProperty("nexio.ios") as? String)?.toBoolean() ?: false
    if (enableIos) {
        listOf(
            iosArm64() to "aarch64-apple-ios",
            iosSimulatorArm64() to "aarch64-apple-ios-sim",
        ).forEach { (target, rustTarget) ->
            target.compilations.getByName("main") {
                cinterops.create("applesysctl") {
                    definitionFile.set(project.file("src/nativeInterop/cinterop/apple-sysctl.def"))
                    packageName = "applesysctl"
                }
                // AI 信封加密走 Rust（与鸿蒙同一份实现，见 native/nexio-native/src/ai_crypto.rs）。
                // 静态库由 :ui-shared 的 buildRustIos* 编出来，core 只声明绑定：
                // klib 里记下 -libraryPath，真正的链接发生在上层的 NexioShared framework。
                cinterops.create("nexio") {
                    definitionFile.set(rootProject.file("native/nexio-native/nexio.def"))
                    includeDirs(rootProject.file("native/nexio-native/include"))
                    extraOpts(
                        "-libraryPath",
                        rootProject.file("native/nexio-native/target/$rustTarget/release").absolutePath,
                    )
                }
            }
        }
    }

    sourceSets {
        // 密钥文件存在时用真实值，否则用仓库内的空值兜底。
        // 用 fileContents 而非 exists()，密钥增删才能让配置缓存失效。
        val secretKey = layout.projectDirectory.file(
            "src/accessKeySecret/kotlin/com/haooz/chedule/data/platform/AccessKey.kt",
        )
        commonMain {
            kotlin.srcDir(generateCampusSuffixes)
            kotlin.srcDir(
                providers.fileContents(secretKey).asText.map { true }.orElse(false).map { exists ->
                    if (exists) "src/accessKeySecret/kotlin" else "src/accessKeyFallback/kotlin"
                },
            )
        }

        // Android 与桌面共用 java.io.File 系实现。
        androidMain {
            kotlin.srcDir("src/jvmShared/kotlin")
        }
        jvmMain {
            kotlin.srcDir("src/jvmShared/kotlin")
        }

        commonMain.dependencies {
            // 以下三项出现在公开签名里，必须 api。
            api(libs.kotlinx.datetime)
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
            implementation(libs.sqldelight.runtime)
        }

        androidMain.dependencies {
            // 网络走 OkHttp；Ktor 会带进自己的 coroutines / datetime 版本。
            implementation(libs.okhttp)
            implementation(libs.sqldelight.android.driver)
        }

        jvmMain.dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }

        if (enableIos) {
            iosMain.dependencies {
                implementation(libs.sqldelight.native.driver)
            }
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }

        // 仅 JVM：用真 Gson 对拍 ScheduleCodec，用真 SQL 验课程行表。
        jvmTest.dependencies {
            implementation(libs.gson)
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}

tasks.withType<Test>().configureEach {
    if (name == "jvmTest") {
        providers.environmentVariable("CAMPUS_PACKS_DIR").orNull?.let { root ->
            inputs.files(fileTree(root) { include("index.json", "packs/**/*.json", "cases/**/*.json", "examples/**/*.json") })
            environment("CAMPUS_PACKS_DIR", root)
        }
    }
    // sqlite-jdbc 走 System.load；JDK 24+ 不给这个开关就会打 restricted method 警告。
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = false
    }
}

// 这 3 个类依赖设备字段 / Application 生命周期，Android 宿主机测试跑不了。
tasks.withType<Test>().matching { it.name == "testAndroidHostTest" }.configureEach {
    filter {
        excludeTestsMatching("com.haooz.chedule.data.PlatformInfoTest")
        excludeTestsMatching("com.haooz.chedule.data.StatsReporterPayloadTest")
        excludeTestsMatching("com.haooz.chedule.data.DataFetcherLogicTest")
    }
}
