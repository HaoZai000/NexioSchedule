// 只声明插件版本、不 apply：兄弟模块各写 version 会各建一套类加载器，Native toolchain 会报错。
plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.sqldelight) apply false
}
