pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io") {
            content { includeGroupByRegex("com\\.github\\.HaoZai000.*") }
        }
    }
}

rootProject.name = "Nexio课程表"

/**
 * 本地有源码时走复合构建，改库即改即测；没有源码时回落到 JitPack 坐标。
 * JitPack 坐标前缀与库自身 group 不同，必须显式 substitution。
 * Windows 文件系统不区分大小写，实际目录是 SoftGlass / NexioUI。
 */
fun includeLocalBuild(dir: String, module: String, projectPath: String) {
    val source = file(dir).takeIf { it.resolve("build.gradle.kts").exists() }
        ?: listOf("SoftGlass", "NexioUI").map(::file).firstOrNull { sibling ->
            sibling.name.equals(dir.substringAfterLast('/'), ignoreCase = true) &&
                sibling.resolve("build.gradle.kts").exists()
        }
        ?: return
    val canonicalSource = source.canonicalPath
    includeBuild(canonicalSource) {
        dependencySubstitution {
            substitute(module(module)).using(project(projectPath))
        }
    }
}

includeLocalBuild("../softglass", "com.github.HaoZai000.SoftGlass:softglass", ":")
includeLocalBuild("../nexioui", "com.github.HaoZai000.NexioUI:nexioui", ":nexioui")

include(":androidApp")
include(":core")
include(":ui-shared")
include(":desktopApp")
