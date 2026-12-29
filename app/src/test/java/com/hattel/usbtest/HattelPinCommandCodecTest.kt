package com.hattel.usbtest

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HattelPinCommandCodecTest {
    @Test
    fun buildsA2AndA3PinCommands() {
        assertArrayEquals(
            byteArrayOf(0x7E, 0xA2.toByte(), 0x37, 0x04),
            HattelPinCommandCodec.encode(0xA2, 0x37, 0x04)
        )
        assertArrayEquals(
            byteArrayOf(0x7E, 0xA3.toByte(), 0x38, 0xFE.toByte()),
            HattelPinCommandCodec.encode(0xA3, 0x38, 0xFE)
        )
    }

    @Test
    fun batchKeepsCommandsAsSeparateFrames() {
        val frames = HattelPinCommandCodec.encodeBatch(
            listOf(Triple(0xA2, 0x37, 0x04), Triple(0xA3, 0x38, 0xFE))
        )
        assertArrayEquals(byteArrayOf(0x7E, 0xA2.toByte(), 0x37, 0x04), frames[0])
        assertArrayEquals(byteArrayOf(0x7E, 0xA3.toByte(), 0x38, 0xFE.toByte()), frames[1])
    }

    @Test
    fun rejectsOtherOpcodes() {
        assertThrows(IllegalArgumentException::class.java) {
            HattelPinCommandCodec.encode(0xA1, 0x37, 0x04)
        }
    }
}
