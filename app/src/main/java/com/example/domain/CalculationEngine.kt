package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

enum class ToolDestination(val id: String, val displayName: String) {
    WEIGHT("weight", "Weight Calculator"),
    CONVERTER("converter", "Measurement Converter"),
    DISCOUNT("discount", "Discount Calculator"),
    EMI("emi", "Loan EMI Calculator"),
    HISTORY("history", "History")
}

enum class WeightMode {
    WEIGHT_TO_PRICE,
    PRICE_TO_WEIGHT
}

enum class TenureUnit {
    MONTHS,
    YEARS
}

enum class MeasurementUnit(
    val key: String,
    val label: String,
    val shortLabel: String,
    val millimetersFactor: Double
) {
    MM("mm", "Millimeter (mm)", "mm", 1.0),
    CM("cm", "Centimeter (cm)", "cm", 10.0),
    M("m", "Meter (m)", "m", 1000.0),
    INCH("in", "Inch (in)", "in", 25.4),
    FEET("ft", "Feet (ft)", "ft", 304.8),
    YARD("yd", "Yard (yd)", "yd", 914.4),
    SOOT("soot", "Soot (সূত)", "সূত", 3.175)
}

data class ResultRow(
    val label: String,
    val value: String,
    val isPrimary: Boolean = false
)

sealed interface CalculationOutcome {
    data object Idle : CalculationOutcome
    data class Error(val message: String) : CalculationOutcome
    data class Success(
        val rows: List<ResultRow>,
        val copyableSummary: String,
        val historyType: String,
        val historyInputs: String,
        val historyResult: String
    ) : CalculationOutcome
}

object CalculationEngine {
    private val STRICT_NUMBER_REGEX = Regex("^[+-]?(\\d+\\.?\\d*|\\.\\d+)$")
    private const val MAX_MAGNITUDE = 1e12

    fun parseStrictNumber(raw: String): Double? {
        val cleaned = raw.trim().replace(",", "")
        if (!STRICT_NUMBER_REGEX.matches(cleaned)) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        return if (parsed.isFinite()) parsed else null
    }

    fun validateNumber(
        value: Double?,
        label: String,
        gt: Double? = null,
        min: Double? = null,
        max: Double? = null
    ): String? {
        if (value == null || value.isNaN()) return "$label: enter a valid number"
        if (abs(value) > MAX_MAGNITUDE) return "$label: value too large"
        if (gt != null && !(value > gt)) return "$label must be greater than ${formatTrimmed(gt, 2)}"
        if (min != null && value < min) return "$label cannot be below ${formatTrimmed(min, 2)}"
        if (max != null && value > max) return "$label cannot be above ${formatTrimmed(max, 2)}"
        return null
    }

    fun formatRupees(amount: Double): String {
        val safe = if (abs(amount) < 1e-12) 0.0 else amount
        val formatter = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
        formatter.minimumFractionDigits = 2
        formatter.maximumFractionDigits = 2
        return "₹${formatter.format(safe)}"
    }

