package com.haooz.chedule.i18n

import com.haooz.chedule.data.calendar.BriefingCoursePlan
import com.haooz.chedule.data.calendar.BriefingCourseRhythm
import com.haooz.chedule.data.calendar.BriefingDayPart
import com.haooz.chedule.data.calendar.BriefingVariation
import com.haooz.chedule.data.calendar.BriefingLunarFestival
import com.haooz.chedule.data.calendar.SolarTerm

/** 今日页简报卡：按日期身份、当前时段与全天安排组合出的「主句 + 说明」。 */
internal object TodayBriefingStr {

    data class DayLine(val statement: String, val note: String)

    private val todayIsTemplate = L("今天是%s", "Today is %s", "今天是%s", "今日係%s", "今日は%s")

    fun todayIs(name: String): String = todayIsTemplate(name)

    // ── 公历特殊日子 ──
    private val newYearName = L("元旦", "New Year's Day", "元旦", "元旦", "元日")
    private val newYearNote = L(
        "新年快乐，新一年继续加油",
        "Happy New Year — keep going strong",
        "新年快樂，新一年繼續加油",
        "新年快樂，新一年繼續加油",
        "新年おめでとう、今年も頑張ろう",
    )
    private val newYearEveName = L("跨年夜", "New Year's Eve", "跨年夜", "除夕夜", "大みそか")
    private val newYearEveNote = L(
        "新的一年马上到，把遗憾留在今年",
        "The new year is almost here — leave regrets in this one",
        "新的一年馬上到，把遺憾留在今年",
        "新一年就到，將遺憾留喺今年",
        "もうすぐ新年、後悔は今年に置いていこう",
    )

    val newYearLine = DayLine(todayIs(newYearName()), newYearNote())
    val newYearEveLine = DayLine(todayIs(newYearEveName()), newYearEveNote())

    // ── 农历节日 ──
    private val festivalNames = mapOf(
        "除夕" to L("除夕", "Lunar New Year's Eve", "除夕", "除夕", "大みそか"),
        "春节" to L("春节", "Lunar New Year", "春節", "春節", "春節"),
        "元宵节" to L("元宵节", "Lantern Festival", "元宵節", "元宵節", "元宵節"),
        "端午节" to L("端午节", "Dragon Boat Festival", "端午節", "端午節", "端午の節句"),
        "中秋节" to L("中秋节", "Mid-Autumn Festival", "中秋節", "中秋節", "中秋節"),
        "重阳节" to L("重阳节", "Double Ninth Festival", "重陽節", "重陽節", "重陽の節句"),
        "腊八节" to L("腊八节", "Laba Festival", "臘八節", "臘八節", "臘八節"),
    )
    private val festivalNotes = mapOf(
        "除夕" to L("年夜饭别吃太撑，守岁量力而行", "Enjoy the reunion dinner — and don't stay up too late", "年夜飯別吃太撐，守歲量力而行", "年夜飯唔好食太飽，守歲量力而為", "年夜ご飯はほどほどに、夜更かしも無理せず"),
        "春节" to L("新年快乐，红包和祝福都收好", "Happy New Year — enjoy the red packets", "新年快樂，紅包和祝福都收好", "新年快樂，利是同祝福都收好", "明けましておめでとう、お年玉を忘れずに"),
        "元宵节" to L("汤圆吃几个意思一下就好", "A few tangyuan is all the luck you need", "湯圓吃幾個意思一下就好", "湯圓食幾粒應下節就好", "元宵は少し食べれば十分"),
        "端午节" to L("粽子趁热吃，端午安康", "Have a zongzi while it's hot", "粽子趁熱吃，端午安康", "粽趁熱食，端午安康", "ちまきは温かいうちに"),
        "中秋节" to L("月亮很圆，记得吃月饼", "The moon is full — don't forget the mooncakes", "月亮很圓，記得吃月餅", "月亮好圓，記得食月餅", "月がきれい、月餅も忘れずに"),
        "重阳节" to L("登高望远，记得给家里打个电话", "Climb high, look far — and call home", "登高望遠，記得給家裡打個電話", "登高望遠，記得打個電話返屋企", "高い所に登って、家にも電話しよう"),
        "腊八节" to L("喝碗腊八粥，年味就来了", "A bowl of Laba porridge brings the New Year closer", "喝碗臘八粥，年味就來了", "飲碗臘八粥，年味就到", "臘八粥を一碗、お正月が近づく"),
    )

    private fun festivalLine(key: String): DayLine =
        DayLine(todayIs(festivalNames.getValue(key)()), festivalNotes.getValue(key)())

    fun lunarFestivalLine(festival: BriefingLunarFestival): DayLine {
        val key = when (festival) {
            BriefingLunarFestival.NEW_YEARS_EVE -> "除夕"
            BriefingLunarFestival.SPRING_FESTIVAL -> "春节"
            BriefingLunarFestival.LANTERN_FESTIVAL -> "元宵节"
            BriefingLunarFestival.DRAGON_BOAT_FESTIVAL -> "端午节"
            BriefingLunarFestival.MID_AUTUMN_FESTIVAL -> "中秋节"
            BriefingLunarFestival.DOUBLE_NINTH_FESTIVAL -> "重阳节"
            BriefingLunarFestival.LABA_FESTIVAL -> "腊八节"
        }
        return festivalLine(key)
    }

