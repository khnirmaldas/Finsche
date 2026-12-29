package com.finsche.app.ui.screens.profile

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheIndigo
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.ui.components.FinscheCard
import com.finsche.app.ui.components.FinscheSubTopBar

@Composable
fun CustomiseHomeScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    val headingColor = FinscheAdaptiveColors.heading
    val subTextColor = FinscheAdaptiveColors.subText
    val mutedColor = FinscheAdaptiveColors.mutedText
    val tealSoft = FinscheAdaptiveColors.tealSoft
    val tealText = FinscheAdaptiveColors.tealText
    val blueSoft = FinscheAdaptiveColors.blueSoft
    val expenseSoft = FinscheAdaptiveColors.expenseSoft
    val expenseText = FinscheAdaptiveColors.expenseText
    val indigoSoft = FinscheAdaptiveColors.indigoSoft

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .safeDrawingPadding()
    ) {
        FinscheSubTopBar(title = "Customise Home Screen", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live layout summary banner
            item {
                val allHidden = prefs.allHomeWidgetsDisabled
                Surface(
                    color = if (allHidden) blueSoft else tealSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (allHidden) FinscheBlue.copy(alpha = 0.16f)
                                    else FinscheTeal.copy(alpha = 0.18f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (allHidden) Icons.Filled.DonutLarge else Icons.Filled.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (allHidden) FinscheBlue else tealText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (allHidden) "Minimal View Active"
                                else "${prefs.enabledHomeWidgetCount} of 6 sections visible",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = headingColor
                            )
                            Text(
                                text = if (allHidden) {
                                    "Home Screen displays Recent Transactions & Monthly Spending Breakdown (%)."
                                } else {
                                    "Toggle any section below. Changes apply immediately and are saved automatically."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = subTextColor
                            )
                        }
                    }
                }
            }

            // 6 Widget Toggle Switches
            item {
                FinscheCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    Column {
                        WidgetToggleRow(
                            icon = Icons.Filled.AccountBalance,
                            iconTint = headingColor,
                            iconBg = indigoSoft,
                            title = "Total Balance",
                            subtitle = "Masked bank balance card with eye toggle",
                            checked = prefs.showTotalBalance,
                            onCheckedChange = { viewModel.setShowTotalBalance(it) }
                        )
                        ToggleDivider()
                        WidgetToggleRow(
                            icon = Icons.Filled.ArrowUpward,
                            iconTint = tealText,
                            iconBg = tealSoft,
                            title = "Income",
                            subtitle = "Monthly income summary tile",
                            checked = prefs.showIncome,
                            onCheckedChange = { viewModel.setShowIncome(it) }
                        )
                        ToggleDivider()
                        WidgetToggleRow(
                            icon = Icons.Filled.Savings,
                            iconTint = FinscheBlue,
                            iconBg = blueSoft,
                            title = "Savings",
                            subtitle = "Monthly savings summary tile",
                            checked = prefs.showSavings,
                            onCheckedChange = { viewModel.setShowSavings(it) }
                        )
                        ToggleDivider()
                        WidgetToggleRow(
                            icon = Icons.Filled.ArrowDownward,
                            iconTint = expenseText,
                            iconBg = expenseSoft,
                            title = "Expenses",
                            subtitle = "Monthly expenses summary tile",
                            checked = prefs.showExpenses,
                            onCheckedChange = { viewModel.setShowExpenses(it) }
                        )
                        ToggleDivider()
                        WidgetToggleRow(
                            icon = Icons.Filled.SwapVert,
                            iconTint = FinscheIndigo,
                            iconBg = indigoSoft,
                            title = "Cash Flow",
                            subtitle = "Monthly net cash flow surplus/deficit card",
                            checked = prefs.showCashFlow,
                            onCheckedChange = { viewModel.setShowCashFlow(it) }
                        )
                        ToggleDivider()
                        WidgetToggleRow(
                            icon = Icons.Filled.AccountBalanceWallet,
                            iconTint = tealText,
                            iconBg = tealSoft,
                            title = "Budgeting",
                            subtitle = "Active budgets progress & utilisation card",
                            checked = prefs.showBudgeting,
                            onCheckedChange = { viewModel.setShowBudgeting(it) }
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Tip: If you turn off all 6 sections, your Home Screen cleanly shows Recent Transactions alongside a percentage-only Monthly Spending Breakdown donut chart for the current month.",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Reset to Default
            item {
                Spacer(Modifier.height(4.dp))
                val isAlreadyDefault = prefs.enabledHomeWidgetCount == 6
                OutlinedButton(
                    onClick = { viewModel.resetHomeWidgetsToDefault() },
                    enabled = !isAlreadyDefault,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isAlreadyDefault) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        else FinscheTeal
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = tealText,
                        disabledContentColor = mutedColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isAlreadyDefault) "Using Default Layout" else "Reset to Default",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetToggleRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val activeBg by animateColorAsState(
        targetValue = if (checked) iconBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        label = "widget_icon_bg"
    )
    val activeTint by animateColorAsState(
        targetValue = if (checked) iconTint else FinscheAdaptiveColors.mutedText,
        label = "widget_icon_tint"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(activeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = activeTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = FinscheAdaptiveColors.heading
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = FinscheAdaptiveColors.mutedText
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = FinscheWhite,
                checkedTrackColor = FinscheTeal,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

@Composable
private fun ToggleDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    )
}
