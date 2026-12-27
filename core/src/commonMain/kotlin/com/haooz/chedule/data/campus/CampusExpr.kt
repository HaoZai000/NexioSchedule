package com.haooz.chedule.data.campus

import com.haooz.chedule.data.model.CampusTerm
import com.haooz.chedule.data.util.plusDays
import kotlinx.datetime.LocalDate

/**
 * 功能包表达式：一套只做纯计算的小型表达式求值器，供云端下发的包清单描述
 * 请求参数如何构造、响应字段如何提取。应用只实现通用函数，不包含任何教务系统专属逻辑。
 *
 * 语法（JS 子集）：
 * - 字面量：字符串、数字、true/false/null、数组 `[a, b]`
 * - 运算符：`+ - * / % == != < <= > >= && || !`、三元 `? :`
 * - 变量与索引：`x`、`obj["key"]`、`list[i]`、`s[i]`
 * - 函数：`fn(a, b) { ... }`，支持 `let x = ...;` 与 `{ 语句; 表达式 }`
 * - 内置通用函数见 [CampusBuiltins]
 *
 * 求值带步数/深度上限，包里的表达式无法死循环或无限递归。
 */
class CampusExpr private constructor(
    private val source: String,
    private val root: CampusNode,
) {
    internal val rootNode: CampusNode get() = root

    fun eval(
        env: Map<String, Any?>,
        defs: Map<String, CampusExpr> = emptyMap(),
        captchaModels: Map<String, CampusCaptchaModel> = emptyMap(),
    ): Any? = CampusEvaluator(defs, captchaModels).eval(root, env)

    override fun toString(): String = source

    companion object {
        fun parse(source: String): CampusExpr {
            val parser = CampusExprParser(source)
            val root = parser.parseExpression()
            parser.expectEnd()
            return CampusExpr(source, root)
        }
    }
}

internal class CampusEvalException(message: String) : Exception(message)

internal fun interface CampusCallable {
    fun call(args: List<Any?>): Any?
}

internal sealed interface CampusNode

internal data class LiteralNode(val value: Any?) : CampusNode
internal data class IdentNode(val name: String) : CampusNode
internal data class ArrayNode(val items: List<CampusNode>) : CampusNode
internal data class LambdaNode(val params: List<String>, val body: CampusNode) : CampusNode
internal data class IndexNode(val target: CampusNode, val index: CampusNode) : CampusNode
internal data class CallNode(val callee: CampusNode, val args: List<CampusNode>) : CampusNode
internal data class UnaryNode(val op: String, val operand: CampusNode) : CampusNode
internal data class BinaryNode(val op: String, val left: CampusNode, val right: CampusNode) : CampusNode
internal data class TernaryNode(val cond: CampusNode, val ifTrue: CampusNode, val ifFalse: CampusNode) : CampusNode
internal data class LetNode(val name: String, val value: CampusNode, val body: CampusNode) : CampusNode
internal data class BlockNode(val statements: List<CampusNode>) : CampusNode
internal data class ObjectNode(val entries: List<Pair<String, CampusNode>>) : CampusNode

// ── 词法 ──

private class CampusExprParser(private val source: String) {
    private var pos = 0

    fun parseExpression(): CampusNode {
        skipSpace()
        if (matchWord("let")) {
            val name = readIdentifier()
            expectChar('=')
            val value = parseExpression()
            expectChar(';')
            val body = parseExpression()
            return LetNode(name, value, body)
        }
        return parseTernary()
    }

    private fun parseTernary(): CampusNode {
        val cond = parseOr()
        skipSpace()
        if (peekChar() == '?') {
            pos++
            val ifTrue = parseExpression()
            expectChar(':')
            val ifFalse = parseExpression()
            return TernaryNode(cond, ifTrue, ifFalse)
        }
        return cond
    }

    private fun parseOr(): CampusNode {
        var left = parseAnd()
        while (true) {
            skipSpace()
            if (readOperator("||")) left = BinaryNode("||", left, parseAnd()) else return left
        }
    }

    private fun parseAnd(): CampusNode {
        var left = parseEquality()
        while (true) {
            skipSpace()
            if (readOperator("&&")) left = BinaryNode("&&", left, parseEquality()) else return left
        }
    }

    private fun parseEquality(): CampusNode {
        var left = parseRelational()
        while (true) {
            skipSpace()
            val op = when {
                readOperator("==") -> "=="
                readOperator("!=") -> "!="
                else -> return left
            }
            left = BinaryNode(op, left, parseRelational())
        }
    }

    private fun parseRelational(): CampusNode {
        var left = parseAdditive()
        while (true) {
            skipSpace()
            val op = when {
                readOperator("<=") -> "<="
                readOperator(">=") -> ">="
                readOperator("<") -> "<"
                readOperator(">") -> ">"
                else -> return left
            }
            left = BinaryNode(op, left, parseAdditive())
        }
    }

    private fun parseAdditive(): CampusNode {
        var left = parseMultiplicative()
        while (true) {
            skipSpace()
            val op = when {
                readOperator("+") -> "+"
                readOperator("-") -> "-"
                else -> return left
            }
            left = BinaryNode(op, left, parseMultiplicative())
        }
    }

    private fun parseMultiplicative(): CampusNode {
        var left = parseUnary()
        while (true) {
            skipSpace()
            val op = when {
                readOperator("*") -> "*"
                readOperator("/") -> "/"
                readOperator("%") -> "%"
                else -> return left
            }
            left = BinaryNode(op, left, parseUnary())
        }
    }

    private fun parseUnary(): CampusNode {
        skipSpace()
        if (peekChar() == '!' && !source.startsWith("!=", pos)) {
            pos++
            return UnaryNode("!", parseUnary())
        }
        if (peekChar() == '-' && !source.startsWith("->", pos)) {
            pos++
            return UnaryNode("-", parseUnary())
        }
        return parsePostfix()
    }

    private fun parsePostfix(): CampusNode {
        var node = parsePrimary()
        while (true) {
            skipSpace()
            when (peekChar()) {
                '[' -> {
                    pos++
                    val index = parseExpression()
                    expectChar(']')
                    node = IndexNode(node, index)
                }
                '(' -> {
                    val args = mutableListOf<CampusNode>()
                    pos++
                    skipSpace()
                    if (peekChar() != ')') {
                        while (true) {
                            args += parseExpression()
                            skipSpace()
                            if (peekChar() == ',') { pos++; continue }
                            break
                        }
                    }
                    expectChar(')')
                    node = CallNode(node, args)
                }
                else -> return node
            }
        }
    }

