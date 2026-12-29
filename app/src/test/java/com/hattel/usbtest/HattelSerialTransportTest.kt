package com.hattel.usbtest

import java.io.IOException
import java.util.ArrayDeque
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HattelSerialTransportTest {
    private class FakePort(incomingChunks: List<ByteArray> = emptyList()) : HattelBytePort {
        private val incoming = ArrayDeque<ByteArray>().apply { addAll(incomingChunks) }
        val writes = mutableListOf<ByteArray>()

        override fun write(data: ByteArray, timeoutMs: Int) {
            writes += data.copyOf()
        }

        override fun read(buffer: ByteArray, timeoutMs: Int): Int {
            val next = incoming.pollFirst() ?: return 0
            val count = minOf(buffer.size, next.size)
            System.arraycopy(next, 0, buffer, 0, count)
            if (count < next.size) incoming.addFirst(next.copyOfRange(count, next.size))
            return count
        }
    }

    @Test
    fun controllerCheckSendsOnlyStartupStatusCommands() {
        val fake = FakePort(listOf(byteArrayOf(0x0B)))
        val transport = HattelSerialTransport(fake)

        assertEquals(0x0B, transport.checkControllerStatus())
        assertEquals(2, fake.writes.size)
        assertArrayEquals(byteArrayOf(0x7E, 0xA2.toByte(), 0x37, 0x04), fake.writes[0])
        assertArrayEquals(byteArrayOf(0x7E, 0xA1.toByte(), 0x36), fake.writes[1])
    }

    @Test
    fun readExactCombinesPartialReads() {
        val fake = FakePort(listOf(byteArrayOf(0x01), byteArrayOf(0x02, 0x03)))
        val transport = HattelSerialTransport(fake)

        assertArrayEquals(byteArrayOf(0x01, 0x02, 0x03), transport.readExact(3, 1000))
    }

    @Test
    fun readExactRejectsInvalidLength() {
        val transport = HattelSerialTransport(FakePort())
        assertThrows(IllegalArgumentException::class.java) {
            transport.readExact(0, 1000)
        }
    }
}
