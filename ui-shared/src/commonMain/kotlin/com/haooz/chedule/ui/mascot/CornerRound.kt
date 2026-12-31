package com.haooz.chedule.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.*
import com.haooz.chedule.i18n.L10n
import com.haooz.chedule.i18n.MascotChatStr
import com.haooz.chedule.i18n.MascotGameStr as Game
import com.haooz.chedule.i18n.MascotStr
import kotlin.random.Random

internal enum class CornerToy(val title: L10n, val slots: Int) {
    Snack(Game.snack, 3), Ball(MascotStr.ball, 3), Echo(Game.echo, 3),
    Bubbles(MascotStr.bubbles, 4), Pond(Game.pond, 3), Star(MascotStr.stars, 3), Garden(Game.garden, 4)
}

// 在两个主页间共享。整轮都玩过才重新洗牌，读屏用户也可以点名玩某一项。
internal class CornerGames(private val random: Random = Random.Default) {
    private val remaining = ArrayDeque<CornerToy>()
    var last: CornerToy? = null
        private set

    fun draw(requested: CornerToy? = null): CornerToy {
        if (remaining.isEmpty()) {
            remaining.addAll(CornerToy.entries.shuffled(random))
            if (remaining.first() == last) remaining.addLast(remaining.removeFirst())
        }
        val next = requested?.also { remaining.remove(it) } ?: remaining.removeFirst()
        last = next
        return next
    }
}

internal class CornerRound(val toy: CornerToy, talk: CompanionTalk, random: Random = Random.Default) {
    val star = random.nextInt(3)
    val first = random.nextBoolean()
    val order = (0..2).shuffled(random)
    val nibbleDelay = random.nextLong(1550, 2700)
    val beat = Animatable(1f)
    val breath = Animatable(0f)
    var holding by mutableStateOf(false)
    var approaching by mutableStateOf(false)
    var showOrder by mutableStateOf(false)
    val instruction get() = order.joinToString(" → ") { Game.lamps[it]() }
    private val opening = when (toy) {
        CornerToy.Ball -> talk.pick(MascotChatStr.ballStart)
        CornerToy.Bubbles -> talk.pick(MascotChatStr.bubbleStart)
        CornerToy.Star -> MascotStr.cardPeek()
        CornerToy.Snack -> Game.hungry(Game.food[order[star]]())
        CornerToy.Echo -> Game.glow()
        CornerToy.Pond -> Game.wait()
        CornerToy.Garden -> Game.sow()
    }
    var covered by mutableStateOf(false)
        private set
    var hits by mutableIntStateOf(0)
        private set
    var popped by mutableIntStateOf(0)
        private set
    var choice by mutableIntStateOf(-1)
        private set
    var attempts by mutableIntStateOf(0)
        private set
    var missed by mutableStateOf(false)
        private set
    var light by mutableIntStateOf(-1)
        private set
    var ready by mutableStateOf(false)
        private set
    val finished get() = hits >= when (toy) {
        CornerToy.Star, CornerToy.Snack, CornerToy.Pond -> 1
        CornerToy.Garden -> toy.slots - 1
        else -> toy.slots
    }
    val correct get() = toy != CornerToy.Star || choice == star
    val ballSlot get() = if (hits >= 2) 1 else if ((hits == 0) == first) 2 else 0
    val flowerPot get() = if (first) 0 else toy.slots - 1

    fun hideStar() { if (toy == CornerToy.Star && !finished) covered = true }
    fun signal(index: Int) { if (toy == CornerToy.Echo && !ready) light = index }
    fun invite() {
        light = -1
        ready = true
        missed = false
    }

    fun prompt(): String = when (toy) {
        CornerToy.Snack -> if (missed) Game.picky(Game.food[order[star]]()) else opening
        CornerToy.Pond -> if (ready) Game.bite() else if (missed) Game.early() else opening
        CornerToy.Echo -> when {
            !ready -> opening
            missed -> Game.nudge(Game.lamps[order[hits]]())
            showOrder -> instruction
            else -> Game.repeat()
        }
        CornerToy.Garden -> if (hits == 0) opening else if (hits == 1) Game.leaves() else Game.bud()
        CornerToy.Star -> if (covered) MascotStr.cardPick() else opening
        CornerToy.Ball -> if (hits == 0) opening else if (hits == 1) MascotStr.ballMore() else MascotStr.ballLast()
        CornerToy.Bubbles -> if (hits == 0) opening else if (hits == 3) MascotStr.lastBubble()
            else MascotStr.bubblesLeft(toy.slots - hits)
    }

    fun result(talk: CompanionTalk): String = talk.pick(when (toy) {
        CornerToy.Ball -> MascotChatStr.ballWin
        CornerToy.Bubbles -> MascotChatStr.bubbleWin
        CornerToy.Star -> if (correct) MascotChatStr.starWin else MascotChatStr.starMiss
        CornerToy.Snack -> Game.yum
        CornerToy.Echo -> Game.lanterns
        CornerToy.Pond -> Game.caught
        CornerToy.Garden -> Game.bloom
    })

    fun label(index: Int): String = when (toy) {
        CornerToy.Ball -> MascotStr.ballTarget(minOf(3, hits + 1))
        CornerToy.Bubbles -> MascotStr.bubbleTarget(index + 1)
        CornerToy.Star -> if ((!covered || finished) && index == star) MascotStr.cardPosition(index + 1)
            else MascotStr.cardTarget(index + 1)
        CornerToy.Snack -> Game.feed(Game.food[order[index]]())
        CornerToy.Pond -> Game.reel()
        CornerToy.Garden -> if (index == flowerPot) Game.pot() else Game.water(if (first) index else index + 1)
        CornerToy.Echo -> if (light == index) Game.flash(Game.lamps[index]()) else Game.lamp(Game.lamps[index]())
    }

    fun spent(index: Int) = popped and (1 shl index) != 0

    fun available(index: Int): Boolean = !finished && index in 0 until toy.slots && when (toy) {
        CornerToy.Ball -> index == ballSlot
        CornerToy.Bubbles -> !spent(index)
        CornerToy.Star -> covered
        CornerToy.Snack -> true
        CornerToy.Pond -> index == 1
        CornerToy.Garden -> index != flowerPot && !spent(index)
        CornerToy.Echo -> ready && !spent(index)
    }

    fun hit(index: Int): Boolean {
        if (!available(index)) return false
        attempts++
        choice = index
        missed = when (toy) {
            CornerToy.Snack -> index != star
            CornerToy.Echo -> index != order[hits]
            CornerToy.Pond -> !ready
            else -> false
        }
        if (missed) return true
        if (toy == CornerToy.Bubbles || toy == CornerToy.Garden || toy == CornerToy.Echo) {
            popped = popped or (1 shl index)
        }
        hits++
        return true
    }
}
