package dev.daniilborovskiy.yandextvremote.remote

/**
 * Pure RCA infrared frame encoder.
 *
 * The `monet` firmware selects `rc_tag_str = rca` and loads
 * `remote_rca_ircus1.tab`. That table contains command bytes and
 * `custom_code = 0x0f`; RCA is a 12-bit address + command frame, followed by
 * its inverted 12-bit copy.
 *
 * Unlike NEC, RCA transmits each bit MSB first and uses a 56 kHz carrier.
 * Timing follows the RCA protocol: 4000 us leader mark, 4000 us leader space,
 * 500 us bit marks, 1000 us space for 0, 2000 us space for 1, 500 us final
 * mark. Key release/repeat handling is left to the app's repeat layer.
 */
object RcaEncoder {

    const val CARRIER_HZ = 56_000
    const val DEFAULT_ADDRESS = 0x0F

    const val LEADER_MARK_US = 4_000
    const val LEADER_SPACE_US = 4_000
    const val BIT_MARK_US = 500
    const val ZERO_SPACE_US = 1_000
    const val ONE_SPACE_US = 2_000

    const val FRAME_BITS = 24
    const val PATTERN_SIZE = 2 + FRAME_BITS * 2 + 1

    /**
     * Encodes one RCA frame as mark/space durations in microseconds.
     *
     * `address` is a 4-bit address. `command` is one byte. The first 12 bits
     * are address + command MSB-first; the second 12 bits are the inverted
     * copy. The frame command values should come from `remote_rca_ircus1.tab`.
     */
    fun encode(command: Int, address: Int = DEFAULT_ADDRESS): IntArray {
        require(command in 0x00..0xFF) { "RCA command must be one byte: $command" }
        require(address in 0x00..0x0F) { "RCA address must be 4 bits: $address" }

        val frame = ((address and 0x0F) shl 8) or (command and 0xFF)
        val inverse = frame.inv() and 0x0FFF

        val pattern = IntArray(PATTERN_SIZE)
        pattern[0] = LEADER_MARK_US
        pattern[1] = LEADER_SPACE_US

        var index = 2
        for (bitIndex in 11 downTo 0) {
            val bit = (frame shr bitIndex) and 1
            pattern[index++] = BIT_MARK_US
            pattern[index++] = if (bit == 1) ONE_SPACE_US else ZERO_SPACE_US
        }
        for (bitIndex in 11 downTo 0) {
            val bit = (inverse shr bitIndex) and 1
            pattern[index++] = BIT_MARK_US
            pattern[index++] = if (bit == 1) ONE_SPACE_US else ZERO_SPACE_US
        }
        pattern[index] = BIT_MARK_US
        return pattern
    }
}
