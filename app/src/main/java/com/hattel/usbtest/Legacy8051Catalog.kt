package com.hattel.usbtest

/** Verified memory summary for Hattel-listed AT89S serial-programming targets. */
internal object Legacy8051Catalog {
    data class Device(
        val model: String,
        val flashBytes: Int,
        val internalRamBytes: Int,
        val eepromBytes: Int? = null
    )

    // Memory sizes from Microchip AT89S51/S52/S53 datasheets.
    val devices = listOf(
        Device("AT89S51", 4 * 1024, 128),
        Device("AT89S52", 8 * 1024, 256),
        Device("AT89S53", 12 * 1024, 256)
    )
}
