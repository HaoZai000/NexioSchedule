package com.haooz.chedule.data.campus

import com.haooz.chedule.data.util.jsonToPlainValue
import com.haooz.chedule.data.util.parseJsonObject
import java.io.File
import org.junit.Assume.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 使用仓库的合成输入，直接求值对应 Kotlin 规格，避免两端维护不同样例。 */
class CampusCasesTest {
    private fun matches(expected: Any?, actual: Any?, path: String) {
        when (expected) {
            is Map<*, *> -> {
                check(actual is Map<*, *>)
                for ((key, value) in expected) {
                    check(key in actual) { "$path missing $key" }
                    matches(value, actual[key], "$path/$key")
                }
            }
            is List<*> -> {
                check(actual is List<*>)
                assertEquals(expected.size, actual.size, path)
                expected.forEachIndexed { i, v -> matches(v, actual[i], "$path/$i") }
            }
            is Number -> {
                check(actual is Number) { path }
                assertEquals(expected.toDouble(), actual.toDouble(), path)
            }
            else -> assertEquals(expected, actual, path)
        }
    }

    @Test
    fun sharedExpressions() {
        val root = System.getenv("CAMPUS_PACKS_DIR")
        assumeTrue(root != null)
        val file = File(checkNotNull(root), "examples/expressions.json")
        val examples = jsonToPlainValue(parseJsonObject(file.readText())) as Map<*, *>
        for (case in examples["cases"] as List<*>) {
            require(case is Map<*, *>)
            val expr = case["expr"] as String
            val env = (case["input"] as? Map<*, *>).orEmpty().entries.associate { it.key as String to it.value }
            matches(case["expect"], CampusExpr.parse(expr).eval(env), expr)
        }
    }

    @Test
    fun repositoryCases() {
        val rootPath = System.getenv("CAMPUS_PACKS_DIR")
        assumeTrue(rootPath != null)
        val root = File(checkNotNull(rootPath))
        val catalogue = CampusPackParser.parseCatalogue(root.resolve("index.json").readText())
        val cases = root.resolve("cases").walkTopDown().filter { it.extension == "json" }.toList()
        assertTrue(cases.isNotEmpty())
        for (case in cases) {
            val test = jsonToPlainValue(parseJsonObject(case.readText())) as Map<*, *>
            val targets = test["packs"] as? List<*> ?: listOf(case.parentFile.name)
            for (id in targets) {
                require(id is String && CampusPackParser.isValidId(id))
                val base = CampusPackParser.parsePack(root.resolve("packs/$id/standard.json").readText()) { catalogue }
                val capability = test["capability"] as String
                val extension = if (test["package"] == "extension")
                    CampusExtension.parse(base, root.resolve("packs/$id/extension.json").readText()) else null
                val pack = if (extension == null) base else checkNotNull(extension.profileFor(capability)).pack
                val spec = checkNotNull(pack.capability(capability))
                val env = mutableMapOf<String, Any?>()
                for (part in listOf("input", "context")) {
                    (test[part] as? Map<*, *>)?.forEach { (k, v) -> env[k as String] = v }
                }
                if (extension != null) {
                    val query = (env["query"] as? Map<*, *>).orEmpty()
                    require(spec is CampusRecordsSpec)
                    env["query"] = spec.queryValues(query.entries.associate { it.key as String to it.value as String })
                }
                val label = "$id/" + case.name
                fun eval(expr: CampusExpr, scope: Map<String, Any?> = env) = expr.eval(scope, pack.defs, pack.captchaModels)
                if (test["stage"] == "check") {
                    matches(test["expect"], eval(checkNotNull(spec.check)), label)
                    continue
                }
                require(test["stage"] == "rows")
                if (extension != null) spec.check?.let { assertEquals(true, eval(it), label) }
                val items = when (spec) {
                    is CampusTimetableSpec -> {
                        val rows = spec.rows?.let { expr ->
                            val raw = eval(expr)
                            val flat = if (raw == null && env["body"] == null && !spec.once) emptyList<Any?>()
                                else raw as List<*>
                            flat.map { null to it }
                        } ?: spec.days.flatMapIndexed { i, key ->
                            val bucket = (env["body"] as Map<*, *>)[key] as? List<*>
                            bucket.orEmpty().map { (i + 1L) to it }
                        }
                        val r = spec.row
                        val expressions = mapOf(
                            "name" to r.name, "code" to r.code, "group" to r.group, "teacher" to r.teacher,
                            "room" to r.room, "day" to r.day, "weeks" to r.weeks, "sections" to r.sections,
                            "note" to r.note, "startTime" to r.startTime, "endTime" to r.endTime,
                        )
                        rows.map { (day, row) ->
                            val scope = (if (spec.once) env - "week" else env) + ("row" to row)
                            expressions.mapValues { (_, expr) -> expr?.let { eval(it, scope) } }.toMutableMap().apply {
                                if (day != null) put("day", day)
                            }
                        }
                    }
                    is CampusRecordsSpec -> (eval(spec.rows) as List<*>).map { row ->
                        val scope = env + ("row" to row)
                        val fields = spec.columns.associate { it.key to toText(eval(it.expr, scope)).trim() }
                            .filter { it.key.isNotEmpty() && it.value.isNotEmpty() }
                        mapOf("title" to toText(eval(spec.rowTitle, scope)).trim(), "fields" to fields)
                    }
                }
                matches(test["expect"], mapOf("count" to items.size.toLong(), "items" to items), label)
            }
        }
    }
}
