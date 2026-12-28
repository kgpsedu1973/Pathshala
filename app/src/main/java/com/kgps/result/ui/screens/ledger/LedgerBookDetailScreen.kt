package com.kgps.result.ui.screens.ledger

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.EvaluatedLedgerRow
import com.kgps.result.LedgerBalanceMode
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerBookSummary
import com.kgps.result.LedgerDatePreset
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerEntry
import com.kgps.result.LedgerFieldDef
import com.kgps.result.LedgerFieldType
import com.kgps.result.LedgerLocalStore
import com.kgps.result.LedgerPdfGen
import com.kgps.result.LedgerSummaryMode
import com.kgps.result.LinkedTeacherOption
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.classNameBn
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.HeroTealGradientColors
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ResolvedLinkedPerson(
    val name: String,
    val meta: String,
    val mobile: String
)

private fun resolveLinkedPerson(
    book: LedgerBook,
    row: EvaluatedLedgerRow,
    studentsById: Map<String, Student>,
    teachersById: Map<String, LinkedTeacherOption>,
    settings: Settings
): ResolvedLinkedPerson? {
    if (book.studentFieldId.isNotBlank()) {
        val raw = row.entry.values[book.studentFieldId].orEmpty()
        val st = studentsById[raw]
        if (st != null) {
            val meta = listOfNotNull(
                classNameBn(st.cls, settings),
                "রোল ${LedgerEngine.toBnDigits(st.roll.toString())}",
                st.guardian.takeIf { it.isNotBlank() }?.let { "অভিভাবক: $it" }
            ).joinToString(" · ")
            return ResolvedLinkedPerson(st.name, meta, st.mobile.trim())
        }
    }
    val personFieldId = book.teacherFieldId.ifBlank { book.staffFieldId }.ifBlank {
        book.fields.firstOrNull { it.type == LedgerFieldType.TEACHER || it.type == LedgerFieldType.STAFF }?.id.orEmpty()
    }
    if (personFieldId.isNotBlank()) {
        val raw = row.entry.values[personFieldId].orEmpty()
        val tc = teachersById[raw]
        if (tc != null) {
            val meta = listOfNotNull(tc.designation.takeIf { it.isNotBlank() }, tc.classSummary.takeIf { it.isNotBlank() }).joinToString(" · ")
            return ResolvedLinkedPerson(tc.name, meta, tc.mobile.trim())
        } else if (raw.isNotBlank()) {
            return ResolvedLinkedPerson(raw, "", "")
        }
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerBookDetailScreen(
    book: LedgerBook,
    students: List<Student>,
    settings: Settings,
    allTeachersAndStaff: List<LinkedTeacherOption>,
    onUpdateBook: (LedgerBook) -> Unit,
    onDuplicateBook: (LedgerBook) -> Unit,
    onRolloverBook: (LedgerBook) -> Unit,
    onDeleteBook: (LedgerBook) -> Unit,
    onOpenStaffDirectory: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=কার্ড, 1=ছক, 2=সারাংশ
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var onlyUnpaidFilter by remember { mutableStateOf(false) }

    var datePreset by remember { mutableStateOf(LedgerDatePreset.ALL) }
    var customStartDate by remember { mutableStateOf("") }
    var customEndDate by remember { mutableStateOf("") }

    var menuOpen by remember { mutableStateOf(false) }
    var showColumnsDialog by remember { mutableStateOf(false) }
    var showClassPopulate by remember { mutableStateOf(false) }
    var showPeoplePopulate by remember { mutableStateOf(false) }
    var showRolloverDialog by remember { mutableStateOf(false) }
    var showDeleteBookBiometric by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var creatingEntry by remember { mutableStateOf(false) }
    var quickPayRow by remember { mutableStateOf<EvaluatedLedgerRow?>(null) }

    val studentsById = remember(students) { students.associateBy { it.id } }
    val teachersById = remember(allTeachersAndStaff) { allTeachersAndStaff.associateBy { it.id } }

    val activeDateRange = remember(datePreset, customStartDate, customEndDate) {
        LedgerEngine.resolveDateRange(datePreset, customStartDate, customEndDate)
    }
    val dateRangeLabel = remember(datePreset, activeDateRange) {
        when {
            datePreset == LedgerDatePreset.ALL -> ""
            activeDateRange == null -> ""
            else -> "${datePreset.labelBn} (${LedgerEngine.toBnDigits(activeDateRange.first)} – ${LedgerEngine.toBnDigits(activeDateRange.second)})"
        }
    }
    val dateFilteredBook = remember(book, activeDateRange) {
        LedgerEngine.filterBookByDateRange(book, activeDateRange)
    }
    val allRows = remember(dateFilteredBook) { LedgerEngine.evaluateRows(dateFilteredBook) }
    val summary = remember(dateFilteredBook, allRows) { LedgerEngine.summarizeBook(dateFilteredBook, allRows) }

    val hasTeacherOrStaffField = remember(book.fields, book.teacherFieldId, book.staffFieldId) {
        book.teacherFieldId.isNotBlank() || book.staffFieldId.isNotBlank() ||
            book.fields.any { it.type == LedgerFieldType.TEACHER || it.type == LedgerFieldType.STAFF }
    }

    val filteredRows = remember(allRows, searchQuery, selectedCategory, onlyUnpaidFilter, book, studentsById, teachersById) {
        val q = searchQuery.trim().lowercase()
        val qDigits = LedgerEngine.normalizeDigits(q)
        allRows.filter { row ->
            if (onlyUnpaidFilter && !row.isUnpaid) return@filter false
            if (selectedCategory != null && book.categoryFieldId.isNotBlank()) {
                if (row.entry.values[book.categoryFieldId] != selectedCategory) return@filter false
            }
            if (q.isNotBlank()) {
                val valHit = row.entry.values.values.any { v -> v.lowercase().contains(q) }
                val stHit = if (book.studentFieldId.isNotBlank()) {
                    val st = studentsById[row.entry.values[book.studentFieldId]]
                    st != null && (
                        st.name.lowercase().contains(q) ||
                            st.guardian.lowercase().contains(q) ||
                            st.roll.toString().contains(qDigits) ||
                            st.mobile.contains(qDigits)
                        )
                } else false
                val tcHit = teachersById.values.any { tc ->
                    row.entry.values.values.contains(tc.id) && (
                        tc.name.lowercase().contains(q) ||
                            tc.designation.lowercase().contains(q) ||
                            tc.mobile.contains(qDigits)
                        )
                }
                if (!valHit && !stHit && !tcHit) return@filter false
            }
            true
        }
    }

    val deleteEntryWithUndo: (LedgerEntry) -> Unit = { toDel ->
        val prevBook = book
        onUpdateBook(book.copy(entries = book.entries.filterNot { it.id == toDel.id }, updatedAtMs = System.currentTimeMillis()))
        editingEntry = null
        scope.launch {
            val res = snackbarHostState.showSnackbar(
                message = "এন্ট্রি মুছে ফেলা হয়েছে",
                actionLabel = "ফিরিয়ে আনুন",
                duration = SnackbarDuration.Long
            )
            if (res == SnackbarResult.ActionPerformed) {
                onUpdateBook(prevBook.copy(updatedAtMs = System.currentTimeMillis()))
                onShowMessage("এন্ট্রি পুনরুদ্ধার হয়েছে")
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(SlateBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // শীর্ষ অ্যাপ বার
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_detail_back_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ফিরে যান")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    book.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (book.locked) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "লকড", tint = AmberNotice, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                "${book.templateKind.shortTitleBn} · ${book.academicYear} · ${LedgerEngine.toBnDigits(summary.entryCount.toString())} এন্ট্রি",
                                fontSize = 12.sp,
                                color = SlateMuted
                            )
                        }
                        IconButton(
                            onClick = { showColumnsDialog = true },
                            enabled = !book.locked,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_edit_columns_btn")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "কলাম ও ফর্মুলা", tint = if (book.locked) SlateMuted else TealPrimary)
                        }
                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_book_menu_btn")
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "মেনু")
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                                shape = RoundedCornerShape(18.dp),
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                DropdownMenuItem(
                                    text = { Text("PDF প্রিন্ট / শেয়ার (স্বাক্ষরসহ)") },
                                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = TealPrimary) },
                                    onClick = {
                                        menuOpen = false
                                        scope.launch {
                                            val file = withContext(Dispatchers.IO) {
                                                LedgerPdfGen.generateBookPdf(
                                                    ctx = ctx,
                                                    book = dateFilteredBook,
                                                    students = students,
                                                    settings = settings,
                                                    teachers = allTeachersAndStaff,
                                                    dateRangeLabel = dateRangeLabel,
                                                    includeReceipts = true
                                                )
                                            }
                                            LedgerPdfGen.shareFile(ctx, file, "application/pdf", "${book.title} PDF")
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("CSV / Excel এক্সপোর্ট") },
                                    leadingIcon = { Icon(Icons.Rounded.TableView, contentDescription = null, tint = EmeraldGrade) },
                                    onClick = {
                                        menuOpen = false
                                        scope.launch {
                                            val csv = withContext(Dispatchers.Default) {
                                                LedgerEngine.exportBookToCsv(dateFilteredBook, students, settings, allTeachersAndStaff)
                                            }
                                            val file = withContext(Dispatchers.IO) {
                                                LedgerPdfGen.writeExportFile(ctx, book.title, "csv", csv)
                                            }
                                            LedgerPdfGen.shareFile(ctx, file, "text/csv", "${book.title} CSV")
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("JSON ব্যাকআপ শেয়ার") },
                                    leadingIcon = { Icon(Icons.Rounded.DataObject, contentDescription = null, tint = SlateText) },
                                    onClick = {
                                        menuOpen = false
                                        scope.launch {
                                            val json = LedgerLocalStore.exportBookBackupJson(book)
                                            val file = withContext(Dispatchers.IO) {
                                                LedgerPdfGen.writeExportFile(ctx, "${book.title}_backup", "json", json)
                                            }
                                            LedgerPdfGen.shareFile(ctx, file, "application/json", "হিসাব-বই ব্যাকআপ")
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("কলাম ও ফর্মুলা সম্পাদনা") },
                                    leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, tint = TealPrimary) },
                                    enabled = !book.locked,
                                    onClick = {
                                        menuOpen = false
                                        showColumnsDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("নতুন বছরে জের নিয়ে যান") },
                                    leadingIcon = { Icon(Icons.Rounded.EventRepeat, contentDescription = null, tint = TealPrimary) },
                                    onClick = {
                                        menuOpen = false
                                        showRolloverDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("নতুন কপি (Duplicate)") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onDuplicateBook(book)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("কর্মচারী / কর্মকর্তা তালিকা") },
                                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = TealPrimary) },
                                    onClick = {
                                        menuOpen = false
                                        onOpenStaffDirectory()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (book.locked) "আনলক করুন" else "ভুল এডিট ঠেকাতে লক") },
                                    leadingIcon = { Icon(if (book.locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onUpdateBook(book.copy(locked = !book.locked, updatedAtMs = System.currentTimeMillis()))
                                        onShowMessage(if (!book.locked) "বইটি লক করা হয়েছে" else "বইটি আনলক হয়েছে")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (book.archived) "আর্কাইভ থেকে ফেরান" else "আর্কাইভ করুন") },
                                    leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onUpdateBook(book.copy(archived = !book.archived, updatedAtMs = System.currentTimeMillis()))
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("বইটি স্থায়ীভাবে মুছুন", color = RoseDanger) },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = RoseDanger) },
                                    onClick = {
                                        menuOpen = false
                                        showDeleteBookBiometric = true
                                    }
                                )
                            }
                        }
                    }

                    // ইউনিফায়েড হিরো সারাংশ কার্ড (সব বইয়ের জন্য একই সহজ ডিজাইন)
                    UnifiedHeroSummaryStrip(
                        book = book,
                        summary = summary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )

                    // বাজেট ব্যবহার বার (বাজেট ও খরচ কলাম থাকলে)
                    if (book.budgetFieldId.isNotBlank() && summary.totalBudgetMinor > 0L) {
                        val pct = summary.budgetUsedPercent
                        val barColor = when {
                            pct >= 100 -> RoseDanger
                            pct >= 80 -> AmberNotice
                            else -> EmeraldGrade
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "বাজেট ব্যবহার: ${LedgerEngine.toBnDigits(pct.toString())}%",
                                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = barColor
                                )
                                Text(
                                    "${LedgerEngine.formatMoneyBn(summary.totalActualMinor, book.unitLabel)} / ${LedgerEngine.formatMoneyBn(summary.totalBudgetMinor, book.unitLabel)}",
                                    fontSize = 11.5.sp, color = SlateMuted
                                )
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(SlateSurfaceVariant)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((pct / 100f).coerceIn(0.02f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }

                    // স্টক সতর্কতা ব্যানার
                    if (summary.lowStockCount > 0) {
                        Surface(
                            color = AmberBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(18.dp))
                                Text(
                                    "স্টক সতর্কতা সীমায় পৌঁছেছে — বর্তমান মজুদ: ${LedgerEngine.formatMoneyBn(summary.closingBalanceMinor, book.unitLabel)}",
                                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AmberNotice
                                )
                            }
                        }
                    }

                    PrimaryTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("কার্ড", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold) })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("ছক", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold) })
                        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("সারাংশ", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold) })
                    }
                }
            }

            // তারিখ ও খাত ফিল্টার
            if (book.dateFieldId.isNotBlank()) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        LedgerSelectDropdown(
                            label = "তারিখ রেঞ্জ",
                            options = LedgerDatePreset.entries,
                            selectedOption = datePreset,
                            optionLabel = { it.labelBn },
                            onSelect = { datePreset = it },
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedTab != 2 && book.categories.isNotEmpty() && book.categoryFieldId.isNotBlank()) {
                            val catOpts = remember(book.categories) { listOf<String?>(null) + book.categories }
                            LedgerSelectDropdown(
                                label = "খাত ফিল্টার",
                                options = catOpts,
                                selectedOption = selectedCategory,
                                optionLabel = { it ?: "সব খাত" },
                                onSelect = { selectedCategory = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (datePreset == LedgerDatePreset.CUSTOM) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customStartDate,
                                onValueChange = { customStartDate = it },
                                placeholder = { Text("শুরু YYYY-MM-DD", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = TealPrimary,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customEndDate,
                                onValueChange = { customEndDate = it },
                                placeholder = { Text("শেষ YYYY-MM-DD", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = TealPrimary,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (selectedTab != 2) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("নাম, রোল বা বিবরণ খুঁজুন…", fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = SlateMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = TealPrimary,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (book.studentFieldId.isNotBlank() && !book.locked) {
                            Surface(
                                onClick = { showClassPopulate = true },
                                color = TealSoft,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("ledger_bulk_add_class_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                    Text("শ্রেণি", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                                }
                            }
                        }
                        if (hasTeacherOrStaffField && !book.locked) {
                            Surface(
                                onClick = { showPeoplePopulate = true },
                                color = TealSoft,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("ledger_bulk_add_people_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Badge, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                    Text("স্টাফ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                                }
                            }
                        }
                    }
                    if (book.dueFormulaFieldId.isNotBlank() || book.paidFieldId.isNotBlank() || (book.dateFieldId.isBlank() && book.categories.isNotEmpty() && book.categoryFieldId.isNotBlank())) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (book.dateFieldId.isBlank() && book.categories.isNotEmpty() && book.categoryFieldId.isNotBlank()) {
                                val catOpts = remember(book.categories) { listOf<String?>(null) + book.categories }
                                LedgerSelectDropdown(
                                    label = "খাত ফিল্টার",
                                    options = catOpts,
                                    selectedOption = selectedCategory,
                                    optionLabel = { it ?: "সব খাত" },
                                    onSelect = { selectedCategory = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (book.dueFormulaFieldId.isNotBlank() || book.paidFieldId.isNotBlank()) {
                                FilterChip(
                                    selected = onlyUnpaidFilter,
                                    onClick = { onlyUnpaidFilter = !onlyUnpaidFilter },
                                    label = { Text("শুধু বাকি / অপরিশোধিত", fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            when (selectedTab) {
                0 -> LedgerCardListView(
                    book = book,
                    rows = filteredRows,
                    studentsById = studentsById,
                    teachersById = teachersById,
                    settings = settings,
                    onClickEntry = { if (!book.locked) editingEntry = it.entry },
                    onQuickPay = { row -> quickPayRow = row },
                    onPrintReceipt = { row ->
                        val person = resolveLinkedPerson(book, row, studentsById, teachersById, settings)
                        val titleField = book.fields.firstOrNull { it.id == book.primaryTitleFieldId }
                        val fallbackName = titleField?.let { LedgerEngine.formatCellDisplay(book, it, row, studentsById, settings, teachersById) }.orEmpty()
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                LedgerPdfGen.generateMoneyReceiptPdf(
                                    ctx = ctx,
                                    book = book,
                                    row = row,
                                    personName = person?.name ?: fallbackName,
                                    personMeta = person?.meta.orEmpty(),
                                    settings = settings
                                )
                            }
                            LedgerPdfGen.shareFile(ctx, file, "application/pdf", "মানি রসিদ PDF")
                        }
                    },
                    onCallPerson = { mobile -> openDialer(ctx, mobile) },
                    onSmsPerson = { row, person ->
                        val msg = LedgerEngine.buildReminderMessageBn(
                            schoolName = settings.school.ifBlank { "বিদ্যালয়" },
                            bookTitle = book.title,
                            personName = person.name,
                            paidMinor = row.incomeMinor,
                            dueMinor = row.dueMinor,
                            unitLabel = book.unitLabel
                        )
                        openSmsComposer(ctx, person.mobile, msg)
                    },
                    onWhatsAppPerson = { row, person ->
                        val msg = LedgerEngine.buildReminderMessageBn(
                            schoolName = settings.school.ifBlank { "বিদ্যালয়" },
                            bookTitle = book.title,
                            personName = person.name,
                            paidMinor = row.incomeMinor,
                            dueMinor = row.dueMinor,
                            unitLabel = book.unitLabel
                        )
                        openWhatsAppOrShare(ctx, person.mobile, msg)
                    }
                )
                1 -> LedgerTableView(
                    book = book,
                    rows = filteredRows,
                    studentsById = studentsById,
                    teachersById = teachersById,
                    settings = settings,
                    onClickEntry = { if (!book.locked) editingEntry = it.entry }
                )
                2 -> LedgerSummaryBreakdownView(book = book, summary = summary)
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp, start = 14.dp, end = 14.dp)
        )

        if (!book.locked) {
            ExtendedFloatingActionButton(
                onClick = { creatingEntry = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("নতুন এন্ট্রি", fontWeight = FontWeight.SemiBold) },
                containerColor = TealPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("ledger_add_entry_fab")
            )
        }
    }

    if (creatingEntry || editingEntry != null) {
        LedgerEntryEditorDialog(
            book = book,
            existingEntry = editingEntry,
            students = students,
            settings = settings,
            allTeachersAndStaff = allTeachersAndStaff,
            onAddCategory = { newCat ->
                if (newCat !in book.categories) {
                    onUpdateBook(book.copy(categories = book.categories + newCat, updatedAtMs = System.currentTimeMillis()))
                }
            },
            onSave = { saved ->
                val updatedEntries = if (editingEntry == null) {
                    book.entries + saved
                } else {
                    book.entries.map { if (it.id == saved.id) saved else it }
                }
                onUpdateBook(book.copy(entries = updatedEntries, updatedAtMs = System.currentTimeMillis()))
                creatingEntry = false
                editingEntry = null
            },
            onDuplicate = { copy ->
                onUpdateBook(book.copy(entries = book.entries + copy, updatedAtMs = System.currentTimeMillis()))
                editingEntry = null
                onShowMessage("এন্ট্রির একটি কপি যোগ হয়েছে")
            },
            onDelete = { toDel -> deleteEntryWithUndo(toDel) },
            onOpenStaffDirectory = onOpenStaffDirectory,
            onDismiss = {
                creatingEntry = false
                editingEntry = null
            }
        )
    }

    quickPayRow?.let { row ->
        val person = resolveLinkedPerson(book, row, studentsById, teachersById, settings)
        LedgerQuickPaymentDialog(
            personName = person?.name ?: book.title,
            dueMinor = row.dueMinor,
            unitLabel = book.unitLabel,
            onConfirmPayment = { ins ->
                val nextIns = row.entry.installments + ins
                val nextVals = row.entry.values.toMutableMap()
                if (book.incomeFieldId.isNotBlank()) {
                    val cur = LedgerEngine.parseMoneyMinor(nextVals[book.incomeFieldId])
                    val nextTotal = if (nextIns.size == 1 && cur > 0L) cur + ins.amountMinor else nextIns.sumOf { it.amountMinor }
                    nextVals[book.incomeFieldId] = LedgerEngine.formatAmountRaw(nextTotal)
                }
                val updatedEntry = row.entry.copy(values = nextVals, installments = nextIns, updatedAtMs = System.currentTimeMillis())
                onUpdateBook(book.copy(entries = book.entries.map { if (it.id == updatedEntry.id) updatedEntry else it }, updatedAtMs = System.currentTimeMillis()))
                quickPayRow = null
                onShowMessage("জমা রেকর্ড হয়েছে: ${LedgerEngine.formatMoneyBn(ins.amountMinor, book.unitLabel)}")
            },
            onDismiss = { quickPayRow = null }
        )
    }

    if (showColumnsDialog) {
        LedgerColumnsEditorDialog(
            book = book,
            onSaveBook = { updated ->
                onUpdateBook(updated)
                showColumnsDialog = false
                onShowMessage("কলাম ও সেটিংস আপডেট হয়েছে")
            },
            onDismiss = { showColumnsDialog = false }
        )
    }

    if (showClassPopulate) {
        LedgerClassPopulateDialog(
            book = book,
            students = students,
            settings = settings,
            onPopulate = { newEntries ->
                onUpdateBook(book.copy(entries = book.entries + newEntries, updatedAtMs = System.currentTimeMillis()))
                showClassPopulate = false
                onShowMessage("${LedgerEngine.toBnDigits(newEntries.size.toString())} জন শিক্ষার্থী যোগ হয়েছে")
            },
            onDismiss = { showClassPopulate = false }
        )
    }

    if (showPeoplePopulate) {
        LedgerTeacherStaffPopulateDialog(
            book = book,
            allPeople = allTeachersAndStaff,
            onPopulate = { newEntries ->
                onUpdateBook(book.copy(entries = book.entries + newEntries, updatedAtMs = System.currentTimeMillis()))
                showPeoplePopulate = false
                onShowMessage("${LedgerEngine.toBnDigits(newEntries.size.toString())} জন শিক্ষক/কর্মচারী যোগ হয়েছে")
            },
            onDismiss = { showPeoplePopulate = false }
        )
    }

    if (showRolloverDialog) {
        LedgerYearRolloverDialog(
            sourceBook = book,
            closingBalanceMinor = LedgerEngine.summarizeBook(book).closingBalanceMinor,
            onConfirmRollover = { nextYear ->
                showRolloverDialog = false
                onRolloverBook(LedgerEngine.buildRolloverBookForNextYear(book, nextYear))
            },
            onDismiss = { showRolloverDialog = false }
        )
    }

    if (showDeleteBookBiometric) {
        BiometricDeleteConfirmDialog(
            title = "হিসাব-বই স্থায়ীভাবে মুছবেন?",
            description = "'${book.title}' এবং এর ভেতরের ${LedgerEngine.toBnDigits(book.entries.size.toString())}টি এন্ট্রি স্থায়ীভাবে মুছে যাবে।",
            confirmButtonTestTag = "ledger_confirm_delete_book_btn",
            onDismiss = { showDeleteBookBiometric = false },
            onConfirmedDelete = {
                showDeleteBookBiometric = false
                onDeleteBook(book)
            }
        )
    }
}

@Composable
private fun UnifiedHeroSummaryStrip(
    book: LedgerBook,
    summary: LedgerBookSummary,
    modifier: Modifier = Modifier
) {
    val stats = remember(book, summary) {
        val list = mutableListOf<Triple<String, String, Boolean>>()
        when {
            book.balanceMode == LedgerBalanceMode.MONEY_FLOW -> {
                list.add(Triple("মোট জমা (+)", LedgerEngine.formatMoneyBn(summary.totalIncomeMinor, book.unitLabel), false))
                list.add(Triple("মোট খরচ (−)", LedgerEngine.formatMoneyBn(summary.totalExpenseMinor, book.unitLabel), false))
                list.add(Triple("বর্তমান জের", LedgerEngine.formatMoneyBn(summary.closingBalanceMinor, book.unitLabel), summary.closingBalanceMinor < 0L))
            }
            book.balanceMode == LedgerBalanceMode.STOCK_FLOW -> {
                list.add(Triple("মোট গ্রহণ (+)", LedgerEngine.formatMoneyBn(summary.totalIncomeMinor, book.unitLabel), false))
                list.add(Triple("মোট বিতরণ (−)", LedgerEngine.formatMoneyBn(summary.totalExpenseMinor, book.unitLabel), false))
                list.add(Triple("বর্তমান স্টক", LedgerEngine.formatMoneyBn(summary.closingBalanceMinor, book.unitLabel), summary.closingBalanceMinor < 0L))
            }
            book.dueFormulaFieldId.isNotBlank() -> {
                list.add(Triple("মোট আদায়", LedgerEngine.formatMoneyBn(summary.totalIncomeMinor, book.unitLabel), false))
                list.add(Triple("বাকি (${LedgerEngine.toBnDigits(summary.unpaidCount.toString())} জন)", LedgerEngine.formatMoneyBn(summary.totalDueMinor, book.unitLabel), summary.totalDueMinor > 0L))
            }
            else -> {
                val sumFields = book.visibleFields.filter { it.summaryMode == LedgerSummaryMode.SUM }.take(3)
                if (sumFields.isNotEmpty()) {
                    sumFields.forEach { sf ->
                        val v = summary.fieldTotals[sf.id] ?: 0.0
                        list.add(
                            Triple(
                                sf.label,
                                LedgerEngine.formatNumberBn(v, isMoney = sf.isMoneyFormatted, unitLabel = book.unitLabel, suffix = sf.suffix),
                                v < 0.0
                            )
                        )
                    }
                } else {
                    list.add(Triple("মোট এন্ট্রি", "${LedgerEngine.toBnDigits(summary.entryCount.toString())}টি", false))
                }
            }
        }
        list
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(HeroTealGradientColors), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            stats.forEach { (label, value, warn) ->
                Surface(
                    color = if (warn) RoseBg.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            label,
                            fontSize = 11.sp,
                            color = if (warn) RoseDanger else Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            value,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (warn) RoseDanger else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerCardListView(
    book: LedgerBook,
    rows: List<EvaluatedLedgerRow>,
    studentsById: Map<String, Student>,
    teachersById: Map<String, LinkedTeacherOption>,
    settings: Settings,
    onClickEntry: (EvaluatedLedgerRow) -> Unit,
    onQuickPay: (EvaluatedLedgerRow) -> Unit,
    onPrintReceipt: (EvaluatedLedgerRow) -> Unit,
    onCallPerson: (String) -> Unit,
    onSmsPerson: (EvaluatedLedgerRow, ResolvedLinkedPerson) -> Unit,
    onWhatsAppPerson: (EvaluatedLedgerRow, ResolvedLinkedPerson) -> Unit
) {
    if (rows.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(ledgerIconFor(book.templateKind), contentDescription = null, tint = TealPrimary.copy(alpha = 0.55f), modifier = Modifier.size(48.dp))
                    Text("কোনো এন্ট্রি এখনো নেই", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SlateText)
                    Text(
                        "নিচের '+ নতুন এন্ট্রি' বাটনে ট্যাপ করে হিসাব শুরু করুন। উপরে ডানের সেটিংস আইকন থেকে যেকোনো সময় কলাম বদলানো যাবে।",
                        fontSize = 12.5.sp,
                        color = SlateMuted,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(rows, key = { it.entry.id }) { row ->
            val titleField = book.fields.firstOrNull { it.id == book.primaryTitleFieldId } ?: book.visibleFields.firstOrNull()
            val titleTxt = titleField?.let { LedgerEngine.formatCellDisplay(book, it, row, studentsById, settings, teachersById) } ?: "এন্ট্রি"
            val dateTxt = if (book.dateFieldId.isNotBlank()) row.entry.values[book.dateFieldId].orEmpty() else ""
            val catTxt = if (book.categoryFieldId.isNotBlank()) row.entry.values[book.categoryFieldId].orEmpty() else ""
            val person = resolveLinkedPerson(book, row, studentsById, teachersById, settings)

            Surface(
                color = if (row.isUnpaid) AmberBg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().clickable { onClickEntry(row) }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(titleTxt, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = SlateText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (dateTxt.isNotBlank() || catTxt.isNotBlank()) {
                                Text(
                                    listOfNotNull(
                                        dateTxt.takeIf { it.isNotBlank() }?.let { LedgerEngine.toBnDigits(it) },
                                        catTxt.takeIf { it.isNotBlank() }
                                    ).joinToString(" · "),
                                    fontSize = 12.sp,
                                    color = SlateMuted
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (row.incomeMinor > 0L) {
                                Text("+${LedgerEngine.formatMoneyBn(row.incomeMinor, book.unitLabel)}", color = EmeraldGrade, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                            if (row.expenseMinor > 0L) {
                                Text("−${LedgerEngine.formatMoneyBn(row.expenseMinor, book.unitLabel)}", color = RoseDanger, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            }
                            if (book.balanceMode != LedgerBalanceMode.NONE) {
                                Text(
                                    "জের ${LedgerEngine.formatMoneyBn(row.runningBalanceMinor, book.unitLabel)}",
                                    fontSize = 11.sp,
                                    color = TealDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    val extraFields = book.visibleFields.filter {
                        it.showInCard && it.id != book.primaryTitleFieldId && it.id != book.dateFieldId &&
                            it.id != book.categoryFieldId && it.id != book.incomeFieldId && it.id != book.expenseFieldId
                    }
                    if (extraFields.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            extraFields.take(3).forEach { ef ->
                                val numVal = if (ef.type == LedgerFieldType.FORMULA) row.computedNumbers[ef.id] ?: 0.0
                                    else LedgerEngine.parseNumberDouble(row.entry.values[ef.id])
                                val efColor = ledgerFormattedColor(ef, numVal, defaultColor = if (ef.type == LedgerFieldType.FORMULA) TealDark else SlateText)
                                val efWeight = if (ef.isBold || ef.type == LedgerFieldType.FORMULA) FontWeight.ExtraBold else FontWeight.Bold
                                Surface(
                                    color = SlateBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Text(ef.label, fontSize = 10.5.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            LedgerEngine.formatCellDisplay(book, ef, row, studentsById, settings, teachersById),
                                            fontSize = 12.5.sp,
                                            fontWeight = efWeight,
                                            color = efColor,
                                            textAlign = ledgerFormattedAlign(ef),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // আইটেম ফর্দ, কিস্তি ও রসিদ ছবি ব্যাজ
                    if (row.entry.lineItems.isNotEmpty() || row.entry.receiptPaths.isNotEmpty() || row.entry.installments.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (row.entry.lineItems.isNotEmpty()) {
                                Surface(color = TealSoft, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        "আইটেম ${LedgerEngine.toBnDigits(row.entry.lineItems.size.toString())}টি · মোট ${LedgerEngine.formatMoneyBn(row.entry.lineItemsTotalMinor, book.unitLabel)}",
                                        fontSize = 11.sp, color = TealDark, fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (row.entry.installments.isNotEmpty()) {
                                Surface(color = TealSoft, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        "কিস্তি ${LedgerEngine.toBnDigits(row.entry.installments.size.toString())}",
                                        fontSize = 11.sp, color = TealDark, fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (row.entry.receiptPaths.isNotEmpty()) {
                                Surface(color = SlateBg, shape = RoundedCornerShape(999.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(13.dp))
                                        Text(
                                            LedgerEngine.toBnDigits(row.entry.receiptPaths.size.toString()),
                                            fontSize = 11.sp, color = SlateText, fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // দ্রুত অ্যাকশন সারি (জমা নিন, রসিদ PDF, কল, SMS, WhatsApp)
                    val directPhone = book.visibleFields.firstOrNull { it.type == LedgerFieldType.PHONE }
                        ?.let { row.entry.values[it.id].orEmpty().trim() }
                        .orEmpty()
                    val canQuickPay = !book.locked && (book.incomeFieldId.isNotBlank() || book.dueFormulaFieldId.isNotBlank())
                    val canReceipt = row.incomeMinor > 0L || row.expenseMinor > 0L || book.dueFormulaFieldId.isNotBlank()
                    if (person != null || directPhone.isNotBlank() || canQuickPay) {
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (canQuickPay) {
                                Surface(
                                    onClick = { onQuickPay(row) },
                                    color = TealSoft,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Payments, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(15.dp))
                                        Text("জমা নিন", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                    }
                                }
                            }
                            if (canReceipt) {
                                Surface(
                                    onClick = { onPrintReceipt(row) },
                                    color = SlateBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = SlateText, modifier = Modifier.size(15.dp))
                                        Text("রসিদ PDF", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            if (person != null) {
                                val effectiveMobile = person.mobile.ifBlank { directPhone }
                                if (effectiveMobile.isNotBlank()) {
                                    IconButton(
                                        onClick = { onCallPerson(effectiveMobile) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = "কল করুন", tint = EmeraldGrade, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(
                                        onClick = { onSmsPerson(row, person.copy(mobile = effectiveMobile)) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Sms, contentDescription = "SMS পাঠান", tint = TealPrimary, modifier = Modifier.size(19.dp))
                                    }
                                }
                                IconButton(
                                    onClick = { onWhatsAppPerson(row, person.copy(mobile = effectiveMobile)) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp/শেয়ার", tint = EmeraldGrade, modifier = Modifier.size(19.dp))
                                }
                            } else if (directPhone.isNotBlank()) {
                                IconButton(
                                    onClick = { onCallPerson(directPhone) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "কল করুন", tint = EmeraldGrade, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerTableView(
    book: LedgerBook,
    rows: List<EvaluatedLedgerRow>,
    studentsById: Map<String, Student>,
    teachersById: Map<String, LinkedTeacherOption>,
    settings: Settings,
    onClickEntry: (EvaluatedLedgerRow) -> Unit
) {
    val fields = book.visibleFields
    val showBalance = book.balanceMode != LedgerBalanceMode.NONE
    val summary = remember(book, rows) { LedgerEngine.summarizeBook(book, rows) }
    val hScroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().horizontalScroll(hScroll).padding(horizontal = 14.dp, vertical = 6.dp)) {
        Row(
            modifier = Modifier.clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(TealPrimary).padding(vertical = 10.dp)
        ) {
            TableCell("ক্র.", 46.dp, Color.White, FontWeight.Bold, TextAlign.Center)
            fields.forEach { f ->
                val w = ledgerTableColumnWidth(f)
                TableCell(f.label, w, Color.White, FontWeight.Bold, ledgerFormattedAlign(f))
            }
            if (showBalance) {
                TableCell(if (book.balanceMode == LedgerBalanceMode.STOCK_FLOW) "চলমান স্টক" else "চলমান জের", 110.dp, Color.White, FontWeight.Bold, TextAlign.End)
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 88.dp)) {
            itemsIndexed(rows, key = { _, r -> r.entry.id }) { idx, row ->
                Row(
                    modifier = Modifier
                        .background(if (idx % 2 == 0) MaterialTheme.colorScheme.surface else SlateSurfaceVariant)
                        .clickable { onClickEntry(row) }
                        .padding(vertical = 10.dp)
                ) {
                    TableCell(LedgerEngine.toBnDigits((idx + 1).toString()), 46.dp, SlateMuted, FontWeight.Medium, TextAlign.Center)
                    fields.forEach { f ->
                        val w = ledgerTableColumnWidth(f)
                        val txt = LedgerEngine.formatCellDisplay(book, f, row, studentsById, settings, teachersById)
                        val numVal = if (f.type == LedgerFieldType.FORMULA) row.computedNumbers[f.id] ?: 0.0
                            else LedgerEngine.parseNumberDouble(row.entry.values[f.id])
                        val defaultClr = when (f.type) {
                            LedgerFieldType.INCOME -> EmeraldGrade
                            LedgerFieldType.EXPENSE -> RoseDanger
                            LedgerFieldType.FORMULA -> TealDark
                            else -> SlateText
                        }
                        val clr = ledgerFormattedColor(f, numVal, defaultColor = defaultClr)
                        val fw = when {
                            f.isBold -> FontWeight.Bold
                            f.type == LedgerFieldType.FORMULA -> FontWeight.SemiBold
                            else -> FontWeight.Normal
                        }
                        TableCell(txt, w, clr, fw, ledgerFormattedAlign(f))
                    }
                    if (showBalance) {
                        TableCell(LedgerEngine.formatMoneyBn(row.runningBalanceMinor, book.unitLabel), 110.dp, TealDark, FontWeight.Bold, TextAlign.End)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)).background(TealSoft).padding(vertical = 11.dp)
                ) {
                    TableCell("মোট", 46.dp, TealDark, FontWeight.Bold, TextAlign.Center)
                    fields.forEach { f ->
                        val w = ledgerTableColumnWidth(f)
                        val sumTxt = when (f.summaryMode) {
                            LedgerSummaryMode.SUM -> LedgerEngine.formatFieldNumberBn(f, summary.fieldTotals[f.id] ?: 0.0, book.unitLabel, forceMoney = f.isMoneyFormatted)
                            LedgerSummaryMode.AVG -> LedgerEngine.formatFieldNumberBn(f, summary.fieldAverages[f.id] ?: 0.0, book.unitLabel, forceMoney = f.isMoneyFormatted)
                            LedgerSummaryMode.COUNT_TRUE -> "${LedgerEngine.toBnDigits((summary.fieldTrueCounts[f.id] ?: 0).toString())}টি"
                            else -> ""
                        }
                        TableCell(sumTxt, w, TealDark, FontWeight.Bold, ledgerFormattedAlign(f))
                    }
                    if (showBalance) {
                        TableCell(LedgerEngine.formatMoneyBn(summary.closingBalanceMinor, book.unitLabel), 110.dp, TealDark, FontWeight.Bold, TextAlign.End)
                    }
                }
            }
        }
    }
}

private fun ledgerTableColumnWidth(f: LedgerFieldDef): Dp {
    if (f.widthHintDp > 0) return f.widthHintDp.coerceIn(72, 220).dp
    val isWide = f.type == LedgerFieldType.TEXT || f.type == LedgerFieldType.NOTES ||
        f.type == LedgerFieldType.STUDENT || f.type == LedgerFieldType.TEACHER || f.type == LedgerFieldType.STAFF
    return if (isWide) 156.dp else 108.dp
}

private fun ledgerFormattedAlign(f: LedgerFieldDef): TextAlign = when (f.textAlign) {
    "center" -> TextAlign.Center
    "end" -> TextAlign.End
    "start" -> TextAlign.Start
    else -> if (f.type.isNumericForFormula) TextAlign.End else TextAlign.Start
}

@Composable
private fun ledgerFormattedColor(f: LedgerFieldDef, numericValue: Double, defaultColor: Color): Color {
    if (f.highlightNegativeRed && numericValue < 0.0) return RoseDanger
    return when (f.colorTone) {
        "green" -> EmeraldGrade
        "red" -> RoseDanger
        "teal" -> TealDark
        "amber" -> AmberNotice
        "indigo" -> IndigoOffice
        else -> defaultColor
    }
}

@Composable
private fun TableCell(text: String, width: Dp, color: Color, weight: FontWeight, align: TextAlign) {
    Text(
        text = text,
        color = color,
        fontWeight = weight,
        fontSize = 12.sp,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(horizontal = 6.dp)
    )
}

@Composable
private fun LedgerSummaryBreakdownView(book: LedgerBook, summary: LedgerBookSummary) {
    val maxCatTotal = (summary.categoryBreakdown.maxOfOrNull { it.totalMinor } ?: 1L).coerceAtLeast(1L)
    val wordsMinor = when {
        book.balanceMode != LedgerBalanceMode.NONE -> summary.closingBalanceMinor
        summary.totalIncomeMinor > 0L -> summary.totalIncomeMinor
        summary.totalExpenseMinor > 0L -> summary.totalExpenseMinor
        else -> {
            val firstSum = book.visibleFields.firstOrNull { it.summaryMode == LedgerSummaryMode.SUM }
            if (firstSum != null) LedgerEngine.doubleToMinor(summary.fieldTotals[firstSum.id] ?: 0.0) else 0L
        }
    }
    val wordsTitle = when {
        book.balanceMode == LedgerBalanceMode.STOCK_FLOW -> "সমাপনী স্টক (কথায়)"
        book.balanceMode == LedgerBalanceMode.MONEY_FLOW -> "সমাপনী জের (কথায়)"
        summary.totalIncomeMinor > 0L -> "মোট জমা / আদায় (কথায়)"
        summary.totalExpenseMinor > 0L -> "মোট খরচ / বিল (কথায়)"
        else -> {
            val firstSum = book.visibleFields.firstOrNull { it.summaryMode == LedgerSummaryMode.SUM }
            "${firstSum?.label ?: "মোট"} (কথায়)"
        }
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = TealSoft,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(wordsTitle, fontSize = 12.sp, color = TealDark, fontWeight = FontWeight.SemiBold)
                    Text(
                        LedgerEngine.amountInWordsBn(wordsMinor, book.unitLabel),
                        fontSize = 15.sp,
                        color = TealDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("খাতভিত্তিক ব্রেকডাউন", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TealDark)
                    if (summary.categoryBreakdown.isEmpty()) {
                        Text("এখনো কোনো ডেটা নেই", fontSize = 12.5.sp, color = SlateMuted)
                    } else {
                        summary.categoryBreakdown.forEach { item ->
                            val frac = (item.totalMinor.toFloat() / maxCatTotal.toFloat()).coerceIn(0.03f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${item.category} (${LedgerEngine.toBnDigits(item.count.toString())})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                    Text(LedgerEngine.formatMoneyBn(item.totalMinor, book.unitLabel), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(999.dp)).background(SlateBg)) {
                                    Box(modifier = Modifier.fillMaxWidth(frac).height(9.dp).clip(RoundedCornerShape(999.dp)).background(TealPrimary))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val sumFields = book.visibleFields.filter { it.summaryMode != LedgerSummaryMode.NONE }
            if (sumFields.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("কলামভিত্তিক মোট হিসাব", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TealDark)
                        sumFields.forEach { f ->
                            Surface(color = SlateBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(f.label, fontSize = 13.sp, color = SlateText)
                                    val valStr = when (f.summaryMode) {
                                        LedgerSummaryMode.SUM -> LedgerEngine.formatFieldNumberBn(f, summary.fieldTotals[f.id] ?: 0.0, book.unitLabel, forceMoney = f.isMoneyFormatted)
                                        LedgerSummaryMode.AVG -> LedgerEngine.formatFieldNumberBn(f, summary.fieldAverages[f.id] ?: 0.0, book.unitLabel, forceMoney = f.isMoneyFormatted)
                                        LedgerSummaryMode.COUNT_TRUE -> "${LedgerEngine.toBnDigits((summary.fieldTrueCounts[f.id] ?: 0).toString())} টি"
                                        else -> "—"
                                    }
                                    Text(valStr, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
