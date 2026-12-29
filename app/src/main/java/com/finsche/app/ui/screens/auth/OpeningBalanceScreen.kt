package com.finsche.app.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheNumberStyles
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinschePurpleVibrant
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.ui.components.glass.GlassButton
import com.finsche.app.ui.components.glass.GlassButtonStyle
import com.finsche.app.ui.components.glass.GlassCard
import com.finsche.app.ui.components.glass.LiquidGlassLevel
import com.finsche.app.ui.screens.home.FinanceViewModel

/**
 * First-time onboarding step after registration: captures the user's unified Total Available Balance
 * without requiring individual bank accounts, account numbers, or bank names.
 */
@Composable
fun OpeningBalanceScreen(
    viewModel: FinanceViewModel,
    onCompleted: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    var amountText by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                enabled = !isSaving,
                onClick = { viewModel.skipOpeningBalance(onCompleted) }
            ) {
                Text("Skip", color = FinscheAdaptiveColors.subText, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.weight(0.6f))

        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(listOf(FinschePurpleVibrant, FinschePurplePrimary))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "How much money do you\ncurrently have?",
            color = FinscheAdaptiveColors.heading,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 34.sp
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Enter your total available money across all your accounts and cash.",
            color = FinscheAdaptiveColors.subText,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(34.dp))

        GlassCard(
            level = LiquidGlassLevel.Medium,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = prefs.currencySymbol,
                    color = FinscheAdaptiveColors.tealText,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = CurrencyFormatter.sanitizeDecimalInput(it)
                        errorMsg = null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    cursorBrush = SolidColor(FinscheAdaptiveColors.indigoAccent),
                    textStyle = FinscheNumberStyles.heroAmount.copy(
                        color = FinscheAdaptiveColors.heading,
                        fontSize = 40.sp
                    ),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (amountText.isEmpty()) {
                                Text(
                                    text = "0",
                                    color = FinscheAdaptiveColors.mutedText.copy(alpha = 0.6f),
                                    style = FinscheNumberStyles.heroAmount.copy(fontSize = 40.sp)
                                )
                            }
                            inner()
                        }
                    }
                )
            }
        }

        errorMsg?.let { err ->
            Spacer(Modifier.height(12.dp))
            Text(err, color = FinscheAdaptiveColors.expenseText, fontSize = 13.sp)
        }

        Spacer(Modifier.weight(1f))

        GlassButton(
            text = if (isSaving) "Saving..." else "Continue",
            enabled = !isSaving,
            style = GlassButtonStyle.Teal,
            height = 56.dp,
            onClick = {
                val value = amountText.toDoubleOrNull() ?: 0.0
                if (value < 0.0) {
                    errorMsg = "Balance cannot be negative"
                    return@GlassButton
                }
                isSaving = true
                viewModel.setOpeningBalance(
                    amount = value,
                    onDone = {
                        isSaving = false
                        onCompleted()
                    },
                    onFailure = {
                        isSaving = false
                        errorMsg = it
                    }
                )
            }
        )
        Spacer(Modifier.height(12.dp))
    }
}
