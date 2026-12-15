package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CalculationOutcome
import com.example.domain.TenureUnit
import com.example.ui.EmiUiState
import com.example.ui.components.BrandFooter
import com.example.ui.components.BrutalButton
import com.example.ui.components.BrutalCard
import com.example.ui.components.BrutalDropdownSelector
import com.example.ui.components.BrutalNumberField
import com.example.ui.components.BrutalResultBox

@Composable
fun LoanEmiCalculatorScreen(
    state: EmiUiState,
    onLoanAmountChange: (String) -> Unit,
    onAnnualRateChange: (String) -> Unit,
    onTenureChange: (String) -> Unit,
    onTenureUnitChange: (TenureUnit) -> Unit,
    onCalculate: () -> Unit,
    onClear: () -> Unit,
    onCopyResult: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    val monthsLabel = stringResource(R.string.tenure_months)
    val yearsLabel = stringResource(R.string.tenure_years)

    fun tenureLabel(unit: TenureUnit): String = when (unit) {
        TenureUnit.MONTHS -> monthsLabel
        TenureUnit.YEARS -> yearsLabel
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
        ) {
            Text(
                text = stringResource(R.string.title_emi_calculator),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            BrutalCard {
                BrutalNumberField(
                    label = stringResource(R.string.label_loan_amount),
                    value = state.loanAmount,
                    onValueChange = onLoanAmountChange,
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
                    testTag = "emi_amount_input"
                )

                Spacer(modifier = Modifier.height(14.dp))

                BrutalNumberField(
                    label = stringResource(R.string.label_annual_interest),
                    value = state.annualRate,
                    onValueChange = onAnnualRateChange,
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
                    testTag = "emi_rate_input"
                )

                Spacer(modifier = Modifier.height(14.dp))

                BrutalNumberField(
                    label = stringResource(R.string.label_loan_tenure),
                    value = state.tenure,
                    onValueChange = onTenureChange,
                    imeAction = ImeAction.Done,
                    onImeAction = {
                        focusManager.clearFocus()
                        onCalculate()
                    },
                    testTag = "emi_tenure_input"
                )

                Spacer(modifier = Modifier.height(14.dp))

                BrutalDropdownSelector(
                    label = stringResource(R.string.label_tenure_in),
                    selectedText = tenureLabel(state.tenureUnit),
                    options = TenureUnit.entries,
                    optionLabel = { tenureLabel(it) },
                    onSelect = onTenureUnitChange,
                    testTag = "emi_tenure_unit_selector"
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BrutalButton(
                        text = stringResource(R.string.action_calculate),
                        onClick = {
                            focusManager.clearFocus()
                            onCalculate()
                        },
                        isPrimary = true,
                        leadingIcon = Icons.Rounded.Calculate,
                        testTag = "emi_calculate_button",
                        modifier = Modifier.weight(1.3f)
                    )
                    BrutalButton(
                        text = stringResource(R.string.action_clear),
                        onClick = {
                            focusManager.clearFocus()
                            onClear()
                        },
                        leadingIcon = Icons.Rounded.Refresh,
                        testTag = "emi_clear_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                BrutalButton(
                    text = stringResource(R.string.action_copy_result),
                    onClick = {
                        val summary = (state.outcome as? CalculationOutcome.Success)?.copyableSummary
                        onCopyResult(summary)
                    },
                    leadingIcon = Icons.Rounded.ContentCopy,
                    testTag = "emi_copy_button"
                )

                BrutalResultBox(outcome = state.outcome)
            }

            BrandFooter()
        }
    }
}