    // ── 二十四节气 ──
    private val solarTermNames: List<L10n> = listOf(
        L("小寒", "Minor Cold", "小寒", "小寒", "小寒"),
        L("大寒", "Major Cold", "大寒", "大寒", "大寒"),
        L("立春", "Start of Spring", "立春", "立春", "立春"),
        L("雨水", "Rain Water", "雨水", "雨水", "雨水"),
        L("惊蛰", "Awakening of Insects", "驚蟄", "驚蟄", "啓蟄"),
        L("春分", "Spring Equinox", "春分", "春分", "春分"),
        L("清明", "Pure Brightness", "清明", "清明", "清明"),
        L("谷雨", "Grain Rain", "穀雨", "穀雨", "穀雨"),
        L("立夏", "Start of Summer", "立夏", "立夏", "立夏"),
        L("小满", "Grain Full", "小滿", "小滿", "小満"),
        L("芒种", "Grain in Ear", "芒種", "芒種", "芒種"),
        L("夏至", "Summer Solstice", "夏至", "夏至", "夏至"),
        L("小暑", "Minor Heat", "小暑", "小暑", "小暑"),
        L("大暑", "Major Heat", "大暑", "大暑", "大暑"),
        L("立秋", "Start of Autumn", "立秋", "立秋", "立秋"),
        L("处暑", "End of Heat", "處暑", "處暑", "処暑"),
        L("白露", "White Dew", "白露", "白露", "白露"),
        L("秋分", "Autumn Equinox", "秋分", "秋分", "秋分"),
        L("寒露", "Cold Dew", "寒露", "寒露", "寒露"),
        L("霜降", "Frost's Descent", "霜降", "霜降", "霜降"),
        L("立冬", "Start of Winter", "立冬", "立冬", "立冬"),
        L("小雪", "Light Snow", "小雪", "小雪", "小雪"),
        L("大雪", "Heavy Snow", "大雪", "大雪", "大雪"),
        L("冬至", "Winter Solstice", "冬至", "冬至", "冬至"),
    )
    private val solarTermNotes: List<L10n> = listOf(
        L("冷空气到货，秋裤请签收", "Cold snap delivered — winter layers required", "冷空氣到貨，秋褲請簽收", "冷空氣到貨，秋褲請簽收", "寒波到着、防寒を忘れずに"),
        L("一年最冷，被窝封印最强", "The coldest stretch — the blanket seal is strongest", "一年最冷，被窩封印最強", "一年最凍，被窩封印最強", "一年で一番寒い時期、布団の封印も最強"),
        L("春天开工了，你的计划呢", "Spring is back on duty — how about your plans?", "春天開工了，你的計劃呢", "春天開工喇，你嘅計劃呢", "春が始動、あなたの計画は？"),
        L("雨水增多，出门记得带伞", "More rain ahead — grab an umbrella", "雨水增多，出門記得帶傘", "雨水多咗，出街記得帶遮", "雨が増える季節、傘を忘れずに"),
        L("春雷一响，春困也上岗", "Spring thunder wakes the bugs — and the sleepiness", "春雷一響，春困也上崗", "春雷一響，春困都返工", "春雷とともに眠気も登場"),
        L("昼夜平分，早八和晚课也是", "Equal day and night — early and evening classes too", "晝夜平分，早八和晚課也是", "日夜平分，早八同晚堂都係", "昼夜平分、朝も夜も授業は半分ずつ"),
        L("清明时节，踏青别忘作业", "Qingming — go outdoors, but don't forget homework", "清明時節，踏青別忘作業", "清明時節，行山別忘做功課", "清明の頃、外出しても課題は忘れずに"),
        L("谷雨落，春困更理直气壮", "Grain Rain falls, and spring sleepiness gets bolder", "穀雨落，春困更理直氣壯", "穀雨落，春困更加理直氣壯", "穀雨が降り、春の眠気も堂々と"),
        L("夏天上线，冰饮开始上场", "Summer is on — iced drinks enter the game", "夏天上線，冰飲開始上場", "夏天上線，凍飲開始出場", "夏本番、冷たい飲み物の出番"),
        L("小满刚刚好，别给自己加满", "Just enough is perfect — don't overfill your plate", "小滿剛剛好，別給自己加滿", "小滿啱啱好，唔好逼到自己太滿", "小満はちょうどいい、詰め込みすぎず"),
        L("忙种忙种，忙而不乱", "Sow busy, stay steady", "忙種忙種，忙而不亂", "忙種忙種，忙而不亂", "忙しくても、落ち着いて"),
        L("白昼最长，早八显得更早", "The longest day makes 8 a.m. feel even earlier", "白晝最長，早八顯得更早", "日晝最長，早八顯得仲早", "昼が一番長い日、朝8時はもっと早く感じる"),
        L("小暑一过，空调成了刚需", "Past Minor Heat, AC is a must", "小暑一過，空調成了剛需", "小暑一過，冷氣變成必需品", "小暑を過ぎ、エアコンが必需品に"),
        L("一年最热，命是空调给的", "Hottest days — thank the AC", "一年最熱，命是空調給的", "一年最熱，條命係冷氣畀嘅", "一年で一番暑い、命はエアコンから"),
        L("立秋了，奶茶可以换个理由喝", "Autumn begins — feel free to toast with milk tea", "立秋了，奶茶可以換個理由喝", "立秋喇，奶茶可以換個理由飲", "立秋、ミルクティーを飲む口実ができた"),
        L("暑气退场，开学也该热身了", "The heat is leaving — warm up for the new term", "暑氣退場，開學也該熱身了", "暑氣退場，開學都應該熱下身", "暑さが退き、新学期の準備を"),
        L("白露生凉，早晚记得添衣", "White Dew brings cool air — layer up morning and night", "白露生涼，早晚記得添衣", "白露生涼，早晚記得添衫", "白露で涼しくなり、朝晩は上着を"),
        L("秋分昼夜平分，秋裤也该上分", "Autumn Equinox: equal day and night — time to level up your layers", "秋分晝夜平分，秋褲也該上分", "秋分晝夜平分，秋褲都應該上分", "秋分、昼と夜が半分ずつ、重ね着の出番"),
        L("寒露到，露水凉，外套别忘了", "Cold Dew arrives — bring that jacket", "寒露到，露水涼，外套別忘了", "寒露到，露水凍，外套唔好漏", "寒露、露が冷たい、上着を忘れずに"),
        L("霜降了，秋天最后一口甜", "First frost — autumn's last sweet bite", "霜降了，秋天最後一口甜", "霜降喇，秋天最後一口甜", "霜降、秋の最後の甘いひとくち"),
        L("立冬了，被窝开始收过路费", "Winter starts — your blanket starts charging rent", "立冬了，被窩開始收過路費", "立冬喇，被窩開始收過路費", "立冬、布団が通行料を請求し始める"),
        L("小雪未雪，但风已经认真了", "No snow yet, but the wind means business", "小雪未雪，但風已經認真了", "小雪未雪，但風已經認真", "小雪、雪はまだでも風は本気"),
        L("大雪时节，适合喝口热的", "Heavy Snow season — time for something hot", "大雪時節，適合喝口熱的", "大雪時節，啱飲返啖熱嘅", "大雪の頃、温かいものを一杯"),
        L("白昼最短，吃好睡好", "Shortest day of the year — eat well, sleep well", "白晝最短，吃好睡好", "日晝最短，食好瞓好", "一年で一番昼が短い、食べてよく寝よう"),
    )