    /** 判断 `{ key: value, ... }` 是对象字面量而不是语句块。 */
    private fun looksLikeObjectLiteral(): Boolean {
        val saved = pos
        try {
            pos++ // {
            skipSpace()
            if (peekChar() == '}') return false
            if (peekChar() == '"' || peekChar() == '\'') readString() else {
                val first = peekChar()
                if (!(first.isLetter() || first == '_')) return false
                while (pos < source.length && (source[pos].isLetterOrDigit() || source[pos] == '_')) pos++
            }
            skipSpace()
            return peekChar() == ':'
        } catch (_: Exception) {
            return false
        } finally {
            pos = saved
        }
    }

    private fun parsePrimary(): CampusNode {
        skipSpace()
        when (peekChar()) {
            '{' -> {
                if (looksLikeObjectLiteral()) {
                    pos++
                    val entries = mutableListOf<Pair<String, CampusNode>>()
                    while (true) {
                        skipSpace()
                        if (peekChar() == '}') { pos++; break }
                        val key = if (peekChar() == '"' || peekChar() == '\'') readString() else readIdentifier()
                        skipSpace()
                        expectChar(':')
                        val value = parseExpression()
                        entries += key to value
                        skipSpace()
                        when (peekChar()) {
                            ',' -> pos++
                            '}' -> { pos++; break }
                            else -> throw CampusEvalException("对象字面量缺少 , 或 }：$source")
                        }
                    }
                    return ObjectNode(entries)
                }
                pos++
                val statements = mutableListOf<CampusNode>()
                while (true) {
                    skipSpace()
                    if (peekChar() == '}') { pos++; break }
                    statements += parseExpression()
                    skipSpace()
                    when (peekChar()) {
                        ';' -> pos++
                        '}' -> { pos++; break }
                        else -> throw CampusEvalException("表达式块缺少 ; 或 }：$source")
                    }
                }
                require(statements.isNotEmpty()) { "空表达式块" }
                return BlockNode(statements)
            }
            '[' -> {
                pos++
                val items = mutableListOf<CampusNode>()
                skipSpace()
                if (peekChar() != ']') {
                    while (true) {
                        items += parseExpression()
                        skipSpace()
                        if (peekChar() == ',') { pos++; continue }
                        break
                    }
                }
                expectChar(']')
                return ArrayNode(items)
            }
            '(' -> {
                pos++
                val inner = parseExpression()
                expectChar(')')
                return inner
            }
            '"', '\'' -> return LiteralNode(readString())
        }
        if (peekChar().isDigit()) return LiteralNode(readNumber())
        if (peekChar().isLetter() || peekChar() == '_') {
            return when (val word = readIdentifier()) {
                "true" -> LiteralNode(true)
                "false" -> LiteralNode(false)
                "null" -> LiteralNode(null)
                "fn" -> {
                    expectChar('(')
                    val params = mutableListOf<String>()
                    skipSpace()
                    if (peekChar() != ')') {
                        while (true) {
                            params += readIdentifier()
                            skipSpace()
                            if (peekChar() == ',') { pos++; continue }
                            break
                        }
                    }
                    expectChar(')')
                    LambdaNode(params, parseExpression())
                }
                else -> IdentNode(word)
            }
        }
        throw CampusEvalException("表达式无法解析（位置 $pos）：$source")
    }

    private fun readString(): String {
        val quote = source[pos++]
        val out = StringBuilder()
        while (true) {
            if (pos >= source.length) throw CampusEvalException("字符串未闭合：$source")
            when (val c = source[pos++]) {
                quote -> return out.toString()
                '\\' -> {
                    if (pos >= source.length) throw CampusEvalException("字符串转义不完整：$source")
                    when (val escaped = source[pos++]) {
                        'n' -> out.append('\n')
                        't' -> out.append('\t')
                        'r' -> out.append('\r')
                        '\\' -> out.append('\\')
                        '"' -> out.append('"')
                        '\'' -> out.append('\'')
                        'u' -> {
                            val hex = source.substring(pos, pos + 4)
                            pos += 4
                            out.append(hex.toInt(16).toChar())
                        }
                        // 未识别的转义（如正则里的 \d、\s）原样保留反斜杠
                        else -> { out.append('\\'); out.append(escaped) }
                    }
                }
                else -> out.append(c)
            }
        }
    }

    private fun readNumber(): Long {
        val start = pos
        while (pos < source.length && source[pos].isDigit()) pos++
        return source.substring(start, pos).toLongOrNull()
            ?: throw CampusEvalException("数字不合法：$source")
    }

    private fun readIdentifier(): String {
        skipSpace()
        val start = pos
        if (pos >= source.length || !(source[pos].isLetter() || source[pos] == '_')) {
            throw CampusEvalException("缺少标识符（位置 $pos）：$source")
        }
        while (pos < source.length && (source[pos].isLetterOrDigit() || source[pos] == '_')) pos++
        return source.substring(start, pos)
    }

    private fun matchWord(word: String): Boolean {
        skipSpace()
        if (!source.startsWith(word, pos)) return false
        val after = pos + word.length
        if (after < source.length && (source[after].isLetterOrDigit() || source[after] == '_')) return false
        pos = after
        return true
    }

    private fun readOperator(op: String): Boolean {
        if (!source.startsWith(op, pos)) return false
        // 避免把 == 当成 =，或把 && 拆开
        pos += op.length
        return true
    }

    private fun peekChar(): Char = if (pos < source.length) source[pos] else '\u0000'

    private fun expectChar(c: Char) {
        skipSpace()
        if (peekChar() != c) throw CampusEvalException("表达式缺少 '$c'（位置 $pos）：$source")
        pos++
    }

    fun expectEnd() {
        skipSpace()
        if (pos != source.length) throw CampusEvalException("表达式末尾有多余内容：$source")
    }

    private fun skipSpace() {
        while (pos < source.length && source[pos].isWhitespace()) pos++
    }
}

// ── 求值 ──

private class CampusClosure(
    private val evaluator: CampusEvaluator,
    private val params: List<String>,
    private val body: CampusNode,
    private val captured: Map<String, Any?>,
) : CampusCallable {
    override fun call(args: List<Any?>): Any? {
        val env = HashMap(captured)
        params.forEachIndexed { index, name -> env[name] = args.getOrNull(index) }
        return evaluator.eval(body, env)
    }
}

