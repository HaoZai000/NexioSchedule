package com.haooz.chedule.data.campus

import com.haooz.chedule.data.util.parseJsonObject
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CampusQueryTest {
    private fun params(text: String) = parseJsonObject("""{"parameters":[$text]}""").queryParameters()

    @Test
    fun defaultsAndTypesAreCheckedAtParseTime() {
        val date = params("""{"key":"date","label":"日期","widget":"date"}""").single()
        assertEquals("2027-01-01", date.initialValue(LocalDate(2027, 1, 1)))
        val invalid = listOf(
            """"required":1""",
            """"widget":"date","default":"2027-02-29"""",
            """"widget":"time","default":"08:00-09:00"""",
            """"widget":"range","min":1,"max":8,"default":"7-2"""",
            """"widget":"dropdown","options":[{"value":"1","label":"A","when":{"room":"1"}}]""",
        )
        for (fields in invalid) {
            assertFailsWith<IllegalArgumentException>(fields) {
                params("""{"key":"room","label":"教室",$fields}""")
            }
        }
    }

    @Test
    fun slotMappingAcceptsCompactClocksAndSkipsInvalidPeriods() {
        val slots = parseTimeSlots(listOf(
            mapOf("number" to 2, "start" to 930, "end" to "1015"),
            mapOf("number" to 3, "start" to "1100", "end" to "1055"),
            mapOf("number" to 1, "start" to "8:00", "end" to "08:45"),
        ))
        assertEquals(listOf("08:00-08:45", "09:30-10:15"), slots.map { it.range })
    }
}
