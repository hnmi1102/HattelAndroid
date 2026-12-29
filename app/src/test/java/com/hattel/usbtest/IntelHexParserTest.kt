package com.hattel.usbtest

import org.junit.Assert.*
import org.junit.Test

class IntelHexParserTest {
    @Test
    fun parsesDataAndEofAndPreservesAddressing() {
        val image = IntelHexParser.parse(
            ":0401000001020304F1\n:00000001FF"
        )
        assertEquals(4, image.byteCount)
        assertEquals(0x100L, image.lowestAddress)
        assertEquals(0x103L, image.highestAddress)
        assertEquals(1, image.bytes[0x100L]?.toInt()?.and(0xFF))
        assertEquals(4, image.bytes[0x103L]?.toInt()?.and(0xFF))
    }

    @Test
    fun supportsExtendedLinearAddress() {
        val image = IntelHexParser.parse(
            ":020000040001F9\n:02001000AABB89\n:00000001FF"
        )
        assertEquals(0x10010L, image.lowestAddress)
        assertEquals(0xAA, image.bytes[0x10010L]?.toInt()?.and(0xFF))
        assertEquals(0xBB, image.bytes[0x10011L]?.toInt()?.and(0xFF))
    }

    @Test
    fun rejectsBadChecksumAndMissingEof() {
        assertThrows(IllegalArgumentException::class.java) {
            IntelHexParser.parse(":0401000001020304F0\n:00000001FF")
        }
        assertThrows(IllegalArgumentException::class.java) {
            IntelHexParser.parse(":0100000001FE")
        }
    }

    @Test
    fun rejectsConflictingOverlappingBytes() {
        assertThrows(IllegalArgumentException::class.java) {
            IntelHexParser.parse(":0100000001FE\n:0100000002FD\n:00000001FF")
        }
    }

    @Test
    fun rejectsRecordsAfterEof() {
        assertThrows(IllegalArgumentException::class.java) {
            IntelHexParser.parse(":00000001FF\n:0100000001FE")
        }
    }

    @Test
    fun acceptsIdenticalOverlappingBytes() {
        val image = IntelHexParser.parse(
            ":0100000001FE\n:0100000001FE\n:00000001FF"
        )
        assertEquals(1, image.byteCount)
    }
}
