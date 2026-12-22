package com.haooz.chedule.ui.activities.today

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.calendar.BriefingDateIdentity
import com.haooz.chedule.data.calendar.BriefingLunarFestival
import com.haooz.chedule.data.calendar.DailyBriefing
import com.haooz.chedule.data.calendar.SolarTerm
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

/**
 * 简报卡底纹的种类：12 个节日 / 节假日 + 二十四节气。
 * 普通日 / 周末 / 调休不套底纹，卡片保持玻璃本来的样子，免得一年到头红配绿。
 * 图形全部用 Canvas 现画，不落图片资源（省一套 drawable 双份同步），动效也只驱动这一层重绘。
 */
internal enum class BriefingDecor {
    NEW_YEAR,         // 元旦：红金烟花
    NEW_YEARS_EVE,    // 跨年夜：夜空烟花
    LUNAR_EVE,        // 除夕：红灯笼
    SPRING_FESTIVAL,  // 春节：红灯笼 + 烟花
    LANTERN,          // 元宵：暖橙双灯笼
    DRAGON_BOAT,      // 端午：青粽
    MID_AUTUMN,       // 中秋：圆月
    DOUBLE_NINTH,     // 重阳：菊
    LABA,             // 腊八：热粥
    NATIONAL_DAY,     // 国庆：红金烟花
    QINGMING,         // 清明：细雨新叶（节气与假期共用）
    HOLIDAY,          // 其余法定假期：假期进度点

    TERM_XIAOHAN, TERM_DAHAN, TERM_LICHUN, TERM_YUSHUI, TERM_JINGZHE, TERM_CHUNFEN,
    TERM_GUYU, TERM_LIXIA, TERM_XIAOMAN, TERM_MANGZHONG, TERM_XIAZHI,
    TERM_XIAOSHU, TERM_DASHU, TERM_LIQIU, TERM_CHUSHU, TERM_BAILU, TERM_QIUFEN,
    TERM_HANLU, TERM_SHUANGJIANG, TERM_LIDONG, TERM_XIAOXUE, TERM_DAXUE, TERM_DONGZHI,

    // ── 纪念日与民俗：装饰层按公历 / 农历自判，不占简报文案 ──
    LABOR_DAY,            // 劳动节：齿轮 + 橄榄枝
    TREE_PLANTING_DAY,    // 植树节：小树
    YOUTH_DAY,            // 青年节：火炬
    CHILDRENS_DAY,        // 儿童节：风车
    TEACHERS_DAY,         // 教师节：书 + 铅笔
    CHRISTMAS,            // 圣诞节：圣诞树
    VALENTINES_DAY,       // 情人节：心
    APRIL_FOOLS_DAY,      // 愚人节：小丑帽 + 彩纸屑
    MOTHERS_DAY,          // 母亲节：康乃馨
    FATHERS_DAY,          // 父亲节：领带
    QIXI,                 // 七夕：双鹊 + 月
    XIAONIAN,             // 小年：扫帚 + 糖瓜
    LONGTAITOU,           // 龙抬头：剪刀
    DOUBLE_ELEVEN,        // 双十一：购物袋
    HALLOWEEN,            // 万圣夜：南瓜灯
    WOMENS_DAY,           // 妇女节：花
    NURSES_DAY,           // 护士节：护士帽
    CPC_FOUNDING_DAY,     // 建党节：红旗
    ARMY_DAY,             // 建军节：军徽
    JOURNALISTS_DAY,      // 记者节：话筒
    FIRE_SAFETY_DAY,      // 消防日：灭火器
    MARTYRS_DAY,          // 烈士纪念日：纪念碑
    NATIONAL_MEMORIAL_DAY, // 国家公祭日：烛
    WORLD_BOOK_DAY,       // 读书日：书堆
    MUSEUM_DAY,           // 博物馆日：柱廊
    ZHONGYUAN,            // 中元：河灯
    HANYI,                // 寒衣：衣
    XIAYUAN,              // 下元：孔明灯
    SHANGSI,              // 上巳：柳 + 流水
    HANSHI,               // 寒食：青团
    THANKSGIVING,         // 感恩节：南瓜
}

/** 文字让出卡尾的宽度：图形只画在这一段里，文案再长也不会压在图形上。 */
internal val BriefingDecorReserve = 76.dp

/**
 * 当天适用的底纹，按主次排好序。撞车（假期 + 纪念日 + 节气）时全部返回，
 * 卡片按 [DECOR_LOOP_MS] 一枚一枚轮播：每枚都跑完自己的一整圈才换下一枚。
 */
internal fun briefingDecors(
    date: LocalDate,
    identity: BriefingDateIdentity,
    briefing: DailyBriefing,
): List<BriefingDecor> {
    val primary = when (identity) {
        BriefingDateIdentity.NewYear -> BriefingDecor.NEW_YEAR
        BriefingDateIdentity.NewYearEve -> BriefingDecor.NEW_YEARS_EVE
        is BriefingDateIdentity.LunarFestival -> when (identity.festival) {
            BriefingLunarFestival.NEW_YEARS_EVE -> BriefingDecor.LUNAR_EVE
            BriefingLunarFestival.SPRING_FESTIVAL -> BriefingDecor.SPRING_FESTIVAL
            BriefingLunarFestival.LANTERN_FESTIVAL -> BriefingDecor.LANTERN
            BriefingLunarFestival.DRAGON_BOAT_FESTIVAL -> BriefingDecor.DRAGON_BOAT
            BriefingLunarFestival.MID_AUTUMN_FESTIVAL -> BriefingDecor.MID_AUTUMN
            BriefingLunarFestival.DOUBLE_NINTH_FESTIVAL -> BriefingDecor.DOUBLE_NINTH
            BriefingLunarFestival.LABA_FESTIVAL -> BriefingDecor.LABA
        }
        is BriefingDateIdentity.Holiday -> when {
            // 清明当天同时是节气与假期，假期身份优先但图形按节气走
            briefing.solarTermToday == SolarTerm.QINGMING -> BriefingDecor.QINGMING
            date.month.number == 10 && date.day == 1 -> BriefingDecor.NATIONAL_DAY
            date.month.number == 5 && date.day == 1 -> BriefingDecor.LABOR_DAY
            else -> BriefingDecor.HOLIDAY
        }
        is BriefingDateIdentity.SolarTerm -> solarTermDecor(identity.term)
        else -> null
    }
    val extras = buildList {
        addAll(observanceDecors(date, briefing))
        briefing.solarTermToday?.let { add(solarTermDecor(it)) }
    }
    return (listOfNotNull(primary) + extras).distinct().take(3)
}

/** 公历固定日 / 按周计算 / 农历 / 寒食；法定假期专属（国庆、劳动节）在这里再兜一次底。 */
internal fun observanceDecors(date: LocalDate, briefing: DailyBriefing): List<BriefingDecor> = buildList {
    val month = date.month.number
    val day = date.day
    when {
        month == 2 && day == 14 -> add(BriefingDecor.VALENTINES_DAY)
        month == 3 && day == 8 -> add(BriefingDecor.WOMENS_DAY)
        month == 3 && day == 12 -> add(BriefingDecor.TREE_PLANTING_DAY)
        month == 4 && day == 1 -> add(BriefingDecor.APRIL_FOOLS_DAY)
        month == 4 && day == 23 -> add(BriefingDecor.WORLD_BOOK_DAY)
        month == 5 && day == 1 -> add(BriefingDecor.LABOR_DAY)
        month == 5 && day == 4 -> add(BriefingDecor.YOUTH_DAY)
        month == 5 && day == 12 -> add(BriefingDecor.NURSES_DAY)
        month == 5 && day == 18 -> add(BriefingDecor.MUSEUM_DAY)
        month == 6 && day == 1 -> add(BriefingDecor.CHILDRENS_DAY)
        month == 7 && day == 1 -> add(BriefingDecor.CPC_FOUNDING_DAY)
        month == 8 && day == 1 -> add(BriefingDecor.ARMY_DAY)
        month == 9 && day == 10 -> add(BriefingDecor.TEACHERS_DAY)
        month == 9 && day == 30 -> add(BriefingDecor.MARTYRS_DAY)
        month == 10 && day == 1 -> add(BriefingDecor.NATIONAL_DAY)
        month == 10 && day == 31 -> add(BriefingDecor.HALLOWEEN)
        month == 11 && day == 8 -> add(BriefingDecor.JOURNALISTS_DAY)
        month == 11 && day == 9 -> add(BriefingDecor.FIRE_SAFETY_DAY)
        month == 11 && day == 11 -> add(BriefingDecor.DOUBLE_ELEVEN)
        month == 12 && day == 13 -> add(BriefingDecor.NATIONAL_MEMORIAL_DAY)
        month == 12 && day == 25 -> add(BriefingDecor.CHRISTMAS)
    }
    // 母亲节 5 月第 2 个周日 / 父亲节 6 月第 3 个周日 / 感恩节 11 月第 4 个周四
    if (isNthWeekdayOfMonth(date, month = 5, isoDay = 7, nth = 2)) add(BriefingDecor.MOTHERS_DAY)
    if (isNthWeekdayOfMonth(date, month = 6, isoDay = 7, nth = 3)) add(BriefingDecor.FATHERS_DAY)
    if (isNthWeekdayOfMonth(date, month = 11, isoDay = 4, nth = 4)) add(BriefingDecor.THANKSGIVING)
    // 农历：闰月同名不计，避免多画一张
    val lunar = briefing.lunar?.takeIf { !it.isLeapMonth }
    if (lunar != null) {
        when {
            lunar.month == 2 && lunar.day == 2 -> add(BriefingDecor.LONGTAITOU)
            lunar.month == 3 && lunar.day == 3 -> add(BriefingDecor.SHANGSI)
            lunar.month == 7 && lunar.day == 7 -> add(BriefingDecor.QIXI)
            lunar.month == 7 && lunar.day == 15 -> add(BriefingDecor.ZHONGYUAN)
            lunar.month == 10 && lunar.day == 1 -> add(BriefingDecor.HANYI)
            lunar.month == 10 && lunar.day == 15 -> add(BriefingDecor.XIAYUAN)
            // 北方腊月廿三、南方腊月廿四，同一枚图形
            lunar.month == 12 && (lunar.day == 23 || lunar.day == 24) -> add(BriefingDecor.XIAONIAN)
        }
    }
    // 寒食：清明前一日
    val nextTerm = briefing.nextSolarTerm
    if (nextTerm != null &&
        nextTerm.term == SolarTerm.QINGMING &&
        nextTerm.date.toEpochDays() - date.toEpochDays() == 1L
    ) {
        add(BriefingDecor.HANSHI)
    }
}

