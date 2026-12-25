package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.QRMasterViewModel
import com.example.ui.theme.KimQrDisplayFont
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val icon: ImageVector,
    val titleRes: Int,
    val descRes: Int,
    val artKind: Int
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    viewModel: QRMasterViewModel,
    onNavigateToMain: () -> Unit
) {
    val slides = listOf(
        OnboardingSlide(Icons.Rounded.QrCodeScanner, R.string.onboarding_slide1_title, R.string.onboarding_slide1_desc, 0),
        OnboardingSlide(Icons.Rounded.Palette, R.string.onboarding_slide2_title, R.string.onboarding_slide2_desc, 1),
        OnboardingSlide(Icons.Rounded.VerifiedUser, R.string.onboarding_slide3_title, R.string.onboarding_slide3_desc, 2)
    )

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = KimQrDisplayFont,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )

                TextButton(
                    onClick = {
                        viewModel.completeOnboarding()
                        onNavigateToMain()
                    },
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.btn_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val slide = slides[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    OnboardingArtworkStage(
                        artKind = slide.artKind,
                        icon = slide.icon,
                        contentDescription = stringResource(slide.titleRes)
                    )

                    Spacer(modifier = Modifier.height(36.dp))

                    Text(
                        text = stringResource(slide.titleRes),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = KimQrDisplayFont,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(slide.descRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 22.dp)
            ) {
                repeat(slides.size) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 32.dp else 8.dp,
                        animationSpec = spring(dampingRatio = 0.72f),
                        label = "dot_w"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }

            val isLastPage = pagerState.currentPage == slides.lastIndex
            Button(
                onClick = {
                    if (isLastPage) {
                        viewModel.completeOnboarding()
                        onNavigateToMain()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("onboarding_next_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = stringResource(if (isLastPage) R.string.btn_start_now else R.string.btn_next),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (!isLastPage) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun OnboardingArtworkStage(
    artKind: Int,
    icon: ImageVector,
    contentDescription: String
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline

    Box(
        modifier = Modifier
            .size(230.dp)
            .clip(RoundedCornerShape(40.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        surface,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    )
                )
            )
            .border(1.dp, outline.copy(alpha = 0.55f), RoundedCornerShape(40.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(22.dp)) {
            when (artKind) {
                0 -> {
                    // Optical viewfinder brackets + scan laser beam
                    val s = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    val l = 28.dp.toPx()
                    drawPath(Path().apply { moveTo(0f, l); lineTo(0f, 0f); lineTo(l, 0f) }, primary, style = s)
                    drawPath(Path().apply { moveTo(size.width - l, 0f); lineTo(size.width, 0f); lineTo(size.width, l) }, primary, style = s)
                    drawPath(Path().apply { moveTo(0f, size.height - l); lineTo(0f, size.height); lineTo(l, size.height) }, primary, style = s)
                    drawPath(Path().apply { moveTo(size.width - l, size.height); lineTo(size.width, size.height); lineTo(size.width, size.height - l) }, primary, style = s)
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, primary, Color.Transparent)),
                        start = Offset(10f, size.height * 0.58f),
                        end = Offset(size.width - 10f, size.height * 0.58f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                1 -> {
                    // Stylized geometric modular QR tiles
                    val tile = size.width / 5f
                    val dots = listOf(
                        0 to 0, 1 to 0, 4 to 0,
                        0 to 1, 3 to 1, 4 to 1,
                        1 to 3, 4 to 3,
                        0 to 4, 3 to 4, 4 to 4
                    )
                    dots.forEachIndexed { idx, (c, r) ->
                        val col = if (idx % 3 == 0) primary.copy(alpha = 0.25f) else tertiary.copy(alpha = 0.2f)
                        drawRoundRect(
                            color = col,
                            topLeft = Offset(c * tile + 4f, r * tile + 4f),
                            size = Size(tile - 8f, tile - 8f),
                            cornerRadius = CornerRadius(8.dp.toPx())
                        )
                    }
                }
                else -> {
                    // Concentric offline security rings
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(color = primary.copy(alpha = 0.14f), radius = size.minDimension * 0.48f, center = c, style = Stroke(2.dp.toPx()))
                    drawCircle(color = primary.copy(alpha = 0.24f), radius = size.minDimension * 0.35f, center = c, style = Stroke(2.dp.toPx()))
                }
            }
        }

        Surface(
            modifier = Modifier.size(86.dp),
            shape = RoundedCornerShape(26.dp),
            color = primary,
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(44.dp)
                )
            }
        }
    }
}
