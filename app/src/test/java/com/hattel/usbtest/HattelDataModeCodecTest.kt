package com.hattel.usbtest

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class HattelDataModeCodecTest {
    @Test
    fun enterUsesRawThreeByteControlSequence() {
        assertArrayEquals(byteArrayOf(0x7E, 0x19, 0x15), HattelDataModeCodec.enter(0x15))
    }

    @Test
    fun exitUsesRawTwoByteControlSequence() {
        assertArrayEquals(byteArrayOf(0x7E, 0xE7.toByte()), HattelDataModeCodec.exit())
    }

    @Test
    fun escapesOnlyMarkerBytesAndPreservesOrder() {
        assertArrayEquals(
            byteArrayOf(0x01, 0x7E, 0x7E, 0x02, 0x7E, 0x7E),
            HattelDataModeCodec.escapePayload(byteArrayOf(0x01, 0x7E, 0x02, 0x7E))
        )
    }

    @Test
    fun emptyPayloadRemainsEmpty() {
        assertArrayEquals(byteArrayOf(), HattelDataModeCodec.escapePayload(byteArrayOf()))
    }
}