    fun solarTermNote(term: SolarTerm): String = solarTermNotes[term.index]()

    fun solarTermLine(term: SolarTerm): DayLine =
        DayLine(todayIs(solarTermNames[term.index]()), solarTermNotes[term.index]())

    // ── 纪念日 / 民俗（与装饰层同一套日期规则；按中文键取，判定在 TodayBriefing）──
    private val observanceNames: Map<String, L10n> = mapOf(
        "劳动节" to L("劳动节", "Labour Day", "勞動節", "勞動節", "メーデー"),
        "植树节" to L("植树节", "Arbor Day", "植樹節", "植樹節", "植樹の日"),
        "青年节" to L("青年节", "Youth Day", "青年節", "青年節", "青年の日"),
        "儿童节" to L("儿童节", "Children's Day", "兒童節", "兒童節", "こどもの日"),
        "教师节" to L("教师节", "Teachers' Day", "教師節", "教師節", "教師の日"),
        "圣诞节" to L("圣诞节", "Christmas Day", "聖誕節", "聖誕節", "クリスマス"),
        "情人节" to L("情人节", "Valentine's Day", "情人節", "情人節", "バレンタインデー"),
        "愚人节" to L("愚人节", "April Fools' Day", "愚人節", "愚人節", "エイプリルフール"),
        "母亲节" to L("母亲节", "Mother's Day", "母親節", "母親節", "母の日"),
        "父亲节" to L("父亲节", "Father's Day", "父親節", "父親節", "父の日"),
        "七夕" to L("七夕", "Qixi Festival", "七夕", "七夕", "七夕"),
        "小年" to L("小年", "Little New Year", "小年", "小年", "小正月"),
        "龙抬头" to L("龙抬头", "Dragon Head-Raising Day", "龍抬頭", "龍抬頭", "二月二"),
        "双十一" to L("双十一", "Singles' Day", "雙十一", "雙十一", "独身の日"),
        "万圣夜" to L("万圣夜", "Halloween", "萬聖夜", "萬聖夜", "ハロウィン"),
        "妇女节" to L("妇女节", "International Women's Day", "婦女節", "婦女節", "国際女性デー"),
        "护士节" to L("护士节", "Nurses' Day", "護士節", "護士節", "看護の日"),
        "建党节" to L("建党节", "CPC Founding Day", "建黨節", "建黨節", "建党記念日"),
        "建军节" to L("建军节", "Army Day", "建軍節", "建軍節", "建軍記念日"),
        "记者节" to L("记者节", "Journalists' Day", "記者節", "記者節", "新聞記者デー"),
        "消防日" to L("消防日", "Fire Safety Day", "消防日", "消防日", "防火の日"),
        "烈士纪念日" to L("烈士纪念日", "Martyrs' Day", "烈士紀念日", "烈士紀念日", "烈士追悼の日"),
        "国家公祭日" to L("国家公祭日", "National Memorial Day", "國家公祭日", "國家公祭日", "国家追悼の日"),
        "读书日" to L("读书日", "World Book Day", "讀書日", "讀書日", "世界図書の日"),
        "博物馆日" to L("博物馆日", "International Museum Day", "博物館日", "博物館日", "国際博物館の日"),
        "中元节" to L("中元节", "Zhongyuan Festival", "中元節", "中元節", "中元"),
        "寒衣节" to L("寒衣节", "Hanyi Festival", "寒衣節", "寒衣節", "寒衣"),
        "下元节" to L("下元节", "Xiayuan Festival", "下元節", "下元節", "下元"),
        "上巳节" to L("上巳节", "Shangsi Festival", "上巳節", "上巳節", "上巳"),
        "寒食节" to L("寒食节", "Hanshi Festival", "寒食節", "寒食節", "寒食"),
        "感恩节" to L("感恩节", "Thanksgiving Day", "感恩節", "感恩節", "感謝祭"),
    )
    private val observanceNotes: Map<String, L10n> = mapOf(
        "劳动节" to L("劳动最光荣，今天也辛苦了", "Labour deserves the credit — nice work today", "勞動最光榮，今天也辛苦了", "勞動最光榮，今日都辛苦喇", "働くことは尊い、今日もお疲れさま"),
        "植树节" to L("种树最好的时间是十年前，其次是今天", "The best time to plant a tree was ten years ago — the second best is today", "種樹最好的時間是十年前，其次是今天", "種樹最好嘅時間係十年前，其次係今日", "木を植えるベストな時は十年前、次は今日"),
        "青年节" to L("年轻就是本钱，今天也去闯一闯", "Youth is your capital — go make a move today", "年輕就是本錢，今天也去闖一闖", "後生就係本錢，今日都去闖一闖", "若さは資本、今日も一歩踏み出そう"),
        "儿童节" to L("童心未泯，作业照写", "Keep the kid in you — homework still counts", "童心未泯，作業照寫", "童心未泯，功課照做", "童心を忘れずに、課題はちゃんと"),
        "教师节" to L("别忘了给老师发句节日快乐", "Don't forget to thank a teacher today", "別忘了給老師發句節日快樂", "唔好唔記得同老師講句節日快樂", "先生方に一言おめでとうを"),
        "圣诞节" to L("圣诞快乐，礼物和期末都别落下", "Merry Christmas — gifts and finals both", "聖誕快樂，禮物和期末都別落下", "聖誕快樂，禮物同期末都唔好漏", "メリークリスマス、贈り物も期末も忘れずに"),
        "情人节" to L("有对象的甜，没对象的也自在", "Couples get the sweets — singles get the peace", "有對象的甜，沒對象的也自在", "有伴嘅甜，冇伴嘅都自在", "恋人は甜蜜、独身も気まま"),
        "愚人节" to L("今天说的话，先打个折", "Take everything said today with a pinch of salt", "今天說的話，先打個折", "今日講嘅嘢，先打個折", "今日の話は話半分で"),
        "母亲节" to L("记得给妈妈打个电话", "Call your mom today", "記得給媽媽打個電話", "記得同媽媽打個電話", "お母さんに電話しよう"),
        "父亲节" to L("记得跟爸爸说声辛苦了", "Tell dad thanks for the hard work", "記得跟爸爸說聲辛苦了", "記得同爸爸講聲辛苦喇", "父に「お疲れさま」を"),
        "七夕" to L("鹊桥今晚搭好，愿望可以先许", "The magpie bridge is up tonight — make a wish", "鵲橋今晚搭好，願望可以先許", "鵲橋今晚搭好，願望可以先許", "今夜は鵲の橋、願い事でも"),
        "小年" to L("祭灶扫尘，年的序幕拉开", "Kitchen god and broom time — the New Year is warming up", "祭灶掃塵，年的序幕拉開", "祭灶掃塵，年嘅序幕拉開", "灶の神と大掃除、お正月が近づく"),
        "龙抬头" to L("二月二剃头，图个好彩头", "Haircut day — a fresh start by tradition", "二月二剃頭，圖個好彩頭", "二月二飛髮，攞個好意頭", "二月二は散髪の日、さっぱりと"),
        "双十一" to L("购物车可以清，作业别清", "Clear the cart, not the homework", "購物車可以清，作業別清", "購物車可以清，功課唔好清", "カートは空にして、課題は残して"),
        "万圣夜" to L("今晚出门记得带点糖", "Bring some candy if you go out tonight", "今晚出門記得帶點糖", "今晚出街記得帶啲糖", "今夜出かけるなら飴を少し"),
        "妇女节" to L("今天记得对身边的她说声辛苦了", "Say thanks to the women around you today", "今天記得對身邊的她說聲辛苦了", "今日記得同身邊嘅佢講聲辛苦", "今日は身近な女性にお疲れさまを"),
        "护士节" to L("白衣天使辛苦了", "Thank the nurses around you", "白衣天使辛苦了", "白衣天使辛苦喇", "看護師さんに感謝を"),
        "建党节" to L("初心不忘，使命在肩", "Stay true to the original aspiration", "初心不忘，使命在肩", "初心不忘，使命在肩", "初心を忘れず、使命を胸に"),
        "建军节" to L("致敬最可爱的人", "Salute to those who serve", "致敬最可愛的人", "致敬最可愛嘅人", "守護する人々へ敬意を"),
        "记者节" to L("记得新闻是怎么来的", "Remember where the news comes from", "記得新聞是怎麼來的", "記得新聞係點嚟嘅", "ニュースの源を忘れずに"),
        "消防日" to L("用火用电多留个心", "Stay alert with fire and power", "用火用電多留個心", "用火用電多留個心", "火と電気、気をつけて"),
        "烈士纪念日" to L("今天的安稳，是有人换来的", "Today's peace was bought by others", "今天的安穩，是有人換來的", "今日嘅安穩，係有人換返嚟嘅", "今日の平穏は誰かが築いたもの"),
        "国家公祭日" to L("铭记历史，珍惜当下", "Remember history, cherish today", "銘記歷史，珍惜當下", "銘記歷史，珍惜當下", "歴史を胸に、今日を大切に"),
        "读书日" to L("今天翻两页，比收藏有用", "Read two pages today — better than bookmarking", "今天翻兩頁，比收藏有用", "今日揭兩頁，好過收藏", "今日は二ページ、栞より有効"),
        "博物馆日" to L("有空去趟博物馆，比刷手机值", "A museum visit beats scrolling today", "有空去趟博物館，比刷手機值", "得閒去趟博物館，好過碌手機", "博物館に出かけよう、スマホより有意義"),
        "中元节" to L("河边放盏灯，寄托一份思念", "Float a lantern, send a thought", "河邊放盞燈，寄託一份思念", "河邊放盞燈，寄託一份思念", "川辺で灯籠流し、思いを寄せて"),
        "寒衣节" to L("天凉了，记得添衣", "It's getting cold — layer up", "天涼了，記得添衣", "天涼喇，記得添衫", "冷え込む季節、重ね着を"),
        "下元节" to L("点一盏灯，愿日子亮堂", "Light a lantern for brighter days", "點一盞燈，願日子亮堂", "點一盞燈，願日子亮堂", "灯籠に火を、明るい毎日を"),
        "上巳节" to L("天气正好，出门走走", "The weather's right — go outside", "天氣正好，出門走走", "天氣啱啱好，出街行下", "気候のよい季節、外へ出よう"),
        "寒食节" to L("冷食一天，青团管够", "Cold food day — qingtuan to your fill", "冷食一天，青團管夠", "冷食一日，青團管夠", "寒食の日、青団をどうぞ"),
        "感恩节" to L("今天适合说声谢谢", "Today is a good day to say thanks", "今天適合說聲謝謝", "今日啱講聲多謝", "今日は「ありがとう」を"),
    )

