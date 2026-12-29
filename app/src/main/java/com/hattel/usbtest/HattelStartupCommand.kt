package com.hattel.usbtest

/**
 * Pure startup command builders recovered from V101.
 * Returned arrays are Hattel command frames, not AVR SPI instructions.
 * They are intentionally not transmitted by the Android app.
 */
internal object HattelStartupCommand {
    /** Read the one-byte status selector used by V101 initialization and LED-state check. */
    fun readStatus36(): ByteArray = HattelFrameCodec.encode(0xA1, byteArrayOf(0x36))

    /** Ensure the controller's LED output mode as done by V101 initialization. */
    fun ensureLedOutput(): ByteArray =
        HattelFrameCodec.encode(0xA2, byteArrayOf(0x37, 0x04))

    /** Ask the controller to ensure its main program is active. */
    fun ensureMainProgram(): ByteArray = HattelFrameCodec.encode(0xA4)
}