private fun isNthWeekdayOfMonth(date: LocalDate, month: Int, isoDay: Int, nth: Int): Boolean =
    date.month.number == month &&
        date.dayOfWeek.isoDayNumber == isoDay &&
        (date.day - 1) / 7 + 1 == nth

private fun solarTermDecor(term: SolarTerm): BriefingDecor = when (term) {
    SolarTerm.XIAOHAN -> BriefingDecor.TERM_XIAOHAN
    SolarTerm.DAHAN -> BriefingDecor.TERM_DAHAN
    SolarTerm.LICHUN -> BriefingDecor.TERM_LICHUN
    SolarTerm.YUSHUI -> BriefingDecor.TERM_YUSHUI
    SolarTerm.JINGZHE -> BriefingDecor.TERM_JINGZHE
    SolarTerm.CHUNFEN -> BriefingDecor.TERM_CHUNFEN
    SolarTerm.QINGMING -> BriefingDecor.QINGMING
    SolarTerm.GUYU -> BriefingDecor.TERM_GUYU
    SolarTerm.LIXIA -> BriefingDecor.TERM_LIXIA
    SolarTerm.XIAOMAN -> BriefingDecor.TERM_XIAOMAN
    SolarTerm.MANGZHONG -> BriefingDecor.TERM_MANGZHONG
    SolarTerm.XIAZHI -> BriefingDecor.TERM_XIAZHI
    SolarTerm.XIAOSHU -> BriefingDecor.TERM_XIAOSHU
    SolarTerm.DASHU -> BriefingDecor.TERM_DASHU
    SolarTerm.LIQIU -> BriefingDecor.TERM_LIQIU
    SolarTerm.CHUSHU -> BriefingDecor.TERM_CHUSHU
    SolarTerm.BAILU -> BriefingDecor.TERM_BAILU
    SolarTerm.QIUFEN -> BriefingDecor.TERM_QIUFEN
    SolarTerm.HANLU -> BriefingDecor.TERM_HANLU
    SolarTerm.SHUANGJIANG -> BriefingDecor.TERM_SHUANGJIANG
    SolarTerm.LIDONG -> BriefingDecor.TERM_LIDONG
    SolarTerm.XIAOXUE -> BriefingDecor.TERM_XIAOXUE
    SolarTerm.DAXUE -> BriefingDecor.TERM_DAXUE
    SolarTerm.DONGZHI -> BriefingDecor.TERM_DONGZHI
}

/** 一个循环（[DECOR_LOOP_MS]）里各图形共用的运动量；全部由相位推出，没有独立状态。 */
internal class DecorMotion(loop: Float) {
    /** 循环内线性进度 0..1。 */
    val progress: Float = loop

    /** 两倍频进度：一个循环里放两次（烟花、雨）。 */
    val progress2: Float = (loop * 2f) % 1f

    /** 正弦摆动 -1..1。 */
    val sway: Float = sin(loop * 2f * PI.toFloat())

    /** 两倍频摆动，给需要更快节奏的图元。 */
    val sway2: Float = sin(loop * 4f * PI.toFloat())

    /** 呼吸 0..1。 */
    val breath: Float = 0.5f + 0.5f * sway

    /** 整圈自转角度：每循环一圈，首尾无缝。 */
    val spin: Float = loop * 360f
}

/**
 * 循环包络：粒子类图元在一圈里的透明度曲线，起步淡入、收尾淡出到 0。
 * 首尾都归零，相位从 1 回到 0 时图形正好「消失再出现」，不会有跳变。
 */
internal fun loopEnvelope(local: Float, fadeIn: Float = 0.22f, fadeOut: Float = 0.32f): Float {
    val a = (local / fadeIn).coerceIn(0f, 1f)
    val b = ((1f - local) / fadeOut).coerceIn(0f, 1f)
    val t = min(a, b)
    return t * t * (3f - 2f * t)
}

/** 先快后慢：烟花这类「炸开」的动作用它，比线性更像真的。 */
private fun easeOut(local: Float): Float {
    val inv = 1f - local.coerceIn(0f, 1f)
    return 1f - inv * inv * inv
}

internal class DecorPalette(
    val wash: Color,
    val washAlpha: Float,
    val accent: Color,
    val accent2: Color,
    /** 云 / 雨 / 雪 / 露这类「叠在卡面上」的浅色图元：深色卡用白，浅色卡用主色淡化版。 */
    val overlay: Color,
)

internal fun Color.mixWith(other: Color, t: Float): Color = Color(
    red = red + (other.red - red) * t,
    green = green + (other.green - green) * t,
    blue = blue + (other.blue - blue) * t,
    alpha = alpha + (other.alpha - alpha) * t,
)

private fun pal(wash: Long, washAlpha: Float, accent: Long, accent2: Long, isDark: Boolean): DecorPalette {
    val washColor = Color(wash)
    return DecorPalette(
        wash = washColor,
        washAlpha = washAlpha,
        accent = Color(accent),
        accent2 = Color(accent2),
        overlay = if (isDark) Color.White else washColor.mixWith(Color.White, 0.45f),
    )
}

/**
 * 浅色卡底色接近白：晕染要更浓、图形要更深一档，否则整片发虚（跨年夜 / 中秋最明显）。
 * 深色卡反过来用亮色图形，靠黑底托住。
 */
