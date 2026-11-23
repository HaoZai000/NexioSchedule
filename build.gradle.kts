plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// 手绘 vector 在 composeResources（Compose 用）与 androidApp/res（RemoteViews 用）各存一份，
// 编译期无法自动同步。比对正文（忽略注释），改一侧忘改另一侧时直接报错。
// 路径全部用 @Input 属性传入、不用 file()/rootProject：doLast 捕获 script 引用会破坏配置缓存。
abstract class CheckMirroredDrawablesTask : DefaultTask() {
    @get:InputFiles
    abstract val sharedFiles: ConfigurableFileCollection

    @get:InputFiles
    abstract val androidFiles: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val aFiles = sharedFiles.files.toList()
        val bFiles = androidFiles.files.toList()
        val mismatches = mutableListOf<String>()
        for (i in aFiles.indices) {
            val a = aFiles[i]
            val b = bFiles[i]
            // 只比 vector 正文：两侧首行注释各自指向对方，文本必然不同。
            fun body(f: File) = f.readLines().filterNot { it.trimStart().startsWith("<!--") }
            when {
                !a.exists() || !b.exists() -> mismatches += "${a.name}: 文件缺失（shared=${a.exists()}, android=${b.exists()}）"
                body(a) != body(b) -> mismatches += "${a.name}: 内容已漂移，改一侧后请同步另一侧"
            }
        }
        if (mismatches.isNotEmpty()) {
            throw GradleException("手绘 vector 副本不一致：\n" + mismatches.joinToString("\n"))
        }
        logger.lifecycle("checkMirroredDrawables: ${aFiles.size} 组 vector 副本一致 ✅")
    }
}

// commonMain / skikoMain 纯净度检查：正则扫 JVM 专有 API，在 iOS 编译前兜底。

/** 一条禁止规则；[appliesTo] 用于排除已知误报。 */
class Forbidden(
    val name: String,
    val regex: Regex,
    val fix: String,
    val appliesTo: (hasKotlinConcurrentVolatile: Boolean) -> Boolean = { true },
)

abstract class CheckKmpPurityTask : DefaultTask() {

    @get:InputFiles
    abstract val sources: ConfigurableFileCollection

    @get:Input
    abstract val rootPath: Property<String>

    @TaskAction
    fun check() {
        val root = rootPath.get()
        val violations = mutableListOf<String>()
        var scanned = 0

        // 必须 asFileTree 展开目录，直接取 .files 只会拿到目录对象（会假绿）。
        val ktFiles = sources.asFileTree.matching { include("**/*.kt") }.files
            .sortedBy { it.absolutePath }

        for (src in ktFiles) {
            val text = src.readText()
            scanned++
            val hasKotlinConcurrentVolatile = text.contains("import kotlin.concurrent.Volatile")
            val rel = src.absolutePath.removePrefix(root).trimStart('\\', '/')

            text.lines().forEachIndexed { index, line ->
                // 跳过注释行，避免把 KDoc 里的反例当违规
                val trimmed = line.trimStart()
                if (trimmed.startsWith("*") || trimmed.startsWith("//") || trimmed.startsWith("/*")) {
                    return@forEachIndexed
                }
                for (f in FORBIDDEN) {
                    if (f.appliesTo(hasKotlinConcurrentVolatile) && f.regex.containsMatchIn(line)) {
                        violations += "$rel:${index + 1}  [${f.name}]  ${line.trim()}\n        修法：${f.fix}"
                    }
                }
            }
        }

        if (violations.isEmpty()) {
            logger.lifecycle("checkKmpPurity: 扫描 $scanned 个跨平台源文件，未发现 JVM 专有 API ✅")
        } else {
            throw GradleException(
                "commonMain/skikoMain 存在 ${violations.size} 处 JVM 专有 API，" +
                    "这些代码在 Android/JVM 上能编过但在 iOS(Kotlin/Native) 上会失败：\n" +
                    violations.joinToString("\n"),
            )
        }
    }

