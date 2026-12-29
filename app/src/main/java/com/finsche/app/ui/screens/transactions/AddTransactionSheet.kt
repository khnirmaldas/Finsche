package com.finsche.app.ui.screens.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheBlueSoft
import com.finsche.app.core.theme.FinscheBorder
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealSoft
import com.finsche.app.core.theme.FinscheTextMuted
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.LocalLiquidGlassTokens
import com.finsche.app.core.theme.FinscheWhite

enum class AddOption { EXPENSE, INCOME, SAVING_TRANSFER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionBottomSheet(
    onDismiss: () -> Unit,
    onSelect: (AddOption) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Expense selected by default per spec
    var selected by remember { mutableStateOf(AddOption.EXPENSE) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LocalLiquidGlassTokens.current.strongFillTop,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))
                Text("Add Transaction", style = MaterialTheme.typography.titleLarge, color = FinscheAdaptiveColors.heading)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = FinscheAdaptiveColors.heading)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OptionTile(
                    title = "Expense",
                    subtitle = "Spend Money",
                    icon = Icons.Filled.ArrowDownward,
                    accent = FinscheTeal,
                    softBg = FinscheTealSoft,
                    isSelected = selected == AddOption.EXPENSE,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selected = AddOption.EXPENSE
                        onSelect(AddOption.EXPENSE)
                    }
                )
                OptionTile(
                    title = "Income",
                    subtitle = "Receive Money",
                    icon = Icons.Filled.ArrowUpward,
                    accent = FinscheBlue,
                    softBg = FinscheBlueSoft,
                    isSelected = selected == AddOption.INCOME,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selected = AddOption.INCOME
                        onSelect(AddOption.INCOME)
                    }
                )
                OptionTile(
                    title = "Saving /\nTransfer",
                    subtitle = "SIP, FD, APY",
                    icon = Icons.Filled.Savings,
                    accent = FinscheNavy,
                    softBg = Color(0xFFEEEEFA),
                    isSelected = selected == AddOption.SAVING_TRANSFER,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selected = AddOption.SAVING_TRANSFER
                        onSelect(AddOption.SAVING_TRANSFER)
                    }
                )
            }
        }
    }
}

@Composable
private fun OptionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    softBg: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClick),
            color = if (isSelected) softBg else FinscheWhite,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) accent else FinscheBorder
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = FinscheNavy,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = FinscheTextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(FinscheNavy),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = FinscheWhite, modifier = Modifier.size(12.dp))
            }
        }
    }
}
