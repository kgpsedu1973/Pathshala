package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.office.OfficeBlock
import com.kgps.result.office.OfficeDocument
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun OfficeLibraryView(
    docs: List<OfficeDocument>,
    folders: List<String>,
    selectedFolderFilter: String,
    recoveryDraft: OfficeDocument?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSelectFolderFilter: (String) -> Unit,
    onRecoverDraft: (OfficeDocument) -> Unit,
    onDismissRecovery: () -> Unit,
    onBack: () -> Unit,
    onCreateBlank: () -> Unit,
    onCreateBudgetStarter: () -> Unit,
    onCreateNoticeStarter: () -> Unit,
    onImportTemplate: () -> Unit,
    onOpenExternalFile: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenDoc: (OfficeDocument) -> Unit,
    onDuplicateDoc: (OfficeDocument) -> Unit,
    onDeleteDoc: (OfficeDocument) -> Unit
) {
    val filtered = remember(docs, searchQuery, selectedFolderFilter) {
        val q = searchQuery.trim()
        val byFolder = when (selectedFolderFilter) {
            "__ALL__" -> docs
            "__RECENT__" -> docs.sortedByDescending { it.lastOpenedAtMs }.take(8)
            else -> docs.filter { it.folderName == selectedFolderFilter }
        }
        if (q.isEmpty()) byFolder else byFolder.filter { it.title.contains(q, ignoreCase = true) }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    Scaffold(
        containerColor = SlateBg,
        topBar = {
            Surface(color = MobiTopBarBg, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 6.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("office_studio_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ফিরে যান", tint = Color.White)
                    }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(MobiAccentBlue)) {
                        Icon(Icons.Rounded.Article, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("অফিস স্টুডিও", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("Word, Excel ফর্মুলা, প্রিসেট ও PDF", fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.72f))
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateBlank, containerColor = MobiAccentBlue, contentColor = Color.White, modifier = Modifier.testTag("office_new_doc_fab")) {
                Icon(Icons.Rounded.Add, contentDescription = "নতুন ডকুমেন্ট")
            }
        }
    ) { innerPadding ->
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(contentPadding = PaddingValues(14.dp, 14.dp, 14.dp, 88.dp), verticalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxSize().widthIn(max = 760.dp)) {
                if (recoveryDraft != null) {
                    item {
                        Surface(
                            color = Color(0xFFFFFBEB),
                            border = BorderStroke(1.dp, Color(0xFFD97706)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, tint = Color(0xFFB45309))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("অসমাপ্ত খসড়া পাওয়া গেছে", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF92400E))
                                    Text(recoveryDraft.title, fontSize = 11.5.sp, color = Color(0xFF78350F), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(onClick = onDismissRecovery) { Text("বাদ") }
                                Button(onClick = { onRecoverDraft(recoveryDraft) }) { Text("খুলুন") }
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = { if (searchQuery.isNotEmpty()) IconButton(onClick = { onSearchChange("") }) { Icon(Icons.Rounded.Close, contentDescription = "মুছুন") } },
                        placeholder = { Text("ডকুমেন্ট খুঁজুন...") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("office_search_input")
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        OfficeStarterCard("ফাঁকা ডকুমেন্ট", "Word ও টেবিল", Icons.Rounded.Description, MobiAccentBlue, MobiAccentBlueSoft, "office_starter_blank_btn", onCreateBlank)
                        OfficeStarterCard("ফর্মুলাসহ হিসাব", "=SUM, =AVERAGE", Icons.Rounded.Functions, TealPrimary, TealSoft, "office_starter_budget_btn", onCreateBudgetStarter)
                        OfficeStarterCard("বিদ্যালয় নোটিশ", "প্রস্তুত ছক", Icons.Rounded.Article, TealDark, TealSoft, "office_starter_notice_btn", onCreateNoticeStarter)
                        OfficeStarterCard("প্রিসেট লাইব্রেরি", "নাম/ঠিকানা/স্বাক্ষর", Icons.Rounded.Bookmark, IndigoOffice, IndigoSoft, "office_library_presets_btn", onOpenPresets)
                        OfficeStarterCard("DOCX / TXT খুলুন", "ফোন থেকে ইমপোর্ট", Icons.Rounded.FileOpen, Color(0xFF475569), Color(0xFFE2E8F0), "office_library_open_ext_btn", onOpenExternalFile)
                    }
                }

                item {
                    Surface(
                        color = IndigoSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onImportTemplate).testTag("office_library_import_template_btn")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(IndigoOffice)) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("টেমপ্লেট মেকার থেকে ফরমেট আনুন", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = IndigoOffice)
                                Text("যেকোনো টেমপ্লেট এনে মুক্তভাবে এডিট, প্রিসেট ও ফর্মুলা যোগ করুন", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        val chips = listOf("__ALL__" to "সব", "__RECENT__" to "সাম্প্রতিক") + folders.map { it to it }
                        chips.forEach { (key, label) ->
                            val sel = key == selectedFolderFilter
                            Surface(
                                color = if (sel) MobiAccentBlue else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, if (sel) MobiAccentBlue else Color(0xFFCBD5E1)),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(999.dp)).clickable { onSelectFolderFilter(key) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                                    if (!key.startsWith("__")) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = if (sel) Color.White else MobiAccentBlue, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(label, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                                Icon(Icons.Rounded.Article, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(40.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("কোনো ডকুমেন্ট নেই", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { doc ->
                        val tableCount = doc.blocks.count { it is OfficeBlock.TableBlock }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onOpenDoc(doc) }.testTag("office_doc_card_${doc.id}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(if (tableCount > 0) MobiAccentBlueSoft else TealSoft)) {
                                    Icon(if (tableCount > 0) Icons.Rounded.TableChart else Icons.Rounded.Description, contentDescription = null, tint = if (tableCount > 0) MobiAccentBlue else TealPrimary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(doc.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        if (doc.isLocked) {
                                            Spacer(Modifier.width(5.dp))
                                            Icon(Icons.Rounded.Lock, contentDescription = "লক করা", tint = Color(0xFFB45309), modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text(
                                        text = (if (doc.folderName.isNotBlank()) "${doc.folderName} · " else "") + "${doc.pageSize.labelBn} · ${dateFmt.format(Date(doc.updatedAtMs))}",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDuplicateDoc(doc) }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "কপি", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp)) }
                                IconButton(onClick = { onDeleteDoc(doc) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficeStarterCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    softBg: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        shadowElevation = 1.dp,
        modifier = Modifier.width(142.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).testTag(tag)
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(softBg)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
