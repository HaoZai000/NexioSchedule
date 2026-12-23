package com.haooz.chedule.data.caldav

import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.storage.AppStorage
import com.haooz.chedule.data.storage.InMemoryKeyValueStore
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

class CalDavCoreTest {

    @BeforeTest
    fun setUpStorage() {
        AppStorage.init { InMemoryKeyValueStore() }
    }

    // ---------- XML ----------

    @Test
    fun parsesMultistatusWithNamespacesEntitiesAndCdata() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <d:multistatus xmlns:d="DAV:" xmlns:c="urn:ietf:params:xml:ns:caldav">
              <d:response>
                <d:href>/calendars/user/work/</d:href>
                <d:propstat>
                  <d:prop>
                    <d:displayname><![CDATA[工作 & 课程]]></d:displayname>
                    <c:calendar-data>BEGIN:VCALENDAR&#13;
END:VCALENDAR</c:calendar-data>
                  </d:prop>
                  <d:status>HTTP/1.1 200 OK</d:status>
                </d:propstat>
                <d:propstat>
                  <d:prop><d:displayname/></d:prop>
                  <d:status>HTTP/1.1 404 Not Found</d:status>
                </d:propstat>
              </d:response>
            </d:multistatus>
        """.trimIndent()
        val root = parseCalDavXml(xml)
        assertNotNull(root)
        assertEquals("multistatus", root.name)
        val resp = root.childrenNamed("response").single()
        assertEquals("/calendars/user/work/", resp.childText("href"))
        val propstat = resp.childrenNamed("propstat").first()
        val prop = propstat.child("prop")
        assertNotNull(prop)
        assertEquals("工作 & 课程", prop.childText("displayname"))
        assertEquals("BEGIN:VCALENDAR\r\nEND:VCALENDAR", prop.childText("calendar-data"))
    }

    // ---------- URL ----------

    @Test
    fun normalizesAndResolvesUrls() {
        assertEquals("https://example.com/remote.php/dav", normalizeCalDavServerUrl(" example.com/remote.php/dav/ "))
        assertEquals("http://192.168.1.5:8080/caldav", normalizeCalDavServerUrl("http://192.168.1.5:8080/caldav/"))
        assertNull(normalizeCalDavServerUrl("   "))
        assertNull(parseCalDavUrl("ftp://example.com"))

        val base = "https://example.com/remote.php/dav/calendars/alice/"
        assertEquals(
            "https://example.com/remote.php/dav/calendars/alice/work/",
            resolveCalDavUrl(base, "work/"),
        )
        assertEquals(
            "https://example.com/principals/alice/",
            resolveCalDavUrl(base, "/principals/alice/"),
        )
        assertEquals(
            "https://example.com/remote.php/dav/calendars/principals/users/alice/",
            resolveCalDavUrl(base, "../principals/users/alice/"),
        )
        assertEquals(
            "https://other.example.com/cal",
            resolveCalDavUrl(base, "https://other.example.com/cal#frag"),
        )
        assertEquals("https://example.com/x/", withTrailingSlash("https://example.com/x"))

        assertTrue(isSameCalDavSite("https://caldav.icloud.com/", "https://p01-caldav.icloud.com/"))
        assertTrue(isSameCalDavSite("http://example.com/a", "https://example.com/b"))
        assertTrue(!isSameCalDavSite("https://example.com:8443/", "https://example.com/"))
        assertTrue(!isSameCalDavSite("https://example.com/", "http://example.com/"))
        assertTrue(!isSameCalDavSite("https://example.com/", "https://evil.com/"))
        assertTrue(!isSameCalDavSite("https://a.example.com/", "https://b.example.com/"))
        // 公共后缀上的两个不同站点不能算同站，否则会把 Basic 凭据带过去
        assertTrue(!isSameCalDavSite("https://bank.co.uk/", "https://evil.co.uk/"))
        assertTrue(!isSameCalDavSite("https://a.github.io/", "https://b.github.io/"))
    }

    // ---------- ICS 解析 ----------

    private fun ics(vararg events: String): String = buildString {
        append("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//Test//EN\r\n")
        for (e in events) append(e.trimIndent().replace("\n", "\r\n")).append("\r\n")
        append("END:VCALENDAR")
    }

    @Test
    fun parsesFoldedEscapedAndTimedEvents() {
        val text = ics(
            """
            BEGIN:VEVENT
            UID:evt-1
            SUMMARY:高等数学\,A班
            LOCATION:教1-201
            DESCRIPTION:教师：张三\n备注
            DTSTART:20260304T080000
            DTEND:20260304T094000
            X-NEXIO-CLASSROOM:阶梯教室
            END:VEVENT
            """,
        )
        val events = parseIcsEvents(text)
        val e = events.single()
        assertEquals("evt-1", e.uid)
        assertEquals("高等数学,A班", e.summary)
        assertEquals("教1-201", e.location)
        assertEquals(100, e.durationMinutes)
        assertEquals(LocalDate(2026, 3, 4), e.dtStart?.local?.date)
        assertEquals(LocalTime(8, 0), e.dtStart?.local?.time)
        assertTrue(!e.isAllDay)

        val folded = ics(
            """
            BEGIN:VEVENT
            UID:fold
            SUMMARY:非常长的课程名称
             续行
            DTSTART;VALUE=DATE:20260304
            END:VEVENT
            """,
        )
        val f = parseIcsEvents(folded).single()
        assertEquals("非常长的课程名称续行", f.summary)
        assertTrue(f.isAllDay)
    }

    @Test
    fun convertsUtcAndTzidToLocalSystemTime() {
        val text = ics(
            """
            BEGIN:VEVENT
            UID:utc
            SUMMARY:UTC 课
            DTSTART:20260304T000000Z
            DURATION:PT1H40M
            END:VEVENT
            BEGIN:VEVENT
            UID:sh
            SUMMARY:上海课
            DTSTART;TZID=Asia/Shanghai:20260304T080000
            DTEND;TZID=Asia/Shanghai:20260304T094000
            END:VEVENT
            BEGIN:VEVENT
            UID:win
            SUMMARY:Windows 时区
            DTSTART;TZID=China Standard Time:20260304T140000
            DURATION:PT45M
            END:VEVENT
            """,
        )
        val events = parseIcsEvents(text)
        assertEquals(3, events.size)
        val utc = events.first { it.uid == "utc" }
        val expectedLocal = LocalDateTime(2026, 3, 4, 0, 0)
            .toInstant(TimeZone.UTC).toLocalDateTime(TimeZone.currentSystemDefault())
        assertEquals(expectedLocal, utc.dtStart?.local)
        assertEquals(100, utc.durationMinutes)

        val sh = events.first { it.uid == "sh" }
        val expectedSh = LocalDateTime(2026, 3, 4, 8, 0)
            .toInstant(TimeZone.of("Asia/Shanghai")).toLocalDateTime(TimeZone.currentSystemDefault())
        assertEquals(expectedSh, sh.dtStart?.local)
        assertEquals(100, sh.durationMinutes)

        val win = events.first { it.uid == "win" }
        assertNotNull(win.dtStart)
        assertEquals(45, win.durationMinutes)
    }

    @Test
    fun parsesBomAndConcatenatedCalendars() {
        val text = "\uFEFF" + ics(
            """
            BEGIN:VEVENT
            UID:bom-1
            SUMMARY:带 BOM
            DTSTART:20260304T080000
            DTEND:20260304T094000
            END:VEVENT
            """,
        ) + "\r\n" + ics(
            """
            BEGIN:VEVENT
            UID:second-1
            SUMMARY:第二个日历
            DTSTART:20260305T080000
            DTEND:20260305T094000
            END:VEVENT
            """,
        )
        val events = parseIcsEvents(text)
        assertEquals(listOf("bom-1", "second-1"), events.map { it.uid })
        assertEquals(listOf("带 BOM", "第二个日历"), events.map { it.summary })
    }

    @Test
    fun vtimezoneOffsetWithColonAndMissingDurationIsCounted() {
        val text = ics(
            """
            BEGIN:VTIMEZONE
            TZID:Custom/Colon
            BEGIN:STANDARD
            DTSTART:19700101T000000
            TZOFFSETFROM:+05:30
            TZOFFSETTO:+05:30
            END:STANDARD
            END:VTIMEZONE
            """,
            """
            BEGIN:VEVENT
            UID:colon-tz
            SUMMARY:冒号偏移
            DTSTART;TZID=Custom/Colon:20260304T120000
            DURATION:PT1H
            END:VEVENT
            """,
            """
            BEGIN:VEVENT
            UID:no-duration
            SUMMARY:缺少结束时间
            DTSTART:20260304T100000
            END:VEVENT
            """,
        )
        val events = parseIcsEvents(text)
        val event = events.first { it.uid == "colon-tz" }
        val expected = LocalDateTime(2026, 3, 4, 6, 30)
            .toInstant(TimeZone.UTC).toLocalDateTime(TimeZone.currentSystemDefault())
        assertEquals(expected, event.dtStart?.local)
        val result = expandIcsEvents(events, LocalDate(2026, 3, 1), LocalDate(2026, 3, 31))
        assertEquals(1, result.occurrences.size)
        assertEquals(1, result.skippedInvalid, "无 DTEND/DURATION 的事件应计入 skippedInvalid")
    }

    @Test
    fun escapesAndFoldsIcsTextLines() {
        val raw = "高数, A班; \\ 路径\n第二行"
        assertEquals("高数\\, A班\\; \\\\ 路径\\n第二行", escapeIcsText(raw))
        assertEquals(raw, unescapeIcsText(escapeIcsText(raw)))
        val longLine = "SUMMARY:" + "很长的课程名字".repeat(20)
        val folded = foldIcsLine(longLine)
        assertTrue(folded.contains("\r\n "))
        assertTrue(folded.split("\r\n").all { it.encodeToByteArray().size <= 75 })
        // unfoldIcs 重新拼接后应与原行一致
        val parsed = parseIcsEvents(
            "BEGIN:VCALENDAR\r\nBEGIN:VEVENT\r\nUID:fold\r\n$folded\r\n" +
                "DTSTART:20260304T080000\r\nDTEND:20260304T094000\r\nEND:VEVENT\r\nEND:VCALENDAR",
        )
        assertEquals("很长的课程名字".repeat(20), parsed.single().summary)
    }

    // ---------- 展开 ----------

    @Test
    fun expandsWeeklySeriesWithExdateAndRecurrenceOverride() {
        val text = ics(
            """
            BEGIN:VEVENT
            UID:series-1
            SUMMARY:线性代数
            LOCATION:教1-101
            DTSTART:20260302T080000
            DURATION:PT100M
            RRULE:FREQ=WEEKLY;BYDAY=MO,WE;COUNT=4
            EXDATE:20260304T080000
            END:VEVENT
            BEGIN:VEVENT
            UID:series-1
            RECURRENCE-ID:20260309T080000
            SUMMARY:线性代数（调课）
            LOCATION:教2-303｜
            DTSTART:20260310T100000
            DURATION:PT100M
            END:VEVENT
            BEGIN:VEVENT
            UID:all-day
            SUMMARY:全天活动
            DTSTART;VALUE=DATE:20260305
            END:VEVENT
            BEGIN:VEVENT
            UID:monthly
            SUMMARY:月会
            DTSTART:20260305T180000
            DURATION:PT60M
            RRULE:FREQ=MONTHLY
            END:VEVENT
            BEGIN:VEVENT
            UID:cancelled
            SUMMARY:已取消
            STATUS:CANCELLED
            DTSTART:20260305T100000
            DURATION:PT60M
            END:VEVENT
            """,
        )
        val events = parseIcsEvents(text)
        val result = expandIcsEvents(events, LocalDate(2026, 3, 1), LocalDate(2026, 4, 30))
        val occs = result.occurrences
        // series-1: seeds = 3/2, 3/4, 3/9, 3/11 (COUNT=4) → EXDATE 去掉 3/4 → override 3/9 改到 3/10 10:00
        val regular = occs.filter { it.summary == "线性代数" }
        assertEquals(listOf(LocalDate(2026, 3, 2), LocalDate(2026, 3, 11)), regular.map { it.date })
        val overridden = occs.single { it.summary == "线性代数（调课）" }
        assertEquals(LocalDate(2026, 3, 10), overridden.date)
        assertEquals(10 * 60, overridden.startMinute)
        assertEquals("教2-303", overridden.classroom)
        assertEquals(1, result.skippedAllDay)
        assertEquals(1, result.skippedUnsupported)
        assertEquals(1, result.skippedCancelled)
    }

    @Test
    fun expandsIntervalDailyAndCrossMidnightAndExtractsTeacher() {
        val text = ics(
            """
            BEGIN:VEVENT
            UID:daily
            SUMMARY:早读
            LOCATION:｜李四
            DTSTART:20260302T070000
            DTEND:20260302T075000
            RRULE:FREQ=DAILY;INTERVAL=2;UNTIL=20260306T235959
            END:VEVENT
            BEGIN:VEVENT
            UID:night
            SUMMARY:夜间实验
            DTSTART:20260302T233000
            DTEND:20260303T011500
            END:VEVENT
            BEGIN:VEVENT
            UID:empty-title
            DTSTART:20260302T090000
            DURATION:PT45M
            END:VEVENT
            """,
        )
        val events = parseIcsEvents(text)
        val result = expandIcsEvents(events, LocalDate(2026, 3, 1), LocalDate(2026, 3, 31))
        val daily = result.occurrences.filter { it.uid == "daily" }
        assertEquals(
            listOf(LocalDate(2026, 3, 2), LocalDate(2026, 3, 4), LocalDate(2026, 3, 6)),
            daily.map { it.date },
        )
        assertTrue(daily.all { it.teacher == "李四" })

        val night = result.occurrences.single { it.uid == "night" }
        assertEquals(23 * 60 + 30, night.startMinute)
        assertEquals(24 * 60 + 75, night.endMinute)
        assertEquals(1, result.skippedInvalid)
    }

    @Test
    fun parsesLocationIntoClassroomAndTeacherForCalDav() {
        val text = ics(
            """
            BEGIN:VEVENT
            UID:loc-space
            SUMMARY:课A
            LOCATION:教1-101｜张三
            DTSTART:20260302T080000
            DTEND:20260302T094000
            END:VEVENT
            BEGIN:VEVENT
            UID:loc-bar
            SUMMARY:课B
            LOCATION:A 101｜李四
            DTSTART:20260302T100000
            DTEND:20260302T114000
            END:VEVENT
            BEGIN:VEVENT
            UID:loc-ascii
            SUMMARY:课C
            LOCATION:教2-202 | 王五
            DTSTART:20260302T140000
            DTEND:20260302T154000
            END:VEVENT
            BEGIN:VEVENT
            UID:loc-only
            SUMMARY:课D
            LOCATION:教3-303｜
            DTSTART:20260302T160000
            DTEND:20260302T174000
            END:VEVENT
            """,
        )
        val result = expandIcsEvents(parseIcsEvents(text), LocalDate(2026, 3, 1), LocalDate(2026, 3, 31))
        val byUid = result.occurrences.associateBy { it.uid }
        assertEquals("教1-101", byUid.getValue("loc-space").classroom)
        assertEquals("张三", byUid.getValue("loc-space").teacher)
        assertEquals("A 101", byUid.getValue("loc-bar").classroom)
        assertEquals("李四", byUid.getValue("loc-bar").teacher)
        assertEquals("教2-202", byUid.getValue("loc-ascii").classroom)
        assertEquals("王五", byUid.getValue("loc-ascii").teacher)
        assertEquals("教3-303", byUid.getValue("loc-only").classroom)
        assertEquals("", byUid.getValue("loc-only").teacher)
    }

    // ---------- 映射（零容差） ----------

    private val sectionTimes = mapOf(
        1 to "08:00-09:40",
        2 to "10:00-11:40",
        3 to "14:00-15:40",
    )

    private fun occ(
        date: LocalDate,
        startMinute: Int,
        endMinute: Int,
        uid: String = "u1",
        summary: String = "高数",
    ) = CalDavOccurrence(
        uid = uid,
        summary = summary,
        classroom = "教1-101",
        teacher = "王老师",
        date = date,
        startMinute = startMinute,
        endMinute = endMinute,
    )

    @Test
    fun mapsExactTimeToSectionAndSlightMismatchToCustomTime() {
        val monday = LocalDate(2026, 3, 2)
        val occurrences = listOf(
            occ(LocalDate(2026, 3, 4), 8 * 60, 9 * 60 + 40, uid = "exact"),
            occ(LocalDate(2026, 3, 11), 8 * 60, 9 * 60 + 40, uid = "exact"),
            // 结束差 1 分钟：零容差 → 自定义时间课
            occ(LocalDate(2026, 3, 4), 8 * 60, 9 * 60 + 41, uid = "off-by-one", summary = "差一分钟"),
            // 时段中间开始：同样自定义时间
            occ(LocalDate(2026, 3, 5), 8 * 60 + 30, 9 * 60 + 40, uid = "mid", summary = "半点开始"),
            // 跨午夜
            occ(LocalDate(2026, 3, 6), 23 * 60 + 30, 24 * 60 + 75, uid = "night", summary = "夜间实验"),
            // 学期外
            occ(LocalDate(2026, 3, 1), 8 * 60, 9 * 60 + 40, uid = "out", summary = "学期外"),
        )
        val result = mapOccurrencesToCourses(occurrences, monday, totalWeeks = 16, sectionTimes = sectionTimes)
        assertEquals(1, result.ignoredOutOfRange)
        assertEquals(5, result.occurrenceCount)

        val exact = result.courses.single { it.name == "高数" }
        assertEquals(1, exact.startSection)
        assertEquals(1, exact.endSection)
        assertTrue(!exact.isCustomTime)
        assertEquals(3, exact.dayOfWeek)
        assertEquals(listOf(1, 2), exact.selectedWeeks)
        assertEquals(1, exact.startWeek)
        assertEquals(2, exact.endWeek)
        assertEquals(0, exact.weekType)
        assertTrue(exact.id.startsWith(CALDAV_COURSE_ID_PREFIX))
        assertEquals("教1-101", exact.classroom)
        assertEquals("王老师", exact.teacher)

        val off = result.courses.single { it.name == "差一分钟" }
        assertTrue(off.isCustomTime)
        assertEquals(0, off.startSection)
        assertEquals("08:00", off.customStartTime)
        assertEquals("09:41", off.customEndTime)

        val mid = result.courses.single { it.name == "半点开始" }
        assertTrue(mid.isCustomTime)
        assertEquals("08:30", mid.customStartTime)
        assertEquals("09:40", mid.customEndTime)

        val night = result.courses.single { it.name == "夜间实验" }
        assertTrue(night.isCustomTime)
        assertEquals("23:30", night.customStartTime)
        assertEquals("01:15", night.customEndTime)
    }

    @Test
    fun invalidSectionRangeFallsBackToCustomTime() {
        val monday = LocalDate(2026, 3, 2)
        // 节次表坏数据（结束早于开始）被忽略 → 走自定义
        val badSections = mapOf(1 to "10:00-09:00")
        val r2 = mapOccurrencesToCourses(listOf(occ(LocalDate(2026, 3, 3), 600, 640)), monday, 16, badSections)
        val c = r2.courses.single()
        assertTrue(c.isCustomTime)
        assertEquals("10:00", c.customStartTime)
        assertEquals("10:40", c.customEndTime)
    }

    @Test
    fun mergeKeepsManualCoursesAndUserCustomizations() {
        val existing = listOf(
            Course(
                id = "manual_1", name = "手工课", classroom = "家", teacher = "自学",
                dayOfWeek = 1, startSection = 1, endSection = 2, startWeek = 1, endWeek = 16,
                weekType = 0, colorRes = 111L,
            ),
            Course(
                id = "cdav_old", name = "旧名", classroom = "旧教室", teacher = "",
                dayOfWeek = 3, startSection = 1, endSection = 1, startWeek = 1, endWeek = 16,
                weekType = 0, colorRes = 222L, note = "我的备注",
                weekNotes = mapOf(2 to "第二周备注"),
            ),
        )
        val incoming = listOf(
            Course(
                id = "cdav_old", name = "新名", classroom = "新教室", teacher = "新老师",
                dayOfWeek = 3, startSection = 1, endSection = 1, startWeek = 1, endWeek = 16,
                weekType = 0, colorRes = 333L,
            ),
            Course(
                id = "cdav_new", name = "新加课", classroom = "", teacher = "",
                dayOfWeek = 4, startSection = 2, endSection = 2, startWeek = 1, endWeek = 8,
                weekType = 0, colorRes = 444L, note = "来源备注",
            ),
        )
        val merged = CalDavCourseMerger.merge(existing, incoming)
        assertEquals(3, merged.size)
        val manual = merged.single { it.id == "manual_1" }
        assertEquals("手工课", manual.name)
        assertEquals(111L, manual.colorRes)

        val updated = merged.single { it.id == "cdav_old" }
        assertEquals("新名", updated.name)
        assertEquals("新教室", updated.classroom)
        assertEquals("新老师", updated.teacher)
        assertEquals(222L, updated.colorRes, "旧课颜色应保留")
        assertEquals("我的备注", updated.note)
        assertEquals(mapOf(2 to "第二周备注"), updated.weekNotes)
        assertEquals(444L, merged.single { it.id == "cdav_new" }.colorRes)
        assertEquals("来源备注", merged.single { it.id == "cdav_new" }.note)
    }

    // ---------- 存储（自动导入节奏） ----------

    @Test
    fun storeTracksConfigIntervalAndFailureCooldown() {
        CalDavImportStore.setServerUrl(" https://caldav.example.com ")
        CalDavImportStore.setUsername(" alice ")
        CalDavImportStore.setPassword("app-pass")
        CalDavImportStore.setCalendar("https://caldav.example.com/cal/", "课表")
        CalDavImportStore.setTargetSchedule("s1")
        CalDavImportStore.setIntervalHours(24)

        var state = CalDavImportStore.load()
        assertEquals("https://caldav.example.com", state.serverUrl)
        assertEquals("alice", state.username)
        assertEquals("app-pass", state.password)
        assertEquals("课表", state.calendarName)
        assertEquals("s1", state.targetScheduleId)
        assertEquals(24, state.intervalHours)
        assertTrue(CalDavImportStore.isConfiguredForImport(state))

        val now = 1_000_000_000L
        assertTrue(CalDavImportStore.needsImport(state, now), "从未导入过 → 到期即导")
        assertTrue(!CalDavImportStore.inFailureCooldown(state, now))

        CalDavImportStore.markImported(added = 2, updated = 1, removed = 0, total = 3, now = now)
        state = CalDavImportStore.load()
        assertTrue(!CalDavImportStore.needsImport(state, now + 60_000L))
        assertTrue(CalDavImportStore.needsImport(state, now + 24L * 3600_000L))
        assertEquals(now + 24L * 3600_000L, CalDavImportStore.nextImportAt(state))
        assertEquals(3, state.lastTotal)

        CalDavImportStore.markFailed("Network", "timeout", now = now + 24L * 3600_000L)
        state = CalDavImportStore.load()
        assertEquals("Network", state.lastErrorKind)
        assertEquals(now, state.lastImportAt, "失败不应推进 lastImportAt")
        assertTrue(CalDavImportStore.needsImport(state, now + 24L * 3600_000L))
        assertTrue(CalDavImportStore.inFailureCooldown(state, now + 24L * 3600_000L + 60_000L))
        assertTrue(!CalDavImportStore.inFailureCooldown(state, now + 24L * 3600_000L + CalDavImportStore.FAILURE_COOLDOWN_MS))

        CalDavImportStore.setIntervalHours(0)
        assertNull(CalDavImportStore.nextImportAt(CalDavImportStore.load()))
        assertTrue(!CalDavImportStore.needsImport(CalDavImportStore.load(), now + 100L * 3600_000L))

        // 未配置日历 → 永不自动导入
        CalDavImportStore.setCalendar("", "")
        CalDavImportStore.setIntervalHours(6)
        assertTrue(!CalDavImportStore.isConfiguredForImport(CalDavImportStore.load()))
        assertTrue(!CalDavImportStore.needsImport(CalDavImportStore.load(), now))
    }

    @Test
    fun storeClockRollbackAndConfigChangeClearFailure() {
        CalDavImportStore.setServerUrl("https://dav.example.com")
        CalDavImportStore.setUsername("u")
        CalDavImportStore.setPassword("p")
        CalDavImportStore.setCalendar("https://dav.example.com/cal/", "课表")
        CalDavImportStore.setIntervalHours(24)

        val now = 10_000_000_000L
        CalDavImportStore.markImported(0, 0, 0, 0, now)
        var state = CalDavImportStore.load()
        // 时钟回拨到上次导入之前：不能无限推迟
        assertTrue(CalDavImportStore.needsImport(state, now - 3_600_000L))

        CalDavImportStore.markFailed("Network", "timeout", now)
        state = CalDavImportStore.load()
        assertTrue(!CalDavImportStore.inFailureCooldown(state, now - 1_000L), "时钟回拨不应卡在失败冷却")

        CalDavImportStore.setPassword("new-pass")
        state = CalDavImportStore.load()
        assertEquals("", state.lastErrorKind)
        assertEquals(0L, state.lastAttemptAt)
        assertEquals(now, state.lastImportAt, "改配置只清失败冷却，不清上次成功导入时间")
        assertEquals("new-pass", state.password)
    }
}