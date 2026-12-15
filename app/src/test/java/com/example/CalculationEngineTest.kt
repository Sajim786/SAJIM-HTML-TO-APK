package com.example

import com.example.domain.CalculationEngine
import com.example.domain.CalculationOutcome
import com.example.domain.MeasurementUnit
import com.example.domain.TenureUnit
import com.example.domain.WeightMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculationEngineTest {

    @Test
    fun weightToPrice_computesAccurateRupees() {
        val result = CalculationEngine.calculateWeight(
            mode = WeightMode.WEIGHT_TO_PRICE,
            pricePerKgRaw = "240",
            secondInputRaw = "250"
        )
        assertTrue(result is CalculationOutcome.Success)
        val success = result as CalculationOutcome.Success
        assertEquals("₹60.00", success.historyResult)
    }

    @Test
    fun priceToWeight_computesGramsAndKilograms() {
        val result = CalculationEngine.calculateWeight(
            mode = WeightMode.PRICE_TO_WEIGHT,
            pricePerKgRaw = "200",
            secondInputRaw = "50"
        )
        assertTrue(result is CalculationOutcome.Success)
        val success = result as CalculationOutcome.Success
        assertEquals("250 g", success.historyResult)
        assertEquals("0.25 kg", success.rows[1].value)
    }

    @Test
    fun measurementConverter_inchToSootAndMmIsExact() {
        val soot = CalculationEngine.convertMeasurement(1.0, MeasurementUnit.INCH, MeasurementUnit.SOOT)
        val mm = CalculationEngine.convertMeasurement(1.0, MeasurementUnit.INCH, MeasurementUnit.MM)
        assertEquals("8", CalculationEngine.formatMeasurement(soot))
        assertEquals("25.4", CalculationEngine.formatMeasurement(mm))
        assertEquals("0", CalculationEngine.formatMeasurement(-0.0))
    }

    @Test
    fun discountCalculator_computesFinalAndSavings() {
        val result = CalculationEngine.calculateDiscount("1500", "20")
        assertTrue(result is CalculationOutcome.Success)
        val success = result as CalculationOutcome.Success
        assertEquals("₹1,200.00", success.historyResult)
        assertEquals("₹300.00", success.rows[1].value)
    }

    @Test
    fun loanEmiCalculator_handlesZeroPercentAndWholeMonths() {
        val zeroRate = CalculationEngine.calculateLoanEmi("12000", "0", "1", TenureUnit.YEARS)
        assertTrue(zeroRate is CalculationOutcome.Success)
        assertEquals("₹1,000.00 / month", (zeroRate as CalculationOutcome.Success).historyResult)

        val fractional = CalculationEngine.calculateLoanEmi("10000", "10", "1.3", TenureUnit.YEARS)
        assertTrue(fractional is CalculationOutcome.Error)
    }
}
