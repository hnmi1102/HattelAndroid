package com.hattel.usbtest

/**
 * Deterministic, read-only AVR signature transaction plan.
 *
 * The three target-side SPI instructions are known from V101 disassembly.
 * This class only creates the plan. It deliberately has no USB/Hattel transport
 * dependency because the complete Hattel data-packet response framing is not
 * yet verified.
 */
internal object AvrIspSignaturePlan {
    const val SIGNATURE_LENGTH = 3

    fun commands(): List<ByteArray> =
        (0 until SIGNATURE_LENGTH).map(AvrIspReadCommand::signatureByte)

    /** Decode only the three bytes already extracted from a verified transfer response. */
    fun decode(bytes: ByteArray): MicrocontrollerCatalog.AvrSignature? {
        require(bytes.size == SIGNATURE_LENGTH) {
            "AVR signature must contain exactly three bytes"
        }
        return MicrocontrollerCatalog.findBySignature(bytes)
    }

    fun format(bytes: ByteArray): String {
        require(bytes.size == SIGNATURE_LENGTH) {
            "AVR signature must contain exactly three bytes"
        }
        return bytes.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
    }
}
