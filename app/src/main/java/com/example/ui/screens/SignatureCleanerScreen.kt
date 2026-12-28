package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.OutputFormat
import com.example.data.PortalPreset
import com.example.data.PortalPresetsCatalog
import com.example.data.PortalStrings
import com.example.engine.InkTone
import com.example.ui.SignatureUiState
import com.example.ui.theme.PortalMonoStyle
import java.util.Locale

@Composable
fun SignatureCleanerScreen(
    language: AppLanguage,
    strings: PortalStrings,
    state: SignatureUiState,
    onPickGallery: () -> Unit,
    onCaptureCamera: () -> Unit,
    onRotate: () -> Unit,
    onThresholdChange: (Float) -> Unit,
    onWhitenessChange: (Float) -> Unit,
    onInkToneChange: (InkTone) -> Unit,
    onToggleOriginal: (Boolean) -> Unit,
    onExportPreset: (PortalPreset) -> Unit,
    onExportCustom: (widthPx: Int, heightPx: Int, maxKb: Int) -> Unit,
    onCopyResult: () -> Unit,
    onShareResult: () -> Unit,
    onShowCustomDialog: (Boolean) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.sigTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = strings.sigSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.workingBitmap == null) {
            item(key = "empty_sig") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Draw,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                        Text(
                            text = strings.sigEmptyTitle,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = strings.sigEmptyHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onPickGallery,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("sig_pick_gallery_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.sigPickGallery)
                        }
                        OutlinedButton(
                            onClick = onCaptureCamera,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("sig_capture_camera_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                        ) {
                            Icon(
                                Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.sigCapturePaper, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        } else {
            // Live White Preview Canvas
            item(key = "preview") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !state.showOriginal,
                                    onClick = { onToggleOriginal(false) },
                                    label = { Text(strings.compareCleaned) },
                                    modifier = Modifier.testTag("sig_view_cleaned_chip"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                )
                                FilterChip(
                                    selected = state.showOriginal,
                                    onClick = { onToggleOriginal(true) },
                                    label = { Text(strings.compareOriginal) },
                                    modifier = Modifier.testTag("sig_view_original_chip"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = onRotate,
                                    modifier = Modifier.testTag("sig_rotate_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                        contentDescription = strings.rotateRight,
                                    )
                                }
                                IconButton(
                                    onClick = onClear,
                                    modifier = Modifier.testTag("sig_clear_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.changeImage,
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            val displayBmp = if (state.showOriginal) {
                                state.workingBitmap
                            } else {
                                state.cleanedBitmap ?: state.workingBitmap
                            }
                            Image(
                                bitmap = displayBmp.asImageBitmap(),
                                contentDescription = strings.sigTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                            )
                            if (state.isProcessing) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = strings.processing,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Threshold & Ink Controls
            item(key = "controls") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Ink Darkness / Threshold Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = strings.inkDarknessLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "${(state.threshold * 100).toInt()}%",
                                    style = PortalMonoStyle,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            Slider(
                                value = state.threshold,
                                onValueChange = onThresholdChange,
                                valueRange = 0.1f..0.95f,
                                modifier = Modifier.testTag("sig_threshold_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.secondary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }

                        // Paper Whiteness Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = strings.whiteBgBoost,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "${(state.whitenessBoost * 100).toInt()}%",
                                    style = PortalMonoStyle,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            Slider(
                                value = state.whitenessBoost,
                                onValueChange = onWhitenessChange,
                                valueRange = 0.05f..0.95f,
                                modifier = Modifier.testTag("sig_whiteness_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.secondary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }

                        // Ink Color Choice
                        Text(
                            text = strings.inkColorLabel,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = state.inkTone == InkTone.BLACK,
                                onClick = { onInkToneChange(InkTone.BLACK) },
                                label = { Text(strings.inkBlack) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .background(Color(0xFF0F172A), CircleShape),
                                    )
                                },
                                modifier = Modifier.testTag("sig_ink_black_chip"),
                            )
                            FilterChip(
                                selected = state.inkTone == InkTone.DARK_BLUE,
                                onClick = { onInkToneChange(InkTone.DARK_BLUE) },
                                label = { Text(strings.inkDarkBlue) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .background(Color(0xFF0B388A), CircleShape),
                                    )
                                },
                                modifier = Modifier.testTag("sig_ink_blue_chip"),
                            )
                        }
                    }
                }
            }

            // Export Confirmation Card if user just exported
            val exportResult = state.lastExportResult
            if (exportResult != null) {
                item(key = "export_result") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                )
                                Column {
                                    Text(
                                        text = strings.sigExportSuccess,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${exportResult.widthPx}×${exportResult.heightPx} px • ${
                                            String.format(Locale.US, "%.1f KB", exportResult.sizeKb)
                                        } • ${exportResult.format.label}",
                                        style = PortalMonoStyle.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onCopyResult,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sig_copy_export_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary),
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.copyBtn, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                }
                                Button(
                                    onClick = onShareResult,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sig_share_export_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.shareBtn)
                                }
                            }
                        }
                    }
                }
            }

            // One-Tap Signature Preset Exports
            item(key = "export_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.exportPresetHeader,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (state.isExporting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
            }

            item(key = "export_presets_grid") {
                val sigPresets = PortalPresetsCatalog.signaturePresets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sigPresets.forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !state.isExporting) { onExportPreset(preset) }
                                .testTag("sig_export_${preset.id}"),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.displayName(language),
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${preset.dimensionLabel()} • ${preset.sizeSpecLabel(language)}",
                                        style = PortalMonoStyle.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = "JPG",
                                        style = PortalMonoStyle.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Custom Signature Size Option
                    OutlinedButton(
                        onClick = { onShowCustomDialog(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sig_custom_size_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.customSizeChip, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        item(key = "spacer") { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (state.showCustomDimDialog) {
        var wText by remember { mutableStateOf("256") }
        var hText by remember { mutableStateOf("64") }
        var kbText by remember { mutableStateOf("20") }
        AlertDialog(
            onDismissRequest = { onShowCustomDialog(false) },
            title = { Text(strings.customSizeChip) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wText,
                            onValueChange = { wText = it.filter(Char::isDigit) },
                            label = { Text("${strings.widthLabel} (px)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = hText,
                            onValueChange = { hText = it.filter(Char::isDigit) },
                            label = { Text("${strings.heightLabel} (px)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = kbText,
                        onValueChange = { kbText = it.filter(Char::isDigit) },
                        label = { Text(strings.maxKbLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val w = wText.toIntOrNull()?.coerceIn(32, 2000) ?: 256
                        val h = hText.toIntOrNull()?.coerceIn(24, 1000) ?: 64
                        val kb = kbText.toIntOrNull()?.coerceIn(2, 500) ?: 20
                        onShowCustomDialog(false)
                        onExportCustom(w, h, kb)
                    },
                ) {
                    Text(strings.saveToGallery)
                }
            },
            dismissButton = {
                TextButton(onClick = { onShowCustomDialog(false) }) {
                    Text(strings.closeBtn)
                }
            },
        )
    }
}
