package com.haooz.chedule.ui.activities.oobe

import org.jetbrains.skia.RuntimeEffect
import kotlin.test.Test

/** 在 JVM 上用 Skia 编译器校验 shader 源码能否被 SkSL 接受。 */
class HyperOSShaderCompileTest {
    @Test
    fun shadersCompile() {
        HYPER_OS_SHADER_SOURCES.forEachIndexed { index, source ->
            val effect = RuntimeEffect.makeForShader(source)
            check(!effect.toString().contains("error")) { "HyperOS shader #$index 编译失败" }
        }
    }
}
