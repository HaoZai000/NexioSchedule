package com.haooz.chedule.i18n

/**
 * 今日页（日期 pager / 课程列表 / 格言卡 / 跳转日期弹窗）文案。
 * 格言按「场景底池 + 时段加菜」组织为 [L10n] 列表，运行时按场景 × 时段取一条；存 [L10n] 本体、调用时取当前语言，语言切换即时生效。
 * 课程行状态机内部状态键（"未开始/进行中/已结束/未知"）保留在 TodayScreen，参与多处比较与写入故不本地化；仅展示处经本命名空间取词。
 */
object TodayStr {

    // ── 课程行状态 ──
    val notStarted = L("未开始", "Not started", "未開始", "未開始", "未開始")
    val inClass = L("正在进行", "In progress", "正在進行", "正在進行", "進行中")
    val ended = L("已结束", "Ended", "已結束", "已結束", "終了しました")

    // ── 冲突课程组头（今日页完整列出冲突课，只在组前标一次） ──
    val conflictHeader = Lp("时间冲突 · %d 门", "Time conflict · %d course", "Time conflict · %d courses", "時間衝突 · %d 門", "時間衝突 · %d 門", "時間の重複 · %d 科目")

    // ── 节次时间缺省时的兜底显示 ──
    val sectionRange = L("第%d-%d节", "Periods %d-%d", "第%d-%d節", "第%d-%d節", "第%d-%d時限")

    // ── 跳转日期弹窗 ──
    val jumpToDate = L("跳转日期", "Jump to Date", "跳轉日期", "跳轉日期", "日付に移動")
    val yearN = L("%d年", "%d", "%d年", "%d年", "%d年")
    val monthN = L("%d月", "%d", "%d月", "%d月", "%d月")

    // ── 课程分组标题 ──
    val morningClasses = L("上午课程", "Morning classes", "上午課程", "上午課程", "午前の授業")
    val afternoonClasses = L("下午课程", "Afternoon classes", "下午課程", "下午課程", "午後の授業")
    val eveningClasses = L("晚上课程", "Evening classes", "晚上課程", "晚上課程", "夜の授業")

    // ── 空态 ──
    val holidayTodayRest = L("今天是假期，好好休息吧！", "It's a holiday today — enjoy the break!", "今天是假期，好好休息吧！", "今天是假期，好好休息吧！", "今日は休日です。ゆっくり休んでください！")
    val holidayOtherDay = L("这天是假期", "It's a holiday", "這天是假期", "這天是假期", "この日は休日です")
    val noCourseTodayRest = L("今天没有课程，好好休息吧！", "No classes today — enjoy the break!", "今天沒有課程，好好休息吧！", "今天沒有課程，好好休息吧！", "今日は授業がありません。ゆっくり休んでください！")
    val noCourseOtherDay = L("这天没有课程", "No classes on this day", "這天沒有課程", "這天沒有課程", "この日に授業はありません")

    // ── 格言 · 底池：深夜 ──
    val quotesDeepNight: List<L10n> = listOf(
        L("凌晨了，你的黑眼圈在申请吉尼斯", "It's the small hours and your dark circles are applying for a Guinness record", "凌晨了，你的黑眼圈在申請吉尼斯", "凌晨了，你的黑眼圈在申請吉尼斯", "深夜になりました。あなたのクマがギネスに申請中です"),
        L("别修仙了，早八不会为你的仙气让路", "Quit cultivating immortality — your 8 a.m. class won't make way for your aura", "別修仙了，早八不會為你的仙氣讓路", "別修仙了，早八不會為你的仙氣讓路", "修行はやめて。朝8時の授業はあなたのオーラに道を譲らない"),
        L("这个点的努力，感动天感动地，感动不了绩点", "Effort at this hour moves heaven and earth, but not your GPA", "這個點的努力，感動天感動地，感動不了績點", "這個點的努力，感動天感動地，感動不了績點", "この時間の努力は天も地も感動させるが、GPA は感動しない"),
        L("手机还剩 20% 电，你的意志力还剩多少", "Your phone is at 20% battery — how much willpower is left?", "手機還剩 20% 電，你的意志力還剩多少", "手機還剩 20% 電，你的意志力還剩多少", "スマホの電池は 20% 残ってる。あなたの根性はどれくらい残ってる？"),
        L("关机，睡觉，别逼我跪下来求你", "Power off and sleep — don't make me get on my knees and beg", "關機，睡覺，別逼我跪下來求你", "關機，睡覺，別逼我跪下來求你", "電源を切って寝て。ひざまずいて頼まないで"),
        L("你熬的不是夜，是明天迟到的底气", "You're not burning the night — you're banking confidence for being late tomorrow", "你熬的不是夜，是明天遲到的底氣", "你熬的不是夜，是明天遲到的底氣", "夜を耐えているんじゃない、明日遅刻するための自信を溜めてるんだ"),
        L("深夜的你最清醒——清醒地摆烂", "You're at your sharpest this late — sharp enough to slack off", "深夜的你最清醒——清醒地擺爛", "深夜的你最清醒——清醒地擺爛", "深夜の君が一番頭が冴えている——冴えたままサボっている"),
        L("头发在掉，作业在飘，就你在熬", "Hair falling out, homework drifting away, and you're the one still up", "頭髮在掉，作業在飄，就你在熬", "頭髮在掉，作業在飄，就你在熬", "髪は抜け、宿題は舞い、あなただけが夜更かししている"),
        L("别拿灵感当借口，你刷的是短视频不是文献", "Don't call it inspiration — you're scrolling short videos, not papers", "別拿靈感當藉口，你刷的是短影片不是文獻", "別拿靈感當藉口，你刷的是短視頻不是文獻", "ひらめきを言い訳にしないで。見ているのは短い動画で、論文じゃない"),
        L("再不睡，明天第一节课的主角就是你的呼噜", "Sleep now, or your snoring stars in tomorrow's first class", "再不睡，明天第一節課的主角就是你的呼嚕", "再不睡，明天第一節課的主角就是你的呼嚕", "寝ないと、明日の1限目の主役はあなたのいびきになりますよ"),
        L("凌晨的自我感动，白天的现实打脸，稳了", "Midnight self-flattery, daytime reality check — a solid combo", "凌晨的自我感動，白天的現實打臉，穩了", "凌晨的自我感動，白天的現實打臉，穩了", "深夜の自己感動は、昼の現実にあっさり否定される。安定のパターン"),
        L("睡吧，让明天的你去面对今天的债", "Go to sleep — let tomorrow's you deal with today's debt", "睡吧，讓明天的你去面對今天的債", "睡吧，讓明天的你去面對今天的債", "寝よう。今日のツケは明日のあなたが払う"),
        L("台灯比你努力，它至少在工作", "Even your desk lamp works harder — at least it's doing its job", "檯燈比你努力，它至少在工作", "枱燈比你努力，它至少在工作", "電気スタンドの方が頑張ってる、少なくとも仕事してる"),
        L("这个点的「再学五分钟」，一般等于再玩两小时", "Five more minutes of studying at this hour usually means two more hours of playing", "這個點的「再學五分鐘」，一般等於再玩兩小時", "這個點的「再學五分鐘」，一般等於再玩兩小時", "この時間の「あと5分だけ勉強」は、たいてい「あと2時間だけ遊ぶ」になるよ"),
        L("别数羊了，数数你今天翘过的知识点", "Stop counting sheep — count the lessons you skipped today", "別數羊了，數數你今天翹過的知識點", "別數羊了，數數你今天翹過的知識點", "羊を数えるのはやめよう。今日サボった知識ポイントを数えてみて"),
        L("月亮都下班了，你还在硬撑，图啥", "Even the moon has clocked out — what exactly are you holding on for?", "月亮都下班了，你還在硬撐，圖啥", "月亮都下班了，你還在硬撐，圖啥", "月だって退勤してる、何を我慢してるの")
    )

    // ── 格言 · 底池：今天没课 ──
    val quotesNoClass: List<L10n> = listOf(
        L("今天没课，你的生产力大概率也没上班", "No classes today — and your productivity is probably off duty too", "今天沒課，你的生產力大機率也沒上班", "今天沒課，你的生產力大概率也沒上班", "今日は授業なし、生産性もたぶん出勤していない"),
        L("自由日？通常是废掉日的委婉说法", "A free day? Usually a polite word for a wasted one", "自由日？通常是廢掉日的委婉說法", "自由日？通常是廢掉日的委婉説法", "自由な日？たいていは無駄にした日の言い換えです"),
        L("别躺出褥子，明天课表会找你算账", "Don't sink too deep into the mattress — tomorrow's schedule will come collect", "別躺出褥子，明天課表會找你算賬", "別躺出褥子，明天課表會找你算賬", "布団に埋もれないで。明日の時間割がツケを取りに来ます"),
        L("没课的你：计划满满，进度零零", "Class-free you: big plans, zero progress", "沒課的你：計劃滿滿，進度零零", "沒課的你：計劃滿滿，進度零零", "授業のないあなた：予定は満杯、進捗はゼロ"),
        L("今天没有老师催你，你也别把自己催崩了", "No teachers pushing you today — don't push yourself to the breaking point either", "今天沒有老師催你，你也別把自己催崩了", "今天沒有老師催你，你也別把自己催崩了", "今日は担当教員に急かされない。自分自身も追い詰めないで"),
        L("空出来的时间，最后都会变成刷手机的时长", "All that freed-up time will end up as screen time", "空出來的時間，最後都會變成刷手機的時長", "空出來的時間，最後都會變成刷手機的時長", "空いた時間は、結局みんなスマホをいじる時間になっちゃう"),
        L("难得没课，做点人事——比如真的睡一觉", "A rare day off — do something human, like actually sleeping", "難得沒課，做點人事——比如真的睡一覺", "難得沒課，做點人事——比如真的睡一覺", "めずらしく授業がない日だ。人間らしいことをしよう——例えば本当に寝る、とか"),
        L("别羡慕别人有课充实，你空虚得很彻底", "Don't envy anyone's packed schedule — your emptiness is nothing if not thorough", "別羨慕別人有課充實，你空虛得很徹底", "別羨慕別人有課充實，你空虛得很徹底", "他人の授業で充実した生活を羨まないで。あなたの虚無は完璧"),
        L("没课不是奖励，是你自己把今天过成了过场", "No class isn't a reward — you're the one turning today into a blur", "沒課不是獎勵，是你自己把今天過成了過場", "沒課不是獎勵，是你自己把今天過成了過場", "授業がないのはご褒美じゃない。今日を流し見にしたのは自分だよ"),
        L("图书馆开门了，你大概率在门外路过", "The library is open, and you're most likely walking right past it", "圖書館開門了，你大機率在門外路過", "圖書館開門了，你大概率在門外路過", "図書館は開いています。あなたはたぶんドアの前を通り過ぎています"),
        L("闹钟不用响，你也照样起不来，很稳定", "The alarm needn't even ring — you won't get up either way. Very consistent", "鬧鐘不用響，你也照樣起不來，很穩定", "鬧鐘不用響，你也照樣起不來，很穩定", "アラームが鳴らなくても、あなたは起きられない。実に安定している"),
        L("别人满课像渡劫，你没课像断线", "Their packed schedule is a trial by thunder; your free day is a dropped connection", "別人滿課像渡劫，你沒課像斷線", "別人滿課像渡劫，你沒課像斷線", "ほかの人の満員の時間割は試練のよう、あなたの空き時間は回線が切れたよう"),
        L("自由是有了，自律呢？哦，没装这个模块", "Freedom: installed. Self-discipline? Oh — that module was never installed", "自由是有了，自律呢？哦，沒裝這個模組", "自由是有了，自律呢？哦，沒裝這個模塊", "自由は手に入れた、自制心は？あ、そのモジュールは入れてなかった"),
        L("今天省下的通勤，会在晚上变成刷夜", "The commute you saved today will turn into a night of scrolling", "今天省下的通勤，會在晚上變成刷夜", "今天省下的通勤，會在晚上變成刷夜", "今日浮かせた通勤時間は、夜の徹夜に変わる")
    )

