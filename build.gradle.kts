plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// ── 跨平台源码纯净度 ─────────────────────────────────────────────────────────

/** 一条禁用规则；[appliesTo] 用于排除已知误报。 */
class ForbiddenPattern(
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

        // asFileTree 才会展开目录；直接取 .files 只会拿到目录对象。
        val ktFiles = sources.asFileTree.matching { include("**/*.kt") }.files
            .sortedBy { it.absolutePath }

        for (src in ktFiles) {
            val text = src.readText()
            scanned++
            val hasKotlinConcurrentVolatile = text.contains("import kotlin.concurrent.Volatile")
            val rel = src.absolutePath.removePrefix(root).trimStart('\\', '/')

            text.lines().forEachIndexed { index, line ->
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
        // 伴生对象避免 @TaskAction 捕获脚本实例（配置缓存不可序列化）。
        val FORBIDDEN = listOf(
            ForbiddenPattern(
                "@Volatile（无限定）",
                Regex("""(?<![\w.])@Volatile\b"""),
                "改用 import kotlin.concurrent.Volatile（JVM 上是 kotlin.jvm.Volatile 的 typealias，行为不变）",
                appliesTo = { hasKotlinConcurrentVolatile -> !hasKotlinConcurrentVolatile },
            ),
            ForbiddenPattern(
                "synchronized",
                Regex("""(?<![\w.])synchronized\s*[({]"""),
                "Kotlin/Native 没有 synchronized；读多写少的缓存改用 copy-on-write，或抽 expect/actual",
            ),
            ForbiddenPattern(
                "Dispatchers.IO",
                Regex("""Dispatchers\s*\.\s*IO\b"""),
                "在 Kotlin/Native 上是 internal；抽 expect val ioDispatcher（Native 用 Dispatchers.Default）",
            ),
            ForbiddenPattern(
                "java.* 导入",
                Regex("""(?m)^\s*import\s+java\.""", RegexOption.MULTILINE),
                "java.* 只存在于 JVM；换 kotlin.* 或抽 expect/actual",
            ),
            ForbiddenPattern(
                "kotlin.jvm.* 导入（JvmInline 除外）",
                Regex("""(?m)^\s*import\s+kotlin\.jvm\.(?!JvmInline\b)\w+""", RegexOption.MULTILINE),
                "kotlin.jvm.* 只存在于 JVM；@JvmInline 是唯一例外",
            ),
            ForbiddenPattern(
                "System.currentTimeMillis / nanoTime / getProperty",
                Regex("""(?<![\w.])System\s*\.\s*(currentTimeMillis|nanoTime|getProperty|getenv|arraycopy)\b"""),
                "改 kotlinx-datetime 的 Clock.System.now()，或抽 expect/actual",
            ),
            ForbiddenPattern(
                "String.format",
                Regex("""(?<![\w.])String\s*\.\s*format\b"""),
                "JVM 专有，且会按 Locale 数码字形输出；改 padStart",
            ),
            ForbiddenPattern(
                "字符串字面量 .format(...)",
                // 只匹配字面量；变量形式靠 iOS 编译门禁兜底。
                Regex("\"[^\"]*\"\\s*\\.\\s*format\\("),
                "String.format 的扩展形式，同样是 JVM 专有；改 padStart 或 :core 的 formatOneDecimal",
            ),
            ForbiddenPattern(
                "java.util.UUID",
                Regex("""java\s*\.\s*util\s*\.\s*UUID"""),
                "用 kotlin.random.Random 自建 UUID v4 格式（见 PlatformInfo.kt 的 randomUuidV4）",
            ),
            ForbiddenPattern(
                "String.toByteArray()",
                // 只匹配字面量；Collection<Byte>.toByteArray() 是 common API。
                Regex("\"[^\"]*\"\\s*\\.\\s*toByteArray\\(\\)"),
                "String.toByteArray() 是 JVM 专有；跨平台用 encodeToByteArray()",
            ),
            ForbiddenPattern(
                "::class.java",
                Regex("""::\s*class\s*\.\s*java\b"""),
                "JVM 反射不存在于 Native；测试里尤其常见，需换平台中立写法",
            ),
            ForbiddenPattern(
                "java.io.*",
                Regex("""(?<![\w.])java\s*\.\s*io\s*\.\s*\w+"""),
                "java.io 不存在于 Native；改用 ByteArray + 下标，或抽 expect/actual 文件接口",
            ),
            ForbiddenPattern(
                "Thread / ThreadLocal",
                Regex("""(?<![\w.])(Thread|ThreadLocal)\s*[(<]"""),
                "Native 不支持 JVM 线程模型；用协程调度器替代",
            ),
        )
    }
}

val purityCheck = tasks.register<CheckKmpPurityTask>("checkKmpPurity") {
    group = "verification"
    description = "检查 commonMain/skikoMain 是否混入 JVM 专有 API"
    rootPath.set(projectDir.absolutePath)
    val sourceSets = listOf("commonMain", "skikoMain")
    sources.from(
        listOf("core", "ui-shared").flatMap { module ->
            sourceSets.map { set -> file("$module/src/$set") }
        },
    )
}

// ── 手绘 vector 副本一致性 ───────────────────────────────────────────────────

abstract class CheckMirroredDrawablesTask : DefaultTask() {
    @get:InputFiles
    abstract val sharedFiles: ConfigurableFileCollection

    @get:InputFiles
    abstract val androidFiles: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val shared = sharedFiles.files.toList()
        val android = androidFiles.files.toList()
        val mismatches = mutableListOf<String>()
        for (i in shared.indices) {
            val a = shared[i]
            val b = android[i]
            // 只比正文：两侧首行注释各自指向对方，文本必然不同。
            fun body(f: File) = f.readLines().filterNot { it.trimStart().startsWith("<!--") }
            when {
                !a.exists() || !b.exists() ->
                    mismatches += "${a.name}: 文件缺失（shared=${a.exists()}, android=${b.exists()}）"
                body(a) != body(b) ->
                    mismatches += "${a.name}: 内容已漂移，修改一侧后请同步另一侧"
            }
        }
        if (mismatches.isNotEmpty()) {
            throw GradleException("手绘 vector 副本不一致：\n" + mismatches.joinToString("\n"))
        }
        logger.lifecycle("checkMirroredDrawables: ${shared.size} 组 vector 副本一致 ✅")
    }
}

val drawableNames = listOf("ic_widget_clock", "ic_widget_location")
val mirroredDrawables = tasks.register<CheckMirroredDrawablesTask>("checkMirroredDrawables") {
    group = "verification"
    description = "校验 composeResources ↔ androidApp/res 的 vector 副本未漂移"
    sharedFiles.from(drawableNames.map { file("ui-shared/src/commonMain/composeResources/drawable/$it.xml") })
    androidFiles.from(drawableNames.map { file("androidApp/src/main/res/drawable/$it.xml") })
}

// ── 依赖版本锁定 ─────────────────────────────────────────────────────────────

// kotlinx-datetime 全应用只允许一个版本：不同版本的 LocalDate 是不同类，链接期必炸。
// 鸿蒙独立构建使用自己的定制版本，不走这里。
val pinnedDatetime = "org.jetbrains.kotlinx:kotlinx-datetime:${libs.versions.kotlinxDatetime.get()}"
subprojects {
    configurations.configureEach {
        resolutionStrategy.force(pinnedDatetime)
    }
}

// ── 子项目 check 挂载 ────────────────────────────────────────────────────────

subprojects {
    tasks.matching { it.name == "check" }.configureEach {
        dependsOn(purityCheck, mirroredDrawables)
    }
}
