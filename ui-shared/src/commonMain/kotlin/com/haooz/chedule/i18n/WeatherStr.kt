package com.haooz.chedule.i18n

/**
 * 天气详情页文案。
 *
 * 天气现象本身（"多云"/"小雨"）是**数据**不是文案，留在数据层（`weather/WeatherModels.kt`），
 * 这里只管界面骨架词与单位。
 */
object WeatherStr {

    // ── 数据源 ──
    val title = L("天气", "Weather", "天氣", "天氣", "天気")
    val updatedAt = L("更新于 %s", "Updated %s", "更新於 %s", "更新於 %s", "%s に更新")
    val refreshing = L("正在刷新", "Refreshing", "正在重新整理", "正在刷新", "更新中")
    val tapRefresh = L("点一下重新拉取", "Tap to refresh", "點一下重新拉取", "點一下重新拉取", "タップして再取得")
    val loading = L("正在获取天气…", "Loading weather…", "正在獲取天氣…", "正在獲取天氣…", "天気を取得中…")
    val failed = L("天气没拿到", "No weather data", "天氣沒拿到", "天氣沒拿到", "天気を取得できませんでした")
    val failedHint = L("网络或数据源抽风了，再试一次", "Network or the source hiccuped. Try again", "網路或資料來源抽風了，再試一次", "網絡或數據源抽風了，再試一次", "ネットワークかデータソースが不調です。もう一度お試しください")
    val retry = L("重试", "Retry", "重試", "重試", "再試行")
    val emptyHint = L("还没有天气数据，回今日页下拉一次", "No weather data yet — pull to refresh on the Today page", "還沒有天氣資料，回今日頁下拉一次", "還沒有天氣數據，回今日頁下拉一次", "天気データがまだありません。今日ページで一度下に引っ張って更新してください")
    val noDataField = L("—", "—", "—", "—", "—")

    // ── 实况 ──
    val feelsLike = L("体感 %s°", "Feels %s°", "體感 %s°", "體感 %s°", "体感 %s°")
    val feelsLikeLabel = L("体感", "Feels like", "體感", "體感", "体感温度")
    val highLow = L("最高 %s° · 最低 %s°", "H %s° · L %s°", "最高 %s° · 最低 %s°", "最高 %s° · 最低 %s°", "最高 %s° · 最低 %s°")
    val aqiShort = L("空气 %s", "AQI %s", "空氣 %s", "空氣 %s", "空気 %s")

    // ── 分区标题 ──
    val hourlyTitle = L("24 小时预报", "Next 24 hours", "24 小時預報", "24 小時預報", "24時間予報")
    val dailyTitle = L("未来 7 天预报", "7-day forecast", "未來 7 天預報", "未來 7 天預報", "今後7日間の予報")
    val nowcastTitle = L("短时降水", "Precipitation in the next 2 hours", "短時降水", "短時降水", "短時間の降水")
    val rainBig = L("大", "Heavy", "大", "大", "強い")
    val rainMedium = L("中", "Moderate", "中", "中", "中")
    val rainSmall = L("小", "Light", "小", "小", "小")
    val rainIn1Hour = L("1小时后", "In 1 h", "1小時後", "1小時後", "1時間後")
    val rainIn2Hours = L("2小时后", "In 2 h", "2小時後", "2小時後", "2時間後")
    val airTitle = L("空气质量", "Air quality", "空氣質量", "空氣質素", "空気質")
    val airHourlyTitle = L("24 小时空气", "Air over 24 h", "24 小時空氣", "24 小時空氣", "24時間の空気")
    val airUnits = L("单位 μg/m³（CO 为 mg/m³）", "μg/m³ (CO: mg/m³)", "單位 μg/m³（CO 為 mg/m³）", "單位 μg/m³（CO 為 mg/m³）", "単位 μg/m³（CO は mg/m³）")
    val indexTitle = L("生活指数", "Life indices", "生活指數", "生活指數", "生活指数")
    val detailTitle = L("详细数据", "Details", "詳細資料", "詳細數據", "詳細データ")
    val moreInfo = L("查看更多信息", "See more", "檢視更多資訊", "查看更多資訊", "詳細を見る")
    val alertTitle = L("气象预警", "Alerts", "氣象預警", "氣象預警", "気象警報")
    val alertIssued = L("%s 发布", "Issued at %s", "%s 釋出", "%s 發佈", "%s 発行")
    val alertSource = L("来源 · %s", "Source · %s", "來源 · %s", "來源 · %s", "ソース · %s")
    val alertExpand = L("展开全文", "Show all", "展開全文", "展開全文", "全文を表示")
    val alertCollapse = L("收起", "Show less", "收起", "收起", "折りたたむ")
    val sourceTitle = L("数据来源", "Sources", "資料來源", "數據來源", "情報源")

