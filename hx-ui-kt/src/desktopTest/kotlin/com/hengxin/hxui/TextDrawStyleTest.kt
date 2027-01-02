package com.hengxin.hxui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

// HX-AIOA#2642: 安卓上 TextMeasurer 缓存让同一串字的各次排版共用一支画笔, drawText 不给 drawStyle 时沿用上一次的 (描边串到填字, 字糊成一团);
// 桌面把 null 当填充, 截图测不出。所以库里凡是描边画字的文件, 每个 drawText 都要显式写 drawStyle。
class TextDrawStyleTest {
    @Test
    fun 描边画字的文件每个drawText都显式给画法() {
        val src = File("src/commonMain/kotlin").walkTopDown().filter { it.extension == "kt" }.toList()
        assertTrue(src.isNotEmpty(), "没找到源码 (工作目录 ${File(".").absolutePath})")
        val bad = src.flatMap { f ->
            val lines = f.readLines()
            if (lines.none { "drawText(" in it && "Stroke(" in it }) emptyList()
            else lines.withIndex().filter { (_, l) -> "drawText(" in l && !l.trimStart().startsWith("import") && "drawStyle =" !in l }.map { (i, l) -> "${f.name}:${i + 1}: ${l.trim()}" }
        }
        assertTrue(bad.isEmpty(), "描边画字的文件里这些 drawText 没给 drawStyle:\n" + bad.joinToString("\n"))
    }
}
