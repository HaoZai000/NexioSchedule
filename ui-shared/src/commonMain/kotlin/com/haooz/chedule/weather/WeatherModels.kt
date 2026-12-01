package com.haooz.chedule.weather

import com.haooz.chedule.i18n.L

/**
 * 多源天气的领域模型（纯 Kotlin，无平台 API）：字段一律可空。
 *
 * 各源缺口不同，融合器按「谁有谁填」拼合；缺值留空由 UI 隐藏，不填 0 或 "—" 假值。
 */

/** 一次查询的落点：只要经纬度，城市名由数据源自己反查（三家都会回名称，不必依赖平台 Geocoder）。 */
data class WeatherPlace(
    val latitude: Double,
    val longitude: Double,
    /** 平台侧已知的显示名（可空）；为空时用数据源返回的城市名。 */
    val name: String? = null,
)

/** 实况。 */
data class WeatherNow(
    val tempC: Double? = null,
    val feelsLikeC: Double? = null,
    /** 中文现象文本（"多云"），卡片的图标映射按中文关键词匹配。 */
    val text: String = "",
    val humidity: Int? = null,
    val pressureHpa: Int? = null,
    val windDir: String = "",
    /** 风向角度（0=北，顺时针）。指北针要它 —— 光有"南风"两个字画不出箭头。 */
    val windDirDeg: Int? = null,
    val windPower: String = "",
    val windSpeedKmh: Double? = null,
    val precipMm: Double? = null,
    val visibilityKm: Double? = null,
    val cloudCover: Int? = null,
    val uvIndex: Int? = null,
    val dewPointC: Double? = null,
    val isDay: Boolean? = null,
    /** 观测/发布时间文本（"07:35"），原样展示。 */
    val observedAt: String = "",
)

/** 逐小时。 */
data class WeatherHour(
    /** 自 UTC 纪元起的秒；融合时按它对齐不同源。 */
    val epochSec: Long,
    val tempC: Double? = null,
    val text: String = "",
    val precipProb: Int? = null,
    val precipMm: Double? = null,
    val windSpeedKmh: Double? = null,
    val windDirDeg: Int? = null,
    val humidity: Int? = null,
    val aqi: Int? = null,
    /** 海平面气压。只有 Open-Meteo 逐时给，用来画气压的走势。 */
    val pressureHpa: Int? = null,
    /** 露点。只有 Open-Meteo 逐时给，用来补实况（三家都不在 current 里提供）。 */
    val dewPointC: Double? = null,
    val feelsLikeC: Double? = null,
    val uvIndex: Int? = null,
    val visibilityKm: Double? = null,
)

/** 逐日。 */
data class WeatherDay(
    /** "2026-11-04"（当地日期）。 */
    val date: String,
    val high: Double? = null,
    val low: Double? = null,
    val dayText: String = "",
    val nightText: String = "",
    val precipProb: Int? = null,
    val precipMm: Double? = null,
    /** "06:46"。 */
    val sunrise: String = "",
    val sunset: String = "",
    val uvIndexMax: Int? = null,
    val aqi: Int? = null,
    val windDir: String = "",
    val windSpeedKmh: Double? = null,
    /** 日平均相对湿度。只有 Open-Meteo 逐日给（小米/中国天气网的逐日没有湿度）。 */
    val humidity: Int? = null,
    /** 日均海平面气压，同上。 */
    val pressureHpa: Int? = null,
    /** 日均能见度（km），同上。 */
    val visibilityKm: Double? = null,
)

/** 气象预警。 */
data class WeatherAlert(
    val title: String = "",
    val type: String = "",
    val level: String = "",
    val detail: String = "",
    val pubTime: String = "",
)

/** 生活指数（一条 = 一类）。 */
data class LifeIndex(
    val name: String,
    val level: String = "",
    val tip: String = "",
)

/** 空气质量。 */
data class AirQuality(
    val aqi: Int? = null,
    /** "良" / "轻度污染"。 */
    val level: String = "",
    val primary: String = "",
    val pm25: Double? = null,
    val pm10: Double? = null,
    val o3: Double? = null,
    val no2: Double? = null,
    val so2: Double? = null,
    val co: Double? = null,
    val tip: String = "",
)

