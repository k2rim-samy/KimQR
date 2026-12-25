package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.QRMasterViewModel
import com.example.ui.ThemeMode
import com.example.ui.theme.BadgeBlue
import com.example.ui.theme.BadgeCyan
import com.example.ui.theme.BadgeOrange
import com.example.ui.theme.BadgeRose
import com.example.ui.theme.BadgeViolet
import com.example.ui.theme.KimQrDisplayFont
import com.example.util.BiometricLockHelper

@Composable
fun SettingsTab(viewModel: QRMasterViewModel) {
    val context = LocalContext.current

    val themeMode by viewModel.themeMode.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val beepEnabled by viewModel.beepEnabled.collectAsState()
    val vibrateEnabled by viewModel.vibrateEnabled.collectAsState()
    val autoSave by viewModel.autoSaveScanned.collectAsState()
    val confirmBeforeLink by viewModel.confirmBeforeLink.collectAsState()
    val batchDefault by viewModel.batchScanEnabled.collectAsState()
    val privacyMode by viewModel.privacyMode.collectAsState()
    val exportQuality by viewModel.qrExportQuality.collectAsState()
    val passcode by viewModel.passcode.collectAsState()
    val biometricEnabled by viewModel.biometricLockEnabled.collectAsState()

    val biometricAvailable = remember { BiometricLockHelper.isDeviceAuthAvailable(context) }

    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = KimQrDisplayFont,
                    fontWeight = FontWeight.ExtraBold
                )
            )

            // Appearance & Language
            SettingsSectionCard(title = stringResource(R.string.settings_section_appearance)) {
                SettingsIconHeader(Icons.Rounded.Palette, BadgeViolet, stringResource(R.string.settings_theme_mode_title))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        ThemeMode.SYSTEM to R.string.theme_system,
                        ThemeMode.LIGHT to R.string.theme_light,
                        ThemeMode.DARK to R.string.theme_dark
                    ).forEachIndexed { idx, (mode, labelRes) ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                            modifier = Modifier.testTag("theme_btn_${mode.name.lowercase()}")
                        ) { Text(stringResource(labelRes), maxLines = 1) }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingsIconHeader(Icons.Rounded.Language, BadgeBlue, stringResource(R.string.settings_current_language_title))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "SYSTEM" to R.string.lang_system,
                        "en" to R.string.lang_english,
                        "ar" to R.string.lang_arabic
                    ).forEachIndexed { idx, (code, labelRes) ->
                        SegmentedButton(
                            selected = appLanguage == code,
                            onClick = { viewModel.setAppLanguage(code) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                            modifier = Modifier.testTag("lang_btn_${code.lowercase()}")
                        ) { Text(stringResource(labelRes), maxLines = 1) }
                    }
                }
            }

            // Scanner & Safety
            SettingsSectionCard(title = stringResource(R.string.settings_section_scanner)) {
                SettingToggleRow(Icons.Rounded.VolumeUp, BadgeCyan, stringResource(R.string.settings_beep_title), stringResource(R.string.settings_beep_desc), beepEnabled, onCheckedChange = { viewModel.toggleBeep(it) })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(Icons.Rounded.Vibration, BadgeViolet, stringResource(R.string.settings_vibrate_title), stringResource(R.string.settings_vibrate_desc), vibrateEnabled, onCheckedChange = { viewModel.toggleVibrate(it) })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(Icons.Rounded.BookmarkAdded, MaterialTheme.colorScheme.primary, stringResource(R.string.settings_autosave_title), stringResource(R.string.settings_autosave_desc), autoSave, onCheckedChange = { viewModel.toggleAutoSave(it) })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(Icons.Rounded.Security, BadgeOrange, stringResource(R.string.settings_confirm_link_title), stringResource(R.string.settings_confirm_link_desc), confirmBeforeLink, onCheckedChange = { viewModel.toggleConfirmBeforeLink(it) })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(Icons.Rounded.DynamicFeed, BadgeBlue, stringResource(R.string.settings_batch_default_title), stringResource(R.string.settings_batch_default_desc), batchDefault, onCheckedChange = { viewModel.toggleBatchScan(it) })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingToggleRow(Icons.Rounded.VisibilityOff, BadgeRose, stringResource(R.string.settings_privacy_mode_title), stringResource(R.string.settings_privacy_mode_desc), privacyMode, onCheckedChange = { viewModel.togglePrivacyMode(it) })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingsIconHeader(Icons.Rounded.HighQuality, MaterialTheme.colorScheme.primary, stringResource(R.string.settings_export_title))
                Text(
                    text = stringResource(R.string.settings_export_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(512, 1024, 2048).forEach { q ->
                        FilterChip(
                            selected = exportQuality == q,
                            onClick = { viewModel.setQrExportQuality(q) },
                            shape = RoundedCornerShape(50),
                            label = { Text("${q}px") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Security & Data
            SettingsSectionCard(title = stringResource(R.string.settings_security_title)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsBadge(Icons.Rounded.Lock, BadgeViolet)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_passcode_title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            text = stringResource(
                                if (passcode != null) R.string.settings_passcode_desc_set
                                else R.string.settings_passcode_desc_unset
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        shape = RoundedCornerShape(50),
                        onClick = {
                            if (passcode != null) {
                                viewModel.setPasscode(null)
                                Toast.makeText(context, R.string.toast_pin_removed, Toast.LENGTH_SHORT).show()
                            } else {
                                pinInput = ""
                                showPinDialog = true
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("settings_pin_btn")
                    ) {
                        Text(
                            stringResource(
                                if (passcode != null) R.string.settings_passcode_btn_disable
                                else R.string.settings_passcode_btn_enable
                            )
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingToggleRow(
                    icon = Icons.Rounded.Fingerprint,
                    tint = MaterialTheme.colorScheme.primary,
                    title = stringResource(R.string.settings_biometric_title),
                    subtitle = stringResource(
                        if (biometricAvailable) R.string.settings_biometric_desc
                        else R.string.settings_biometric_unavailable
                    ),
                    checked = biometricEnabled,
                    enabled = biometricAvailable,
                    onCheckedChange = { enable ->
                        if (enable) {
                            BiometricLockHelper.promptUnlock(
                                context = context,
                                title = context.getString(R.string.biometric_prompt_title),
                                subtitle = context.getString(R.string.biometric_prompt_subtitle),
                                onSuccess = { viewModel.setBiometricLockEnabled(true) },
                                onError = { msg ->
                                    if (msg.isNotBlank()) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            )
                        } else {
                            viewModel.setBiometricLockEnabled(false)
                        }
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsBadge(Icons.Rounded.Replay, BadgeCyan)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_onboarding_reset_title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            text = stringResource(R.string.settings_onboarding_reset_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        shape = RoundedCornerShape(50),
                        onClick = {
                            viewModel.resetOnboarding()
                            Toast.makeText(context, R.string.toast_onboarding_reset, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.settings_onboarding_reset_btn)) }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsBadge(Icons.Rounded.DeleteForever, MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_clear_history_title),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = stringResource(R.string.settings_clear_history_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        shape = RoundedCornerShape(50),
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.btn_delete), color = MaterialTheme.colorScheme.error) }
                }
            }

            // About KimQR
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { showAboutSheet = true }
                    .testTag("settings_about_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsBadge(Icons.Rounded.Info, MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.about_btn_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.about_btn_desc, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(stringResource(R.string.settings_pin_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_pin_dialog_desc), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinInput.length == 4) {
                        viewModel.setPasscode(pinInput)
                        showPinDialog = false
                        Toast.makeText(context, R.string.toast_pin_set, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, R.string.toast_pin_invalid, Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.settings_pin_dialog_btn)) }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.dialog_clear_all_confirm_title)) },
            text = { Text(stringResource(R.string.dialog_clear_all_confirm_desc)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.clearAllHistory()
                        showClearConfirm = false
                        Toast.makeText(context, R.string.toast_history_clear_success, Toast.LENGTH_SHORT).show()
                    }
                ) { Text(stringResource(R.string.dialog_clear_all_confirm_btn)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }

    if (showAboutSheet) {
        AboutKimQRSheet(onDismiss = { showAboutSheet = false })
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsBadge(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsIconHeader(icon: ImageVector, tint: Color, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SettingsBadge(icon, tint)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsBadge(icon, tint)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}
