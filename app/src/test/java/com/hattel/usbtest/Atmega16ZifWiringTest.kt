package com.hattel.usbtest

import org.junit.Assert.assertEquals
import org.junit.Test

class Atmega16ZifWiringTest {
    @Test
    fun ispSignalsMatchV101EmbeddedZifAndPinoutTables() {
        assertEquals(6, Atmega16ZifWiring.MOSI_TARGET_PIN)
        assertEquals("PB5", Atmega16ZifWiring.MOSI_BOARD_LINE)
        assertEquals(7, Atmega16ZifWiring.MISO_TARGET_PIN)
        assertEquals("PB0", Atmega16ZifWiring.MISO_BOARD_LINE)
        assertEquals(8, Atmega16ZifWiring.SCK_TARGET_PIN)
        assertEquals("PD7", Atmega16ZifWiring.SCK_BOARD_LINE)
        assertEquals(9, Atmega16ZifWiring.RESET_TARGET_PIN)
        assertEquals("PD5", Atmega16ZifWiring.RESET_BOARD_LINE)
        assertEquals(10, Atmega16ZifWiring.VCC_TARGET_PIN)
        assertEquals("PD6", Atmega16ZifWiring.VCC_BOARD_LINE)
        assertEquals(11, Atmega16ZifWiring.GND_TARGET_PIN)
        assertEquals("GND", Atmega16ZifWiring.GND_BOARD_LINE)
        assertEquals(13, Atmega16ZifWiring.XTAL1_TARGET_PIN)
        assertEquals("PD4", Atmega16ZifWiring.XTAL1_BOARD_LINE)
    }
}
