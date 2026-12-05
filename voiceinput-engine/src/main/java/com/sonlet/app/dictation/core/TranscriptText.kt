package com.sonlet.app.dictation.core

/**
 * 纯字符串层面的转写拼接规则(不依赖 Compose,SDK api 模块可用)。
 *
 * 规则见 PRD §12.1:汉字↔汉字不加空格;拉丁与文字字符邻接补一个空格;
 * 句界标点后接文字字符补空格;小数/版本号(`3.` + `5`)不补。
 */
object TranscriptText {

    /** P1 分段转写结果拼接(FR-106):按邻接空格规则连接,忽略空段 */
    fun join(a: String, b: String): String {
        if (a.isEmpty()) return b
        if (b.isEmpty()) return a
        val space = spacingBetween(a.last(), b.first()) || sentenceGap(a, b)
        return if (space) "$a $b" else a + b
    }

    /** 两字符邻接处是否需要一个空格 */
    fun spacingBetween(prev: Char, next: Char): Boolean {
        val prevLatin = prev.isLatinLetterOrDigit()
        val nextLatin = next.isLatinLetterOrDigit()
        val prevHan = prev.isHanIdeograph()
        val nextHan = next.isHanIdeograph()
        return when {
            prevHan && nextHan -> false
            (prevLatin || prevHan) && (nextLatin || nextHan) -> true
            else -> false
        }
    }

    /**
     * 句界是否需要空格(仅看 [before] 末字符与 [after] 首字符):
     * - 英文句末标点 `.!?`:后接文字字符时补空格;`3.` + `5` 这类小数/版本号不补
     * - 中文句末标点 `。！？`:只在后接拉丁字母或数字时补空格
     */
    fun sentenceGap(before: String, after: String): Boolean {
        val prev = before.last()
        val next = after.first()
        return when (prev) {
            '.', '!', '?' -> {
                val decimal = prev == '.' &&
                    before.getOrNull(before.length - 2)?.isDigit() == true &&
                    next.isDigit()
                !decimal && (next.isLatinLetterOrDigit() || next.isHanIdeograph())
            }
            '。', '！', '？' -> next.isLatinLetterOrDigit()
            else -> false
        }
    }

    private fun Char.isLatinLetterOrDigit(): Boolean =
        (this in 'a'..'z') || (this in 'A'..'Z') || (this in '0'..'9')
}
