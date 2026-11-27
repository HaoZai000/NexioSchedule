package com.haooz.chedule.i18n

/** 今日助手卡文案。动态模板句按 %s/%d 出现顺序传参，英文单复数用 Lp。 */
object AssistantStr {

    // ── 卡片主行、时间口径、教室与天气定位 ──
    val inClass = L("正在上课", "In class")
    val inClassPage = L("正在上课 · %d/%d", "In class · %d/%d")
    val nextClass = L("下节课", "Next class")
    val noCourseTodayRest = L("今日无课，批准躺平", "No classes today — enjoy the blank space")
    val noCourseNow = L("当前无课", "No class right now")
    val alreadyStarted = L("已开始", "Started")
    val alreadyEnded = L("已结束", "Ended")
    val secondsToStart = L("%d 秒后", "in %d s")
    val secondsLeft = L("还剩 %d 秒", "%d s left")
    val durationHourMinute = L("%d小时%d分钟", "%d hr %d min")
    val durationHour = L("%d小时", "%d hr")
    val durationMinute = L("%d 分钟", "%d min")
    val durationToStart = L("%s后", "in %s")
    val durationLeft = L("还剩 %s", "%s left")
    val roomTbd = L("教室待定", "Room TBD")
    val locationFailedTapRetry = L("定位走丢了 · 点击重试", "Location lost · Tap to retry")
    val locationPermissionNeeded = L("需要定位权限 · 点击授权", "Location permission needed · Tap to allow")
    val weatherServiceTapRetry = L("天气离线中 · 点击重试", "Weather offline · Tap to retry")

    // ── 明日预告与时间残缺 ──
    val tomorrowFree = L(" · 明天没课，闹钟可以静音了", " · No classes tomorrow — mute the alarm")
    val tomorrowFirstTbd = L("首节时间待定", "1st TBD")
    val tomorrowStartsWith = L("首节 %s", "1st: %s")
    val tomorrowCount = L(" · 明天 %d 节（%s），早睡", " · %d tomorrow (%s) · sleep early")
    val timesMissingFillFirst = Lp(
        "%d 节课没填时间，我只能先干瞪眼",
        "%d class has no time — I'm flying blind",
        "%d classes have no times — I'm flying blind"
    )
    val timesMissingNoCountdown = Lp(
        "%d 节课时间空白，光写课名不算排好",
        "%d class is missing a time — a title isn't a schedule",
        "%d classes are missing times — titles aren't a schedule"
    )
    val timesMissingFixIt = Lp(
        "还有 %d 节课缺时间，补一下吧",
        "%d class needs a time — quick fix",
        "%d classes need times — quick fix"
    )
    val timesMissingSuffix = Lp(
        " · 另有 %d 节未填时间",
        " · %d untimed class",
        " · %d untimed classes"
    )

    // ── 今天没课：分时段轮换 ──
    val freeMorningAlarm = L("没课的早八，闹钟只是背景音乐", "Class-free morning — alarms are optional")
    val freeMorningBed = L("今日无课，床单对你发出续费邀请", "No classes — your bed just extended your lease")
    val freeMorningSleepIn = L("多睡会儿，早餐和午餐合并也行", "Sleep in — brunch still counts")
    val freeAmPlanIt = L("上午空白，别一键托管给短视频", "Open morning — don't outsource it to short videos")
    val freeAmLibrary = L("图书馆这会儿还有座，去不去随你", "Library has seats, in case you're feeling ambitious")
    val freeAmPrecious = L("清闲的上午很稀缺，省着点刷", "Quiet mornings are rare — spend this one slowly")
    val freeNoonMeals = L("没课也得吃正餐，胃不接受饼干敷衍", "No class doesn't make snacks a meal")
    val freeNoonStomach = L("午饭吃热乎点，下午才有力气摸鱼", "Get a warm lunch — you'll need the fuel")
    val freeNoonFreedom = L("不用赶下节课的午饭，自带滤镜", "Unhurried lunch — rare campus luxury")
    val freePmRealWork = L("下午整块空白，清一件正事就够本", "Free afternoon — one real task is a win")
    val freePmSunshine = L("外面光线不错，出门晒五分钟也算运动", "Decent light outside — a short walk counts")
    val freePmProgressBar = L("下午进度条稳居 0%%，状态非常稳定", "Afternoon progress at 0%% — impressively consistent")
    val freeEveUnwind = L("晚上随便浪，别浪成凌晨三点", "Free night — just don't drift into 3am")
    val freeEvePhone = L("自由夜晚，手机已准备好接管你的注意力", "Free evening — your phone is ready whenever you are")
    val freeEveStayUp = L("知道你要熬夜，把上限往回拉一小时就行", "If you're staying up, shave an hour off the usual")
    val freeNightWrapUp = L("深夜工时含金量极低，收工吧", "Late-night hours rarely pay off — wrap it up")
    val freeNightSleep = L("没课的夜，往往死于「再看五分钟」", "Class-free nights usually end with \"five more minutes\"")
    val freeNightFaceYourself = L("关灯吧，明天的事明天再解释", "Lights out — tomorrow can handle itself")
    val noClassToday = L("今日无课", "No classes today")