    // ── 时间词 ──
    val now = L("现在", "Now", "現在", "現在", "現在")

    /**
     * 逐小时标签：`9:00` / `10:00`（不带前导零）。用钟点而不是「几点」——
     * 一排数字在同一列里对齐，扫视比读汉字快。
     */
    fun hourLabel(hour: Int): String = "$hour:00"

    /** 时间轴上的「现在」游标。 */
    val current = L("当前", "Now", "當前", "當前", "現在")
    val today = L("今天", "Today", "今天", "今天", "今日")
    val tomorrow = L("明天", "Tomorrow", "明天", "明天", "明日")
    val dayAfterTomorrow = L("后天", "In 2 days", "後天", "後天", "明後日")
    val weekdaySunday = L("周日", "Sun", "週日", "週日", "日曜日")
    val weekdayMonday = L("周一", "Mon", "週一", "週一", "月曜日")
    val weekdayTuesday = L("周二", "Tue", "週二", "週二", "火曜日")
    val weekdayWednesday = L("周三", "Wed", "週三", "週三", "水")
    val weekdayThursday = L("周四", "Thu", "週四", "週四", "木曜日")
    val weekdayFriday = L("周五", "Fri", "週五", "週五", "金曜")
    val weekdaySaturday = L("周六", "Sat", "週六", "週六", "土曜")

    fun weekday(index: Int): String = when (index) {
        0 -> weekdaySunday()
        1 -> weekdayMonday()
        2 -> weekdayTuesday()
        3 -> weekdayWednesday()
        4 -> weekdayThursday()
        5 -> weekdayFriday()
        else -> weekdaySaturday()
    }

    // ── 指标名 ──
    val humidity = L("湿度", "Humidity", "溼度", "濕度", "湿度")
    val pressure = L("气压", "Pressure", "氣壓", "氣壓", "気圧")
    val visibility = L("能见度", "Visibility", "能見度", "能見度", "視程")
    val uvIndex = L("紫外线", "UV index", "紫外線", "紫外線", "紫外線")
    val wind = L("风", "Wind", "風", "風", "風")
    val dewPoint = L("露点", "Dew point", "露點", "露點", "露点")
    val cloudCover = L("云量", "Cloud cover", "雲量", "雲量", "雲量")
    val precipitation = L("降水", "Precipitation", "降水", "降水", "降水")
    val sunrise = L("日出", "Sunrise", "日出", "日出", "日の出")
    val sunriseSunset = L("日出 / 日落", "Sunrise / sunset", "日出 / 日落", "日出 / 日落", "日の出 / 日没")
    val sunset = L("日落", "Sunset", "日落", "日落", "日の入り")
    val rainChance = L("降水概率", "Chance of rain", "降水機率", "降水概率", "降水確率")
    val gust = L("阵风", "Gust", "陣風", "陣風", "突風")

    // ── 单位 ──
    val unitCelsius = L("°C", "°C", "°C", "°C", "°C")
    val unitKm = L("km", "km", "km", "km", "km")
    val unitHpa = L("hPa", "hPa", "hPa", "hPa", "hPa")
    val unitKmh = L("km/h", "km/h", "km/h", "km/h", "km/h")
    val unitMm = L("mm", "mm", "mm", "mm", "mm")
    val unitPercent = L("%", "%", "%", "%", "%")

    // ── 详细数据瓦片：一句话解读 ──

    /** 紫外线一句话（MIUI 口径：档位 + 该怎么做）。 */
    fun uvCaption(uv: Int?): String = when {
        uv == null -> ""
        uv <= 2 -> L("较弱，无需防晒", "Low, no sunscreen", "較弱，無需防曬", "較弱，無需防曬", "弱い、日焼け止めは不要")()
        uv <= 5 -> L("中等，建议防晒", "Moderate, use sunscreen", "中等，建議防曬", "中等，建議防曬", "中程度、日焼け止めをおすすめします")()
        uv <= 7 -> L("较强，注意防晒", "High, protect your skin", "較強，注意防曬", "較強，注意防曬", "やや強い、日焼け対策を")()
        uv <= 10 -> L("很强，尽量避开正午", "Very high, avoid midday", "很強，儘量避開正午", "很強，儘量避開正午", "非常に強い。正午は避けてください")()
        else -> L("极强，避免长时间户外", "Extreme, stay indoors", "極強，避免長時間戶外", "極強，避免長時間户外", "極めて強い。長時間の屋外活動は避けてください")()
    }