private fun paletteOf(decor: BriefingDecor, isDark: Boolean): DecorPalette = when (decor) {
    // 元旦 / 国庆只有烟花：红烟花压在红晕染上会糊成一片，主体改用金 + 珊瑚（深色）/ 深红（浅色）
    BriefingDecor.NEW_YEAR,
    BriefingDecor.NATIONAL_DAY,
    -> if (isDark) pal(0xFFC8322E, 0.28f, 0xFFFF9A5B, 0xFFFFD166, true)
    else pal(0xFFE5484D, 0.22f, 0xFFC62828, 0xFFD98A00, false)

    BriefingDecor.LUNAR_EVE,
    BriefingDecor.SPRING_FESTIVAL,
    -> if (isDark) pal(0xFFE5484D, 0.30f, 0xFFE5484D, 0xFFF6C453, true)
    else pal(0xFFE5484D, 0.24f, 0xFFD5343A, 0xFFE09400, false)

    BriefingDecor.NEW_YEARS_EVE ->
        if (isDark) pal(0xFF3D4EDB, 0.34f, 0xFFFFD98A, 0xFFFF8FA3, true)
        else pal(0xFF3D4EDB, 0.30f, 0xFFE07A00, 0xFFD6336C, false)

    BriefingDecor.MID_AUTUMN ->
        if (isDark) pal(0xFF3D4EDB, 0.32f, 0xFFFFE7A3, 0xFFFFFFFF, true)
        else pal(0xFF3D4EDB, 0.28f, 0xFFF2B134, 0xFFFFFFFF, false)

    BriefingDecor.LANTERN ->
        if (isDark) pal(0xFFFF8A3D, 0.28f, 0xFFF2622E, 0xFFF6C453, true)
        else pal(0xFFFF8A3D, 0.22f, 0xFFE0531B, 0xFFE09400, false)

    BriefingDecor.DRAGON_BOAT ->
        if (isDark) pal(0xFF2E9E6B, 0.28f, 0xFF3FAE74, 0xFF8FD694, true)
        else pal(0xFF2E9E6B, 0.22f, 0xFF2A8F5E, 0xFF63B36B, false)

    BriefingDecor.DOUBLE_NINTH ->
        if (isDark) pal(0xFFF2A33A, 0.28f, 0xFFFFC94D, 0xFFFFF0B8, true)
        else pal(0xFFF2A33A, 0.22f, 0xFFE8920C, 0xFFFFE08A, false)

    BriefingDecor.LABA ->
        if (isDark) pal(0xFFC8553D, 0.30f, 0xFFD9644A, 0xFFFFE8CC, true)
        else pal(0xFFC8553D, 0.24f, 0xFFC24A32, 0xFFB8703C, false)

    BriefingDecor.QINGMING ->
        if (isDark) pal(0xFF4CAF7D, 0.28f, 0xFF5FBF8A, 0xFFFFFFFF, true)
        else pal(0xFF4CAF7D, 0.22f, 0xFF3A9A68, 0xFFFFFFFF, false)

    BriefingDecor.HOLIDAY ->
        if (isDark) pal(0xFFFF7A59, 0.26f, 0xFFFF7A59, 0xFFFFC2A8, true)
        else pal(0xFFFF7A59, 0.20f, 0xFFEE5A36, 0xFFFFB59B, false)

    // ── 二十四节气：冷暖跟着季节走 ──
    BriefingDecor.TERM_XIAOHAN ->
        if (isDark) pal(0xFF4C8DF6, 0.26f, 0xFFA9CCFF, 0xFFFFFFFF, true)
        else pal(0xFF4C8DF6, 0.20f, 0xFF2F6FE0, 0xFFFFFFFF, false)

    BriefingDecor.TERM_DAHAN ->
        if (isDark) pal(0xFF3F6FD0, 0.30f, 0xFF9FC3FF, 0xFFFFFFFF, true)
        else pal(0xFF3F6FD0, 0.24f, 0xFF2558C8, 0xFFFFFFFF, false)

    BriefingDecor.TERM_LICHUN ->
        if (isDark) pal(0xFF7BB53A, 0.26f, 0xFF9BD34E, 0xFFE6F4B0, true)
        else pal(0xFF7BB53A, 0.20f, 0xFF5C9622, 0xFFC9E07A, false)

    BriefingDecor.TERM_YUSHUI ->
        if (isDark) pal(0xFF3A8FB7, 0.28f, 0xFF7FC8E8, 0xFFFFFFFF, true)
        else pal(0xFF3A8FB7, 0.22f, 0xFF23749C, 0xFFFFFFFF, false)

    BriefingDecor.TERM_JINGZHE ->
        if (isDark) pal(0xFF6B5BD6, 0.30f, 0xFFFFC93C, 0xFFB9B2F5, true)
        else pal(0xFF6B5BD6, 0.24f, 0xFFE89A00, 0xFF8E86E8, false)

    BriefingDecor.TERM_CHUNFEN ->
        if (isDark) pal(0xFF5BAE7B, 0.26f, 0xFFF2B01E, 0xFFE8F6C8, true)
        else pal(0xFF5BAE7B, 0.20f, 0xFFD98A00, 0xFF3F9A63, false)

    BriefingDecor.TERM_GUYU ->
        if (isDark) pal(0xFF3E9E8F, 0.28f, 0xFF6FD0BC, 0xFFFFFFFF, true)
        else pal(0xFF3E9E8F, 0.22f, 0xFF23806F, 0xFFFFFFFF, false)

    BriefingDecor.TERM_LIXIA ->
        if (isDark) pal(0xFFE86A92, 0.26f, 0xFFFF8FB1, 0xFF4CAF7D, true)
        else pal(0xFFE86A92, 0.20f, 0xFFD63F6F, 0xFF2F9E6B, false)

    BriefingDecor.TERM_XIAOMAN ->
        if (isDark) pal(0xFFA8B62E, 0.26f, 0xFFE6C94A, 0xFF9BD34E, true)
        else pal(0xFFA8B62E, 0.20f, 0xFFB88A00, 0xFF5C9622, false)

    BriefingDecor.TERM_MANGZHONG ->
        if (isDark) pal(0xFFB99A2E, 0.28f, 0xFFF0C24A, 0xFF9BD34E, true)
        else pal(0xFFB99A2E, 0.22f, 0xFFA87600, 0xFF5C9622, false)

    BriefingDecor.TERM_XIAZHI ->
        if (isDark) pal(0xFFF2811D, 0.28f, 0xFFFFB13D, 0xFFFFE08A, true)
        else pal(0xFFF2811D, 0.22f, 0xFFE0600A, 0xFFFFB13D, false)

    BriefingDecor.TERM_XIAOSHU ->
        if (isDark) pal(0xFFE5484D, 0.28f, 0xFFFF6B6B, 0xFF3FAE74, true)
        else pal(0xFFE5484D, 0.22f, 0xFFD5343A, 0xFF2A8F5E, false)

    BriefingDecor.TERM_DASHU ->
        if (isDark) pal(0xFFE53E1F, 0.30f, 0xFFFF7A3D, 0xFFFFC24A, true)
        else pal(0xFFE53E1F, 0.24f, 0xFFD2300F, 0xFFF59E0B, false)

    BriefingDecor.TERM_LIQIU ->
        if (isDark) pal(0xFFD98B2B, 0.28f, 0xFFF0B85A, 0xFFFFE0A8, true)
        else pal(0xFFD98B2B, 0.22f, 0xFFB96A0B, 0xFFE8A93A, false)

    BriefingDecor.TERM_CHUSHU ->
        if (isDark) pal(0xFF2E9E9E, 0.28f, 0xFFE9A66B, 0xFF7FD1D1, true)
        else pal(0xFF2E9E9E, 0.22f, 0xFFC97B32, 0xFF2A8C8C, false)

    BriefingDecor.TERM_BAILU ->
        if (isDark) pal(0xFF3FA89B, 0.28f, 0xFF6FD0C0, 0xFFFFFFFF, true)
        else pal(0xFF3FA89B, 0.22f, 0xFF23806F, 0xFFFFFFFF, false)

    BriefingDecor.TERM_QIUFEN ->
        if (isDark) pal(0xFFC98A2B, 0.28f, 0xFFFFC93C, 0xFF6B7BE8, true)
        else pal(0xFFC98A2B, 0.22f, 0xFFE09600, 0xFF3D4EDB, false)

    BriefingDecor.TERM_HANLU ->
        if (isDark) pal(0xFF4C6FB8, 0.28f, 0xFFB8CCF5, 0xFFF2A93B, true)
        else pal(0xFF4C6FB8, 0.22f, 0xFF2F4F9E, 0xFFE08A1B, false)

    BriefingDecor.TERM_SHUANGJIANG ->
        if (isDark) pal(0xFFB4543A, 0.30f, 0xFFE07A5F, 0xFFFFFFFF, true)
        else pal(0xFFB4543A, 0.24f, 0xFFA8432B, 0xFFFFFFFF, false)

    BriefingDecor.TERM_LIDONG ->
        if (isDark) pal(0xFF5B7DB8, 0.28f, 0xFFA9C4F0, 0xFFFFFFFF, true)
        else pal(0xFF5B7DB8, 0.22f, 0xFF3F5F9E, 0xFFFFFFFF, false)

    BriefingDecor.TERM_XIAOXUE ->
        if (isDark) pal(0xFF6C9BE0, 0.24f, 0xFFBBD7FB, 0xFFFFFFFF, true)
        else pal(0xFF6C9BE0, 0.18f, 0xFF3F7FD8, 0xFFFFFFFF, false)

    BriefingDecor.TERM_DAXUE ->
        if (isDark) pal(0xFF3F6FD0, 0.30f, 0xFF9FC3FF, 0xFFFFFFFF, true)
        else pal(0xFF3F6FD0, 0.24f, 0xFF2558C8, 0xFFFFFFFF, false)

    BriefingDecor.TERM_DONGZHI ->
        if (isDark) pal(0xFFC8553D, 0.30f, 0xFFD9644A, 0xFFFFE8CC, true)
        else pal(0xFFC8553D, 0.24f, 0xFFC24A32, 0xFFB8703C, false)

    // ── 纪念日与民俗 ──
    BriefingDecor.LABOR_DAY ->
        if (isDark) pal(0xFFE5484D, 0.28f, 0xFFFFB13D, 0xFF7BC96F, true)
        else pal(0xFFE5484D, 0.22f, 0xFFC62828, 0xFF2F8F4E, false)

    BriefingDecor.TREE_PLANTING_DAY ->
        if (isDark) pal(0xFF4CAF7D, 0.28f, 0xFF7BD88F, 0xFFB5651D, true)
        else pal(0xFF4CAF7D, 0.22f, 0xFF2F9E5B, 0xFF8B5A2B, false)

    BriefingDecor.YOUTH_DAY ->
        if (isDark) pal(0xFFE5484D, 0.28f, 0xFFFF7A3D, 0xFFFFD166, true)
        else pal(0xFFE5484D, 0.22f, 0xFFD9480F, 0xFFD98A00, false)

    BriefingDecor.CHILDRENS_DAY ->
        if (isDark) pal(0xFF4C8DF6, 0.26f, 0xFFFF8FA3, 0xFFFFD166, true)
        else pal(0xFF4C8DF6, 0.20f, 0xFFD6336C, 0xFFE09600, false)

    BriefingDecor.TEACHERS_DAY ->
        if (isDark) pal(0xFF2E9E9E, 0.26f, 0xFFE9A66B, 0xFFF2B01E, true)
        else pal(0xFF2E9E9E, 0.20f, 0xFFC97B32, 0xFFD98A00, false)

    BriefingDecor.CHRISTMAS ->
        if (isDark) pal(0xFFC8322E, 0.28f, 0xFF3FAE74, 0xFFFFD166, true)
        else pal(0xFFE5484D, 0.22f, 0xFF2A8F5E, 0xFFD98A00, false)

    BriefingDecor.VALENTINES_DAY ->
        if (isDark) pal(0xFFE86A92, 0.26f, 0xFFFF6B8E, 0xFFFFC2D1, true)
        else pal(0xFFE86A92, 0.20f, 0xFFD63F6F, 0xFFE0457B, false)

    BriefingDecor.APRIL_FOOLS_DAY ->
        if (isDark) pal(0xFF8B5BD6, 0.26f, 0xFFFFC93C, 0xFFFF6B6B, true)
        else pal(0xFF8B5BD6, 0.20f, 0xFFD98A00, 0xFFD5343A, false)

    BriefingDecor.MOTHERS_DAY ->
        if (isDark) pal(0xFFE86A92, 0.26f, 0xFFFF8FB1, 0xFF4CAF7D, true)
        else pal(0xFFE86A92, 0.20f, 0xFFD63F6F, 0xFF2F9E6B, false)

    BriefingDecor.FATHERS_DAY ->
        if (isDark) pal(0xFF4C6FB8, 0.28f, 0xFF9FC3FF, 0xFFFFFFFF, true)
        else pal(0xFF4C6FB8, 0.22f, 0xFF2F4F9E, 0xFF8E9BE8, false)

    BriefingDecor.QIXI ->
        if (isDark) pal(0xFF5B5BD6, 0.28f, 0xFFB8C4F5, 0xFFFFE7A3, true)
        else pal(0xFF5B5BD6, 0.22f, 0xFF3D4EDB, 0xFFE09600, false)

    BriefingDecor.XIAONIAN ->
        if (isDark) pal(0xFFC8553D, 0.28f, 0xFFE9A66B, 0xFFFFE8CC, true)
        else pal(0xFFC8553D, 0.22f, 0xFFB96A0B, 0xFFC97B32, false)

    BriefingDecor.LONGTAITOU ->
        if (isDark) pal(0xFF2E9E9E, 0.28f, 0xFFA9E4E4, 0xFFFFB13D, true)
        else pal(0xFF2E9E9E, 0.22f, 0xFF1F7F7F, 0xFFD98A00, false)

    BriefingDecor.DOUBLE_ELEVEN ->
        if (isDark) pal(0xFFE5484D, 0.28f, 0xFFFF7A59, 0xFFFFD166, true)
        else pal(0xFFE5484D, 0.22f, 0xFFD5343A, 0xFFD98A00, false)

    BriefingDecor.HALLOWEEN ->
        if (isDark) pal(0xFFF2811D, 0.28f, 0xFFFF9A3D, 0xFF3B2A20, true)
        else pal(0xFFF2811D, 0.22f, 0xFFE0600A, 0xFF5B3A1F, false)

    BriefingDecor.WOMENS_DAY ->
        if (isDark) pal(0xFFE86A92, 0.24f, 0xFFFF8FB1, 0xFFFFD166, true)
        else pal(0xFFE86A92, 0.18f, 0xFFD63F6F, 0xFFD98A00, false)

    BriefingDecor.NURSES_DAY ->
        if (isDark) pal(0xFF4C9BE8, 0.24f, 0xFFFFFFFF, 0xFFFF6B6B, true)
        else pal(0xFF4C9BE8, 0.18f, 0xFF8FB4E8, 0xFFD5343A, false)

    BriefingDecor.CPC_FOUNDING_DAY ->
        if (isDark) pal(0xFFE5484D, 0.28f, 0xFFE5484D, 0xFFFFD166, true)
        else pal(0xFFE5484D, 0.22f, 0xFFD5343A, 0xFFD98A00, false)

    BriefingDecor.ARMY_DAY ->
        if (isDark) pal(0xFF5C8A3C, 0.26f, 0xFFFFD166, 0xFF9BD34E, true)
        else pal(0xFF5C8A3C, 0.20f, 0xFFD98A00, 0xFF5C9622, false)

    BriefingDecor.JOURNALISTS_DAY ->
        if (isDark) pal(0xFF5B7DB8, 0.26f, 0xFFA9C4F0, 0xFFFFFFFF, true)
        else pal(0xFF5B7DB8, 0.20f, 0xFF3F5F9E, 0xFF6B7BE8, false)

    BriefingDecor.FIRE_SAFETY_DAY ->
        if (isDark) pal(0xFFE5484D, 0.26f, 0xFFFF6B6B, 0xFFFFFFFF, true)
        else pal(0xFFE5484D, 0.20f, 0xFFD5343A, 0xFF4A4A4A, false)

    BriefingDecor.MARTYRS_DAY ->
        if (isDark) pal(0xFF5B7DB8, 0.24f, 0xFFB8CCF5, 0xFFFFFFFF, true)
        else pal(0xFF5B7DB8, 0.18f, 0xFF3F5F9E, 0xFF8E9BE8, false)

    BriefingDecor.NATIONAL_MEMORIAL_DAY ->
        if (isDark) pal(0xFF6B5BD6, 0.26f, 0xFFFFFFFF, 0xFFFFC93C, true)
        else pal(0xFF6B5BD6, 0.20f, 0xFF8E86E8, 0xFFE89A00, false)

    BriefingDecor.WORLD_BOOK_DAY ->
        if (isDark) pal(0xFF3E9E8F, 0.24f, 0xFF6FD0BC, 0xFFFFD166, true)
        else pal(0xFF3E9E8F, 0.18f, 0xFF23806F, 0xFFD98A00, false)

    BriefingDecor.MUSEUM_DAY ->
        if (isDark) pal(0xFFB99A2E, 0.24f, 0xFFF0C24A, 0xFFFFFFFF, true)
        else pal(0xFFB99A2E, 0.18f, 0xFFA87600, 0xFF6B5B3B, false)

    BriefingDecor.ZHONGYUAN ->
        if (isDark) pal(0xFF3A8FB7, 0.26f, 0xFFFFB13D, 0xFF7FC8E8, true)
        else pal(0xFF3A8FB7, 0.20f, 0xFFD98A00, 0xFF23749C, false)

    BriefingDecor.HANYI ->
        if (isDark) pal(0xFF6B5BD6, 0.24f, 0xFFB9B2F5, 0xFFFFE7A3, true)
        else pal(0xFF6B5BD6, 0.18f, 0xFF6B5BD6, 0xFFD98A00, false)

    BriefingDecor.XIAYUAN ->
        if (isDark) pal(0xFFE53E1F, 0.26f, 0xFFFF9A3D, 0xFFFFE08A, true)
        else pal(0xFFE53E1F, 0.20f, 0xFFD2300F, 0xFFE09600, false)

    BriefingDecor.SHANGSI ->
        if (isDark) pal(0xFF4CAF7D, 0.24f, 0xFF7BD88F, 0xFF7FC8E8, true)
        else pal(0xFF4CAF7D, 0.18f, 0xFF2F9E5B, 0xFF23749C, false)

    BriefingDecor.HANSHI ->
        if (isDark) pal(0xFF7BB53A, 0.24f, 0xFF9BD34E, 0xFFE6F4B0, true)
        else pal(0xFF7BB53A, 0.18f, 0xFF5C9622, 0xFF8E9B5B, false)

    BriefingDecor.THANKSGIVING ->
        if (isDark) pal(0xFFF2811D, 0.26f, 0xFFFF9A3D, 0xFF9BD34E, true)
        else pal(0xFFF2811D, 0.20f, 0xFFE0600A, 0xFF5C9622, false)
}

