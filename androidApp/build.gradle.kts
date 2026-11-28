import java.net.HttpURLConnection
import java.net.URL
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropertiesProvider = providers.fileContents(
    rootProject.layout.projectDirectory.file("keystore.properties"),
).asText.map { text -> Properties().apply { text.reader().use { load(it) } } }

fun keyMaterial(name: String): String? =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: keystorePropertiesProvider.orNull?.getProperty(name)?.takeIf { it.isNotBlank() }

val signingStoreFile = keyMaterial("RELEASE_STORE_FILE")?.let { rootProject.file(it) }?.takeIf { it.isFile }
val hasSigningKey = signingStoreFile != null

android {
    namespace = "com.haooz.chedule"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.haooz.chedule"
        minSdk = 26
        targetSdk = 37
        versionCode = 200
        versionName = "2.0.0-1201"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    signingConfigs {
        // 只在钥匙存在时创建，否则 assembleRelease 会因 storeFile 为空失败
        if (hasSigningKey) {
            create("haooz") {
                storeFile = signingStoreFile
                storePassword = keyMaterial("RELEASE_STORE_PASSWORD")
                keyAlias = keyMaterial("RELEASE_KEY_ALIAS")
                keyPassword = keyMaterial("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (hasSigningKey) signingConfig = signingConfigs.getByName("haooz")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        // 与 release 同签名，才能 adb install -r 覆盖安装、保留 data
        debug {
            if (hasSigningKey) signingConfig = signingConfigs.getByName("haooz")
        }
    }
    packaging {
        dex {
            useLegacyPackaging = true
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/LICENSE"
            excludes += "/META-INF/LICENSE.txt"
            excludes += "/META-INF/NOTICE"
            excludes += "/META-INF/NOTICE.txt"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        aidl = true
        buildConfig = true
    }
}

composeCompiler {
    stabilityConfigurationFiles.set(listOf(project.layout.projectDirectory.file("compose-stability.conf")))
}

// miuix 控件已由 NexioUI 替代；排除传递依赖里的 miuix-ui，避免 R8 重复定义
configurations.all {
    exclude(group = "top.yukonga.miuix.kmp", module = "miuix-ui-android")
    // 圆角已统一到 :softglass，squircle 只被 navigation3 传递进来
    exclude(group = "top.yukonga.miuix.kmp", module = "miuix-squircle")
}

dependencies {
    implementation(project(":core"))

    implementation(project(":ui-shared"))

    implementation(libs.softglass)

    // 小米穿戴（手表 interconnect）
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))

    // 统一管理所有 Compose 库版本
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // 桌面版视口必须在页面脚本前注入
    implementation(libs.androidx.webkit)

    // 返回键事件（NexioUI 的 NavigationBack 依赖）
    implementation(libs.navigationevent.compose)

    // AGSL 运行时注解 / Monet 取色
    implementation(libs.annotations)
    implementation(libs.materialKolor.utilities)

    implementation(libs.gson)

    // 首次启动安装内置 baseline profile（含 Compose 等库的热方法），降低页面首开 JIT 抖动
    implementation(libs.androidx.profileinstaller)

    // Shizuku 运行时服务调用
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)

    implementation(libs.okhttp)

    // Layout Inspector
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// Release 构建时拉最新内置索引进 assets（不缓存）：拾光 pb + edu-ai-dock json
tasks.register<DefaultTask>("downloadEduIndex") {
    group = "eduimport"
    description = "每次 Release 构建拉取最新 school_index.pb 与 school_index_ai.json 到 assets/eduloader"
    val assetsDir = project.layout.projectDirectory.dir("src/main/assets/eduloader").asFile
    outputs.upToDateWhen { false } // 每次都重新拉，不缓存
    doLast {
        assetsDir.mkdirs()

        // 按顺序尝试多个源；失败不阻断构建，保留现有内置索引
        fun fetch(fileName: String, urls: List<String>) {
            val target = assetsDir.resolve(fileName)
            for (url in urls) {
                try {
                    val connection = (
                            URL(url).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "okhttp/4.12.0")
                        setRequestProperty("Accept", "*/*")
                        connectTimeout = 15_000
                        readTimeout = 30_000
                    }
                    val contentType = connection.contentType?.lowercase() ?: ""
                    if (contentType.contains("text/html")) {
                        // 被反爬拦截时 gitee 返回 HTML 挑战页，不能进 assets
                        throw RuntimeException("返回了 HTML 页面（可能被反爬拦截）")
                    }
                    connection.inputStream.use { inbound ->
                        target.outputStream().use { outbound ->
                            inbound.copyTo(outbound)
                        }
                    }
                    println("[EduIndex] 已拉取 $fileName -> ${target.absolutePath}")
                    return
                } catch (e: Exception) {
                    println("[EduIndex] $fileName 拉取失败（$url）: ${e.message}")
                }
            }
            println("[EduIndex] $fileName 全部源失败（保留现有内置索引）")
        }

        fetch(
            "school_index.pb",
            listOf("https://gitee.com/XingHeYuZhuan-gh/shiguang_warehouse/raw/index-pb-release/school_index.pb"),
        )
        fetch(
            "school_index_ai.json",
            listOf(
                "https://gitee.com/com_haooz_account/edu-ai-dock/raw/main/index/school_index.json",
                "https://raw.githubusercontent.com/HaoZai000/edu-ai-dock/main/index/school_index.json",
            ),
        )
    }
}

// 仅 Release 打包资产时拉取；configureEach 惰性挂依赖，避免急切解析。
tasks.configureEach {
    if (name == "mergeReleaseAssets") {
        dependsOn("downloadEduIndex")
    }
}

// ── Rust 本机库 ───────────────────────────────────────────────────────────────
// 有 cargo + NDK 时随构建产出 libnexio_native.so；缺工具链直接跳过。
// App 内置 Kotlin 回退路径，所以没有本地库也能正常出包。

val rustCargoDir = rootProject.layout.projectDirectory.dir("native/nexio-native")

val rustCargoBinary: String? = sequenceOf(
    System.getenv("CARGO_HOME")?.let { File(it, "bin/cargo") },
    File(System.getProperty("user.home"), ".cargo/bin/cargo"),
).filterNotNull().firstOrNull { it.canExecute() }?.absolutePath

val rustNdkDir: File? = sequenceOf(
    System.getenv("ANDROID_NDK_HOME"),
    System.getenv("ANDROID_NDK_ROOT"),
).filterNotNull().map(::File).firstOrNull { it.isDirectory }
    ?: File(
        System.getenv("ANDROID_HOME")
            ?: File(System.getProperty("user.home"), "Library/Android/sdk").absolutePath,
        "ndk",
    ).listFiles()?.filter { it.isDirectory }?.maxByOrNull { it.name }

val rustJniLibsDir = layout.buildDirectory.dir("rustJniLibs")

val buildRustJniLibs = tasks.register<Exec>("buildRustJniLibs") {
    group = "rust"
    description = "用 cargo-ndk 编译 libnexio_native.so（arm64-v8a）"

    workingDir = rustCargoDir.asFile
    inputs.dir(rustCargoDir.dir("src"))
    inputs.file(rustCargoDir.file("Cargo.toml"))
    outputs.dir(rustJniLibsDir)

    environment("ANDROID_NDK_HOME", rustNdkDir?.absolutePath ?: "")
    commandLine(
        rustCargoBinary ?: "cargo",
        "ndk", "-t", "arm64-v8a", "--platform", "26",
        "-o", rustJniLibsDir.get().asFile.absolutePath,
        "build", "--release",
    )
}

// Rust 本地库是运行时必需项：缺工具链直接卡住任何构建（debug / release 都算）。
// 只在配置阶段关掉任务，真正拦截放在 preBuild —— `gradlew tasks` / IDE 同步不受影响。
if (rustCargoBinary == null || rustNdkDir == null) {
    buildRustJniLibs.configure { enabled = false }
    tasks.configureEach {
        if (name == "preBuild") {
            doFirst {
                throw GradleException(
                    "缺少 cargo 或 Android NDK，无法编译 libnexio_native.so。" +
                        "Rust 算子是运行时必需项，请安装 Rust + cargo-ndk + Android NDK 后重试。"
                )
            }
        }
    }
}

android {
    // 本机库从构建目录并入，不往源码树里放 .so（AGP 9 不接受 Provider，这里取静态路径）
    sourceSets["main"].jniLibs.srcDir(rustJniLibsDir.get().asFile)
}

tasks.configureEach {
    if (name == "preBuild") {
        dependsOn(buildRustJniLibs)
    }
}


