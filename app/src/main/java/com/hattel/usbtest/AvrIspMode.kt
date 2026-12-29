package com.hattel.usbtest

/**
 * AVR ISP data-mode values observed in the V101 Session constructor.
 *
 * V101 stores 0x15 when the IDC wiring path is selected. The non-IDC path
 * leaves the mode byte at its zero-initialized value. These constants are
 * descriptive only; they are not sent to the programmer by this app.
 */
internal object AvrIspMode {
    const val ZIF: Int = 0x00
    const val IDC: Int = 0x15
}
