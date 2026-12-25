package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.GenTabType
import com.example.ui.QRMasterViewModel
import com.example.ui.theme.KimQrMonoFont
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.BarcodeGenerator
import com.example.util.CalendarEventQrData
import com.example.util.EmailQrData
import com.example.util.GeoQrData
import com.example.util.LinkAnalysis
import com.example.util.LinkRiskLevel
import com.example.util.LinkRiskReason
import com.example.util.LinkSafetyAnalyzer
import com.example.util.QRExportHelper
import com.example.util.QRFormatUtils
import com.example.util.ScanResultData
import com.example.util.SmsQrData
import com.example.util.VCardQrData
import com.example.util.WifiQrData
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScanResultSheet(
    result: ScanResultData,
    viewModel: QRMasterViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val privacyMode by viewModel.privacyMode.collectAsState()
    val confirmBeforeLink by viewModel.confirmBeforeLink.collectAsState()
    val activeEntity by viewModel.activeScanHistoryItem.collectAsState()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showRawText by remember { mutableStateOf(false) }
    var revealWifiSecret by remember { mutableStateOf(false) }
    var pendingExternalUrl by remember { mutableStateOf<String?>(null) }
    var pendingVirusTotalUrl by remember { mutableStateOf<String?>(null) }

    val isBarcode = QRFormatUtils.isBarcodeFormat(result.format)
    val wifiData = remember(result.content) { QRFormatUtils.parseWifiQr(result.content) }
    val vcardData = remember(result.content) { QRFormatUtils.parseVCardQr(result.content) }
    val calendarData = remember(result.content) { QRFormatUtils.parseCalendarEventQr(result.content) }
    val emailData = remember(result.content) { QRFormatUtils.parseEmailQr(result.content) }
    val smsData = remember(result.content) { QRFormatUtils.parseSmsQr(result.content) }
    val geoData = remember(result.content) { QRFormatUtils.parseGeoQr(result.content) }
    val isPhone = remember(result.content) { result.content.trim().startsWith("tel:", ignoreCase = true) }
    val linkAnalysis = remember(result.content) {
        if (LinkSafetyAnalyzer.isWebUrl(result.content)) LinkSafetyAnalyzer.analyze(result.content) else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isBarcode) Icons.Default.ViewWeek else Icons.Default.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBarcode) {
                                    stringResource(R.string.scan_result_type_barcode_label, result.format)
                                } else {
                                    stringResource(R.string.scan_result_type_qr_label)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.toggleFavoriteForCurrentScan() },
                        modifier = Modifier.testTag("result_favorite_btn")
                    ) {
                        val isFav = activeEntity?.isFavorite == true
                        Icon(
                            imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(R.string.btn_favorite),
                            tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (activeEntity != null) {
                        IconButton(
                            onClick = { viewModel.deleteCurrentScanFromHistory() },
                            modifier = Modifier.testTag("result_delete_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.btn_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("result_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.btn_dismiss)
                        )
                    }
                }
            }

            // Smart Type Section
            when {
                linkAnalysis != null -> {
                    LinkSafetyCard(
                        analysis = linkAnalysis,
                        onOpenLink = {
                            if (confirmBeforeLink || linkAnalysis.riskLevel != LinkRiskLevel.SAFE) {
                                pendingExternalUrl = linkAnalysis.normalizedUrl
                            } else {
                                launchUrlSafely(context, linkAnalysis.normalizedUrl)
                            }
                        },
                        onCheckExternally = {
                            pendingVirusTotalUrl = linkAnalysis.normalizedUrl
                        }
                    )
                }

                wifiData != null -> {
                    WifiResultCard(
                        wifi = wifiData,
                        maskPassword = privacyMode && !revealWifiSecret,
                        isMaskedMode = privacyMode,
                        revealed = revealWifiSecret,
                        onToggleReveal = { revealWifiSecret = !revealWifiSecret },
                        onConnect = { connectToWifi(context, wifiData) },
                        onCopyPassword = {
                            QRExportHelper.copyTextToClipboard(context, "Wi-Fi Password", wifiData.password)
                            Toast.makeText(context, R.string.toast_password_copied, Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                vcardData != null -> {
                    ContactResultCard(
                        vcard = vcardData,
                        onSaveContact = { openInsertContact(context, vcardData) }
                    )
                }

                calendarData != null -> {
                    CalendarResultCard(
                        event = calendarData,
                        onAddToCalendar = { openInsertCalendar(context, calendarData) }
                    )
                }

                emailData != null -> {
                    EmailResultCard(
                        email = emailData,
                        onSendEmail = { openEmailIntent(context, emailData) }
                    )
                }

                smsData != null -> {
                    SmsResultCard(
                        sms = smsData,
                        onSendSms = { openSmsIntent(context, smsData) }
                    )
                }

                geoData != null -> {
                    GeoResultCard(
                        geo = geoData,
                        onOpenMap = { openGeoIntent(context, result.content) }
                    )
                }

                isPhone -> {
                    val number = result.content.trim().substringAfter("tel:", result.content.trim())
                    PhoneResultCard(
                        phoneNumber = number,
                        onCall = { launchDialer(context, number) },
                        onSaveContact = { openInsertContact(context, VCardQrData(name = "", phone = number)) }
                    )
                }

                isBarcode -> {
                    BarcodeResultCard(
                        code = result.content,
                        format = result.format,
                        onSearchWeb = {
                            val encoded = URLEncoder.encode(result.content, "UTF-8")
                            val url = "https://www.google.com/search?q=$encoded"
                            if (confirmBeforeLink) pendingExternalUrl = url
                            else launchUrlSafely(context, url)
                        }
                    )
                }

                else -> {
                    PlainTextResultCard(
                        text = result.content,
                        onSearchWeb = {
                            val encoded = URLEncoder.encode(result.content.take(120), "UTF-8")
                            val url = "https://www.google.com/search?q=$encoded"
                            if (confirmBeforeLink) pendingExternalUrl = url
                            else launchUrlSafely(context, url)
                        }
                    )
                }
            }

            if (showRawText) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = result.content,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = KimQrMonoFont),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Universal Action Strip
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = {
                        QRExportHelper.copyTextToClipboard(context, "KimQR", result.content)
                        Toast.makeText(context, R.string.toast_copied, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("result_copy_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_copy))
                }

                FilledTonalButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, result.content)
                        }
                        context.startActivity(
                            Intent.createChooser(shareIntent, context.getString(R.string.share_text_chooser))
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("result_share_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_share))
                }

                OutlinedButton(
                    onClick = {
                        if (isBarcode) {
                            val bType = try {
                                BarcodeGenerator.BarcodeType.valueOf(result.format)
                            } catch (_: Exception) {
                                BarcodeGenerator.BarcodeType.CODE_128
                            }
                            viewModel.setGenTabType(GenTabType.BARCODE)
                            viewModel.updateBarcodeType(bType)
                            viewModel.updateBarcodeContent(result.content)
                        } else {
                            viewModel.setGenTabType(GenTabType.QR_CODE)
                            val inferred = QRFormatUtils.parseTypeAndDescription(context, result.content).first
                            viewModel.updateGenContent(result.content, inferred)
                        }
                        viewModel.requestTab(1)
                        onDismiss()
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("result_recreate_btn")
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_recreate_qr))
                }

                OutlinedButton(
                    onClick = { showRawText = !showRawText },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("result_raw_btn")
                ) {
                    Text(stringResource(if (showRawText) R.string.btn_hide_raw else R.string.btn_show_raw))
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("result_scan_new_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.btn_scan_new))
            }
        }
    }

    if (pendingExternalUrl != null) {
        val url = pendingExternalUrl!!
        val domain = LinkSafetyAnalyzer.analyze(url).displayDomain.ifBlank { url }
        AlertDialog(
            onDismissRequest = { pendingExternalUrl = null },
            title = { Text(stringResource(R.string.link_confirm_dialog_title)) },
            text = { Text(stringResource(R.string.link_confirm_dialog_desc, domain)) },
            confirmButton = {
                Button(onClick = {
                    pendingExternalUrl = null
                    launchUrlSafely(context, url)
                }) {
                    Text(stringResource(R.string.btn_open_link))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingExternalUrl = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    if (pendingVirusTotalUrl != null) {
        val checkTarget = pendingVirusTotalUrl!!
        AlertDialog(
            onDismissRequest = { pendingVirusTotalUrl = null },
            title = { Text(stringResource(R.string.link_external_check_title)) },
            text = { Text(stringResource(R.string.link_external_check_desc)) },
            confirmButton = {
                Button(onClick = {
                    pendingVirusTotalUrl = null
                    val encoded = URLEncoder.encode(checkTarget, "UTF-8")
                    launchUrlSafely(context, "https://www.virustotal.com/gui/search/$encoded")
                }) {
                    Text(stringResource(R.string.link_external_check_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingVirusTotalUrl = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun LinkSafetyCard(
    analysis: LinkAnalysis,
    onOpenLink: () -> Unit,
    onCheckExternally: () -> Unit
) {
    val (accentColor, badgeRes, icon) = when (analysis.riskLevel) {
        LinkRiskLevel.SAFE -> Triple(SuccessGreen, R.string.link_safe_badge, Icons.Default.VerifiedUser)
        LinkRiskLevel.CAUTION -> Triple(WarningAmber, R.string.link_caution_badge, Icons.Default.Shield)
        LinkRiskLevel.HIGH_RISK -> Triple(MaterialTheme.colorScheme.error, R.string.link_danger_badge, Icons.Default.Warning)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accentColor.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(badgeRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = stringResource(R.string.link_domain_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = analysis.displayDomain.ifBlank { analysis.normalizedUrl },
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = KimQrMonoFont),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = analysis.normalizedUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            analysis.reasons.forEach { reason ->
                val reasonRes = when (reason) {
                    LinkRiskReason.SHORTENED_DOMAIN -> R.string.link_reason_shortener
                    LinkRiskReason.IP_ADDRESS_HOST -> R.string.link_reason_ip
                    LinkRiskReason.HOMOGRAPH_OR_IDN -> R.string.link_reason_homograph
                    LinkRiskReason.USERINFO_OBFUSCATION -> R.string.link_reason_userinfo
                    LinkRiskReason.LONG_CONFUSING_SUBDOMAIN -> R.string.link_reason_subdomain
                    LinkRiskReason.SUSPICIOUS_KEYWORDS -> R.string.link_reason_keywords
                    LinkRiskReason.UNENCRYPTED_HTTP -> R.string.link_reason_http
                    LinkRiskReason.DISPLAY_TEXT_MISMATCH -> R.string.link_reason_mismatch
                }
                Text(
                    text = "• ${stringResource(reasonRes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = accentColor
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenLink,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("result_open_link_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_open_link))
                }
                OutlinedButton(
                    onClick = onCheckExternally,
                    modifier = Modifier.height(48.dp).testTag("result_check_external_btn")
                ) {
                    Text(stringResource(R.string.link_external_check_btn))
                }
            }
        }
    }
}

@Composable
private fun WifiResultCard(
    wifi: WifiQrData,
    maskPassword: Boolean,
    isMaskedMode: Boolean,
    revealed: Boolean,
    onToggleReveal: () -> Unit,
    onConnect: () -> Unit,
    onCopyPassword: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = wifi.ssid,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "${stringResource(R.string.wifi_label_security)}: ${wifi.security}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (wifi.password.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.wifi_label_password),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (maskPassword) "••••••••" else wifi.password,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = KimQrMonoFont)
                        )
                    }
                    if (isMaskedMode) {
                        IconButton(onClick = onToggleReveal) {
                            Icon(
                                imageVector = if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = stringResource(
                                    if (revealed) R.string.btn_hide_secret else R.string.btn_reveal_secret
                                )
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.wifi_open_network),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onConnect,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(stringResource(R.string.btn_connect_wifi))
                }
                if (wifi.password.isNotBlank()) {
                    OutlinedButton(
                        onClick = onCopyPassword,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.btn_copy_password))
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactResultCard(vcard: VCardQrData, onSaveContact: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(vcard.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (vcard.org.isNotBlank()) Text("${stringResource(R.string.label_contact_org)}: ${vcard.org}", style = MaterialTheme.typography.bodySmall)
            if (vcard.phone.isNotBlank()) Text("${stringResource(R.string.label_contact_phone)}: ${vcard.phone}", style = MaterialTheme.typography.bodySmall)
            if (vcard.email.isNotBlank()) Text("${stringResource(R.string.label_contact_email)}: ${vcard.email}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
            Button(onClick = onSaveContact, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.btn_save_contact))
            }
        }
    }
}

@Composable
private fun CalendarResultCard(event: CalendarEventQrData, onAddToCalendar: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(event.summary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (event.rawStart.isNotBlank()) {
                Text("${stringResource(R.string.label_event_time)}: ${event.rawStart}", style = MaterialTheme.typography.bodySmall)
            }
            if (event.location.isNotBlank()) {
                Text("${stringResource(R.string.label_event_location)}: ${event.location}", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(4.dp))
            Button(onClick = onAddToCalendar, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.btn_add_calendar))
            }
        }
    }
}

@Composable
private fun EmailResultCard(email: EmailQrData, onSendEmail: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(email.address, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (email.subject.isNotBlank()) Text(email.subject, style = MaterialTheme.typography.bodyMedium)
            if (email.body.isNotBlank()) Text(email.body, style = MaterialTheme.typography.bodySmall, maxLines = 3)
            Spacer(Modifier.height(4.dp))
            Button(onClick = onSendEmail, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(stringResource(R.string.btn_send_email))
            }
        }
    }
}

@Composable
private fun SmsResultCard(sms: SmsQrData, onSendSms: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Sms, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(sms.phone, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (sms.message.isNotBlank()) Text(sms.message, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
            Button(onClick = onSendSms, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(stringResource(R.string.btn_send_sms))
            }
        }
    }
}

@Composable
private fun GeoResultCard(geo: GeoQrData, onOpenMap: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("${geo.lat}, ${geo.lon}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Button(onClick = onOpenMap, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(stringResource(R.string.btn_open_map))
            }
        }
    }
}

@Composable
private fun PhoneResultCard(
    phoneNumber: String,
    onCall: () -> Unit,
    onSaveContact: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(phoneNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCall, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text(stringResource(R.string.btn_call_phone))
                }
                OutlinedButton(onClick = onSaveContact, modifier = Modifier.height(48.dp)) {
                    Text(stringResource(R.string.btn_save_contact))
                }
            }
        }
    }
}

@Composable
private fun BarcodeResultCard(code: String, format: String, onSearchWeb: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "${stringResource(R.string.label_barcode_format)}: $format",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = code,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = KimQrMonoFont),
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Button(onClick = onSearchWeb, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.btn_search_web))
            }
        }
    }
}