internal class CampusEvaluator(
    private val defs: Map<String, CampusExpr> = emptyMap(),
    val captchaModels: Map<String, CampusCaptchaModel> = emptyMap(),
) {
    private var steps = 0
    private var depth = 0

    fun eval(node: CampusNode, env: Map<String, Any?>): Any? {
        if (++steps > MAX_STEPS) throw CampusEvalException("表达式执行步数超限")
        if (depth > MAX_DEPTH) throw CampusEvalException("表达式嵌套过深")
        depth++
        try {
            return evalNode(node, env)
        } finally {
            depth--
        }
    }

    private fun evalNode(node: CampusNode, env: Map<String, Any?>): Any? = when (node) {
        is LiteralNode -> node.value
        is IdentNode -> when {
            env.containsKey(node.name) -> env[node.name]
            defs[node.name] != null -> eval(defs.getValue(node.name).rootNode, env)
            else -> CampusBuiltins.create(node.name, this)
                ?: throw CampusEvalException("未知标识符：${node.name}")
        }
        is ArrayNode -> node.items.map { eval(it, env) }
        is LambdaNode -> CampusClosure(this, node.params, node.body, env)
        is IndexNode -> index(eval(node.target, env), eval(node.index, env))
        is CallNode -> {
            val callee = eval(node.callee, env) as? CampusCallable
                ?: throw CampusEvalException("目标不可调用")
            callee.call(node.args.map { eval(it, env) })
        }
        is UnaryNode -> when (node.op) {
            "!" -> !truthy(eval(node.operand, env))
            "-" -> negate(eval(node.operand, env))
            else -> throw CampusEvalException("未知一元运算符：${node.op}")
        }
        is BinaryNode -> evalBinary(node, env)
        is TernaryNode -> if (truthy(eval(node.cond, env))) eval(node.ifTrue, env) else eval(node.ifFalse, env)
        is LetNode -> {
            val value = eval(node.value, env)
            val next = HashMap(env).apply { put(node.name, value) }
            eval(node.body, next)
        }
        is ObjectNode -> node.entries.associate { (key, valueNode) -> key to eval(valueNode, env) }
        is BlockNode -> {
            var last: Any? = null
            for (statement in node.statements) last = eval(statement, env)
            last
        }
    }

    private fun evalBinary(node: BinaryNode, env: Map<String, Any?>): Any {
        if (node.op == "&&") {
            val left = eval(node.left, env)
            return truthy(left) && truthy(eval(node.right, env))
        }
        if (node.op == "||") {
            val left = eval(node.left, env)
            return truthy(left) || truthy(eval(node.right, env))
        }
        val left = eval(node.left, env)
        val right = eval(node.right, env)
        return when (node.op) {
            "+" -> {
                if (left is String || right is String) toText(left) + toText(right)
                else numericOp(left, right) { a, b -> a + b }
            }
            "-" -> numericOp(left, right) { a, b -> a - b }
            "*" -> numericOp(left, right) { a, b -> a * b }
            "/" -> numericOp(left, right) { a, b ->
                if (b == 0L) throw CampusEvalException("除数不能为 0")
                a / b
            }
            "%" -> numericOp(left, right) { a, b ->
                if (b == 0L) throw CampusEvalException("除数不能为 0")
                a % b
            }
            "==" -> equalsValue(left, right)
            "!=" -> !equalsValue(left, right)
            "<", "<=", ">", ">=" -> compareValues(node.op, left, right)
            else -> throw CampusEvalException("未知运算符：${node.op}")
        }
    }

    private fun numericOp(left: Any?, right: Any?, op: (Long, Long) -> Long): Any {
        val a = toLong(left)
        val b = toLong(right)
        return op(a, b)
    }

    private fun compareValues(op: String, left: Any?, right: Any?): Boolean {
        if (left is String && right is String) {
            val c = left.compareTo(right)
            return when (op) {
                "<" -> c < 0; "<=" -> c <= 0; ">" -> c > 0; else -> c >= 0
            }
        }
        val a = toLong(left)
        val b = toLong(right)
        return when (op) {
            "<" -> a < b; "<=" -> a <= b; ">" -> a > b; else -> a >= b
        }
    }

    private fun equalsValue(left: Any?, right: Any?): Boolean {
        if (left == null || right == null) return left == right
        if (left is Number && right is Number) return left.toDouble() == right.toDouble()
        if (left is String && right is String) return left == right
        if (left is Boolean && right is Boolean) return left == right
        return left == right
    }

    private fun index(target: Any?, key: Any?): Any? = when (target) {
        null -> null
        is Map<*, *> -> target[key?.toString()]
        is List<*> -> {
            val i = toLong(key).toInt()
            if (i in target.indices) target[i] else null
        }
        is String -> {
            val i = toLong(key).toInt()
            if (i in target.indices) target[i].toString() else null
        }
        else -> throw CampusEvalException("类型不可索引：${target::class.simpleName}")
    }
}

// ── 通用函数 ──

internal object CampusBuiltins {
    private val names = setOf(
        "len", "isList", "str", "int", "charAt", "charCodeAt", "substring", "padStart", "takeLast", "chunk",
        "join", "map", "range", "md5", "base36", "pick", "largestRows", "sections", "weekRanges",
        "academicTerm", "daysBetween", "addDays", "clockTime", "htmlOptionValues",
        "trim", "replace", "today", "has", "max", "min", "filter", "stripTags", "regexFirst", "regexAll", "contains", "split", "flatMap",
        "indexOf", "htmlGrid", "htmlGrids", "regexReplace", "urlEncode", "captcha", "toMap",
        "reverse", "base64Encode", "base64Decode", "base64DecodeBytes", "hexEncode", "hexDecode", "hexDecodeBytes",
        "aesCbcEncrypt", "aesCbcDecrypt", "rsaEncrypt", "randomString",
        "sha1", "sha256", "aesEcbEncrypt", "aesEcbDecrypt",
        "desEcbEncrypt", "desEcbDecrypt", "desCbcEncrypt", "desCbcDecrypt",
        "tripleDesEcbEncrypt", "tripleDesEcbDecrypt", "tripleDesCbcEncrypt", "tripleDesCbcDecrypt",
    )

    /** 加密内置函数统一把参数错误转成表达式异常，带上函数名。 */
    private fun cryptoCall(name: String, block: () -> String): String = try {
        block()
    } catch (e: IllegalArgumentException) {
        throw CampusEvalException("$name 失败：${e.message}")
    }

