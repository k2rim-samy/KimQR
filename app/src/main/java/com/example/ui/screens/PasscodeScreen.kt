package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.QRMasterViewModel
import com.example.ui.theme.KimQrDisplayFont
import com.example.util.BiometricLockHelper

@Composable
fun PasscodeScreen(
    viewModel: QRMasterViewModel,
    onUnlockSuccess: () -> Unit
) {
    val context = LocalContext.current
    val savedPasscode by viewModel.passcode.collectAsState()
    val biometricEnabled by viewModel.biometricLockEnabled.collectAsState()
    val biometricAvailable = remember { BiometricLockHelper.isDeviceAuthAvailable(context) }
    val promptTitle = stringResource(R.string.biometric_prompt_title)
    val promptSubtitle = stringResource(R.string.biometric_prompt_subtitle)

    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val pinErrorMsg = stringResource(R.string.passcode_error_msg)

    fun launchBiometric() {
        BiometricLockHelper.promptUnlock(
            context = context,
            title = promptTitle,
            subtitle = promptSubtitle,
            onSuccess = onUnlockSuccess,
            onError = { msg -> if (msg.isNotBlank()) errorMsg = msg }
        )
    }

    LaunchedEffect(biometricEnabled, biometricAvailable) {
        if (biometricEnabled && biometricAvailable) {
            launchBiometric()
        } else if (!biometricEnabled && savedPasscode == null) {
            onUnlockSuccess()
        }
    }

    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.2f),
                    radius = size.minDimension * 0.7f
                ),
                radius = size.minDimension * 0.7f,
                center = Offset(size.width * 0.5f, size.height * 0.2f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 400.dp)
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.passcode_title),
                        tint = primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.passcode_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = KimQrDisplayFont,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (savedPasscode != null) {
                Text(
                    text = stringResource(R.string.passcode_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    for (i in 0 until 4) {
                        val filled = i < enteredPin.length
                        val dotSize by animateDpAsState(
                            targetValue = if (filled) 20.dp else 14.dp,
                            animationSpec = spring(dampingRatio = 0.55f),
                            label = "pin_dot"
                        )
                        Box(
                            modifier = Modifier.size(22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(dotSize)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) primary else Color.Transparent
                                    )
                                    .border(
                                        width = 2.dp,
                                        color = if (filled) primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (errorMsg != null) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            } else {
                Spacer(modifier = Modifier.height(18.dp))
            }

            if (savedPasscode != null) {
                Spacer(modifier = Modifier.height(16.dp))
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            row.forEach { digit ->
                                PinKeypadButton(digit = digit) {
                                    if (enteredPin.length < 4) {
                                        val next = enteredPin + digit
                                        enteredPin = next
                                        errorMsg = null
                                        if (next.length == 4) {
                                            if (next == savedPasscode) onUnlockSuccess()
                                            else {
                                                errorMsg = pinErrorMsg
                                                enteredPin = ""
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        if (biometricEnabled && biometricAvailable) {
                            IconButton(
                                onClick = { launchBiometric() },
                                modifier = Modifier.size(76.dp).testTag("passcode_biometric_icon_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = stringResource(R.string.btn_unlock_biometric),
                                    tint = primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(76.dp))
                        }

                        PinKeypadButton(digit = "0") {
                            if (enteredPin.length < 4) {
                                val next = enteredPin + "0"
                                enteredPin = next
                                errorMsg = null
                                if (next.length == 4) {
                                    if (next == savedPasscode) onUnlockSuccess()
                                    else {
                                        errorMsg = pinErrorMsg
                                        enteredPin = ""
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = { if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1) },
                            modifier = Modifier.size(76.dp).testTag("passcode_backspace_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = stringResource(R.string.passcode_backspace),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            if (biometricEnabled && biometricAvailable) {
                Spacer(modifier = Modifier.height(26.dp))
                FilledTonalButton(
                    onClick = { launchBiometric() },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("passcode_biometric_button")
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_unlock_biometric), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun PinKeypadButton(
    digit: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape)
            .clickable(onClick = onClick)
            .testTag("pin_key_$digit"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                fontSize = 27.sp,
                fontFamily = KimQrDisplayFont,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