    // ── 格言 · 底池：翻到往后的日子（未来） ──
    // 未来向：别提前焦虑、计划可以做、慌没必要。
    val quotesFutureDay: List<L10n> = listOf(
        L("这天还没到，你提前慌什么", "That day isn't here yet — what exactly are you panicking about?", "這天還沒到，你提前慌什麼", "這天還沒到，你提前慌什麼", "その日はまだ来ていない、何を先に焦っているの"),
        L("提前预习焦虑，是你唯一的超前学习", "Pre-studying anxiety is the only advanced learning you do", "提前預習焦慮，是你唯一的超前學習", "提前預習焦慮，是你唯一的超前學習", "先回りして不安を予習するのが、あなた唯一の先取り学習"),
        L("未来的苦，现在的你替它尝了一口", "You just took a sip of future-you's suffering", "未來的苦，現在的你替它嚐了一口", "未來的苦，現在的你替它嚐了一口", "未来の苦しみを、今のあなたが先に一口味わいました"),
        L("计划现在做可以，慌没必要现在慌", "Plan now if you like. No need to panic now", "計劃現在做可以，慌沒必要現在慌", "計劃現在做可以，慌沒必要現在慌", "計画を立てるのは今でもいい。でも焦るのは今じゃなくていいよ"),
        L("那天起不起得来，是那天的事", "Whether you get up that day is that day's problem", "那天起不起得來，是那天的事", "那天起不起得來，是那天的事", "その日に起きられるかどうかは、その日のことだ"),
        L("现在研究教室位置，那天你照样迷路", "Map out the classroom all you want — you'll still get lost", "現在研究教室位置，那天你照樣迷路", "現在研究教室位置，那天你照樣迷路", "今から教室の場所を調べまくっても、その日はやっぱり迷うよ"),
        L("多看两眼，课也不会少一节", "Stare all you want — the class count won't drop by one", "多看兩眼，課也不會少一節", "多看兩眼，課也不會少一節", "何度見ても、授業が1時限減るわけではない"),
        L("先把今天过完，比研究那天有用", "Finishing today beats studying that day", "先把今天過完，比研究那天有用", "先把今天過完，比研究那天有用", "まず今日を終わらせるほうが、あの日を研究するより役に立つ"),
        L("课表翻得越勤，心里越慌，很科学", "The more you flip ahead, the more you panic. Very scientific", "課表翻得越勤，心裡越慌，很科學", "課表翻得越勤，心裏越慌，很科學", "時間割を何度もめくるほど心配が増す。これは科学的だよ")
    )

    // ── 格言 · 底池：翻到从前的日子（过去） ──
    // 过去向：改不了、别沉浸、复盘≠内耗。
    val quotesPastDay: List<L10n> = listOf(
        L("这天已经过去了，改不了，也补不了", "That day is gone. Can't edit it, can't redo it", "這天已經過去了，改不了，也補不了", "這天已經過去了，改不了，也補不了", "その日はもう過ぎた。直せないし、やり直せない"),
        L("回头看可以，别站那儿不走", "Looking back is fine. Standing there isn't", "回頭看可以，別站那兒不走", "回頭看可以，別站那兒不走", "振り返るのはいいけど、その場で立ち止まらないで"),
        L("旧课表改不了，你的遗憾也一样", "The old schedule won't change — neither will your regret", "舊課表改不了，你的遺憾也一樣", "舊課表改不了，你的遺憾也一樣", "古い時間割は変えられない、君の後悔も同じだ"),
        L("翻旧账翻不出新东西", "Digging up old days won't turn up anything new", "翻舊賬翻不出新東西", "翻舊賬翻不出新東西", "昔の話を掘り返しても新しいものは出てこない"),
        L("那节课没听懂，现在补也不晚，别装忘", "So you didn't get it. Not too late to learn it — just don't play dumb", "那節課沒聽懂，現在補也不晚，別裝忘", "那節課沒聽懂，現在補也不晚，別裝忘", "あの授業が分からなかったなら、今からでも遅くない。忘れたフリしないで"),
        L("回忆是用来参考的，不是用来住的", "The past is a reference, not an address", "回憶是用來參考的，不是用來住的", "回憶是用來參考的，不是用來住的", "思い出は参考のためのもの、住むためのものじゃない"),
        L("昨天不会因为你看得久就变好一点", "Yesterday won't improve from being stared at", "昨天不會因為你看得久就變好一點", "昨天不會因為你看得久就變好一點", "昨日は、いくら眺めても良くなるわけではない"),
        L("复盘叫经验，反复看叫内耗", "Reviewing is learning. Replaying is just wear", "復盤叫經驗，反覆看叫內耗", "復盤叫經驗，反覆看叫內耗", "振り返りは経験、何度も見直すのは消耗"),
        L("前面还有课，别在这儿停太久", "There are classes ahead. Don't linger here too long", "前面還有課，別在這兒停太久", "前面還有課，別在這兒停太久", "この先まだ授業があるよ。ここで長く足を止めないで")
    )

    // ── 格言 · 底池：课表残缺 ──
    val quotesScheduleBroken: List<L10n> = listOf(
        L("课有，时间没有——你这是薛定谔的课表", "Classes exist, times don't — a Schrödinger schedule", "課有，時間沒有——你這是薛定諤的課表", "課有，時間沒有——你這是薛定諤的課表", "授業はある、時刻はない——まさにシュレディンガーの時間割"),
        L("节次或时间没填全，格言都不知道怎么嘲你", "Periods or times are missing — even this quote doesn't know how to roast you", "節次或時間沒填全，格言都不知道怎麼嘲你", "節次或時間沒填全，格言都不知道怎麼嘲你", "時限や時刻が未入力だと、ことわざもどう嘲ればいいか分からない"),
        L("去课表补一下，不然倒计时和笑话都对不上", "Fill in the schedule, or neither the countdown nor the jokes will line up", "去課表補一下，不然倒計時和笑話都對不上", "去課表補一下，不然倒計時和笑話都對不上", "時間割を埋めておいて。じゃないとカウントダウンも冗談も噛み合わないよ"),
        L("时间残缺得跟期末范围似的，先补数据", "Your times are as incomplete as a final-exam scope — fix the data first", "時間殘缺得跟期末範圍似的，先補資料", "時間殘缺得跟期末範圍似的，先補數據", "時刻データが期末試験の範囲みたいに欠けてます。まず補って"),
        L("课表在，起点终点不在，当代悬疑片", "The schedule is there, start and end times aren't — a modern mystery", "課表在，起點終點不在，當代懸疑片", "課表在，起點終點不在，當代懸疑片", "時間割はある、開始と終了の時刻はない。現代のミステリー映画だ"),
        L("别指望我编故事，先把上课时间写上", "Don't expect me to improvise — enter the class times first", "別指望我編故事，先把上課時間寫上", "別指望我編故事，先把上課時間寫上", "適当な話を期待しないで、まず授業時間を入力して")
    )

    // ── 格言 · 底池：第一节课前 ──
    val quotesBeforeFirst: List<L10n> = listOf(
        L("离上课还有点时间，够你再赖一次", "Still some time before class — enough for one more snooze", "離上課還有點時間，夠你再賴一次", "離上課還有點時間，夠你再賴一次", "授業までまだ少し時間がある、あと一度スヌーズできる"),
        L("别吃了，再吃就得用跑的了", "Stop eating, or the only way you'll make it is running", "別吃了，再吃就得用跑的了", "別吃了，再吃就得用跑的了", "もう食べるな、これ以上食べたら走るしかなくなる"),
        L("今天的第一节课，是你和被窝的告别演出", "Today's first class is the farewell show between you and your blanket", "今天的第一節課，是你和被窩的告別演出", "今天的第一節課，是你和被窩的告別演出", "今日の1限目は、あなたと布団の別れのステージ"),
        L("出门前再看一眼床，它舍不得你，但课表舍得", "Take one last look at the bed — it can't let you go, but the schedule can", "出門前再看一眼床，它捨不得你，但課表捨得", "出門前再看一眼牀，它捨不得你，但課表捨得", "出かける前にベッドをもう一度見て。ベッドは名残惜しいけど、時間割は平気"),
        L("还有时间？不，是还有借口", "Time left? No — excuses left", "還有時間？不，是還有藉口", "還有時間？不，是還有藉口", "まだ時間がある？違う、言い訳が残ってるだけだ"),
        L("你的早晨流程：醒→赖→慌→跑，稳定发挥", "Your morning routine: wake → snooze → panic → sprint — consistently delivered", "你的早晨流程：醒→賴→慌→跑，穩定發揮", "你的早晨流程：醒→賴→慌→跑，穩定發揮", "朝のルーチン：起きる→二度寝→焦る→ダッシュ、毎回安定してます"),
        L("别收拾了，教室的灯不会给你打光", "Stop tidying yourself up — classroom lighting flatters no one", "別收拾了，教室的燈不會給你打光", "別收拾了，教室的燈不會給你打光", "身支度はやめて。教室のライトは誰もきれいに見せてくれないよ"),
        L("早饭随便塞两口，你的胃会记住这笔账", "Shovel down a quick breakfast — your stomach will remember this debt", "早飯隨便塞兩口，你的胃會記住這筆賬", "早飯隨便塞兩口，你的胃會記住這筆賬", "朝食を適当に流し込むと、胃がそのツケを覚えています"),
        L("这个点还从容的，等会儿会在走廊飙车", "Anyone this calm right now will be flying down the hallway soon", "這個點還從容的，等會兒會在走廊飆車", "這個點還從容的，等會兒會在走廊飆車", "この時間に余裕がある人も、このあと廊下で暴走する"),
        L("闹钟响了三遍，你赢了两次，课赢了最后一次", "The alarm rang three times; you won twice, and the class won the last round", "鬧鐘響了三遍，你贏了兩次，課贏了最後一次", "鬧鐘響了三遍，你贏了兩次，課贏了最後一次", "アラームが3回鳴って、君が2回勝ち、授業が最後の1回を勝った"),
        L("现在有多悠闲，待会儿就有多冲刺", "The more relaxed you are now, the harder you'll sprint later", "現在有多悠閒，待會兒就有多衝刺", "現在有多悠閒，待會兒就有多衝刺", "今どれだけのんびりしているか、後でどれだけ猛ダッシュするか"),
        L("第一节还没开始，迟到的剧本已经写好了", "First period hasn't started, and the late-to-class script is already written", "第一節還沒開始，遲到的劇本已經寫好了", "第一節還沒開始，遲到的劇本已經寫好了", "1時限目はまだ始まっていないのに、遅刻のシナリオはもう出来上がっている"),
        L("外套记得带，教室空调不跟你讲武德", "Bring a jacket — the classroom AC shows no mercy", "外套記得帶，教室空調不跟你講武德", "外套記得帶，教室空調不跟你講武德", "上着を持ってけ、教室のエアコンは容赦しない"),
        L("水杯记得带，忘带的上午你会懂", "Take your water bottle — you'll understand on the morning you forget it", "水杯記得帶，忘帶的上午你會懂", "水杯記得帶，忘帶的上午你會懂", "水筒を持ってけ、忘れた朝に後悔する")
    )