private const val DECOR_LOOP_MS = 12_000

/**
 * 节日 / 节气卡的底纹层：左往右由透明渐浓的晕染 + 卡尾一枚主图形。
 * 晕染只往卡尾加重，文字起点一侧保持干净；图形半径锁在 [BriefingDecorReserve] 内。
 *
 * [decors] 传当天全部适用的底纹：只有一枚就常驻，多枚（假期 + 纪念日 + 节气撞车）则轮播，
 * 每枚跑满一整圈 [DECOR_LOOP_MS] 再换下一枚，圈与圈之间淡出淡入，轮播本身也是首尾闭合的。
 */
@Composable
internal fun BriefingDecorBackdrop(
    decors: List<BriefingDecor>,
    isDark: Boolean,
    dayIndex: Int,
    totalDays: Int,
    modifier: Modifier = Modifier,
) {
    if (decors.isEmpty()) return
    val count = decors.size
    val transition = rememberInfiniteTransition(label = "briefingDecor")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = count.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = DECOR_LOOP_MS * count, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "briefingDecorPhase",
    )
    // 相位只在绘制期读：动画每帧只触发这一层重绘，不触发重组。
    // 光晕半径会超出卡片，自身裁一刀，卡片换不裁剪的容器也不会漏到外面。
    Canvas(modifier.clipToBounds()) {
        val global = phase.value.coerceIn(0f, count.toFloat())
        val index = global.toInt().coerceIn(0, count - 1)
        val local = (global - index).coerceIn(0f, 1f)
        val fadeOut = ((1f - local) / DECOR_CROSSFADE).coerceIn(0f, 1f)
        if (count == 1 || fadeOut >= 1f) {
            drawBriefingDecor(decors[index], isDark, dayIndex, totalDays, local)
        } else {
            // 换枚：当前枚在圈尾淡出，下一枚在自己的起点淡入 —— 交叉淡变，卡面不会空一拍。
            drawBriefingDecor(decors[index], isDark, dayIndex, totalDays, local, fadeOut)
            drawBriefingDecor(decors[(index + 1) % count], isDark, dayIndex, totalDays, 0f, 1f - fadeOut)
        }
    }
}