    /** 纪念日 / 民俗的「主句 + 说明」；键不在表里时返回 null，交给上层退回原身份文案。 */
    fun observanceLine(key: String): DayLine? {
        val name = observanceNames[key] ?: return null
        val note = observanceNotes[key] ?: return null
        return DayLine(todayIs(name()), note())
    }

    // ── 节假日 / 调休 / 周末 / 普通日 ──
    private val holidayDayWithName = L("%s假期第 %d 天", "%s · day %d", "%s假期第 %d 天", "%s假期第 %d 天", "%s 連休%d日目")
    private val holidayShortNote = L("好好休息", "Enjoy the day off", "好好休息", "好好休息", "ゆっくり休もう")

    fun holidayLine(
        name: String,
        dayIndex: Int,
        totalDays: Int,
        qingmingNote: String? = null,
        classesToday: Boolean = false,
    ): DayLine {
        val baseNote = when {
            qingmingNote != null -> qingmingNote
            totalDays > 1 -> holidayDayWithName(name, dayIndex, totalDays)
            else -> holidayShortNote()
        }
        val note = if (classesToday) joinClauses(listOf(baseNote, holidayWithClassesClause())) else baseNote
        return DayLine(todayIs(name), note)
    }

    val workswapLine = DayLine(
        L("今天调休上课", "Today is a make-up class day", "今天調休上課", "今日補班補課", "今日は振替授業日")(),
        L("别把闹钟关了", "Don't turn off the alarm", "別把鬧鐘關了", "唔好熄咗個鬧鐘", "アラームは切らないで")(),
    )

