import java.net.HttpURLConnection
import java.net.URI
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val hostWindows = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)

// ── 签名：Gradle property → 环境变量 → keystore.properties ───────────────────

val keystoreProperties = providers.fileContents(
    rootProject.layout.projectDirectory.file("keystore.properties"),
).asText.map { text -> Properties().apply { text.reader().use { load(it) } } }

fun keyMaterial(name: String): String? =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: keystoreProperties.orNull?.getProperty(name)?.takeIf { it.isNotBlank() }

val signingStoreFile = keyMaterial("RELEASE_STORE_FILE")
    ?.let { rootProject.file(it) }
    ?.takeIf { it.isFile }
val hasSigningKey = signingStoreFile != null
val campusPreview = providers.gradleProperty("campusPreviewDir").orNull

android {
    namespace = "com.haooz.chedule"
    // Compose 1.13 / Material3 1.5 的 AAR 元数据要求 compileSdk ≥ 37.1
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.haooz.chedule"
        minSdk = 26
        targetSdk = 37
        versionCode = 207
        versionName = "2.0.7-1225"

        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    signingConfigs {
        // 只有钥匙存在时才创建，否则 assembleRelease 会因 storeFile 为空失败。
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
                "proguard-rules.pro",
            )
        }
        // debug 与 release 同签名，才能覆盖安装并保留 data。
        debug {
            if (campusPreview != null) {
                applicationIdSuffix = ".campuspreview"
                versionNameSuffix = "-campus-preview"
            }
            if (hasSigningKey) signingConfig = signingConfigs.getByName("haooz")
        }
    }

    packaging {
        dex.useLegacyPackaging = true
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


// miuix 已由 NexioUI 替代；排除传递依赖，避免 R8 重复定义。
configurations.all {
    exclude(group = "top.yukonga.miuix.kmp", module = "miuix-ui-android")
    exclude(group = "top.yukonga.miuix.kmp", module = "miuix-squircle")
}

dependencies {
    implementation(project(":core"))
    implementation(project(":ui-shared"))
    implementation(libs.softglass)

    // 小米穿戴（手表 interconnect）
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))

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

    // AGSL 注解 / Monet 取色
    implementation(libs.annotations)
    implementation(libs.materialKolor.utilities)

    implementation(libs.gson)

    // 内置 baseline profile（规则见 src/main/baseline-prof.txt），降低首开 JIT 抖动
    implementation(libs.androidx.profileinstaller)

    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation(libs.okhttp)
    // 云端 MCP 客户端单测（OkHttp 拦截器模拟服务器，不发真实请求）
    testImplementation("junit:junit:4.13.2")

    debugImplementation(libs.androidx.compose.ui.tooling)
}

// ── 教务索引 / 校园功能包目录：仅在 release 资产合并前拉取 ────────────────────