    fun formatTrimmed(value: Double, maxDecimals: Int): String {
        if (!value.isFinite()) return "0"
        val bd = BigDecimal.valueOf(value)
            .setScale(maxDecimals, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val normalized = if (bd.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else bd
        val plain = normalized.toPlainString()
        return if (plain == "-0" || plain.isEmpty()) "0" else plain
    }

    fun calculateWeight(
        mode: WeightMode,
        pricePerKgRaw: String,
        secondInputRaw: String
    ): CalculationOutcome {
        val price = parseStrictNumber(pricePerKgRaw)
        val second = parseStrictNumber(secondInputRaw)
        val secondLabel = if (mode == WeightMode.WEIGHT_TO_PRICE) "Weight" else "Amount"
        val err = validateNumber(price, "Price per KG", gt = 0.0)
            ?: validateNumber(second, secondLabel, min = 0.0)
        if (err != null) return CalculationOutcome.Error(err)

        val p = price!!
        val v = second!!
        return if (mode == WeightMode.WEIGHT_TO_PRICE) {
            val total = (v / 1000.0) * p
            val totalStr = formatRupees(total)
            val details = "(${formatTrimmed(v, 3)} g ÷ 1000) × ₹${formatTrimmed(p, 4)}"
            CalculationOutcome.Success(
                rows = listOf(
                    ResultRow("Total Price", totalStr, isPrimary = true),
                    ResultRow("Details", details)
                ),
                copyableSummary = "Total Price: $totalStr",
                historyType = "Weight to Price",
                historyInputs = "₹${formatTrimmed(p, 4)}/kg, ${formatTrimmed(v, 3)} g",
                historyResult = totalStr
            )
        } else {
            val grams = (v / p) * 1000.0
            val gramsText = "${formatTrimmed(grams, 2)} g"
            val kgText = "${formatTrimmed(grams / 1000.0, 4)} kg"
            val details = "(₹${formatTrimmed(v, 4)} ÷ ₹${formatTrimmed(p, 4)}) × 1000"
            CalculationOutcome.Success(
                rows = listOf(
                    ResultRow("Weight", gramsText, isPrimary = true),
                    ResultRow("In KG", kgText),
                    ResultRow("Details", details)
                ),
                copyableSummary = "Weight: $gramsText ($kgText)",
                historyType = "Price to Weight",
                historyInputs = "₹${formatTrimmed(p, 4)}/kg, paid ₹${formatTrimmed(v, 4)}",
                historyResult = gramsText
            )
        }
    }

    fun convertMeasurement(
        value: Double,
        from: MeasurementUnit,
        to: MeasurementUnit
    ): Double {
        return value * from.millimetersFactor / to.millimetersFactor
    }

    fun formatMeasurement(value: Double): String {
        return formatTrimmed(value, 8)
    }

    fun calculateDiscount(
        originalPriceRaw: String,
        discountPercentRaw: String
    ): CalculationOutcome {
        val orig = parseStrictNumber(originalPriceRaw)
        val pct = parseStrictNumber(discountPercentRaw)
        val err = validateNumber(orig, "Original price", min = 0.0)
            ?: validateNumber(pct, "Discount", min = 0.0, max = 100.0)
        if (err != null) return CalculationOutcome.Error(err)

        val o = orig!!
        val d = pct!!
        val discountAmt = o * d / 100.0
        val finalPrice = o - discountAmt
        val finalStr = formatRupees(finalPrice)
        val discountStr = formatRupees(discountAmt)
        return CalculationOutcome.Success(
            rows = listOf(
                ResultRow("Final Price", finalStr, isPrimary = true),
                ResultRow("Discount Amount", discountStr)
            ),
            copyableSummary = "Final Price: $finalStr, Discount: $discountStr",
            historyType = "Discount",
            historyInputs = "${formatRupees(o)} at ${formatTrimmed(d, 4)}% off",
            historyResult = finalStr
        )
    }

    fun calculateLoanEmi(
        loanAmountRaw: String,
        annualRateRaw: String,
        tenureRaw: String,
        tenureUnit: TenureUnit
    ): CalculationOutcome {
        val principal = parseStrictNumber(loanAmountRaw)
        val annualRate = parseStrictNumber(annualRateRaw)
        val tenure = parseStrictNumber(tenureRaw)
        val err = validateNumber(principal, "Loan amount", gt = 0.0)
            ?: validateNumber(annualRate, "Interest rate", min = 0.0, max = 100.0)
            ?: validateNumber(tenure, "Tenure", gt = 0.0)
        if (err != null) return CalculationOutcome.Error(err)

        val p = principal!!
        val r = annualRate!!
        val t = tenure!!
        val monthsExact = if (tenureUnit == TenureUnit.YEARS) t * 12.0 else t
        if (abs(monthsExact - round(monthsExact)) > 1e-9) {
            return CalculationOutcome.Error("Tenure must work out to whole months")
        }
        val months = round(monthsExact).toInt()
        if (months <= 0) {
            return CalculationOutcome.Error("Tenure must be at least 1 month")
        }

        val monthlyRate = r / 12.0 / 100.0
        val emiValue = if (monthlyRate == 0.0) {
            p / months
        } else {
            val factor = (1.0 + monthlyRate).pow(months)
            p * monthlyRate * factor / (factor - 1.0)
        }
        val totalPayment = emiValue * months
        val totalInterest = totalPayment - p

        val emiStr = formatRupees(emiValue)
        val interestStr = formatRupees(totalInterest)
        val totalStr = formatRupees(totalPayment)
        val summary = "${formatRupees(p)} at ${formatTrimmed(r, 4)}% for $months months"

        return CalculationOutcome.Success(
            rows = listOf(
                ResultRow("Monthly EMI", emiStr, isPrimary = true),
                ResultRow("Total Interest", interestStr),
                ResultRow("Total Payment", totalStr),
                ResultRow("Summary", summary)
            ),
            copyableSummary = "EMI: $emiStr, Total Interest: $interestStr, Total Payment: $totalStr",
            historyType = "Loan EMI",
            historyInputs = "${formatRupees(p)}, ${formatTrimmed(r, 4)}%, $months months",
            historyResult = "$emiStr / month"
        )
    }
}
