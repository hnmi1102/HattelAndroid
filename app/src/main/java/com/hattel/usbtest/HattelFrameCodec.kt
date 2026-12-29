package com.hattel.usbtest

/**
 * Encoder for the Hattel command framing confirmed by disassembly of V101 and V103.
 *
 * This class is intentionally not connected to the USB port. The framing is confirmed in both binaries, but the complete handshake and firmware
 * compatibility are not yet verified. This encoder remains disconnected from USB.
 */
internal object HattelFrameCodec {
    private const val FRAME_MARKER: Int = 0x7E

    /**
     * Encodes a command byte followed by its payload:
     *  - prepend 0x7E
     *  - duplicate each 0x7E byte in command+payload
     *
     * No trailing marker or checksum is added by the observed V101 write routine.
     */
    fun encode(command: Int, payload: ByteArray = byteArrayOf()): ByteArray {
        require(command in 0..0xFF) { "command must be an unsigned byte" }

        val output = ArrayList<Byte>(1 + payload.size + 1)
        output.add(FRAME_MARKER.toByte())

        fun appendEscaped(value: Byte) {
            output.add(value)
            if ((value.toInt() and 0xFF) == FRAME_MARKER) {
                output.add(value)
            }
        }

        appendEscaped(command.toByte())
        payload.forEach(::appendEscaped)
        return output.toByteArray()
    }
}