    fun create(name: String, evaluator: CampusEvaluator): CampusCallable? {
        if (name !in names) return null
        return CampusCallable { args ->
            when (name) {
                "len" -> len(args.getOrNull(0))
                "isList" -> args.getOrNull(0) is List<*>
                "str" -> toText(args.getOrNull(0))
                "int" -> toLong(args.getOrNull(0))
                "charAt" -> charAt(args.getOrNull(0), args.getOrNull(1))
                "charCodeAt" -> charCodeAt(args.getOrNull(0), args.getOrNull(1))
                "substring" -> substring(args)
                "padStart" -> padStart(toText(args.getOrNull(0)), toLong(args.getOrNull(1)).toInt(), toText(args.getOrNull(2).takeIf { it != null } ?: " "))
                "takeLast" -> takeLast(toText(args.getOrNull(0)), toLong(args.getOrNull(1)).toInt())
                "chunk" -> chunk(toText(args.getOrNull(0)), toLong(args.getOrNull(1)).toInt())
                "join" -> join(args)
                "map" -> map(args)
                "range" -> range(args)
                "md5" -> md5Hex(toBytes(args.getOrNull(0)))
                "base36" -> base36(args.getOrNull(0))
                "pick" -> pick(args.getOrNull(0), args.getOrNull(1))
                "largestRows" -> largestRows(args.getOrNull(0))
                "sections" -> sections(args.getOrNull(0), args.getOrNull(1))
                "weekRanges" -> weekRanges(toText(args.getOrNull(0)))
                "trim" -> toText(args.getOrNull(0)).trim()
                "replace" -> toText(args.getOrNull(0)).replace(toText(args.getOrNull(1)), toText(args.getOrNull(2)))
                "academicTerm" -> academicTerm(args)
                "daysBetween" -> date(args.getOrNull(1)).toEpochDays() - date(args.getOrNull(0)).toEpochDays()
                "addDays" -> date(args.getOrNull(0)).plusDays(toLong(args.getOrNull(1))).toString()
                "clockTime" -> normalizeClock(toText(args.getOrNull(0))).orEmpty()
                "htmlOptionValues" -> htmlOptionValues(toText(args.getOrNull(0)), toText(args.getOrNull(1)))
                "today" -> com.haooz.chedule.data.util.todayLocalDate().toString()
                "has" -> has(args.getOrNull(0), args.getOrNull(1))
                "max" -> maxOf(toLong(args.getOrNull(0)), toLong(args.getOrNull(1)))
                "min" -> minOf(toLong(args.getOrNull(0)), toLong(args.getOrNull(1)))
                "filter" -> filter(args)
                "flatMap" -> flatMap(args)
                "stripTags" -> stripTags(toText(args.getOrNull(0)))
                "regexFirst" -> regexFirst(args)
                "regexAll" -> regexAll(args)
                "contains" -> toText(args.getOrNull(0)).contains(toText(args.getOrNull(1)))
                "split" -> toText(args.getOrNull(0)).split(toText(args.getOrNull(1)))
                "indexOf" -> toText(args.getOrNull(0)).indexOf(toText(args.getOrNull(1))).toLong()
                "toMap" -> {
                    val list = args.getOrNull(0) as? List<*> ?: emptyList<Any?>()
                    if (list.size > MAX_LIST_SIZE) throw CampusEvalException("数组过大")
                    val out = LinkedHashMap<String, Any?>()
                    for (item in list) {
                        val pair = item as? List<*> ?: continue
                        if (pair.size < 2) continue
                        val key = pair[0]?.toString() ?: continue
                        out[key] = pair[1]
                    }
                    out
                }
                "htmlGrid" -> htmlGrid(toText(args.getOrNull(0)), toText(args.getOrNull(1)))
                "htmlGrids" -> htmlGrids(toText(args.getOrNull(0)))
                "regexReplace" -> regexReplace(args)
                "urlEncode" -> urlEncodeComponent(
                    toText(args.getOrNull(0)),
                    args.getOrNull(1)?.let { toText(it) } ?: "utf-8",
                )
                "reverse" -> toText(args.getOrNull(0)).reversed()
                "base64Encode" -> CampusCrypto.base64Encode(toBytes(args.getOrNull(0)))
                "base64Decode" -> try {
                    CampusCrypto.base64Decode(toText(args.getOrNull(0))).decodeToString()
                } catch (e: IllegalArgumentException) {
                    throw CampusEvalException("base64Decode 失败：${e.message}")
                }
                "base64DecodeBytes" -> try {
                    CampusCrypto.base64Decode(toText(args.getOrNull(0)))
                } catch (e: IllegalArgumentException) {
                    throw CampusEvalException("base64DecodeBytes 失败：${e.message}")
                }
                "hexEncode" -> CampusCrypto.hexEncode(toBytes(args.getOrNull(0)))
                "hexDecode" -> try {
                    CampusCrypto.hexDecode(toText(args.getOrNull(0))).decodeToString()
                } catch (e: IllegalArgumentException) {
                    throw CampusEvalException("hexDecode 失败：${e.message}")
                }
                "hexDecodeBytes" -> try {
                    CampusCrypto.hexDecode(toText(args.getOrNull(0)))
                } catch (e: IllegalArgumentException) {
                    throw CampusEvalException("hexDecodeBytes 失败：${e.message}")
                }
                "aesCbcEncrypt" -> try {
                    val encrypted = CampusCrypto.aesCbcEncrypt(
                        plain = toBytes(args.getOrNull(0)),
                        key = toBytes(args.getOrNull(1)),
                        iv = toBytes(args.getOrNull(2)),
                    )
                    CampusCrypto.base64Encode(encrypted)
                } catch (e: IllegalArgumentException) {
                    throw CampusEvalException("aesCbcEncrypt 失败：${e.message}")
                }
                "aesCbcDecrypt" -> try {
                    val decrypted = CampusCrypto.aesCbcDecrypt(
                        cipher = cipherBytes(args.getOrNull(0)),
                        key = toBytes(args.getOrNull(1)),
                        iv = toBytes(args.getOrNull(2)),
                    )
                    decrypted.decodeToString()
                } catch (e: IllegalArgumentException) {
                    throw CampusEvalException("aesCbcDecrypt 失败：${e.message}")
                }
                "rsaEncrypt" -> try {
                    val encrypted = CampusCrypto.rsaEncrypt(
                        plain = toBytes(args.getOrNull(0)),
                        publicKeyDer = cipherBytes(args.getOrNull(1)),
                    )
                    CampusCrypto.base64Encode(encrypted)
                } catch (e: IllegalArgumentException) {
                    throw CampusEvalException("rsaEncrypt 失败：${e.message}")
                }
                "randomString" -> randomString(toText(args.getOrNull(0)), toLong(args.getOrNull(1)).toInt())
                "sha1" -> CampusCrypto.hexEncode(CampusCrypto.sha1(toBytes(args.getOrNull(0))))
                "sha256" -> CampusCrypto.hexEncode(CampusCrypto.sha256(toBytes(args.getOrNull(0))))
                "aesEcbEncrypt" -> cryptoCall("aesEcbEncrypt") {
                    CampusCrypto.base64Encode(
                        CampusCrypto.aesEcbEncrypt(toBytes(args.getOrNull(0)), toBytes(args.getOrNull(1))),
                    )
                }
                "aesEcbDecrypt" -> cryptoCall("aesEcbDecrypt") {
                    CampusCrypto.aesEcbDecrypt(cipherBytes(args.getOrNull(0)), toBytes(args.getOrNull(1))).decodeToString()
                }
                "desEcbEncrypt" -> cryptoCall("desEcbEncrypt") {
                    CampusCrypto.base64Encode(
                        CampusCrypto.desEcbEncrypt(toBytes(args.getOrNull(0)), toBytes(args.getOrNull(1))),
                    )
                }
                "desEcbDecrypt" -> cryptoCall("desEcbDecrypt") {
                    CampusCrypto.desEcbDecrypt(cipherBytes(args.getOrNull(0)), toBytes(args.getOrNull(1))).decodeToString()
                }
                "desCbcEncrypt" -> cryptoCall("desCbcEncrypt") {
                    CampusCrypto.base64Encode(
                        CampusCrypto.desCbcEncrypt(
                            toBytes(args.getOrNull(0)),
                            toBytes(args.getOrNull(1)),
                            toBytes(args.getOrNull(2)),
                        ),
                    )
                }
                "desCbcDecrypt" -> cryptoCall("desCbcDecrypt") {
                    CampusCrypto.desCbcDecrypt(
                        cipherBytes(args.getOrNull(0)),
                        toBytes(args.getOrNull(1)),
                        toBytes(args.getOrNull(2)),
                    ).decodeToString()
                }
                "tripleDesEcbEncrypt" -> cryptoCall("tripleDesEcbEncrypt") {
                    CampusCrypto.base64Encode(
                        CampusCrypto.tripleDesEcbEncrypt(toBytes(args.getOrNull(0)), toBytes(args.getOrNull(1))),
                    )
                }
                "tripleDesEcbDecrypt" -> cryptoCall("tripleDesEcbDecrypt") {
                    CampusCrypto.tripleDesEcbDecrypt(cipherBytes(args.getOrNull(0)), toBytes(args.getOrNull(1))).decodeToString()
                }
                "tripleDesCbcEncrypt" -> cryptoCall("tripleDesCbcEncrypt") {
                    CampusCrypto.base64Encode(
                        CampusCrypto.tripleDesCbcEncrypt(
                            toBytes(args.getOrNull(0)),
                            toBytes(args.getOrNull(1)),
                            toBytes(args.getOrNull(2)),
                        ),
                    )
                }
                "tripleDesCbcDecrypt" -> cryptoCall("tripleDesCbcDecrypt") {
                    CampusCrypto.tripleDesCbcDecrypt(
                        cipherBytes(args.getOrNull(0)),
                        toBytes(args.getOrNull(1)),
                        toBytes(args.getOrNull(2)),
                    ).decodeToString()
                }
                "captcha" -> {
                    val image = args.getOrNull(0)
                    if (image == null) {
                        ""
                    } else {
                        val requested = args.getOrNull(1)?.let { toText(it).trim() }.orEmpty()
                        val model = if (requested.isNotEmpty()) {
                            evaluator.captchaModels[requested]
                        } else {
                            evaluator.captchaModels.values.singleOrNull()
                        }
                        if (model == null) {
                            throw CampusEvalException(
                                if (requested.isEmpty()) "未声明验证码模型" else "验证码模型不存在：$requested"
                            )
                        }
                        CaptchaRecognizer.recognize(image, model)
                    }
                }
                else -> throw CampusEvalException("未知函数：$name")
            }
        }
    }