    // ── 正在上课与连堂间隙 ──
    val endWrapUpNow = L("马上响铃，桌面的东西可以归位了", "Seconds left — start packing")
    val endAtTheBell = L("铃在门口了，保持镇定", "Bell's at the door — stay cool")
    val endFinalSeconds = L("最后几十秒，胜利就在拉链口", "Final seconds — zip up mentally")
    val endWindDown = L("进尾声了，记好最后一句总结", "Winding down — catch the last takeaway")
    val endPackUp = L("书包已经在工位待命了", "Backpack is officially on standby")
    val endHangIn = L("再撑一小会儿，马上解锁自由", "Almost out — hang in there")
    val ongoingKeepRhythm = L("后半程最容易断线，稳住", "Back half — easy stretch to zone out")
    val ongoingSecondHalf = L("讲到一半多，把灵魂叫回来一点", "Past halfway — bring your focus back")
    val ongoingKeyPart = L("考点经常藏在这段，盯紧", "Key stuff tends to hide right here")
    val ongoingMidClass = L("中段最考验定力，先别看表", "Mid-class — resist checking the clock")
    val ongoingOwnPace = L("按自己的节奏记，不慌", "Keep your own pace")
    val ongoingNoEarlyDone = L("离下课还早，先别提前打包心神", "Not over yet — stay in the room")
    val ongoingJustStarted = L("刚开讲，先坐稳", "Just started — settle in")
    val ongoingSaveFocus = L("战线还长，电量省着点用", "Long stretch ahead — ration your focus")
    val ongoingLongStretch = L("这节挺长，别前十分钟就交卷", "Long session — don't burn out early")
    val gapBackToBack = L(" · 连堂，东西别收太干净", " · Back-to-back — stay unpacked")
    val gapQuickRefuel = L(" · 下节紧接着来，先喝口水", " · Next one's immediate — grab water")
    val gapCatchBreath = L(" · 下课能喘口气，别浪费", " · Breather ahead — take it")
    val gapLeaveRoom = L(" · 后面有大空档，随时撤退", " · Big gap after — free to roam")

    // ── 课间提示 ──
    val breakGrabSeat = L("马上开讲，先去占个好位", "Starting in a sec — claim a seat")
    val breakBellAboutToRing = L("铃声在路上了，人呢", "Bell's on the way — you in?")
    val breakZeroBuffer = L("缓冲归零，直接推门", "Zero buffer — walk straight in")
    val breakHeadBack = L("回 %s 吧，咖啡也救不了踩点", "Back to %s — move along")
    val breakDontCutClose = L("去 %s，别每次都演压哨绝杀", "Off to %s — skip the buzzer-beater")
    val breakOnYourFeet = L("课间余额见底，起身去 %s", "Break's nearly out — head to %s")
    val breakWatchTheClock = L("课间所剩无几，回 %s 稳妥", "Clock's ticking — back to %s")
    val breakClassWaiting = L("回 %s 吧，%s 等开场了", "%2\$s starts soon in %1\$s")
    val breakPlanRoute = L("趁这几分钟走去 %s 正好", "Good window to walk to %s")
    val breakNextRoom = L("课间过半，下一站 %s", "Halfway done — next stop %s")
    val breakChill = L("课间 · 下节 %s 在 %s", "Break · %s next in %s")
    val breakNoNewStarts = L("闭眼放空两分钟，比刷手机回血快", "Rest your eyes — beats scrolling")
    val breakDontWander = L("下节在 %s，别逛出信号区", "Next in %s — stay in orbit")
    val breakLongBreak = L("长课间，扫两眼 %s 算赚到", "Long break — skimming %s wouldn't hurt")
    val breakRecover = L("喝口水伸个懒腰，回点蓝", "Hydrate and stretch — top up")
    val breakOwnRhythm = L("还早，自己安排", "Still early — your call")
    val breakBigGap = L("大空档 · 下节 %s 在 %s", "Big gap · %s next in %s")
    val breakTimeYours = L("这段归你，怎么挥霍都行", "Free block — spend it however")

