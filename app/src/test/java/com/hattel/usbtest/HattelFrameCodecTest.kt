package com.hattel.usbtest

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class HattelFrameCodecTest {
    @Test
    fun encodesCommandAndPayloadWithLeadingMarker() {
        val actual = HattelFrameCodec.encode(0x90, byteArrayOf(0x01))
        assertArrayEquals(
            byteArrayOf(0x7E, 0x90.toByte(), 0x01),
            actual
        )
    }

    @Test
    fun escapesMarkerInCommandAndPayload() {
        val actual = HattelFrameCodec.encode(0x7E, byteArrayOf(0x10, 0x7E.toByte()))
        assertArrayEquals(
            byteArrayOf(0x7E, 0x7E, 0x7E, 0x10, 0x7E, 0x7E),
            actual
        )
    }

    @Test
    fun encodesObservedGetMemoryCommandShape() {
        val actual = HattelFrameCodec.encode(0xA1, byteArrayOf(0x36))
        assertArrayEquals(
            byteArrayOf(0x7E, 0xA1.toByte(), 0x36),
            actual
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCommandOutsideByteRange() {
        HattelFrameCodec.encode(0x100)
    }
}
