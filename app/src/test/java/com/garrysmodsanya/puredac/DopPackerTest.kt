package com.garrysmodsanya.puredac

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DopPackerTest {
    @Test
    fun packsStereoFrameWithMarker05() {
        val packed = DopPacker.packStereoFrame(
            0x11, 0x22, 0x33, 0x44, markerA = true
        )
        assertArrayEquals(
            byteArrayOf(0x11, 0x22, 0x05, 0x33, 0x44, 0x05),
            packed
        )
    }

    @Test
    fun alternatesMarkersForConsecutiveFrames() {
        val packed = DopPacker.packStereo(
            left = byteArrayOf(1, 2, 3, 4),
            right = byteArrayOf(5, 6, 7, 8)
        )
        assertArrayEquals(
            byteArrayOf(1, 2, 0x05, 5, 6, 0x05, 3, 4, 0xFA.toByte(), 7, 8, 0xFA.toByte()),
            packed
        )
        assertEquals(12, packed.size)
    }

    @Test
    fun canStartWithAlternateMarker() {
        val packed = DopPacker.packStereo(
            left = byteArrayOf(1, 2, 3, 4),
            right = byteArrayOf(5, 6, 7, 8),
            firstMarkerA = false
        )
        assertEquals(0xFA.toByte(), packed[2])
        assertEquals(0x05.toByte(), packed[8])
    }

    @Test
    fun rejectsUnequalChannelLengths() {
        assertThrows(IllegalArgumentException::class.java) {
            DopPacker.packStereo(byteArrayOf(1, 2), byteArrayOf(1, 2, 3, 4))
        }
    }

    @Test
    fun rejectsOddChannelLength() {
        assertThrows(IllegalArgumentException::class.java) {
            DopPacker.packStereo(byteArrayOf(1, 2, 3), byteArrayOf(1, 2, 3))
        }
    }
}