@Composable
private fun PlainTextResultCard(text: String, onSearchWeb: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = text, style = MaterialTheme.typography.bodyLarge)
            Button(onClick = onSearchWeb, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.btn_search_web))
            }
        }
    }
}

@Composable
fun BatchResultsDialog(
    items: List<ScanResultData>,
    onSelect: (ScanResultData) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scan_batch_title, items.size)) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                items(items) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(item) }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = item.format,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = item.content,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.btn_dismiss))
            }
        },
        dismissButton = {
            TextButton(onClick = onClear) {
                Text(stringResource(R.string.scan_batch_clear))
            }
        }
    )
}

private fun launchUrlSafely(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(context, R.string.no_app_for_action, Toast.LENGTH_SHORT).show()
    }
}

private fun launchDialer(context: Context, number: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    } catch (_: Exception) {
        Toast.makeText(context, R.string.no_app_for_action, Toast.LENGTH_SHORT).show()
    }
}

private fun openEmailIntent(context: Context, email: EmailQrData) {
    try {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email.address))
            if (email.subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, email.subject)
            if (email.body.isNotBlank()) putExtra(Intent.EXTRA_TEXT, email.body)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, R.string.no_app_for_action, Toast.LENGTH_SHORT).show()
    }
}

private fun openSmsIntent(context: Context, sms: SmsQrData) {
    try {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${sms.phone}")).apply {
            if (sms.message.isNotBlank()) putExtra("sms_body", sms.message)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, R.string.no_app_for_action, Toast.LENGTH_SHORT).show()
    }
}

