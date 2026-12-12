package com.haooz.chedule.ui.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.haooz.chedule.data.platform.currentSdkLevel

/**
 * 预测性返回动画全局开关（应用个性化中可切换，默认开启）。
 *
 * 关闭后：各组件仍拦截返回（关闭行为不变），但手势进度不再驱动动画，
 * 返回时直接关闭、无手势跟随动画。
 */
object PredictiveBackSettings {

    const val KEY_PREDICTIVE_BACK_ANIMATION = "predictive_back_animation_enabled"

    // 用 Compose 状态，供根主题在组合期读取；裸变量改值不触发重组，弹窗快照会停在旧值。
    var enabled: Boolean by mutableStateOf(true)

    /** 本机是否会派发逐帧返回手势 */
    val followSupported: Boolean get() = isAndroidPlatform && currentSdkLevel() >= 34
}
