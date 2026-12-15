package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.MeasurementUnit
import com.example.ui.ConverterUiState
import com.example.ui.components.BrandFooter
import com.example.ui.components.BrutalCard
import com.example.ui.components.BrutalDropdownSelector
import com.example.ui.components.BrutalIconButton
import com.example.ui.components.BrutalNumberField
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSajimColors
import kotlinx.coroutines.delay

@Composable
fun MeasurementConverterScreen(
    state: ConverterUiState,
    onValueChange: (String) -> Unit,
    onUnitChange: (MeasurementUnit) -> Unit,
    onToggleSign: () -> Unit,
    onCopyValue: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    var copiedUnit by remember { mutableStateOf<MeasurementUnit?>(null) }

    LaunchedEffect(copiedUnit) {
        if (copiedUnit != null) {
            delay(1200L)
            copiedUnit = null
        }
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
                text = stringResource(R.string.title_measurement_converter),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            BrutalCard {
                BrutalNumberField(
                    label = stringResource(R.string.label_value),
                    value = state.valueInput,
                    onValueChange = onValueChange,
                    placeholder = stringResource(R.string.placeholder_enter_value),
                    imeAction = ImeAction.Done,
                    onImeAction = { focusManager.clearFocus() },
                    testTag = "converter_value_input",
                    trailingControl = {
                        BrutalIconButton(
                            onClick = onToggleSign,
                            contentDescription = stringResource(R.string.cd_toggle_minus),
                            textLabel = "±",
                            testTag = "converter_sign_button"
                        )
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                BrutalDropdownSelector(
                    label = stringResource(R.string.label_from_unit),
                    selectedText = state.fromUnit.label,
                    options = MeasurementUnit.entries,
                    optionLabel = { it.label },
                    onSelect = onUnitChange,
                    testTag = "converter_unit_selector"
                )

                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .testTag("converter_error_text")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MeasurementUnit.entries.forEach { unit ->
                    val displayValue = state.convertedValues[unit] ?: "–"
                    val isSelected = unit == state.fromUnit
                    val isCopied = copiedUnit == unit

                    MeasurementUnitRow(
                        unit = unit,
                        valueText = displayValue,
                        isSelected = isSelected,
                        isCopied = isCopied,
                        onCopy = {
                            if (displayValue != "–") {
                                onCopyValue(displayValue)
                                copiedUnit = unit
                            }
                        }
                    )
                }
            }

            Text(
                text = stringResource(R.string.note_converter_reference),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp)
            )

            BrandFooter()
        }
    }
}

@Composable
private fun MeasurementUnitRow(
    unit: MeasurementUnit,
    valueText: String,
    isSelected: Boolean,
    isCopied: Boolean,
    onCopy: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val borderColor = LocalSajimColors.current.border
    val rowBg = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val rowFg = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val labelFg = if (isSelected) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(rowBg)
            .border(2.5.dp, borderColor, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("converter_row_${unit.key}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = unit.label,
                style = MaterialTheme.typography.labelMedium,
                color = labelFg
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = valueText,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp
                ),
                color = rowFg
            )
        }

        val copyShape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 80.dp, minHeight = 48.dp)
                .clip(copyShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(2.dp, borderColor, copyShape)
                .testTag("converter_copy_${unit.key}")
                .clickable(
                    enabled = valueText != "–",
                    role = Role.Button,
                    onClick = onCopy
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isCopied) {
                    stringResource(R.string.action_copied)
                } else {
                    stringResource(R.string.action_copy)
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isCopied) {
                    LocalSajimColors.current.resultAccent
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