    /** 从 [chars] 中均匀随机取 [length] 个字符；用于生成随机 IV / 加密前缀。 */
    private fun randomString(chars: String, length: Int): String {
        if (length <= 0) return ""
        if (chars.isEmpty()) throw CampusEvalException("randomString 字符集不能为空")
        if (length > MAX_LIST_SIZE) throw CampusEvalException("randomString 长度过大")
        val random = kotlin.random.Random.Default
        return buildString(length) {
            repeat(length) { append(chars[random.nextInt(chars.length)]) }
        }
    }

    private fun len(value: Any?): Long = when (value) {
        null -> 0
        is String -> value.length.toLong()
        is List<*> -> value.size.toLong()
        is Map<*, *> -> value.size.toLong()
        is ByteArray -> value.size.toLong()
        else -> throw CampusEvalException("len 不支持该类型")
    }

    private fun charAt(value: Any?, index: Any?): Any? {
        val s = toText(value)
        val i = toLong(index).toInt()
        return if (i in s.indices) s[i].toString() else null
    }

    private fun charCodeAt(value: Any?, index: Any?): Any? {
        val s = toText(value)
        val i = toLong(index).toInt()
        return if (i in s.indices) s[i].code.toLong() else null
    }

    private fun substring(args: List<Any?>): Any {
        val s = toText(args.getOrNull(0))
        val start = toLong(args.getOrNull(1)).toInt().coerceIn(0, s.length)
        val end = if (args.size >= 3) toLong(args[2]).toInt().coerceIn(start, s.length) else s.length
        return s.substring(start, end)
    }

    private fun padStart(s: String, width: Int, pad: String): String {
        if (s.length >= width || pad.isEmpty()) return s
        val out = StringBuilder()
        while (out.length + s.length < width) out.append(pad)
        out.append(s)
        return out.toString().takeLast(width)
    }

    private fun takeLast(s: String, n: Int): String =
        when {
            n <= 0 -> ""
            n >= s.length -> s
            else -> s.substring(s.length - n)
        }

    private fun chunk(s: String, n: Int): List<String> {
        if (n <= 0) throw CampusEvalException("chunk 长度必须大于 0")
        val out = mutableListOf<String>()
        var i = 0
        while (i < s.length) {
            out += s.substring(i, minOf(i + n, s.length))
            i += n
        }
        return out
    }

