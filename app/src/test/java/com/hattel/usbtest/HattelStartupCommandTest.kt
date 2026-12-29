package com.hattel.usbtest

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class HattelStartupCommandTest {
    @Test
    fun buildsStatus36Command() {
        assertArrayEquals(
            byteArrayOf(0x7E, 0xA1.toByte(), 0x36),
            HattelStartupCommand.readStatus36()
        )
    }

    @Test
    fun buildsLedOutputInitializationCommand() {
        assertArrayEquals(
            byteArrayOf(0x7E, 0xA2.toByte(), 0x37, 0x04),
            HattelStartupCommand.ensureLedOutput()
        )
    }

    @Test
    fun buildsEnsureMainProgramCommand() {
        assertArrayEquals(
            byteArrayOf(0x7E, 0xA4.toByte()),
            HattelStartupCommand.ensureMainProgram()
        )
    }
}
