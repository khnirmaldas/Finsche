package com.finsche.app.ui.screens.auth

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheBackground
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheBlueSoft
import com.finsche.app.core.theme.FinscheIndigoSoft
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealSoft
import com.finsche.app.core.theme.FinscheTextMuted
import com.finsche.app.core.theme.FinscheTextSecondary
import com.finsche.app.ui.components.PrimaryGradientButton
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val softBg: Color
)

private val onboardingPages = listOf(
    OnboardingPage(
        title = "Your Money,\nOrganised",
        subtitle = "Track all your money in one place with one simple available balance.",
        icon = Icons.Filled.AccountBalanceWallet,
        accent = FinscheNavy,
        softBg = FinscheIndigoSoft
    ),
    OnboardingPage(
        title = "Plan Your\nSpending",
        subtitle = "Manage budgets, trips and shared expenses with smart splitting and settlements.",
        icon = Icons.Filled.Groups,
        accent = FinscheBlue,
        softBg = FinscheBlueSoft
    ),
    OnboardingPage(
        title = "Understand\nYour Money",
        subtitle = "Discover spending patterns, monitor cash flow and grow your savings consistently.",
        icon = Icons.Filled.Insights,
        accent = FinscheTeal,
        softBg = FinscheTealSoft
    )
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == onboardingPages.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FinscheBackground)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            if (!isLast) {
                TextButton(onClick = onFinished) {
                    Text("Skip", color = FinscheTextSecondary, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Spacer(Modifier.height(48.dp))
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { idx ->
            val page = onboardingPages[idx]
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(page.softBg, page.accent.copy(alpha = 0.08f), Color.Transparent)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .clip(RoundedCornerShape(36.dp))
                            .background(
                                Brush.linearGradient(listOf(page.accent, FinscheTeal.copy(alpha = 0.9f)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = page.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(66.dp)
                        )
                    }
                }
                Spacer(Modifier.height(40.dp))
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = FinscheNavy,
                    textAlign = TextAlign.Center,
                    lineHeight = 36.sp
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = page.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = FinscheTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(onboardingPages.size) { index ->
                val selected = pagerState.currentPage == index
                val color by animateColorAsState(
                    if (selected) FinscheNavy else FinscheTextMuted.copy(alpha = 0.35f),
                    label = "dot"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (selected) 24.dp else 8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }

        PrimaryGradientButton(
            text = if (isLast) "Get Started" else "Next",
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            useTealGradient = isLast,
            onClick = {
                if (isLast) {
                    onFinished()
                } else {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                }
            }
        )
        Spacer(Modifier.height(12.dp))
    }
}