/** 分钟级降水：[values] 从当前分钟起，每分钟一个强度值。 */
data class RainNowcast(
    val headline: String = "",
    val detail: String = "",
    val values: List<Float> = emptyList(),
    val pubTime: String = "",
)

/**
 * 融合后的完整快照。UI 只读它，不再关心背后有几个源。
 *
 * [sources] 是**实际参与**的源标签（"小米" / "中国天气网" / "Open-Meteo"），
 * 页面底部照实展示 —— 用户有权知道这个温度是谁算的。
 */
data class WeatherSnapshot(
    val placeName: String = "",
    val now: WeatherNow = WeatherNow(),
    val hourly: List<WeatherHour> = emptyList(),
    val daily: List<WeatherDay> = emptyList(),
    val air: AirQuality? = null,
    val alerts: List<WeatherAlert> = emptyList(),
    val indices: List<LifeIndex> = emptyList(),
    val nowcast: RainNowcast? = null,
    val sources: List<String> = emptyList(),
    val fetchedAtEpochMs: Long = 0L,
    /** 当地时区偏移（秒），用于把逐时时间戳转成"18:00"。 */
    val utcOffsetSec: Int = 28_800,
) {
    /** 今日（数组第一项即当地今天，三个源都按当地日期排列）。 */
    val today: WeatherDay? get() = daily.firstOrNull()
}

/** 单个源的抓取结果。融合器的输入，字段与公开模型同构但多一个权重。 */
internal data class SourceData(
    val id: String,
    val label: String,
    val weight: Double,
    val placeName: String? = null,
    val now: WeatherNow? = null,
    val hourly: List<WeatherHour> = emptyList(),
    val daily: List<WeatherDay> = emptyList(),
    val air: AirQuality? = null,
    val alerts: List<WeatherAlert> = emptyList(),
    val indices: List<LifeIndex> = emptyList(),
    val nowcast: RainNowcast? = null,
    /** 当地时区偏移（秒）；逐时对齐与"现在几点"都靠它。 */
    val utcOffsetSec: Int? = null,
)

// ── 天气码 → 中文 ───────────────────────────────────────────────────────

/**
 * 小米/中国天气网共用的国标天气码（前导零已去掉）。
 *
 * 只做**显示文本**映射：卡片图标按中文关键词匹配，所以这里必须给出人话，
 * 而不是把码原样透出去。强度词（"小/中/大"）保留，页面上的差异靠它体现。
 */
internal fun chinaWeatherText(code: String?): String = when (normalizeCode(code)) {
    "0" -> "晴"
    "1" -> "多云"
    "2" -> "阴"
    "3" -> "阵雨"
    "4" -> "雷阵雨"
    "5" -> "冰雹"
    "6" -> "雨夹雪"
    "7" -> "小雨"
    "8" -> "中雨"
    "9" -> "大雨"
    "10" -> "暴雨"
    "11" -> "大暴雨"
    "12" -> "特大暴雨"
    "13" -> "阵雪"
    "14" -> "小雪"
    "15" -> "中雪"
    "16" -> "大雪"
    "17" -> "暴雪"
    "18" -> "雾"
    "19" -> "冻雨"
    "20" -> "沙尘暴"
    "21" -> "小到中雨"
    "22" -> "中到大雨"
    "23" -> "大到暴雨"
    "24" -> "暴雨到大暴雨"
    "25" -> "大暴雨到特大暴雨"
    "26" -> "小到中雪"
    "27" -> "中到大雪"
    "28" -> "大到暴雪"
    "29" -> "浮尘"
    "30" -> "扬沙"
    "31" -> "强沙尘暴"
    "32" -> "浓雾"
    "33" -> "大风"
    "34" -> "小雪"
    "35" -> "雾"
    "49" -> "强浓雾"
    "53" -> "霾"
    "54" -> "中度霾"
    "55" -> "重度霾"
    "56" -> "严重霾"
    "57" -> "大雾"
    "58" -> "特强浓雾"
    "301" -> "雨"
    "302" -> "雪"
    else -> ""
}

