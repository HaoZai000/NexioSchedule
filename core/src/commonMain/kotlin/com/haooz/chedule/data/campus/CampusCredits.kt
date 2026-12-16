package com.haooz.chedule.data.campus

import kotlin.math.abs

/**
 * 成绩记录（grades 能力）的学分/成绩提取与汇总。
 * 优先读 columns[].key 提供的 credits / score，缺失时回退到详情行里的中文/英文列名。
 */
object CampusCredits {
    data class Summary(
        val earned: Double,
        val total: Double,
        val passedCount: Int,
        val failedCount: Int,
        val courseCount: Int,
    )

    fun summarize(records: List<CampusRecord>): Summary {
        var earned = 0.0
        var total = 0.0
        var passed = 0
        var failed = 0
        for (record in records) {
            val credits = creditsOf(record)
            val score = scoreOf(record)
            if (credits != null) total += credits
            when {
                isFailed(score) -> failed++
                else -> {
                    if (score.isNotBlank()) passed++
                    if (credits != null) earned += credits
                }
            }
        }
        return Summary(earned, total, passed, failed, records.size)
    }

    fun creditsOf(record: CampusRecord): Double? {
        val raw = field(record, "credits", listOf("学分", "Credits", "Credit"))
        return raw.replace(",", "").trim().toDoubleOrNull()?.takeIf { it >= 0 }
    }

    fun scoreOf(record: CampusRecord): String =
        field(record, "score", listOf("成绩", "Score", "Grade"))

    fun isFailed(score: String): Boolean {
        val text = score.trim()
        if (text.isEmpty()) return false
        val numeric = text.toDoubleOrNull()
        if (numeric != null) return numeric < 60.0
        val upper = text.uppercase()
        if (upper.contains("不及格") || upper.contains("未通过") || upper.contains("FAIL")) return true
        return false
    }

    /** 对外展示统一保留最多两位小数并去掉多余的 .0。 */
    fun formatCredit(value: Double): String {
        val rounded = (value * 100).toLong() / 100.0
        return if (abs(rounded - rounded.toLong()) < 1e-9) rounded.toLong().toString() else rounded.toString()
    }

    private fun field(record: CampusRecord, key: String, labels: List<String>): String {
        record.fields[key]?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        for (label in labels) {
            val detail = record.details.firstOrNull { it.startsWith("$label ") } ?: continue
            val value = detail.removePrefix("$label ").trim()
            if (value.isNotEmpty()) return value
        }
        return ""
    }
}