/** 轮播换枚的交叉淡变宽度，占一圈的比例（12s 一圈 ≈ 0.42s）。 */
internal const val DECOR_CROSSFADE = 0.035f

/** 纪念日 / 民俗图形的集合：决定走 [drawObservanceMotif] 还是节气图形。 */
private val observanceDecorSet: Set<BriefingDecor> = setOf(
    BriefingDecor.LABOR_DAY,
    BriefingDecor.TREE_PLANTING_DAY,
    BriefingDecor.YOUTH_DAY,
    BriefingDecor.CHILDRENS_DAY,
    BriefingDecor.TEACHERS_DAY,
    BriefingDecor.CHRISTMAS,
    BriefingDecor.VALENTINES_DAY,
    BriefingDecor.APRIL_FOOLS_DAY,
    BriefingDecor.MOTHERS_DAY,
    BriefingDecor.FATHERS_DAY,
    BriefingDecor.QIXI,
    BriefingDecor.XIAONIAN,
    BriefingDecor.LONGTAITOU,
    BriefingDecor.DOUBLE_ELEVEN,
    BriefingDecor.HALLOWEEN,
    BriefingDecor.WOMENS_DAY,
    BriefingDecor.NURSES_DAY,
    BriefingDecor.CPC_FOUNDING_DAY,
    BriefingDecor.ARMY_DAY,
    BriefingDecor.JOURNALISTS_DAY,
    BriefingDecor.FIRE_SAFETY_DAY,
    BriefingDecor.MARTYRS_DAY,
    BriefingDecor.NATIONAL_MEMORIAL_DAY,
    BriefingDecor.WORLD_BOOK_DAY,
    BriefingDecor.MUSEUM_DAY,
    BriefingDecor.ZHONGYUAN,
    BriefingDecor.HANYI,
    BriefingDecor.XIAYUAN,
    BriefingDecor.SHANGSI,
    BriefingDecor.HANSHI,
    BriefingDecor.THANKSGIVING,
)

/**
 * [fade] 只在轮播换枚时用：整层一起淡出淡入，省得每枚图形各自维护透明度。
 * 单枚常驻时传默认 1f，不进离屏层。
 */
internal fun DrawScope.drawBriefingDecor(
    decor: BriefingDecor,
    isDark: Boolean,
    dayIndex: Int,
    totalDays: Int,
    phase: Float,
    fade: Float = 1f,
) {
    if (fade <= 0.01f) return
    if (fade >= 0.99f) {
        drawDecorLayers(decor, isDark, dayIndex, totalDays, phase)
        return
    }
    drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { alpha = fade })
    drawDecorLayers(decor, isDark, dayIndex, totalDays, phase)
    drawContext.canvas.restore()
}

private fun DrawScope.drawDecorLayers(
    decor: BriefingDecor,
    isDark: Boolean,
    dayIndex: Int,
    totalDays: Int,
    phase: Float,
) {
    val palette = paletteOf(decor, isDark)
    val motion = DecorMotion(phase)
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                palette.wash.copy(alpha = 0f),
                palette.wash.copy(alpha = palette.washAlpha * 0.45f),
                palette.wash.copy(alpha = palette.washAlpha),
            ),
            start = Offset(size.width * 0.15f, 0f),
            end = Offset(size.width, size.height),
        ),
    )
    val reserve = BriefingDecorReserve.toPx()
    val r = min(size.height * 0.42f, reserve / 2.4f)
    val c = Offset(size.width - r * 1.2f, size.height * 0.5f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.accent.copy(alpha = if (isDark) 0.30f else 0.24f),
                Color.Transparent,
            ),
            center = c,
            radius = r * 1.9f,
        ),
        radius = r * 1.9f,
        center = c,
    )
    when (decor) {
        BriefingDecor.NEW_YEAR,
        BriefingDecor.NEW_YEARS_EVE,
        BriefingDecor.LUNAR_EVE,
        BriefingDecor.SPRING_FESTIVAL,
        BriefingDecor.LANTERN,
        BriefingDecor.DRAGON_BOAT,
        BriefingDecor.MID_AUTUMN,
        BriefingDecor.DOUBLE_NINTH,
        BriefingDecor.LABA,
        BriefingDecor.NATIONAL_DAY,
        BriefingDecor.QINGMING,
        BriefingDecor.HOLIDAY,
        -> drawFestiveMotif(decor, c, r, palette, motion, isDark, dayIndex, totalDays)
        in observanceDecorSet -> drawObservanceMotif(decor, c, r, palette, motion)
        else -> drawSolarTermMotif(decor, c, r, palette, motion)
    }
}

private fun DrawScope.drawFestiveMotif(
    decor: BriefingDecor,
    c: Offset,
    r: Float,
    p: DecorPalette,
    m: DecorMotion,
    isDark: Boolean,
    dayIndex: Int,
    totalDays: Int,
) {
    when (decor) {
        BriefingDecor.NEW_YEAR -> {
            drawBurst(c + Offset(-r * 0.1f, -r * 0.15f), r * 0.95f, p.accent2, rays = 12, progress = (m.progress2 + 0.3f) % 1f)
            drawBurst(c + Offset(r * 0.5f, r * 0.62f), r * 0.45f, p.accent, rays = 8, progress = (m.progress2 + 0.8f) % 1f)
        }
        BriefingDecor.NEW_YEARS_EVE -> {
            drawBurst(c + Offset(-r * 0.15f, -r * 0.2f), r * 0.9f, p.accent, rays = 12, progress = (m.progress2 + 0.3f) % 1f)
            drawBurst(c + Offset(r * 0.5f, r * 0.62f), r * 0.48f, p.accent2, rays = 8, progress = (m.progress2 + 0.8f) % 1f)
        }
        BriefingDecor.NATIONAL_DAY -> {
            drawBurst(c + Offset(-r * 0.1f, -r * 0.1f), r, p.accent2, rays = 14, progress = (m.progress2 + 0.3f) % 1f)
            drawBurst(c + Offset(r * 0.5f, r * 0.62f), r * 0.46f, p.accent, rays = 8, progress = (m.progress2 + 0.8f) % 1f)
        }
        BriefingDecor.LUNAR_EVE -> drawLantern(c, r, p.accent, p.accent2, m.sway)
        BriefingDecor.SPRING_FESTIVAL -> {
            drawLantern(c + Offset(-r * 0.15f, r * 0.1f), r * 0.82f, p.accent, p.accent2, m.sway)
            drawBurst(c + Offset(r * 0.6f, -r * 0.75f), r * 0.42f, p.accent2, rays = 8, progress = m.progress2)
        }
        BriefingDecor.LANTERN -> {
            drawLantern(c + Offset(-r * 0.25f, -r * 0.05f), r * 0.72f, p.accent, p.accent2, m.sway)
            drawLantern(c + Offset(r * 0.55f, r * 0.35f), r * 0.5f, p.accent, p.accent2, m.sway2 * 0.8f)
        }
        BriefingDecor.DRAGON_BOAT -> drawZongzi(
            c = c + Offset(0f, m.sway * r * 0.04f),
            r = r,
            leaf = p.accent,
            vein = p.accent2,
            string = Color(0xFFE9D8A6),
        )
        BriefingDecor.MID_AUTUMN -> drawMoon(
            c = c,
            r = r,
            moon = p.accent,
            // 浅色卡的云要更白：底色本身发淡，云再带色就压成一块紫疙瘩
            cloud = if (isDark) p.overlay else p.overlay.mixWith(Color.White, 0.62f),
            drift = m.sway,
            glow = m.breath,
        )
        BriefingDecor.DOUBLE_NINTH -> drawChrysanthemum(c, r, p.accent, p.accent2, m.spin)
        BriefingDecor.LABA -> drawBowl(c, r, p.accent, p.accent2, m.progress)
        BriefingDecor.QINGMING -> {
            drawRain(c, r, p.overlay, m.progress2)
            drawSprout(c + Offset(r * 0.05f, r * 0.1f), r * 0.85f, p.accent, p.accent.mixWith(Color.Black, 0.2f), m.sway)
        }
        BriefingDecor.HOLIDAY -> drawHolidayDots(c, r, p.accent, p.accent2, dayIndex, totalDays, m.breath)
        else -> Unit
    }
}

// ── 通用图元（节日与节气共用）──────────────────────────────────────────────
// 下面这些圆角 / 圆形都是一次性装饰图元（灯笼金盖、云带、碗沿、进度点），不是组件外形或裁剪轮廓，
// 按 NexioUI 的 G2 约定，这类图元可以直接用 drawRoundRect / drawCircle。

/**
 * 哑光渐变：左上略提亮、右下略压暗，幅度默认压在 6% / 12% 以内。
 * 不做径向高光——高光一夸张图形就发油，像廉价贴纸。
 */
