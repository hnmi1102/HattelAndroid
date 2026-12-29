package com.hattel.usbtest

import org.junit.Assert.assertEquals
import org.junit.Test

class AvrIspModeTest {
    @Test
    fun modeValuesMatchV101SessionConstruction() {
        assertEquals(0x00, AvrIspMode.ZIF)
        assertEquals(0x15, AvrIspMode.IDC)
    }
}
