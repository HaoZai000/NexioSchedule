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
 */
fun includeLocalBuild(dir: String, module: String, projectPath: String) {
    val source = file(dir)
    if (!source.resolve("build.gradle.kts").exists()) return
    includeBuild(source) {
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
