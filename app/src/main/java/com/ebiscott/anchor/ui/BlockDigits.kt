package com.ebiscott.anchor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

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

        val block = size.height / 5f
        val blockGap = block * 0.16f
        val glyphGap = block * 0.65f
        val glyphWidths = glyphs.map { glyph ->
            val columns = glyph.first().length
            columns * block + (columns - 1) * blockGap
        }
        val totalWidth = glyphWidths.sum() + glyphGap * (glyphs.size - 1)
        var x = (size.width - totalWidth) / 2f

        glyphs.forEachIndexed { glyphIndex, glyph ->
            glyph.forEachIndexed { row, pattern ->
                pattern.forEachIndexed { column, bit ->
                    if (bit == '1') {
                        drawRect(
                            color = color,
                            topLeft = Offset(
                                x = x + column * (block + blockGap),
                                y = row * (block + blockGap)
                            ),
                            size = Size(block, block)
                        )
                    }
                }
            }
            x += glyphWidths[glyphIndex] + glyphGap
        }
    }
}