    fun humidityCaption(humidity: Int?): String = when {
        humidity == null -> ""
        humidity < 30 -> L("干燥，注意补水", "Dry, drink water", "乾燥，注意補水", "乾燥，注意補水", "乾燥気味、水分補給を")()
        humidity <= 60 -> L("舒适，体感宜人", "Comfortable", "舒適，體感宜人", "舒適，體感宜人", "快適、過ごしやすい")()
        humidity <= 80 -> L("偏潮，略显闷", "Humid and muggy", "偏潮，略顯悶", "偏潮，略顯悶", "やや湿気が多く、少し蒸し暑い")()
        else -> L("潮湿，注意通风", "Very humid, ventilate", "潮溼，注意通風", "潮濕，注意通風", "湿気が多い、換気に気をつけて")()
    }

    /** 露点一句话：露点 16℃ 起开始发闷、24℃ 起汗不容易干。 */
    fun dewCaption(dewC: Double?): String = when {
        dewC == null -> ""
        dewC < 0 -> L("极干，注意补水", "Very dry — stay hydrated", "極幹，注意補水", "極幹，注意補水", "非常に乾燥しています。水分補給を忘れずに")()
        dewC < 10 -> L("干爽，体感舒服", "Dry and crisp", "乾爽，體感舒服", "乾爽，體感舒服", "さらりとしていて体感も快適")()
        dewC < 16 -> L("舒适，体感宜人", "Comfortable", "舒適，體感宜人", "舒適，體感宜人", "快適、過ごしやすい")()
        dewC < 20 -> L("开始发闷", "Slightly muggy", "開始發悶", "開始發悶", "蒸し暑くなってきました")()
        dewC < 24 -> L("闷，汗不易干", "Muggy", "悶，汗不易幹", "悶，汗不易幹", "蒸し暑く、汗が乾きにくい")()
        else -> L("非常闷热", "Very muggy", "非常悶熱", "非常悶熱", "非常に蒸し暑い")()
    }

    fun feelsCaption(feelsC: Double?): String = when {
        feelsC == null -> ""
        feelsC < 0 -> L("寒冷，注意保暖", "Freezing, bundle up", "寒冷，注意保暖", "寒冷，注意保暖", "寒さが厳しい、暖かくして")()
        feelsC < 10 -> L("偏冷，注意添衣", "Cold, dress warmer", "偏冷，注意添衣", "偏冷，注意添衣", "やや寒い、服装に気をつけて")()
        feelsC < 18 -> L("凉爽，体感舒适", "Cool and pleasant", "涼爽，體感舒適", "涼爽，體感舒適", "涼しく、体感も快適")()
        feelsC < 26 -> L("舒适，体感宜人", "Comfortable", "舒適，體感宜人", "舒適，體感宜人", "快適、過ごしやすい")()
        feelsC < 30 -> L("偏热，注意防暑", "Warm, stay hydrated", "偏熱，注意防暑", "偏熱，注意防暑", "やや暑め、熱中症に注意")()
        else -> L("炎热，减少外出", "Hot, limit time outside", "炎熱，減少外出", "炎熱，減少外出", "暑い。外出は控えめに")()
    }

    fun visibilityCaption(km: Double?): String = when {
        km == null -> ""
        km >= 20.0 -> L("通透，视野极佳", "Crystal clear", "通透，視野極佳", "通透，視野極佳", "透き通っていて、視界がとても良い")()
        km >= 10.0 -> L("良好，视野清晰", "Good visibility", "良好，視野清晰", "良好，視野清晰", "良好、視界がクリアです")()
        km >= 5.0 -> L("一般，略有薄雾", "Fair, slightly hazy", "一般，略有薄霧", "一般，略有薄霧", "晴れ、薄霧が少し")()
        else -> L("较差，注意行车", "Poor visibility", "較差，注意行車", "較差，注意行車", "状態が悪い、運転に注意")()
    }

    /** 日落瓦片上那句倒计时（"7小时9分钟后"）。 */
    fun inHoursMinutes(hours: Int, minutes: Int): String = when {
        hours <= 0 -> L("%d分钟后", "in %dm", "%d分鐘後", "%d分鐘後", "%d分後")(minutes)
        minutes <= 0 -> L("%d小时后", "in %dh", "%d小時後", "%d小時後", "%d時間後")(hours)
        else -> L("%d小时%d分钟后", "in %dh %dm", "%d小時%d分鐘後", "%d小時%d分鐘後", "%d時間%d分後")(hours, minutes)
    }

