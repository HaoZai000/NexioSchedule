package com.haooz.chedule.i18n

/**
 * 双语字符串：创建时给出中英文案，[invoke] 按当前语言取值。
 * 组合内读取跟踪 [AppLanguage] 快照，语言切换后自动重组；非 Composable 上下文按调用时刻的语言取值。
 * 占位符按顺序替换 %s/%d，支持 %1$s 位置索引与 %% 转义；[enSingular] 非空时英文按第一个数字参数取单复数。
 */
class L10n(
    private val zh: String,
    private val en: String,
    private val enSingular: String? = null
) {

    /** 值是否为本条目的某一语言原文（默认名匹配等基础设施用） */
    internal fun matchesRaw(text: String): Boolean =
        text == zh || text == en || (enSingular != null && text == enSingular)

    /** 指定语言取原文：轮播/预览需要在同一屏同时展示中英文时用。 */
    internal fun raw(isZh: Boolean): String = if (isZh) zh else en

    operator fun invoke(vararg args: Any?): String {
        val template = selectTemplate(args)
        if (args.isEmpty() && !template.contains("%%")) return template
        val sb = StringBuilder(template.length + 24)
        var seqIndex = 0
        var i = 0
        while (i < template.length) {
            val c = template[i]
            if (c == '%' && i + 1 < template.length) {
                val next = template[i + 1]
                when {
                    next == '%' -> {
                        sb.append('%')
                        i += 2
                    }
                    (next == 's' || next == 'd') && seqIndex < args.size -> {
                        sb.append(args[seqIndex++]?.toString() ?: "")
                        i += 2
                    }
                    next in '1'..'9' && i + 3 < template.length && template[i + 2] == '$' &&
                        (template[i + 3] == 's' || template[i + 3] == 'd') -> {
                        val pos = next - '1'
                        if (pos < args.size) sb.append(args[pos]?.toString() ?: "")
                        i += 4
                    }
                    else -> {
                        sb.append(c)
                        i++
                    }
                }
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun selectTemplate(args: Array<out Any?>): String {
        if (AppLanguage.isZh) return zh
        if (enSingular != null) {
            val count = args.firstOrNull { it is Number } as? Number
            if (count != null && count.toLong() == 1L) return enSingular
        }
        return en
    }
}

/** 创建双语字符串，见 [L10n]。 */
fun L(zh: String, en: String): L10n = L10n(zh, en)

/** 英文按数量取单/复数：[enOne] 用于 1，[enOther] 用于其余（含 0）。 */
fun Lp(zh: String, enOne: String, enOther: String): L10n = L10n(zh, enOther, enOne)

/**
 * 存储的默认名称 → 显示文本：值与 [defaults] 中任一默认名的中/英文原文一致
 * （即用户从未自定义）时随当前语言显示默认名；自定义过则原样返回。
 * 仅做显示映射，不回写存储——同一份数据切回原语言仍显示原默认名。
 */
fun String.orDefaultName(vararg defaults: L10n): String =
    defaults.firstOrNull { it.matchesRaw(this) }?.invoke() ?: this
