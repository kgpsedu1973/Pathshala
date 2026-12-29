package com.kgps.result.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixOff
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.bn
import com.kgps.result.photo.PassportPhotoEngine
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private enum class MaskBrushMode {
    ERASE,
    RESTORE,
    PAN_ZOOM
}

private enum class BrushContrastBg(val labelBn: String, val colorInt: Int?) {
    SELECTED("নির্বাচিত", null),
    DARK("গাঢ়", AndroidColor.rgb(22, 26, 32)),
    WHITE("সাদা", AndroidColor.rgb(248, 249, 251))
}

private class MaskStrokeUndo(
    val changes: HashMap<Int, Float>
)

/**
 * Pure JVM helper: stamps a smooth radial brush dab onto [mask] in mask pixel space.
 * Records original pre-stroke values into [undoMap] so Undo restores exact pixels cleanly.
 */
internal fun applySoftBrushDab(
    mask: FloatArray,
    maskW: Int,
    maskH: Int,
    cx: Float,
    cy: Float,
    radiusPx: Float,
    targetAlpha: Float,
    strength: Float = 0.88f,
    undoMap: HashMap<Int, Float>? = null
) {
    if (maskW <= 0 || maskH <= 0 || radiusPx <= 0.5f || mask.size < maskW * maskH) return
    val x0 = (cx - radiusPx).toInt().coerceIn(0, maskW - 1)
    val x1 = (cx + radiusPx).toInt().coerceIn(0, maskW - 1)
    val y0 = (cy - radiusPx).toInt().coerceIn(0, maskH - 1)
    val y1 = (cy + radiusPx).toInt().coerceIn(0, maskH - 1)
    val safeTarget = targetAlpha.coerceIn(0f, 1f)
    val safeStrength = strength.coerceIn(0.05f, 1f)

    for (y in y0..y1) {
        val dy = y + 0.5f - cy
        val rowOff = y * maskW
        for (x in x0..x1) {
            val dx = x + 0.5f - cx
            val dist = hypot(dx, dy)
            if (dist >= radiusPx) continue
            val norm = (dist / radiusPx).coerceIn(0f, 1f)
            // Solid core (0..0.55) with smooth soft feathering out to radius
            val falloff = if (norm <= 0.55f) {
                1f
            } else {
                val t = ((norm - 0.55f) / 0.45f).coerceIn(0f, 1f)
                1f - (t * t * (3f - 2f * t))
            }
            val idx = rowOff + x
            val oldVal = mask[idx]
            val nextVal = oldVal + (safeTarget - oldVal) * (falloff * safeStrength)
            val clamped = nextVal.coerceIn(0f, 1f)
            if (clamped != oldVal) {
                if (undoMap != null && !undoMap.containsKey(idx)) {
                    undoMap[idx] = oldVal
                }
                mask[idx] = clamped
            }
        }
    }
}

/**
 * Reusable compact vertical zoom slider positioned on the right side of photo previews.
 */
