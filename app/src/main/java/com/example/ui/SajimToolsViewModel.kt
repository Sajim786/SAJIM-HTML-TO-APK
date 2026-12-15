package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppThemeMode
import com.example.data.CalculationHistoryEntity
import com.example.data.HistoryRepository
import com.example.data.ThemePreferencesRepository
import com.example.domain.CalculationEngine
import com.example.domain.CalculationOutcome
import com.example.domain.MeasurementUnit
import com.example.domain.TenureUnit
import com.example.domain.ToolDestination
import com.example.domain.WeightMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WeightUiState(
    val mode: WeightMode = WeightMode.WEIGHT_TO_PRICE,
    val pricePerKg: String = "",
    val secondInput: String = "",
    val outcome: CalculationOutcome = CalculationOutcome.Idle
)

data class ConverterUiState(
    val valueInput: String = "",
    val fromUnit: MeasurementUnit = MeasurementUnit.INCH,
    val errorMessage: String? = null,
    val convertedValues: Map<MeasurementUnit, String> = MeasurementUnit.entries.associateWith { "–" }
)

data class DiscountUiState(
    val originalPrice: String = "",
    val discountPercent: String = "",
    val outcome: CalculationOutcome = CalculationOutcome.Idle
)

data class EmiUiState(
    val loanAmount: String = "",
    val annualRate: String = "",
    val tenure: String = "",
    val tenureUnit: TenureUnit = TenureUnit.MONTHS,
    val outcome: CalculationOutcome = CalculationOutcome.Idle
)

class SajimToolsViewModel(application: Application) : AndroidViewModel(application) {
    private val historyRepository = HistoryRepository(
        AppDatabase.getInstance(application).calculationHistoryDao()
    )
    private val themeRepository = ThemePreferencesRepository(application)

    private val _backStack = MutableStateFlow(listOf(ToolDestination.WEIGHT))
    val backStack: StateFlow<List<ToolDestination>> = _backStack.asStateFlow()

