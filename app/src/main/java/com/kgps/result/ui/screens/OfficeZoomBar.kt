package com.kgps.result.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Reusable floating Zoom Slider pill for Editor & Reading Preview modes. */
@Composable
internal fun OfficeZoomBar(
    zoom: Float,
    showCloseButton: Boolean,
    onZoomChange: (Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MobiTopBarBg.copy(alpha = 0.92f),
        shape = RoundedCornerShape(999.dp),
        shadowElevation = 6.dp,
        modifier = modifier
            .padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
            .widthIn(max = 360.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            IconButton(onClick = { onZoomChange((zoom - 0.15f).coerceAtLeast(0.4f)) }) {
                Icon(Icons.Rounded.ZoomOut, contentDescription = "জুম-", tint = Color.White, modifier = Modifier.size(19.dp))
            }
            Slider(
                value = zoom,
                onValueChange = onZoomChange,
                valueRange = 0.4f..3.0f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF93C5FD),
                    activeTrackColor = Color(0xFF93C5FD)
                ),
                modifier = Modifier.weight(1f).testTag("office_zoom_slider")
            )
            IconButton(onClick = { onZoomChange((zoom + 0.15f).coerceAtMost(3.0f)) }) {
                Icon(Icons.Rounded.ZoomIn, contentDescription = "জুম+", tint = Color.White, modifier = Modifier.size(19.dp))
            }
            Text(
                "${(zoom * 100).toInt()}%",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 6.dp)
            )
            if (showCloseButton) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "বন্ধ", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