    // ── 格言 · 底池：刚上课 ──
    val quotesInClassJust: List<L10n> = listOf(
        L("刚点完名，你的魂就开始请假了", "Roll call just ended and your mind is already calling in sick", "剛點完名，你的魂就開始請假了", "剛點完名，你的魂就開始請假了", "点呼が終わった瞬間、あなたの魂は早退届を出しました"),
        L("这节课才开始，你已经在心里下课三次了", "Class just started and you've mentally dismissed it three times", "這節課才開始，你已經在心裡下課三次了", "這節課才開始，你已經在心裏下課三次了", "授業が始まったばかりなのに、心の中ではもう3回終わってるよ"),
        L("别急着关书，还有很久够你表演专注", "No rush to close the book — there's plenty of time left to perform focus", "別急著關書，還有很久夠你表演專注", "別急着關書，還有很久夠你表演專注", "本を閉じるのは急がなくていい、集中してるフリをする時間はまだたっぷりある"),
        L("老师还没讲到重点，你已经演完走神全套了", "The teacher hasn't reached the key point and you've already performed the full spacing-out routine", "老師還沒講到重點，你已經演完走神全套了", "老師還沒講到重點，你已經演完走神全套了", "先生はまだ核心に触れていないのに、あなたはもうぼーっと一通り演じきったよ"),
        L("坐姿挺标准，就是眼神在窗外办签证", "Posture is perfect — your eyes are just applying for a visa out the window", "坐姿挺標準，就是眼神在窗外辦簽證", "坐姿挺標準，就是眼神在窗外辦簽證", "姿勢は立派。ただし目は窓の外でビザの申請中だね"),
        L("别装了，你打开书只是为了挡脸", "Drop the act — you opened the book to hide your face", "別裝了，你開啟書只是為了擋臉", "別裝了，你打開書只是為了擋臉", "芝居はやめよう。本を開いたのは顔を隠すためだけだよ"),
        L("连着上？恭喜，你可以完整睡一觉了", "Double period? Congratulations — time for one uninterrupted nap", "連著上？恭喜，你可以完整睡一覺了", "連着上？恭喜，你可以完整睡一覺了", "連続授業？おめでとう、まとめて一眠いできる"),
        L("刚上课就盼下课，你的盼头比成绩稳定", "Longing for the bell the minute class starts — your hopes are steadier than your grades", "剛上課就盼下課，你的盼頭比成績穩定", "剛上課就盼下課，你的盼頭比成績穩定", "授業が始まった瞬間にもう終了を待ち望む——その期待は成績よりよっぽど安定してるね"),
        L("这节要是选修，你连装都懒得装", "If this were an elective, you wouldn't even bother pretending", "這節要是選修，你連裝都懶得裝", "這節要是選修，你連裝都懶得裝", "この授業が選択科目だったら、あなたは履修するフリすらしないだろうね"),
        L("上课五分钟，摸鱼两小时——预算已分配好", "Five minutes of class, two hours of slacking — the budget is already allocated", "上課五分鐘，摸魚兩小時——預算已分配好", "上課五分鐘，摸魚兩小時——預算已分配好", "授業5分、サボり2時間——予算はもう配分済み"),
        L("第一节就耗尽电量，后面靠什么撑？意志力？笑死", "Battery dead in the first period — what carries the rest? Willpower? Hilarious", "第一節就耗盡電量，後面靠什麼撐？意志力？笑死", "第一節就耗盡電量，後面靠什麼撐？意志力？笑死", "1時限目で電池が尽きた、あとは何で持つの？根性？笑わせんな"),
        L("老师讲的是大纲，你听的是氛围", "The teacher is teaching the syllabus; you're absorbing the vibe", "老師講的是大綱，你聽的是氛圍", "老師講的是大綱，你聽的是氛圍", "先生はシラバスを話し、あなたは雰囲気を聞いている"),
        L("别急着拍 PPT，拍了你也不会再看", "Don't rush to photograph the slides — you're never looking at them again", "別急著拍 PPT，拍了你也不會再看", "別急着拍 PPT，拍了你也不會再看", "PPT を急いで撮影しなくていい、撮っても二度と見ない"),
        L("现在坐得多端正，中段就瘫得多彻底", "The straighter you sit now, the harder you'll melt by mid-class", "現在坐得多端正，中段就癱得多徹底", "現在坐得多端正，中段就癱得多徹底", "今どれだけ姿勢を正していても、授業の半ばでは完全に崩れる")
    )

    // ── 格言 · 底池：课上中段 ──
    val quotesInClassMid: List<L10n> = listOf(
        L("过半了，你的耐心没有", "Halfway there — your patience isn't", "過半了，你的耐心沒有", "過半了，你的耐心沒有", "もう半分過ぎたよ。あなたの我慢は過ぎてないけどね"),
        L("老师的进度条在走，你的倒计时在蹦迪", "The teacher's progress bar is crawling; your countdown is clubbing", "老師的進度條在走，你的倒計時在蹦迪", "老師的進度條在走，你的倒計時在蹦迪", "先生の進捗バーはのろのろ、あなたのカウントダウンはクラブで踊っている"),
        L("别掐大腿了，掐完还是困", "Stop pinching your leg — you'll still be sleepy after", "別掐大腿了，掐完還是困", "別掐大腿了，掐完還是困", "太ももをつねるのはやめよう、つねっても眠いまま"),
        L("中段的你：眼睛睁着，脑子已签退", "Mid-class you: eyes open, brain already clocked out", "中段的你：眼睛睜著，腦子已簽退", "中段的你：眼睛睜着，腦子已簽退", "授業中盤のあなた：目はあいてる、頭はもう退勤済み"),
        L("笔记记到一半开始画火柴人，艺术家实锤", "Halfway through your notes you started drawing stick figures — certified artist", "筆記記到一半開始畫火柴人，藝術家實錘", "筆記記到一半開始畫火柴人，藝術家實錘", "ノートの途中で棒人間を描き始めた、芸術家確定"),
        L("撑住，后面的内容你反正也听不懂（不是）", "Hang in there — you wouldn't follow the rest anyway (jk)", "撐住，後面的內容你反正也聽不懂（不是）", "撐住，後面的內容你反正也聽不懂（不是）", "頑張って。後の内容はどうせ聞き取れないけど（冗談です）"),
        L("你的专注力像流量包，早超额了", "Your focus is like a data plan — over the cap long ago", "你的專注力像流量包，早超額了", "你的專注力像流量包，早超額了", "君の集中力はデータ容量みたいに、とっくに超過してる"),
        L("别问同学借笔记，你借的是别人的努力", "Don't borrow a classmate's notes — that's their effort you're borrowing", "別問同學借筆記，你借的是別人的努力", "別問同學借筆記，你借的是別人的努力", "クラスメイトにノートを借りないで、借りてるのはその人の努力だよ"),
        L("这会儿还能听进去的，建议保送", "Anyone still following at this point deserves automatic admission", "這會兒還能聽進去的，建議保送", "這會兒還能聽進去的，建議保送", "この時間まだ聞いてる人は、推薦もの"),
        L("半节课过去，你的人设从「认真」改成「还活着」", "Half a class in, your persona has shifted from 'diligent' to 'still alive'", "半節課過去，你的人設從「認真」改成「還活著」", "半節課過去，你的人設從「認真」改成「還活着」", "授業も半分、あなたの人設は「真面目」から「まだ生きてる」に書き換わりました"),
        L("知识点从左耳进右耳出，路过都不打卡", "Knowledge goes in one ear and out the other — it doesn't even stop to check in", "知識點從左耳進右耳出，路過都不打卡", "知識點從左耳進右耳出，路過都不打卡", "知識は左耳から入って右耳へ出ていく。通りかかってもチェックインしない"),
        L("别刷学习软件了，你在教室，不是在图书馆装", "Quit opening study apps — you're in a classroom, not performing at the library", "別刷學習軟體了，你在教室，不是在圖書館裝", "別刷學習軟件了，你在教室，不是在圖書館裝", "勉強アプリを開くのをやめろ。図書館で演技してるんじゃなくて、教室にいるんだから"),
        L("现在犯的困，都是昨晚欠的债", "The sleepiness you feel now is debt from last night", "現在犯的困，都是昨晚欠的債", "現在犯的困，都是昨晚欠的債", "今の眠気は、昨夜の借金だよ"),
        L("老师提问的概率在上升，你的低头角度也是", "The odds of the teacher cold-calling are rising — so is your head-tilt angle", "老師提問的機率在上升，你的低頭角度也是", "老師提問的概率在上升，你的低頭角度也是", "先生が指名する確率が上がってる。あなたがうつむく角度もね")
    )

    // ── 格言 · 底池：临近下课 ──
    val quotesInClassEnd: List<L10n> = listOf(
        L("还有几分钟，你的脚已经完成热身", "A few minutes left and your feet have finished warming up", "還有幾分鐘，你的腳已經完成熱身", "還有幾分鐘，你的腳已經完成熱身", "あと数分なのに、あなたの足はもうウォーミングアップ済み"),
        L("别装了，书包拉链你都摸三遍了", "Drop the act — you've touched that backpack zipper three times", "別裝了，書包拉鏈你都摸三遍了", "別裝了，書包拉鏈你都摸三遍了", "演技やめろ、カバンのファスナーもう3回触ってる"),
        L("最后几分钟的演技，够评奥斯卡", "Your final-minutes acting deserves an Oscar", "最後幾分鐘的演技，夠評奧斯卡", "最後幾分鐘的演技，夠評奧斯卡", "最後の数分の演技、アカデミー賞ものです"),
        L("下课铃还没响，你的魂已经出校门打卡了", "The bell hasn't rung, but your soul already clocked out past the school gate", "下課鈴還沒響，你的魂已經出校門打卡了", "下課鈴還沒響，你的魂已經出校門打卡了", "終了のベルが鳴る前に、あなたの魂はもう校門を出て打刻しています"),
        L("老师拖堂一分钟，你少活一年", "Every minute the teacher runs over costs you a year of life", "老師拖堂一分鐘，你少活一年", "老師拖堂一分鐘，你少活一年", "先生が1分延長するたび、あなたの寿命が1年縮む"),
        L("忍住，现在冲出去会被记仇的", "Hold it — bolting out now will be remembered", "忍住，現在衝出去會被記仇的", "忍住，現在衝出去會被記仇的", "耐えて。今飛び出したら根に持たれる"),
        L("你的坐姿从听课切换成起跑预备了", "Your posture has switched from listening to sprint-start position", "你的坐姿從聽課切換成起跑預備了", "你的坐姿從聽課切換成起跑預備了", "姿勢が受講モードからスタート準備モードに切り替わっている"),
        L("最后几分钟，你听进去的只有自己的心跳", "In these last minutes, the only thing registering is your own heartbeat", "最後幾分鐘，你聽進去的只有自己的心跳", "最後幾分鐘，你聽進去的只有自己的心跳", "最後の数分、耳に入るのは自分の鼓動だけ"),
        L("别提前收东西，老师就爱抓这个", "Don't pack up early — that's exactly what teachers love to catch", "別提前收東西，老師就愛抓這個", "別提前收東西，老師就愛抓這個", "早めに片付けないで、先生はまさにそこを狙ってる"),
        L("再撑一下，食堂不会跑，但队伍会", "Hold on a little longer — the canteen isn't going anywhere, but the queue is growing", "再撐一下，食堂不會跑，但隊伍會", "再撐一下，食堂不會跑，但隊伍會", "もう少し頑張って。食堂は逃げないけど、列は伸びる"),
        L("这个点的「认真」，是装给老师看的余光", "Your 'focus' at this point is side-eye staged for the teacher", "這個點的「認真」，是裝給老師看的餘光", "這個點的「認真」，是裝給老師看的餘光", "この時間の「本気」は、先生に見せるためのチラ見だね"),
        L("手机在包里震，你的心比它还抖", "The phone is buzzing in your bag, and your heart is shaking harder", "手機在包裡震，你的心比它還抖", "手機在包裏震，你的心比它還抖", "スマホがカバンの中で震え、あなたの心はもっと震えている"),
        L("最后几分钟的知识点，往往是考点——你正好在收拾书包", "The last few minutes often hold the exam points — and you're busy packing your bag", "最後幾分鐘的知識點，往往是考點——你正好在收拾書包", "最後幾分鐘的知識點，往往是考點——你正好在收拾書包", "最後の数分のポイントはだいたい試験に出る——君はちょうど鞄を片付けている"),
        L("拖堂是老师的特权，崩溃是你的义务", "Running over is the teacher's privilege; falling apart is your duty", "拖堂是老師的特權，崩潰是你的義務", "拖堂是老師的特權，崩潰是你的義務", "授業を延長するのは先生の特権、潰れるのはあなたの義務")
    )

