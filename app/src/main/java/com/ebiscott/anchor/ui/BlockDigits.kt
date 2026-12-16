package com.ebiscott.anchor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlin.math.min

internal object BlockFont {
    private val glyphs = mapOf(
        '0' to listOf("111", "101", "101", "101", "111"),
        '1' to listOf("010", "110", "010", "010", "111"),
        '2' to listOf("111", "001", "111", "100", "111"),
        '3' to listOf("111", "001", "111", "001", "111"),
        '4' to listOf("101", "101", "111", "001", "001"),
        '5' to listOf("111", "100", "111", "001", "111"),
        '6' to listOf("111", "100", "111", "101", "111"),
        '7' to listOf("111", "001", "001", "001", "001"),
        '8' to listOf("111", "101", "111", "101", "111"),
        '9' to listOf("111", "101", "111", "001", "111"),
        ':' to listOf("0", "1", "0", "1", "0"),
        'D' to listOf("110", "101", "101", "101", "110"),
        'O' to listOf("111", "101", "101", "101", "111"),
        'N' to listOf("101", "111", "111", "101", "101"),
        'E' to listOf("111", "100", "110", "100", "111"),
        ' ' to listOf("0", "0", "0", "0", "0")
    )

    fun glyph(character: Char): List<String> = glyphs[character] ?: glyphs.getValue(' ')
}

@Composable
fun BlockDigits(
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val glyphs = value.map(BlockFont::glyph)
        if (glyphs.isEmpty()) return@Canvas

        val blockGapRatio = 0.16f
        val glyphGapRatio = 0.65f
        val rowsInBlocks = 5f + 4f * blockGapRatio
        val glyphColumns = glyphs.sumOf { glyph -> glyph.first().length }
        val columnGaps = glyphs.sumOf { glyph -> glyph.first().length - 1 }
        val columnsInBlocks = glyphColumns +
            columnGaps * blockGapRatio +
            (glyphs.size - 1) * glyphGapRatio
        val block = min(size.width / columnsInBlocks, size.height / rowsInBlocks)
        val blockGap = block * blockGapRatio
        val glyphGap = block * glyphGapRatio
        val totalWidth = columnsInBlocks * block
        val totalHeight = rowsInBlocks * block
        var x = (size.width - totalWidth) / 2f
        val top = (size.height - totalHeight) / 2f

        glyphs.forEachIndexed { glyphIndex, glyph ->
            glyph.forEachIndexed { row, pattern ->
                pattern.forEachIndexed { column, bit ->
                    if (bit == '1') {
                        drawRect(
                            color = color,
                            topLeft = Offset(
                                x = x + column * (block + blockGap),
                                y = top + row * (block + blockGap)
                            ),
                            size = Size(block, block)
                        )
                    }
                }
            }
            val columns = glyph.first().length
            x += columns * block + (columns - 1) * blockGap + glyphGap
        }
    }
}
