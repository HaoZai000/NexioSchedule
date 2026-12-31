package com.haooz.chedule.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.platform.Notice
import com.haooz.chedule.i18n.MascotChatStr
import com.haooz.chedule.i18n.MascotStr
import com.haooz.chedule.ui.components.PageSwitchState
import com.haooz.nexioui.topappbar.CollapsibleTopAppBarDefaults
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.time.Clock

@Composable
internal fun MascotHome(
    tab: Int,
    pager: PageSwitchState,
    homePage: Int,
    scrolling: Boolean,
    paused: Boolean,
    switching: Boolean,
    tabPosition: () -> Float,
    notice: Notice?,
    onNotice: () -> Unit,
    dataVersion: Int,
    times: Map<Int, String>,
    glass: SpeechGlass? = null,
    tabFade: CompanionTabFade? = null,
) {
    val stage = LocalMascot.current ?: return
    if (!MascotPrefs.enabled || stage.onboarding || stage.flying) return
    SideEffect { if (!switching) stage.lastTab = tab }
    if (tab !in 0..1) return
    val window = LocalWindowInfo.current
    val density = LocalDensity.current
    val allowMotion = mascotMotionEnabled()
    val container = window.containerSize
    val today = rememberMascotDock(stage, 0, container, switching || (tab == 0 && pager.isAnimating), allowMotion)
    val week = rememberMascotDock(stage, 1, container, switching, allowMotion)
    fun dock(index: Int) = if (index == 0) today else week
    val inset = WindowInsets.statusBars.getTop(density)
    val barBottom = inset + with(density) { CollapsibleTopAppBarDefaults.CollapsedHeight.toPx() }
    // 简报卡在列表模式里会卷到日期栏下方。提前收起浮层，避免盖住日期和拦截选日。
    fun visibility(index: Int, bounds: Rect?) = when {
        bounds == null -> 0f
        index != 0 -> 1f
        else -> (bounds.center.y - barBottom).ease(bounds.width * .14f, bounds.width * .39f)
    }
    fun anchor(index: Int): Rect? = (stage.anchors[index] ?: dock(index).last)?.takeIf {
        it.top >= inset && it.bottom <= container.height &&
            it.center.x in 0f..container.width.toFloat() && visibility(index, it) > 0f
    }
    val betweenHomes = switching && tabFade == null && stage.lastTab in 0..1
    val originTab = if (betweenHomes) stage.lastTab else tab
    val source = anchor(originTab)
    val target = if (betweenHomes) anchor(1 - originTab) else null
    val rect = source ?: target ?: return
    val originAlpha = visibility(originTab, source)
    val targetAlpha = visibility(1 - originTab, target)
    val active = !paused && !switching && tabFade == null && originAlpha > .9f &&
        stage.anchors[originTab] != null && window.isWindowFocused
    val motion = active && allowMotion
    val travelling = betweenHomes && !paused && allowMotion
    val memory = remember { FaceMemory() }
    val launch = remember(switching) { memory.last }
    // 只在摆放与绘制时读取翻页时钟。快速点回原页时仍沿同一条弧线返回，不再补播一次飞行。
    val path = remember(travelling, originTab, source, target, tabPosition) {
        derivedStateOf {
            if (travelling && source != null && target != null) {
                tabFlightFrame(source, target, originTab, tabPosition(), launch)
            } else null
        }
    }
    val touch = rememberPetTouch(motion)
    val haptic = LocalHapticFeedback.current
    val store = MascotPrefs.store
    val now = rememberMascotTime(active)
    var reaction by remember { mutableIntStateOf(0) }
    var face by remember { mutableStateOf<Mood?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var mailBubble by remember { mutableStateOf(false) }
    var show by remember { mutableIntStateOf(0) }
    var year by remember { mutableStateOf<Int?>(null) }
    val talk = stage.talk
    var game by remember { mutableStateOf<CornerRound?>(null) }
    val festival = festival(now)
    val count = festival.countdown
    val tick = remember(count, motion) { Animatable(if (motion && count > 0) 0f else 1f) }
    LaunchedEffect(tick) {
        if (tick.value < 1f) tick.animateTo(1f, tween(723, easing = LinearEasing))
    }
    val day = rememberCompanionDay(now.date, dataVersion, times)
    val ranges = day?.ranges.orEmpty()
    val idle = restingMood(now, ranges)
    val days = rememberFriendDays(now.date)
    val costume = remember(now.date) { dailyCostume(now.date) }
    val outfit = costume.outfit
    var opening by remember(motion, now.date, costume) {
        mutableStateOf(costume.opening(now, store, motion))
    }
    var entry by remember { mutableStateOf(ShowStart(outfit)) }
    var scene by remember { mutableStateOf(Outfit.Party) }
    val performing = motion && count == 0 && show != 0
    LaunchedEffect(active, count > 0) {
        if (!active || count > 0) {
            show = 0
            message = null
        }
    }

    fun react(mood: Mood, text: String? = null, mail: Boolean = false) {
        face = mood
        message = text
        mailBubble = mail
        reaction++
    }
    fun play(toy: CornerToy? = null) {
        if (count > 0 || notice != null || !active || performing) return
        stage.greeted = true
        game = CornerRound(stage.games.draw(toy), talk)
        react(Mood.Curious)
    }
    LaunchedEffect(active, count, notice?.id, scrolling, pager.isAnimating) {
        if (!active || count > 0 || notice != null || scrolling || pager.isAnimating) game = null
    }
    fun celebrate(costume: Outfit, automatic: Boolean = false) {
        if (count > 0) return
        opening = null
        game = null
        scene = costume
        val number = if (festival.eve) now.year + 1 else now.year
        react(Mood.Stars, when {
            !automatic || costume != Outfit.Party -> talk.pick(costume.showLines)
            festival.eve -> MascotStr.eve()
            else -> MascotStr.year(number)
        })
        if (motion) {
            year = if (costume == Outfit.Party) number else null
            val warp = dragWarp(touch.shift, rect.center, window.containerSize.width.toFloat(),
                rect.width, 72f * density.density)
            entry = ShowStart(outfit, memory.last, warp, idle)
            show = reaction
        }
    }
    LaunchedEffect(reaction, active) {
        if (reaction == 0) return@LaunchedEffect
        delay(1150)
        face = null
        delay(if (show != 0) 4350 else 3000)
        message = null
    }
    // 欢迎页落地的问候不能抢在首演前面。普通节日会等手势结束，跨年零点接着倒数直接登场。
    val ready = opening != null && (opening?.waitMillis == 0L || (!scrolling && !pager.isAnimating &&
        !touch.dragging && game == null && message == null && face == null && !performing))
    LaunchedEffect(opening, ready) {
        val pending = opening ?: return@LaunchedEffect
        if (!ready) return@LaunchedEffect
        delay(pending.waitMillis)
        if (pending !== opening) return@LaunchedEffect
        pending.start(stage.localTime(), store) {
            celebrate(outfit, automatic = true)
            stage.greeted = true
            stage.arrived = false
        }
        opening = null
    }
    LaunchedEffect(active, notice?.id, show, count, stage.arrived, day != null, opening) {
        if (!active || count != 0 || show != 0 || opening != null) return@LaunchedEffect
        val initial = reaction
        delay(if (stage.arrived) 200 else 1300)
        if (reaction != initial) return@LaunchedEffect
        if (notice != null) {
            if (stage.announced != notice.id) {
                stage.announced = notice.id
                react(Mood.Curious, MascotStr.mail(), mail = true)
            }
            stage.arrived = false
            return@LaunchedEffect
        }
        if (stage.arrived) {
            stage.arrived = false
            stage.greeted = true
            react(Mood.Wink, MascotStr.here())
            return@LaunchedEffect
        }
        if (stage.greeted || day == null) return@LaunchedEffect
        val date = now.date.toString()
        val timesToday = if (store.getString("day", "") == date) store.getInt("times", 0) else 0
        val ms = Clock.System.now().toEpochMilliseconds()
        if (canGreet(store.getLong("last", 0), ms, timesToday) && rhythm(now.hour * 60 + now.minute, ranges) != Rhythm.Class) {
            val text = when {
                festival.eve -> MascotStr.eve()
                days in listOf(7, 30, 100, 365) -> MascotStr.friend(days)
                else -> talk.greet(day, now)
            }
            stage.greeted = true
            if (text == store.getString("line", "")) return@LaunchedEffect
            react(Mood.Wink, text)
            store.edit {
                putString("day", date)
                putString("line", text)
                putInt("times", timesToday + 1)
                putLong("last", ms)
            }
        }
    }
    // 翻页时收起普通对话，公告与倒计时继续保留。
    LaunchedEffect(pager.isAnimating) {
        if (pager.isAnimating && !mailBubble && !performing && count == 0) {
            message = null
            face = null
        }
    }
    val label = if (notice == null) MascotStr.pet() else MascotStr.mail()
    var taps by remember { mutableIntStateOf(0) }
    var lastTap by remember { mutableLongStateOf(0) }
    val actions = buildList {
        if (motion && count == 0) add(CustomAccessibilityAction(MascotStr.play()) { celebrate(outfit); true })
        if (notice == null && count == 0 && active) for (toy in CornerToy.entries) {
            add(CustomAccessibilityAction(toy.title()) { play(toy); true })
        }
    }
    val center = rect.center
    val size = with(density) { rect.width.toDp() }
    val smallMotion = rememberCompanionMotion(
        stage, pager, homePage, center, 48f * density.density, idle, memory,
        enabled = motion && !performing && count == 0 && !touch.dragging && game == null,
        quiet = face == null && message == null && notice == null,
        scrolling = scrolling,
    )
    Box(Modifier.fillMaxSize()) {
        // 球从小奈身后抛出来。即使还没飞离角落，紧接着的轻点和下一次拖动也交给小奈。
        val round = game
        if (round != null && active && !performing && count == 0 && notice == null) key(round) {
            CornerToys(round, center, motion, onHit = { finished ->
                if (finished) {
                    react(if (round.correct) Mood.Stars else Mood.Wink, round.result(talk))
                } else react(when {
                    round.missed -> Mood.Curious
                    round.hits % 2 == 0 -> Mood.Smile
                    else -> Mood.Surprise
                })
            }) { if (game === round) game = null }
        }
        // 演出期间保留演员的组合和手势状态，不放置原图标。落地无需重建整组输入节点。
        Box(Modifier.layout { measurable, constraints ->
            val pet = measurable.measure(constraints)
            layout(pet.width, pet.height) { if (!performing) pet.place(0, 0) }
        }.offset {
            val point = path.value?.at ?: center
            IntOffset((point.x - 24.dp.toPx()).roundToInt(), (point.y - 24.dp.toPx()).roundToInt())
        }.graphicsLayer {
            val amount = tabFade?.visibility?.invoke()?.coerceIn(0f, 1f) ?: 1f
            val pageScale = if (tabFade == null) 1f else mix(tabFade.minScale, 1f, amount)
            translationX = (container.width * .5f - center.x) * (1f - pageScale)
            translationY = (container.height * .5f - center.y) * (1f - pageScale)
            scaleX = (path.value?.side ?: rect.width) / rect.width * pageScale
            scaleY = scaleX
            // 今日卡片已滚出视口时没有落点，随可见页淡入淡出，避免悬在已滑走的卡片上。
            val startAlpha = originAlpha * dock(originTab).reveal.value
            alpha = if (betweenHomes) {
                mix(startAlpha, targetAlpha * dock(1 - originTab).reveal.value,
                    kotlin.math.abs(tabPosition() - originTab).coerceIn(0f, 1f))
            } else amount * startAlpha
        }
            .size(48.dp).semantics {
                contentDescription = label
                stateDescription = outfit.label()
                customActions = actions
            }
            .petDrag(touch, active && !performing, onStart = {
                game = null
                message = null
                show = 0
                stage.greeted = true
            }) { gesture ->
                when (gesture) {
                    PetGesture.Play -> play()
                    PetGesture.Toss -> if (motion) celebrate(outfit) else react(Mood.Stars, MascotStr.lift())
                    PetGesture.Pull -> react(Mood.Surprise, talk.pick(MascotStr.pullLines))
                    PetGesture.Stroke -> react(Mood.Shy, talk.pick(MascotStr.strokeLines))
                }
            }
            .combinedClickable(
                interactionSource = null, indication = null,
                enabled = active && !performing,
                onLongClickLabel = MascotStr.hug(),
                hapticFeedbackEnabled = false,
                onLongClick = {
                    game = null
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    message = null
                    stage.greeted = true
                    show = 0
                    react(Mood.Shy, talk.pick(MascotChatStr.cuddle))
                },
                onClick = {
                    game = null
                    show = 0
                    if (notice != null) {
                        message = null
                        onNotice()
                    } else {
                        val ms = Clock.System.now().toEpochMilliseconds()
                        taps = if (ms - lastTap in 0..650) taps + 1 else 1
                        lastTap = ms
                        stage.greeted = true
                        when {
                            taps >= 4 -> react(Mood.Dizzy, talk.pick(MascotStr.dizzyLines))
                            taps == 2 -> react(Mood.Wink, talk.pick(MascotStr.patLines))
                            taps == 3 -> react(Mood.Proud, talk.pick(MascotStr.heartLines))
                            else -> react(when (reaction % 3) {
                                1 -> Mood.Curious
                                2 -> Mood.Wink
                                else -> Mood.Smile
                            },
                                talk.chat(day, stage.localTime(), outfit))
                        }
                    }
                }
            ), contentAlignment = Alignment.Center) {
            MascotFace(
                Modifier.requiredSize(size).petStretch(touch, motion, center, window.containerSize.width.toFloat()),
                if (touch.dragging) Mood.Curious else if (count > 0) Mood.Awake else face ?: idle,
                (motion || travelling) && !performing, outfit, reaction,
                touch = { touch.shift.x / (48f * density.density) },
                animateOnMount = false, memory = memory,
                smallMotion = {
                    path.value?.body ?: countdownPose(count, tick.value) ?: game?.actorPose() ?: smallMotion()
                },
            )
            if (notice != null) key(notice.id) { NoticeBadge(Modifier.align(Alignment.TopEnd), motion) }
        }
        if (performing) key(show) {
            Celebration(center, year, scene, actorSize = size, start = entry) { show = 0 }
        }
        val bubble = when {
            count > 0 -> MascotStr.countdown(count)
            round != null && !round.finished -> round.prompt()
            else -> message
        }
        if (active) {
            MascotBubble(center, size, bubble, motion, tick.asState(), glass) {
                game = null
                if (mailBubble && notice != null && count == 0) onNotice()
                message = null
            }
        }
    }
}