    private fun join(args: List<Any?>): Any {
        val list = args.getOrNull(0) as? List<*> ?: throw CampusEvalException("join 需要数组")
        if (list.size > MAX_LIST_SIZE) throw CampusEvalException("数组过大")
        val sep = toText(args.getOrNull(1))
        return list.joinToString(sep) { toText(it) }
    }

    private fun map(args: List<Any?>): Any {
        val list = args.getOrNull(0) as? List<*> ?: throw CampusEvalException("map 需要数组")
        val fn = args.getOrNull(1) as? CampusCallable ?: throw CampusEvalException("map 需要函数")
        if (list.size > MAX_LIST_SIZE) throw CampusEvalException("数组过大")
        return list.mapIndexed { index, item -> fn.call(listOf(item, index.toLong())) }
    }

    private fun flatMap(args: List<Any?>): Any {
        val list = args.getOrNull(0) as? List<*> ?: throw CampusEvalException("flatMap 需要数组")
        val fn = args.getOrNull(1) as? CampusCallable ?: throw CampusEvalException("flatMap 需要函数")
        if (list.size > MAX_LIST_SIZE) throw CampusEvalException("数组过大")
        val out = ArrayList<Any?>()
        list.forEachIndexed { index, item ->
            val mapped = fn.call(listOf(item, index.toLong())) as? List<*>
                ?: throw CampusEvalException("flatMap 的函数需要返回数组")
            out.addAll(mapped)
            if (out.size > MAX_LIST_SIZE) throw CampusEvalException("数组过大")
        }
        return out
    }

    private fun filter(args: List<Any?>): Any {
        val list = args.getOrNull(0) as? List<*> ?: throw CampusEvalException("filter 需要数组")
        val fn = args.getOrNull(1) as? CampusCallable ?: throw CampusEvalException("filter 需要函数")
        if (list.size > MAX_LIST_SIZE) throw CampusEvalException("数组过大")
        return list.filterIndexed { index, item -> truthy(fn.call(listOf(item, index.toLong()))) }
    }

    /** 去除 HTML 标签并解码常见实体，供网页返回片段（如超星字段内嵌 `<font>`）转纯文本。 */
    private fun stripTags(html: String): String {
        val withBreaks = html
            .replace(Regex("(?i)<\\s*br\\s*/?>"), " ")
            .replace(Regex("(?i)</\\s*(p|div|li|tr|td|th)\\s*>"), " ")
        val text = withBreaks.replace(Regex("<[^>]*>"), "")
        return text
            .replace("&nbsp;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&amp;", "&")
            .trim()
    }

    private fun regexReplace(args: List<Any?>): String {
        val regex = try {
            Regex(toText(args.getOrNull(1)))
        } catch (_: Exception) {
            throw CampusEvalException("正则表达式无效")
        }
        return regex.replace(toText(args.getOrNull(0)), toText(args.getOrNull(2)))
    }

    private fun regexArg(args: List<Any?>): Int =
        args.getOrNull(2)?.let { toLong(it).toInt() } ?: 1

    private fun regexFirst(args: List<Any?>): String {
        val regex = try {
            Regex(toText(args.getOrNull(1)))
        } catch (_: Exception) {
            throw CampusEvalException("正则表达式无效")
        }
        val group = regexArg(args)
        val match = regex.find(toText(args.getOrNull(0))) ?: return ""
        return match.groupValue(group)
    }

    private fun regexAll(args: List<Any?>): List<String> {
        val regex = try {
            Regex(toText(args.getOrNull(1)))
        } catch (_: Exception) {
            throw CampusEvalException("正则表达式无效")
        }
        val group = regexArg(args)
        val out = ArrayList<String>()
        for (match in regex.findAll(toText(args.getOrNull(0)))) {
            out += match.groupValue(group)
            if (out.size > MAX_LIST_SIZE) throw CampusEvalException("匹配结果过多")
        }
        return out
    }

    /** 取第 group 组；越界（比如无捕获组的表达式）则退回整段匹配。 */
    private fun MatchResult.groupValue(group: Int): String {
        if (group < 0 || group >= groups.size) return value
        return groups[group]?.value ?: ""
    }

    private fun range(args: List<Any?>): Any {
        val (start, end) = if (args.size >= 2) {
            toLong(args[0]) to toLong(args[1])
        } else {
            0L to toLong(args.getOrNull(0))
        }
        if (end < start) return emptyList<Long>()
        val count = end - start
        if (count > MAX_LIST_SIZE) throw CampusEvalException("range 过大")
        return (start until end).toList()
    }

    private fun base36(value: Any?): String {
        val number = when (value) {
            is Long -> value
            is String -> value.trim().toLongOrNull() ?: throw CampusEvalException("base36 参数不是整数")
            else -> toLong(value)
        }
        return number.toString(36)
    }

    private fun pick(container: Any?, keysValue: Any?): String {
        val map = container as? Map<*, *> ?: return ""
        val keys = keysValue as? List<*> ?: return ""
        for (key in keys) {
            val raw = map[key?.toString()] ?: continue
            val text = toText(raw).trim()
            if (text.isNotEmpty()) return text
        }
        return ""
    }

    private fun largestRows(value: Any?): List<Any?> {
        val candidates = mutableListOf<List<Any?>>()
        fun visit(current: Any?) {
            when (current) {
                is List<*> -> {
                    if (current.any { it is Map<*, *> }) candidates += current
                    current.forEach(::visit)
                }
                is Map<*, *> -> current.values.forEach(::visit)
            }
        }
        visit(value)
        fun flatCount(rows: List<Any?>): Int = rows.count { row ->
            row is Map<*, *> && row.values.none { it is List<*> || it is Map<*, *> }
        }
        return candidates.maxWithOrNull(
            compareBy<List<Any?>> { it.size }.thenBy { flatCount(it) }
        ).orEmpty()
    }

    private fun sections(csv: Any?, dash: Any?): List<Long>? {
        // 支持两种入参写法：`sections("1,2", "")` 与 `sections("1-2", "")` / `sections("", "1-2")`
        val raw = toText(csv).trim().ifEmpty { toText(dash).trim() }
        if (raw.isEmpty()) return null
        val commaParts = raw.split(',').map { it.trim() }
        if (commaParts.size > 1) {
            val values = commaParts.map { it.toLongOrNull()?.takeIf { v -> v > 0 } ?: return@map null }
            if (values.all { it != null }) {
                val nums = values.filterNotNull()
                return listOf(nums.min(), nums.max())
            }
        }
        val normalized = raw.replace('，', ',').replace('~', '-').replace('—', '-').replace("－", "-")
        val parts = normalized.split('-').map { it.trim() }
        if (parts.size != 2) return null
        val start = parts[0].toLongOrNull() ?: return null
        val end = parts[1].toLongOrNull() ?: return null
        return if (start in 1..end) listOf(start, end) else null
    }

