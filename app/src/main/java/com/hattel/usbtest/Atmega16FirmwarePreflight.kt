package com.hattel.usbtest

/**
 * Offline target-specific preflight for ATmega16 Flash images.
 * This validates address fit only; it does not simulate execution or program hardware.
 */
internal object Atmega16FirmwarePreflight {
    const val FLASH_BYTES = 16 * 1024
    const val FLASH_PAGE_BYTES = 128
    const val SIGNATURE = "1E 94 03"

    data class Result(val fits: Boolean, val message: String, val usedBytes: Int)

    fun validateFlashImage(image: IntelHexImage): Result {
        if (image.byteCount == 0) {
            return Result(false, "فایل دادهٔ Flash ندارد.", 0)
        }
        val highest = image.highestAddress ?: return Result(false, "آدرس داده پیدا نشد.", image.byteCount)
        val outside = image.bytes.keys.firstOrNull { it !in 0 until FLASH_BYTES.toLong() }
        if (outside != null) {
            return Result(
                false,
                "ناسازگار: آدرس 0x%08X خارج از Flash شانزده‌کیلوبایتی ATmega16 است.".format(outside),
                image.byteCount
            )
        }
        val used = image.byteCount
        val percent = used * 100.0 / FLASH_BYTES
        return Result(
            true,
            "سازگار از نظر محدودهٔ آدرس · %d از %d بایت (%.1f%%) · آخرین آدرس 0x%04X. هنوز پروگرام نشده است."
                .format(used, FLASH_BYTES, percent, highest),
            used
        )
    }
}
