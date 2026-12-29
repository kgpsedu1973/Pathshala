package com.kgps.result.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.TealPrimary

/**
 * Full-screen interactive passport photo preview with:
 * - Pinch-to-zoom & pan gestures synchronized with editor zoom/pan settings
 * - Dedicated vertical zoom slider on the right edge of the photo
 * - Press-to-compare Original vs Edited
 * - Direct Camera / Gallery photo replacement right from the preview
 * - Optional shortcut to launch the Manual Eraser & Restore Brush
 */
@Composable
fun PassportFullScreenPreviewDialog(
    previewBitmap: Bitmap?,
    rawBitmap: Bitmap,
    studentName: String,
    sizeLabelBn: String,
    aspect: Float,
    zoom: Float,
    hasMask: Boolean,
    onZoomPanDelta: (zoomFactor: Float, panDx: Float, panDy: Float) -> Unit,
    onSetZoom: (Float) -> Unit,
    onResetZoom: () -> Unit,
    onOpenBrush: () -> Unit,
    onPickFromGallery: () -> Unit,
    onTakeFromCamera: () -> Unit,
    onDismiss: () -> Unit
) {
    val compareInteraction = remember { MutableInteractionSource() }
    val holdingCompare by compareInteraction.collectIsPressedAsState()
    var livePanOffset by remember { mutableStateOf(Offset.Zero) }
    var liveScale by remember { mutableFloatStateOf(1f) }
    val latestZoom by rememberUpdatedState(zoom)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = Color(0xFF0A1113),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("passport_fullscreen_preview_dialog")
        ) {
            Column(Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .background(Color(0xFF121C1F))
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("fullscreen_preview_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = studentName.ifBlank { "শিক্ষার্থীর ছবি" },
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$sizeLabelBn পাসপোর্ট · জুম বা টেনে দেখুন",
                            color = Color(0xFFB7D5D9),
                            fontSize = 10.5.sp,
                            maxLines = 1
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(
                                interactionSource = compareInteraction,
                                indication = null
                            ) {}
                            .padding(end = 6.dp)
                    ) {
                        Surface(
                            color = if (holdingCompare) IndigoOffice else Color(0x33FFFFFF),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Compare, contentDescription = "আসল দেখুন", tint = Color.White, modifier = Modifier.size(15.dp))
                                Text("আসল", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Main Photo + Right-Side Vertical Zoom Slider
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val safeAspect = aspect.coerceIn(0.45f, 1.8f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(safeAspect)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .border(2.dp, TealPrimary.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        var panAccum = Offset.Zero
                                        var scaleAccum = 1f
                                        var moved = false
                                        try {
                                            do {
                                                val event = awaitPointerEvent()
                                                val zc = event.calculateZoom()
                                                val pc = event.calculatePan()
                                                if (zc != 1f || pc != Offset.Zero) {
                                                    moved = true
                                                    val cur = latestZoom
                                                    val nextTotal = (cur * scaleAccum * zc).coerceIn(0.65f, 2.8f)
                                                    val applied = nextTotal / (cur * scaleAccum).coerceAtLeast(0.01f)
                                                    scaleAccum *= applied
                                                    panAccum += pc
                                                    liveScale = scaleAccum
                                                    livePanOffset = panAccum
                                                    event.changes.forEach { if (it.id == down.id || it.pressed) it.consume() }
                                                }
                                            } while (event.changes.any { it.pressed })
                                        } finally {
                                            livePanOffset = Offset.Zero
                                            liveScale = 1f
                                            if (moved) {
                                                val boxW = size.width.coerceAtLeast(1).toFloat()
                                                val boxH = size.height.coerceAtLeast(1).toFloat()
                                                onZoomPanDelta(
                                                    scaleAccum,
                                                    -(panAccum.x / boxW) / 0.45f,
                                                    -(panAccum.y / boxH) / 0.45f
                                                )
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = if (holdingCompare) rawBitmap else (previewBitmap ?: rawBitmap)
                            if (!bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "ফুল স্ক্রিন পাসপোর্ট ছবি",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            if (!holdingCompare) {
                                                translationX = livePanOffset.x
                                                translationY = livePanOffset.y
                                                scaleX = liveScale
                                                scaleY = liveScale
                                            }
                                        }
                                )
                            }
                        }
                    }

                    // Right-side Vertical Zoom Slider
                    VerticalZoomSlider(
                        zoom = zoom,
                        range = 0.65f..2.6f,
                        onZoomChange = onSetZoom,
                        onZoomReset = onResetZoom,
                        darkSurface = true,
                        sliderHeight = 200.dp,
                        modifier = Modifier.align(Alignment.CenterEnd),
                        testTagPrefix = "fullscreen_zoom"
                    )
                }

                // Bottom Action Bar: Change Photo (Gallery / Camera) + Brush Touch-Up
                Surface(
                    color = Color(0xFF121C1F),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onTakeFromCamera,
                                border = BorderStroke(1.dp, Color(0xFF4DD0E1).copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("fullscreen_change_camera_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color(0xFF80CBC4), modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("নতুন ছবি তুলুন", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onPickFromGallery,
                                border = BorderStroke(1.dp, Color(0xFF4DD0E1).copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("fullscreen_change_gallery_btn")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color(0xFF80CBC4), modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("গ্যালারি থেকে বদলান", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (hasMask) {
                                OutlinedButton(
                                    onClick = onOpenBrush,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("fullscreen_brush_btn")
                                ) {
                                    Icon(Icons.Rounded.Brush, contentDescription = null, tint = Color(0xFFFFCC80), modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("ইরেজার/ব্রাশ", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("এডিটরে ফিরুন", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
