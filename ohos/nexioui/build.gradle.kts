// NexioUI 的 ohosArm64 变体：源码仍是 ../nexioui 那一份（commonMain + skikoMain）。
// 不进来的只有 androidMain：鸿蒙走 Skia 后端，与桌面 / iOS 同一套 actual。

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    ohosArm64()

    sourceSets {
        val ohosMain by creating { dependsOn(commonMain.get()) }
        ohosArm64Main { dependsOn(ohosMain) }

        commonMain {
            kotlin.srcDir(rootProject.file("../../nexioui/nexioui/src/commonMain/kotlin"))
            // 鸿蒙没有预测性返回：用空实现顶替 androidx.navigationevent 的 API 面，
            // 弹窗/弹层只保留点击外部关闭，返回键由宿主 BackDispatcher 消费。
            kotlin.srcDir("src/ohosCompatCommon/kotlin")
            dependencies {
                api(compose.foundation)
                api(compose.ui)
                api(compose.material3)
                // 柔光 / 液态玻璃材质的唯一实现来源（鸿蒙变体 :sharedBackdrop）
                api(project(":sharedBackdrop"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.datetime)
            }
        }

        // 鸿蒙与桌面 / iOS 同为 Skia 后端，直接复用 skikoMain 的 actual。
        // 平台特有差异（触屏回弹开关）在 src/ohosMain/kotlin 覆盖。
        ohosMain {
            kotlin.srcDir(rootProject.file("../../nexioui/nexioui/src/skikoMain/kotlin"))
        }
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile>().configureEach {
    compilerOptions.freeCompilerArgs.add(
        // kotlinx-datetime 0.7.x 把 Clock/Instant 挪进了 kotlin.time（实验 API）
        "-opt-in=kotlin.time.ExperimentalTime",
    )
}
