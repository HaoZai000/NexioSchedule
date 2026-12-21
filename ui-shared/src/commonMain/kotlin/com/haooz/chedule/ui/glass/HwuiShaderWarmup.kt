package com.haooz.chedule.ui.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 更新安装或磁盘无 HWUI 缓存时的首启预热开关。
 *
 * 预热直接复用主界面的「今日」悬浮按钮：它同时覆盖实时融球与融球阴影，
 * 且与底栏相邻成桥，能让正式生产节点完成全部 GPU pipeline 编译。
 */
object HwuiShaderWarmup {
    var pending by mutableStateOf(false)
}