    // ── 格言 · 底池：短课间 ──
    val quotesShortBreak: List<L10n> = listOf(
        L("就这么几分钟，你还掏出手机？格局小了", "A few short minutes and you're reaching for your phone? Think bigger", "就這麼幾分鐘，你還掏出手機？格局小了", "就這麼幾分鐘，你還掏出手機？格局小了", "たった数分でスマホを取り出す？視点が小さいよ"),
        L("接水排队都比你准备下节课久", "The queue at the water dispenser outlasts your prep for next class", "接水排隊都比你準備下節課久", "接水排隊都比你準備下節課久", "給湯器の列の方が、次の授業の準備より長く続くね"),
        L("别去走廊演风云人物了，下节课更困", "Skip the hallway fame tour — next class will be even sleepier", "別去走廊演風雲人物了，下節課更困", "別去走廊演風雲人物了，下節課更困", "廊下で活躍するのはやめよう。次の授業はもっと眠い"),
        L("课间是用来补觉的，不是用来假装社交的", "Breaks are for napping, not performative socializing", "課間是用來補覺的，不是用來假裝社交的", "課間是用來補覺的，不是用來假裝社交的", "休憩は仮眠のためのもの、社交ごっこのためじゃない"),
        L("上厕所+接水+刷手机：完美卡点迟到套餐", "Bathroom + water + scrolling: the perfect cut-it-close lateness combo", "上廁所+接水+刷手機：完美卡點遲到套餐", "上廁所+接水+刷手機：完美卡點遲到套餐", "トイレ＋給水＋スマホ：ぎりぎり遅刻の完璧セット"),
        L("这几分钟够你想清楚要不要翘下一节（别）", "These minutes are enough to decide whether to skip next class (don't)", "這幾分鐘夠你想清楚要不要翹下一節（別）", "這幾分鐘夠你想清楚要不要翹下一節（別）", "この数分で次の授業をサボるかどうかじっくり考えられるよ（やめとけ）"),
        L("歇够没？没歇够也得滚回去了", "Rested enough? Doesn't matter — time to drag yourself back anyway", "歇夠沒？沒歇夠也得滾回去了", "歇夠沒？沒歇夠也得滾回去了", "十分休めた？休めてなくても、そろそろ戻らないと"),
        L("课间刷到的瓜，下节课讲不完更难受", "The gossip you scrolled during break will be torture not to finish next class", "課間刷到的瓜，下節課講不完更難受", "課間刷到的瓜，下節課講不完更難受", "休み時間に見つけたゴシップ、次の授業で話し切れないと余計に辛いよね"),
        L("别瘫了，下节课的老师已经在门口蹲你了", "Get up — next period's teacher is already camping outside the door", "別癱了，下節課的老師已經在門口蹲你了", "別癱了，下節課的老師已經在門口蹲你了", "だらだらするな、次の授業の先生はもうドアの前であなたを待ってる"),
        L("三分钟热度都不够你热完这个课间", "Your three-minute enthusiasm can't even last this short break", "三分鐘熱度都不夠你熱完這個課間", "三分鐘熱度都不夠你熱完這個課間", "三分間のやる気では、この休み時間さえ持ちきれないよ"),
        L("同桌都睡着了，就你还清醒地浪费课间", "Even your deskmate is asleep — only you are lucidly wasting the break", "同桌都睡著了，就你還清醒地浪費課間", "同桌都睡着了，就你還清醒地浪費課間", "隣の席の人はもう寝ている。あなただけが起きて休み時間を無駄にしている"),
        L("打水的队伍，是你今天见过最长的卷", "The water-refill queue is the most competitive line you'll join today", "打水的隊伍，是你今天見過最長的卷", "打水的隊伍，是你今天見過最長的卷", "給水の列は、今日見た中で一番長い「競争」だ"),
        L("走廊逛一圈，风没醒，瓜吃了一堆", "One lap of the hallway: no fresh air gained, plenty of gossip collected", "走廊逛一圈，風沒醒，瓜吃了一堆", "走廊逛一圈，風沒醒，瓜吃了一堆", "廊下を一周。風は起きず、噂だけたくさん仕入れた"),
        L("现在多玩一分钟，下节课多困十分钟，汇率很差", "One extra minute of play now costs ten minutes of drowsiness next class — a terrible exchange rate", "現在多玩一分鐘，下節課多困十分鐘，匯率很差", "現在多玩一分鐘，下節課多困十分鐘，匯率很差", "今1分多く遊ぶと、次の授業で10分多く眠くなる。為替レートが悪すぎる")
    )

    // ── 格言 · 底池：长课间 ──
    val quotesLongBreak: List<L10n> = listOf(
        L("这么久的空档，你大概率会用来后悔", "A gap this long will most likely be spent on regret", "這麼久的空檔，你大機率會用來後悔", "這麼久的空檔，你大概率會用來後悔", "これだけ長い空き時間、たいてい後悔に使う"),
        L("计划：预习。实际：刷到手机发烫", "Plan: preview the material. Reality: scroll until the phone overheats", "計劃：預習。實際：刷到手機發燙", "計劃：預習。實際：刷到手機發燙", "予定：予習。実際：スマホが熱くなるまでスクロール"),
        L("别瘫了，待会还要演一小时清醒", "Get up — you still have an hour of acting awake ahead", "別癱了，待會還要演一小時清醒", "別癱了，待會還要演一小時清醒", "だらけないで。このあと1時間、起きてるフリをしなきゃいけないよ"),
        L("午休充电五分钟，续命一下午——并没充上", "Five-minute noon charge to power the afternoon — spoiler: it never charged", "午休充電五分鐘，續命一下午——並沒充上", "午休充電五分鐘，續命一下午——並沒充上", "昼休みに5分だけ充電して午後をがんばる——実際は全然充電できてない"),
        L("这段时间够你写作业，也够你把作业忘光", "This stretch is enough for homework — and enough to forget all of it", "這段時間夠你寫作業，也夠你把作業忘光", "這段時間夠你寫作業，也夠你把作業忘光", "この時間は宿題をするのに十分、宿題をすっかり忘れるのにも十分"),
        L("饭可以吃，觉可以睡，就是别打开那局游戏", "Eat, sleep, fine — just don't open that game", "飯可以吃，覺可以睡，就是別開啟那局遊戲", "飯可以吃，覺可以睡，就是別打開那局遊戲", "ご飯は食べても、寝てもいい。ただしあのゲームは開かないで"),
        L("你管这叫休息？手机电量都不信", "You call this resting? Even your battery percentage doubts it", "你管這叫休息？手機電量都不信", "你管這叫休息？手機電量都不信", "これを休憩って呼ぶの？スマホの電池残量だって信じてないよ"),
        L("长课间的尽头，是你踩点冲进教室的背影", "At the end of a long break: you, charging into the classroom right at the bell", "長課間的盡頭，是你踩點衝進教室的背影", "長課間的盡頭，是你踩點衝進教室的背影", "長い休憩の終わりには、ぎりぎりで教室に駆け込む君の背中がある"),
        L("别把空档过成加班，最后累的还是自己", "Don't turn a gap into overtime — you're the one who ends up exhausted", "別把空檔過成加班，最後累的還是自己", "別把空檔過成加班，最後累的還是自己", "空き時間を残業にしないで、最後に疲れるのは自分"),
        L("现在有多闲，下节课开场就有多狼狈", "The lazier you are now, the rougher next class will start", "現在有多閒，下節課開場就有多狼狽", "現在有多閒，下節課開場就有多狼狽", "今だらけた分、次の授業の開始がみっともなくなる"),
        L("睡有睡的代价，玩有玩的报应，你自己选", "Naps have a price, games have consequences — your pick", "睡有睡的代價，玩有玩的報應，你自己選", "睡有睡的代價，玩有玩的報應，你自己選", "寝るには代償があり、遊ぶには報いがある。選ぶのはあなた"),
        L("空档是用来回血的，不是用来掉段的", "Gaps are for recovering HP, not for losing rank", "空檔是用來回血的，不是用來掉段的", "空檔是用來回血的，不是用來掉段的", "空き時間は HP を回復するためもの。ランクを落とすためじゃない"),
        L("说好只躺十分钟，醒来天都变了", "You said just ten minutes of lying down — you woke up to different skies", "說好只躺十分鐘，醒來天都變了", "説好只躺十分鐘，醒來天都變了", "10分だけ横になるって言ったのに、起きたら空が変わってた"),
        L("别开新剧了，开了一集就是一下午", "Don't start a new show — one episode becomes a whole afternoon", "別開新劇了，開了一集就是一下午", "別開新劇了，開了一集就是一下午", "新しいドラマを始めないで。1話見たら午後が丸ごと消えるよ")
    )

