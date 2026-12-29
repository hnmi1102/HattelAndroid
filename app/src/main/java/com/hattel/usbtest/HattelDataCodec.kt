package com.hattel.usbtest

/**
 * Escaping helper for the Hattel data-mode byte stream, recovered from V101.
 *
 * Unlike HattelFrameCodec this does not prepend a command marker or command
 * byte. It only duplicates each 0x7E in the supplied data. It is not connected
 * to USB and is not a complete packet/response implementation.
 */
internal object HattelDataCodec {
    fun escapePayload(data: ByteArray): ByteArray {
        val output = ArrayList<Byte>(data.size + 1)
        data.forEach { value ->
            output.add(value)
            if ((value.toInt() and 0xFF) == 0x7E) {
                output.add(value)
            }
        }
        return output.toByteArray()
    }
}