    private fun has(listValue: Any?, item: Any?): Boolean {
        val list = listValue as? List<*> ?: return false
        if (list.size > MAX_LIST_SIZE) throw CampusEvalException("数组过大")
        val target = toText(item)
        return list.any { toText(it) == target }
    }

    private fun date(raw: Any?): LocalDate =
        LocalDate.Formats.ISO.parseOrNull(toText(raw)) ?: throw CampusEvalException("需要 YYYY-MM-DD 日期")

    private fun academicTerm(args: List<Any?>): Map<String, Any> {
        val offset = args.getOrNull(1)?.let(::toLong) ?: 0L
        val spring = args.getOrNull(2)?.let(::toLong) ?: 2L
        val autumn = args.getOrNull(3)?.let(::toLong) ?: 8L
        if (offset !in -100..100 || spring < 1 || spring >= autumn || autumn > 12) {
            throw CampusEvalException("学期偏移或分界月份无效")
        }
        val term = CampusTerm.of(date(args.firstOrNull()), offset.toInt(), spring.toInt(), autumn.toInt())
        val year = term.startYear
        val schoolYear = "$year-${year + 1}"
        return mapOf(
            "year" to year.toLong(),
            "number" to term.number.toLong(),
            "schoolYear" to schoolYear,
            "id" to "$schoolYear-${term.number}",
        )
    }

    private val selectTag = Regex("""(?i)<select\s+([^>]*)>([\s\S]*?)</select\s*>""")
    private val selectId = Regex("""(?i)(?:^|\s)id\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""")
    private val optionValue = Regex("""(?i)<option(?:\s+[^>]*?)?\svalue\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""")

    private fun htmlOptionValues(html: String, id: String): List<String> {
        val select = selectTag.findAll(html).firstOrNull {
            selectId.find(it.groupValues[1])?.groupValues?.drop(1)?.joinToString("") == id
        } ?: return emptyList()
        return buildList {
            for (match in optionValue.findAll(select.groupValues[2])) {
                val value = match.groupValues.drop(1).joinToString("").trim()
                if (value.isNotEmpty()) add(value)
                if (size > MAX_LIST_SIZE) throw CampusEvalException("选项过多")
            }
        }
    }

    /**
     * 把 HTML 里的第一张表格展开成带行列号的单元格列表（自动处理 rowspan / colspan），
     * 供表格型教务网页课表按「星期列 + 左侧节次标签」定位课程。
     */
    private fun htmlGrids(html: String): List<Map<String, Any>> {
        if (html.isBlank()) return emptyList()
        val tableRegex = Regex("(?is)<table\\b([^>]*)>([\\s\\S]*?)</table>")
        return tableRegex.findAll(html).mapNotNull { match ->
            val attrs = match.groupValues[1]
            val inner = match.groupValues[2]
            val cells = gridCells(inner)
            if (cells.isEmpty()) return@mapNotNull null
            val rows = cells.groupBy { toLong(it["row"]) }.toList()
                .sortedBy { it.first }
                .map { it.second.toList() }
            mapOf(
                "id" to (Regex("(?i)\\bid\\s*=\\s*[\"']([^\"']+)[\"']").find(attrs)?.groupValues?.getOrNull(1).orEmpty()),
                "attrs" to attrs,
                "cells" to cells,
                "rows" to rows,
            )
        }.toList()
    }

    /** 取单元格最多的那张表；第二参数可按 id/class 关键字筛选。 */
    private fun htmlGrid(html: String, selector: String = ""): List<Map<String, Any>> {
        val grids = htmlGrids(html)
        if (grids.isEmpty()) return emptyList()
        val key = selector.trim().removePrefix("#").trim()
        val pool = if (key.isEmpty()) grids else grids.filter { grid ->
            toText(grid["id"]) == key || toText(grid["attrs"]).contains(key, ignoreCase = true)
        }.ifEmpty { grids }
        return (pool.maxByOrNull { (it["cells"] as? List<*>)?.size ?: 0 }?.get("cells") as? List<*>)?.filterIsInstance<Map<String, Any>>().orEmpty()
    }

    private fun gridCells(tableHtml: String): List<Map<String, Any>> {
        val trRegex = Regex("(?is)<tr\\b[^>]*>([\\s\\S]*?)</tr>")
        val cellRegex = Regex("(?is)<(t[hd])\\b([^>]*)>([\\s\\S]*?)</\\1>")
        val rowSpanRegex = Regex("(?i)rowspan\\s*=\\s*[\"']?(\\d+)")
        val colSpanRegex = Regex("(?i)colspan\\s*=\\s*[\"']?(\\d+)")
        val occupied = HashSet<Long>()
        val grid = ArrayList<Map<String, Any>>()
        fun key(r: Int, c: Int): Long = r.toLong() * 1000L + c

        var rowIndex = 0
        for (tr in trRegex.findAll(tableHtml)) {
            var col = 0
            for (cell in cellRegex.findAll(tr.groupValues[1])) {
                while (occupied.contains(key(rowIndex, col))) col++
                val attrs = cell.groupValues[2]
                val inner = cell.groupValues[3]
                val rowSpan = (rowSpanRegex.find(attrs)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 40)
                val colSpan = (colSpanRegex.find(attrs)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 20)
                for (dr in 0 until rowSpan) for (dc in 0 until colSpan) occupied.add(key(rowIndex + dr, col + dc))
                val text = stripTags(inner).replace(Regex("\\s+"), " ").trim()
                grid += mapOf<String, Any>(
                    "row" to rowIndex.toLong(),
                    "col" to col.toLong(),
                    "text" to text,
                    "html" to inner,
                )
                col += colSpan
            }
            rowIndex++
        }
        return grid
    }