/**
 * 天气码归一：只留数字，去掉前导零，但**不能把 "0" 吃成空串**。
 *
 * "0" 是「晴」，是国标码里最常用的一个；`trimStart('0')` 会把它变成 ""，
 * 于是晴天全部显示成空白、图标退到兜底 —— 这类 bug 不会抛异常，只会让页面安静地错。
 * 顺带兼容中国天气网的 "d18"/"n1"（前缀表示昼夜）。
 */
private fun normalizeCode(code: String?): String {
    val digits = code?.filter { it.isDigit() }.orEmpty()
    if (digits.isEmpty()) return ""
    return digits.trimStart('0').ifEmpty { "0" }
}

/** Open-Meteo 的 WMO 天气码 → 中文。分级比国标粗，够用。 */
internal fun wmoWeatherText(code: Int?): String = when (code) {
    0 -> "晴"
    1 -> "晴间多云"
    2 -> "多云"
    3 -> "阴"
    45, 48 -> "雾"
    51, 53, 55 -> "毛毛雨"
    56, 57 -> "冻毛毛雨"
    61 -> "小雨"
    63 -> "中雨"
    65 -> "大雨"
    66, 67 -> "冻雨"
    71 -> "小雪"
    73 -> "中雪"
    75 -> "大雪"
    77 -> "米雪"
    80 -> "阵雨"
    81 -> "强阵雨"
    82 -> "暴雨"
    85, 86 -> "阵雪"
    95 -> "雷阵雨"
    96, 99 -> "雷阵雨伴冰雹"
    else -> ""
}

/** 风向角度 → 中文方位（8 方位，够看）。 */
internal fun windDirFromDeg(deg: Double?): String {
    if (deg == null || deg.isNaN()) return ""
    val dirs = listOf("北风", "东北风", "东风", "东南风", "南风", "西南风", "西风", "西北风")
    val idx = (((deg % 360 + 360) % 360) / 45.0).toInt().coerceIn(0, 7)
    return dirs[idx]
}

/**
 * 中文风向 → 角度，[windDirFromDeg] 的反向。
 *
 * 只有中国天气网**不给角度**（它只回 "南风"/"偏北风" 这种字），而指北针没有角度就只能
 * 停在一个装饰性的圆圈上。这里只做字面反解，解不出来返回 null（UI 退回不画箭头）。
 * 匹配顺序必须「长的在前」：`东北风` 里也含 `东风`，先匹配短的会画成 90°。
 */
internal fun windDegFromName(name: String): Int? {
    val n = name.trim()
    if (n.isBlank()) return null
    val table = listOf(
        "西北风" to 315, "东北风" to 45, "西南风" to 225, "东南风" to 135,
        "北风" to 0, "东风" to 90, "南风" to 180, "西风" to 270,
    )
    return table.firstOrNull { n.contains(it.first) }?.second
}

/** 蒲福风级 → "3级"。仅在没有原始风级字段时兜底。 */
internal fun windPowerFromKmh(kmh: Double?): String {
    if (kmh == null || kmh.isNaN()) return ""
    val level = when {
        kmh < 1 -> 0
        kmh < 6 -> 1
        kmh < 12 -> 2
        kmh < 20 -> 3
        kmh < 29 -> 4
        kmh < 39 -> 5
        kmh < 50 -> 6
        kmh < 62 -> 7
        kmh < 75 -> 8
        kmh < 89 -> 9
        kmh < 103 -> 10
        kmh < 118 -> 11
        else -> 12
    }
    return if (level == 0) L("静风", "Calm", "靜風", "靜風", "無風")() else L("%d级", "Force %d", "%d級", "%d級", "%d級")(level)
}

