// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.otp

/** Finds a one-time code in notification text. Pure Kotlin, keeps nothing. */
object OtpExtractor {
    private val KEYWORD = Regex(
        """\b(?:otp|codes?|verification|verify|passcode|pin|one[- ]time|log ?in|security|authenticat\w*|confirm\w*)\b""",
        RegexOption.IGNORE_CASE
    )

    // not part of a longer number/word/date/decimal/phone; tail rejects "-4567", ".00", " 43210", "%"
    private const val LEAD = """(?<![\w.,/#\x24\u20B9\u00A3\u20AC+-])(?<!\d[ -])"""
    private const val TAIL = """(?![\w%/]|[.,-]\d|[ -]\d{3})"""
    private val DIGITS = Regex(LEAD + """(\d{3}[ -]\d{3}|\d{4}[ -]\d{4}|\d{2}(?: \d{2}){1,3}|\d{4,8})""" + TAIL)
    // "G-123456", "OTP-123456"
    private val PREFIXED = Regex("""(?<![\w-])[A-Za-z]{1,3}-(\d{4,8})""" + TAIL)
    // case-sensitive code part so words like "expires" never match
    private val ALNUM = Regex("""(?i:\b(?:otp|code|pin|passcode)\b)[\s:\-]*(?:(?i:is|are)\b[\s:\-]*)?([A-Z0-9]{4,8})\b""")

    private val CURRENCY_BEFORE = Regex("""(?:\brs\.?|\binr|\busd|\beur|\x24|\u20B9|\u20AC|\u00A3)\s*-?\z""", RegexOption.IGNORE_CASE)
    private val ORDER_BEFORE = Regex(
        """\b(?:orders?|ref|txn|trans\w*|id|invoice|a/c|acct|account|booking|tracking)\b\W{0,3}(?:no\b\.?|number|id)?\W{0,3}\z""",
        RegexOption.IGNORE_CASE
    )
    private val UNIT_AFTER = Regex(
        """\A\s*(?:%|(?:mins?|minutes?|hrs?|hours?|secs?|seconds?|rupees|rs)\b)""", RegexOption.IGNORE_CASE
    )
    private val AFTER_KEYWORD = Regex(
        """\b(?:otp|codes?|pin|passcode)\b[\s:\-]*(?:(?:is|are)\b[\s:\-]*)?\z""", RegexOption.IGNORE_CASE
    )
    private val PROMO = Regex("""\b(?:coupon|promo\w*|discount|voucher|cashback)\b|% off""", RegexOption.IGNORE_CASE)

    fun extract(text: String): String? {
        val keywords = KEYWORD.findAll(text).map { it.range }.toList()
        if (keywords.isEmpty()) return null
        var best: String? = null
        var bestScore = Int.MAX_VALUE
        fun offer(code: String, range: IntRange, penalty: Int) {
            val score = keywords.minOf { k ->
                when {
                    k.last < range.first -> range.first - k.last - 1
                    k.first > range.last -> k.first - range.last - 1
                    else -> 0
                }
            } + penalty
            if (score < bestScore) { best = code; bestScore = score }
        }

        for (m in DIGITS.findAll(text) + PREFIXED.findAll(text)) {
            val g = m.groups[1]!!
            val code = g.value.filter(Char::isDigit)
            val before = text.substring(0, g.range.first)
            if (CURRENCY_BEFORE.containsMatchIn(before) || ORDER_BEFORE.containsMatchIn(before)) continue
            if (UNIT_AFTER.containsMatchIn(text.substring(g.range.last + 1))) continue
            // a bare year is not a code, unless it directly follows "OTP is"/"code:"
            if (code.length == 4 && code.toInt() in 1900..2099 && !AFTER_KEYWORD.containsMatchIn(before)) continue
            offer(code, g.range, when (code.length) { 6 -> 0; 4 -> 10; else -> 20 })
        }
        if (!PROMO.containsMatchIn(text)) {
            for (m in ALNUM.findAll(text)) {
                val g = m.groups[1]!!
                if (g.value.any(Char::isDigit) && g.value.any(Char::isLetter)) offer(g.value, g.range, 0)
            }
        }
        return best
    }
}
