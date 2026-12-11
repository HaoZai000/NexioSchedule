package com.haooz.chedule.ui.activities

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * AI 文本导入节次配置解析的多语言回归：
 * 解析器必须识别简中/繁中/英文/日文提示词各自输出的节次配置关键字，
 * 否则对应语言用户复制提示词导入时节次配置会被静默丢弃。
 */
class AiImportSectionConfigTest {

    @Test
    fun simplifiedChinese() {
        val cfg = parseSectionConfig(
            "上午节数=4\n下午节数=4\n晚上节数=2\n上午时间=1:08:00-08:45,2:08:55-09:40"
        )!!
        assertEquals(4, cfg.morningCount)
        assertEquals(4, cfg.afternoonCount)
        assertEquals(2, cfg.eveningCount)
        assertEquals("08:00-08:45", cfg.morningTimes[1])
        assertEquals("08:55-09:40", cfg.morningTimes[2])
    }

    @Test
    fun traditionalChinese() {
        val cfg = parseSectionConfig(
            "上午節數=4\n下午節數=3\n晚上節數=2\n上午時間=1:08:00-08:45"
        )!!
        assertEquals(4, cfg.morningCount)
        assertEquals(3, cfg.afternoonCount)
        assertEquals(2, cfg.eveningCount)
        assertEquals("08:00-08:45", cfg.morningTimes[1])
    }

    @Test
    fun english() {
        val cfg = parseSectionConfig(
            "Morning sections=4\nAfternoon sections=4\nEvening sections=2\nMorning times=1:08:00-08:45"
        )!!
        assertEquals(4, cfg.morningCount)
        assertEquals(4, cfg.afternoonCount)
        assertEquals(2, cfg.eveningCount)
        assertEquals("08:00-08:45", cfg.morningTimes[1])
    }

    @Test
    fun japanese() {
        val cfg = parseSectionConfig(
            "午前の時限数=4\n午後の時限数=4\n夜の時限数=2\n午前時刻=1:08:00-08:45"
        )!!
        assertEquals(4, cfg.morningCount)
        assertEquals(4, cfg.afternoonCount)
        assertEquals(2, cfg.eveningCount)
        assertEquals("08:00-08:45", cfg.morningTimes[1])
    }

    @Test
    fun noConfigReturnsNull() {
        assertNull(parseSectionConfig("高等數學|A101|張三|1|1|2|1,2,3"))
    }

    @Test
    fun traditionalConfigLinesSkippedWhenParsingCourses() {
        val text = "上午節數=4\n下午節數=4\n晚上節數=2\n高等數學|A101|張三|1|1|2|1,2,3"
        val (courses, warnings) = parseImportedCourses(text, maxSection = 12)
        assertEquals(1, courses.size)
        assertTrue(warnings.isEmpty(), "配置行应被跳过，不产生告警：$warnings")
    }
}