internal fun matteBrush(
    color: Color,
    topLeft: Offset,
    size: Size,
    shade: Float = 0.12f,
    lift: Float = 0.06f,
): Brush = Brush.linearGradient(
    colors = listOf(
        color.mixWith(Color.White, lift),
        color,
        color.mixWith(Color.Black, shade),
    ),
    start = topLeft,
    end = Offset(topLeft.x + size.width, topLeft.y + size.height),
)

internal fun DrawScope.drawMatteOval(
    topLeft: Offset,
    size: Size,
    color: Color,
    shade: Float = 0.12f,
    lift: Float = 0.06f,
) {
    drawOval(brush = matteBrush(color, topLeft, size, shade, lift), topLeft = topLeft, size = size)
}

internal fun DrawScope.drawMatteCircle(
    center: Offset,
    radius: Float,
    color: Color,
    shade: Float = 0.12f,
    lift: Float = 0.06f,
) {
    drawCircle(
        brush = matteBrush(
            color,
            Offset(center.x - radius, center.y - radius),
            Size(radius * 2f, radius * 2f),
            shade,
            lift,
        ),
        radius = radius,
        center = center,
    )
}

/**
 * 叶片：两头收尖的叶形 + 主脉 + 侧脉。[c] 是叶柄根部，[length] 沿 -Y 方向长出，[widthRatio] 是整片叶宽占比。
 * 椭圆是色块，叶形才读得出「叶」。
 */
internal fun DrawScope.drawLeaf(
    c: Offset,
    length: Float,
    color: Color,
    angle: Float,
    widthRatio: Float = 0.4f,
    vein: Color? = null,
    sideVeins: Int = 2,
) {
    val half = length * widthRatio / 2f
    rotate(degrees = angle, pivot = c) {
        val path = Path().apply {
            moveTo(c.x, c.y)
            cubicTo(c.x + half * 1.3f, c.y - length * 0.22f, c.x + half * 1.05f, c.y - length * 0.78f, c.x, c.y - length)
            cubicTo(c.x - half * 1.05f, c.y - length * 0.78f, c.x - half * 1.3f, c.y - length * 0.22f, c.x, c.y)
            close()
        }
        drawPath(
            path,
            brush = matteBrush(color, Offset(c.x - half, c.y - length), Size(half * 2f, length), shade = 0.1f, lift = 0.05f),
        )
        vein?.let { v ->
            drawLine(
                color = v,
                start = Offset(c.x, c.y),
                end = Offset(c.x, c.y - length * 0.9f),
                strokeWidth = length * 0.035f,
                cap = StrokeCap.Round,
            )
            for (i in 1..sideVeins) {
                val t = i / (sideVeins + 1f)
                val y = c.y - length * t
                val reach = half * (0.82f - 0.32f * t)
                val side = v.copy(alpha = v.alpha * 0.7f)
                drawLine(
                    color = side,
                    start = Offset(c.x, y),
                    end = Offset(c.x - reach, y - length * 0.11f),
                    strokeWidth = length * 0.025f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = side,
                    start = Offset(c.x, y),
                    end = Offset(c.x + reach, y - length * 0.11f),
                    strokeWidth = length * 0.025f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/** 四角星：用内凹的弧线收腰，比两条交叉线更像星芒。 */
internal fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color) {
    val k = r * 0.14f
    val path = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticBezierTo(c.x + k, c.y - k, c.x + r, c.y)
        quadraticBezierTo(c.x + k, c.y + k, c.x, c.y + r)
        quadraticBezierTo(c.x - k, c.y + k, c.x - r, c.y)
        quadraticBezierTo(c.x - k, c.y - k, c.x, c.y - r)
        close()
    }
    drawPath(path, color = color)
}

/** 云：三朵大小不一的云头 + 一条平底，压得比较扁，当云带用。 */
internal fun DrawScope.drawCloud(c: Offset, r: Float, color: Color, alpha: Float = 1f) {
    val col = color.copy(alpha = color.alpha * alpha)
    drawRoundRect(
        color = col,
        topLeft = Offset(c.x - r, c.y - r * 0.06f),
        size = Size(r * 2f, r * 0.34f),
        cornerRadius = CornerRadius(r * 0.17f),
    )
    drawCircle(color = col, radius = r * 0.3f, center = Offset(c.x - r * 0.45f, c.y - r * 0.1f))
    drawCircle(color = col, radius = r * 0.4f, center = Offset(c.x + r * 0.1f, c.y - r * 0.22f))
    drawCircle(color = col, radius = r * 0.24f, center = Offset(c.x + r * 0.58f, c.y - r * 0.06f))
}

/**
 * 烟花：光轨只画外段（中心留空），像炸开的一圈轨迹。
 *
 * 透明度只在首尾各一小段变化（[loopEnvelope]），后四成圈靠「散尽」收尾——光芒变细、点变小，
 * 颜色保持饱和：整朵半透明地淡出，在冷色晕染上会糊成一片灰。
 */
internal fun DrawScope.drawBurst(c: Offset, r: Float, color: Color, rays: Int, progress: Float = 0f) {
    val alpha = loopEnvelope(progress, fadeIn = 0.08f, fadeOut = 0.16f)
    if (alpha <= 0.01f) return
    val dissipate = 1f - ((progress - 0.6f) / 0.4f).coerceIn(0f, 1f)
    val reach = r * (0.55f + 0.45f * easeOut(progress))
    val stroke = r * 0.075f * (0.4f + 0.6f * dissipate)
    val dot = r * 0.065f * dissipate
    // 炸开时的一团柔光：只给环境亮度，不在图形上打高光
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.26f * alpha * dissipate), color.copy(alpha = 0f)),
            center = c,
            radius = reach,
        ),
        radius = reach,
        center = c,
    )
    for (i in 0 until rays) {
        val angle = (i.toFloat() / rays) * 2f * PI.toFloat()
        val dir = Offset(cos(angle), sin(angle))
        val outer = if (i % 2 == 0) reach else reach * 0.66f
        drawLine(
            color = color.copy(alpha = alpha),
            start = c + dir * (outer * 0.34f),
            end = c + dir * outer,
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        if (dot > 0.001f) {
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = dot,
                center = c + dir * (outer + r * 0.12f),
            )
        }
    }
    // 内圈再套一层短芒，烟花才有内外两层的层次
    val innerRays = rays / 2
    for (i in 0 until innerRays) {
        val angle = ((i + 0.5f) / innerRays) * 2f * PI.toFloat()
        val dir = Offset(cos(angle), sin(angle))
        drawLine(
            color = color.copy(alpha = alpha * 0.7f),
            start = c + dir * (reach * 0.12f),
            end = c + dir * (reach * 0.28f),
            strokeWidth = stroke * 0.85f,
            cap = StrokeCap.Round,
        )
    }
    if (dissipate > 0.02f) {
        drawCircle(color = color.copy(alpha = alpha * 0.55f), radius = r * 0.1f * dissipate, center = c)
    }
}

