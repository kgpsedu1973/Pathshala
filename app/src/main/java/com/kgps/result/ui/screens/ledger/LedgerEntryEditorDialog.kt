package com.kgps.result.ui.screens.ledger

import android.app.DatePickerDialog
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerEntry
import com.kgps.result.LedgerFieldType
import com.kgps.result.LedgerInstallment
import com.kgps.result.LedgerLineItem
import com.kgps.result.LedgerLocalStore
import com.kgps.result.LedgerTemplateKind
import com.kgps.result.LedgerTemplates
import com.kgps.result.LinkedTeacherOption
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeClassIds
import com.kgps.result.classNameBn
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import java.io.File
import java.util.Calendar

@Composable
private fun entryTonalFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SlateSurfaceVariant,
    unfocusedContainerColor = SlateSurfaceVariant,
    focusedBorderColor = TealPrimary,
    unfocusedBorderColor = Color.Transparent
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerEntryEditorDialog(
    book: LedgerBook,
    existingEntry: LedgerEntry?,
    students: List<Student>,
    settings: Settings,
    allTeachersAndStaff: List<LinkedTeacherOption>,
    onSave: (LedgerEntry) -> Unit,
    onDuplicate: ((LedgerEntry) -> Unit)? = null,
    onDelete: ((LedgerEntry) -> Unit)? = null,
    onAddCategory: (String) -> Unit = {},
    onOpenStaffDirectory: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val values = remember(book.id, existingEntry?.id) {
        mutableStateMapOf<String, String>().apply {
            if (existingEntry != null) putAll(existingEntry.values)
            else if (book.dateFieldId.isNotBlank()) put(book.dateFieldId, LedgerTemplates.todayIso())
        }
    }
    var receiptPaths by remember(book.id, existingEntry?.id) {
        mutableStateOf(existingEntry?.receiptPaths.orEmpty())
    }
    var installments by remember(book.id, existingEntry?.id) {
        mutableStateOf(existingEntry?.installments.orEmpty())
    }
    var lineItems by remember(book.id, existingEntry?.id) {
        mutableStateOf(existingEntry?.lineItems.orEmpty())
    }
    var lineItemLabelDraft by remember { mutableStateOf("") }
    var lineItemAmountDraft by remember { mutableStateOf("") }
    val numericTargetFields = remember(book.fields) {
        book.fields.filter { it.type.isMoneyLike || it.type == LedgerFieldType.NUMBER }
    }
    var lineItemTargetFieldId by remember(book.id) {
        mutableStateOf(
            book.expenseFieldId.takeIf { id -> numericTargetFields.any { it.id == id } }
                ?: book.incomeFieldId.takeIf { id -> numericTargetFields.any { it.id == id } }
                ?: numericTargetFields.firstOrNull()?.id.orEmpty()
        )
    }
    var showLineItemsSection by remember(book.id, existingEntry?.id) {
        mutableStateOf(book.templateKind == LedgerTemplateKind.ITEMIZED_TOTAL || !existingEntry?.lineItems.isNullOrEmpty())
    }
    var pendingCamFile by remember { mutableStateOf<File?>(null) }
    var previewPhotoPath by remember { mutableStateOf<String?>(null) }

    var showStudentPickerFor by remember { mutableStateOf<String?>(null) }
    var studentQuery by remember { mutableStateOf("") }
    var studentClassFilter by remember { mutableStateOf<Int?>(null) }

    var showPersonPickerFor by remember { mutableStateOf<String?>(null) }
    var personQuery by remember { mutableStateOf("") }
    var personTabFilter by remember { mutableStateOf(0) } // 0=সবাই, 1=শিক্ষক, 2=কর্মচারী/কর্মকর্তা

    var showQuickIns by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            LedgerLocalStore.saveReceiptImageFromUri(ctx, uri)?.let { path ->
                receiptPaths = receiptPaths + path
            }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val tmp = pendingCamFile
        if (ok && tmp != null && tmp.exists()) {
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", tmp)
            LedgerLocalStore.saveReceiptImageFromUri(ctx, uri)?.let { path ->
                receiptPaths = receiptPaths + path
            }
        }
        tmp?.let { runCatching { it.delete() } }
        pendingCamFile = null
    }

    val formulaPreviews = remember(values.toMap(), book.fields) {
        val vars = linkedMapOf<String, Double>()
        book.fields.forEach { f ->
            if (f.type != LedgerFieldType.FORMULA && f.type.isNumericForFormula) {
                vars[f.id] = if (f.type.isMoneyLike) {
                    LedgerEngine.minorToDouble(LedgerEngine.parseMoneyMinor(values[f.id]))
                } else {
                    LedgerEngine.parseNumberDouble(values[f.id])
                }
            }
        }
        val out = linkedMapOf<String, Double>()
        repeat(2) {
            book.fields.filter { it.type == LedgerFieldType.FORMULA }.forEach { ff ->
                val v = LedgerEngine.evaluateFormula(ff.formulaExpr, vars)
                out[ff.id] = v
                vars[ff.id] = v
            }
        }
        out
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .heightIn(max = 780.dp)
                .testTag("ledger_entry_editor_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (existingEntry == null) "নতুন এন্ট্রি যোগ করুন" else "এন্ট্রি সম্পাদনা",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = TealDark
                        )
                        Text(
                            book.title,
                            fontSize = 12.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (existingEntry != null && onDuplicate != null) {
                            IconButton(
                                onClick = {
                                    onDuplicate(
                                        LedgerEntry(
                                            values = values.toMap(),
                                            receiptPaths = emptyList(),
                                            installments = emptyList(),
                                            lineItems = lineItems
                                        )
                                    )
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "কপি করুন", tint = TealPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    book.visibleFields.forEach { field ->
                        when (field.type) {
                            LedgerFieldType.FORMULA -> {
                                val valNum = formulaPreviews[field.id] ?: 0.0
                                Surface(
                                    color = TealSoft,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Functions, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                            Text(
                                                "${field.label} (স্বয়ংক্রিয়)",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TealDark
                                            )
                                        }
                                        Text(
                                            LedgerEngine.formatFieldNumberBn(field, valNum, book.unitLabel, forceMoney = field.isMoneyFormatted),
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TealDark
                                        )
                                    }
                                }
                            }

                            LedgerFieldType.DATE -> {
                                OutlinedTextField(
                                    value = values[field.id].orEmpty(),
                                    onValueChange = { values[field.id] = it },
                                    label = { Text(field.label) },
                                    placeholder = { Text("YYYY-MM-DD") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = entryTonalFieldColors(),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                val cal = Calendar.getInstance()
                                                DatePickerDialog(
                                                    ctx,
                                                    { _, y, m, d -> values[field.id] = "%04d-%02d-%02d".format(y, m + 1, d) },
                                                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
                                                ).show()
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Icon(Icons.Rounded.CalendarMonth, contentDescription = "তারিখ নির্বাচন", tint = TealPrimary) }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            LedgerFieldType.CATEGORY -> {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    LedgerEditableDropdown(
                                        label = field.label,
                                        value = values[field.id].orEmpty(),
                                        options = book.categories,
                                        onValueChange = { values[field.id] = it },
                                        placeholder = "খাত বাছাই করুন বা লিখুন",
                                        modifier = Modifier.weight(1f)
                                    )
                                    val typedCat = values[field.id].orEmpty().trim()
                                    if (typedCat.isNotBlank() && typedCat !in book.categories) {
                                        Button(
                                            onClick = { onAddCategory(typedCat) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("সেভ", fontSize = 12.sp) }
                                    }
                                }
                            }

                            LedgerFieldType.BOOLEAN -> {
                                Surface(
                                    color = SlateBg,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(field.label, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = SlateText)
                                        Switch(
                                            checked = values[field.id] == "true",
                                            onCheckedChange = { values[field.id] = if (it) "true" else "false" }
                                        )
                                    }
                                }
                            }

                            LedgerFieldType.STUDENT -> {
                                val selectedSt = students.firstOrNull { it.id == values[field.id] }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        onClick = {
                                            studentQuery = ""
                                            showStudentPickerFor = if (showStudentPickerFor == field.id) null else field.id
                                        },
                                        color = SlateSurfaceVariant,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Person, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                                            Text(
                                                selectedSt?.let { "${it.name} · রোল ${LedgerEngine.toBnDigits(it.roll.toString())} (${classNameBn(it.cls, settings)})" }
                                                    ?: values[field.id]?.takeIf { it.isNotBlank() } ?: "${field.label} নির্বাচন করুন",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 13.5.sp,
                                                fontWeight = if (selectedSt != null) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (selectedSt != null) SlateText else SlateMuted,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (showStudentPickerFor == field.id) {
                                        val clsIds = remember(settings.customClasses) { activeClassIds(settings) }
                                        Surface(color = SlateBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = studentQuery,
                                                    onValueChange = { studentQuery = it },
                                                    placeholder = { Text("নাম, রোল, অভিভাবক বা মোবাইল…") },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(14.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        focusedBorderColor = TealPrimary,
                                                        unfocusedBorderColor = Color.Transparent
                                                    ),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                val classOptions = remember(clsIds, settings) { listOf<Int?>(null) + clsIds }
                                                LedgerSelectDropdown(
                                                    label = "শ্রেণি ফিল্টার",
                                                    options = classOptions,
                                                    selectedOption = studentClassFilter,
                                                    optionLabel = { cid -> if (cid == null) "সব শ্রেণি" else classNameBn(cid, settings) },
                                                    onSelect = { studentClassFilter = it },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                val matches = remember(students, studentQuery, studentClassFilter) {
                                                    val q = studentQuery.trim().lowercase()
                                                    val qd = LedgerEngine.normalizeDigits(q)
                                                    students.filter { st ->
                                                        (studentClassFilter == null || st.cls == studentClassFilter) && (
                                                            q.isBlank() || st.name.lowercase().contains(q) ||
                                                                st.guardian.lowercase().contains(q) ||
                                                                st.roll.toString().contains(qd) ||
                                                                st.mobile.contains(qd)
                                                            )
                                                    }.sortedWith(compareBy({ it.cls }, { it.roll })).take(15)
                                                }
                                                matches.forEach { st ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable { values[field.id] = st.id; showStudentPickerFor = null }
                                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column {
                                                            Text("${st.name} · রোল ${LedgerEngine.toBnDigits(st.roll.toString())}", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                                            Text(
                                                                listOfNotNull(classNameBn(st.cls, settings), st.guardian.takeIf { it.isNotBlank() }, st.mobile.takeIf { it.isNotBlank() }).joinToString(" · "),
                                                                fontSize = 11.5.sp, color = SlateMuted
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            LedgerFieldType.TEACHER, LedgerFieldType.STAFF -> {
                                val selectedTc = allTeachersAndStaff.firstOrNull { it.id == values[field.id] }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        onClick = {
                                            personQuery = ""
                                            personTabFilter = if (field.type == LedgerFieldType.STAFF) 2 else 0
                                            showPersonPickerFor = if (showPersonPickerFor == field.id) null else field.id
                                        },
                                        color = SlateSurfaceVariant,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Badge, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                                            Text(
                                                selectedTc?.let { "${it.name} (${it.designation})" }
                                                    ?: values[field.id]?.takeIf { it.isNotBlank() } ?: "${field.label} নির্বাচন বা লিখুন",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 13.5.sp,
                                                fontWeight = if (selectedTc != null || !values[field.id].isNullOrBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (selectedTc != null || !values[field.id].isNullOrBlank()) SlateText else SlateMuted,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (showPersonPickerFor == field.id) {
                                        Surface(color = SlateBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = personQuery,
                                                    onValueChange = { personQuery = it },
                                                    placeholder = { Text("খুঁজুন অথবা কাস্টম নাম লিখুন…") },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(14.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        focusedBorderColor = TealPrimary,
                                                        unfocusedBorderColor = Color.Transparent
                                                    ),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                val tabOpts = remember { listOf(0 to "সবাই", 1 to "শিক্ষক", 2 to "কর্মচারী/কর্মকর্তা") }
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    LedgerSelectDropdown(
                                                        label = "ধরন",
                                                        options = tabOpts,
                                                        selectedOption = tabOpts.firstOrNull { it.first == personTabFilter },
                                                        optionLabel = { it.second },
                                                        onSelect = { personTabFilter = it.first },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    OutlinedButton(
                                                        onClick = onOpenStaffDirectory,
                                                        shape = RoundedCornerShape(14.dp),
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Text("যোগ", fontSize = 12.sp)
                                                    }
                                                }
                                                if (personQuery.isNotBlank()) {
                                                    Surface(
                                                        color = TealSoft,
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                                            values[field.id] = personQuery.trim()
                                                            showPersonPickerFor = null
                                                        }
                                                    ) {
                                                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Text(
                                                                "কাস্টম নাম ব্যবহার করুন: \"${personQuery.trim()}\"",
                                                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TealDark
                                                            )
                                                        }
                                                    }
                                                }
                                                val matches = remember(allTeachersAndStaff, personQuery, personTabFilter) {
                                                    val q = personQuery.trim().lowercase()
                                                    allTeachersAndStaff.filter { p ->
                                                        val tabOk = when (personTabFilter) {
                                                            1 -> !p.isStaffOrOfficial
                                                            2 -> p.isStaffOrOfficial
                                                            else -> true
                                                        }
                                                        tabOk && (q.isBlank() || p.name.lowercase().contains(q) || p.designation.lowercase().contains(q) || p.mobile.contains(q))
                                                    }
                                                }
                                                matches.forEach { tc ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable { values[field.id] = tc.id; showPersonPickerFor = null }
                                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column {
                                                            Text(tc.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = SlateText)
                                                            Text(listOfNotNull(tc.designation, tc.mobile.takeIf { it.isNotBlank() }).joinToString(" · "), fontSize = 11.5.sp, color = SlateMuted)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            LedgerFieldType.NUMBER, LedgerFieldType.MONEY, LedgerFieldType.INCOME, LedgerFieldType.EXPENSE -> {
                                val raw = values[field.id].orEmpty()
                                val inlineRes = remember(raw) { LedgerEngine.tryEvaluateInlineCalc(raw) }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(
                                        value = raw,
                                        onValueChange = { values[field.id] = it },
                                        label = { Text(field.label) },
                                        placeholder = { Text("যেমন: 500+320 বা ০") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = entryTonalFieldColors(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (inlineRes != null) {
                                        Surface(
                                            color = TealSoft,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.clickable {
                                                values[field.id] = LedgerEngine.formatAmountRaw(LedgerEngine.doubleToMinor(inlineRes))
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Rounded.Calculate, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                                                Text(
                                                    "= ${LedgerEngine.formatNumberBn(inlineRes, isMoney = field.type.isMoneyLike, unitLabel = book.unitLabel)} (বসাতে ট্যাপ করুন)",
                                                    fontSize = 12.sp,
                                                    color = TealDark,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            LedgerFieldType.DROPDOWN -> {
                                LedgerEditableDropdown(
                                    label = field.label,
                                    value = values[field.id].orEmpty(),
                                    options = field.selectOptions,
                                    onValueChange = { values[field.id] = it },
                                    placeholder = "তালিকা থেকে বাছাই করুন বা লিখুন",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            LedgerFieldType.PHONE -> {
                                val phoneRaw = values[field.id].orEmpty()
                                OutlinedTextField(
                                    value = phoneRaw,
                                    onValueChange = { values[field.id] = it },
                                    label = { Text(field.label) },
                                    placeholder = { Text("01XXXXXXXXX") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = entryTonalFieldColors(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    trailingIcon = if (phoneRaw.isNotBlank()) {
                                        {
                                            IconButton(
                                                onClick = { openDialer(ctx, phoneRaw) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.Call, contentDescription = "কল করুন", tint = TealPrimary)
                                            }
                                        }
                                    } else null,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            LedgerFieldType.NOTES -> {
                                OutlinedTextField(
                                    value = values[field.id].orEmpty(),
                                    onValueChange = { values[field.id] = it },
                                    label = { Text(field.label) },
                                    minLines = 2,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = entryTonalFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            LedgerFieldType.TEXT -> {
                                OutlinedTextField(
                                    value = values[field.id].orEmpty(),
                                    onValueChange = { values[field.id] = it },
                                    label = { Text(field.label) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = entryTonalFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // ঐচ্ছিক ফর্দ / একাধিক আইটেম তালিকা (সব বইয়েই একই নিয়মে!)
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "আইটেম তালিকা / ফর্দ (${LedgerEngine.toBnDigits(lineItems.size.toString())})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = TealDark
                        )
                        TextButton(
                            onClick = { showLineItemsSection = !showLineItemsSection },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_toggle_line_items_btn")
                        ) {
                            Text(if (showLineItemsSection) "লুকান" else "+ যোগ করুন", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (showLineItemsSection) {
                        val lineTotalMinor = lineItems.sumOf { it.effectiveAmountMinor }
                        Surface(
                            color = SlateBg,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = lineItemLabelDraft,
                                        onValueChange = { lineItemLabelDraft = it },
                                        placeholder = { Text("আইটেম/বিবরণ", fontSize = 12.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                            focusedBorderColor = TealPrimary,
                                            unfocusedBorderColor = Color.Transparent
                                        ),
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    OutlinedTextField(
                                        value = lineItemAmountDraft,
                                        onValueChange = { lineItemAmountDraft = it },
                                        placeholder = { Text("মান / 5*40", fontSize = 12.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                            focusedBorderColor = TealPrimary,
                                            unfocusedBorderColor = Color.Transparent
                                        ),
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    Button(
                                        onClick = {
                                            val amt = LedgerEngine.parseMoneyMinor(lineItemAmountDraft)
                                            val lbl = lineItemLabelDraft.trim().ifBlank { "আইটেম ${LedgerEngine.toBnDigits((lineItems.size + 1).toString())}" }
                                            if (amt != 0L) {
                                                val nextItems = lineItems + LedgerLineItem(label = lbl, amountMinor = amt)
                                                lineItems = nextItems
                                                if (lineItemTargetFieldId.isNotBlank() && book.templateKind == LedgerTemplateKind.ITEMIZED_TOTAL) {
                                                    values[lineItemTargetFieldId] = LedgerEngine.formatAmountRaw(nextItems.sumOf { it.effectiveAmountMinor })
                                                }
                                                lineItemLabelDraft = ""
                                                lineItemAmountDraft = ""
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("ledger_add_line_item_btn")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "যোগ করুন", modifier = Modifier.size(18.dp))
                                    }
                                }
                                lineItems.forEachIndexed { idx, li ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${LedgerEngine.toBnDigits((idx + 1).toString())}. ${li.label}",
                                            fontSize = 13.sp,
                                            color = SlateText,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            LedgerEngine.formatMoneyBn(li.effectiveAmountMinor, book.unitLabel),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TealDark
                                        )
                                        IconButton(
                                            onClick = {
                                                val nextItems = lineItems.filterNot { it.id == li.id }
                                                lineItems = nextItems
                                                if (lineItemTargetFieldId.isNotBlank() && book.templateKind == LedgerTemplateKind.ITEMIZED_TOTAL) {
                                                    values[lineItemTargetFieldId] = LedgerEngine.formatAmountRaw(nextItems.sumOf { it.effectiveAmountMinor })
                                                }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                if (lineItems.isNotEmpty()) {
                                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("মোট হিসাব", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TealDark)
                                        Text(
                                            LedgerEngine.formatMoneyBn(lineTotalMinor, book.unitLabel),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            color = TealDark
                                        )
                                    }
                                    Text(
                                        LedgerEngine.amountInWordsBn(lineTotalMinor, book.unitLabel),
                                        fontSize = 11.5.sp,
                                        color = SlateMuted
                                    )
                                    if (numericTargetFields.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (numericTargetFields.size > 1) {
                                                LedgerSelectDropdown(
                                                    label = "কোন কলামে বসবে",
                                                    options = numericTargetFields,
                                                    selectedOption = numericTargetFields.firstOrNull { it.id == lineItemTargetFieldId },
                                                    optionLabel = { it.label },
                                                    onSelect = { lineItemTargetFieldId = it.id },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    if (lineItemTargetFieldId.isNotBlank()) {
                                                        values[lineItemTargetFieldId] = LedgerEngine.formatAmountRaw(lineTotalMinor)
                                                    }
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("মোট বসান", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // কিস্তি / পেমেন্ট ইতিহাস
                    if (book.incomeFieldId.isNotBlank() || book.dueFormulaFieldId.isNotBlank()) {
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "কিস্তি / জমা ইতিহাস (${LedgerEngine.toBnDigits(installments.size.toString())})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = TealDark
                            )
                            TextButton(onClick = { showQuickIns = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("কিস্তি যোগ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        installments.forEach { ins ->
                            Surface(color = SlateBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${LedgerEngine.toBnDigits(ins.date)} · ${LedgerEngine.formatMoneyBn(ins.amountMinor, book.unitLabel)}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = SlateText)
                                        Text(listOfNotNull(ins.method, ins.note.takeIf { it.isNotBlank() }).joinToString(" · "), fontSize = 11.5.sp, color = SlateMuted)
                                    }
                                    IconButton(
                                        onClick = {
                                            installments = installments.filterNot { it.id == ins.id }
                                            if (book.incomeFieldId.isNotBlank()) {
                                                values[book.incomeFieldId] = LedgerEngine.formatAmountRaw(installments.sumOf { it.amountMinor })
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }

                    // রসিদ / ভাউচার ছবি সংযুক্তি
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "রসিদ / ভাউচার ছবি (${LedgerEngine.toBnDigits(receiptPaths.size.toString())})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = TealDark
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = {
                                    val tmp = LedgerLocalStore.createCameraReceiptTempFile(ctx)
                                    pendingCamFile = tmp
                                    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", tmp)
                                    cameraLauncher.launch(uri)
                                },
                                color = TealSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_receipt_camera_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "ক্যামেরা", tint = TealPrimary, modifier = Modifier.padding(10.dp).size(20.dp))
                            }
                            Surface(
                                onClick = {
                                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                color = TealSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_receipt_gallery_btn")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = "গ্যালারি", tint = TealPrimary, modifier = Modifier.padding(10.dp).size(20.dp))
                            }
                        }
                    }
                    if (receiptPaths.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(receiptPaths) { path ->
                                val bmp = remember(path) { runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
                                Box(modifier = Modifier.size(76.dp)) {
                                    if (bmp != null && !bmp.isRecycled) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "রসিদের ছবি",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).clickable { previewPhotoPath = path }
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .minimumInteractiveComponentSize()
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .clickable {
                                                receiptPaths = receiptPaths.filterNot { it == path }
                                                LedgerLocalStore.deleteReceiptFile(path)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "ছবি সরান", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    errorMsg?.let { Text(it, color = RoseDanger, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (existingEntry != null && onDelete != null) {
                        Surface(
                            onClick = { onDelete(existingEntry) },
                            color = RoseDanger.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.size(48.dp).testTag("ledger_delete_entry_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = RoseDanger, modifier = Modifier.padding(12.dp))
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("বাতিল") }
                    Button(
                        onClick = {
                            val missing = book.visibleFields.firstOrNull {
                                it.required && it.type != LedgerFieldType.FORMULA && values[it.id].isNullOrBlank()
                            }
                            if (missing != null) {
                                errorMsg = "অনুগ্রহ করে '${missing.label}' পূরণ করুন"
                                return@Button
                            }
                            val normalizedVals = values.toMutableMap()
                            book.fields.forEach { f ->
                                if (f.type.isMoneyLike || f.type == LedgerFieldType.NUMBER) {
                                    val calc = LedgerEngine.tryEvaluateInlineCalc(normalizedVals[f.id].orEmpty())
                                    if (calc != null) {
                                        normalizedVals[f.id] = LedgerEngine.formatAmountRaw(LedgerEngine.doubleToMinor(calc))
                                    }
                                }
                            }
                            onSave(
                                LedgerEntry(
                                    id = existingEntry?.id ?: LedgerEntry().id,
                                    values = normalizedVals,
                                    receiptPaths = receiptPaths,
                                    installments = installments,
                                    lineItems = lineItems,
                                    createdAtMs = existingEntry?.createdAtMs ?: System.currentTimeMillis(),
                                    updatedAtMs = System.currentTimeMillis()
                                )
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1.35f).heightIn(min = 48.dp).testTag("ledger_save_entry_btn")
                    ) { Text(if (existingEntry == null) "সংরক্ষণ" else "আপডেট", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }

    if (showQuickIns) {
        LedgerQuickPaymentDialog(
            personName = book.title,
            dueMinor = 0L,
            unitLabel = book.unitLabel,
            onConfirmPayment = { ins ->
                installments = installments + ins
                if (book.incomeFieldId.isNotBlank()) {
                    val cur = LedgerEngine.parseMoneyMinor(values[book.incomeFieldId])
                    val nextTotal = if (installments.size == 1 && cur > 0L) cur + ins.amountMinor else installments.sumOf { it.amountMinor }
                    values[book.incomeFieldId] = LedgerEngine.formatAmountRaw(nextTotal)
                }
                showQuickIns = false
            },
            onDismiss = { showQuickIns = false }
        )
    }

    previewPhotoPath?.let { path ->
        val bmp = remember(path) { runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
        Dialog(onDismissRequest = { previewPhotoPath = null }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (bmp != null && !bmp.isRecycled) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "রসিদের বড় ছবি", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp))
                    }
                    OutlinedButton(onClick = { previewPhotoPath = null }, shape = RoundedCornerShape(14.dp), modifier = Modifier.padding(top = 10.dp).heightIn(min = 48.dp)) { Text("বন্ধ করুন") }
                }
            }
        }
    }
}