/** AQI 数值 → 等级文本（GB 3095 / HJ 633 口径）。 */
fun aqiLevel(aqi: Int?): String = when {
    aqi == null -> ""
    aqi <= 50 -> L("优", "Excellent", "優", "優", "優")()
    aqi <= 100 -> L("良", "Good", "良", "良", "良")()
    aqi <= 150 -> L("轻度污染", "Light pollution", "輕度污染", "輕度污染", "軽度の汚染")()
    aqi <= 200 -> L("中度污染", "Moderate pollution", "中度污染", "中度污染", "中程度の汚染")()
    aqi <= 300 -> L("重度污染", "Heavy pollution", "重度污染", "重度污染", "重度の汚染")()
    else -> L("严重污染", "Severe pollution", "嚴重污染", "嚴重污染", "深刻な汚染")()
}

/** AQI 建议语（页面底部一句劝）。 */
fun aqiTip(aqi: Int?): String = when {
    aqi == null -> ""
    aqi <= 50 -> L("空气很好，随便呼吸", "Great air, breathe easy", "空氣很好，盡情呼吸", "空氣很好，盡情呼吸", "空気がとてもきれいです。思いきり呼吸しましょう")()
    aqi <= 100 -> L("可以正常户外活动", "Fine for outdoor activities", "可正常進行戶外活動", "可正常進行戶外活動", "屋外活動は問題ありません")()
    aqi <= 150 -> L("敏感人群少在外面久待", "Sensitive groups: limit time outdoors", "敏感體質者盡量減少在外停留時間", "敏感體質者盡量減少在外停留時間", "敏感な方は屋外での滞在時間を減らしてください")()
    aqi <= 200 -> L("戴口罩，别去跑步", "Wear a mask; skip the run", "戴口罩，別去跑步", "戴口罩，別去跑步", "マスクを着用し、ランニングは控えてください")()
    else -> L("尽量待在室内，关窗", "Stay indoors and keep windows closed", "盡量待在室內，關上窗戶", "盡量待在室內，關上窗戶", "できるだけ室内に留まり、窓を閉めてください")()
}

/**
 * 现象文本的展示翻译。数据层保留中文原文（图标、天光、流光、雨势、指北针都按中文关键词判定），
 * 只在真正显示给用户时译成当前语言。
 */
