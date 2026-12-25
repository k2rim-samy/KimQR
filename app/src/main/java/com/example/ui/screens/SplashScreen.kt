package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.QRMasterViewModel
import com.example.ui.theme.KimQrDisplayFont
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    viewModel: QRMasterViewModel,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToPasscode: () -> Unit,
    onNavigateToMain: () -> Unit
) {
    val onboardingDone by viewModel.onboardingCompleted.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()

    val scaleAnim = remember { Animatable(0.88f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(1f, animationSpec = tween(220))
        scaleAnim.animateTo(1f, animationSpec = tween(240, easing = FastOutSlowInEasing))
        delay(120L)

        when {
            !onboardingDone -> onNavigateToOnboarding()
            viewModel.hasAnyAppLock() && !isUnlocked -> onNavigateToPasscode()
            else -> onNavigateToMain()
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        // Subtle editorial ambient glow and optical corner reticles
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = size.minDimension * 0.65f
                ),
                radius = size.minDimension * 0.65f,
                center = Offset(size.width * 0.5f, size.height * 0.44f)
            )
            // Crisp architectural frame ticks
            val pad = 42.dp.toPx()
            val len = 24.dp.toPx()
            val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            val tickColor = primary.copy(alpha = 0.25f)
            val left = pad
            val top = size.height * 0.28f
            val right = size.width - pad
            val bottom = size.height * 0.72f
            drawPath(Path().apply { moveTo(left, top + len); lineTo(left, top); lineTo(left + len, top) }, tickColor, style = stroke)
            drawPath(Path().apply { moveTo(right - len, top); lineTo(right, top); lineTo(right, top + len) }, tickColor, style = stroke)
            drawPath(Path().apply { moveTo(left, bottom - len); lineTo(left, bottom); lineTo(left + len, bottom) }, tickColor, style = stroke)
            drawPath(Path().apply { moveTo(right - len, bottom); lineTo(right, bottom); lineTo(right, bottom - len) }, tickColor, style = stroke)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(24.dp)
                .alpha(alphaAnim.value)
                .scale(scaleAnim.value)
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(28.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_kimqr_mark),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(62.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = KimQrDisplayFont,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.0).sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Text(
                    text = stringResource(R.string.splash_tagline),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}