tasks.register<DefaultTask>("downloadEduIndex") {
    group = "eduimport"
    description = "拉取最新 school_index.pb、school_index_ai.json 与校园功能包目录 index.json 到 assets"
    val assetsDir = layout.projectDirectory.dir("src/main/assets/eduloader").asFile
    val campusCatalogue = layout.projectDirectory.file("src/main/assets/campus/index.json").asFile
    // 在配置阶段取值：任务动作里引用 libs/script receiver 会把 Project 捕获进配置缓存。
    val okhttpUserAgent = "okhttp/${libs.versions.okhttp.get()}"
    outputs.upToDateWhen { false }
    doLast {
        assetsDir.mkdirs()

        fun fetch(target: File, urls: List<String>) {
            val fileName = target.name
            for (url in urls) {
                try {
                    val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", okhttpUserAgent)
                        setRequestProperty("Accept", "*/*")
                        connectTimeout = 15_000
                        readTimeout = 30_000
                    }
                    if (connection.contentType?.lowercase()?.contains("text/html") == true) {
                        // 反爬时会返回 HTML 挑战页，不能写进 assets。
                        throw RuntimeException("返回了 HTML 页面（可能被反爬拦截）")
                    }
                    target.parentFile?.mkdirs()
                    connection.inputStream.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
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
            assetsDir.resolve("school_index.pb"),
            listOf("https://gitee.com/XingHeYuZhuan-gh/shiguang_warehouse/raw/index-pb-release/school_index.pb"),
        )
        fetch(
            assetsDir.resolve("school_index_ai.json"),
            listOf(
                "https://gitee.com/com_haooz_account/edu-ai-dock/raw/main/index/school_index.json",
                "https://raw.githubusercontent.com/HaoZai000/edu-ai-dock/main/index/school_index.json",
            ),
        )
        fetch(
            campusCatalogue,
            listOf(
                "https://gitee.com/com_haooz_account/edu-ai-dock/raw/main/campus-packs/index.json",
                "https://raw.githubusercontent.com/HaoZai000/edu-ai-dock/main/campus-packs/index.json",
            ),
        )
    }
}

// ── Rust JNI 本机库 ──────────────────────────────────────────────────────────

val defaultRustCargoDir = rootProject.layout.projectDirectory.dir("native/nexio-native")
// 本地已校验的 NDK 编译目录可用于离线打包；默认仍从源码构建。
val rustCargoDir: File = providers.gradleProperty("nexio.rustCargoDir")
    .map(::file)
    .getOrElse(defaultRustCargoDir.asFile)

val rustCargoBinary: String? = sequenceOf(
    System.getenv("NEXIO_CARGO_HOME")?.let { File(it, "bin/cargo") },
    System.getenv("CARGO_HOME")?.let { File(it, "bin/cargo") },
    File(System.getProperty("user.home"), ".cargo/bin/cargo"),
).filterNotNull().map {
    // Windows 的 Rust 工具链可执行文件带 .exe；File.canExecute() 不会自动补扩展名。
    if (hostWindows) File(it.parentFile, "${it.name}.exe") else it
}.firstOrNull { it.canExecute() }?.absolutePath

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
val rustPrebuiltDir: File = providers.gradleProperty("nexio.rustPrebuiltDir")
    .map(::file)
    .getOrElse(rustJniLibsDir.get().asFile)

val hasRustSource = File(rustCargoDir, "Cargo.toml").isFile

val buildRustJniLibs = tasks.register<Exec>("buildRustJniLibs") {
    group = "rust"
    description = "用 cargo-ndk 编译 libnexio_native.so（arm64-v8a）"
    // configuration cache 无法序列化 onlyIf 闭包隐式捕获的构建脚本对象，改用纯值属性。
    // 预编译目录没有 Cargo.toml，此时该任务会被跳过而不是失败。
    enabled = hasRustSource
    workingDir = rustCargoDir
    inputs.dir(File(rustCargoDir, "src"))
    inputs.file(File(rustCargoDir, "Cargo.toml"))
    outputs.dir(rustJniLibsDir)
    inputs.file(File(rustCargoDir, "Cargo.lock"))
    environment("ANDROID_NDK_HOME", rustNdkDir?.absolutePath ?: "")
    environment("RUSTFLAGS", "-C link-arg=-Wl,--undefined=android_get_device_api_level")
    commandLine(
        rustCargoBinary ?: "cargo",
        "ndk", "-t", "arm64-v8a", "--platform", "26",
        "-o", rustPrebuiltDir.absolutePath,
        "build", "--release",
    )
}

// Rust 本地库是运行时必需项：缺工具链时在 preBuild 直接失败。
// 只在配置阶段禁用任务，保证 `gradlew tasks` / IDE 同步不受影响。
if (File(rustCargoDir, "Cargo.toml").isFile && (rustCargoBinary == null || rustNdkDir == null)) {
    buildRustJniLibs.configure { enabled = false }
    tasks.configureEach {
        if (name == "preBuild") {
            doFirst {
                throw GradleException(
                    "缺少 cargo 或 Android NDK，无法编译 libnexio_native.so。" +
                        "请安装 Rust + cargo-ndk + Android NDK 后重试。",
                )
            }
        }
    }
}

android {
    // 本机库从构建目录并入，不往源码树写 .so；预编译目录仅供本地离线验证。
    sourceSets["main"].jniLibs.directories.add(rustPrebuiltDir.absolutePath)
}

tasks.configureEach {
    when (name) {
        "mergeReleaseAssets" -> dependsOn("downloadEduIndex")
        "preBuild" -> dependsOn(buildRustJniLibs)
    }
}


// 显式指定本地快照才启用。独立应用 id 防止调试时改写正式账号和课表。
if (campusPreview != null) {
    val previewAssets = layout.buildDirectory.dir("generated/campusPreview")
    val snapshotDir = rootProject.file(campusPreview)
    val stageCampusPreview = tasks.register<Sync>("stageCampusPreview") {
        from(snapshotDir) {
            include("index.json", "packs/*/standard.json", "packs/*/extension.json")
            into("campus-preview")
        }
        into(previewAssets)
    }
    android.sourceSets["debug"].assets.directories.add(previewAssets.get().asFile.absolutePath)
    tasks.configureEach { if (name == "mergeDebugAssets") dependsOn(stageCampusPreview) }
}
