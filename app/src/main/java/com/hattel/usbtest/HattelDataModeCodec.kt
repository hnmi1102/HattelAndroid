package com.hattel.usbtest

/**
 * Pure fragments of the V101 Hattel data-mode link.
 *
 * The enter/exit control bytes and 0x7E escaping were recovered from V101.
 * This is deliberately not a complete packet codec: packet boundaries,
 * acknowledgements, maximum chunk size and response headers are not yet known.
 * It is not connected to the USB port.
 */
internal object HattelDataModeCodec {
    fun enter(mode: Int): ByteArray {
        require(mode in 0..0xFF) { "mode must be an unsigned byte" }
        return byteArrayOf(0x7E, 0x19, mode.toByte())
    }

    fun exit(): ByteArray = byteArrayOf(0x7E, 0xE7.toByte())

    /** Escape payload bytes only; caller must add framing after packet format is verified. */
    fun escapePayload(payload: ByteArray): ByteArray {
        val output = ArrayList<Byte>(payload.size)
        payload.forEach { byte ->
            output.add(byte)
            if ((byte.toInt() and 0xFF) == 0x7E) output.add(byte)
        }
        return output.toByteArray()
    }
}
