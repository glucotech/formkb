package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.PortalStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPromiseSheet(
    strings: PortalStrings,
    onDismiss: () -> Unit,
) {
    var showFullPolicyDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.privacyTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.privacySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            PrivacyGuaranteeRow(
                icon = Icons.Rounded.CloudOff,
                title = strings.privacyPoint1Title,
                body = strings.privacyPoint1Body,
            )
            PrivacyGuaranteeRow(
                icon = Icons.Rounded.PhoneAndroid,
                title = strings.privacyPoint2Title,
                body = strings.privacyPoint2Body,
            )
            PrivacyGuaranteeRow(
                icon = Icons.Rounded.Lock,
                title = strings.privacyPoint3Title,
                body = strings.privacyPoint3Body,
            )
            PrivacyGuaranteeRow(
                icon = Icons.Rounded.CameraAlt,
                title = strings.captureCamera,
                body = strings.privacyCameraDisclosure,
            )
            PrivacyGuaranteeRow(
                icon = Icons.Rounded.DeleteSweep,
                title = strings.privacyPoint4Title,
                body = strings.privacyPoint4Body,
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("developer_credit_card"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = strings.developerCreditLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                    )
                    Text(
                        text = strings.developerCreditName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.independentDisclaimer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "${strings.appTitle} v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                }
            }

            OutlinedButton(
                onClick = { showFullPolicyDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("read_full_privacy_policy_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.readFullPolicyBtn,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("privacy_sheet_got_it_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text(strings.privacyGotIt, style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showFullPolicyDialog) {
        FullPrivacyPolicyDialog(
            strings = strings,
            onDismiss = { showFullPolicyDialog = false },
        )
    }
}

@Composable
private fun FullPrivacyPolicyDialog(
    strings: PortalStrings,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.fullPolicyTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PolicySection(
                    heading = "Effective Date: December 27, 2026",
                    body = "Developer: Kashinath Ram Bongarge\nPackage: ${BuildConfig.APPLICATION_ID}\nContact: ktphobian@gmail.com",
                )
                PolicySection(
                    heading = "1. Information We Collect",
                    body = "None. SizeMitra requires no account, login, email, phone number, or internet connection. It does not collect analytics, crash telemetry, advertising IDs, location data, or copies of your photos, signatures, or PDFs. android.permission.INTERNET is not requested.",
                )
                PolicySection(
                    heading = "2. On-Device Processing",
                    body = "All cropping, KB compression, signature cleaning, and PDF building run locally in device memory. Saved files go only to Pictures/SizeMitra or Downloads/SizeMitra. Only language and theme preferences are stored locally via SharedPreferences.",
                )
                PolicySection(
                    heading = "3. Permissions Used",
                    body = "• CAMERA (optional): Requested only when you tap Capture/Scan to take a photo locally. Never used in the background.\n• Photo Picker (PickVisualMedia): Zero-permission gallery selection.\n• WRITE_EXTERNAL_STORAGE (maxSdkVersion=28): Used only on Android 9 and older. Android 10+ uses Scoped Storage.",
                )
                PolicySection(
                    heading = "4. Data Sharing & Third Parties",
                    body = "SizeMitra never sells, shares, or transfers data to third parties, advertisers, or servers. Files leave the app only when you manually tap Share or Copy using Android's Share Sheet or clipboard (restricted FileProvider URI, exported=false).",
                )
                PolicySection(
                    heading = "5. Cloud Backup & Deletion",
                    body = "android:allowBackup is set to false and backup/data-extraction rules exclude local exports, the local history database, and preferences from cloud backups. Clear Recent Exports anytime in the Custom tab. Uninstalling deletes all internal app data.",
                )
                PolicySection(
                    heading = "6. Children's Privacy & Disclaimer",
                    body = "SizeMitra collects no personal information from anyone, including children under 13. It is an independent utility not affiliated with any government agency, portal, or exam board.",
                )
                PolicySection(
                    heading = "7. Policy Updates & Contact",
                    body = "Any future changes will be updated inside the app and on the hosted privacy policy page. Questions? Contact Kashinath Ram Bongarge at ktphobian@gmail.com.",
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_full_policy_dialog_button"),
            ) {
                Text(strings.privacyGotIt)
            }
        },
    )
}

@Composable
private fun PolicySection(heading: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PrivacyGuaranteeRow(
    icon: ImageVector,
    title: String,
    body: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
