package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.PortalStrings
import com.example.ui.CropSessionState
import com.example.ui.theme.Amber400
import com.example.ui.theme.Navy900
import com.example.ui.theme.PortalMonoStyle
import kotlin.math.max

@Composable
fun CropperEditorOverlay(
    strings: PortalStrings,
    state: CropSessionState,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onAutoResize: (zoom: Float, panXFraction: Float, panYFraction: Float) -> Unit,
    onAdjustAgain: () -> Unit,
    onSave: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler {
        if (state.compressedResult != null) onAdjustAgain() else onDismiss()
    }

    var zoom by remember(state.workingBitmap) { mutableFloatStateOf(1f) }
    var panX by remember(state.workingBitmap) { mutableFloatStateOf(0f) }
    var panY by remember(state.workingBitmap) { mutableFloatStateOf(0f) }
    var frameSize by remember { mutableFloatStateOf(0f) }
    var frameIntSize by remember { mutableFloatStateOf(0f) }
    var boxSize by remember { mutableFloatStateOf(0f) }
    val sizeHolder = remember { arrayOf(IntSize.Zero) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { if (state.compressedResult != null) onAdjustAgain() else onDismiss() },
                    modifier = Modifier.testTag("cropper_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.backBtn,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.target.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${state.target.widthPx}×${state.target.heightPx} px • ${
                            if (state.target.isUnderOnly) "<${state.target.maxKb} KB"
                            else "${state.target.minKb}–${state.target.maxKb} KB"
                        } • ${state.target.format.label}",
                        style = PortalMonoStyle,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            if (state.isLoading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                }
            } else if (state.compressedResult != null) {
                // Result Preview Mode (Before vs. After)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    BeforeAfterResultCard(
                        strings = strings,
                        title = state.target.title,
                        result = state.compressedResult,
                        isSaved = state.isSaved,
                        onSave = onSave,
                        onCopy = onCopy,
                        onShare = onShare,
                    )

                    OutlinedButton(
                        onClick = onAdjustAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("adjust_crop_again_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(imageVector = Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.cropAndAdjustTitle)
                    }
                }
            } else {
                // Interactive Locked-Aspect-Ratio Cropper
                val bmp = state.workingBitmap
                if (bmp != null) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.cropHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )

                        // Dark Navy viewfinder arena
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 12.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Navy900),
                            contentAlignment = Alignment.Center,
                        ) {
                            val ratio = state.target.aspectRatio.coerceIn(0.45f, 4.5f)
                            val frameModifier = if (maxWidth / maxHeight > ratio) {
                                Modifier
                                    .padding(24.dp)
                                    .height(maxHeight - 48.dp)
                                    .aspectRatio(ratio)
                            } else {
                                Modifier
                                    .padding(24.dp)
                                    .fillMaxWidth()
                                    .aspectRatio(ratio)
                            }

                            Box(
                                modifier = frameModifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White)
                                    .onSizeChanged { s ->
                                        sizeHolder[0] = s
                                        frameSize = s.width.toFloat()
                                        frameIntSize = s.height.toFloat()
                                        boxSize = max(s.width, s.height).toFloat()
                                    }
                                    .pointerInput(bmp) {
                                        detectTransformGestures { _, pan, gestureZoom, _ ->
                                            val newZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                            val s = sizeHolder[0]
                                            val fW = s.width.toFloat().coerceAtLeast(1f)
                                            val fH = s.height.toFloat().coerceAtLeast(1f)
                                            val srcRatio = bmp.width.toFloat() / bmp.height.toFloat()
                                            val frameRatio = fW / fH

                                            // Drawn cover size at zoom=1
                                            val baseW = if (srcRatio > frameRatio) fH * srcRatio else fW
                                            val baseH = if (srcRatio > frameRatio) fH else fW / srcRatio
                                            val maxOffsetPxX = max(0f, (baseW * newZoom - fW) / 2f)
                                            val maxOffsetPxY = max(0f, (baseH * newZoom - fH) / 2f)

                                            val nextPxX = (panX * maxOffsetPxX + pan.x).coerceIn(-maxOffsetPxX, maxOffsetPxX)
                                            val nextPxY = (panY * maxOffsetPxY + pan.y).coerceIn(-maxOffsetPxY, maxOffsetPxY)

                                            zoom = newZoom
                                            panX = if (maxOffsetPxX > 0.5f) nextPxX / maxOffsetPxX else 0f
                                            panY = if (maxOffsetPxY > 0.5f) nextPxY / maxOffsetPxY else 0f
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                val srcRatio = bmp.width.toFloat() / bmp.height.toFloat()
                                val frameRatio = if (frameIntSize > 0f) frameSize / frameIntSize else ratio
                                val baseW = if (srcRatio > frameRatio) frameIntSize * srcRatio else frameSize
                                val baseH = if (srcRatio > frameRatio) frameIntSize else frameSize / srcRatio
                                val maxOffX = max(0f, (baseW * zoom - frameSize) / 2f)
                                val maxOffY = max(0f, (baseH * zoom - frameIntSize) / 2f)

                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = strings.cropAndAdjustTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(
                                            scaleX = zoom,
                                            scaleY = zoom,
                                            translationX = panX * maxOffX,
                                            translationY = panY * maxOffY,
                                        ),
                                )

                                // Rule-of-thirds + crisp amber corner brackets overlay
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height
                                    val gridColor = Color.White.copy(alpha = 0.35f)
                                    drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1f)
                                    drawLine(gridColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokeWidth = 1f)
                                    drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1f)
                                    drawLine(gridColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 1f)

                                    val cornerLen = (minOf(w, h) * 0.14f).coerceAtLeast(18f)
                                    val stroke = 6f
                                    // Top-left
                                    drawLine(Amber400, Offset(0f, 0f), Offset(cornerLen, 0f), strokeWidth = stroke)
                                    drawLine(Amber400, Offset(0f, 0f), Offset(0f, cornerLen), strokeWidth = stroke)
                                    // Top-right
                                    drawLine(Amber400, Offset(w, 0f), Offset(w - cornerLen, 0f), strokeWidth = stroke)
                                    drawLine(Amber400, Offset(w, 0f), Offset(w, cornerLen), strokeWidth = stroke)
                                    // Bottom-left
                                    drawLine(Amber400, Offset(0f, h), Offset(cornerLen, h), strokeWidth = stroke)
                                    drawLine(Amber400, Offset(0f, h), Offset(0f, h - cornerLen), strokeWidth = stroke)
                                    // Bottom-right
                                    drawLine(Amber400, Offset(w, h), Offset(w - cornerLen, h), strokeWidth = stroke)
                                    drawLine(Amber400, Offset(w, h), Offset(w, h - cornerLen), strokeWidth = stroke)
                                }
                            }
                        }

                        // Rotate / Reset controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = onRotateLeft,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("rotate_left_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.RotateLeft,
                                    contentDescription = strings.rotateLeft,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    zoom = 1f
                                    panX = 0f
                                    panY = 0f
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reset_crop_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.resetCrop)
                            }
                            OutlinedButton(
                                onClick = onRotateRight,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("rotate_right_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                    contentDescription = strings.rotateRight,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        // Primary Auto-Resize & Compress CTA
                        Button(
                            onClick = { onAutoResize(zoom, panX, panY) },
                            enabled = !state.isCompressing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                                .height(54.dp)
                                .testTag("auto_resize_confirm_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                        ) {
                            if (state.isCompressing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(strings.processing)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.autoResizeCta,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
