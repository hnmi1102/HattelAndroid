package com.hattel.usbtest

/**
 * ATmega16 DIP-40 to Hattel programmer ZIF-board signal mapping recovered
 * by combining V101's embedded atmega16.pinout.txt and board.zif table.
 *
 * These are Hattel programmer MCU port labels, not Android GPIO pins.
 * This metadata is not connected to any hardware operation.
 */
internal object Atmega16ZifWiring {
    const val MOSI_TARGET_PIN: Int = 6
    const val MISO_TARGET_PIN: Int = 7
    const val SCK_TARGET_PIN: Int = 8
    const val RESET_TARGET_PIN: Int = 9
    const val VCC_TARGET_PIN: Int = 10
    const val GND_TARGET_PIN: Int = 11
    const val XTAL1_TARGET_PIN: Int = 13

    const val MOSI_BOARD_LINE: String = "PB5"
    const val MISO_BOARD_LINE: String = "PB0"
    const val SCK_BOARD_LINE: String = "PD7"
    const val RESET_BOARD_LINE: String = "PD5"
    const val VCC_BOARD_LINE: String = "PD6"
    const val GND_BOARD_LINE: String = "GND"
    const val XTAL1_BOARD_LINE: String = "PD4"
}