    private fun pick(variants: List<L10n>, seed: Long, salt: Int): L10n =
        variants[BriefingVariation.index(seed, salt, variants.size)]

    // ── 普通日 / 时段主句（不要出现周几，顶栏已有） ──
    private val dayPartHeadlinePools: Map<BriefingDayPart, List<L10n>> = mapOf(
        BriefingDayPart.NIGHT to listOf(
            L("夜深了", "Late night", "夜深了", "夜深喇", "夜更け"),
            L("夜已深", "Deep into the night", "夜已深", "夜已經好深", "夜も深い"),
            L("安静的深夜", "Quiet late hours", "安靜的深夜", "靜靜嘅深夜", "静かな深夜"),
        ),
        BriefingDayPart.EARLY_MORNING to listOf(
            L("清晨好", "Early morning", "清晨好", "朝早好", "早朝"),
            L("早上好", "Good morning", "早上好", "早晨", "おはよう"),
            L("新的一天开始了", "A new day begins", "新的一天開始了", "新一日開始喇", "新しい一日の始まり"),
        ),
        BriefingDayPart.MORNING to listOf(
            L("上午好", "Good morning", "上午好", "上午好", "おはよう"),
            L("上午进行中", "Morning in progress", "上午進行中", "上午進行緊", "午前スタート"),
            L("上午时光", "Morning time", "上午時光", "上午時光", "午前のひととき"),
        ),
        BriefingDayPart.NOON to listOf(
            L("中午好", "Good noon", "中午好", "中午好", "こんにちは"),
            L("午饭时间", "Lunch time", "午飯時間", "食晏時間", "お昼ごはん"),
            L("午间歇一歇", "A midday breather", "午間歇一歇", "晏晝抖一抖", "お昼休み"),
        ),
        BriefingDayPart.AFTERNOON to listOf(
            L("下午好", "Good afternoon", "下午好", "下午好", "こんにちは"),
            L("下午进行中", "Afternoon in progress", "下午進行中", "下午進行緊", "午後スタート"),
            L("下午时光", "Afternoon time", "下午時光", "下午時光", "午後のひととき"),
        ),
        BriefingDayPart.EVENING to listOf(
            L("晚上好", "Good evening", "晚上好", "夜晚好", "こんばんは"),
            L("晚上时光", "Evening time", "晚上時光", "夜晚時光", "夜のひととき"),
            L("忙完一天了", "The day winds down", "忙完一天了", "忙完一日喇", "一日お疲れさま"),
        ),
    )

    fun dayPartHeadline(dayPart: BriefingDayPart, seed: Long): String =
        pick(dayPartHeadlinePools.getValue(dayPart), seed, salt = 100 + dayPart.ordinal)()

