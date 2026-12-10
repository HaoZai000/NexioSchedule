package com.haooz.chedule.ui.utils

import com.haooz.chedule.data.backup.encodeBackupJson
import com.haooz.chedule.data.backup.toJsonMap
import com.haooz.chedule.data.model.Course
import com.haooz.chedule.data.model.SpecialBlock
import com.haooz.chedule.data.model.SpecialItem
import com.haooz.chedule.data.model.TimeRoutine
import com.haooz.chedule.data.util.parseJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * 分享/云端课表里的作息方案必须是字段对象，不能是 `TimeRoutine(id=..)` 字符串。
 *
 * 服务端 `sanitizeTimeRoutines` 会按对象逐字段校验，遇到字符串直接整批丢弃 ——
 * 作息里的 specialBlocks（特殊课程）会跟着一起消失，MCP 就永远查不到早读这类课。
 * 这里钉住两件事：routines 是对象数组；特殊课程及其逐日安排原样透传。
 */
class ShareScheduleRoutineCodecTest {

    private val routine = TimeRoutine(
        id = 1,
        name = "冬季作息",
        specialBlocks = listOf(
            SpecialBlock(
                id = 7,
                name = "早读",
                startTime = "07:50",
                endTime = "08:10",
                items = listOf(SpecialItem(id = 1, name = "英语早读", startDay = 1, endDay = 3)),
            ),
        ),
    )

    private fun payloadWith(routines: List<Map<String, Any?>>): String = encodeBackupJson(
        buildShareSchedulePayload(
            scheduleName = "测试课表",
            settings = mapOf("total_weeks" to 20),
            times = mapOf("section_names" to emptyMap<String, String>()),
            courses = listOf(
                Course(
                    id = "c1",
                    name = "数学",
                    classroom = "",
                    teacher = "",
                    dayOfWeek = 1,
                    startSection = 1,
                    endSection = 2,
                    startWeek = 1,
                    endWeek = 20,
                    weekType = Course.WEEK_TYPE_ALL,
                    colorRes = 0L,
                ),
            ),
            routines = routines,
        )
    )

    private fun JsonPrimitive.text(): String = content

    @Test
    fun `作息方案按字段对象写入分享包，特殊课程随作息一起透传`() {
        val json = payloadWith(listOf(routine.toJsonMap()))

        // data class 直接交给编码器会被写成 "TimeRoutine(...)"，服务端会整批丢掉
        assertFalse(json.contains("TimeRoutine("))

        val root = parseJsonObject(json)
        val first = root["routines"]!!.jsonArray[0].jsonObject
        assertEquals("冬季作息", (first["name"] as JsonPrimitive).text())

        val blocks = first["specialBlocks"]!!.jsonArray
        assertEquals(1, blocks.size)
        val block = blocks[0].jsonObject
        assertEquals("早读", (block["name"] as JsonPrimitive).text())
        assertTrue(block.containsKey("startTime"))

        val items = block["items"]!!.jsonArray
        val item = items[0].jsonObject
        assertEquals("英语早读", (item["name"] as JsonPrimitive).text())
        assertEquals(1, (item["startDay"] as JsonPrimitive).text().toInt())
        assertEquals(3, (item["endDay"] as JsonPrimitive).text().toInt())
    }

    @Test
    fun `没有特殊课程时不写该字段，旧导入方看到的载荷不变`() {
        val json = payloadWith(listOf(TimeRoutine(id = 1, name = "单作息").toJsonMap()))

        assertFalse(json.contains("\"specialBlocks\""))
        assertTrue(json.contains("\"routines\""))
    }
}
