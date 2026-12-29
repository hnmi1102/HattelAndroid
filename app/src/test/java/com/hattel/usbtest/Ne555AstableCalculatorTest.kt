package com.hattel.usbtest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Ne555AstableCalculatorTest {
    @Test
    fun calculatesReferenceExample() {
        val result = Ne555AstableCalculator.calculate(10_000.0, 47_000.0, 100e-6)
        assertEquals(3.9501, result.highSeconds, 1e-4)
        assertEquals(3.2571, result.lowSeconds, 1e-4)
        assertEquals(7.2072, result.periodSeconds, 1e-4)
        assertEquals(0.13875, result.frequencyHz, 1e-4)
        assertEquals(0.548, result.outputHighDutyCycle, 0.001)
    }

    @Test
    fun rejectsNonPositiveComponents() {
        assertThrows(IllegalArgumentException::class.java) {
            Ne555AstableCalculator.calculate(0.0, 47_000.0, 100e-6)
        }
        assertThrows(IllegalArgumentException::class.java) {
            Ne555AstableCalculator.calculate(10_000.0, 47_000.0, -1.0)
        }
    }
}