@Composable
internal fun VerticalZoomSlider(
    zoom: Float,
    range: ClosedFloatingPointRange<Float>,
    onZoomChange: (Float) -> Unit,
    onZoomReset: (() -> Unit)? = null,
    darkSurface: Boolean = false,
    sliderHeight: Dp = 170.dp,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "vertical_zoom"
) {
    val labelColor = if (darkSurface) Color.White else TealDark
    val containerColor = if (darkSurface) Color(0x99121B1D) else MaterialTheme.colorScheme.surface
    val borderColor = if (darkSurface) Color.White.copy(alpha = 0.25f) else SlateOutline
    val pct = (zoom * 100f).roundToInt()

    Surface(
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.width(48.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            IconButton(
                onClick = { onZoomChange((zoom + 0.15f).coerceIn(range.start, range.endInclusive)) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_in_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "জুম বাড়ান",
                    tint = labelColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Slider(
                value = zoom.coerceIn(range.start, range.endInclusive),
                onValueChange = onZoomChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = if (darkSurface) Color(0xFF4DD0E1) else TealPrimary,
                    activeTrackColor = if (darkSurface) Color(0xFF4DD0E1) else TealPrimary,
                    inactiveTrackColor = if (darkSurface) Color.White.copy(alpha = 0.28f) else SlateOutline
                ),
                modifier = Modifier
                    .graphicsLayer {
                        rotationZ = -90f
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            Constraints(
                                minWidth = constraints.minHeight,
                                maxWidth = constraints.maxHeight,
                                minHeight = constraints.minWidth,
                                maxHeight = constraints.maxWidth
                            )
                        )
                        layout(placeable.height, placeable.width) {
                            placeable.place(
                                x = -(placeable.width - placeable.height) / 2,
                                y = (placeable.width - placeable.height) / 2
                            )
                        }
                    }
                    .width(sliderHeight)
                    .height(48.dp)
                    .testTag("${testTagPrefix}_slider")
            )
            Text(
                text = "${bn(pct.toString())}%",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = labelColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .let { m ->
                        if (onZoomReset != null) {
                            m.clickable(onClick = onZoomReset)
                        } else m
                    }
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            )
            IconButton(
                onClick = { onZoomChange((zoom - 0.15f).coerceIn(range.start, range.endInclusive)) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_out_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "জুম কমান",
                    tint = labelColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Full-screen manual eraser & restore brush dialog for perfecting portrait background cutouts.
 * Users can zoom right in (via pinch or the right-side vertical zoom slider) and paint away
 * stubborn wall fragments or restore clipped hair/headband/ear details directly on the mask.
 */
@Composable
fun PassportMaskBrushDialog(
    rawBitmap: Bitmap,
    initialMask: FloatArray,
    originalAiMask: FloatArray,
    maskW: Int,
    maskH: Int,
    previewBgColorInt: Int,
    featherAmount: Float,
    usedFallbackMask: Boolean,
    onApplyMask: (FloatArray) -> Unit,
    onDismiss: () -> Unit
) {
    val workingMask = remember(initialMask, maskW, maskH) { initialMask.copyOf() }
    var maskVersion by remember { mutableIntStateOf(0) }
    var mode by remember { mutableStateOf(MaskBrushMode.ERASE) }
    var contrastBg by remember { mutableStateOf(BrushContrastBg.SELECTED) }
    var brushSizeFrac by remember { mutableFloatStateOf(0.08f) } // fraction of min(maskW, maskH)
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var cursorNorm by remember { mutableStateOf<Offset?>(null) }

    val undoStack = remember { mutableStateListOf<MaskStrokeUndo>() }
    val latestMode by rememberUpdatedState(mode)
    val latestBrushFrac by rememberUpdatedState(brushSizeFrac)
    val latestZoom by rememberUpdatedState(zoom)
    val latestPan by rememberUpdatedState(panOffset)

    // Pre-scaled display bitmap for silky-smooth real-time brush updates
    val displaySrc = remember(rawBitmap) {
        val maxSide = 760
        val longest = max(rawBitmap.width, rawBitmap.height)
        if (longest <= maxSide || rawBitmap.isRecycled) {
            rawBitmap
        } else {
            val s = maxSide.toFloat() / longest.toFloat()
            runCatching {
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (rawBitmap.width * s).roundToInt().coerceAtLeast(16),
                    (rawBitmap.height * s).roundToInt().coerceAtLeast(16),
                    true
                )
            }.getOrNull() ?: rawBitmap
        }
    }
    val displayPixels = remember(displaySrc) {
        val arr = IntArray(displaySrc.width * displaySrc.height)
        if (!displaySrc.isRecycled) {
            displaySrc.getPixels(arr, 0, displaySrc.width, 0, 0, displaySrc.width, displaySrc.height)
        }
        arr
    }

    val activeBgColor = contrastBg.colorInt ?: previewBgColorInt
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Re-composite live whenever a stroke updates maskVersion or contrast BG changes
    LaunchedEffect(maskVersion, activeBgColor, featherAmount) {
        val bmp = withContext(Dispatchers.Default) {
            val dw = displaySrc.width
            val dh = displaySrc.height
            if (dw <= 0 || dh <= 0) return@withContext null
            val outPx = PassportPhotoEngine.compositeBackgroundPixels(
                srcPixels = displayPixels,
                w = dw,
                h = dh,
                mask = workingMask,
                maskW = maskW,
                maskH = maskH,
                bgColor = activeBgColor,
                featherAmount = featherAmount,
                usedFallbackMask = usedFallbackMask
            )
            runCatching {
                Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888).apply {
                    setPixels(outPx, 0, dw, 0, 0, dw, dh)
                }
            }.getOrNull()
        }
        if (bmp != null && !bmp.isRecycled) {
            previewBitmap = bmp
        }
    }

    val aspect = remember(rawBitmap) {
        rawBitmap.width.toFloat().coerceAtLeast(1f) / rawBitmap.height.toFloat().coerceAtLeast(1f)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = Color(0xFF0E1618),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("passport_mask_brush_dialog")
        ) {
            Column(Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .background(Color(0xFF132023))
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "ইরেজার ও রিস্টোর ব্রাশ",
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (mode) {
                                MaskBrushMode.ERASE -> "আঙুল বুলিয়ে অবাঞ্ছিত অংশ মুছুন"
                                MaskBrushMode.RESTORE -> "কেটে যাওয়া অংশ ফিরিয়ে আনুন"
                                MaskBrushMode.PAN_ZOOM -> "টেনে সরান বা দুই আঙুলে জুম করুন"
                            },
                            color = Color(0xFFB7D5D9),
                            fontSize = 10.5.sp
                        )
                    }
                    IconButton(
                        enabled = undoStack.isNotEmpty(),
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                val last = undoStack.removeAt(undoStack.lastIndex)
                                last.changes.forEach { (idx, oldVal) ->
                                    if (idx in workingMask.indices) workingMask[idx] = oldVal
                                }
                                maskVersion += 1
                            }
                        },
                        modifier = Modifier.testTag("brush_undo_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "আগের ধাপ",
                            tint = if (undoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (originalAiMask.size == workingMask.size) {
                                originalAiMask.copyInto(workingMask)
                                undoStack.clear()
                                maskVersion += 1
                            }
                        },
                        modifier = Modifier.testTag("brush_reset_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "ব্রাশ রিসেট", tint = Color(0xFF80CBC4))
                    }
                }

                // Contrast Background Selector Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF132023))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "দেখার ব্যাকগ্রাউন্ড:",
                        color = Color(0xFFB7D5D9),
                        fontSize = 10.5.sp
                    )
                    BrushContrastBg.entries.forEach { opt ->
                        val selected = contrastBg == opt
                        Surface(
                            color = if (selected) TealPrimary else Color(0x28FFFFFF),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (selected) Color(0xFF80CBC4) else Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .clickable { contrastBg = opt }
                        ) {
                            Text(
                                text = opt.labelBn,
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Center Workspace: Editable Canvas + Right-Side Vertical Zoom Slider
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    // Photo Painting Viewport
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(activeBgColor))
                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .pointerInput(maskW, maskH) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val curMode = latestMode
                                        val boxW = size.width.coerceAtLeast(1).toFloat()
                                        val boxH = size.height.coerceAtLeast(1).toFloat()

                                        if (curMode == MaskBrushMode.PAN_ZOOM) {
                                            var curZoom = latestZoom
                                            var curPan = latestPan
                                            do {
                                                val event = awaitPointerEvent()
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()
                                                curZoom = (curZoom * zoomChange).coerceIn(1f, 4.0f)
                                                val maxPanX = (curZoom - 1f) * boxW * 0.55f
                                                val maxPanY = (curZoom - 1f) * boxH * 0.55f
                                                curPan = Offset(
                                                    x = (curPan.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                                    y = (curPan.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                                )
                                                zoom = curZoom
                                                panOffset = curPan
                                                event.changes.forEach { if (it.pressed) it.consume() }
                                            } while (event.changes.any { it.pressed })
                                            return@awaitEachGesture
                                        }

                                        // Painting mode (Erase or Restore)
                                        fun screenToNorm(pt: Offset): Offset {
                                            val z = latestZoom.coerceAtLeast(1f)
                                            val p = latestPan
                                            val cx = boxW * 0.5f
                                            val cy = boxH * 0.5f
                                            val unX = (pt.x - cx - p.x) / z + cx
                                            val unY = (pt.y - cy - p.y) / z + cy
                                            return Offset(
                                                (unX / boxW).coerceIn(0f, 1f),
                                                (unY / boxH).coerceIn(0f, 1f)
                                            )
                                        }

                                        val undoMap = HashMap<Int, Float>()
                                        val radiusMaskPx = (minOf(maskW, maskH) * latestBrushFrac).coerceAtLeast(3f)
                                        val targetAlpha = if (curMode == MaskBrushMode.ERASE) 0f else 1f
                                        var prevNorm = screenToNorm(down.position)
                                        cursorNorm = prevNorm
                                        applySoftBrushDab(
                                            mask = workingMask,
                                            maskW = maskW,
                                            maskH = maskH,
                                            cx = prevNorm.x * maskW,
                                            cy = prevNorm.y * maskH,
                                            radiusPx = radiusMaskPx,
                                            targetAlpha = targetAlpha,
                                            undoMap = undoMap
                                        )
                                        maskVersion += 1
                                        down.consume()

                                        var multiTouch = false
                                        do {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.filter { it.pressed }
                                            if (pressed.size >= 2) {
                                                // Allow seamless 2-finger zoom/pan even during brush mode!
                                                multiTouch = true
                                                val zc = event.calculateZoom()
                                                val pc = event.calculatePan()
                                                val nz = (latestZoom * zc).coerceIn(1f, 4.0f)
                                                val maxPanX = (nz - 1f) * boxW * 0.55f
                                                val maxPanY = (nz - 1f) * boxH * 0.55f
                                                zoom = nz
                                                panOffset = Offset(
                                                    (latestPan.x + pc.x).coerceIn(-maxPanX, maxPanX),
                                                    (latestPan.y + pc.y).coerceIn(-maxPanY, maxPanY)
                                                )
                                                event.changes.forEach { if (it.pressed) it.consume() }
                                            } else if (!multiTouch && pressed.size == 1) {
                                                val curNorm = screenToNorm(pressed[0].position)
                                                cursorNorm = curNorm
                                                val distNorm = hypot(curNorm.x - prevNorm.x, curNorm.y - prevNorm.y)
                                                val steps = max(1, (distNorm * maxOf(maskW, maskH) / (radiusMaskPx * 0.35f)).roundToInt()).coerceAtMost(24)
                                                for (s in 1..steps) {
                                                    val f = s.toFloat() / steps.toFloat()
                                                    val sx = prevNorm.x + (curNorm.x - prevNorm.x) * f
                                                    val sy = prevNorm.y + (curNorm.y - prevNorm.y) * f
                                                    applySoftBrushDab(
                                                        mask = workingMask,
                                                        maskW = maskW,
                                                        maskH = maskH,
                                                        cx = sx * maskW,
                                                        cy = sy * maskH,
                                                        radiusPx = radiusMaskPx,
                                                        targetAlpha = targetAlpha,
                                                        undoMap = undoMap
                                                    )
                                                }
                                                prevNorm = curNorm
                                                maskVersion += 1
                                                pressed[0].consume()
                                            }
                                        } while (event.changes.any { it.pressed })

                                        cursorNorm = null
                                        if (undoMap.isNotEmpty()) {
                                            undoStack.add(MaskStrokeUndo(undoMap))
                                            if (undoStack.size > 30) undoStack.removeAt(0)
                                        }
                                    }
                                }
                        ) {
                            val bmp = previewBitmap ?: displaySrc
                            if (!bmp.isRecycled) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "ব্রাশ এডিট ক্যানভাস",
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = zoom
                                            scaleY = zoom
                                            translationX = panOffset.x
                                            translationY = panOffset.y
                                        }
                                )
                            }
                            cursorNorm?.let { pt ->
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = zoom
                                            scaleY = zoom
                                            translationX = panOffset.x
                                            translationY = panOffset.y
                                        }
                                ) {
                                    val r = minOf(size.width, size.height) * brushSizeFrac
                                    val center = Offset(pt.x * size.width, pt.y * size.height)
                                    val ringColor = if (mode == MaskBrushMode.ERASE) Color(0xFFFF6B6B) else Color(0xFF4DD0E1)
                                    drawCircle(
                                        color = ringColor.copy(alpha = 0.25f),
                                        radius = r,
                                        center = center
                                    )
                                    drawCircle(
                                        color = ringColor,
                                        radius = r,
                                        center = center,
                                        style = Stroke(width = (2.dp.toPx() / zoom.coerceAtLeast(1f)))
                                    )
                                }
                            }
                        }
                    }

                    // Right-side Vertical Zoom Slider
                    VerticalZoomSlider(
                        zoom = zoom,
                        range = 1f..4f,
                        onZoomChange = { nz ->
                            zoom = nz.coerceIn(1f, 4f)
                            if (zoom <= 1.01f) panOffset = Offset.Zero
                        },
                        onZoomReset = {
                            zoom = 1f
                            panOffset = Offset.Zero
                        },
                        darkSurface = true,
                        sliderHeight = 190.dp,
                        modifier = Modifier.align(Alignment.CenterEnd),
                        testTagPrefix = "brush_zoom"
                    )
                }

                // Bottom Tool Deck
                Surface(
                    color = Color(0xFF132023),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Mode Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BrushModeChip(
                                label = "মুছুন",
                                icon = Icons.Rounded.AutoFixOff,
                                selected = mode == MaskBrushMode.ERASE,
                                activeColor = Color(0xFFD84315),
                                testTag = "brush_mode_erase",
                                modifier = Modifier.weight(1f),
                                onClick = { mode = MaskBrushMode.ERASE }
                            )
                            BrushModeChip(
                                label = "ফিরিয়ে আনুন",
                                icon = Icons.Rounded.Brush,
                                selected = mode == MaskBrushMode.RESTORE,
                                activeColor = TealPrimary,
                                testTag = "brush_mode_restore",
                                modifier = Modifier.weight(1f),
                                onClick = { mode = MaskBrushMode.RESTORE }
                            )
                            BrushModeChip(
                                label = "সরান/জুম",
                                icon = Icons.Rounded.OpenWith,
                                selected = mode == MaskBrushMode.PAN_ZOOM,
                                activeColor = Color(0xFF3949AB),
                                testTag = "brush_mode_pan",
                                modifier = Modifier.weight(1f),
                                onClick = { mode = MaskBrushMode.PAN_ZOOM }
                            )
                        }

                        // Brush Size Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val dotSize = (8 + (brushSizeFrac / 0.22f) * 20).coerceIn(8f, 28f).dp
                                Box(
                                    modifier = Modifier
                                        .size(dotSize)
                                        .clip(CircleShape)
                                        .background(if (mode == MaskBrushMode.ERASE) Color(0xFFFF8A80) else Color(0xFF80CBC4))
                                )
                            }
                            Text("ব্রাশ সাইজ", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            Slider(
                                value = brushSizeFrac,
                                onValueChange = { brushSizeFrac = it },
                                valueRange = 0.025f..0.22f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFF4DD0E1),
                                    activeTrackColor = TealPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("brush_size_slider")
                            )
                            Text(
                                text = bn((brushSizeFrac * 100f).roundToInt().toString()),
                                color = Color(0xFF80CBC4),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(24.dp),
                                textAlign = TextAlign.End
                            )
                        }

                        // Save / Cancel Footer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("বাতিল", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { onApplyMask(workingMask.copyOf()) },
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp)
                                    .testTag("brush_apply_btn")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("সম্পন্ন", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrushModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) activeColor else Color(0x22FFFFFF),
        border = BorderStroke(1.dp, if (selected) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