    // ── 格言 · 底池：今日课上完 ──
    val quotesAfterAll: List<L10n> = listOf(
        L("课是上完了，作业才刚刚开始看你笑话", "Classes are over, but the homework is just starting to laugh at you", "課是上完了，作業才剛剛開始看你笑話", "課是上完了，作業才剛剛開始看你笑話", "授業は終わったが、宿題がやっと君を笑い始める"),
        L("别急着躺，明天的早八已经在门口蹲着了", "Don't collapse yet — tomorrow's 8 a.m. is already lurking at the door", "別急著躺，明天的早八已經在門口蹲著了", "別急着躺，明天的早八已經在門口蹲着了", "まだ寝転がるな、明日の朝8時はもうドアの前で待ってる"),
        L("今天的你：完整出席，完整走神", "Today's you: fully present, fully zoned out", "今天的你：完整出席，完整走神", "今天的你：完整出席，完整走神", "今日のあなた：完全出席、完全ぼーっと"),
        L("恭喜通关今日副本，奖励是——明天还有", "Congrats on clearing today's dungeon — the reward is another one tomorrow", "恭喜通關今日副本，獎勵是——明天還有", "恭喜通關今日副本，獎勵是——明天還有", "今日のダンジョン攻略おめでとう。報酬は——明日もある"),
        L("书包可以放下了，良心放不下", "The backpack can go down; your conscience can't", "書包可以放下了，良心放不下", "書包可以放下了，良心放不下", "カバンは下ろせても、良心は下ろせない"),
        L("放学不是自由，是换个地方继续焦虑", "Dismissal isn't freedom — it's anxiety with a change of venue", "放學不是自由，是換個地方繼續焦慮", "放學不是自由，是換個地方繼續焦慮", "下校は自由じゃない。場所を変えて不安を続けるだけ"),
        L("今天的知识点，一个都没办理入住", "Not a single knowledge point from today checked in", "今天的知識點，一個都沒辦理入住", "今天的知識點，一個都沒辦理入住", "今日の知識ポイントは、ひとつもチェックインしていません"),
        L("别装充实了，你今天干了啥自己清楚", "Drop the productive act — you know exactly what you did today", "別裝充實了，你今天干了啥自己清楚", "別裝充實了，你今天干了啥自己清楚", "充実してるフリはやめて。今日何したか自分でわかってるでしょ"),
        L("老师下班了，你的愧疚开始上班", "The teacher clocked out; your guilt just clocked in", "老師下班了，你的愧疚開始上班", "老師下班了，你的愧疚開始上班", "先生は退勤し、君の罪悪感が出勤した"),
        L("自由了？作业群消息响了没", "Free at last? Has the homework group chat pinged yet?", "自由了？作業群訊息響了沒", "自由了？作業羣消息響了沒", "自由になった？宿題グループの通知はもう鳴った？"),
        L("走出校门的风，都比教室里的清醒", "Even the breeze outside the gate is sharper than you were in class", "走出校門的風，都比教室裡的清醒", "走出校門的風，都比教室裏的清醒", "校門の外の風の方が、教室にいたときのあなたよりずっとシャキッとしてる"),
        L("今天的重点：你一个都没抓到", "Today's key points: you caught none of them", "今天的重點：你一個都沒抓到", "今天的重點：你一個都沒抓到", "今日のポイント：ひとつも掴めてない"),
        L("人是放了，魂还在最后一排没领走", "You've been released, but your soul is still unclaimed in the back row", "人是放了，魂還在最後一排沒領走", "人是放了，魂還在最後一排沒領走", "体は解放されたのに、魂は最後列に置き去りのまま"),
        L("复盘一下今天：出席率 100%，吸收率未知", "Today in review: 100% attendance, absorption rate unknown", "復盤一下今天：出席率 100%，吸收率未知", "復盤一下今天：出席率 100%，吸收率未知", "今日を振り返る：出席率100%、吸収率は不明")
    )

    // ── 格言 · 加菜：上课中 × 时段 ──
    val extrasClassDawn: List<L10n> = listOf(
        L("早八的教室，灵魂还在宿舍办入住", "In the 8 a.m. classroom, your soul is still checking in at the dorm", "早八的教室，靈魂還在宿舍辦入住", "早八的教室，靈魂還在宿舍辦入住", "朝8時の教室で、魂はまだ寮のチェックイン手続き中"),
        L("这个点的笔记，写的是睡姿速写", "The notes at this hour are quick sketches of your sleeping posture", "這個點的筆記，寫的是睡姿速寫", "這個點的筆記，寫的是睡姿速寫", "この時間のメモには、寝姿のスケッチが書いてある"),
        L("别问老师为什么看你，你的眼睛还没开机", "Don't ask why the teacher looked at you — your eyes haven't booted up", "別問老師為什麼看你，你的眼睛還沒開機", "別問老師為什麼看你，你的眼睛還沒開機", "先生がなぜ見ているか聞かないで。あなたの目はまだ起動していない"),
        L("天刚亮就上课，你的床想报警", "Class at first light — your bed wants to report a crime", "天剛亮就上課，你的床想報警", "天剛亮就上課，你的牀想報警", "夜明けに授業とは、ベッドが通報したくなる"),
        L("第一排都坐不醒的早八，建议改叫「晨间刑」", "An 8 a.m. that not even the front row wakes up for — rename it 'morning detention'", "第一排都坐不醒的早八，建議改叫「晨間刑」", "第一排都坐不醒的早八，建議改叫「晨間刑」", "朝 8 時の授業は最前列に座っても起きない。「朝の刑」と呼ぶべきだ"),
        L("你人到了，生物钟还在昨天", "You arrived, but your body clock is still on yesterday", "你人到了，生物鐘還在昨天", "你人到了，生物鐘還在昨天", "体は着いてるけど、体内時計はまだ昨日のままだよ"),
        L("老师声音越稳，你眼皮越重", "The steadier the teacher's voice, the heavier your eyelids", "老師聲音越穩，你眼皮越重", "老師聲音越穩，你眼皮越重", "先生の声が落ち着いているほど、あなたのまぶたは重くなる"),
        L("早八的正确打开方式：睁一只眼闭一只眼", "The correct way to do an 8 a.m.: one eye open, one eye shut", "早八的正確開啟方式：睜一隻眼閉一隻眼", "早八的正確打開方式：睜一隻眼閉一隻眼", "朝8時の正しい過ごし方：片目を開けて片目を閉じる")
    )
    val extrasClassMorning: List<L10n> = listOf(
        L("上午的清醒是限量款，你已经用完了", "Morning alertness is a limited edition — you've used yours up", "上午的清醒是限量款，你已經用完了", "上午的清醒是限量款，你已經用完了", "午前の爽やかさは数量限定、あなたはもう使い切ったようです"),
        L("阳光正好，适合发呆，不适合听课", "The sunlight is perfect for daydreaming, terrible for lectures", "陽光正好，適合發呆，不適合聽課", "陽光正好，適合發呆，不適合聽課", "日差しがちょうどいい、ぼんやりするには最適、授業を聞くには不向き"),
        L("别看窗外了，窗外没有绩点", "Stop looking out the window — there's no GPA out there", "別看窗外了，窗外沒有績點", "別看窗外了，窗外沒有績點", "窓の外を見るのはやめよう。外には単位も GPA もない"),
        L("上午的效率曲线：开局即巅峰，然后跳水", "Your morning productivity curve: peak right at the start, then a cliff dive", "上午的效率曲線：開局即巔峰，然後跳水", "上午的效率曲線：開局即巔峯，然後跳水", "午前の効率曲線：スタート直後がピーク、あとは急降下"),
        L("别人在记重点，你在记「老师今天穿什么」", "They're noting key points; you're noting what the teacher is wearing", "別人在記重點，你在記「老師今天穿什麼」", "別人在記重點，你在記「老師今天穿什麼」", "ほかの人は重要ポイントをメモし、あなたは「今日の先生の服装」をメモしている"),
        L("连堂的上午，是意志力的连续剧", "A morning of back-to-back classes is a willpower soap opera", "連堂的上午，是意志力的連續劇", "連堂的上午，是意志力的連續劇", "連続授業の午前は、根性の連続ドラマだね"),
        L("别点头了，老师以为你听懂了会更来劲", "Stop nodding — the teacher gets more energetic thinking you understand", "別點頭了，老師以為你聽懂了會更來勁", "別點頭了，老師以為你聽懂了會更來勁", "うなずくのはやめよう、先生が理解したと思うとさらに乗り気になる"),
        L("上午的咖啡，撑的是仪式感，不是脑子", "Morning coffee fuels the ritual, not the brain", "上午的咖啡，撐的是儀式感，不是腦子", "上午的咖啡，撐的是儀式感，不是腦子", "午前のコーヒーは脳ではなく、儀式感を支えている")
    )
    val extrasClassNoon: List<L10n> = listOf(
        L("中午的课，是胃在讲课", "A noon class is really your stomach lecturing", "中午的課，是胃在講課", "中午的課，是胃在講課", "昼の授業は、胃が講義しているようなもの"),
        L("别想食堂了，想了也得坐着", "Stop thinking about the canteen — you're seated either way", "別想食堂了，想了也得坐著", "別想食堂了，想了也得坐着", "食堂のことを考えるのはやめよう。考えても座ったままだ"),
        L("这节上完就是饭点，你的魂已经去排队了", "This class ends right at mealtime — your soul is already in the queue", "這節上完就是飯點，你的魂已經去排隊了", "這節上完就是飯點，你的魂已經去排隊了", "この授業が終われば昼食時間、あなたの魂はもう列に並んでいる"),
        L("饭点上课，是对干饭魂的公开处刑", "Class at mealtime is public execution for a hungry soul", "飯點上課，是對乾飯魂的公開處刑", "飯點上課，是對乾飯魂的公開處刑", "食事の時間に授業があるのは、腹の減った魂への公開処刑だ"),
        L("老师讲公式，你脑子里全是菜名", "The teacher is explaining formulas; your head is full of menu items", "老師講公式，你腦子裡全是菜名", "老師講公式，你腦子裏全是菜名", "先生は公式を説明している、君の頭の中は料理名だらけ"),
        L("中午的知识进不去，下午的困拦不住", "At noon knowledge can't get in, and afternoon sleepiness can't be stopped", "中午的知識進不去，下午的困攔不住", "中午的知識進不去，下午的困攔不住", "昼は知識が入らず、午後の眠気は止められない"),
        L("别人等下课铃，你等开饭铃", "They're waiting for the class bell; you're waiting for the dinner bell", "別人等下課鈴，你等開飯鈴", "別人等下課鈴，你等開飯鈴", "みんなは終業のベルを待ち、君は食事のベルを待っている"),
        L("这个点还能听进去的，建议直接保送食堂", "Anyone still following at this point deserves a fast track straight to the canteen", "這個點還能聽進去的，建議直接保送食堂", "這個點還能聽進去的，建議直接保送食堂", "この時間まだ聞いてる人は、食堂に直行推薦したい")
    )
    val extrasClassAfternoon: List<L10n> = listOf(
        L("下午的困，是生理规律，不是态度问题", "Afternoon drowsiness is biology, not attitude", "下午的困，是生理規律，不是態度問題", "下午的困，是生理規律，不是態度問題", "午後の眠気は生理現象、態度の問題じゃない"),
        L("太阳晒着，老师讲着，你飘着", "The sun is shining, the teacher is talking, and you're floating", "太陽曬著，老師講著，你飄著", "太陽曬着，老師講着，你飄着", "太陽は照り、先生は話し、あなたは上の空"),
        L("别硬撑了，你的点头频率已经暴露了", "Stop forcing it — your nodding frequency has given you away", "別硬撐了，你的點頭頻率已經暴露了", "別硬撐了，你的點頭頻率已經暴露了", "無理して頑張らないで。うなずき頻度でもうバレてるよ"),
        L("空调在吹，你在睡，分工明确", "The AC blows, you doze — a clean division of labor", "空調在吹，你在睡，分工明確", "空調在吹，你在睡，分工明確", "エアコンが吹いて、あなたは寝てる。役割分担は明確"),
        L("下午第一节课，全班集体进入省电模式", "First period of the afternoon: the whole class switches to power-saving mode", "下午第一節課，全班集體進入省電模式", "下午第一節課，全班集體進入省電模式", "午後の最初の授業で、クラス全員まとめて省電力モードに突入"),
        L("眼皮在跳科目一，你在跳下课", "Your eyelids are drilling test questions while your mind is already at the bell", "眼皮在跳科目一，你在跳下課", "眼皮在跳科目一，你在跳下課", "まぶたは学科試験の問題を解いている、君の心はもう終業のベルへ飛んでいる"),
        L("别怪自己，是午饭在体内开了慢充", "Don't blame yourself — lunch has switched your body to slow charging", "別怪自己，是午飯在體內開了慢充", "別怪自己，是午飯在體內開了慢充", "自分を責めないで。昼ごはんが体をゆっくり充電モードにしただけ"),
        L("老师擦黑板的声音，是你的白噪音", "The sound of the teacher wiping the board is your white noise", "老師擦黑板的聲音，是你的白噪音", "老師擦黑板的聲音，是你的白噪音", "先生が黒板を拭く音が、あなたのホワイトノイズ")
    )
    val extrasClassEvening: List<L10n> = listOf(
        L("晚课的教室，一半人在线下挂机", "In the evening classroom, half the room is AFK in person", "晚課的教室，一半人線上下掛機", "晚課的教室，一半人在線下掛機", "夜の授業の教室では、半分の人がその場で AFK している"),
        L("别睡了，晚课睡了晚上就真睡不着了", "Don't doze — napping through the evening class ruins the actual night", "別睡了，晚課睡了晚上就真睡不著了", "別睡了，晚課睡了晚上就真睡不着了", "眠らないで。夜の授業で寝ると、夜本当に眠れなくなる"),
        L("这个点还在听的，不是热爱，是怕点名", "Anyone still listening now isn't passionate — they fear roll call", "這個點還在聽的，不是熱愛，是怕點名", "這個點還在聽的，不是熱愛，是怕點名", "この時間まで聞いているのは、情熱ではなく点呼が怖いから"),
        L("晚课的意义：证明你今天还没完全摆", "The evening class exists to prove you haven't fully given up today", "晚課的意義：證明你今天還沒完全擺", "晚課的意義：證明你今天還沒完全擺", "夜の授業の意味：今日まだ完全には諦めてない証拠"),
        L("窗外在天黑，你在神游，进度一致", "It's getting dark outside and you're wandering off — perfectly in sync", "窗外在天黑，你在神遊，進度一致", "窗外在天黑，你在神遊，進度一致", "外は暗くなり、あなたはぼーっと。進行具合はぴったり一致"),
        L("晚课的手机亮度，暴露了你的听课深度", "Your screen brightness in the evening class betrays how much of it you're following", "晚課的手機亮度，暴露了你的聽課深度", "晚課的手機亮度，暴露了你的聽課深度", "夜の授業での画面の明るさが、あなたの聞いてる度合いをバラしてるよ"),
        L("别看表了，看一次慢一分钟", "Stop checking the clock — it slows down a minute per glance", "別看表了，看一次慢一分鐘", "別看表了，看一次慢一分鐘", "時計を見るのをやめよう、見るたびに1分遅くなる"),
        L("别人晚自习开卷，你晚自习开机", "Evening study: they open books, you press the power button", "別人晚自習開卷，你晚自習開機", "別人晚自習開卷，你晚自習開機", "みんなが夜自習で本を開くとき、あなたは電源を入れる")
    )
    val extrasClassNight: List<L10n> = listOf(
        L("晚课收尾，宿舍的床已经在想你", "As the last class wraps up, your dorm bed is already missing you", "晚課收尾，宿舍的床已經在想你", "晚課收尾，宿舍的牀已經在想你", "夜の授業が終わりかけ、寮のベッドはもうあなたを待ってる"),
        L("别急，最后一节的结束铃比下课铃更神圣", "Patience — the final period's bell rings more sacred than any class bell", "別急，最後一節的結束鈴比下課鈴更神聖", "別急，最後一節的結束鈴比下課鈴更神聖", "焦らないで。最終時限の終了ベルは、いつもの退室ベルより神聖だよ"),
        L("撑完这节，今晚就可以名正言顺摆烂了", "Survive this period and tonight's slacking is fully justified", "撐完這節，今晚就可以名正言順擺爛了", "撐完這節，今晚就可以名正言順擺爛了", "この時限を乗り切れば、今夜は堂々とだらけられます"),
        L("夜色正好，可惜你在教室，不在操场", "The night is lovely — shame you're in a classroom, not out on the field", "夜色正好，可惜你在教室，不在操場", "夜色正好，可惜你在教室，不在操場", "いい夜なのに、あなたは運動場じゃなく教室にいるのが残念"),
        L("这个点的知识，多半会和困意一起过期", "Knowledge absorbed at this hour mostly expires with the sleepiness", "這個點的知識，多半會和睏意一起過期", "這個點的知識，多半會和睏意一起過期", "この時間の知識は、たいてい眠気と一緒に賞味期限が切れる"),
        L("最后一节的专注，全用来倒计时了", "Whatever focus the last period gets is spent on counting down", "最後一節的專注，全用來倒計時了", "最後一節的專注，全用來倒計時了", "最後の授業の集中力は、全部カウントダウンに使い切る"),
        L("老师还在讲，你的魂已办理入住宿舍", "The teacher is still talking, but your soul has already checked into the dorm", "老師還在講，你的魂已辦理入住宿舍", "老師還在講，你的魂已辦理入住宿舍", "先生はまだ話してる、あなたの魂はもう寮にチェックインしてる"),
        L("别提前收包，最后五分钟才是修罗场", "Don't pack up early — the last five minutes are the real battlefield", "別提前收包，最後五分鐘才是修羅場", "別提前收包，最後五分鐘才是修羅場", "早く鞄を閉じないで。最後の5分が本当の修羅場だよ")
    )