    val sunHasSet = L("已日落", "After sunset", "已日落", "已日落", "日没後")
    val pressureLow = L("低", "Low", "低", "低", "低")
    val pressureHigh = L("高", "High", "高", "高", "高い")

    // ── 趋势面板 ──
    val trendHourlyTitle = L("未来 24 小时", "Next 24 hours", "未來 24 小時", "未來 24 小時", "今後24時間")
    val trendDailyTitle = L("未来 7 天预报", "7-day forecast", "未來 7 天預報", "未來 7 天預報", "今後7日間の予報")
    val trendEmpty = L("数据源只给了当前读数，没有逐时 / 逐日预报", "The data source only provides the current reading, with no hourly or daily forecast", "資料來源只給了當前讀數，沒有逐時 / 逐日預報", "數據源只給了當前讀數，沒有逐時 / 逐日預報", "データソースからは現在の値のみ提供され、1時間ごと・1日ごとの予報はありません")
    val trendTapHint = L("点开看走势", "Tap for the trend", "點開看走勢", "點開看走勢", "タップして推移を見る")
    val daylight = L("日照", "Daylight", "日照", "日照", "日照時間")

    fun trendRange(high: String, low: String): String = L("最高 %s · 最低 %s", "High %s · Low %s", "最高 %s · 最低 %s", "最高 %s · 最低 %s", "最高 %s · 最低 %s")(high, low)


    fun trendTitle(name: String): String = L("%s走势", "%s trend", "%s走勢", "%s走勢", "%s の推移")(name)

    /** 7 天日照行："06:16 → 17:25"。 */
    fun sunSpan(rise: String, set: String): String = L("%s → %s", "%s → %s", "%s → %s", "%s → %s", "%s → %s")(rise, set)

    /** 日照时长："11小时9分"。 */
    fun hoursMinutes(hours: Int, minutes: Int): String = L("%d小时%d分", "%dh %dm", "%d小時%d分", "%d小時%d分", "%d時間%d分")(hours, minutes)

    // ── 空气质量 ──
    val primaryPollutant = L("首要污染物", "Main pollutant", "首要汙染物", "首要污染物", "主要汚染物質")
    val primaryPollutantFormat = L("首要污染物 %s", "Main pollutant %s", "首要汙染物 %s", "首要污染物 %s", "主要汚染物質 %s")

    fun primaryPollutantValue(name: String): String = primaryPollutantFormat(name)
    val aqiMissing = L("数据源没有给 AQI，只列浓度", "No AQI from sources; concentrations only", "資料來源沒有給 AQI，只列濃度", "數據源沒有給 AQI，只列濃度", "データソースに AQI がなく、濃度のみ示されています")

    // ── 底部详情面板 ──
    val daytime = L("白天", "Day", "白天", "白天", "日中")
    val nighttime = L("夜间", "Night", "夜間", "夜間", "夜間")
    val allDaysTitle = L("每日详情", "Daily details", "每日詳情", "每日詳情", "毎日の詳細")

    fun monthDay(month: Int, day: Int): String = L("%d月%d日", "%d/%d", "%d月%d日", "%d月%d日", "%d月%d日")(month, day)

    // ── 其它 ──
    val emptyIndices = L("这个位置的生活指数暂时没有", "No life indices for this location", "這個位置的生活指數暫時沒有", "這個位置的生活指數暫時沒有", "この場所の生活指数はまだありません")
    val multiSourceNote = L("多家源加权融合，温度取中位数", "Weighted blend; temperature is a weighted median", "多家源加權融合，溫度取中位數", "多家源加權融合，温度取中位數", "複数の情報源を重み付けで統合し、気温は中央値を採用")
    val singleSourceNote = L("单一数据源，未融合", "Single source, not blended", "單一資料來源，未融合", "單一數據源，未融合", "単一の情報源、未統合")

    // ── 设置页：数据源选项 ──
    val sourceFusion = L("多源融合（推荐）", "Multi-source blend (recommended)", "多源融合（推薦）", "多源融合（推薦）", "複数ソースの統合（おすすめ）")
    val sourceXiaomi = L("小米天气", "Xiaomi Weather", "小米天氣", "小米天氣", "Xiaomi 天気")
    val sourceWeatherCn = L("中国天气网", "Weather.com.cn", "中國天氣網", "中國天氣網", "中国天気網")
    val sourceOpenMeteo = L("Open-Meteo", "Open-Meteo", "Open-Meteo", "Open-Meteo", "Open-Meteo")
}