    private fun weekRanges(text: String): List<Long> {
        val weeks = LinkedHashSet<Long>()
        if (text.isBlank()) return emptyList()
        val normalized = text
            .replace('（', '(').replace('）', ')')
            .replace('，', ',').replace('、', ',').replace(" ", "")
        for (rawPart in normalized.split(',')) {
            if (rawPart.isEmpty()) continue
            val parity = when {
                rawPart.contains('单') -> 1
                rawPart.contains('双') -> 2
                else -> 0
            }
            val part = rawPart.replace("单", "").replace("双", "")
                .replace("周", "").replace("(", "").replace(")", "")
            if (part.isEmpty()) continue
            // 坏分段只跳过该段，保留其它可识别周次（与原拾光脚本 parseWeeks 的逐段独立匹配一致）
            val bounds = part.split('-')
            if (bounds.size > 2) continue
            val start = bounds.first().toLongOrNull() ?: continue
            val end = bounds.last().toLongOrNull() ?: continue
            if (start !in 1..end) continue
            for (w in start..end) {
                if (parity == 1 && w % 2 == 0L) continue
                if (parity == 2 && w % 2 != 0L) continue
                if (weeks.size > MAX_LIST_SIZE) throw CampusEvalException("周次过多")
                weeks += w
            }
        }
        return weeks.toList()
    }
}

private const val MAX_STEPS = 1_000_000
private const val MAX_DEPTH = 120
private const val MAX_LIST_SIZE = 4_096

// ── 公共辅助 ──

internal fun truthy(value: Any?): Boolean = when (value) {
    null -> false
    is Boolean -> value
    is Long -> value != 0L
    is Int -> value != 0
    is Double -> value != 0.0
    is String -> value.isNotEmpty()
    is List<*> -> value.isNotEmpty()
    is Map<*, *> -> value.isNotEmpty()
    else -> true
}

internal fun toText(value: Any?): String = when (value) {
    null -> ""
    is String -> value
    is Long -> value.toString()
    is Int -> value.toString()
    is Double -> if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
    is Boolean -> value.toString()
    else -> value.toString()
}

/** 表达式里的“字节”统一入口：ByteArray 原样使用（binary 响应、base64DecodeBytes/hexDecodeBytes），其余按 UTF-8 文本转字节。 */
internal fun toBytes(value: Any?): ByteArray = when (value) {
    is ByteArray -> value
    else -> toText(value).encodeToByteArray()
}

internal fun toLong(value: Any?): Long = when (value) {
    is Long -> value
    is Int -> value.toLong()
    is Double -> {
        if (value != value.toLong().toDouble()) throw CampusEvalException("需要整数，得到 $value")
        value.toLong()
    }
    is String -> value.trim().toLongOrNull() ?: throw CampusEvalException("无法转为整数：$value")
    else -> throw CampusEvalException("无法转为整数：$value")
}

private fun negate(value: Any?): Any = -toLong(value)

/** 解密/RSA 公钥参数：ByteArray 直接使用，字符串按 Base64 解码（与旧 `*Decrypt(base64, ...)` 语义一致）。 */
private fun cipherBytes(value: Any?): ByteArray = when (value) {
    is ByteArray -> value
    else -> CampusCrypto.base64Decode(toText(value))
}

/** 纯 Kotlin MD5（小写 hex），供表达式 `md5()` 与课程 id 生成共用。 */
internal fun md5Hex(input: String): String = md5Hex(input.encodeToByteArray())

internal fun md5Hex(input: ByteArray): String {
    val shifts = intArrayOf(7, 12, 17, 22, 5, 9, 14, 20, 4, 11, 16, 23, 6, 10, 15, 21)
    val constants = longArrayOf(
        0xd76aa478, 0xe8c7b756, 0x242070db, 0xc1bdceee, 0xf57c0faf, 0x4787c62a, 0xa8304613, 0xfd469501,
        0x698098d8, 0x8b44f7af, 0xffff5bb1, 0x895cd7be, 0x6b901122, 0xfd987193, 0xa679438e, 0x49b40821,
        0xf61e2562, 0xc040b340, 0x265e5a51, 0xe9b6c7aa, 0xd62f105d, 0x02441453, 0xd8a1e681, 0xe7d3fbc8,
        0x21e1cde6, 0xc33707d6, 0xf4d50d87, 0x455a14ed, 0xa9e3e905, 0xfcefa3f8, 0x676f02d9, 0x8d2a4c8a,
        0xfffa3942, 0x8771f681, 0x6d9d6122, 0xfde5380c, 0xa4beea44, 0x4bdecfa9, 0xf6bb4b60, 0xbebfbc70,
        0x289b7ec6, 0xeaa127fa, 0xd4ef3085, 0x04881d05, 0xd9d4d039, 0xe6db99e5, 0x1fa27cf8, 0xc4ac5665,
        0xf4292244, 0x432aff97, 0xab9423a7, 0xfc93a039, 0x655b59c3, 0x8f0ccc92, 0xffeff47d, 0x85845dd1,
        0x6fa87e4f, 0xfe2ce6e0, 0xa3014314, 0x4e0811a1, 0xf7537e82, 0xbd3af235, 0x2ad7d2bb, 0xeb86d391,
    )
    val bytes = input
    val padded = bytes.copyOf((bytes.size + 8) / 64 * 64 + 64)
    padded[bytes.size] = 0x80.toByte()
    val bitLength = bytes.size * 8L
    for (i in 0..7) padded[padded.size - 8 + i] = (bitLength ushr (8 * i)).toByte()
    val state = intArrayOf(0x67452301, 0xefcdab89.toInt(), 0x98badcfe.toInt(), 0x10325476)
    for (offset in padded.indices step 64) {
        val words = IntArray(16) { word ->
            var value = 0
            for (i in 0..3) value = value or ((padded[offset + word * 4 + i].toInt() and 255) shl (8 * i))
            value
        }
        var (a, b, c, d) = state
        for (i in 0 until 64) {
            val f = when (i / 16) {
                0 -> (b and c) or (b.inv() and d)
                1 -> (b and d) or (c and d.inv())
                2 -> b xor c xor d
                else -> c xor (b or d.inv())
            }
            val g = when (i / 16) {
                0 -> i
                1 -> (5 * i + 1) % 16
                2 -> (3 * i + 5) % 16
                else -> 7 * i % 16
            }
            val next = b + (a + f + constants[i].toInt() + words[g]).rotateLeft(shifts[i / 16 * 4 + i % 4])
            a = d
            d = c
            c = b
            b = next
        }
        state[0] += a
        state[1] += b
        state[2] += c
        state[3] += d
    }
    return buildString(32) {
        for (word in state) for (i in 0..3) append(((word ushr (i * 8)) and 255).toString(16).padStart(2, '0'))
    }
}