    // ── 今日已上完与全天强度预告 ──
    val doneClaimKnowledge = Lp(
        "%d 节全清，记住多少看缘分",
        "%d class cleared — keep whatever stuck",
        "%d classes cleared — keep whatever stuck"
    )
    val doneNextLevel = Lp(
        "%d 节通关，隐藏关卡叫作业",
        "%d class cleared — boss fight: homework",
        "%d classes cleared — boss fight: homework"
    )
    val doneOffClock = Lp(
        "%d 节收工，正式下班",
        "%d class done — off the clock",
        "%d classes done — off the clock"
    )
    val doneOnPlan = L("已完成 %d/%d 节，按剧本走", "%d/%d done — right on script")
    val doneProgress = L("进度 %d/%d，尾盘稳住", "%d/%d done — keep it steady")
    val doneSteadyFinish = L("今日份营业结束，体面收尾", "Closed for the day — clean finish")
    val planHeavy = L("今日 %d 节硬核副本", "Heavy %d-class slate")
    val planHeavyRation = L("%d 节连战注意续航", "Full %d-class day")
    val planHeavyBattery = L("今天 %d 节省着点电", "Busy %d-class load")
    val planNormal = L("今日 %d 节标准配置", "Standard %d-class day")
    val planNormalPace = L("%d 节常规节奏", "Steady %d-class pace")
    val planNormalFollow = L("今天 %d 节按表走", "Normal %d-class day")
    val planFewDontFloat = Lp("今天就 %d 节", "Only %d class", "Only %d classes")
    val planFewSpendWisely = Lp("只有 %d 节可刷", "Just %d class", "Just %d classes")
    val planLightDay = Lp("轻量 %d 节配置", "%d light class", "%d light classes")

    // ── 第一节课前、时段追加与兜底 ──
    val firstFarHours = L("%s · 第一节还远，先顾好自己", "%s · First class is hours away")
    val firstFarOwnRhythm = L("%s · 时间大把，按你的节奏开机", "%s · Plenty of runway — ease in")
    val firstFarDontCrash = L("%s · 还早着呢，先干点正经或不正经的事", "%s · Wide open for now")
    val first90Room = L("%s · 时间够，去 %s 不用起跑姿势", "%s · No sprint needed to %s")
    val first90Until = L("%s · 离 %s 还有一阵子", "%s · %s is still a while away")
    val first90NoRush = L("%s · 不急，但别跟床签续约", "%s · No rush — just don't re-sign with bed")
    val first30GetReady = L("%s · 可以收拾东西，准备去 %s", "%s · Time to pack up for %s")
    val first30PackUp = L("%s · %s 快开始了，包该背上了", "%s · Grab your gear for %s")
    val first30WarmUp = L("%s · 喝口热水，把 CPU 唤醒", "%s · Warm up the brain a little")
    val first15HeadOut = L("差不多该动身去 %s 了", "Time to head for %s")
    val first15RouteSet = L("%s，出发前确认一眼门牌号", "Double-check the room for %s")
    val first15Buffer = L("去 %s 留点缓冲，不跟电梯赌命", "Head to %s — don't bet on the elevator")
    val first5NoDawdle = L("别磨蹭了，目标 %s", "Move out — next stop %s")
    val first5SteadyWalk = L("去 %s，稳步走过去刚好", "Steady walk to %s")
    val first5LeaveNow = L("现在出门，正好和 %s 双向奔赴", "Leave now to meet %s on time")
    val first1KeepPace = L("快走去 %s，不跑但别晃", "Brisk walk to %s — no strolling")
    val first1NoSprint = L("到 %s 冲刺也省不了三秒，稳住", "Sprinting to %s won't bend time")
    val first1TakeSeat = L("到 %s 先挑个好座位", "Claim a good seat at %s")
    val hintAfternoonMore = L(" · 下午还有 %d 节", " · %d more this afternoon")
    val hintEveningMore = L(" · 晚上还有 %d 节", " · %d more tonight")
    val rushHurryIn = L("就差推门了，快进 %s", "Right at the door — into %s")
    val rushBellRinging = L("铃都响了，%s 就在前面", "Bell's ringing — %s is right there")
    val rushStraightIn = L("%s 马上开讲，直接进", "%s is starting — walk right in")
    val readyFollowSchedule = Lp("今天 %d 节，按表营业", "%d class on deck", "%d classes on deck")
    val readyDayPlanned = Lp(
        "%d 节已排好，祝顺利",
        "%d class scheduled — have a good one",
        "%d classes scheduled — have a good one"
    )
    val readyScheduleSet = Lp("今日 %d 节已就位", "%d class locked in", "%d classes locked in")
}
