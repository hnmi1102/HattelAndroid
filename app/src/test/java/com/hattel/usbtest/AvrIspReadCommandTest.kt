package com.hattel.usbtest

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AvrIspReadCommandTest {
    @Test
    fun flashReadSelectsLowAndHighByte() {
        assertArrayEquals(
            byteArrayOf(0x20, 0x00, 0x00, 0x00),
            AvrIspReadCommand.flashByte(0)
        )
        assertArrayEquals(
            byteArrayOf(0x28, 0x00, 0x00, 0x00),
            AvrIspReadCommand.flashByte(1)
        )
        assertArrayEquals(
            byteArrayOf(0x20, 0x01, 0x00, 0x00),
            AvrIspReadCommand.flashByte(0x200)
        )
    }

    @Test
    fun eepromReadUsesA0AndBigEndianAddress() {
        assertArrayEquals(
            byteArrayOf(0xA0.toByte(), 0x12, 0x34, 0x00),
            AvrIspReadCommand.eepromByte(0x1234)
        )
    }

    @Test
    fun signatureAndCalibrationReadCommands() {
        assertArrayEquals(
            byteArrayOf(0x30, 0x00, 0x02, 0x00),
            AvrIspReadCommand.signatureByte(2)
        )
        assertArrayEquals(
            byteArrayOf(0x38, 0x00, 0x01, 0x00),
            AvrIspReadCommand.calibrationByte(1)
        )
    }

    @Test
    fun lockReadCommandIsFixed() {
        assertArrayEquals(
            byteArrayOf(0x58, 0x00, 0x00, 0x00),
            AvrIspReadCommand.lockByte()
        )
    }

    @Test
    fun rejectsUnsupportedAddressRanges() {
        assertThrows(IllegalArgumentException::class.java) {
            AvrIspReadCommand.flashByte(0x20000)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AvrIspReadCommand.eepromByte(0x10000)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AvrIspReadCommand.signatureByte(256)
        }
    }

    @Test
    fun fuseReadCommandsMatchV101Table() {
        assertArrayEquals(byteArrayOf(0x50, 0x00, 0x00, 0x00), AvrIspReadCommand.fuseByte(0))
        assertArrayEquals(byteArrayOf(0x58, 0x08, 0x00, 0x00), AvrIspReadCommand.fuseByte(1))
        assertArrayEquals(byteArrayOf(0x50, 0x08, 0x00, 0x00), AvrIspReadCommand.fuseByte(2))
    }

    @Test
    fun rejectsUnknownFuseIndex() {
        assertThrows(IllegalArgumentException::class.java) {
            AvrIspReadCommand.fuseByte(3)
        }
    }

    @Test
    fun extendedFlashAddressUses4DInstruction() {
        assertArrayEquals(
            byteArrayOf(0x4D, 0x00, 0x01, 0x00),
            AvrIspReadCommand.flashExtendedAddress(1)
        )
    }
}
