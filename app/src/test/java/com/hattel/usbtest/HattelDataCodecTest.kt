package com.hattel.usbtest

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class HattelDataCodecTest {
    @Test
    fun leavesOrdinaryBytesUnchanged() {
        assertArrayEquals(
            byteArrayOf(0x01, 0x02, 0x7F),
            HattelDataCodec.escapePayload(byteArrayOf(0x01, 0x02, 0x7F))
        )
    }

    @Test
    fun duplicatesEveryFrameMarker() {
        assertArrayEquals(
            byteArrayOf(0x7E, 0x7E, 0x01, 0x7E, 0x7E),
            HattelDataCodec.escapePayload(byteArrayOf(0x7E, 0x01, 0x7E))
        )
    }

    @Test
    fun handlesEmptyPayload() {
        assertArrayEquals(byteArrayOf(), HattelDataCodec.escapePayload(byteArrayOf()))
    }

    @Test
    fun buildsRawZifAndIdcModeTransitions() {
        assertArrayEquals(byteArrayOf(0x7E, 0x19, 0x00), HattelDataCodec.enterMode(AvrIspMode.ZIF))
        assertArrayEquals(byteArrayOf(0x7E, 0x19, 0x15), HattelDataCodec.enterMode(AvrIspMode.IDC))
        assertArrayEquals(byteArrayOf(0x7E, 0xE7.toByte()), HattelDataCodec.exitMode())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidMode() {
        HattelDataCodec.enterMode(256)
    }
}
