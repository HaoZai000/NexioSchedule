package com.haooz.chedule.i18n

/**
 * 五语言字符串：在原来的中英原文旁边直接写繁台、繁港、日文，随 [AppLanguage] 切换取值。
 * 组合内读取跟踪快照状态，语言切换自动重组；非 Composable 上下文按调用时刻取值。
 * 占位符按顺序替换 %s/%d，支持 %1$s 位置索引与 %% 转义；[enSingular] 非空时英文按第一个数字参数取单复数。
 */
class L10n(
    private val zh: String,
    private val en: String,
    private val zhTw: String = zh,
    private val zhHk: String = zh,
    private val ja: String = en,
    private val enSingular: String? = null,
) {

    /** 值是否为本条目的某一语言原文（默认名匹配等基础设施用）。 */
    internal fun matchesRaw(text: String): Boolean =
        text == zh || text == en || text == zhTw || text == zhHk || text == ja ||
            (enSingular != null && text == enSingular)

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

    private fun selectTemplate(args: Array<out Any?>): String = when (AppLanguage.resolved) {
        AppLang.ZH -> zh
        AppLang.ZH_TW -> zhTw
        AppLang.ZH_HK -> zhHk
        AppLang.JA -> ja
        AppLang.EN -> {
            if (enSingular != null) {
                val count = args.firstOrNull { it is Number } as? Number
                if (count != null && count.toLong() == 1L) return enSingular
            }
            en
        }
    }
}

/** 创建五语言字符串，见 [L10n]。 */
fun L(
    zh: String,
    en: String,
    zhTw: String = zh,
    zhHk: String = zh,
    ja: String = en,
): L10n = L10n(zh, en, zhTw, zhHk, ja)

/** 英文按数量取单/复数：[enOne] 用于 1，[enOther] 用于其余（含 0）。 */
fun Lp(
    zh: String,
    enOne: String,
    enOther: String,
    zhTw: String = zh,
    zhHk: String = zh,
    ja: String = enOther,
): L10n = L10n(zh, enOther, zhTw, zhHk, ja, enOne)

/**
 * 存储的默认名称 → 显示文本：值与 [defaults] 中任一默认名的原文/译文一致
 * （即用户从未自定义）时随当前语言显示默认名；自定义过则原样返回。
 */
fun String.orDefaultName(vararg defaults: L10n): String =
    defaults.firstOrNull { it.matchesRaw(this) }?.invoke() ?: this