    private val plainDayHeadlines: List<L10n> = listOf(
        L("普通的一天", "An ordinary day", "普通的一天", "普通嘅一日", "ふつうの日"),
        L("平平淡淡的一天", "A quiet, ordinary day", "平平淡淡的一天", "平平淡淡嘅一日", "穏やかな一日"),
        L("慢悠悠的一天", "A slow-paced day", "慢悠悠的一天", "慢悠悠嘅一日", "のんびりした一日"),
        L("自在的一天", "An easygoing day", "自在的一天", "自在嘅一日", "気楽な一日"),
        L("照常过日子", "Just another day", "照常過日子", "照常過日子", "いつもどおりの日"),
    )

    private val plainDayNotes: List<L10n> = listOf(
        L("慢慢来就好", "Take it easy", "慢慢來就好", "慢慢嚟就好", "ゆっくりいこう"),
        L("按自己的节奏来", "Go at your own pace", "按自己的節奏來", "跟自己節奏嚟", "自分のペースで"),
        L("一切都会刚刚好", "Things will fall into place", "一切都會剛剛好", "一切都會啱啱好", "きっとちょうどよくなる"),
        L("给自己留点空闲", "Leave yourself some free time", "給自己留點空閒", "畀自己留啲空閒", "少し余白を残そう"),
        L("今天也照顾好自己", "Take good care of yourself today", "今天也照顧好自己", "今日都照顧好自己", "今日も自分をいたわって"),
    )

    fun plainDayHeadline(seed: Long): String = pick(plainDayHeadlines, seed, salt = 2)()
    fun plainDayNote(seed: Long): String = pick(plainDayNotes, seed, salt = 3)()

    // ── 周末 ──
    private val weekendHeadlines: List<L10n> = listOf(
        L("今天是周末", "It's the weekend", "今天是週末", "今日係週末", "今日は週末"),
        L("周末到了", "The weekend is here", "週末到了", "週末到喇", "週末が来た"),
        L("休息日到了", "A day off", "休息日到了", "休息日到喇", "休みの日だ"),
    )

    private val weekendRestNotes: List<L10n> = listOf(
        L("好好休息，别太累", "Take a good rest — don't overdo it", "好好休息，別太累", "好好休息，唔好咁攰", "ゆっくり休んで、無理しないで"),
        L("睡个懒觉，给自己充充电", "Sleep in and recharge", "睡個懶覺，給自己充充電", "瞓個晏覺，畀自己叉叉電", "ゆっくり寝て充電しよう"),
        L("慢下来，享受今天的空闲", "Slow down and enjoy the free time", "慢下來，享受今天的空閒", "慢落嚟，享受今日嘅空閒", "ゆっくりして今日の自由を楽しもう"),
    )

    fun weekendLine(seed: Long): DayLine = DayLine(
        pick(weekendHeadlines, seed, salt = 4)(),
        pick(weekendRestNotes, seed, salt = 5)(),
    )

    // ── 全天课程安排（只描述形状，不报课名 / 节次 / 倒计时） ──
    private val periodNames: List<L10n> = listOf(
        L("上午", "morning", "上午", "上午", "午前"),
        L("下午", "afternoon", "下午", "下午", "午後"),
        L("晚上", "evening", "晚上", "晚上", "夜"),
    )

    private val classCountVariants: List<L10n> = listOf(
        Lp("今天有 %d 节课", "1 class today", "%d classes today", "今天有 %d 節課", "今日有 %d 堂", "今日は%dコマ"),
        Lp("今天排了 %d 节课", "1 class scheduled today", "%d classes scheduled today", "今天排了 %d 節課", "今日排咗 %d 堂", "今日は%dコマ予定"),
    )
    private val periodStartVariants: List<L10n> = listOf(
        L("%s开始", "starting in the %s", "%s開始", "%s開始", "%sから"),
        L("%s有课", "first class in the %s", "%s有課", "%s有堂", "%sに授業"),
    )
    private val periodHasMoreVariants: List<L10n> = listOf(
        L("%s还有课", "more classes in the %s", "%s還有課", "%s仲有堂", "%sも授業がある"),
        L("歇口气，%s还有课", "Take a breath — more classes in the %s", "歇口氣，%s還有課", "抖啖氣，%s仲有堂", "ひと息ついて、%sも授業がある"),
    )
    private val periodInClassVariants: List<L10n> = listOf(
        L("%s的课正在进行", "Classes are in session this %s", "%s的課正在進行", "%s嘅堂進行緊", "%sの授業中"),
        L("正在上%s的课", "In class this %s", "正在上%s的課", "上緊%s嘅堂", "%sの授業を受けている"),
        L("%s的课还没结束", "Still in class this %s", "%s的課還沒結束", "%s嘅堂仲未完", "%sの授業はまだ続く"),
    )
    private val noCoursesVariants: List<L10n> = listOf(
        L("今天全天没课", "No classes today", "今天全天沒課", "今日全天冇堂", "今日は一日中授業なし"),
        L("今天没有课程安排", "Nothing on the class timetable today", "今天沒有課程安排", "今日冇堂要上", "今日は授業の予定なし"),
        L("今天课表是空的", "Your class timetable is clear today", "今天課表是空的", "今日課表係空嘅", "今日の時間割は空いている"),
    )
    private val afterLastVariants: List<L10n> = listOf(
        L("今天的课都上完了，辛苦了", "That's all your classes for today — well done", "今天的課都上完了，辛苦了", "今日啲堂都上完喇，辛苦晒", "今日の授業は全部終わった、お疲れさま"),
        L("今天的课到此结束，后面自由安排", "Classes are done for today — the rest is yours", "今天的課到此結束，後面自由安排", "今日啲堂到呢度，之後自由安排", "今日の授業はここまで、あとは自由時間"),
        L("课都上完了，好好放松一下", "All classes done — time to unwind", "課都上完了，好好放鬆一下", "堂都上完喇，好好鬆一鬆", "授業は終わり、ゆっくり休もう"),
    )
    private val weekendWithClasses = L(
        "今天有课，别当成休息日",
        "You have classes today — not a day off",
        "今天有課，別當成休息日",
        "今日有堂，唔好當放假",
        "今日は授業がある、休みではない",
    )
    private val holidayWithClasses = L(
        "今天仍有课程安排",
        "You still have classes today",
        "今天仍有課程安排",
        "今日仍有堂",
        "今日も授業がある",
    )