    val themeMode: StateFlow<AppThemeMode> = themeRepository.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppThemeMode.LIGHT)

    val historyItems: StateFlow<List<CalculationHistoryEntity>> = historyRepository.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _weightState = MutableStateFlow(WeightUiState())
    val weightState: StateFlow<WeightUiState> = _weightState.asStateFlow()

    private val _converterState = MutableStateFlow(ConverterUiState())
    val converterState: StateFlow<ConverterUiState> = _converterState.asStateFlow()

    private val _discountState = MutableStateFlow(DiscountUiState())
    val discountState: StateFlow<DiscountUiState> = _discountState.asStateFlow()

    private val _emiState = MutableStateFlow(EmiUiState())
    val emiState: StateFlow<EmiUiState> = _emiState.asStateFlow()

    init {
        viewModelScope.launch {
            historyRepository.pruneExpired()
        }
    }

    // --- Navigation ---
    fun navigateTo(destination: ToolDestination) {
        _backStack.update { stack ->
            if (stack.lastOrNull() == destination) {
                stack
            } else if (destination == ToolDestination.WEIGHT) {
                listOf(ToolDestination.WEIGHT)
            } else {
                stack + destination
            }
        }
    }

    fun navigateBack(): Boolean {
        val current = _backStack.value
        return if (current.size > 1) {
            _backStack.value = current.dropLast(1)
            true
        } else {
            false
        }
    }

    // --- Theme ---
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            themeRepository.setThemeMode(mode)
        }
    }

    // --- Weight Calculator ---
    fun onWeightModeChanged(mode: WeightMode) {
        _weightState.update {
            if (it.mode == mode) it
            else it.copy(mode = mode, secondInput = "", outcome = CalculationOutcome.Idle)
        }
    }

    fun onWeightPriceChanged(value: String) {
        _weightState.update { it.copy(pricePerKg = value) }
    }

    fun onWeightSecondInputChanged(value: String) {
        _weightState.update { it.copy(secondInput = value) }
    }

    fun calculateWeight() {
        val state = _weightState.value
        val outcome = CalculationEngine.calculateWeight(
            mode = state.mode,
            pricePerKgRaw = state.pricePerKg,
            secondInputRaw = state.secondInput
        )
        _weightState.update { it.copy(outcome = outcome) }
        if (outcome is CalculationOutcome.Success) {
            recordSuccess(ToolDestination.WEIGHT, outcome)
        }
    }

    fun clearWeight() {
        _weightState.update {
            it.copy(pricePerKg = "", secondInput = "", outcome = CalculationOutcome.Idle)
        }
    }

    // --- Measurement Converter ---
    fun onConverterValueChanged(value: String) {
        recomputeConverter(value, _converterState.value.fromUnit)
    }

    fun onConverterUnitChanged(unit: MeasurementUnit) {
        recomputeConverter(_converterState.value.valueInput, unit)
    }

    fun toggleConverterSign() {
        val trimmed = _converterState.value.valueInput.trim()
        val toggled = if (trimmed.startsWith("-")) trimmed.removePrefix("-") else "-$trimmed"
        recomputeConverter(toggled, _converterState.value.fromUnit)
    }

    private fun recomputeConverter(rawInput: String, fromUnit: MeasurementUnit) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            _converterState.value = ConverterUiState(
                valueInput = rawInput,
                fromUnit = fromUnit,
                errorMessage = null,
                convertedValues = MeasurementUnit.entries.associateWith { "–" }
            )
            return
        }
        val parsed = CalculationEngine.parseStrictNumber(trimmed)
        val err = CalculationEngine.validateNumber(parsed, "Value")
        if (err != null) {
            _converterState.value = ConverterUiState(
                valueInput = rawInput,
                fromUnit = fromUnit,
                errorMessage = err,
                convertedValues = MeasurementUnit.entries.associateWith { "–" }
            )
            return
        }
        val num = parsed!!
        val map = MeasurementUnit.entries.associateWith { target ->
            CalculationEngine.formatMeasurement(
                CalculationEngine.convertMeasurement(num, fromUnit, target)
            )
        }
        _converterState.value = ConverterUiState(
            valueInput = rawInput,
            fromUnit = fromUnit,
            errorMessage = null,
            convertedValues = map
        )
    }

    // --- Discount Calculator ---
    fun onDiscountOriginalPriceChanged(value: String) {
        _discountState.update { it.copy(originalPrice = value) }
    }

    fun onDiscountPercentChanged(value: String) {
        _discountState.update { it.copy(discountPercent = value) }
    }

    fun calculateDiscount() {
        val state = _discountState.value
        val outcome = CalculationEngine.calculateDiscount(
            originalPriceRaw = state.originalPrice,
            discountPercentRaw = state.discountPercent
        )
        _discountState.update { it.copy(outcome = outcome) }
        if (outcome is CalculationOutcome.Success) {
            recordSuccess(ToolDestination.DISCOUNT, outcome)
        }
    }

    fun clearDiscount() {
        _discountState.value = DiscountUiState()
    }

    // --- Loan EMI Calculator ---
    fun onEmiLoanAmountChanged(value: String) {
        _emiState.update { it.copy(loanAmount = value) }
    }

    fun onEmiAnnualRateChanged(value: String) {
        _emiState.update { it.copy(annualRate = value) }
    }

    fun onEmiTenureChanged(value: String) {
        _emiState.update { it.copy(tenure = value) }
    }

    fun onEmiTenureUnitChanged(unit: TenureUnit) {
        _emiState.update { it.copy(tenureUnit = unit) }
    }

    fun calculateEmi() {
        val state = _emiState.value
        val outcome = CalculationEngine.calculateLoanEmi(
            loanAmountRaw = state.loanAmount,
            annualRateRaw = state.annualRate,
            tenureRaw = state.tenure,
            tenureUnit = state.tenureUnit
        )
        _emiState.update { it.copy(outcome = outcome) }
        if (outcome is CalculationOutcome.Success) {
            recordSuccess(ToolDestination.EMI, outcome)
        }
    }

    fun clearEmi() {
        _emiState.update {
            it.copy(
                loanAmount = "",
                annualRate = "",
                tenure = "",
                outcome = CalculationOutcome.Idle
            )
        }
    }

    // --- History actions ---
    private fun recordSuccess(destination: ToolDestination, outcome: CalculationOutcome.Success) {
        viewModelScope.launch {
            historyRepository.recordCalculation(
                featureId = destination.id,
                featureName = destination.displayName,
                calculationType = outcome.historyType,
                inputsSummary = outcome.historyInputs,
                resultText = outcome.historyResult
            )
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteEntry(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
        }
    }
}
