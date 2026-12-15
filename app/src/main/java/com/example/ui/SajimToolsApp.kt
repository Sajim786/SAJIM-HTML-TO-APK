package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppThemeMode
import com.example.domain.ToolDestination
import com.example.ui.components.BrutalIconButton
import com.example.ui.screens.DiscountCalculatorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LoanEmiCalculatorScreen
import com.example.ui.screens.MeasurementConverterScreen
import com.example.ui.screens.WeightCalculatorScreen
import com.example.ui.theme.LocalSajimColors
import kotlinx.coroutines.launch

@Composable
fun SajimToolsApp(
    viewModel: SajimToolsViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val backStack by viewModel.backStack.collectAsStateWithLifecycle()
    val currentScreen = backStack.lastOrNull() ?: ToolDestination.WEIGHT
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()
    val weightState by viewModel.weightState.collectAsStateWithLifecycle()
    val converterState by viewModel.converterState.collectAsStateWithLifecycle()
    val discountState by viewModel.discountState.collectAsStateWithLifecycle()
    val emiState by viewModel.emiState.collectAsStateWithLifecycle()

    val copiedMsg = stringResource(R.string.msg_copied)
    val calculateFirstMsg = stringResource(R.string.msg_calculate_first)
    val historyClearedMsg = stringResource(R.string.msg_history_cleared)

    fun showToast(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    fun copyToClipboard(text: String?) {
        if (text.isNullOrBlank()) {
            showToast(calculateFirstMsg)
            return
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Sajim Tools", text))
        showToast(copiedMsg)
    }

    // System back button: close drawer first, otherwise pop screen stack
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && backStack.size > 1) {
        viewModel.navigateBack()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    if (!isExpanded) {
                        SajimTopBar(
                            isHome = currentScreen == ToolDestination.WEIGHT,
                            onNavClick = {
                                if (currentScreen == ToolDestination.WEIGHT) {
                                    scope.launch { drawerState.open() }
                                } else {
                                    viewModel.navigateBack()
                                }
                            },
                            onHistoryClick = {
                                viewModel.navigateTo(ToolDestination.HISTORY)
                            }
                        )
                    }
                },
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(12.dp),
                            containerColor = MaterialTheme.colorScheme.onBackground,
                            contentColor = MaterialTheme.colorScheme.background
                        )
                    }
                }
            ) { innerPadding ->
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    label = "tool_screen_transition"
                ) { destination ->
                    when (destination) {
                        ToolDestination.WEIGHT -> WeightCalculatorScreen(
                            state = weightState,
                            onModeChange = viewModel::onWeightModeChanged,
                            onPriceChange = viewModel::onWeightPriceChanged,
                            onSecondInputChange = viewModel::onWeightSecondInputChanged,
                            onCalculate = viewModel::calculateWeight,
                            onClear = viewModel::clearWeight,
                            onCopyResult = { copyToClipboard(it) }
                        )

                        ToolDestination.CONVERTER -> MeasurementConverterScreen(
                            state = converterState,
                            onValueChange = viewModel::onConverterValueChanged,
                            onUnitChange = viewModel::onConverterUnitChanged,
                            onToggleSign = viewModel::toggleConverterSign,
                            onCopyValue = { copyToClipboard(it) }
                        )

                        ToolDestination.DISCOUNT -> DiscountCalculatorScreen(
                            state = discountState,
                            onOriginalPriceChange = viewModel::onDiscountOriginalPriceChanged,
                            onDiscountPercentChange = viewModel::onDiscountPercentChanged,
                            onCalculate = viewModel::calculateDiscount,
                            onClear = viewModel::clearDiscount,
                            onCopyResult = { copyToClipboard(it) }
                        )

                        ToolDestination.EMI -> LoanEmiCalculatorScreen(
                            state = emiState,
                            onLoanAmountChange = viewModel::onEmiLoanAmountChanged,
                            onAnnualRateChange = viewModel::onEmiAnnualRateChanged,
                            onTenureChange = viewModel::onEmiTenureChanged,
                            onTenureUnitChange = viewModel::onEmiTenureUnitChanged,
                            onCalculate = viewModel::calculateEmi,
                            onClear = viewModel::clearEmi,
                            onCopyResult = { copyToClipboard(it) }
                        )

                        ToolDestination.HISTORY -> HistoryScreen(
                            items = historyItems,
                            onCopyResult = { copyToClipboard(it) },
                            onDeleteItem = viewModel::deleteHistoryItem,
                            onClearAll = {
                                viewModel.clearAllHistory()
                                showToast(historyClearedMsg)
                            }
                        )
                    }
                }
            }
        }

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background)
                        .border(
                            width = 2.5.dp,
                            color = LocalSajimColors.current.border
                        )
                ) {
                    SajimDrawerContent(
                        currentScreen = currentScreen,
                        themeMode = themeMode,
                        onSelectDestination = { viewModel.navigateTo(it) },
                        onSelectTheme = { viewModel.setThemeMode(it) }
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    mainScaffold()
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(304.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.background,
                        drawerShape = RoundedCornerShape(topEnd = 0.dp, bottomEnd = 0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .border(
                                    width = 2.5.dp,
                                    color = LocalSajimColors.current.border
                                )
                        ) {
                            SajimDrawerContent(
                                currentScreen = currentScreen,
                                themeMode = themeMode,
                                onSelectDestination = { dest ->
                                    scope.launch { drawerState.close() }
                                    viewModel.navigateTo(dest)
                                },
                                onSelectTheme = { mode ->
                                    viewModel.setThemeMode(mode)
                                }
                            )
                        }
                    }
                },
                content = mainScaffold
            )
        }
    }
}

