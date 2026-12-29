package com.hattel.usbtest

/**
 * Ideal first-order 555 astable timing calculator.
 * It performs calculations only; it never drives hardware.
 */
internal object Ne555AstableCalculator {
    data class Result(
        val highSeconds: Double,
        val lowSeconds: Double,
        val periodSeconds: Double,
        val frequencyHz: Double,
        val outputHighDutyCycle: Double
    )

    fun calculate(raOhms: Double, rbOhms: Double, capacitanceFarads: Double): Result {
        require(raOhms.isFinite() && raOhms > 0.0) { "RA must be finite and positive" }
        require(rbOhms.isFinite() && rbOhms > 0.0) { "RB must be finite and positive" }
        require(capacitanceFarads.isFinite() && capacitanceFarads > 0.0) {
            "Capacitance must be finite and positive"
        }

        val high = 0.693 * (raOhms + rbOhms) * capacitanceFarads
        val low = 0.693 * rbOhms * capacitanceFarads
        val period = high + low
        return Result(
            highSeconds = high,
            lowSeconds = low,
            periodSeconds = period,
            frequencyHz = 1.0 / period,
            outputHighDutyCycle = high / period
        )
    }
}