/** 灯笼：挂绳、灯骨、金盖盖沿、绳结流苏。绕挂绳顶端轻摆，才不会像贴纸。 */
internal fun DrawScope.drawLantern(c: Offset, r: Float, body: Color, gold: Color, sway: Float = 0f) {
    rotate(degrees = sway * 3.5f, pivot = Offset(c.x, c.y - r * 1.35f)) {
        drawLine(
            color = gold.copy(alpha = 0.6f),
            start = Offset(c.x, c.y - r * 1.35f),
            end = Offset(c.x, c.y - r * 0.96f),
            strokeWidth = r * 0.045f,
            cap = StrokeCap.Round,
        )
        val w = r * 1.5f
        val h = r * 1.7f
        val topLeft = Offset(c.x - w / 2f, c.y - h / 2f)
        val size = Size(w, h)
        drawOval(brush = matteBrush(body, topLeft, size, shade = 0.14f, lift = 0.05f), topLeft = topLeft, size = size)
        // 灯骨：两道内收弧线 + 一圈极淡的外轮廓，线宽统一
        for (k in listOf(0.36f, 0.68f)) {
            drawOval(
                color = gold.copy(alpha = 0.42f),
                topLeft = Offset(c.x - w * k / 2f, topLeft.y),
                size = Size(w * k, h),
                style = Stroke(width = r * 0.032f),
            )
        }
        drawOval(
            color = body.mixWith(Color.Black, 0.22f).copy(alpha = 0.35f),
            topLeft = topLeft,
            size = size,
            style = Stroke(width = r * 0.028f),
        )
        // 上下金盖：盖身 + 一道盖沿细线
        val capShade = gold.mixWith(Color.Black, 0.18f)
        drawRoundRect(
            color = gold,
            topLeft = Offset(c.x - r * 0.3f, c.y - r * 0.99f),
            size = Size(r * 0.6f, r * 0.15f),
            cornerRadius = CornerRadius(r * 0.06f),
        )
        drawRoundRect(
            color = capShade,
            topLeft = Offset(c.x - r * 0.34f, c.y - r * 0.86f),
            size = Size(r * 0.68f, r * 0.05f),
            cornerRadius = CornerRadius(r * 0.025f),
        )
        drawRoundRect(
            color = gold,
            topLeft = Offset(c.x - r * 0.3f, c.y + r * 0.84f),
            size = Size(r * 0.6f, r * 0.15f),
            cornerRadius = CornerRadius(r * 0.06f),
        )
        drawRoundRect(
            color = capShade,
            topLeft = Offset(c.x - r * 0.34f, c.y + r * 0.81f),
            size = Size(r * 0.68f, r * 0.05f),
            cornerRadius = CornerRadius(r * 0.025f),
        )
        // 流苏：绳结 + 三缕
        drawCircle(color = gold, radius = r * 0.065f, center = Offset(c.x, c.y + r * 1.05f))
        for (i in -1..1) {
            drawLine(
                color = gold.copy(alpha = 0.8f),
                start = Offset(c.x + i * r * 0.05f, c.y + r * 1.1f),
                end = Offset(c.x + i * r * 0.13f, c.y + r * 1.36f),
                strokeWidth = r * 0.035f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** 圆月：月海暗斑 + 两朵云带错动。光晕只做环境光，不在月面上打高光。 */
internal fun DrawScope.drawMoon(c: Offset, r: Float, moon: Color, cloud: Color, drift: Float = 0f, glow: Float = 0.5f) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(moon.mixWith(Color.White, 0.35f), moon.copy(alpha = 0f)),
            center = c,
            radius = r * 1.4f,
        ),
        radius = r * 1.4f,
        center = c,
        alpha = 0.16f + 0.2f * glow,
    )
    val discR = r * 0.78f
    drawMatteCircle(c, discR, moon, shade = 0.1f, lift = 0.07f)
    // 月海：三块极淡的暗斑，只到「看得出是月亮」为止
    val mare = moon.mixWith(Color.Black, 0.1f).copy(alpha = 0.28f)
    drawCircle(color = mare, radius = discR * 0.22f, center = c + Offset(-discR * 0.28f, -discR * 0.18f))
    drawCircle(color = mare, radius = discR * 0.15f, center = c + Offset(discR * 0.12f, discR * 0.1f))
    drawCircle(color = mare, radius = discR * 0.09f, center = c + Offset(-discR * 0.05f, discR * 0.36f))
    // 云带压住月面下缘并左右错动，圆月才不至于像一颗孤零零的球
    drawCloud(c + Offset(-r * 0.2f + drift * r * 0.07f, r * 0.55f), r * 0.6f, cloud, alpha = 0.78f)
    drawCloud(c + Offset(r * 0.3f - drift * r * 0.07f, r * 0.85f), r * 0.42f, cloud, alpha = 0.6f)
}

/** 粽子：斜向缠叶纹 + 横绳 + 绳结垂头。 */
internal fun DrawScope.drawZongzi(c: Offset, r: Float, leaf: Color, vein: Color, string: Color) {
    val apex = Offset(c.x, c.y - r * 0.85f)
    val left = Offset(c.x - r * 0.82f, c.y + r * 0.62f)
    val right = Offset(c.x + r * 0.82f, c.y + r * 0.62f)
    val path = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(right.x, right.y)
        lineTo(left.x, left.y)
        close()
    }
    // 圆角靠「圆角描边垫底 + 填充盖住内半边」得到，Path 本身没有圆角 API
    drawPath(path, color = leaf, style = Stroke(width = r * 0.2f, join = StrokeJoin.Round))
    drawPath(
        path,
        brush = matteBrush(leaf, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), shade = 0.12f, lift = 0.06f),
    )
    // 粽叶的缠绕纹：两个方向交错，越往下越宽；用叶色压暗，深浅卡上都读得出
    val wrap = leaf.mixWith(Color.Black, 0.25f).copy(alpha = 0.5f)
    for (i in 1..3) {
        val t = i / 4f
        val y = apex.y + (left.y - apex.y) * t
        val half = r * 0.82f * t * 0.8f
        drawLine(
            color = wrap,
            start = Offset(c.x - half, y + r * 0.05f),
            end = Offset(c.x + half, y - r * 0.07f),
            strokeWidth = r * 0.032f,
            cap = StrokeCap.Round,
        )
    }
    for (i in 1..2) {
        val t = (i + 0.5f) / 4f
        val y = apex.y + (left.y - apex.y) * t
        val half = r * 0.82f * t * 0.8f
        drawLine(
            color = vein.copy(alpha = 0.55f),
            start = Offset(c.x - half, y - r * 0.06f),
            end = Offset(c.x + half, y + r * 0.05f),
            strokeWidth = r * 0.032f,
            cap = StrokeCap.Round,
        )
    }
    // 捆绳：一道横绳 + 绳结 + 两缕垂下的绳头
    drawLine(
        color = string,
        start = Offset(c.x - r * 0.5f, c.y - r * 0.02f),
        end = Offset(c.x + r * 0.5f, c.y + r * 0.12f),
        strokeWidth = r * 0.06f,
        cap = StrokeCap.Round,
    )
    drawCircle(color = string, radius = r * 0.075f, center = Offset(c.x + r * 0.3f, c.y + r * 0.08f))
    drawLine(
        color = string.copy(alpha = 0.85f),
        start = Offset(c.x + r * 0.3f, c.y + r * 0.12f),
        end = Offset(c.x + r * 0.42f, c.y + r * 0.42f),
        strokeWidth = r * 0.045f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = string.copy(alpha = 0.85f),
        start = Offset(c.x + r * 0.3f, c.y + r * 0.12f),
        end = Offset(c.x + r * 0.22f, c.y + r * 0.46f),
        strokeWidth = r * 0.045f,
        cap = StrokeCap.Round,
    )
}

/** 菊：三层收尖花瓣（外圈先画）+ 花心一圈细蕊。整圈慢转，首尾无缝。 */
internal fun DrawScope.drawChrysanthemum(c: Offset, r: Float, petal: Color, core: Color, spin: Float = 0f) {
    rotate(degrees = spin, pivot = c) {
        listOf(1.0f, 0.76f, 0.52f).forEachIndexed { index, length ->
            val count = 16 - index * 2
            val color = petal.mixWith(Color.White, 0.09f * index)
            val len = r * length
            val wid = r * 0.115f * (1f - index * 0.12f)
            rotate(degrees = index * 11f, pivot = c) {
                for (i in 0 until count) {
                    rotate(degrees = i * 360f / count, pivot = c) {
                        val path = Path().apply {
                            moveTo(c.x, c.y)
                            cubicTo(c.x + wid, c.y - len * 0.3f, c.x + wid * 0.85f, c.y - len * 0.8f, c.x, c.y - len)
                            cubicTo(c.x - wid * 0.85f, c.y - len * 0.8f, c.x - wid, c.y - len * 0.3f, c.x, c.y)
                            close()
                        }
                        drawPath(path, color = color)
                    }
                }
            }
        }
    }
    drawMatteCircle(c, r * 0.19f, core, shade = 0.14f)
    for (i in 0 until 8) {
        val a = i * PI.toFloat() / 4f
        drawCircle(
            color = core.mixWith(Color.Black, 0.2f).copy(alpha = 0.55f),
            radius = r * 0.022f,
            center = c + Offset(cos(a), sin(a)) * r * 0.12f,
        )
    }
}

/** 碗：碗身、碗足、碗沿压边、粥面；热气三缕错开相位往上飘，起步淡入、收尾淡出。 */
internal fun DrawScope.drawBowl(c: Offset, r: Float, bowl: Color, cream: Color, phase: Float = 0f) {
    val rimY = c.y + r * 0.05f
    val halfW = r * 0.85f
    val bowlPath = Path().apply {
        moveTo(c.x - halfW, rimY)
        lineTo(c.x + halfW, rimY)
        arcTo(Rect(c.x - halfW, rimY - r * 0.9f, c.x + halfW, rimY + r * 0.9f), 0f, 180f, false)
        close()
    }
    drawPath(
        bowlPath,
        brush = matteBrush(bowl, Offset(c.x - halfW, rimY), Size(halfW * 2f, r * 0.9f), shade = 0.14f, lift = 0.05f),
    )
    drawRoundRect(
        color = bowl.mixWith(Color.Black, 0.18f),
        topLeft = Offset(c.x - r * 0.32f, rimY + r * 0.82f),
        size = Size(r * 0.64f, r * 0.12f),
        cornerRadius = CornerRadius(r * 0.05f),
    )
    drawRoundRect(
        color = bowl.mixWith(Color.White, 0.16f),
        topLeft = Offset(c.x - r * 0.95f, rimY - r * 0.09f),
        size = Size(r * 1.9f, r * 0.18f),
        cornerRadius = CornerRadius(r * 0.09f),
    )
    drawLine(
        color = bowl.mixWith(Color.Black, 0.2f).copy(alpha = 0.45f),
        start = Offset(c.x - r * 0.78f, rimY + r * 0.09f),
        end = Offset(c.x + r * 0.78f, rimY + r * 0.09f),
        strokeWidth = r * 0.028f,
        cap = StrokeCap.Round,
    )
    // 粥面：夹在碗色与热气色之间，浅色卡上也不会太暗
    drawOval(
        color = bowl.mixWith(cream, 0.55f),
        topLeft = Offset(c.x - r * 0.78f, rimY - r * 0.13f),
        size = Size(r * 1.56f, r * 0.16f),
    )
    for (i in -1..1) {
        val local = (phase + (i + 1) * 0.33f) % 1f
        val alpha = loopEnvelope(local, fadeIn = 0.2f, fadeOut = 0.4f)
        if (alpha <= 0.01f) continue
        val x = c.x + i * r * 0.36f
        val top = rimY - r * (0.3f + local * 0.5f)
        val steam = Path().apply {
            moveTo(x, top)
            cubicTo(x + r * 0.13f, top - r * 0.16f, x - r * 0.13f, top - r * 0.32f, x, top - r * 0.48f)
        }
        drawPath(
            steam,
            color = cream.copy(alpha = alpha * 0.8f),
            style = Stroke(width = r * 0.065f, cap = StrokeCap.Round),
        )
    }
}

