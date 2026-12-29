package com.finsche.app.ui.screens.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.R
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheIndigo
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinscheNavyDeep
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheWhite
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    viewModel: AuthViewModel,
    onNavigate: (String) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "splash")
    val pulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val waveShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 36f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wave"
    )

    LaunchedEffect(Unit) {
        delay(1250L)
        val destination = viewModel.resolveStartDestination()
        onNavigate(destination)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(FinscheNavyDeep, FinscheNavy, Color(0xFF21316E))
                )
            )
    ) {
        // Animated brand-colored wave background matching UI showcase
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tealWave = Path().apply {
                moveTo(0f, h * 0.80f - waveShift)
                cubicTo(w * 0.30f, h * 0.72f + waveShift, w * 0.65f, h * 0.92f - waveShift, w, h * 0.78f + waveShift)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                tealWave,
                brush = Brush.horizontalGradient(
                    listOf(FinscheTeal.copy(alpha = 0.55f), FinscheBlue.copy(alpha = 0.45f))
                )
            )
            val blueWave = Path().apply {
                moveTo(0f, h * 0.86f + waveShift * 0.7f)
                cubicTo(w * 0.35f, h * 0.96f - waveShift, w * 0.70f, h * 0.80f + waveShift, w, h * 0.88f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                blueWave,
                brush = Brush.horizontalGradient(
                    listOf(FinscheBlue.copy(alpha = 0.65f), FinscheIndigo.copy(alpha = 0.75f))
                )
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.finsche_logo_icon),
                contentDescription = "Finsche Logo",
                modifier = Modifier
                    .size(116.dp)
                    .scale(pulse),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "finsche",
                color = FinscheWhite,
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                letterSpacing = (-1).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your Money, Organized",
                color = FinscheWhite.copy(alpha = 0.82f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp
            )
            Spacer(Modifier.height(48.dp))
            CircularProgressIndicator(
                color = FinscheTeal,
                strokeWidth = 3.dp,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}
