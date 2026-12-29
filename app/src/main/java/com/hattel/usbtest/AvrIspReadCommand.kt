package com.hattel.usbtest

/**
 * Pure AVR ISP read-instruction builders recovered from V101 disassembly.
 *
 * These are target-side SPI instructions, NOT Hattel USB frames. They must only
 * be passed through a verified Hattel data-mode transport. This class is not
 * connected to USB and sends no bytes to hardware.
 */
internal object AvrIspReadCommand {
    private fun byteValue(value: Int, name: String): Int {
        require(value in 0..0xFF) { "$name must be in 0..255" }
        return value
    }

    /**
     * Read one Flash byte at a byte address below 128 KiB.
     * AVR ISP uses a word address and selects low/high byte using address bit 0.
     * Larger devices require the separate extended-address instruction.
     */
    fun flashByte(byteAddress: Int): ByteArray {
        require(byteAddress in 0..0x1FFFF) {
            "Flash byte address requires extended addressing or is out of range"
        }
        val command = 0x20 or ((byteAddress and 1) shl 3)
        val wordAddress = byteAddress ushr 1
        return byteArrayOf(
            command.toByte(),
            ((wordAddress ushr 8) and 0xFF).toByte(),
            (wordAddress and 0xFF).toByte(),
            0x00
        )
    }

    /** Read one EEPROM byte. */
    fun eepromByte(byteAddress: Int): ByteArray {
        require(byteAddress in 0..0xFFFF) { "EEPROM byte address must be in 0..65535" }
        return byteArrayOf(
            0xA0.toByte(),
            ((byteAddress ushr 8) and 0xFF).toByte(),
            (byteAddress and 0xFF).toByte(),
            0x00
        )
    }

    /** Read one signature byte; index is the third SPI command byte. */
    fun signatureByte(index: Int): ByteArray {
        byteValue(index, "signature index")
        return byteArrayOf(0x30, 0x00, index.toByte(), 0x00)
    }

    /** Read one calibration byte; index is the third SPI command byte. */
    fun calibrationByte(index: Int): ByteArray {
        byteValue(index, "calibration index")
        return byteArrayOf(0x38, 0x00, index.toByte(), 0x00)
    }

    /** Read the lock byte. */
    fun lockByte(): ByteArray = byteArrayOf(0x58, 0x00, 0x00, 0x00)
}
