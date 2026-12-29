package com.hattel.usbtest

import org.junit.Assert.*
import org.junit.Test

class Atmega16FirmwarePreflightTest {
    private fun hex(vararg data: Int): String {
        val count = data.size
        val bytes = listOf(count, 0, 0, 0) + data.toList()
        val checksum = (-bytes.sum()) and 0xFF
        return ":" + (bytes + checksum).joinToString("") { "%02X".format(it) } + "\n:00000001FF"
    }

    @Test fun acceptsImageInsideFlash() {
        val image = IntelHexParser.parse(hex(0x11, 0x22, 0x33))
        val result = Atmega16FirmwarePreflight.validateFlashImage(image)
        assertTrue(result.fits)
        assertEquals(3, result.usedBytes)
    }

    @Test fun rejectsAddressOutside16KbFlash() {
        val line = ":01004000427D\n:00000001FF"
        val image = IntelHexParser.parse(line)
        assertFalse(Atmega16FirmwarePreflight.validateFlashImage(image).fits)
    }

    @Test fun rejectsEmptyImage() {
        val image = IntelHexParser.parse(":00000001FF")
        assertFalse(Atmega16FirmwarePreflight.validateFlashImage(image).fits)
    }
}
