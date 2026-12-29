package com.hattel.usbtest

/**
 * Capability catalogue for the Hattel Pocket Programmer.
 * "Listed by vendor" is not a guarantee that every board/firmware revision
 * supports every operation. Runtime identification is not implemented here.
 */
internal object MicrocontrollerCatalog {
    data class Target(
        val family: String,
        val models: String,
        val interfaceName: String,
        val operations: String,
        val status: String
    )

    val targets = listOf(
        Target(
            family = "AVR کلاسیک",
            models = "ATmega8 / 16 / 32 / 328 و خانواده‌های ATmega48/88/168، ATmega64/128/2560",
            interfaceName = "ISP از طریق SPI",
            operations = "شناسایی با Signature، خواندن/نوشتن Flash و EEPROM، تنظیم Fuse و Lock",
            status = "خانواده در فهرست پشتیبانی Hattel؛ اجرای عملیات در اپ هنوز فعال نشده"
        ),
        Target(
            family = "AVR کوچک",
            models = "ATtiny13 / 25 / 45 / 85 / 2313 و خانواده‌های ATtiny24/44/84 و 261/461/861",
            interfaceName = "ISP از طریق SPI",
            operations = "شناسایی، Flash، EEPROM و تنظیمات پیکربندی در صورت پشتیبانی تراشه",
            status = "خانواده در فهرست پشتیبانی Hattel؛ اجرای عملیات در اپ هنوز فعال نشده"
        ),
        Target(
            family = "AVR XMEGA",
            models = "ATxmega16 / 32 / 64 / 128 / 192 / 256",
            interfaceName = "PDI",
            operations = "پروگرام و دسترسی حافظه مطابق مدل و قابلیت فعال‌شدهٔ پروگرامر",
            status = "طبق مشخصات Hattel نیازمند قابلیت/فعال‌سازی جداگانه"
        ),
        Target(
            family = "8051 سریال",
            models = "AT89S51 / AT89S52 / AT89S53",
            interfaceName = "SPI programming",
            operations = "عملیات حافظه مطابق الگوریتم اختصاصی هر مدل",
            status = "خانواده در فهرست پشتیبانی Hattel؛ اجرای عملیات در اپ هنوز فعال نشده"
        )
    )

    data class AvrSignature(
        val bytes: String,
        val model: String,
        val flashBytes: Int,
        val eepromBytes: Int? = null,
        val sramBytes: Int? = null,
        val flashPageBytes: Int? = null,
        val eepromPageBytes: Int? = null
    )

    // Common, well-known 3-byte AVR signatures. This is a lookup table only:
    // a signature is meaningful only after a validated ISP transaction.
    val commonAvrSignatures = listOf(
        AvrSignature("1E 92 05", "ATmega48A", 4 * 1024, 256, 512, 64, 4),
        AvrSignature("1E 92 0A", "ATmega48PA", 4 * 1024, 256, 512, 64, 4),
        AvrSignature("1E 93 07", "ATmega8", 8 * 1024),
        AvrSignature("1E 93 0A", "ATmega88A", 8 * 1024, 512, 1024, 64, 4),
        AvrSignature("1E 93 0F", "ATmega88PA", 8 * 1024, 512, 1024, 64, 4),
        AvrSignature("1E 94 03", "ATmega16", 16 * 1024),
        AvrSignature("1E 94 06", "ATmega168A", 16 * 1024, 512, 1024, 128, 4),
        AvrSignature("1E 94 0B", "ATmega168PA", 16 * 1024, 512, 1024, 128, 4),
        AvrSignature("1E 95 02", "ATmega32", 32 * 1024),
        AvrSignature("1E 95 0F", "ATmega328P", 32 * 1024, 1024, 2048, 128, 4),
        AvrSignature("1E 95 14", "ATmega328", 32 * 1024, 1024, 2048, 128, 4),
        AvrSignature("1E 93 0B", "ATtiny85", 8 * 1024),
        AvrSignature("1E 90 07", "ATtiny13", 1024)
    )

    fun findBySignature(bytes: ByteArray): AvrSignature? {
        if (bytes.size != 3) return null
        val normalized = bytes.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
        return commonAvrSignatures.firstOrNull { it.bytes == normalized }
    }
}