@Composable
private fun SajimTopBar(
    isHome: Boolean,
    onNavClick: () -> Unit,
    onHistoryClick: () -> Unit
) {
    val borderColor = LocalSajimColors.current.border

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BrutalIconButton(
                onClick = onNavClick,
                contentDescription = if (isHome) {
                    stringResource(R.string.cd_open_menu)
                } else {
                    stringResource(R.string.cd_navigate_back)
                },
                icon = if (isHome) Icons.Rounded.Menu else Icons.AutoMirrored.Rounded.ArrowBack,
                testTag = if (isHome) "top_menu_button" else "top_back_button"
            )

            Text(
                text = stringResource(R.string.brand_header),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            BrutalIconButton(
                onClick = onHistoryClick,
                contentDescription = stringResource(R.string.cd_open_history),
                icon = Icons.Rounded.History,
                testTag = "top_history_button"
            )
        }

        HorizontalDivider(
            thickness = 2.5.dp,
            color = borderColor
        )
    }
}

@Composable
private fun SajimDrawerContent(
    currentScreen: ToolDestination,
    themeMode: AppThemeMode,
    onSelectDestination: (ToolDestination) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Text(
            text = stringResource(R.string.brand_header),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = stringResource(R.string.brand_footer),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 18.dp)
        )

        DrawerNavButton(
            label = stringResource(R.string.nav_weight),
            icon = Icons.Rounded.Scale,
            selected = currentScreen == ToolDestination.WEIGHT,
            onClick = { onSelectDestination(ToolDestination.WEIGHT) },
            testTag = "drawer_item_weight"
        )
        DrawerNavButton(
            label = stringResource(R.string.nav_converter),
            icon = Icons.Rounded.Straighten,
            selected = currentScreen == ToolDestination.CONVERTER,
            onClick = { onSelectDestination(ToolDestination.CONVERTER) },
            testTag = "drawer_item_converter"
        )
        DrawerNavButton(
            label = stringResource(R.string.nav_discount),
            icon = Icons.Rounded.Percent,
            selected = currentScreen == ToolDestination.DISCOUNT,
            onClick = { onSelectDestination(ToolDestination.DISCOUNT) },
            testTag = "drawer_item_discount"
        )
        DrawerNavButton(
            label = stringResource(R.string.nav_emi),
            icon = Icons.Rounded.AccountBalance,
            selected = currentScreen == ToolDestination.EMI,
            onClick = { onSelectDestination(ToolDestination.EMI) },
            testTag = "drawer_item_emi"
        )
        DrawerNavButton(
            label = stringResource(R.string.nav_history),
            icon = Icons.Rounded.History,
            selected = currentScreen == ToolDestination.HISTORY,
            onClick = { onSelectDestination(ToolDestination.HISTORY) },
            testTag = "drawer_item_history"
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.drawer_theme_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DrawerThemeChip(
                label = stringResource(R.string.theme_light),
                icon = Icons.Rounded.LightMode,
                selected = themeMode == AppThemeMode.LIGHT,
                onClick = { onSelectTheme(AppThemeMode.LIGHT) },
                testTag = "drawer_theme_light",
                modifier = Modifier.weight(1f)
            )
            DrawerThemeChip(
                label = stringResource(R.string.theme_dark),
                icon = Icons.Rounded.DarkMode,
                selected = themeMode == AppThemeMode.DARK,
                onClick = { onSelectTheme(AppThemeMode.DARK) },
                testTag = "drawer_theme_dark",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DrawerNavButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(12.dp)
    val borderColor = LocalSajimColors.current.border
    val bgColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fgColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .defaultMinSize(minHeight = 50.dp)
            .clip(shape)
            .background(bgColor)
            .border(2.5.dp, borderColor, shape)
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerThemeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val borderColor = LocalSajimColors.current.border
    val bgColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fgColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(bgColor)
            .border(2.5.dp, borderColor, shape)
            .testTag(testTag)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fgColor
        )
    }
}
