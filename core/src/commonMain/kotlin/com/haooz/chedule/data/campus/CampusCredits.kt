package com.haooz.chedule.data.campus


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


    data class RequirementProgress(
        val title: String,
        val group: String,
        val required: Double,
        val earned: Double,
    ) {
        val remaining: Double get() = (required - earned).coerceAtLeast(0.0)
    }

    /**
     * 把学分要求（credits 能力）与成绩记录（grades 能力）对照，算出每项已修与剩余学分。
     *
     * 语义键约定（功能包 columns[].key）：
     * - 要求记录：`required` 要求学分、`group` 要求分组（可省略）、`match` 指定与成绩哪一列匹配
     *   （`type` / `category` / `title`，可省略；省略时含「公选」按 `category`，其余按 `type`）。
     *   `done` 为培养方案或分组级汇总已修学分（可省略）。
     * - 成绩记录：`credits` 学分、`score` 成绩、`type` 课程类别、`category` 课程归属。
     *
     * `done` 与成绩匹配的关系：成绩表能按 `match` 匹配出有效学分时以成绩汇总为准；
     * 该记录是总学分/培养方案级别汇总（未声明 `match`）或成绩表匹配不到有效结果时，
     * 采用接口返回的 `done`，避免 grades 非空却把它覆盖成 0。
     */
    fun requirements(requirementRecords: List<CampusRecord>, gradeRecords: List<CampusRecord>): List<RequirementProgress> {
        return requirementRecords.mapNotNull { record ->
            val required = record.value("required", listOf("要求学分", "Required")).replace(",", "").trim().toDoubleOrNull()
                ?: return@mapNotNull null
            val group = record.value("group", listOf("类别", "Group")).ifBlank { "毕业学分要求" }
            val explicitMatch = record.fields["match"].orEmpty().trim()
            val matchField = explicitMatch.ifEmpty { if (group.contains("公选")) "category" else "type" }
            val title = record.title.trim()
            var matchedGradeCredits = 0.0
            var matchedAny = false
            for (grade in gradeRecords) {
                val matched = when (matchField) {
                    "title" -> grade.title.trim() == title
                    else -> grade.fields[matchField]?.trim() == title
                }
                if (!matched || isFailed(scoreOf(grade))) continue
                val gradeCredits = creditsOf(grade) ?: continue
                matchedAny = true
                matchedGradeCredits += gradeCredits
            }
            val explicitDone = parseDone(record)
            val earned = when {
                explicitDone == null -> matchedGradeCredits
                explicitMatch.isEmpty() || !matchedAny -> explicitDone
                else -> matchedGradeCredits
            }
            RequirementProgress(title, group, required, earned)
        }
    }

    private fun parseDone(record: CampusRecord): Double? {
        val raw = record.value("done", listOf("已修学分", "实修学分", "Done"))
        return raw.replace(",", "").trim().toDoubleOrNull()?.takeIf { it >= 0.0 }
    }

    /**
     * 总览应展示的主要要求项：优先「毕业学分要求」，其次「公选课学分要求」；
     * 其他学校的自定义分组无可识别名称时取第一项所在分组。
     */
    fun primary(progress: List<RequirementProgress>): List<RequirementProgress> {
        if (progress.isEmpty()) return emptyList()
        progress.filter { it.group == "毕业学分要求" }.takeIf { it.isNotEmpty() }?.let { return it }
        progress.filter { it.group == "公选课学分要求" }.takeIf { it.isNotEmpty() }?.let { return it }
        val firstGroup = progress.first().group
        return progress.filter { it.group == firstGroup }
    }

    fun creditsOf(record: CampusRecord): Double? {
        val raw = record.value("credits", listOf("学分", "Credits", "Credit"))
        return raw.replace(",", "").trim().toDoubleOrNull()?.takeIf { it >= 0 }
    }

    fun scoreOf(record: CampusRecord): String =
        record.value("score", listOf("成绩", "Score", "Grade"))

    fun isFailed(score: String): Boolean {
        val text = formatScore(score)
        if (text.isEmpty()) return false
        val numeric = text.toDoubleOrNull()
        if (numeric != null) return numeric < 60.0
        val upper = text.uppercase()
        if (upper.contains("不及格") || upper.contains("未通过") || upper.contains("FAIL")) return true
        return false
    }

    /**
     * 成绩对外展示与判定统一保留最多两位小数，超出部分按四舍五入进位，并去掉多余的 .0。
     * 用十进制字符串进位而不是 Double 乘除，避免 60.945 这类边界值因浮点误差舍错方向。
     */
    fun formatScore(raw: String): String {
        val text = raw.trim()
        if (text.isEmpty()) return text
        var sign = ""
        var body = text
        if (body.startsWith("-") || body.startsWith("+")) {
            sign = if (body.startsWith("-")) "-" else ""
            body = body.substring(1)
        }
        val dot = body.indexOf('.')
        val intRaw = if (dot >= 0) body.substring(0, dot) else body
        val fracRaw = if (dot >= 0) body.substring(dot + 1) else ""
        if (intRaw.isEmpty() || !intRaw.all { it.isDigit() } || !fracRaw.all { it.isDigit() } || (dot >= 0 && fracRaw.isEmpty())) {
            return text
        }
        val intPart = intRaw.trimStart('0').ifEmpty { "0" }
        if (fracRaw.length <= 2) return assembleScore(sign, intPart, fracRaw.trimEnd('0'))
        val kept = fracRaw.take(2).toMutableList()
        var intDigits = intPart
        if (fracRaw[2] >= '5') {
            var index = kept.size - 1
            var carry = true
            while (index >= 0 && carry) {
                if (kept[index] == '9') {
                    kept[index] = '0'
                    index--
                } else {
                    kept[index] = kept[index] + 1
                    carry = false
                }
            }
            if (carry) intDigits = incrementDigits(intDigits)
        }
        return assembleScore(sign, intDigits, kept.joinToString("").trimEnd('0'))
    }

    /** 记录详情里的「成绩 60.948」等文本同样按成绩规则格式化。 */
    fun formatDetail(detail: String): String {
        val space = detail.indexOf(' ')
        if (space <= 0) return detail
        val label = detail.substring(0, space)
        val lower = label.lowercase()
        val isScore = label.contains("成绩") || label.contains("成績") || lower == "score" || lower == "grade"
        if (!isScore) return detail
        return label + " " + formatScore(detail.substring(space + 1))
    }

    private fun assembleScore(sign: String, intPart: String, frac: String): String {
        val unsigned = intPart + if (frac.isEmpty()) "" else ".$frac"
        val negative = sign == "-" && unsigned != "0"
        return (if (negative) "-" else "") + unsigned
    }

    private fun incrementDigits(digits: String): String {
        val chars = digits.toCharArray()
        var index = chars.size - 1
        while (index >= 0) {
            if (chars[index] == '9') {
                chars[index] = '0'
                index--
            } else {
                chars[index] = chars[index] + 1
                return chars.concatToString()
            }
        }
        return "1" + chars.concatToString()
    }

    /** 对外展示统一保留最多两位小数并去掉多余的 .0。 */
    fun formatCredit(value: Double): String = formatScore(value.toString())
}