fun weatherTextDisplay(text: String): String = when (text) {
    "晴" -> L("晴", "Clear", "晴", "晴", "晴れ")()
    "晴间多云" -> L("晴间多云", "Partly cloudy", "晴時多雲", "晴間多雲", "晴れ時々くもり")()
    "多云" -> L("多云", "Cloudy", "多雲", "多雲", "曇り")()
    "阴" -> L("阴", "Overcast", "陰", "陰", "くもり")()
    "阵雨" -> L("阵雨", "Showers", "陣雨", "陣雨", "にわか雨")()
    "雷阵雨" -> L("雷阵雨", "Thunderstorms", "雷陣雨", "雷陣雨", "雷雨")()
    "冰雹" -> L("冰雹", "Hail", "冰雹", "冰雹", "ひょう")()
    "雨夹雪" -> L("雨夹雪", "Sleet", "雨夾雪", "雨夾雪", "みぞれ")()
    "小雨" -> L("小雨", "Light rain", "小雨", "小雨", "小雨")()
    "中雨" -> L("中雨", "Moderate rain", "中雨", "中雨", "中雨")()
    "大雨" -> L("大雨", "Heavy rain", "大雨", "大雨", "大雨")()
    "暴雨" -> L("暴雨", "Torrential rain", "暴雨", "暴雨", "激しい雨")()
    "大暴雨" -> L("大暴雨", "Heavy downpour", "大暴雨", "大暴雨", "非常に激しい雨")()
    "特大暴雨" -> L("特大暴雨", "Extreme downpour", "特大暴雨", "特大暴雨", "極めて激しい雨")()
    "阵雪" -> L("阵雪", "Snow showers", "陣雪", "陣雪", "にわか雪")()
    "小雪" -> L("小雪", "Light snow", "小雪", "小雪", "小雪")()
    "中雪" -> L("中雪", "Moderate snow", "中雪", "中雪", "中程度の雪")()
    "大雪" -> L("大雪", "Heavy snow", "大雪", "大雪", "大雪")()
    "暴雪" -> L("暴雪", "Blizzard", "暴雪", "暴雪", "暴雪")()
    "雾" -> L("雾", "Fog", "霧", "霧", "霧")()
    "冻雨" -> L("冻雨", "Freezing rain", "凍雨", "凍雨", "着氷雨")()
    "沙尘暴" -> L("沙尘暴", "Sandstorm", "沙塵暴", "沙塵暴", "砂嵐")()
    "小到中雨" -> L("小到中雨", "Light to moderate rain", "小到中雨", "小到中雨", "小雨から中雨")()
    "中到大雨" -> L("中到大雨", "Moderate to heavy rain", "中到大雨", "中到大雨", "中雨から大雨")()
    "大到暴雨" -> L("大到暴雨", "Heavy to torrential rain", "大到暴雨", "大到暴雨", "大雨から豪雨")()
    "暴雨到大暴雨" -> L("暴雨到大暴雨", "Torrential rain to downpour", "暴雨到大暴雨", "暴雨到大暴雨", "豪雨から集中豪雨")()
    "大暴雨到特大暴雨" -> L("大暴雨到特大暴雨", "Downpour to extreme rain", "大暴雨到特大暴雨", "大暴雨到特大暴雨", "豪雨から特大豪雨")()
    "小到中雪" -> L("小到中雪", "Light to moderate snow", "小到中雪", "小到中雪", "小雪から中雪")()
    "中到大雪" -> L("中到大雪", "Moderate to heavy snow", "中到大雪", "中到大雪", "中雪から大雪")()
    "大到暴雪" -> L("大到暴雪", "Heavy snow to blizzard", "大到暴雪", "大到暴雪", "大雪から暴雪")()
    "浮尘" -> L("浮尘", "Floating dust", "浮塵", "浮塵", "浮遊粉じん")()
    "扬沙" -> L("扬沙", "Blowing sand", "揚沙", "揚沙", "砂埃")()
    "强沙尘暴" -> L("强沙尘暴", "Severe sandstorm", "強沙塵暴", "強沙塵暴", "強い砂嵐")()
    "浓雾" -> L("浓雾", "Dense fog", "濃霧", "濃霧", "濃霧")()
    "大风" -> L("大风", "Strong wind", "大風", "大風", "強風")()
    "强浓雾" -> L("强浓雾", "Severe dense fog", "強濃霧", "強濃霧", "非常に濃い霧")()
    "霾" -> L("霾", "Haze", "霾", "霾", "スモッグ")()
    "中度霾" -> L("中度霾", "Moderate haze", "中度霧霾", "中度霧霾", "中程度のスモッグ")()
    "重度霾" -> L("重度霾", "Heavy haze", "重度霾", "重度霾", "重度の煙霧")()
    "严重霾" -> L("严重霾", "Severe haze", "嚴重霾", "嚴重霾", "深刻な煙霧")()
    "大雾" -> L("大雾", "Heavy fog", "大霧", "大霧", "濃霧")()
    "特强浓雾" -> L("特强浓雾", "Extremely dense fog", "特強濃霧", "特強濃霧", "極めて濃い霧")()
    "雨" -> L("雨", "Rain", "雨", "雨", "雨")()
    "雪" -> L("雪", "Snow", "雪", "雪", "雪")()
    "毛毛雨" -> L("毛毛雨", "Drizzle", "毛毛雨", "毛毛雨", "霧雨")()
    "冻毛毛雨" -> L("冻毛毛雨", "Freezing drizzle", "凍毛毛雨", "凍毛毛雨", "着氷性の霧雨")()
    "米雪" -> L("米雪", "Snow grains", "米雪", "米雪", "霧雪")()
    "强阵雨" -> L("强阵雨", "Heavy showers", "強陣雨", "強陣雨", "強いにわか雨")()
    "雷阵雨伴冰雹" -> L("雷阵雨伴冰雹", "Thunderstorms with hail", "雷陣雨伴冰雹", "雷陣雨伴冰雹", "雷雨とひょう")()
    else -> text
}
