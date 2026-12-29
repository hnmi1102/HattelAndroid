package com.hattel.usbtest

/**
 * Builders for the three-byte pin-control commands accepted by V101
 * Controller.SendCommandBatch: A0, A2 and A3 plus a two-byte payload.
 *
 * This builds ordinary Hattel command frames only. It does not decide pin
 * states, perform power sequencing, or transmit anything to USB.
 */
internal object HattelPinCommandCodec {
    fun encode(opcode: Int, register: Int, value: Int): ByteArray {
        require(opcode == 0xA0 || opcode == 0xA2 || opcode == 0xA3) {
            "Only V101 batch opcodes A0, A2 and A3 are supported"
        }
        require(register in 0..0xFF) { "register must be an unsigned byte" }
        require(value in 0..0xFF) { "value must be an unsigned byte" }
        return HattelFrameCodec.encode(opcode, byteArrayOf(register.toByte(), value.toByte()))
    }

    fun encodeBatch(commands: List<Triple<Int, Int, Int>>): List<ByteArray> =
        commands.map { (opcode, register, value) -> encode(opcode, register, value) }
}