    // ── 格言 · 加菜：课间 × 时段 ──
    val extrasBreakDawn: List<L10n> = listOf(
        L("早课间别趴了，趴了第二节更废", "Don't doze through the early break — period two will be worse", "早課間別趴了，趴了第二節更廢", "早課間別趴了，趴了第二節更廢", "朝の休み時間に机で寝ないで。うつぶせると2時限目がもっと辛くなるよ"),
        L("这个点的课间，用来清醒，不是用来做梦", "This early break is for waking up, not for dreaming", "這個點的課間，用來清醒，不是用來做夢", "這個點的課間，用來清醒，不是用來做夢", "この時間の休みは、目を覚ますためのもの。夢を見るためじゃない"),
        L("走廊风大，吹不走你的困", "The hallway wind is strong, but it won't blow your sleepiness away", "走廊風大，吹不走你的困", "走廊風大，吹不走你的困", "廊下の風が強くても、眠気は吹き飛ばせない"),
        L("去洗把脸，比咖啡便宜，比硬撑体面", "Go splash some water on your face — cheaper than coffee, classier than white-knuckling it", "去洗把臉，比咖啡便宜，比硬撐體面", "去洗把臉，比咖啡便宜，比硬撐體面", "顔を洗っておいで。コーヒーより安く、無理を通すよりスマートだよ"),
        L("早课间补觉，是给下午挖坑", "Napping in the early break digs a hole for the afternoon", "早課間補覺，是給下午挖坑", "早課間補覺，是給下午挖坑", "朝の休みに仮眠すると、午後に落とし穴を掘ることになるよ"),
        L("别人晒太阳，你晒枕头印", "They're getting some sun; you're showing off pillow marks", "別人曬太陽，你曬枕頭印", "別人曬太陽，你曬枕頭印", "みんなが日向ぼっこしてる間、あなたは枕の跡を晒してる"),
        L("别刷手机了，屏幕比天光还晃眼", "Put the phone down — the screen out-glares the dawn", "別刷手機了，螢幕比天光還晃眼", "別刷手機了，屏幕比天光還晃眼", "スマホをやめて。画面のほうが朝日よりまぶしいよ"),
        L("站着也困的课间，建议原地罚站（不是）", "A break this sleepy even standing up — might as well call it standing detention (jk)", "站著也困的課間，建議原地罰站（不是）", "站着也困的課間，建議原地罰站（不是）", "立っていても眠い休み時間は、その場で直立反省をオススメ（冗談です）")
    )
    val extrasBreakMorning: List<L10n> = listOf(
        L("上午课间，刷两分钟就变十分钟", "In a morning break, two minutes of scrolling becomes ten", "上午課間，刷兩分鐘就變十分鐘", "上午課間，刷兩分鐘就變十分鐘", "午前の休み時間、2分のつもりが10分過ぎてる"),
        L("别去小卖部了，去了钱包和腰围一起受伤", "Skip the campus store — your wallet and waistline get hurt together", "別去小賣部了，去了錢包和腰圍一起受傷", "別去小賣部了，去了錢包和腰圍一起受傷", "売店に行くのはやめよう、財布もウエストも一緒に傷つくよ"),
        L("接水的时候想想下节课，算了别想了", "Think about next class while refilling water — actually, never mind", "接水的時候想想下節課，算了別想了", "接水的時候想想下節課，算了別想了", "水を継ぎながら次の授業を考える——やめた、考えないでおこう"),
        L("课间最忙的器官：拇指", "The busiest organ during break: your thumbs", "課間最忙的器官：拇指", "課間最忙的器官：拇指", "休憩中に一番忙しい器官：親指"),
        L("走廊走一圈，消息刷一堆，重点一个没有", "One lap of the hallway, a pile of messages, not one key point", "走廊走一圈，訊息刷一堆，重點一個沒有", "走廊走一圈，消息刷一堆，重點一個沒有", "廊下を一周してメッセージを山ほどスクロール、要点はひとつもない"),
        L("同桌补觉，你补瓜，分工合理", "Your deskmate naps, you catch up on gossip — sensible division of labor", "同桌補覺，你補瓜，分工合理", "同桌補覺，你補瓜，分工合理", "隣の子は仮眠、あなたは噂話をキャッチアップ。合理的な役割分担だね"),
        L("上午课间的规划很大，执行很手机", "Big plans for the morning break; the execution was all phone", "上午課間的規劃很大，執行很手機", "上午課間的規劃很大，執行很手機", "午前の休み時間の計画は大きい、実行はスマホまかせ"),
        L("别笑太大声，下节课老师记得你", "Don't laugh too loud — next period's teacher will remember you", "別笑太大聲，下節課老師記得你", "別笑太大聲，下節課老師記得你", "大声で笑わないで。次の授業の先生はあなたを覚えています")
    )
    val extrasBreakNoon: List<L10n> = listOf(
        L("饭点课间，食堂才是主战场", "On a mealtime break, the canteen is the main battlefield", "飯點課間，食堂才是主戰場", "飯點課間，食堂才是主戰場", "食事時間の休みは、食堂が主戦場だね"),
        L("别纠结吃什么了，纠结完队伍就长了", "Stop agonizing over the menu — the queue grows while you do", "別糾結吃什麼了，糾結完隊伍就長了", "別糾結吃什麼了，糾結完隊伍就長了", "何を食べるか迷うのはやめよう、迷ってる間に行列が伸びるよ"),
        L("中午能趴就趴，下午会感谢现在的你", "Nap at noon if you can — your afternoon self will thank you", "中午能趴就趴，下午會感謝現在的你", "中午能趴就趴，下午會感謝現在的你", "昼は少しでも仮眠を、午後の自分に感謝される"),
        L("冲食堂的速度，暴露了你对这门课的态度", "Your sprint to the canteen reveals how you feel about this class", "衝食堂的速度，暴露了你對這門課的態度", "衝食堂的速度，暴露了你對這門課的態度", "食堂へダッシュする速さが、この授業への本音を物語ってるよ"),
        L("课间十分钟，排队二十分钟，很公平", "Ten minutes of break, twenty minutes of queue — very fair", "課間十分鐘，排隊二十分鐘，很公平", "課間十分鐘，排隊二十分鐘，很公平", "休みは10分、列は20分。なんとも公平だね"),
        L("别人午休，你午刷，下午一起倒", "They rest at noon, you scroll — the afternoon flattens you both", "別人午休，你午刷，下午一起倒", "別人午休，你午刷，下午一起倒", "皆は昼休み、あなたは昼スクロール、午後に一緒に倒れる"),
        L("吃完别立刻躺，除非你想给下午签到失败", "Don't lie down right after eating — unless you want to fail the afternoon check-in", "吃完別立刻躺，除非你想給下午簽到失敗", "吃完別立刻躺，除非你想給下午簽到失敗", "食べたらすぐ横にならないで。午後の出席チェックに落ちたいのでなければね"),
        L("中午的自由很短，队伍很长", "Noon freedom is short; the queue is long", "中午的自由很短，隊伍很長", "中午的自由很短，隊伍很長", "昼の自由は短く、列は長い")
    )
    val extrasBreakAfternoon: List<L10n> = listOf(
        L("下午课间，走廊的风都比你清醒", "In the afternoon break, even the hallway breeze is sharper than you", "下午課間，走廊的風都比你清醒", "下午課間，走廊的風都比你清醒", "午後の休み時間、廊下の風のほうがよっぽど醒めてる"),
        L("用这几分钟站起来，不然第三节直接焊在椅子上", "Spend these minutes standing, or you'll be welded to the chair by period three", "用這幾分鐘站起來，不然第三節直接焊在椅子上", "用這幾分鐘站起來，不然第三節直接焊在椅子上", "この数分で立っておかないと、3限目には椅子に溶接されちゃうよ"),
        L("别刷手机了，你的眼睛比脑子先罢工", "Put the phone down — your eyes will strike before your brain does", "別刷手機了，你的眼睛比腦子先罷工", "別刷手機了，你的眼睛比腦子先罷工", "スマホを見るのをやめよう。目が脳より先にストライキ起こすよ"),
        L("晒两分钟太阳，比续杯咖啡管用（大概）", "Two minutes of sun beats another coffee (probably)", "曬兩分鐘太陽，比續杯咖啡管用（大概）", "曬兩分鐘太陽，比續杯咖啡管用（大概）", "日なたで2分過ごすほうが、もう一杯のコーヒーより効く（たぶん）"),
        L("下午课间的打哈欠会传染，你就是传染源", "Afternoon-break yawns are contagious — and you're patient zero", "下午課間的打哈欠會傳染，你就是傳染源", "下午課間的打哈欠會傳染，你就是傳染源", "午後の休み時間のあくびはうつる、あなたが感染源"),
        L("别买冰饮了，胃和钱包一起凉", "Skip the iced drink — stomach and wallet cool down together", "別買冰飲了，胃和錢包一起涼", "別買冰飲了，胃和錢包一起涼", "アイスドリンクはやめよう、胃と財布が一緒に冷える"),
        L("站起来伸个懒腰，假装自己还活着", "Stand up and stretch — pretend you're still alive", "站起來伸個懶腰，假裝自己還活著", "站起來伸個懶腰，假裝自己還活着", "立ち上がって伸びをしよう。まだ生きているふりをして"),
        L("走廊的吵闹，是下午唯一的提神饮料", "The hallway commotion is the afternoon's only energy drink", "走廊的吵鬧，是下午唯一的提神飲料", "走廊的吵鬧，是下午唯一的提神飲料", "廊下の騒がしさは、午後唯一の覚醒ドリンク")
    )
    val extrasBreakEvening: List<L10n> = listOf(
        L("晚课间，出去走两步，教室快把你腌入味了", "Evening break: step outside — the classroom is pickling you alive", "晚課間，出去走兩步，教室快把你醃入味了", "晚課間，出去走兩步，教室快把你醃入味了", "夜の休み時間は外に出て少し歩こう。教室にもう漬かりかけてるよ"),
        L("别瘫，晚课间瘫完，最后一节直接交卷式听课", "Don't slump — slump through this break and the final period turns into a blank exam", "別癱，晚課間癱完，最後一節直接交卷式聽課", "別癱，晚課間癱完，最後一節直接交卷式聽課", "だらけないで。この休みでだらけると、最後の授業は白紙の答案みたいに過ぎるよ"),
        L("这个点的清醒，全靠走廊冷风硬灌", "Your alertness at this hour is entirely cold-wind induced", "這個點的清醒，全靠走廊冷風硬灌", "這個點的清醒，全靠走廊冷風硬灌", "この時間の覚醒は、廊下の冷たい風を浴びたおかげだけ"),
        L("楼道灯比教室亮，也比你的前途亮一点", "The hallway light is brighter than the classroom's — and than your future, just barely", "樓道燈比教室亮，也比你的前途亮一點", "樓道燈比教室亮，也比你的前途亮一點", "廊下の灯りは教室より明るく、君の将来より少しだけ明るい"),
        L("晚课间的风是免费的，困是自费的", "The evening-break breeze is free; the drowsiness is on your own tab", "晚課間的風是免費的，困是自費的", "晚課間的風是免費的，困是自費的", "夜休みの風はタダ、眠気は自腹"),
        L("别开黑了，开了最后一节就没了", "No gaming session now — one match and the last period is gone", "別開黑了，開了最後一節就沒了", "別開黑了，開了最後一節就沒了", "ゲームはやめよう。一局やれば最後の時限が終わってしまう"),
        L("去接杯热水，给晚上留点人样", "Go refill some hot water — stay human for the rest of the evening", "去接杯熱水，給晚上留點人樣", "去接杯熱水，給晚上留點人樣", "お湯を継ぎに行け。夜まで人間でいるために"),
        L("窗外路灯亮了，你的斗志该开灯了", "The streetlights are on outside — time to switch your fighting spirit on too", "窗外路燈亮了，你的鬥志該開燈了", "窗外路燈亮了，你的鬥志該開燈了", "窓の外の街灯が点いた、君の闘志も灯をつける頃だ")
    )
    val extrasBreakNight: List<L10n> = listOf(
        L("晚课间别开新局，开了就回不来了", "Don't start anything new in the late break — there's no coming back", "晚課間別開新局，開了就回不來了", "晚課間別開新局，開了就回不來了", "夜の休憩で新しいことを始めないで、始めたら戻ってこれないよ"),
        L("最后一点课间电量，留给下节课，不是短视频", "Save the last of your break battery for the next class, not short videos", "最後一點課間電量，留給下節課，不是短影片", "最後一點課間電量，留給下節課，不是短視頻", "休み時間の残り電力は次の授業のために。ショート動画じゃなくて"),
        L("走廊灯下站会儿，回教室还能再演十分钟", "Stand a while under the hallway light — you can keep performing in class for ten more minutes", "走廊燈下站會兒，回教室還能再演十分鐘", "走廊燈下站會兒，回教室還能再演十分鐘", "廊下の明かりの下で少し立っておけば、教室に戻ってさらに10分芝居が続けられる"),
        L("夜课间的安静，适合反省——反省完接着玩", "The late-break quiet is perfect for self-reflection — then back to playing", "夜課間的安靜，適合反省——反省完接著玩", "夜課間的安靜，適合反省——反省完接着玩", "夜の休み時間の静けさは反省にぴったり——反省したらまた遊ぼう"),
        L("别去便利店了，去了钱包比人先空", "Skip the convenience store — the wallet empties before you do", "別去便利店了，去了錢包比人先空", "別去便利店了，去了錢包比人先空", "コンビニに行くのはやめよう。行けば財布が先に空になる"),
        L("最后一点课间的体面，是回教室坐直", "The last shred of break-time dignity is sitting upright back in class", "最後一點課間的體面，是回教室坐直", "最後一點課間的體面，是回教室坐直", "休み時間の最後の誇りは、教室に戻って背筋を伸ばすことだね"),
        L("晚课间刷到的下饭视频，下节课会在你脑子里重播", "The videos you scrolled will replay in your head all through next class", "晚課間刷到的下飯影片，下節課會在你腦子裡重播", "晚課間刷到的下飯視頻，下節課會在你腦子裏重播", "夜の休み時間に見た飯煽り動画が、次の授業であなたの頭の中でリピート再生される")
    )