/** 雨：斜线错开相位下落，长短不一；每滴起步淡入、收尾淡出，循环处不跳。 */
internal fun DrawScope.drawRain(c: Offset, r: Float, color: Color, phase: Float, count: Int = 6) {
    listOf(
        -0.9f to -0.6f,
        -0.35f to -0.15f,
        0.2f to -0.75f,
        0.75f to -0.2f,
        -0.7f to 0.35f,
        0.45f to 0.45f,
    ).take(count).forEachIndexed { i, (dx, dy) ->
        val local = (phase + i * 0.17f) % 1f
        val alpha = loopEnvelope(local, fadeIn = 0.18f, fadeOut = 0.35f) * 0.85f
        if (alpha <= 0.01f) return@forEachIndexed
        val start = Offset(c.x + dx * r - local * r * 0.22f, c.y + (dy - 0.35f + local * 0.8f) * r)
        val len = r * (0.34f + 0.1f * (i % 3))
        drawLine(
            color = color.copy(alpha = alpha),
            start = start,
            end = Offset(start.x - len * 0.33f, start.y + len),
            strokeWidth = r * 0.05f,
            cap = StrokeCap.Round,
        )
    }
}

/** 假期进度：一条轨道 + 已过实心、今天带呼吸光圈、未到空心。 */
internal fun DrawScope.drawHolidayDots(
    c: Offset,
    r: Float,
    accent: Color,
    soft: Color,
    dayIndex: Int,
    totalDays: Int,
    breath: Float = 0f,
) {
    val count = totalDays.coerceIn(1, 9)
    val gap = r * 0.14f
    val diameter = min(r * 0.32f, (r * 2.2f - gap * (count - 1)) / count)
    val totalWidth = diameter * count + gap * (count - 1)
    val startX = c.x - totalWidth / 2f
    val cy = c.y
    drawLine(
        color = soft.copy(alpha = 0.4f),
        start = Offset(startX + diameter / 2f, cy),
        end = Offset(startX + totalWidth - diameter / 2f, cy),
        strokeWidth = r * 0.045f,
        cap = StrokeCap.Round,
    )
    for (i in 0 until count) {
        val center = Offset(startX + i * (diameter + gap) + diameter / 2f, cy)
        when {
            i < dayIndex - 1 -> drawMatteCircle(center, diameter / 2f, accent, shade = 0.1f)
            i == dayIndex - 1 -> {
                // 今天那一颗带呼吸，一眼能看出「进行到哪天」
                val radius = diameter / 2f * (1f + 0.1f * breath)
                drawCircle(
                    color = accent.copy(alpha = 0.22f + 0.18f * breath),
                    radius = radius * 1.55f,
                    center = center,
                )
                drawMatteCircle(center, radius, accent, shade = 0.1f)
            }
            else -> drawCircle(
                color = soft.copy(alpha = 0.6f),
                radius = diameter / 2f - r * 0.02f,
                center = center,
                style = Stroke(width = r * 0.045f),
            )
        }
    }
}

/** 雪花晶：六根主枝 + 侧枝 + 中心六边形；[dense] 多一层侧枝，大雪晶才撑得住。 */
internal fun DrawScope.drawSnowCrystal(
    c: Offset,
    r: Float,
    color: Color,
    branch: Boolean = true,
    dense: Boolean = false,
    spin: Float = 0f,
) {
    val width = r * 0.085f
    rotate(degrees = spin, pivot = c) {
        for (i in 0 until 6) {
            rotate(degrees = i * 60f, pivot = c) {
                drawLine(
                    color = color,
                    start = Offset(c.x, c.y),
                    end = Offset(c.x, c.y - r),
                    strokeWidth = width,
                    cap = StrokeCap.Round,
                )
                if (branch) {
                    val stops = if (dense) listOf(0.36f, 0.58f, 0.8f) else listOf(0.44f, 0.7f)
                    for (k in stops) {
                        val y = c.y - r * k
                        val len = r * 0.26f * (1.2f - k)
                        drawLine(
                            color = color,
                            start = Offset(c.x, y),
                            end = Offset(c.x - len, y - len * 0.72f),
                            strokeWidth = width * 0.72f,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = color,
                            start = Offset(c.x, y),
                            end = Offset(c.x + len, y - len * 0.72f),
                            strokeWidth = width * 0.72f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
        if (branch) {
            val hex = Path()
            for (i in 0 until 6) {
                val a = (i * 60f - 90f) * PI.toFloat() / 180f
                val p = Offset(c.x + cos(a) * r * 0.2f, c.y + sin(a) * r * 0.2f)
                if (i == 0) hex.moveTo(p.x, p.y) else hex.lineTo(p.x, p.y)
            }
            hex.close()
            drawPath(
                hex,
                color = color.copy(alpha = color.alpha * 0.75f),
                style = Stroke(width = width * 0.6f, join = StrokeJoin.Round),
            )
        }
    }
}

/** 水滴：哑光底色 + 内侧一道弧影交代体积，不打反光点。 */
internal fun DrawScope.drawDrop(c: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(c.x, c.y - r)
        cubicTo(c.x + r * 0.78f, c.y - r * 0.05f, c.x + r * 0.62f, c.y + r * 0.78f, c.x, c.y + r * 0.78f)
        cubicTo(c.x - r * 0.62f, c.y + r * 0.78f, c.x - r * 0.78f, c.y - r * 0.05f, c.x, c.y - r)
        close()
    }
    drawPath(
        path,
        brush = matteBrush(color, Offset(c.x - r * 0.8f, c.y - r), Size(r * 1.6f, r * 1.8f), shade = 0.1f, lift = 0.06f),
    )
    drawArc(
        color = color.mixWith(Color.Black, 0.18f).copy(alpha = 0.4f * color.alpha),
        startAngle = 20f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(c.x - r * 0.42f, c.y - r * 0.12f),
        size = Size(r * 0.84f, r * 0.84f),
        style = Stroke(width = r * 0.07f, cap = StrokeCap.Round),
    )
}

/** 太阳：长短相间的光芒 + 一圈细环 + 哑光圆盘。 */
internal fun DrawScope.drawSun(
    c: Offset,
    r: Float,
    core: Color,
    ray: Color,
    rays: Int,
    rayLen: Float,
    spin: Float = 0f,
) {
    rotate(degrees = spin, pivot = c) {
        for (i in 0 until rays) {
            rotate(degrees = i * 360f / rays, pivot = c) {
                val len = if (i % 2 == 0) rayLen else rayLen * 0.62f
                drawLine(
                    color = ray,
                    start = Offset(c.x, c.y - r * 0.72f),
                    end = Offset(c.x, c.y - r * (0.72f + len)),
                    strokeWidth = r * 0.085f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
    drawCircle(
        color = ray.copy(alpha = 0.3f),
        radius = r * 0.62f,
        center = c,
        style = Stroke(width = r * 0.035f),
    )
    drawMatteCircle(c, r * 0.55f, core, shade = 0.1f, lift = 0.06f)
}

/** 闪电：圆角靠「描边垫底 + 填充盖住内半边」得到。 */
internal fun DrawScope.drawBolt(c: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(c.x + r * 0.2f, c.y - r * 0.9f)
        lineTo(c.x - r * 0.36f, c.y + r * 0.06f)
        lineTo(c.x + r * 0.02f, c.y + r * 0.06f)
        lineTo(c.x - r * 0.2f, c.y + r * 0.9f)
        lineTo(c.x + r * 0.38f, c.y - r * 0.14f)
        lineTo(c.x, c.y - r * 0.14f)
        close()
    }
    drawPath(path, color = color, style = Stroke(width = r * 0.06f, join = StrokeJoin.Round))
    drawPath(path, color = color)
}

/** 嫩芽：茎 + 两片叶 + 顶芽。 */
internal fun DrawScope.drawSprout(c: Offset, r: Float, leaf: Color, stem: Color, sway: Float = 0f) {
    rotate(degrees = sway * 4f, pivot = Offset(c.x, c.y + r * 0.45f)) {
        drawLine(
            color = stem,
            start = Offset(c.x, c.y + r * 0.45f),
            end = Offset(c.x, c.y - r * 0.08f),
            strokeWidth = r * 0.07f,
            cap = StrokeCap.Round,
        )
        val vein = leaf.mixWith(Color.Black, 0.2f).copy(alpha = 0.55f)
        drawLeaf(Offset(c.x, c.y - r * 0.02f), r * 0.72f, leaf, -40f, 0.44f, vein)
        drawLeaf(Offset(c.x, c.y - r * 0.02f), r * 0.66f, leaf.mixWith(Color.White, 0.18f), 40f, 0.44f, vein)
        drawLeaf(Offset(c.x, c.y - r * 0.06f), r * 0.26f, leaf.mixWith(Color.White, 0.3f), 0f, 0.5f)
    }
}
