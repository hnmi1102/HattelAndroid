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
}
