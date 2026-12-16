package com.ebiscott.anchor.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockFontTest {
    @Test
    fun digitsUseThreeByFiveGrid() {
        ('0'..'9').forEach { digit ->
            val glyph = BlockFont.glyph(digit)
            assertEquals(5, glyph.size)
            glyph.forEach { row -> assertEquals(3, row.length) }
        }
    }

    @Test
    fun colonUsesSingleColumn() {
        val glyph = BlockFont.glyph(':')
        assertEquals(5, glyph.size)
        glyph.forEach { row -> assertEquals(1, row.length) }
    }

    @Test
    fun doneLettersUseThreeByFiveGrid() {
        "DONE".forEach { letter ->
            val glyph = BlockFont.glyph(letter)
            assertEquals(5, glyph.size)
            glyph.forEach { row -> assertEquals(3, row.length) }
        }
    }

    @Test
    fun unsupportedCharacterFallsBackToBlank() {
        assertEquals(BlockFont.glyph(' '), BlockFont.glyph('x'))
    }

    @Test
    fun glyphsOnlyContainBlockBits() {
        "0123456789: ".forEach { character ->
            BlockFont.glyph(character).forEach { row ->
                assertTrue(row.all { bit -> bit == '0' || bit == '1' })
            }
        }
    }
}
