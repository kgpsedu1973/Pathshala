package com.kgps.result.office

import kotlin.math.abs
import kotlin.math.floor

/**
 * Pure-JVM Excel-compatible formula engine for Office Studio tables.
 * Supports:
 * - Cell references (`A1`, `B3`, `$A$1`) & ranges (`A1:A5`, `A1:C3`)
 * - Functions: `SUM`, `AVERAGE`/`AVG`, `COUNT`, `MIN`, `MAX`, `IF`
 * - Arithmetic expressions with operator precedence: `+`, `-`, `*`, `/`, `(`, `)`
 * - Comparisons inside `IF`: `=`, `!=`, `<>`, `>`, `<`, `>=`, `<=`
 * - Seamless Bangla (`০-৯`) and English (`0-9`) digit parsing & formatted display
 * - Circular reference protection (`#CIRC`) & division-by-zero safety (`#DIV/0`)
 */
object OfficeFormulaEngine {
    private val CELL_REF_RE = Regex("^\\$?([A-Za-z]+)\\$?(\\d+)$")

    fun toAsciiDigits(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    in '০'..'৯' -> ('0' + (ch - '০'))
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    in '0'..'9' -> ('০' + (ch - '0'))
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun colIndexToLetters(col: Int): String {
        var n = col
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    fun lettersToColIndex(letters: String): Int {
        var col = 0
        for (ch in letters.uppercase()) {
            if (ch !in 'A'..'Z') return -1
            col = col * 26 + (ch - 'A' + 1)
        }
        return col - 1
    }

    fun cellCoordLabel(row: Int, col: Int): String = "${colIndexToLetters(col)}${row + 1}"

    /**
     * Evaluates a table cell for display. Returns plain text unchanged if it doesn't start with '='.
     */
    fun evaluateCellDisplay(
        rows: List<List<OfficeCell>>,
        row: Int,
        col: Int,
        numeralMode: OfficeNumeralMode = OfficeNumeralMode.BENGALI
    ): String {
        val raw = rows.getOrNull(row)?.getOrNull(col)?.rawContent ?: return ""
        val trimmed = raw.trim()
        if (!trimmed.startsWith("=")) return raw
        return when (val result = evaluateFormula(trimmed.drop(1), rows, mutableSetOf(row to col))) {
            is FormulaVal.Num -> {
                val formatted = formatNumber(result.value)
                if (numeralMode == OfficeNumeralMode.BENGALI) toBanglaDigits(formatted) else formatted
            }
            is FormulaVal.Text -> result.value
            is FormulaVal.Err -> result.code
        }
    }

    private fun parseNumericOrNull(raw: String): Double? {
        val clean = toAsciiDigits(raw.trim()).replace(",", "")
        if (clean.isEmpty()) return null
        return clean.toDoubleOrNull()
    }

    private fun formatNumber(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "#ERR"
        val roundedInt = floor(v + 0.5)
        return if (abs(v - roundedInt) < 1e-9 && abs(v) < 1e12) {
            roundedInt.toLong().toString()
        } else {
            val s = String.format(java.util.Locale.US, "%.2f", v)
            s.trimEnd('0').trimEnd('.')
        }
    }

    sealed interface FormulaVal {
        data class Num(val value: Double) : FormulaVal
        data class Text(val value: String) : FormulaVal
        data class Err(val code: String) : FormulaVal
    }

    private fun evaluateFormula(
        expr: String,
        rows: List<List<OfficeCell>>,
        visited: MutableSet<Pair<Int, Int>>
    ): FormulaVal {
        val clean = toAsciiDigits(expr.trim())
        if (clean.isEmpty()) return FormulaVal.Text("")
        return try {
            val parser = ExprParser(clean, rows, visited)
            val result = parser.parseExpression()
            parser.skipSpaces()
            if (parser.pos < parser.s.length) FormulaVal.Err("#ERR") else result
        } catch (_: ArithmeticException) {
            FormulaVal.Err("#DIV/0")
        } catch (_: Throwable) {
            FormulaVal.Err("#ERR")
        }
    }

    private fun resolveCellValue(
        ref: String,
        rows: List<List<OfficeCell>>,
        visited: MutableSet<Pair<Int, Int>>
    ): FormulaVal {
        val m = CELL_REF_RE.matchEntire(ref.trim()) ?: return FormulaVal.Err("#REF")
        val col = lettersToColIndex(m.groupValues[1])
        val row = (m.groupValues[2].toIntOrNull() ?: return FormulaVal.Err("#REF")) - 1
        if (row < 0 || col < 0) return FormulaVal.Err("#REF")
        val key = row to col
        if (key in visited) return FormulaVal.Err("#CIRC")
        val cellRaw = rows.getOrNull(row)?.getOrNull(col)?.rawContent?.trim() ?: return FormulaVal.Num(0.0)
        if (cellRaw.startsWith("=")) {
            visited.add(key)
            val inner = evaluateFormula(cellRaw.drop(1), rows, visited)
            visited.remove(key)
            return inner
        }
        val num = parseNumericOrNull(cellRaw)
        return if (num != null) FormulaVal.Num(num) else FormulaVal.Text(cellRaw)
    }

    private fun expandArgNumbers(
        argRaw: String,
        rows: List<List<OfficeCell>>,
        visited: MutableSet<Pair<Int, Int>>
    ): List<Double> {
        val trimmed = argRaw.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.contains(":")) {
            val parts = trimmed.split(":")
            if (parts.size == 2) {
                val m1 = CELL_REF_RE.matchEntire(parts[0].trim())
                val m2 = CELL_REF_RE.matchEntire(parts[1].trim())
                if (m1 != null && m2 != null) {
                    val c1 = lettersToColIndex(m1.groupValues[1])
                    val r1 = (m1.groupValues[2].toIntOrNull() ?: 1) - 1
                    val c2 = lettersToColIndex(m2.groupValues[1])
                    val r2 = (m2.groupValues[2].toIntOrNull() ?: 1) - 1
                    val minR = minOf(r1, r2).coerceAtLeast(0)
                    val maxR = maxOf(r1, r2)
                    val minC = minOf(c1, c2).coerceAtLeast(0)
                    val maxC = maxOf(c1, c2)
                    val nums = mutableListOf<Double>()
                    for (r in minR..maxR) {
                        for (c in minC..maxC) {
                            val cellRaw = rows.getOrNull(r)?.getOrNull(c)?.rawContent?.trim() ?: continue
                            if (cellRaw.isEmpty()) continue
                            val v = resolveCellValue("${colIndexToLetters(c)}${r + 1}", rows, visited)
                            if (v is FormulaVal.Num) nums.add(v.value)
                        }
                    }
                    return nums
                }
            }
        }
        val v = evaluateFormula(trimmed, rows, visited)
        return if (v is FormulaVal.Num) listOf(v.value) else emptyList()
    }

    private fun splitTopLevelArgs(inside: String): List<String> {
        val out = mutableListOf<String>()
        var depth = 0
        var inQuotes = false
        var start = 0
        for (i in inside.indices) {
            val ch = inside[i]
            if (ch == '"') inQuotes = !inQuotes
            else if (!inQuotes) {
                if (ch == '(') depth++
                else if (ch == ')') depth = (depth - 1).coerceAtLeast(0)
                else if (ch == ',' && depth == 0) {
                    out.add(inside.substring(start, i))
                    start = i + 1
                }
            }
        }
        if (start <= inside.length) out.add(inside.substring(start))
        return out
    }

    private class ExprParser(
        val s: String,
        private val rows: List<List<OfficeCell>>,
        private val visited: MutableSet<Pair<Int, Int>>
    ) {
        var pos = 0

        fun skipSpaces() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }

        fun parseExpression(): FormulaVal = parseComparison()

        private fun parseComparison(): FormulaVal {
            var left = parseAddSub()
            while (true) {
                skipSpaces()
                val op = when {
                    s.startsWith(">=", pos) -> ">=".also { pos += 2 }
                    s.startsWith("<=", pos) -> "<=".also { pos += 2 }
                    s.startsWith("!=", pos) -> "!=".also { pos += 2 }
                    s.startsWith("<>", pos) -> "<>".also { pos += 2 }
                    pos < s.length && s[pos] == '>' -> ">".also { pos += 1 }
                    pos < s.length && s[pos] == '<' -> "<".also { pos += 1 }
                    pos < s.length && s[pos] == '=' -> "=".also { pos += 1 }
                    else -> break
                }
                val right = parseAddSub()
                if (left is FormulaVal.Err) return left
                if (right is FormulaVal.Err) return right
                val boolRes = if (left is FormulaVal.Num && right is FormulaVal.Num) {
                    when (op) {
                        ">" -> left.value > right.value
                        "<" -> left.value < right.value
                        ">=" -> left.value >= right.value
                        "<=" -> left.value <= right.value
                        "=" -> abs(left.value - right.value) < 1e-9
                        else -> abs(left.value - right.value) >= 1e-9
                    }
                } else {
                    val ls = if (left is FormulaVal.Num) formatNumber(left.value) else (left as FormulaVal.Text).value
                    val rs = if (right is FormulaVal.Num) formatNumber(right.value) else (right as FormulaVal.Text).value
                    when (op) {
                        "=" -> ls.equals(rs, ignoreCase = true)
                        "!=", "<>" -> !ls.equals(rs, ignoreCase = true)
                        else -> false
                    }
                }
                left = FormulaVal.Num(if (boolRes) 1.0 else 0.0)
            }
            return left
        }

        private fun parseAddSub(): FormulaVal {
            var left = parseMulDiv()
            while (true) {
                skipSpaces()
                if (pos >= s.length) break
                val op = s[pos]
                if (op != '+' && op != '-') break
                pos++
                val right = parseMulDiv()
                if (left is FormulaVal.Err) return left
                if (right is FormulaVal.Err) return right
                val lv = (left as? FormulaVal.Num)?.value ?: return FormulaVal.Err("#VALUE")
                val rv = (right as? FormulaVal.Num)?.value ?: return FormulaVal.Err("#VALUE")
                left = FormulaVal.Num(if (op == '+') lv + rv else lv - rv)
            }
            return left
        }

        private fun parseMulDiv(): FormulaVal {
            var left = parseUnary()
            while (true) {
                skipSpaces()
                if (pos >= s.length) break
                val op = s[pos]
                if (op != '*' && op != '/') break
                pos++
                val right = parseUnary()
                if (left is FormulaVal.Err) return left
                if (right is FormulaVal.Err) return right
                val lv = (left as? FormulaVal.Num)?.value ?: return FormulaVal.Err("#VALUE")
                val rv = (right as? FormulaVal.Num)?.value ?: return FormulaVal.Err("#VALUE")
                if (op == '/') {
                    if (abs(rv) < 1e-12) return FormulaVal.Err("#DIV/0")
                    left = FormulaVal.Num(lv / rv)
                } else {
                    left = FormulaVal.Num(lv * rv)
                }
            }
            return left
        }

        private fun parseUnary(): FormulaVal {
            skipSpaces()
            if (pos < s.length && s[pos] == '-') {
                pos++
                val v = parsePrimary()
                return if (v is FormulaVal.Num) FormulaVal.Num(-v.value) else v
            }
            if (pos < s.length && s[pos] == '+') {
                pos++
                return parsePrimary()
            }
            return parsePrimary()
        }

        private fun parsePrimary(): FormulaVal {
            skipSpaces()
            if (pos >= s.length) return FormulaVal.Err("#ERR")
            val ch = s[pos]
            if (ch == '(') {
                pos++
                val inner = parseExpression()
                skipSpaces()
                if (pos < s.length && s[pos] == ')') pos++
                return inner
            }
            if (ch == '"') {
                pos++
                val start = pos
                while (pos < s.length && s[pos] != '"') pos++
                val txt = s.substring(start, pos)
                if (pos < s.length && s[pos] == '"') pos++
                return FormulaVal.Text(txt)
            }
            if (ch.isDigit() || ch == '.') {
                val start = pos
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                val n = s.substring(start, pos).toDoubleOrNull() ?: return FormulaVal.Err("#ERR")
                return FormulaVal.Num(n)
            }
            if (ch.isLetter() || ch == '$') {
                val start = pos
                while (pos < s.length && (s[pos].isLetterOrDigit() || s[pos] == '$' || s[pos] == '_')) pos++
                val ident = s.substring(start, pos)
                skipSpaces()
                if (pos < s.length && s[pos] == '(') {
                    pos++
                    val argStart = pos
                    var depth = 1
                    var inQuotes = false
                    while (pos < s.length && depth > 0) {
                        val c = s[pos]
                        if (c == '"') inQuotes = !inQuotes
                        else if (!inQuotes) {
                            if (c == '(') depth++
                            else if (c == ')') depth--
                        }
                        if (depth > 0) pos++
                    }
                    val inside = s.substring(argStart, pos)
                    if (pos < s.length && s[pos] == ')') pos++
                    return evalFunction(ident.uppercase(), inside)
                }
                return resolveCellValue(ident, rows, visited)
            }
            return FormulaVal.Err("#ERR")
        }

        private fun evalFunction(name: String, inside: String): FormulaVal {
            val args = splitTopLevelArgs(inside)
            return when (name) {
                "SUM" -> {
                    val nums = args.flatMap { expandArgNumbers(it, rows, visited) }
                    FormulaVal.Num(nums.sum())
                }
                "AVERAGE", "AVG" -> {
                    val nums = args.flatMap { expandArgNumbers(it, rows, visited) }
                    if (nums.isEmpty()) FormulaVal.Err("#DIV/0") else FormulaVal.Num(nums.average())
                }
                "COUNT" -> {
                    val nums = args.flatMap { expandArgNumbers(it, rows, visited) }
                    FormulaVal.Num(nums.size.toDouble())
                }
                "MIN" -> {
                    val nums = args.flatMap { expandArgNumbers(it, rows, visited) }
                    FormulaVal.Num(nums.minOrNull() ?: 0.0)
                }
                "MAX" -> {
                    val nums = args.flatMap { expandArgNumbers(it, rows, visited) }
                    FormulaVal.Num(nums.maxOrNull() ?: 0.0)
                }
                "IF" -> {
                    if (args.size < 2) return FormulaVal.Err("#ERR")
                    val cond = evaluateFormula(args[0], rows, visited)
                    val isTrue = when (cond) {
                        is FormulaVal.Num -> abs(cond.value) > 1e-9
                        is FormulaVal.Text -> cond.value.isNotBlank() && !cond.value.equals("false", true)
                        is FormulaVal.Err -> return cond
                    }
                    val branch = if (isTrue) args[1] else args.getOrNull(2) ?: "0"
                    evaluateFormula(branch, rows, visited)
                }
                else -> FormulaVal.Err("#NAME")
            }
        }
    }
}