    // ── 格言 · 加菜：没课/课前/放学 × 时段 ──
    val extrasFreeDawn: List<L10n> = listOf(
        L("这么早没课，你确定不是忘看课表", "No class this early — are you sure you didn't misread the schedule?", "這麼早沒課，你確定不是忘看課表", "這麼早沒課，你確定不是忘看課表", "こんな早くに授業がないなんて、時間割の見忘れじゃない？"),
        L("早起没事干，是奢侈，也是浪费", "Being up early with nothing to do is a luxury and a waste", "早起沒事幹，是奢侈，也是浪費", "早起沒事幹，是奢侈，也是浪費", "早起きしてすることがないのは、贅沢であり、無駄でもある"),
        L("别睡回笼了，睡完中午更废", "Don't go back to sleep — you'll be wrecked until noon", "別睡回籠了，睡完中午更廢", "別睡回籠了，睡完中午更廢", "二度寝すんな、寝たら昼までボロボロになる"),
        L("五点醒着还不学也不睡，卡在人生加载界面", "Awake at five, neither studying nor sleeping — stuck on life's loading screen", "五點醒著還不學也不睡，卡在人生載入介面", "五點醒着還不學也不睡，卡在人生加載界面", "5時に起きて勉強も睡眠もせず、人生のロード画面で止まっている"),
        L("清晨没课，食堂都比你有安排", "No class this morning — even the canteen has more plans than you", "清晨沒課，食堂都比你有安排", "清晨沒課，食堂都比你有安排", "朝早く授業がない日は、食堂だってあなたより予定が詰まってる"),
        L("这个点的自由，是昨晚熬夜的分期付款", "Freedom at this hour is an installment plan paying off last night's late run", "這個點的自由，是昨晚熬夜的分期付款", "這個點的自由，是昨晚熬夜的分期付款", "この時間の自由は、昨夜の徹夜の分割払いだよ"),
        L("别感动自己起得早，起得早也没干正事", "Don't congratulate yourself for being up early — nothing real got done", "別感動自己起得早，起得早也沒幹正事", "別感動自己起得早，起得早也沒幹正事", "早起きした自分に感動しないで、早く起きても何もしてないんだから"),
        L("窗外鸟都开工了，你还在缓冲", "The birds outside are already at work and you're still buffering", "窗外鳥都開工了，你還在緩衝", "窗外鳥都開工了，你還在緩衝", "窓の外の鳥はもう仕事始め、あなたはまだバッファ中")
    )
    val extrasFreeMorning: List<L10n> = listOf(
        L("上午没课，图书馆有空位，你有借口", "No morning class, the library has seats — now you have an excuse", "上午沒課，圖書館有空位，你有藉口", "上午沒課，圖書館有空位，你有藉口", "午前に授業なし、図書館に空き席、言い訳はもう用意できてる"),
        L("别人在上课，你在计划——然后计划失败", "They're in class; you're making plans — then the plans fail", "別人在上課，你在計劃——然後計劃失敗", "別人在上課，你在計劃——然後計劃失敗", "みんなが授業を受けてる間、あなたは計画を立ててる——そしてその計画は失敗する"),
        L("自由的上午，通常从「先躺十分钟」开始", "A free morning usually starts with 'just ten more minutes of lying down'", "自由的上午，通常從「先躺十分鐘」開始", "自由的上午，通常從「先躺十分鐘」開始", "自由な午前は、たいてい「あと10分だけ横になる」から始まる"),
        L("早饭可以慢慢吃，但别吃到中午", "Take your time with breakfast — just don't stretch it to noon", "早飯可以慢慢吃，但別吃到中午", "早飯可以慢慢吃，但別吃到中午", "朝ごはんはゆっくり食べていい、でも昼まで食べないで"),
        L("没课的上午，手机电量掉得比绩点快", "On a class-free morning, battery drains faster than your GPA", "沒課的上午，手機電量掉得比績點快", "沒課的上午，手機電量掉得比績點快", "授業のない午前、スマホの電池は GPA より速く減る"),
        L("说好预习，结果在给收藏夹分类", "You promised to preview lessons — instead you're organizing your bookmarks", "說好預習，結果在給收藏夾分類", "説好預習，結果在給收藏夾分類", "予習すると言いながら、ブックマークの整理をしている"),
        L("别人在教室渡劫，你在宿舍修仙", "They're surviving class; you're cultivating immortality in the dorm", "別人在教室渡劫，你在宿舍修仙", "別人在教室渡劫，你在宿舍修仙", "みんなが教室で試練を受けてる間、あなたは寮で修行中"),
        L("上午的安静很贵，你用来刷完了", "Morning quiet is precious — and you scrolled it all away", "上午的安靜很貴，你用來刷完了", "上午的安靜很貴，你用來刷完了", "午前の静けさは貴重なのに、スクロールして終わらせた")
    )
    val extrasFreeNoon: List<L10n> = listOf(
        L("没课的中午，吃慢点，反正没人催你上课", "A class-free noon: eat slowly, nobody's rushing you to class", "沒課的中午，吃慢點，反正沒人催你上課", "沒課的中午，吃慢點，反正沒人催你上課", "授業のない昼は、ゆっくり食べろ。誰も急がせない"),
        L("午睡可以，别睡到以为今天是周末", "A nap is fine — just don't sleep until you believe it's the weekend", "午睡可以，別睡到以為今天是週末", "午睡可以，別睡到以為今天是週末", "昼寝はいいけど、今日が週末だと思うまで寝ないで"),
        L("饭点自由，是你今天最实在的自由", "Freedom at mealtime is the realest freedom you get today", "飯點自由，是你今天最實在的自由", "飯點自由，是你今天最實在的自由", "食事時間の自由こそ、今日いちばん確かな自由だね"),
        L("别人抢座，你抢被子，赛道不同", "They race for seats, you race for the blanket — different tracks", "別人搶座，你搶被子，賽道不同", "別人搶座，你搶被子，賽道不同", "皆は席を確保、あなたは布団を確保、競技は違う"),
        L("中午的计划：学习。中午的实际：饭+躺", "Noon plan: study. Noon reality: food plus horizontal", "中午的計劃：學習。中午的實際：飯+躺", "中午的計劃：學習。中午的實際：飯+躺", "昼の計画：勉強。昼の現実：ごはん＋ゴロン"),
        L("没课的午饭吃出了放假的感觉，然后就真放假了一下午", "Lunch with no class felt like a holiday — so the afternoon became one", "沒課的午飯吃出了放假的感覺，然後就真放假了一下午", "沒課的午飯吃出了放假的感覺，然後就真放假了一下午", "授業のない昼ごはんは休日の気分。そして午後も本当に休日になった"),
        L("别点太多，下午你会困到骂自己", "Don't order too much — the afternoon you will curse this", "別點太多，下午你會困到罵自己", "別點太多，下午你會困到罵自己", "注文しすぎないで、午後に自分で自分を呪うことになるよ"),
        L("午后的太阳不等你，你还在第二碗", "The afternoon sun won't wait, and you're still on your second bowl", "午後的太陽不等你，你還在第二碗", "午後的太陽不等你，你還在第二碗", "午後の太陽は待ってくれない、君はまだ2杯目を食べている")
    )
    val extrasFreeAfternoon: List<L10n> = listOf(
        L("下午没课，阳光这么好，适合焦虑", "No afternoon class and such lovely weather — perfect for anxiety", "下午沒課，陽光這麼好，適合焦慮", "下午沒課，陽光這麼好，適合焦慮", "午後は授業なし、こんなにいい天気だと逆に不安になる"),
        L("别把空闲过成加班的愧疚，也别过成纯刷", "Don't spend the free time on work guilt — or on pure scrolling either", "別把空閒過成加班的愧疚，也別過成純刷", "別把空閒過成加班的愧疚，也別過成純刷", "暇な時間を残業の罪悪感で潰すのでも、ひたすらスクロールで潰すのでもない"),
        L("这个点还躺着的，晚上会还的", "Still horizontal at this hour? The evening will collect", "這個點還躺著的，晚上會還的", "這個點還躺着的，晚上會還的", "この時間まだ横になってる人は、夜にツケが回ってくるよ"),
        L("说好下午学习，结果下午在想晚上吃什么", "You said you'd study this afternoon — instead you're planning dinner", "說好下午學習，結果下午在想晚上吃什麼", "説好下午學習，結果下午在想晚上吃什麼", "午後は勉強するって言ったのに、午後は夕食のことを考えてる"),
        L("没课的下午，是给手机充电，不是给自己充电", "A class-free afternoon recharges your phone, not you", "沒課的下午，是給手機充電，不是給自己充電", "沒課的下午，是給手機充電，不是給自己充電", "授業のない午後は、自分ではなくスマホを充電する時間"),
        L("别人实验报告，你实验发呆", "They're writing lab reports; you're experimenting with spacing out", "別人實驗報告，你實驗發呆", "別人實驗報告，你實驗發呆", "みんなは実験レポートを書いている、君は実験的にぼーっとしている"),
        L("阳光透过窗帘：提示你该出门了，你当暖被", "Sunlight through the curtains says it's time to go out; you use it to warm the blanket", "陽光透過窗簾：提示你該出門了，你當暖被", "陽光透過窗簾：提示你該出門了，你當暖被", "カーテン越しの日差しが「出かけよう」と促しても、あなたはそれを布団の暖房代わりにする"),
        L("下午的自由很长，进度条一直是 0%", "The afternoon feels long — the progress bar stays at 0%", "下午的自由很長，進度條一直是 0%", "下午的自由很長，進度條一直是 0%", "午後の自由時間は長く、進捗バーはずっと 0% のまま")
    )
    val extrasFreeEvening: List<L10n> = listOf(
        L("晚上没课，自由的味道是手机发烫", "No evening class — freedom smells like an overheating phone", "晚上沒課，自由的味道是手機發燙", "晚上沒課，自由的味道是手機發燙", "夜は授業なし。自由の味はスマホの発熱"),
        L("别报复性熬夜了，明天没有课也会困", "Skip the revenge late night — you'll be tired tomorrow even without class", "別報復性熬夜了，明天沒有課也會困", "別報復性熬夜了，明天沒有課也會困", "報復的な夜更かしはやめて。明日は授業がなくても眠いよ"),
        L("空出来的晚上，最后都交给了短视频", "The open evening ends up handed over to short videos", "空出來的晚上，最後都交給了短影片", "空出來的晚上，最後都交給了短視頻", "空いた夜は、結局ショート動画に明け渡すことになる"),
        L("晚上的计划很大，手很诚实地打开了娱乐软件", "The evening plan is ambitious; the hand honestly opened an entertainment app", "晚上的計劃很大，手很誠實地打開了娛樂軟體", "晚上的計劃很大，手很誠實地打開了娛樂軟件", "夜の予定は立派なのに、手は正直にエンタメアプリを開いちゃう"),
        L("没课的夜，更容易把「明天一定」说出口", "On class-free nights, 'tomorrow for sure' slips out more easily", "沒課的夜，更容易把「明天一定」說出口", "沒課的夜，更容易把「明天一定」説出口", "授業のない夜は、「明日こそは」と言いやすい"),
        L("别人在晚自习，你在晚自习游戏（也算自习？）", "They're in evening study hall; you're studying your game (self-study, technically?)", "別人在晚自習，你在晚自習遊戲（也算自習？）", "別人在晚自習，你在晚自習遊戲（也算自習？）", "みんなは夜の自学、あなたはゲームの自学（これも自学？）"),
        L("晚饭后的躺平，会一路躺到愧疚", "The post-dinner sprawl tends to last until the guilt kicks in", "晚飯後的躺平，會一路躺到愧疚", "晚飯後的躺平，會一路躺到愧疚", "夕食後のごろごろは、罪悪感がやってくるまで続くもの"),
        L("别开新番了，开了就是通宵预告", "Don't start a new anime — one episode is an all-nighter preview", "別開新番了，開了就是通宵預告", "別開新番了，開了就是通宵預告", "新しいアニメを再生しないで。1話見たら徹夜の予告編になるよ")
    )
    val extrasFreeNight: List<L10n> = listOf(
        L("没课的晚上，更容易把自己熬废", "Class-free nights make it easier to ruin yourself staying up", "沒課的晚上，更容易把自己熬廢", "沒課的晚上，更容易把自己熬廢", "授業のない夜こそ、徹夜で自分を壊しやすい"),
        L("别人晚自习，你晚自习手机——也算自习？", "Evening study for them; evening phone study for you — counts as studying?", "別人晚自習，你晚自習手機——也算自習？", "別人晚自習，你晚自習手機——也算自習？", "みんなは夜の自習、あなたはスマホの自習——これも自習？"),
        L("夜深了，你的待办列表还醒着，你快睡了", "It's late — your to-do list is still awake and you're nearly asleep", "夜深了，你的待辦列表還醒著，你快睡了", "夜深了，你的待辦列表還醒着，你快睡了", "夜更けだよ。やることリストはまだ起きてるのに、あなたはもう寝落ちしそう"),
        L("没课的夜很长，玩起来又太短", "Class-free nights are long — until you start playing", "沒課的夜很長，玩起來又太短", "沒課的夜很長，玩起來又太短", "授業のない夜は長い。遊び始めると短すぎる"),
        L("说好只玩一局，天都快亮了还没「只」", "You said one match — it's almost dawn and the 'one' is still missing", "說好只玩一局，天都快亮了還沒「只」", "説好只玩一局，天都快亮了還沒「只」", "「1局だけ」って言ったのに、もう空が明るくなるというのに「だけ」がどこにもないよ"),
        L("别把自由夜过成通宵前传", "Don't turn a free night into an all-nighter prologue", "別把自由夜過成通宵前傳", "別把自由夜過成通宵前傳", "自由な夜を徹夜の前日譚にしないで"),
        L("月亮上班了，你的正事还没上班", "The moon has clocked in; your real work never did", "月亮上班了，你的正事還沒上班", "月亮上班了，你的正事還沒上班", "月が出勤したのに、あなたの本業はまだ出勤していない"),
        L("这个点还不睡的自由，明天会连本带利收走", "The freedom of staying up now will be collected tomorrow with interest", "這個點還不睡的自由，明天會連本帶利收走", "這個點還不睡的自由，明天會連本帶利收走", "この時間に起きている自由は、明日に元利込みで回収される")
    )
}
