package com.kgps.result.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.office.OfficeComment
import com.kgps.result.office.OfficeDocument
import com.kgps.result.office.OfficeEditorEngine
import com.kgps.result.office.OfficeFormulaEngine
import com.kgps.result.office.OfficePalette
import com.kgps.result.office.OfficeShapeType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun HyperlinkDialog(
    initialUrl: String,
    hasSelection: Boolean,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var url by remember { mutableStateOf(initialUrl.ifBlank { "https://" }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("হাইপারলিংক যুক্ত করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (hasSelection) "সিলেক্ট করা লেখায় লিংকটি বসবে।" else "সিলেকশন না থাকায় নতুন লাইন হিসেবে লিংকটি যুক্ত হবে।",
                    fontSize = 12.sp,
                    color = MobiAccentBlue
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("ওয়েব ঠিকানা (URL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(enabled = url.trim().length > 4, onClick = { onApply(url.trim()) }) { Text("যোগ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
internal fun InsertShapeDialog(
    onDismiss: () -> Unit,
    onInsert: (OfficeShapeType, Int, Int, String) -> Unit
) {
    var selectedType by remember { mutableStateOf(OfficeShapeType.RECTANGLE) }
    var strokeColor by remember { mutableIntStateOf(0xFF1D4ED8.toInt()) }
    var fillColor by remember { mutableIntStateOf(0) }
    var label by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("শেপ / আকার যুক্ত করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OfficeShapeType.entries.forEach { t ->
                        val active = selectedType == t
                        Surface(
                            color = if (active) MobiAccentBlueSoft else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { selectedType = t }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(t.labelBn, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, color = if (active) MobiAccentBlue else Color(0xFF334155))
                            }
                        }
                    }
                }
                Text("সীমারেখার রং", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OfficePalette.TEXT_COLORS.take(5).forEach { c ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(if (strokeColor == c) 2.5.dp else 1.dp, if (strokeColor == c) Color.Black else Color.LightGray, CircleShape)
                                .clickable { strokeColor = c }
                        )
                    }
                }
                if (selectedType == OfficeShapeType.RECTANGLE || selectedType == OfficeShapeType.CIRCLE) {
                    Text("ভেতরের রং (ঐচ্ছিক)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OfficePalette.HIGHLIGHT_COLORS.take(5).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (c == 0) Color.White else Color(c))
                                    .border(if (fillColor == c) 2.5.dp else 1.dp, if (fillColor == c) MobiAccentBlue else Color.LightGray, CircleShape)
                                    .clickable { fillColor = c }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("ভেতরের লেখা (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onInsert(selectedType, strokeColor, fillColor, label.trim()) }) { Text("ইনসার্ট") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
internal fun CommentsDialog(
    comments: List<OfficeComment>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("মন্তব্য / রিভিউ নোট (${OfficeFormulaEngine.toBanglaDigits(comments.size.toString())})", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("নতুন মন্তব্য লিখুন") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = draft.trim().isNotEmpty(),
                    onClick = { onAdd(draft.trim()); draft = "" },
                    modifier = Modifier.align(Alignment.End)
                ) { Text("যোগ করুন") }
                HorizontalDivider()
                Column(modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (comments.isEmpty()) {
                        Text("এখনো কোনো মন্তব্য নেই।", fontSize = 12.5.sp, color = Color.Gray)
                    } else {
                        comments.forEach { cm ->
                            Surface(color = Color(0xFFF8FAFC), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cm.text, fontSize = 13.sp, color = Color(0xFF1E293B))
                                        Text(fmt.format(Date(cm.createdAtMs)), fontSize = 10.5.sp, color = Color(0xFF64748B))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(onClick = { onDelete(cm.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = Color(0xFFB91C1C), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("বন্ধ") } }
    )
}

@Composable
internal fun FileInfoDialog(doc: OfficeDocument, onDismiss: () -> Unit) {
    val stats = remember(doc) { OfficeEditorEngine.computeStats(doc) }
    val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    val bn: (Int) -> String = { OfficeFormulaEngine.toBanglaDigits(it.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ফাইলের তথ্য", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("শিরোনাম", doc.title)
                InfoRow("ফোল্ডার", doc.folderName.ifBlank { "মূল তালিকা" })
                InfoRow("পেজ", "${doc.pageSize.labelBn} · ${doc.orientation.labelBn}")
                InfoRow("কলাম", bn(doc.columnsCount))
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                InfoRow("শব্দ সংখ্যা", bn(stats.words))
                InfoRow("অক্ষর (স্পেসসহ)", bn(stats.charsWithSpaces))
                InfoRow("প্যারাগ্রাফ", bn(stats.paragraphs))
                InfoRow("টেবিল / ছবি", "${bn(stats.tables)} / ${bn(stats.images)}")
                InfoRow("আনুমানিক পৃষ্ঠা", bn(stats.estimatedPages))
                InfoRow("মন্তব্য", bn(doc.comments.size))
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                InfoRow("সুরক্ষা", if (doc.isLocked) "PIN লক চালু" else "লক নেই")
                InfoRow("সর্বশেষ আপডেট", fmt.format(Date(doc.updatedAtMs)))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("বন্ধ") } }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.5.sp, color = Color(0xFF475569))
        Text(value, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
    }
}
