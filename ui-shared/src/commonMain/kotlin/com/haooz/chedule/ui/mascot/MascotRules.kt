package com.haooz.chedule.ui.mascot

import com.haooz.chedule.data.storage.KeyValueStore
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number

internal data class Festival(val eve: Boolean, val countdown: Int)

internal fun festival(now: LocalDateTime): Festival {
    val eve = now.month.number == 12 && now.day == 31
    val count = if (eve && now.hour == 23 && now.minute == 59 && now.second >= 50) 60 - now.second else 0
    return Festival(eve, count)
}

// 平时只在整分刷新。跨年最后十秒对齐本地时钟，唤醒晚了也不补播错过的秒数。
internal fun nextMascotTickMillis(now: LocalDateTime): Long {
    val seconds = if (festival(now).eve && now.hour == 23 && now.minute == 59) {
        (50 - now.second).coerceAtLeast(1)
    } else 60 - now.second
    return (seconds * 1000L - now.nanosecond / 1_000_000).coerceAtLeast(1L)
}

internal class FestivalOpening(
    private val date: LocalDate, private val key: String, val waitMillis: Long,
) {
    // 页面切换可取消等待。等演员真的登场再记账，避免打断或重复创建页面时吞掉首演。
    fun start(now: LocalDateTime, store: KeyValueStore, perform: () -> Unit) {
        if (date != now.date || !hasRoomBeforeCountdown(now, 0) || store.getInt(key, 0) >= date.year) return
        perform()
        store.edit { putInt(key, date.year) }
    }
}

private fun hasRoomBeforeCountdown(now: LocalDateTime, wait: Long): Boolean {
    if (!festival(now).eve || now.hour != 23 || now.minute != 59) return true
    val left = (50 - now.second) * 1000L - now.nanosecond / 1_000_000
    return left >= wait + Outfit.Midnight.durationMs()
}

internal fun DailyCostume.opening(now: LocalDateTime, store: KeyValueStore, motion: Boolean): FestivalOpening? {
    val key = event ?: return null
    if (!motion || !shouldPerform(now.date, key, store.getInt(key, 0), motion)) return null
    val midnight = outfit == Outfit.Party && now.day == 1 && now.hour == 0 && now.minute == 0
    val wait = if (midnight) 0L else 560L
    if (!hasRoomBeforeCountdown(now, wait)) return null
    return FestivalOpening(now.date, key, wait)
}

internal enum class Rhythm { Normal, Class, Soon, Done }

internal fun rhythm(minute: Int, ranges: List<Pair<Int, Int>>): Rhythm = when {
    ranges.any { minute >= it.first && minute < it.second } -> Rhythm.Class
    ranges.any { it.first - minute in 1..10 } -> Rhythm.Soon
    ranges.isNotEmpty() && ranges.all { minute >= it.second } -> Rhythm.Done
    else -> Rhythm.Normal
}

internal fun restingMood(now: LocalDateTime, ranges: List<Pair<Int, Int>>) = when {
    rhythm(now.hour * 60 + now.minute, ranges) == Rhythm.Class -> Mood.Serious
    now.hour < 6 -> Mood.Sleep
    now.hour == 23 -> Mood.Drowsy
    else -> Mood.Awake
}

internal fun canGreet(last: Long, now: Long, count: Int) =
    count < 2 && (last == 0L || now - last >= 6 * 60 * 60 * 1000L)
