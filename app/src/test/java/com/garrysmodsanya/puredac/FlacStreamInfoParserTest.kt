package com.garrysmodsanya.puredac

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlacStreamInfoParserTest {
    @Test
    fun parses192KhzStereo24BitStreamInfo() {
        val header = streamInfoHeader(sampleRate = 192000, channels = 2, bitDepth = 24)

        val info = FlacStreamInfoParser.parse(header)

        assertEquals(192000, info?.sampleRate)
        assertEquals(2, info?.channels)
        assertEquals(24, info?.bitDepth)
    }

    @Test
    fun parses441KhzStereo16BitStreamInfo() {
        val info = FlacStreamInfoParser.parse(
            streamInfoHeader(sampleRate = 44100, channels = 2, bitDepth = 16)
        )

        assertEquals(44100, info?.sampleRate)
        assertEquals(2, info?.channels)
        assertEquals(16, info?.bitDepth)
    }

    @Test
    fun rejectsNonFlacHeader() {
        assertNull(FlacStreamInfoParser.parse(ByteArray(42)))
    }

    @Test
    fun rejectsTruncatedHeader() {
        assertNull(FlacStreamInfoParser.parse(byteArrayOf(0x66, 0x4C, 0x61, 0x43)))
    }

    private fun streamInfoHeader(sampleRate: Int, channels: Int, bitDepth: Int): ByteArray {
        val header = ByteArray(42)
        header[0] = 0x66
        header[1] = 0x4C
        header[2] = 0x61
        header[3] = 0x43
        header[4] = 0 // STREAMINFO metadata block
        header[5] = 0
        header[6] = 0
        header[7] = 34

        val packed =
            (sampleRate.toLong() shl 44) or
                ((channels - 1L) shl 41) or
                ((bitDepth - 1L) shl 36)

        for (index in 0 until 8) {
            val shift = 56 - (index * 8)
            header[18 + index] = ((packed ushr shift) and 0xFF).toByte()
        }
        return header
    }
}
