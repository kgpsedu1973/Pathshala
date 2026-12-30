package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.Student
import com.kgps.result.office.OfficeBlock
import com.kgps.result.office.OfficeBorderStyle
import com.kgps.result.office.OfficeDocVersion
import com.kgps.result.office.OfficeDocument
import com.kgps.result.office.OfficeExportFormat
import com.kgps.result.office.OfficeFormulaEngine
import com.kgps.result.office.OfficeNumeralMode
import com.kgps.result.office.OfficePalette
import com.kgps.result.office.OfficeQuickPreset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaveDestinationDialog(
    docTitle: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveInternal: (OfficeExportFormat) -> Unit,
    onSaveDrive: (OfficeExportFormat) -> Unit,
    onShare: (OfficeExportFormat) -> Unit
) {
    var format by remember { mutableStateOf(OfficeExportFormat.PDF) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("কোথায় ও কোন ফরম্যাটে সেভ করবেন?", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("১) ফরম্যাট বেছে নিন:", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    OfficeExportFormat.entries.forEach { f ->
                        val selected = f == format
                        Surface(
                            color = if (selected) MobiAccentBlueSoft else Color(0xFFF1F5F9),
                            border = BorderStroke(if (selected) 1.5.dp else 0.7.dp, if (selected) MobiAccentBlue else Color(0xFFCBD5E1)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { format = f }
                                .testTag("office_fmt_${f.ext}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = f.ext.uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MobiAccentBlue else Color(0xFF334155),
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "${format.labelBn} · ফাইল: $docTitle.${format.ext}",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()
                Text("২) সেভ করার স্থান বেছে নিন:", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)

                SaveDestButton(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = "ফোনের ইন্টারনাল স্টোরেজ",
                    subtitle = "যেকোনো ফোল্ডারে (Downloads/Documents) সেভ করুন",
                    accent = Color(0xFF0F766E),
                    enabled = !isBusy,
                    tag = "office_save_internal_btn",
                    onClick = { onSaveInternal(format) }
                )
                SaveDestButton(
                    icon = Icons.Rounded.CloudUpload,
                    title = "Google Drive-এ সেভ",
                    subtitle = "PathShala Backups/office_documents ফোল্ডারে আপলোড",
                    accent = MobiAccentBlue,
                    enabled = !isBusy,
                    tag = "office_save_drive_btn",
                    onClick = { onSaveDrive(format) }
                )
                SaveDestButton(
                    icon = Icons.Rounded.Share,
                    title = "অন্য অ্যাপ / ইমেইলে শেয়ার",
                    subtitle = "WhatsApp, Gmail, ইত্যাদি দিয়ে পাঠান",
                    accent = Color(0xFF475569),
                    enabled = !isBusy,
                    tag = "office_save_share_btn",
                    onClick = { onShare(format) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("বন্ধ করুন") }
        }
    )
}

@Composable
private fun SaveDestButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent)
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = accent)
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun PresetsManagerDialog(
    smartPresets: List<OfficeQuickPreset>,
    userPresets: List<OfficeQuickPreset>,
    canSaveCurrent: Boolean,
    onDismiss: () -> Unit,
    onInsertPreset: (OfficeQuickPreset) -> Unit,
    onDeleteUserPreset: (String) -> Unit,
    onRequestSaveCurrentPreset: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("প্রিসেট লাইব্রেরি (দ্রুত বসান)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canSaveCurrent) {
                    OutlinedButton(
                        onClick = onRequestSaveCurrentPreset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("office_save_new_preset_btn")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("বর্তমান লেখা/ব্লক প্রিসেট হিসেবে সেভ করুন")
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.heightIn(max = 360.dp)
                ) {
                    item {
                        Text(
                            "বিদ্যালয়ের স্মার্ট প্রিসেট (স্বয়ংক্রিয়)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MobiAccentBlue
                        )
                    }
                    items(smartPresets, key = { it.id }) { p ->
                        PresetRowCard(p, deletable = false, onInsert = { onInsertPreset(p) }, onDelete = {})
                    }
                    if (userPresets.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "আপনার সংরক্ষিত প্রিসেট (${OfficeFormulaEngine.toBanglaDigits(userPresets.size.toString())})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F766E)
                            )
                        }
                        items(userPresets, key = { it.id }) { p ->
                            PresetRowCard(
                                preset = p,
                                deletable = true,
                                onInsert = { onInsertPreset(p) },
                                onDelete = { onDeleteUserPreset(p.id) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
        }
    )
}

@Composable
private fun PresetRowCard(
    preset: OfficeQuickPreset,
    deletable: Boolean,
    onInsert: () -> Unit,
    onDelete: () -> Unit
) {
    val preview = preset.blocks.filterIsInstance<OfficeBlock.TextBlock>()
        .joinToString(" ") { it.text.replace("\n", " ") }
        .take(64)
        .ifBlank { "${preset.blocks.size}টি ব্লক" }
    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onInsert)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(preset.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(preview, fontSize = 11.sp, color = Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (deletable) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
fun SavePresetDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, category: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("কাস্টম") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন প্রিসেট সেভ করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("প্রিসেটের নাম (যেমন: বিদ্যালয়ের ঠিকানা)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    singleLine = true,
                    label = { Text("ক্যাটাগরি") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = { onSave(name.trim(), category.trim()) }) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymbolsPickerDialog(
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("বাংলা ও গণিত সিম্বল বসান", fontWeight = FontWeight.Bold) },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OfficePalette.QUICK_SYMBOLS.forEach { sym ->
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.7.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPick(sym) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(sym, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("বন্ধ করুন") } }
    )
}

@Composable
fun VersionHistoryDialog(
    versions: List<OfficeDocVersion>,
    onDismiss: () -> Unit,
    onSaveSnapshotNow: () -> Unit,
    onRestore: (OfficeDocVersion) -> Unit
) {
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = MobiAccentBlue)
                Spacer(Modifier.width(8.dp))
                Text("ভার্সন হিস্ট্রি", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSaveSnapshotNow, modifier = Modifier.fillMaxWidth()) {
                    Text("এখনই একটি ব্যাকআপ স্ন্যাপশট রাখুন")
                }
                if (versions.isEmpty()) {
                    Text("এখনো কোনো পুরোনো সংস্করণ সংরক্ষিত হয়নি।", fontSize = 12.5.sp, color = Color(0xFF64748B))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 280.dp)) {
                        items(versions, key = { it.id }) { v ->
                            Surface(
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.7.dp, Color(0xFFCBD5E1)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onRestore(v) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(v.label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(fmt.format(Date(v.savedAtMs)), fontSize = 11.sp, color = Color(0xFF64748B))
                                    }
                                    Icon(Icons.Rounded.Restore, contentDescription = "ফেরত আনুন", tint = MobiAccentBlue)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("বন্ধ করুন") } }
    )
}

@Composable
fun DocumentLockDialog(
    currentPin: String,
    currentReadOnly: Boolean,
    onDismiss: () -> Unit,
    onApply: (pin: String, readOnly: Boolean) -> Unit
) {
    var pinDraft by remember { mutableStateOf(currentPin) }
    var readOnlyDraft by remember { mutableStateOf(currentReadOnly) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MobiAccentBlue)
                Spacer(Modifier.width(8.dp))
                Text("ডকুমেন্ট সুরক্ষা ও লক", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pinDraft,
                    onValueChange = { if (it.length <= 6) pinDraft = it.filter(Char::isDigit) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    label = { Text("৪-৬ ডিজিটের পিন (ফাঁকা রাখলে লক থাকবে না)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("রিড-অনলি (Restricted Editing)", fontSize = 13.5.sp)
                    Switch(checked = readOnlyDraft, onCheckedChange = { readOnlyDraft = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(pinDraft, readOnlyDraft) }) { Text("সংরক্ষণ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
fun UnlockPinDialog(
    docTitle: String,
    expectedPin: String,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    var entry by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("পিন দিয়ে খুলুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("'$docTitle' পিন দিয়ে সুরক্ষিত।", fontSize = 13.sp)
                OutlinedTextField(
                    value = entry,
                    onValueChange = { entry = it.filter(Char::isDigit); wrong = false },
                    singleLine = true,
                    isError = wrong,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    label = { Text("পিন লিখুন") },
                    supportingText = { if (wrong) Text("পিনটি সঠিক নয়") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (entry == expectedPin) onUnlocked() else wrong = true
            }) { Text("খুলুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun FolderAssignDialog(
    folders: List<String>,
    currentFolder: String,
    onDismiss: () -> Unit,
    onSelectFolder: (String) -> Unit,
    onCreateAndSelect: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ফোল্ডার নির্বাচন করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val all = listOf("") + folders
                all.forEach { f ->
                    val label = if (f.isEmpty()) "কোনো ফোল্ডার নয় (সাধারণ)" else f
                    val selected = f == currentFolder
                    Surface(
                        color = if (selected) MobiAccentBlueSoft else Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectFolder(f) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = if (selected) MobiAccentBlue else Color(0xFF64748B), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MobiAccentBlue, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        label = { Text("নতুন ফোল্ডারের নাম") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Button(enabled = newName.isNotBlank(), onClick = { onCreateAndSelect(newName.trim()) }) {
                        Text("তৈরি")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("বন্ধ করুন") } }
    )
}

@Composable
fun WatermarkAndPageDecorDialog(
    doc: OfficeDocument,
    onDismiss: () -> Unit,
    onApply: (watermark: String, pageColor: Int, border: OfficeBorderStyle, cols: Int) -> Unit
) {
    var wm by remember { mutableStateOf(doc.watermarkText) }
    var colorInt by remember { mutableIntStateOf(doc.pageColorInt) }
    var border by remember { mutableStateOf(doc.pageBorderStyle) }
    var cols by remember { mutableIntStateOf(doc.columnsCount) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ওয়াটারমার্ক, পেজ রং, বর্ডার ও কলাম", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = wm,
                    onValueChange = { wm = it },
                    singleLine = true,
                    label = { Text("ওয়াটারমার্ক লেখা (ফাঁকা রাখলে থাকবে না)") },
                    placeholder = { Text("যেমন: খসড়া / গোপনীয় / বিদ্যালয়ের কপি") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("পেজের রং:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OfficePalette.PAGE_BG_COLORS.forEach { c ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(if (c == colorInt) 2.5.dp else 1.dp, if (c == colorInt) MobiAccentBlue else Color(0xFF94A3B8), CircleShape)
                                .clickable { colorInt = c }
                        ) {
                            if (c == colorInt) Icon(Icons.Rounded.Check, contentDescription = null, tint = MobiAccentBlue, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Text("পেজ বর্ডার:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    OfficeBorderStyle.entries.forEach { b ->
                        val sel = b == border
                        Surface(
                            color = if (sel) MobiAccentBlueSoft else Color(0xFFF1F5F9),
                            border = BorderStroke(if (sel) 1.5.dp else 0.7.dp, if (sel) MobiAccentBlue else Color(0xFFCBD5E1)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { border = b }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(b.labelBn, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
                Text("কলাম সংখ্যা:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { n ->
                        val sel = n == cols
                        Surface(
                            color = if (sel) MobiAccentBlueSoft else Color(0xFFF1F5F9),
                            border = BorderStroke(if (sel) 1.5.dp else 0.7.dp, if (sel) MobiAccentBlue else Color(0xFFCBD5E1)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { cols = n }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text("${OfficeFormulaEngine.toBanglaDigits(n.toString())} কলাম", fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(wm.trim(), colorInt, border, cols) }) { Text("প্রয়োগ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun MailMergeDialog(
    students: List<Student>,
    onDismiss: () -> Unit,
    onGenerate: (List<Student>) -> Unit
) {
    val selectedIds = remember { mutableStateListOf<String>() }
    var classFilter by remember { mutableIntStateOf(0) } // 0 = all
    val filtered = remember(students, classFilter) {
        if (classFilter == 0) students else students.filter { it.cls == classFilter }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("মেইল মার্জ (শিক্ষার্থী তালিকা)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "ডকুমেন্টে {{নাম}}, {{রোল}}, {{শ্রেণি}}, {{অভিভাবক}}, {{গ্রাম}}, {{বিদ্যালয়}}, {{তারিখ}} ব্যবহার করুন।",
                    fontSize = 11.5.sp,
                    color = MobiAccentBlue
                )
                if (students.isEmpty()) {
                    Text("কোনো শিক্ষার্থী পাওয়া যায়নি।", fontSize = 13.sp)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        (listOf(0) + students.map { it.cls }.distinct().sorted()).forEach { cls ->
                            val label = if (cls == 0) "সব" else "শ্রেণি ${OfficeFormulaEngine.toBanglaDigits(cls.toString())}"
                            val sel = cls == classFilter
                            Surface(
                                color = if (sel) MobiAccentBlueSoft else Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { classFilter = cls }
                            ) {
                                Text(label, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                    TextButton(onClick = {
                        if (selectedIds.size == filtered.size && filtered.isNotEmpty()) selectedIds.clear()
                        else {
                            selectedIds.clear()
                            selectedIds.addAll(filtered.map { it.id })
                        }
                    }) {
                        Text(if (selectedIds.size == filtered.size && filtered.isNotEmpty()) "সব বাদ দিন" else "তালিকার সবাইকে বাছুন (${OfficeFormulaEngine.toBanglaDigits(filtered.size.toString())})")
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                        items(filtered, key = { it.id }) { st ->
                            val checked = st.id in selectedIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedIds.remove(st.id) else selectedIds.add(st.id)
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { if (it) selectedIds.add(st.id) else selectedIds.remove(st.id) })
                                Text(
                                    text = "${st.name} (রোল ${OfficeFormulaEngine.toBanglaDigits(st.roll.toString())})",
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedIds.isNotEmpty(),
                onClick = { onGenerate(students.filter { it.id in selectedIds }) }
            ) {
                Text("তৈরি করুন (${OfficeFormulaEngine.toBanglaDigits(selectedIds.size.toString())})")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun GoToDialog(
    doc: OfficeDocument,
    onDismiss: () -> Unit,
    onJumpToBlock: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("দ্রুত যান (Go To)", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 320.dp)) {
                items(doc.blocks.withIndex().toList(), key = { it.value.id }) { (idx, block) ->
                    val label = when (block) {
                        is OfficeBlock.TextBlock -> block.text.take(40).ifBlank { "(ফাঁকা প্যারাগ্রাফ)" }
                        is OfficeBlock.TableBlock -> "টেবিল (${OfficeFormulaEngine.toBanglaDigits(block.rowCount.toString())}×${OfficeFormulaEngine.toBanglaDigits(block.colCount.toString())})"
                        is OfficeBlock.ImageBlock -> if (block.isSignature) "স্বাক্ষরের ছবি" else "ছবি: ${block.caption.ifBlank { "সংযুক্ত" }}"
                        is OfficeBlock.ShapeBlock -> "শেপ: ${block.shapeType.labelBn}${if (block.label.isNotBlank()) " (${block.label})" else ""}"
                        is OfficeBlock.PageBreakBlock -> "— পৃষ্ঠা বিরতি —"
                    }
                    Surface(
                        color = Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onJumpToBlock(block.id) }
                    ) {
                        Text(
                            text = "${OfficeFormulaEngine.toBanglaDigits((idx + 1).toString())}. $label",
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("বন্ধ করুন") } }
    )
}

@Composable
fun WordCountDialog(doc: OfficeDocument, onDismiss: () -> Unit) {
    val allText = doc.blocks.filterIsInstance<OfficeBlock.TextBlock>().joinToString(" ") { it.text }
    val tableTexts = doc.blocks.filterIsInstance<OfficeBlock.TableBlock>().flatMap { tb ->
        tb.rows.flatMap { r -> r.map { it.rawContent } }
    }
    val words = (allText + " " + tableTexts.joinToString(" ")).trim().split(Regex("\\s+")).count { it.isNotBlank() }
    val chars = allText.length + tableTexts.sumOf { it.length }
    val paragraphs = doc.blocks.count { it is OfficeBlock.TextBlock }
    val tables = doc.blocks.count { it is OfficeBlock.TableBlock }
    val images = doc.blocks.count { it is OfficeBlock.ImageBlock }
    val formulas = tableTexts.count { it.trimStart().startsWith("=") }
    val fmt = { n: Int -> if (doc.numeralMode == OfficeNumeralMode.BENGALI) OfficeFormulaEngine.toBanglaDigits(n.toString()) else n.toString() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ডকুমেন্টের পরিসংখ্যান", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogStatLine("মোট শব্দ", fmt(words))
                DialogStatLine("মোট অক্ষর", fmt(chars))
                DialogStatLine("প্যারাগ্রাফ", fmt(paragraphs))
                DialogStatLine("টেবিল", fmt(tables))
                DialogStatLine("ছবি / স্বাক্ষর", fmt(images))
                DialogStatLine("সক্রিয় ফর্মুলা", fmt(formulas))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("ঠিক আছে") } }
    )
}

@Composable
private fun DialogStatLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun FindReplaceDialog(
    onDismiss: () -> Unit,
    onReplaceAll: (find: String, replace: String) -> Unit
) {
    var findTxt by remember { mutableStateOf("") }
    var replaceTxt by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("খুঁজুন ও বদলান", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = findTxt,
                    onValueChange = { findTxt = it },
                    singleLine = true,
                    label = { Text("যা খুঁজবেন") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = replaceTxt,
                    onValueChange = { replaceTxt = it },
                    singleLine = true,
                    label = { Text("যার সাথে বদলাবেন") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(enabled = findTxt.isNotEmpty(), onClick = { onReplaceAll(findTxt, replaceTxt) }) {
                Text("সব বদলান")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}
