package com.finsche.app.ui.screens.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinschePurpleVibrant
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.TripInvitePreview
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.components.glass.GlassButton
import com.finsche.app.ui.components.glass.GlassButtonStyle
import com.finsche.app.ui.components.glass.GlassCard
import com.finsche.app.ui.components.glass.LiquidGlassLevel

/**
 * Explicit Group Trip Join screen opened from `https://finsche.app/join/{token}` or
 * `finsche://join/{token}` deep links. Never auto-joins: requires authentication and an
 * explicit tap on "Join Trip".
 */
@Composable
fun JoinTripScreen(
    token: String,
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onRequireAuth: () -> Unit,
    onJoined: (String) -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    var preview by remember { mutableStateOf<TripInvitePreview?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isJoining by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(token) {
        isLoading = true
        errorMsg = null
        viewModel.lookupInvitePreview(token)
            .onSuccess { preview = it }
            .onFailure { errorMsg = it.message ?: "Invitation link could not be loaded" }
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .safeDrawingPadding()
    ) {
        FinscheSubTopBar(title = "Group Trip Invitation", onBack = onBack)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> CircularProgressIndicator(color = FinscheTeal)
                errorMsg != null && preview == null -> {
                    GlassCard(level = LiquidGlassLevel.Medium, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = FinscheExpense, modifier = Modifier.size(40.dp))
                            Text("Unable to Open Invitation", style = MaterialTheme.typography.titleMedium, color = FinscheAdaptiveColors.heading, fontWeight = FontWeight.Bold)
                            Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText, textAlign = TextAlign.Center)
                            GlassButton(text = "Go Back", style = GlassButtonStyle.Secondary, onClick = onBack)
                        }
                    }
                }
                preview != null -> {
                    val p = preview ?: return@Box
                    GlassCard(level = LiquidGlassLevel.Medium, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Brush.linearGradient(listOf(FinschePurplePrimary, FinschePurpleVibrant, FinscheTeal))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = FinscheWhite, modifier = Modifier.size(34.dp))
                            }
                            Text(p.tripName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading, textAlign = TextAlign.Center)
                            if (p.tripDescription.isNotBlank()) {
                                Text(p.tripDescription, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText, textAlign = TextAlign.Center)
                            }

                            Surface(
                                color = FinscheAdaptiveColors.indigoSoft,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = FinscheAdaptiveColors.indigoAccent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("${DateUtils.formatShort(p.startDate)} – ${DateUtils.formatDisplay(p.endDate)}", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.heading)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = FinscheAdaptiveColors.indigoAccent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("${p.memberCount} ${if (p.memberCount == 1) "participant" else "participants"} · Budget ${CurrencyFormatter.format(p.totalBudget, p.currencySymbol)}", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.heading)
                                    }
                                }
                            }

                            errorMsg?.let {
                                Text(it, color = FinscheExpense, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                            }

                            when {
                                p.isExpiredOrRevoked -> {
                                    Text("This invitation link has expired or been revoked by the group owner.", color = FinscheExpense, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                    GlassButton(text = "Close", style = GlassButtonStyle.Secondary, onClick = onBack)
                                }
                                p.isAlreadyMember -> {
                                    Text("You're already a member of this trip.", color = FinscheAdaptiveColors.tealText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    GlassButton(text = "Open Trip", style = GlassButtonStyle.Teal, onClick = { onJoined(p.budgetId) })
                                }
                                prefs.currentUserId.isBlank() -> {
                                    Text("Sign in to join this shared group trip.", color = FinscheAdaptiveColors.subText, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                    GlassButton(text = "Sign In to Join", style = GlassButtonStyle.Primary, onClick = onRequireAuth)
                                }
                                else -> {
                                    GlassButton(
                                        text = if (isJoining) "Joining..." else "Join Trip",
                                        style = GlassButtonStyle.Teal,
                                        enabled = !isJoining,
                                        onClick = {
                                            isJoining = true
                                            errorMsg = null
                                            viewModel.joinTrip(
                                                token = token,
                                                onJoined = { id ->
                                                    isJoining = false
                                                    onJoined(id)
                                                },
                                                onFailure = { err ->
                                                    isJoining = false
                                                    errorMsg = err
                                                }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