    companion object {
        // 必须放伴生对象：@TaskAction 捕获 script 实例会让配置缓存报无法序列化。
        val FORBIDDEN = listOf(
            Forbidden(
                "@Volatile（无限定）",
                Regex("""(?<![\w.])@Volatile\b"""),
                "改用 import kotlin.concurrent.Volatile（JVM 上是 kotlin.jvm.Volatile 的 typealias，行为不变）",
                appliesTo = { hasKotlinConcurrentVolatile -> !hasKotlinConcurrentVolatile },
            ),
            Forbidden(
                "synchronized",
                Regex("""(?<![\w.])synchronized\s*[({]"""),
                "Kotlin/Native 没有 synchronized；读多写少的缓存改用 copy-on-write，或抽 expect/actual",
            ),
            Forbidden(
                "Dispatchers.IO",
                Regex("""Dispatchers\s*\.\s*IO\b"""),
                "在 Kotlin/Native 上是 internal；抽 expect val ioDispatcher（Native 用 Dispatchers.Default）",
            ),
            Forbidden(
                "java.* 导入",
                Regex("""(?m)^\s*import\s+java\.""", RegexOption.MULTILINE),
                "java.* 只存在于 JVM；换 kotlin.* 或抽 expect/actual",
            ),
            Forbidden(
                "kotlin.jvm.* 导入（JvmInline 除外）",
                Regex("""(?m)^\s*import\s+kotlin\.jvm\.(?!JvmInline\b)\w+""", RegexOption.MULTILINE),
                "kotlin.jvm.* 只存在于 JVM；@JvmInline 是唯一例外",
            ),
            Forbidden(
                "System.currentTimeMillis / nanoTime / getProperty",
                Regex("""(?<![\w.])System\s*\.\s*(currentTimeMillis|nanoTime|getProperty|getenv|arraycopy)\b"""),
                "改 kotlinx-datetime 的 Clock.System.now()，或抽 expect/actual",
            ),
            Forbidden(
                "String.format",
                Regex("""(?<![\w.])String\s*\.\s*format\b"""),
                "JVM 专有，且会按 Locale 数码字形输出（阿拉伯语 locale 下 \"08:00\" 变非 ASCII）；改 padStart",
            ),
            Forbidden(
                "字符串字面量 .format(...)（String.format 的扩展形式）",
                // 只匹配字符串字面量；变量形式区分不了，靠 iOS 编译门禁兜底。
                Regex("\"[^\"]*\"\\s*\\.\\s*format\\("),
                "String.format 的扩展形式，同样是 JVM 专有；改 padStart 或 :core 的 formatOneDecimal",
            ),
            Forbidden(
                "java.util.UUID",
                Regex("""java\s*\.\s*util\s*\.\s*UUID"""),
                "用 kotlin.random.Random 自建 UUID v4 格式（见 PlatformInfo.kt 的 randomUuidV4）",
            ),
            Forbidden(
                "String.toByteArray()",
                // 只匹配字符串字面量（Collection<Byte>.toByteArray() 是 common API，不能误伤）。
                Regex("\"[^\"]*\"\\s*\\.\\s*toByteArray\\(\\)"),
                "String.toByteArray() 是 JVM 专有；跨平台用 encodeToByteArray()",
            ),
            Forbidden(
                "::class.java",
                Regex("""::\s*class\s*\.\s*java\b"""),
                "JVM 反射不存在于 Native；测试里尤其常见，需换平台中立写法",
            ),
            Forbidden(
                "java.io.*",
                Regex("""(?<![\w.])java\s*\.\s*io\s*\.\s*\w+"""),
                "java.io 不存在于 Native；改用 ByteArray + 下标，或抽 expect/actual 文件接口",
            ),
            Forbidden(
                "Thread / ThreadLocal",
                Regex("""(?<![\w.])(Thread|ThreadLocal)\s*[(<]"""),
                "Native 不支持 JVM 线程模型；用协程调度器替代",
            ),
        )
    }
}

val puritySourceSets = listOf("commonMain", "skikoMain")
val purityModules = listOf("core", "ui-shared")

tasks.register<CheckKmpPurityTask>("checkKmpPurity") {
    group = "verification"
    description = "检查 commonMain/skikoMain 是否混入 JVM 专有 API（这些代码在 iOS 上编不过）"
    rootPath.set(projectDir.absolutePath)
    sources.from(
        purityModules.flatMap { module ->
            puritySourceSets.map { set -> file("$module/src/$set") }
        },
    )
}

// 挂到子项目的 check 上；根项目没有 check 任务。
val purityCheckTask = tasks.named("checkKmpPurity")

subprojects {
    tasks.matching { it.name == "check" }.configureEach {
        dependsOn(purityCheckTask)
    }
}

// kotlinx-datetime 全应用只锁定一个版本：依赖树里 material3 / SQLDelight 会带进别的版本，
// 两版 LocalDate 是不同类，链接期必炸。ohos 独立构建用自己的 0.7.1-1.1.0-02 定制版，不走这里。
subprojects {
    configurations.configureEach {
        resolutionStrategy.force("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
    }
}

val drawableNames = listOf("ic_widget_clock", "ic_widget_location")
val checkMirroredDrawables = tasks.register<CheckMirroredDrawablesTask>("checkMirroredDrawables") {
    group = "verification"
    description = "校验跨模块手绘 vector 副本未漂移（composeResources ↔ androidApp/res）"
    sharedFiles.from(drawableNames.map { file("ui-shared/src/commonMain/composeResources/drawable/$it.xml") })
    androidFiles.from(drawableNames.map { file("androidApp/src/main/res/drawable/$it.xml") })
}

subprojects {
    tasks.matching { it.name == "check" }.configureEach {
        dependsOn(checkMirroredDrawables)
    }
}
