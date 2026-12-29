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
import com.finsche.app.core.util.CurrencyFormatter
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
            .background(Color(0xFF0D1424))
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
                Text("Skip", color = Color(0xFFA2ADC2), fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.weight(0.6f))

        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF7135E8), Color(0xFF4F2BC4)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = Color(0xFFF5F6FF),
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "How much money do you\ncurrently have?",
            color = Color(0xFFF5F6FF),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 34.sp
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Enter your total available money across all your accounts and cash.",
            color = Color(0xFFA2ADC2),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(34.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF172136))
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Text(
                text = prefs.currencySymbol,
                color = Color(0xFF2ED49A),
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
                cursorBrush = SolidColor(Color(0xFF813CF0)),
                textStyle = TextStyle(
                    color = Color(0xFFF5F6FF),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                ),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (amountText.isEmpty()) {
                            Text(
                                text = "0",
                                color = Color(0xFFF5F6FF).copy(alpha = 0.45f),
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        inner()
                    }
                }
            )
        }

        errorMsg?.let { err ->
            Spacer(Modifier.height(12.dp))
            Text(err, color = Color(0xFFF87171), fontSize = 13.sp)
        }

        Spacer(Modifier.weight(1f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF2ED49A), Color(0xFF18B47F)))
                )
                .clickable(enabled = !isSaving) {
                    val value = amountText.toDoubleOrNull() ?: 0.0
                    if (value < 0.0) {
                        errorMsg = "Balance cannot be negative"
                        return@clickable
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
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isSaving) "Saving..." else "Continue",
                color = Color(0xFF052016),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}
