package com.haooz.chedule.ui.activities.campus

import com.haooz.chedule.data.campus.CampusExpr
import com.haooz.chedule.data.campus.CampusLocalizedText
import com.haooz.chedule.data.campus.CampusQueryOption
import com.haooz.chedule.data.campus.CampusQueryOptionSource
import com.haooz.chedule.data.campus.CampusQueryParam
import com.haooz.chedule.data.campus.CampusQueryWidget
import com.haooz.chedule.data.campus.CampusRecord
import com.haooz.chedule.data.campus.CampusRequestSpec
import com.haooz.chedule.data.campus.CampusTimeSlot
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CampusQueryFormTest {
    private val today = LocalDate(2026, 12, 27)
    private val label = CampusLocalizedText(mapOf("zh-CN" to "示例"))
    private fun option(value: String, vararg conditions: Pair<String, String>) =
        CampusQueryOption(value, label, conditions.toMap())

    @Test
    fun changingDialogResetsDownstreamValuesRegardlessOfDisplayOrder() {
        val campus = CampusQueryParam("campus", label, widget = CampusQueryWidget.DIALOG,
            options = listOf(option("A"), option("B")))
        val hall = CampusQueryParam("hall", label, widget = CampusQueryWidget.DROPDOWN,
            options = listOf(option("1", "campus" to "A"), option("2", "campus" to "B")))
        val floor = CampusQueryParam("floor", label, widget = CampusQueryWidget.DIALOG,
            options = listOf(option("3", "hall" to "1"), option("4", "hall" to "2")))
        val form = CampusQueryForm(listOf(floor, hall, campus), today)
        assertEquals("3", form[floor])
        form.change(campus, "B")
        assertEquals(mapOf("campus" to "B", "hall" to "2", "floor" to "4"), form.submission())
        assertFailsWith<IllegalArgumentException> {
            CampusQueryForm(listOf(hall, campus.copy(options = listOf(option("A", "hall" to "1")))), today)
        }
    }

    @Test
    fun dynamicOptionsResetOnChangeAndPreserveStaticChoices() {
        val campus = CampusQueryParam("campus", label, defaultValue = "1")
        val source = CampusQueryOptionSource(
            request = CampusRequestSpec(
                method = "GET", url = CampusExpr.parse("'https://example.invalid'"), contentType = "",
                vars = emptyList(), body = emptyList(), headers = emptyList(),
            ),
            dependsOn = listOf("campus"),
            rows = CampusExpr.parse("body"),
            value = CampusExpr.parse("row"),
            label = CampusExpr.parse("row"),
        )
        val hall = CampusQueryParam("hall", label, required = false, widget = CampusQueryWidget.DROPDOWN,
            options = listOf(option("")), optionsSource = source)
        val form = CampusQueryForm(listOf(hall, campus), today)
        form.loaded(hall, listOf(option(""), option("A")))
        assertEquals(listOf("", "A"), form.options(hall).map { it.value })
        form.change(hall, "A")
        form.change(campus, "2")
        assertEquals("", form[hall])
        assertEquals(listOf(""), form.options(hall).map { it.value })
    }

    @Test
    fun dateAndPeriodSubmissionUseLocalDayAndOverlappingSlots() {
        val date = CampusQueryParam("date", label, widget = CampusQueryWidget.DATE)
        val period = CampusQueryParam("period", label, widget = CampusQueryWidget.TIME)
        val form = CampusQueryForm(listOf(date, period), today)
        form.slots = listOf(CampusTimeSlot(1, "08:00", "08:45"), CampusTimeSlot(2, "08:50", "09:35"))
        form.change(period, "08:44-08:51")
        assertEquals(mapOf("date" to "2026-12-27", "period" to "1-2"), form.submission())
        assertNull(campusCustomTimeToPeriodRange("08:45-08:50", form.slots))
        assertEquals("2-2", campusCustomTimeToPeriodRange("08:45-09:00", form.slots))
        assertNull(campusCustomTimeToPeriodRange("09:00-08:00", form.slots))
    }

    @Test
    fun roomsStaySeparateAcrossCampusesAndSortFloorsNumerically() {
        fun room(campus: String, floor: String) = CampusRecord("101", emptyList(),
            mapOf("campus" to campus, "building" to "A", "floor" to floor))
        val rooms = listOf(room("B", "10"), room("B", "2"), room("C", "2"))
        val groups = checkNotNull(campusRoomBuildingGroups(rooms))
        assertEquals(listOf("B · A", "C · A"), groups.map { it.label })
        assertEquals(listOf("2", "10"), groups.first().floors.map { it.records.single().fields["floor"] })
        assertNull(campusRoomBuildingGroups(rooms + room("C", "")))
    }
}