    fun weekendWithClassesNote(): String = weekendWithClasses()
    fun holidayWithClassesClause(): String = holidayWithClasses()

    /** 今天课程安排对应的短句：已有明确时段/状态时只给一句，只有 UNKNOWN 才退回节数句。 */
    fun courseClauses(plan: BriefingCoursePlan, seed: Long): List<String> {
        val period = plan.period?.let { periodNames[it.coerceIn(0, 2)]() }
        fun classCount() = listOf(pick(classCountVariants, seed, salt = 22)(plan.totalCount))
        return when (plan.rhythm) {
            BriefingCourseRhythm.NO_COURSES -> listOf(pick(noCoursesVariants, seed, salt = 20)())
            BriefingCourseRhythm.UNKNOWN -> classCount()
            BriefingCourseRhythm.AFTER_LAST -> listOf(pick(afterLastVariants, seed, salt = 21)())
            BriefingCourseRhythm.IN_CLASS -> listOf(
                period?.let { pick(periodInClassVariants, seed, salt = 25)(it) }
                    ?: pick(classCountVariants, seed, salt = 22)(plan.totalCount),
            )
            BriefingCourseRhythm.BEFORE_FIRST -> listOf(
                period?.let { pick(periodStartVariants, seed, salt = 23)(it) }
                    ?: pick(classCountVariants, seed, salt = 22)(plan.totalCount),
            )
            BriefingCourseRhythm.BETWEEN -> listOf(
                period?.let { pick(periodHasMoreVariants, seed, salt = 24)(it) }
                    ?: pick(classCountVariants, seed, salt = 22)(plan.totalCount),
            )
        }
    }

    // ── 考试 ──
    fun examDefaultTitle(): String = L("考试", "Exam", "考試", "考試", "試験")()

    private val imminentExamHeadlines: List<L10n> = listOf(
        L("马上就要考试了", "Exam starts soon", "馬上就要考試了", "就嚟要考試喇", "もうすぐ試験だ"),
        L("考试马上开始", "Exam begins in moments", "考試馬上開始", "考試就嚟開始", "まもなく試験開始"),
        L("准备进考场了", "Time to head to the exam", "準備進考場了", "準備入考場喇", "試験会場へ向かおう"),
    )

    fun imminentExamHeadline(seed: Long): String = pick(imminentExamHeadlines, seed, salt = 30)()

    private val imminentExamNotes: List<L10n> = listOf(
        L(
            "《%s》%s 开考，检查好证件和文具，稳住心态",
            "%s exam starts at %s — check your ID and stationery, stay calm",
            "《%s》%s 開考，檢查好證件和文具，穩住心態",
            "《%s》%s 開考，檢查好證件同文具，穩住心態",
            "「%s」は %s 開始、持ち物を確認して落ち着いて",
        ),
        L(
            "《%s》%s 开考，深呼吸，把会做的都写对",
            "%s exam starts at %s — take a deep breath and get the easy marks",
            "《%s》%s 開考，深呼吸，把會做的都寫對",
            "《%s》%s 開考，深呼吸，識做嘅寫啱晒",
            "「%s」は %s 開始、深呼吸して解ける問題から",
        ),
        L(
            "《%s》%s 开考，别紧张，正常发挥就好",
            "%s exam starts at %s — stay calm and do your usual best",
            "《%s》%s 開考，別緊張，正常發揮就好",
            "《%s》%s 開考，唔好緊張，正常發揮就好",
            "「%s」は %s 開始、緊張せずいつもどおりに",
        ),
    )

    fun imminentExamNote(title: String, start: String, seed: Long): String =
        pick(imminentExamNotes, seed, salt = 31)(title, start)

    private val ongoingExamHeadlines: List<L10n> = listOf(
        L("正在考试中", "Exam in progress", "正在考試中", "考試進行緊", "試験中"),
        L("考试进行中", "Exam underway", "考試進行中", "考試進行緊", "試験進行中"),
        L("正在答题中", "Working on the exam", "正在答題中", "答緊題", "解答中"),
    )

    fun ongoingExamHeadline(seed: Long): String = pick(ongoingExamHeadlines, seed, salt = 32)()

    private val ongoingExamNotes: List<L10n> = listOf(
        L(
            "《%s》%s 结束，稳住节奏，认真答题",
            "%s exam ends at %s — keep your pace",
            "《%s》%s 結束，穩住節奏，認真答題",
            "《%s》%s 完結，穩住節奏，認真答題",
            "「%s」は %s 終了、落ち着いて解こう",
        ),
        L(
            "《%s》%s 结束，先易后难，别慌",
            "%s exam ends at %s — easy ones first, no rush",
            "《%s》%s 結束，先易後難，別慌",
            "《%s》%s 完結，易嘅做先，唔好慌",
            "「%s」は %s 終了、易しい問題から落ち着いて",
        ),
        L(
            "《%s》%s 结束，专注当下，加油",
            "%s exam ends at %s — stay focused, you've got this",
            "《%s》%s 結束，專注當下，加油",
            "《%s》%s 完結，專注當下，加油",
            "「%s」は %s 終了、目の前の問題に集中",
        ),
    )

    fun ongoingExamNote(title: String, end: String, seed: Long): String =
        pick(ongoingExamNotes, seed, salt = 33)(title, end)

