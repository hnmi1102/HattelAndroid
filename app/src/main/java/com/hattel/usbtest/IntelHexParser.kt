package com.hattel.usbtest

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Strict Intel HEX preflight parser.
 *
 * This class only validates and decodes a firmware file. It never opens USB,
 * talks to a programmer, or writes a target device.
 */
internal data class IntelHexImage(
    val bytes: Map<Long, Byte>,
    val startLinearAddress: Long?,
    val startSegmentAddress: Long?
) {
    val byteCount: Int get() = bytes.size
    val lowestAddress: Long? get() = bytes.keys.minOrNull()
    val highestAddress: Long? get() = bytes.keys.maxOrNull()
}

internal object IntelHexParser {
    const val MAX_FILE_BYTES: Int = 8 * 1024 * 1024

    /** Reads ASCII HEX safely without allowing an unbounded file allocation. */
    fun readAscii(input: InputStream, maxBytes: Int = MAX_FILE_BYTES): String {
        require(maxBytes in 1..MAX_FILE_BYTES) { "maxBytes must be between 1 and 8 MiB" }
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            total += count
            require(total <= maxBytes) { "Intel HEX file exceeds the $maxBytes-byte safety limit" }
            output.write(buffer, 0, count)
        }
        return String(output.toByteArray(), Charsets.US_ASCII)
    }

    fun parse(source: String): IntelHexImage {
        require(source.length <= MAX_FILE_BYTES) { "Intel HEX text exceeds the 8 MiB safety limit" }
        val memory = linkedMapOf<Long, Byte>()
        var addressBase = 0L
        var startLinear: Long? = null
        var startSegment: Long? = null
        var sawEof = false

        source.lineSequence().forEachIndexed { lineIndex, raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return@forEachIndexed
            // Microchip HEX tools permit comment text before a record, and comment-only lines.
            val colon = trimmed.indexOf(':')
            if (colon < 0) return@forEachIndexed
            val line = trimmed.substring(colon)
            require(!sawEof) { "Data found after EOF at line ${lineIndex + 1}" }
            require(line.length >= 11 && line.length % 2 == 1) {
                "Invalid record length at line ${lineIndex + 1}"
            }

            val record = line.substring(1).chunked(2).map {
                it.toIntOrNull(16)
                    ?: throw IllegalArgumentException("Invalid hex digit at line ${lineIndex + 1}")
            }
            val count = record[0]
            require(record.size == count + 5) { "Byte count mismatch at line ${lineIndex + 1}" }
            require((record.sum() and 0xFF) == 0) { "Checksum mismatch at line ${lineIndex + 1}" }

            val address = (record[1] shl 8) or record[2]
            val type = record[3]
            val payload = record.subList(4, 4 + count)

            when (type) {
                0x00 -> {
                    require(count > 0) { "Empty data record at line ${lineIndex + 1}" }
                    require(address + count <= 0x10000) {
                        "Data record crosses 64 KiB boundary at line ${lineIndex + 1}"
                    }
                    payload.forEachIndexed { index, value ->
                        val absolute = addressBase + address + index
                        require(absolute in 0..0xFFFFFFFFL) { "Address out of range at line ${lineIndex + 1}" }
                        val old = memory[absolute]
                        require(old == null || old == value.toByte()) {
                            "Conflicting data at address 0x${absolute.toString(16).uppercase()}"
                        }
                        memory[absolute] = value.toByte()
                    }
                }
                0x01 -> {
                    require(count == 0 && address == 0) { "Malformed EOF record at line ${lineIndex + 1}" }
                    sawEof = true
                }
                0x02 -> {
                    require(count == 2 && address == 0) { "Malformed extended segment record at line ${lineIndex + 1}" }
                    addressBase = (((payload[0] shl 8) or payload[1]).toLong()) shl 4
                }
                0x03 -> {
                    require(count == 4 && address == 0) { "Malformed start segment record at line ${lineIndex + 1}" }
                    val cs = (payload[0] shl 8) or payload[1]
                    val ip = (payload[2] shl 8) or payload[3]
                    startSegment = ((cs shl 4) + ip).toLong()
                }
                0x04 -> {
                    require(count == 2 && address == 0) { "Malformed extended linear record at line ${lineIndex + 1}" }
                    addressBase = (((payload[0] shl 8) or payload[1]).toLong()) shl 16
                }
                0x05 -> {
                    require(count == 4 && address == 0) { "Malformed start linear record at line ${lineIndex + 1}" }
                    startLinear = payload.fold(0L) { acc, byte -> (acc shl 8) or byte.toLong() }
                }
                else -> throw IllegalArgumentException("Unsupported record type 0x${type.toString(16)} at line ${lineIndex + 1}")
            }
        }

        require(sawEof) { "Missing EOF record" }
        return IntelHexImage(memory.toMap(), startLinear, startSegment)
    }
}
