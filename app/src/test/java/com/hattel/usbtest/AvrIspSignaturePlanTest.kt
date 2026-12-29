package com.hattel.usbtest

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class AvrIspSignaturePlanTest {
    @Test
    fun createsThreeReadOnlySignatureInstructionsInOrder() {
        val commands = AvrIspSignaturePlan.commands()
        assertEquals(3, commands.size)
        assertArrayEquals(byteArrayOf(0x30, 0x00, 0x00, 0x00), commands[0])
        assertArrayEquals(byteArrayOf(0x30, 0x00, 0x01, 0x00), commands[1])
        assertArrayEquals(byteArrayOf(0x30, 0x00, 0x02, 0x00), commands[2])
    }

    @Test
    fun decodesKnownSignatureFromExactlyThreeBytes() {
        val result = AvrIspSignaturePlan.decode(byteArrayOf(0x1E, 0x95.toByte(), 0x0F))
        assertEquals("ATmega328P", result?.model)
    }

    @Test
    fun unknownSignatureDoesNotGuessDevice() {
        assertNull(AvrIspSignaturePlan.decode(byteArrayOf(0x00, 0x00, 0x00)))
    }

    @Test
    fun rejectsShortOrLongSignature() {
        assertThrows(IllegalArgumentException::class.java) {
            AvrIspSignaturePlan.decode(byteArrayOf(0x1E, 0x95.toByte()))
        }
        assertThrows(IllegalArgumentException::class.java) {
            AvrIspSignaturePlan.format(byteArrayOf(0x1E, 0x95.toByte(), 0x0F, 0x00))
        }
    }

    @Test
    fun formatsSignatureAsUppercaseHex() {
        assertEquals("1E 95 0F", AvrIspSignaturePlan.format(byteArrayOf(0x1E, 0x95.toByte(), 0x0F)))
    }
}