    fun todayExamClause(title: String, start: String): String = L(
        "今天 %s 有《%s》考试",
        "%2\$s exam today at %1\$s",
        "今天 %s 有《%s》考試",
        "今日 %s 有《%s》考試",
        "今日 %s から「%s」の試験",
    )(start, title)

    fun moreExamsClause(remainingCount: Int, title: String, start: String): String = L(
        "今天还有 %d 场考试，下一场 %s《%s》",
        "%d exams left today — next at %s: %s",
        "今天還有 %d 場考試，下一場 %s《%s》",
        "今日仲有 %d 場考試，下一場 %s《%s》",
        "今日はあと %d 件の試験、次は %s「%s」",
    )(remainingCount, start, title)

    private val examFinishedHeadlines: List<L10n> = listOf(
        L("今天的考试结束了", "Exams are over for today", "今天的考試結束了", "今日嘅考試完喇", "今日の試験は終わった"),
        L("今天的考试告一段落", "Today's exams are wrapped up", "今天的考試告一段落", "今日嘅考試告一段落", "今日の試験はひと段落"),
        L("考试结束，可以松口气了", "Exams done — time to breathe", "考試結束，可以鬆口氣了", "考完試，可以鬆一口氣喇", "試験が終わった、ひと息つこう"),
    )

    fun examFinishedHeadline(seed: Long): String = pick(examFinishedHeadlines, seed, salt = 34)()

    private val examFinishedNotes: List<L10n> = listOf(
        L("辛苦了，好好休息", "Well done — take a good rest", "辛苦了，好好休息", "辛苦晒，好好休息", "お疲れさま、ゆっくり休もう"),
        L("考完就放下，好好放松", "Let it go and unwind", "考完就放下，好好放鬆", "考完就放低，好好放鬆", "終わったことは忘れて休もう"),
        L("辛苦了，给自己一点奖励", "Well done — treat yourself", "辛苦了，給自己一點獎勵", "辛苦晒，獎勵下自己", "お疲れさま、自分にご褒美を"),
    )

    fun examFinishedNote(seed: Long): String = pick(examFinishedNotes, seed, salt = 35)()

    private val examFinishedClauses: List<L10n> = listOf(
        L("今天的考试已经结束了，辛苦了", "Today's exams are over — well done", "今天的考試已經結束了，辛苦了", "今日嘅考試已經完咗，辛苦晒", "今日の試験はもう終わった、お疲れさま"),
        L("今天的考试告一段落，辛苦了", "Today's exams are wrapped up — well done", "今天的考試告一段落，辛苦了", "今日嘅考試告一段落，辛苦晒", "今日の試験はひと段落、お疲れさま"),
        L("今天的考试都结束了，好好休息", "Today's exams are over — take a good rest", "今天的考試都結束了，好好休息", "今日嘅考試都完喇，好好休息", "今日の試験は全部終わった、ゆっくり休もう"),
    )

    fun examFinishedClause(seed: Long): String = pick(examFinishedClauses, seed, salt = 36)()

    fun upcomingExamClause(title: String, daysAway: Int): String =
        if (daysAway <= 1) {
            L(
                "明天有《%s》考试",
                "%s exam tomorrow",
                "明天有《%s》考試",
                "聽日有《%s》考試",
                "明日「%s」の試験がある",
            )(title)
        } else {
            L(
                "距离《%s》考试还有 %d 天",
                "%s exam in %d days",
                "距離《%s》考試還有 %d 天",
                "距離《%s》考試仲有 %d 日",
                "「%s」の試験まであと %d 日",
            )(title, daysAway)
        }

    private val holidayCountdownTomorrow: List<L10n> = listOf(
        L("明天就是%s", "%s starts tomorrow", "明天就是%s", "聽日就係%s", "明日は%s"),
        L("明天起就是%s", "%s begins tomorrow", "明天起就是%s", "聽日起就係%s", "明日から%s"),
        L("%s就在明天", "%s is tomorrow", "%s就在明天", "%s就喺聽日", "%sは明日"),
    )

    private val holidayCountdownDays: List<L10n> = listOf(
        L("距离%s还有 %d 天", "%s is %d days away", "距離%s還有 %d 天", "距離%s仲有 %d 日", "%sまであと %d 日"),
        L("%s还有 %d 天", "%2\$d days until %1\$s", "%s還有 %d 天", "%s仲有 %d 日", "%sまであと %d 天"),
        L(
            "再过%2\$d天就是%1\$s",
            "Only %2\$d days to %1\$s",
            "再過%2\$d天就是%1\$s",
            "過多%2\$d日就係%1\$s",
            "あと%2\$d日で%1\$s",
        ),
    )

    /** 临近假期提示（含自定义假期名）；按页面日期种子确定性轮换。 */
    fun upcomingHolidayClause(name: String, daysAway: Int, seed: Long): String =
        if (daysAway <= 1) {
            pick(holidayCountdownTomorrow, seed, salt = 40)(name)
        } else {
            pick(holidayCountdownDays, seed, salt = 40)(name, daysAway)
        }

    private val clauseSeparator = L("；", "; ", "；", "；", "；")

    /** 把多个说明短句按当前语言的分隔符拼成一行。 */
    fun joinClauses(parts: List<String>): String =
        parts.filter { it.isNotBlank() }.joinToString(clauseSeparator())

    fun neutralPageExamClause(count: Int): String = Lp(
        "当天有 %d 场考试",
        "1 exam that day",
        "%d exams that day",
        "當天有 %d 場考試",
        "當日有 %d 場考試",
        "その日は%d件の試験",
    )(count)
}