private fun openGeoIntent(context: Context, rawUri: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rawUri)))
    } catch (_: Exception) {
        Toast.makeText(context, R.string.no_app_for_action, Toast.LENGTH_SHORT).show()
    }
}

private fun openInsertContact(context: Context, vcard: VCardQrData) {
    try {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            if (vcard.name.isNotBlank()) putExtra(ContactsContract.Intents.Insert.NAME, vcard.name)
            if (vcard.phone.isNotBlank()) putExtra(ContactsContract.Intents.Insert.PHONE, vcard.phone)
            if (vcard.email.isNotBlank()) putExtra(ContactsContract.Intents.Insert.EMAIL, vcard.email)
            if (vcard.org.isNotBlank()) putExtra(ContactsContract.Intents.Insert.COMPANY, vcard.org)
            if (vcard.title.isNotBlank()) putExtra(ContactsContract.Intents.Insert.JOB_TITLE, vcard.title)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, R.string.no_app_for_action, Toast.LENGTH_SHORT).show()
    }
}

private fun openInsertCalendar(context: Context, event: CalendarEventQrData) {
    try {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, event.summary)
            if (event.location.isNotBlank()) putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
            if (event.description.isNotBlank()) putExtra(CalendarContract.Events.DESCRIPTION, event.description)
            event.startMillis?.let { putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, it) }
            event.endMillis?.let { putExtra(CalendarContract.EXTRA_EVENT_END_TIME, it) }
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, R.string.no_app_for_action, Toast.LENGTH_SHORT).show()
    }
}

