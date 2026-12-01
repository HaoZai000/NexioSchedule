package com.haooz.chedule.ui.activities.today

import com.haooz.chedule.i18n.L
import com.haooz.chedule.weather.WeatherSnapshot
import kotlin.math.roundToInt

/**
 * 融合快照 → 卡片所需字段的映射：卡片只认一行（图标 + 温度 + 现象 + 补充），转换放这里使其不感知多源融合。
 * 公开可见：`:androidApp` / iOS 宿主各自装配 `rememberWeather` 都要用。
 */
fun WeatherSnapshot.toCardData(): WeatherData {
    val today = daily.firstOrNull()
    val temp = now.tempC
    if (temp == null && now.text.isBlank()) {
        return WeatherData(loaded = true, apiError = true)
    }
    return WeatherData(
        temperature = temp?.toFloat() ?: Float.NaN,
        weatherType = now.text,
        sunset = today?.sunset.orEmpty(),
        sunrise = today?.sunrise.orEmpty(),
        notice = shortNotice(this),
        alert = alerts.firstOrNull(),
        loaded = true,
    )
}

/**
 * 卡片那句补充：优先给「今天多少度」，有降水概率就带上，都没有才退回分钟级降水文案。
 *
 * 不放 nowcast 全文：句子过长会被卡片省略号截断在一半，比不给更难看。
 */
private fun shortNotice(snapshot: WeatherSnapshot): String {
    val today = snapshot.daily.firstOrNull()
    val high = today?.high?.roundToInt()
    val low = today?.low?.roundToInt()
    val parts = buildList {
        if (high != null && low != null) add("$high°/$low°")
        val prob = today?.precipProb
        if (prob != null && prob >= 30) add(L("降水 %d%%", "Rain %d%%", "降水 %d%%", "降水 %d%%", "降水確率 %d%%")(prob))
    }
    if (parts.isNotEmpty()) return parts.joinToString(" ")
    return snapshot.nowcast?.headline?.takeIf { it.isNotBlank() }
        ?: snapshot.now.windDir.takeIf { it.isNotBlank() }
        ?: ""
}
