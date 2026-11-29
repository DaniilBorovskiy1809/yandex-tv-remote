package dev.daniilborovskiy.yandextvremote.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RcaEncoderTest {

    @Test
    fun `power frame uses RCA carrier and 51 entries`() {
        val pattern = RcaEncoder.encode(command = 0x2A)

        assertEquals(56_000, RcaEncoder.CARRIER_HZ)
        assertEquals(RcaEncoder.PATTERN_SIZE, pattern.size)
        assertEquals(RcaEncoder.LEADER_MARK_US, pattern[0])
        assertEquals(RcaEncoder.LEADER_SPACE_US, pattern[1])
        assertEquals(RcaEncoder.BIT_MARK_US, pattern.last())
    }

    @Test
    fun `power frame is address plus command then inverted copy MSB first`() {
        val pattern = RcaEncoder.encode(command = 0x2A, address = 0x0F)
        val bits = decodeBits(pattern)

        // 0x0F << 8 | 0x2A = 0xF2A; inverse 12-bit = 0x0D5.
        assertEquals(0x0F2A, bits.take(12).fold(0) { acc, bit -> (acc shl 1) or bit })
        assertEquals(0x0D5, bits.drop(12).fold(0) { acc, bit -> (acc shl 1) or bit })
    }

    @Test
    fun `zero bit has shorter space than one bit`() {
        val pattern = RcaEncoder.encode(command = 0x00, address = 0x00)
        val spaces = (3 until pattern.size - 1 step 2).map { pattern[it] }

        assertTrue(spaces.all { it == RcaEncoder.ZERO_SPACE_US || it == RcaEncoder.ONE_SPACE_US })
        assertEquals(RcaEncoder.ZERO_SPACE_US, spaces.first())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `command wider than one byte is rejected`() {
        RcaEncoder.encode(command = 0x100)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `address wider than four bits is rejected`() {
        RcaEncoder.encode(command = 0x2A, address = 0x10)
    }

    private fun decodeBits(pattern: IntArray): List<Int> {
        assertEquals(RcaEncoder.PATTERN_SIZE, pattern.size)
        val bits = mutableListOf<Int>()
        var index = 2
        while (index + 1 < pattern.size) {
            assertEquals(RcaEncoder.BIT_MARK_US, pattern[index])
            bits += when (pattern[index + 1]) {
                RcaEncoder.ZERO_SPACE_US -> 0
                RcaEncoder.ONE_SPACE_US -> 1
                else -> error("unexpected space ${pattern[index + 1]} at $index")
            }
            index += 2
        }
        return bits
    }
}
