package com.hattel.usbtest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Legacy8051CatalogTest {
    @Test
    fun listsDocumentedAt89sFlashAndRamSizes() {
        assertEquals(
            listOf(
                "AT89S51" to (4 * 1024 to 128),
                "AT89S52" to (8 * 1024 to 256),
                "AT89S53" to (12 * 1024 to 256)
            ),
            Legacy8051Catalog.devices.map { it.model to (it.flashBytes to it.internalRamBytes) }
        )
    }

    @Test
    fun doesNotInventOnChipEeprom() {
        assertEquals(3, Legacy8051Catalog.devices.size)
        Legacy8051Catalog.devices.forEach { assertNull(it.eepromBytes) }
    }
}
