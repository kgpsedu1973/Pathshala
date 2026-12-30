package com.kgps.result.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatClear
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.office.OfficeInlineStyleState
import com.kgps.result.office.OfficeSpanToggle

/**
 * Contextual floating toolbar shown whenever the user selects a word or phrase inside a
 * paragraph — enables MS Word / MobiOffice-style per-word inline formatting.
 */
@Composable
internal fun OfficeFloatingSelectionBar(
    style: OfficeInlineStyleState,
    selectionCharCount: Int,
    onToggle: (OfficeSpanToggle) -> Unit,
    onApplyTextColor: (Int) -> Unit,
    onCycleHighlight: () -> Unit,
    onAddLink: () -> Unit,
    onClearFormatting: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MobiTopBarBg,
        shape = RoundedCornerShape(999.dp),
        shadowElevation = 8.dp,
        modifier = modifier
            .padding(horizontal = 12.dp)
            .testTag("office_floating_selection_bar")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = "$selectionCharCount",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF93C5FD),
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            BarDivider()
            FloatToggleBtn(Icons.Rounded.FormatBold, "বোল্ড", style.bold) { onToggle(OfficeSpanToggle.BOLD) }
            FloatToggleBtn(Icons.Rounded.FormatItalic, "ইটালিক", style.italic) { onToggle(OfficeSpanToggle.ITALIC) }
            FloatToggleBtn(Icons.Rounded.FormatUnderlined, "আন্ডারলাইন", style.underline) { onToggle(OfficeSpanToggle.UNDERLINE) }
            FloatToggleBtn(Icons.Rounded.FormatStrikethrough, "কাটা দাগ", style.strikethrough) { onToggle(OfficeSpanToggle.STRIKETHROUGH) }
            BarDivider()
            // Quick text color swatches for selected word
            listOf(0xFF1A202C.toInt(), 0xFFB91C1C.toInt(), 0xFF1D4ED8.toInt(), 0xFF15803D.toInt()).forEach { argb ->
                val selected = style.textColorInt == argb
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onApplyTextColor(argb) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.35f), CircleShape)
                    )
                }
            }
            BarDivider()
            IconButton(onClick = onCycleHighlight) {
                Icon(
                    Icons.Rounded.Highlight,
                    contentDescription = "হাইলাইট",
                    tint = if (style.highlightColorInt != 0) Color(style.highlightColorInt) else Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onAddLink) {
                Icon(
                    Icons.Rounded.Link,
                    contentDescription = "হাইপারলিংক",
                    tint = if (!style.hyperlinkUrl.isNullOrBlank()) Color(0xFF93C5FD) else Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onClearFormatting) {
                Icon(
                    Icons.Rounded.FormatClear,
                    contentDescription = "ফরম্যাট মুছুন",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatToggleBtn(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) MobiAccentBlue else Color.Transparent)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun BarDivider() {
    Box(modifier = Modifier.width(1.dp).height(20.dp).background(Color.White.copy(alpha = 0.22f)))
}
