package com.hattel.usbtest

import java.io.IOException

/**
 * Minimal byte-port abstraction so the transport can be unit-tested without USB.
 */
internal interface HattelBytePort {
    @Throws(IOException::class)
    fun write(data: ByteArray, timeoutMs: Int)

    @Throws(IOException::class)
    fun read(buffer: ByteArray, timeoutMs: Int): Int
}

/**
 * V101/V103-compatible command transport for the Hattel serial link.
 *
 * This currently exposes only the non-destructive controller status check:
 * A2 37 04, then A1 36, then one response byte. It does not enter AVR data mode,
 * power up the target, or issue any AVR programming instructions.
 */
internal class HattelSerialTransport(private val port: HattelBytePort) {
    fun sendCommand(command: Int, payload: ByteArray = byteArrayOf(), timeoutMs: Int = 1000) {
        port.write(HattelFrameCodec.encode(command, payload), timeoutMs)
    }

    fun readExact(length: Int, timeoutMs: Int): ByteArray {
        require(length > 0) { "length must be positive" }
        require(timeoutMs > 0) { "timeout must be positive" }

        val result = ByteArray(length)
        val deadline = System.nanoTime() + timeoutMs.toLong() * 1_000_000L
        var offset = 0

        while (offset < length) {
            val remainingNanos = deadline - System.nanoTime()
            if (remainingNanos <= 0L) {
                throw IOException("Timed out after reading $offset of $length bytes")
            }
            val remainingMs = ((remainingNanos + 999_999L) / 1_000_000L)
                .coerceAtLeast(1L)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
            val chunk = ByteArray(length - offset)
            val count = port.read(chunk, remainingMs)
            if (count < 0) throw IOException("USB serial port closed during read")
            if (count > chunk.size) throw IOException("USB serial port returned an invalid read length")
            if (count > 0) {
                System.arraycopy(chunk, 0, result, offset, count)
                offset += count
            }
        }
        return result
    }

    /**
     * Mirrors the non-target controller initialization path confirmed in V101 and V103.
     * A status byte of 0x0B is the success value checked by V101.
     */
    fun checkControllerStatus(): Int {
        sendCommand(0xA2, byteArrayOf(0x37, 0x04))
        sendCommand(0xA1, byteArrayOf(0x36))
        return readExact(1, 1000)[0].toInt() and 0xFF
    }
}
