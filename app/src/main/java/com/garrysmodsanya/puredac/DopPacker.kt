package com.garrysmodsanya.puredac

/**
 * Packs two DSD bytes per channel into one stereo 24-bit DoP carrier frame.
 *
 * The returned bytes are interleaved little-endian PCM: L low, L high,
 * marker, R low, R high, marker. This is only a framing primitive; callers
 * must still negotiate a compatible USB PCM mode and preserve DSD byte order.
 */
internal object DopPacker {
    private const val MARKER_A = 0x05
    private const val MARKER_B = 0xFA

    fun packStereoFrame(
        leftFirst: Byte,
        leftSecond: Byte,
        rightFirst: Byte,
        rightSecond: Byte,
        markerA: Boolean
    ): ByteArray {
        val marker = if (markerA) MARKER_A else MARKER_B
        return byteArrayOf(
            leftFirst,
            leftSecond,
            marker.toByte(),
            rightFirst,
            rightSecond,
            marker.toByte()
        )
    }

    /**
     * Packs a sequence of stereo DSD frames. Inputs must contain equal,
     * non-empty channel data with two DSD bytes per output DoP frame.
     */
    fun packStereo(
        left: ByteArray,
        right: ByteArray,
        firstMarkerA: Boolean = true
    ): ByteArray {
        require(left.isNotEmpty() && right.isNotEmpty()) { "DSD channel data must not be empty" }
        require(left.size == right.size) { "Left and right DSD channels must have equal lengths" }
        require(left.size % 2 == 0) { "DSD channel data length must be divisible by two" }

        val frames = left.size / 2
        val output = ByteArray(frames * 6)
        for (frame in 0 until frames) {
            val packed = packStereoFrame(
                left[frame * 2],
                left[frame * 2 + 1],
                right[frame * 2],
                right[frame * 2 + 1],
                markerA = if (frame % 2 == 0) firstMarkerA else !firstMarkerA
            )
            packed.copyInto(output, destinationOffset = frame * 6)
        }
        return output
    }
}
