package com.haooz.chedule.ui.activities.campus

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import com.haooz.chedule.data.campus.CampusPackParser
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class CampusLoginFormTest {
    private val json = """
        {"protocol_version":2,"id":"sample","version":"1.0.0",
         "fields":[{"key":"xh","label":"学号"},{"key":"pwd","label":"密码","kind":"secret"}],
         "capabilities":[{"id":"timetable","kind":"timetable","once":true,
          "request":{"url":"'https://example.test/'"},"rows":"body","term":"'term'","maxSections":"12",
          "row":{"name":"row","code":"''","sections":"[1,2]","day":"1","weeks":"[1]"}}]}
    """.trimIndent()

    @Test
    fun refreshKeepsInputAndUsesTheSameDraftForValidation() {
        val recomposer = Recomposer(EmptyCoroutineContext)
        val composition = Composition(object : AbstractApplier<Unit>(Unit) {
            override fun insertTopDown(index: Int, instance: Unit) = Unit
            override fun insertBottomUp(index: Int, instance: Unit) = Unit
            override fun remove(index: Int, count: Int) = Unit
            override fun move(from: Int, to: Int, count: Int) = Unit
            override fun onClear() = Unit
        }, recomposer)
        try {
            fun render(data: String = json, debug: Boolean = false): CampusLoginForm {
                val pack = CampusPackParser.parsePack(data)
                lateinit var current: CampusLoginForm
                composition.setContent {
                    current = rememberCampusLoginForm(pack, debug) { emptyMap() }
                }
                return current
            }
            val pack = CampusPackParser.parsePack(json)
            val first = render()
            val input = first.draft
            input["xh"] = "  student  "
            val refreshed = render()
            assertSame(first, refreshed)
            assertEquals("  student  ", refreshed.draft["xh"])
            // 模拟 Android 保留第一次创建输入框时绑定的监听器。
            input["xh"] = "student2"
            input["pwd"] = " demo. "
            val values = refreshed.resolve(pack)
            assertEquals("student2", values["xh"])
            assertEquals(" demo. ", values["pwd"])
            refreshed.reset(pack, values)
            assertEquals("", input["pwd"])
            assertEquals(values, refreshed.resolve(pack))
            input["xh"] = " "
            assertFailsWith<IllegalArgumentException> { refreshed.resolve(pack) }
            val debug = render(debug = true)
            assertNotSame(first, debug)
            assertEquals("", debug.draft["pwd"])
            debug.draft["xh"] = "debug"
            val normal = render()
            assertEquals("", normal.draft["xh"])
            normal.draft["xh"] = "first"
            val other = render(json.replace("sample", "second"))
            assertEquals("", other.draft["xh"])
            other.draft["xh"] = "second"
            assertEquals("", render(json.replace("sample", "second").replace("1.0.0", "1.1.0")).draft["xh"])
        } finally {
            composition.dispose()
            recomposer.cancel()
        }
    }
}