private fun connectToWifi(context: Context, wifi: WifiQrData) {
    try {
        val ssid = wifi.ssid
        val pass = wifi.password
        val type = wifi.security

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val builder = WifiNetworkSuggestion.Builder().setSsid(ssid)
            when {
                type.equals("WPA", ignoreCase = true) || type.equals("WPA2", ignoreCase = true) -> {
                    if (pass.length < 8) {
                        Toast.makeText(context, R.string.wifi_password_too_short, Toast.LENGTH_LONG).show()
                        return
                    }
                    builder.setWpa2Passphrase(pass)
                }
                type.equals("WPA3", ignoreCase = true) -> {
                    if (pass.length < 8) {
                        Toast.makeText(context, R.string.wifi_password_too_short, Toast.LENGTH_LONG).show()
                        return
                    }
                    builder.setWpa3Passphrase(pass)
                }
            }
            if (wifi.isHidden) {
                builder.setIsHiddenSsid(true)
            }
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val status = wifiManager.addNetworkSuggestions(listOf(builder.build()))
            if (status == WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS) {
                Toast.makeText(
                    context,
                    context.getString(R.string.wifi_suggestion_added, ssid),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.wifi_suggestion_failed, status),
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            @Suppress("DEPRECATION")
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            if (!wifiManager.isWifiEnabled) wifiManager.isWifiEnabled = true
            @Suppress("DEPRECATION")
            val config = WifiConfiguration().apply {
                SSID = "\"$ssid\""
                hiddenSSID = wifi.isHidden
                if (type.equals("nopass", ignoreCase = true) || pass.isEmpty()) {
                    allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE)
                } else {
                    preSharedKey = "\"$pass\""
                }
            }
            @Suppress("DEPRECATION")
            val netId = wifiManager.addNetwork(config)
            if (netId != -1) {
                @Suppress("DEPRECATION")
                wifiManager.enableNetwork(netId, true)
                Toast.makeText(context, context.getString(R.string.wifi_connecting, ssid), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, R.string.wifi_configure_failed, Toast.LENGTH_SHORT).show()
            }
        }
    } catch (e: Exception) {
        Toast.makeText(
            context,
            context.getString(R.string.wifi_error_generic, e.localizedMessage ?: ""),
            Toast.LENGTH_SHORT
        ).show()
    }
}
