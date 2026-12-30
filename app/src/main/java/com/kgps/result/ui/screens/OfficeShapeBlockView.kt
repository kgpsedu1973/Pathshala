package com.kgps.result.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.office.OfficeAlign
import com.kgps.result.office.OfficeBlock
import com.kgps.result.office.OfficeShapeType

/** Renders LINE, RECTANGLE, CIRCLE, and ARROW shapes inside Office Studio documents. */
@Composable
internal fun OfficeShapeBlockView(
    block: OfficeBlock.ShapeBlock,
    isSelected: Boolean,
    zoom: Float,
    readingMode: Boolean,
    onSelect: () -> Unit,
    onResize: (Float) -> Unit
) {
    val alignment = when (block.align) {
        OfficeAlign.LEFT -> Alignment.Start
        OfficeAlign.RIGHT -> Alignment.End
        else -> Alignment.CenterHorizontally
    }
    val stroke = Color(block.strokeColorInt)
    val fill = if (block.fillColorInt != 0) Color(block.fillColorInt) else Color.Transparent

    Column(
        horizontalAlignment = alignment,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = (6f * zoom).dp)
            .clip(RoundedCornerShape(4.dp))
            .border(if (isSelected) 1.2.dp else 0.dp, if (isSelected) MobiAccentBlue else Color.Transparent, RoundedCornerShape(4.dp))
            .clickable(enabled = !readingMode, onClick = onSelect)
            .padding(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth(block.widthFraction.coerceIn(0.2f, 1f))
                .height((block.heightDp * zoom).dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sw = (2.2f * zoom).dp.toPx()
                when (block.shapeType) {
                    OfficeShapeType.LINE -> {
                        val y = size.height / 2f
                        drawLine(color = stroke, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = sw)
                    }
                    OfficeShapeType.RECTANGLE -> {
                        if (fill.alpha > 0f) {
                            drawRoundRect(color = fill, topLeft = Offset(sw, sw), size = Size(size.width - sw * 2, size.height - sw * 2), cornerRadius = CornerRadius(6f, 6f))
                        }
                        drawRoundRect(color = stroke, topLeft = Offset(sw, sw), size = Size(size.width - sw * 2, size.height - sw * 2), cornerRadius = CornerRadius(6f, 6f), style = Stroke(sw))
                    }
                    OfficeShapeType.CIRCLE -> {
                        if (fill.alpha > 0f) {
                            drawOval(color = fill, topLeft = Offset(sw, sw), size = Size(size.width - sw * 2, size.height - sw * 2))
                        }
                        drawOval(color = stroke, topLeft = Offset(sw, sw), size = Size(size.width - sw * 2, size.height - sw * 2), style = Stroke(sw))
                    }
                    OfficeShapeType.ARROW -> {
                        val y = size.height / 2f
                        val head = (12f * zoom).dp.toPx().coerceAtMost(size.width * 0.3f)
                        drawLine(color = stroke, start = Offset(0f, y), end = Offset(size.width - head * 0.5f, y), strokeWidth = sw)
                        val p = Path().apply {
                            moveTo(size.width, y)
                            lineTo(size.width - head, y - head * 0.65f)
                            lineTo(size.width - head, y + head * 0.65f)
                            close()
                        }
                        drawPath(p, color = stroke)
                    }
                }
            }
            if (block.label.isNotBlank() && block.shapeType != OfficeShapeType.LINE && block.shapeType != OfficeShapeType.ARROW) {
                Text(
                    text = block.label,
                    fontSize = (11.5f * zoom).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = stroke,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
        if (isSelected && !readingMode) {
            Slider(
                value = block.widthFraction,
                onValueChange = onResize,
                valueRange = 0.2f..1.0f,
                modifier = Modifier.fillMaxWidth(0.7f).height(26.dp)
            )
        }
    }
}
