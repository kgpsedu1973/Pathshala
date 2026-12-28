package com.kgps.result.ui.screens.ledger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.LedgerBalanceMode
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerFieldDef
import com.kgps.result.LedgerFieldType
import com.kgps.result.LedgerStaffMember
import com.kgps.result.LedgerSummaryMode
import com.kgps.result.LedgerTemplateKind
import com.kgps.result.LedgerTemplates
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

private val LEDGER_UNIT_PRESETS = listOf("৳", "টি", "কেজি", "লিটার", "জন", "দিন", "প্যাকেট")

@Composable
private fun ledgerTonalFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SlateSurfaceVariant,
    unfocusedContainerColor = SlateSurfaceVariant,
    focusedBorderColor = TealPrimary,
    unfocusedBorderColor = Color.Transparent
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerTemplatePickerDialog(
    defaultYear: String,
    onCreate: (LedgerBook) -> Unit,
    onDismiss: () -> Unit,
    onOpenAiBuilder: (() -> Unit)? = null
) {
    var selectedKind by remember { mutableStateOf(LedgerTemplateKind.CUSTOM_BLANK) }
    var customTitle by remember { mutableStateOf(LedgerTemplateKind.CUSTOM_BLANK.titleBn) }
    var openingText by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf("৳") }
    var academicYear by remember { mutableStateOf(defaultYear.ifBlank { "২০২৬" }) }

    val universalKinds = remember { LedgerTemplateKind.entries.filter { !it.isSchoolPreset } }
    val schoolKinds = remember { LedgerTemplateKind.entries.filter { it.isSchoolPreset } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .heightIn(max = 760.dp)
                .testTag("ledger_template_picker_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("নতুন হিসাব-বই তৈরি করুন", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TealDark)
                        Text(
                            "সব প্রিসেট একই সহজ নিয়মে চলে — পরে যেকোনো কলাম বদলাতে পারবেন",
                            fontSize = 12.sp,
                            color = SlateMuted
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onOpenAiBuilder != null) {
                        Surface(
                            onClick = onOpenAiBuilder,
                            color = TealSoft,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().testTag("ledger_template_picker_ai_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(color = TealPrimary, shape = RoundedCornerShape(13.dp), modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.padding(9.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("AI চ্যাট বা ছবি দিয়ে খাতা বানান", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = TealDark)
                                    Text("লিখে বলুন বা খাতার ছবি দিন — কলাম ও সূত্র নিজেই তৈরি হবে", fontSize = 11.5.sp, color = SlateMuted)
                                }
                            }
                        }
                    }

                    Text(
                        "যেকোনো হিসাব (সার্বজনীন)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    universalKinds.forEach { kind ->
                        PresetPickerCard(
                            kind = kind,
                            selected = selectedKind == kind,
                            onSelect = {
                                selectedKind = kind
                                customTitle = kind.titleBn
                                unitLabel = if (kind == LedgerTemplateKind.INVENTORY_STOCK) "টি" else "৳"
                            }
                        )
                    }

                    Text(
                        "স্কুল কেন্দ্রিক প্রিসেট",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    schoolKinds.forEach { kind ->
                        PresetPickerCard(
                            kind = kind,
                            selected = selectedKind == kind,
                            onSelect = {
                                selectedKind = kind
                                customTitle = kind.titleBn
                                unitLabel = if (kind == LedgerTemplateKind.INVENTORY_STOCK) "টি" else "৳"
                            }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = SlateOutline.copy(alpha = 0.5f))

                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("হিসাব-বইয়ের নাম") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = ledgerTonalFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("ledger_new_book_title_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = openingText,
                            onValueChange = { openingText = it },
                            label = { Text("প্রারম্ভিক জের ($unitLabel)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = ledgerTonalFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = academicYear,
                            onValueChange = { academicYear = it.take(10) },
                            label = { Text("বছর") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = ledgerTonalFieldColors(),
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("একক বেছে নিন (বা নিচে লিখুন)", fontSize = 11.5.sp, color = SlateMuted, fontWeight = FontWeight.Medium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            LEDGER_UNIT_PRESETS.forEach { preset ->
                                FilterChip(
                                    selected = unitLabel == preset,
                                    onClick = { unitLabel = preset },
                                    label = { Text(preset, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("বাতিল") }
                    Button(
                        onClick = {
                            onCreate(
                                LedgerTemplates.createBookFromTemplate(
                                    kind = selectedKind,
                                    customTitle = customTitle,
                                    academicYear = academicYear.ifBlank { defaultYear.ifBlank { "২০২৬" } },
                                    openingBalanceMinor = LedgerEngine.parseMoneyMinor(openingText),
                                    unitLabelOverride = unitLabel
                                )
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1.35f).heightIn(min = 48.dp).testTag("ledger_create_book_confirm_btn")
                    ) { Text("বই তৈরি করুন", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun PresetPickerCard(
    kind: LedgerTemplateKind,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val palette = ledgerAccentFor(kind.accentKey)
    Surface(
        onClick = onSelect,
        color = if (selected) palette.softBg else SlateBg,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("ledger_template_${kind.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = if (selected) MaterialTheme.colorScheme.surface else palette.softBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = ledgerIconFor(kind),
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(kind.titleBn, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = SlateText)
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.surface.copy(alpha = 0.85f) else palette.softBg,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            kind.badgeBn,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(kind.subtitleBn, fontSize = 12.sp, color = SlateMuted, lineHeight = 16.sp)
            }
            if (selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "নির্বাচিত",
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerColumnsEditorDialog(
    book: LedgerBook,
    onSaveBook: (LedgerBook) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(book.title) }
    var openingText by remember { mutableStateOf(if (book.openingBalanceMinor == 0L) "" else LedgerEngine.formatAmountRaw(book.openingBalanceMinor)) }
    var unitLabel by remember { mutableStateOf(book.unitLabel) }
    var balanceMode by remember { mutableStateOf(book.balanceMode) }
    var fields by remember { mutableStateOf(book.fields) }
    var categories by remember { mutableStateOf(book.categories) }
    var newCategory by remember { mutableStateOf("") }

    var editingFieldId by remember { mutableStateOf<String?>(null) } // "__NEW__" for adding
    var fieldLabelDraft by remember { mutableStateOf("") }
    var fieldTypeDraft by remember { mutableStateOf(LedgerFieldType.NUMBER) }
    var fieldFormulaDraft by remember { mutableStateOf("") }
    var fieldMoneyFmtDraft by remember { mutableStateOf(true) }
    var fieldSuffixDraft by remember { mutableStateOf("") }
    var fieldSummaryDraft by remember { mutableStateOf(LedgerSummaryMode.SUM) }
    var useAdvancedFormula by remember { mutableStateOf(false) }
    var showFormattingSection by remember { mutableStateOf(false) }
    var fieldSelectOptionsDraft by remember { mutableStateOf(emptyList<String>()) }
    var newSelectOptionText by remember { mutableStateOf("") }
    var fieldPrefixDraft by remember { mutableStateOf("") }
    var fieldDecimalDraft by remember { mutableStateOf(-1) }
    var fieldThousandsDraft by remember { mutableStateOf(true) }
    var fieldAlignDraft by remember { mutableStateOf("") }
    var fieldToneDraft by remember { mutableStateOf("") }
    var fieldBoldDraft by remember { mutableStateOf(false) }
    var fieldNegRedDraft by remember { mutableStateOf(false) }
    var fieldWidthHintDraft by remember { mutableStateOf(0) }
    var fieldShowInCardDraft by remember { mutableStateOf(true) }

    var quickFormulaKind by remember { mutableStateOf(LedgerTemplates.QuickFormulaKind.MULTIPLY) }
    var qfFieldA by remember { mutableStateOf("") }
    var qfFieldB by remember { mutableStateOf("") }
    var qfFieldC by remember { mutableStateOf("") }
    var formulaError by remember { mutableStateOf<String?>(null) }

    val numericCandidates = remember(fields, editingFieldId) {
        fields.filter { it.type.isNumericForFormula && it.id != editingFieldId }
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
                .testTag("ledger_columns_editor_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("কলাম, হিসাব ও বই সেটিংস", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TealDark)
                        Text("নিজের মতো কলাম যোগ, নাম/ফর্মুলা বদল বা খাত সাজান", fontSize = 12.sp, color = SlateMuted)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("বইয়ের নাম") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = ledgerTonalFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = openingText,
                            onValueChange = { openingText = it },
                            label = { Text("প্রারম্ভিক জের ($unitLabel)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = ledgerTonalFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = unitLabel,
                            onValueChange = { unitLabel = it.take(8) },
                            label = { Text("একক") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = ledgerTonalFieldColors(),
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LEDGER_UNIT_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = unitLabel == preset,
                                onClick = { unitLabel = preset },
                                label = { Text(preset, fontSize = 11.5.sp) }
                            )
                        }
                    }

                    LedgerSelectDropdown(
                        label = "চলমান জের মোড",
                        options = LedgerBalanceMode.entries,
                        selectedOption = balanceMode,
                        optionLabel = { it.labelBn },
                        onSelect = { balanceMode = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "কলামসমূহ (${LedgerEngine.toBnDigits(fields.size.toString())})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TealDark
                        )
                        Button(
                            onClick = {
                                editingFieldId = "__NEW__"
                                fieldLabelDraft = ""
                                fieldTypeDraft = LedgerFieldType.NUMBER
                                fieldFormulaDraft = ""
                                fieldMoneyFmtDraft = true
                                fieldSuffixDraft = ""
                                fieldSummaryDraft = LedgerSummaryMode.SUM
                                useAdvancedFormula = false
                                showFormattingSection = false
                                fieldSelectOptionsDraft = emptyList()
                                newSelectOptionText = ""
                                fieldPrefixDraft = ""
                                fieldDecimalDraft = -1
                                fieldThousandsDraft = true
                                fieldAlignDraft = ""
                                fieldToneDraft = ""
                                fieldBoldDraft = false
                                fieldNegRedDraft = false
                                fieldWidthHintDraft = 0
                                fieldShowInCardDraft = true
                                quickFormulaKind = LedgerTemplates.QuickFormulaKind.MULTIPLY
                                qfFieldA = numericCandidates.getOrNull(0)?.id.orEmpty()
                                qfFieldB = numericCandidates.getOrNull(1)?.id.orEmpty()
                                qfFieldC = numericCandidates.getOrNull(2)?.id.orEmpty()
                                formulaError = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ledger_add_column_toggle_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("নতুন কলাম", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (editingFieldId != null) {
                        val isNew = editingFieldId == "__NEW__"
                        Surface(
                            color = TealSoft,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (isNew) "নতুন কলাম যোগ করুন" else "কলাম সম্পাদনা",
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark,
                                        fontSize = 14.sp
                                    )
                                    IconButton(
                                        onClick = { editingFieldId = null },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", modifier = Modifier.size(18.dp))
                                    }
                                }
                                OutlinedTextField(
                                    value = fieldLabelDraft,
                                    onValueChange = { fieldLabelDraft = it },
                                    label = { Text("কলামের নাম") },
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
                                if (isNew) {
                                    LedgerSelectDropdown(
                                        label = "কলামের ধরন",
                                        options = LedgerFieldType.entries,
                                        selectedOption = fieldTypeDraft,
                                        optionLabel = { it.labelBn },
                                        supportingText = { it.hintBn },
                                        onSelect = { t ->
                                            fieldTypeDraft = t
                                            fieldSummaryDraft = when (t) {
                                                LedgerFieldType.NUMBER, LedgerFieldType.MONEY, LedgerFieldType.INCOME, LedgerFieldType.EXPENSE, LedgerFieldType.FORMULA -> LedgerSummaryMode.SUM
                                                LedgerFieldType.BOOLEAN -> LedgerSummaryMode.COUNT_TRUE
                                                else -> LedgerSummaryMode.NONE
                                            }
                                            if (t == LedgerFieldType.FORMULA && qfFieldA.isBlank()) {
                                                qfFieldA = numericCandidates.getOrNull(0)?.id.orEmpty()
                                                qfFieldB = numericCandidates.getOrNull(1)?.id.orEmpty()
                                                qfFieldC = numericCandidates.getOrNull(2)?.id.orEmpty()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (fieldTypeDraft == LedgerFieldType.FORMULA) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            if (useAdvancedFormula) "উন্নত ফর্মুলা মোড" else "সহজ হিসাব বানান",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark
                                        )
                                        TextButton(
                                            onClick = { useAdvancedFormula = !useAdvancedFormula },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text(if (useAdvancedFormula) "সহজ মোড" else "উন্নত মোড", fontSize = 12.sp)
                                        }
                                    }

                                    if (!useAdvancedFormula && numericCandidates.size >= 2) {
                                        LedgerSelectDropdown(
                                            label = "কীভাবে হিসাব হবে",
                                            options = LedgerTemplates.QuickFormulaKind.entries,
                                            selectedOption = quickFormulaKind,
                                            optionLabel = { it.labelBn },
                                            supportingText = { it.descBn },
                                            onSelect = { kind ->
                                                quickFormulaKind = kind
                                                fieldMoneyFmtDraft = kind != LedgerTemplates.QuickFormulaKind.PERCENT
                                                fieldSuffixDraft = if (kind == LedgerTemplates.QuickFormulaKind.PERCENT) "%" else ""
                                                if (qfFieldA.isNotBlank() && qfFieldB.isNotBlank() && (!kind.needsThreeFields || qfFieldC.isNotBlank())) {
                                                    fieldFormulaDraft = LedgerTemplates.buildQuickFormula(kind, qfFieldA, qfFieldB, qfFieldC)
                                                    formulaError = null
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            LedgerSelectDropdown(
                                                label = "কলাম A",
                                                options = numericCandidates,
                                                selectedOption = numericCandidates.firstOrNull { it.id == qfFieldA },
                                                optionLabel = { it.label },
                                                onSelect = { f ->
                                                    qfFieldA = f.id
                                                    if (qfFieldB.isNotBlank() && (!quickFormulaKind.needsThreeFields || qfFieldC.isNotBlank())) {
                                                        fieldFormulaDraft = LedgerTemplates.buildQuickFormula(quickFormulaKind, qfFieldA, qfFieldB, qfFieldC)
                                                        formulaError = null
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            LedgerSelectDropdown(
                                                label = "কলাম B",
                                                options = numericCandidates,
                                                selectedOption = numericCandidates.firstOrNull { it.id == qfFieldB },
                                                optionLabel = { it.label },
                                                onSelect = { f ->
                                                    qfFieldB = f.id
                                                    if (qfFieldA.isNotBlank() && (!quickFormulaKind.needsThreeFields || qfFieldC.isNotBlank())) {
                                                        fieldFormulaDraft = LedgerTemplates.buildQuickFormula(quickFormulaKind, qfFieldA, qfFieldB, qfFieldC)
                                                        formulaError = null
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (quickFormulaKind.needsThreeFields) {
                                            LedgerSelectDropdown(
                                                label = "কলাম C",
                                                options = numericCandidates,
                                                selectedOption = numericCandidates.firstOrNull { it.id == qfFieldC },
                                                optionLabel = { it.label },
                                                onSelect = { f ->
                                                    qfFieldC = f.id
                                                    if (qfFieldA.isNotBlank() && qfFieldB.isNotBlank()) {
                                                        fieldFormulaDraft = LedgerTemplates.buildQuickFormula(quickFormulaKind, qfFieldA, qfFieldB, qfFieldC)
                                                        formulaError = null
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (fieldFormulaDraft.isNotBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    "তৈরি সূত্র: $fieldFormulaDraft",
                                                    fontSize = 11.5.sp,
                                                    color = TealDark,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        if (!useAdvancedFormula && numericCandidates.size < 2) {
                                            Text(
                                                "সহজ হিসাবের জন্য আগে অন্তত ২টি সংখ্যা/টাকার কলাম যোগ করুন।",
                                                fontSize = 11.5.sp,
                                                color = SlateMuted
                                            )
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            numericCandidates.forEach { rf ->
                                                FilterChip(
                                                    selected = false,
                                                    onClick = { fieldFormulaDraft += "{${rf.id}}" },
                                                    label = { Text(rf.label, fontSize = 11.sp) }
                                                )
                                            }
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            listOf("+", "-", "*", "/", "(", ")", "max(", "min(", "round(").forEach { op ->
                                                FilterChip(
                                                    selected = false,
                                                    onClick = { fieldFormulaDraft += if (op.endsWith("(")) op else " $op " },
                                                    label = { Text(op, fontWeight = FontWeight.Bold, fontSize = 11.5.sp) }
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = fieldFormulaDraft,
                                            onValueChange = { fieldFormulaDraft = it; formulaError = null },
                                            label = { Text("ফর্মুলা এক্সপ্রেশন") },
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
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("টাকা / একক হিসেবে দেখাবে", fontSize = 12.5.sp, color = SlateText)
                                        Switch(checked = fieldMoneyFmtDraft, onCheckedChange = { fieldMoneyFmtDraft = it })
                                    }
                                }
                                LedgerSelectDropdown(
                                    label = "নিচের মোট সারিতে",
                                    options = LedgerSummaryMode.entries,
                                    selectedOption = fieldSummaryDraft,
                                    optionLabel = { it.labelBn },
                                    onSelect = { fieldSummaryDraft = it },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // কাস্টম তালিকা অপশন (DROPDOWN টাইপের জন্য)
                                if (fieldTypeDraft == LedgerFieldType.DROPDOWN) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("ড্রপডাউন অপশন তালিকা", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TealDark)
                                            if (fieldSelectOptionsDraft.isNotEmpty()) {
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    fieldSelectOptionsDraft.forEach { opt ->
                                                        FilterChip(
                                                            selected = true,
                                                            onClick = { fieldSelectOptionsDraft = fieldSelectOptionsDraft.filterNot { it == opt } },
                                                            label = { Text("$opt ×", fontSize = 11.sp) }
                                                        )
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedTextField(
                                                    value = newSelectOptionText,
                                                    onValueChange = { newSelectOptionText = it },
                                                    placeholder = { Text("যেমন: নগদ / বিকাশ") },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ledgerTonalFieldColors(),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Button(
                                                    onClick = {
                                                        val clean = newSelectOptionText.trim()
                                                        if (clean.isNotBlank() && clean !in fieldSelectOptionsDraft) {
                                                            fieldSelectOptionsDraft = fieldSelectOptionsDraft + clean
                                                            newSelectOptionText = ""
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) { Text("যোগ", fontSize = 12.sp) }
                                            }
                                        }
                                    }
                                }

                                // কলাপসিবল ফরম্যাটিং ও প্রদর্শনী সেটিংস
                                Surface(
                                    onClick = { showFormattingSection = !showFormattingSection },
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("ফরম্যাটিং ও ছক প্রদর্শনী (ঐচ্ছিক)", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark)
                                        Icon(
                                            if (showFormattingSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = TealDark
                                        )
                                    }
                                }

                                if (showFormattingSection) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (fieldTypeDraft.isNumericForFormula) {
                                                val decOpts = listOf(-1 to "স্বয়ংক্রিয়", 0 to "০ দশমিক", 1 to "১ দশমিক", 2 to "২ দশমিক")
                                                LedgerSelectDropdown(
                                                    label = "দশমিক ঘর",
                                                    options = decOpts,
                                                    selectedOption = decOpts.firstOrNull { it.first == fieldDecimalDraft },
                                                    optionLabel = { it.second },
                                                    onSelect = { fieldDecimalDraft = it.first },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedTextField(
                                                        value = fieldPrefixDraft,
                                                        onValueChange = { fieldPrefixDraft = it.take(6) },
                                                        label = { Text("আগের চিহ্ন (৳)") },
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(12.dp),
                                                        colors = ledgerTonalFieldColors(),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    OutlinedTextField(
                                                        value = fieldSuffixDraft,
                                                        onValueChange = { fieldSuffixDraft = it.take(8) },
                                                        label = { Text("শেষের চিহ্ন (%)") },
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(12.dp),
                                                        colors = ledgerTonalFieldColors(),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("হাজার কমা বিভাজক (১,০০০)", fontSize = 12.sp, color = SlateText)
                                                    Switch(checked = fieldThousandsDraft, onCheckedChange = { fieldThousandsDraft = it })
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("ঋণাত্মক মান লাল রঙে দেখাবে", fontSize = 12.sp, color = SlateText)
                                                    Switch(checked = fieldNegRedDraft, onCheckedChange = { fieldNegRedDraft = it })
                                                }
                                            }
                                            val alignOpts = listOf("" to "স্বয়ংক্রিয়", "start" to "বামে", "center" to "মাঝে", "end" to "ডানে")
                                            val toneOpts = listOf("" to "স্বয়ংক্রিয়", "green" to "সবুজ", "red" to "লাল", "teal" to "টিল", "amber" to "অ্যাম্বার", "indigo" to "ইন্ডিগো")
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                LedgerSelectDropdown(
                                                    label = "অ্যালাইনমেন্ট",
                                                    options = alignOpts,
                                                    selectedOption = alignOpts.firstOrNull { it.first == fieldAlignDraft },
                                                    optionLabel = { it.second },
                                                    onSelect = { fieldAlignDraft = it.first },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                LedgerSelectDropdown(
                                                    label = "রঙ",
                                                    options = toneOpts,
                                                    selectedOption = toneOpts.firstOrNull { it.first == fieldToneDraft },
                                                    optionLabel = { it.second },
                                                    onSelect = { fieldToneDraft = it.first },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            val widthOpts = listOf(0 to "স্বয়ংক্রিয়", 86 to "সরু", 132 to "মাঝারি", 184 to "চওড়া")
                                            LedgerSelectDropdown(
                                                label = "ছকে কলামের প্রস্থ",
                                                options = widthOpts,
                                                selectedOption = widthOpts.firstOrNull { it.first == fieldWidthHintDraft } ?: widthOpts.first(),
                                                optionLabel = { it.second },
                                                onSelect = { fieldWidthHintDraft = it.first },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("গাঢ় লেখা (Bold)", fontSize = 12.sp, color = SlateText)
                                                Switch(checked = fieldBoldDraft, onCheckedChange = { fieldBoldDraft = it })
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("কার্ড ভিউতে দেখাবে", fontSize = 12.sp, color = SlateText)
                                                Switch(checked = fieldShowInCardDraft, onCheckedChange = { fieldShowInCardDraft = it })
                                            }
                                        }
                                    }
                                }

                                formulaError?.let { Text(it, color = RoseDanger, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                                Button(
                                    onClick = {
                                        val lbl = fieldLabelDraft.trim()
                                        if (lbl.isBlank()) return@Button
                                        val validIds = fields.map { it.id }.filter { it != editingFieldId }.toSet()
                                        if (fieldTypeDraft == LedgerFieldType.FORMULA) {
                                            val candidateExpr = if (!useAdvancedFormula && fieldFormulaDraft.isBlank() && qfFieldA.isNotBlank() && qfFieldB.isNotBlank()) {
                                                LedgerTemplates.buildQuickFormula(quickFormulaKind, qfFieldA, qfFieldB, qfFieldC)
                                            } else {
                                                fieldFormulaDraft
                                            }
                                            if (candidateExpr.isBlank()) {
                                                formulaError = "অনুগ্রহ করে ফর্মুলা নির্বাচন করুন"
                                                return@Button
                                            }
                                            val err = LedgerEngine.validateFormula(candidateExpr, validIds)
                                            if (err != null) {
                                                formulaError = err
                                                return@Button
                                            }
                                            fieldFormulaDraft = candidateExpr
                                        }
                                        fields = if (isNew) {
                                            val fId = "c_${System.currentTimeMillis().toString(36).takeLast(5)}_${fields.size}"
                                            fields + LedgerFieldDef(
                                                id = fId,
                                                label = lbl,
                                                type = fieldTypeDraft,
                                                formulaExpr = if (fieldTypeDraft == LedgerFieldType.FORMULA) fieldFormulaDraft.trim() else "",
                                                summaryMode = fieldSummaryDraft,
                                                isMoneyFormatted = fieldTypeDraft.isMoneyLike || (fieldTypeDraft == LedgerFieldType.FORMULA && fieldMoneyFmtDraft),
                                                suffix = fieldSuffixDraft.trim(),
                                                showInCard = fieldShowInCardDraft,
                                                selectOptions = if (fieldTypeDraft == LedgerFieldType.DROPDOWN) fieldSelectOptionsDraft else emptyList(),
                                                decimalPlaces = fieldDecimalDraft,
                                                showThousandsSeparator = fieldThousandsDraft,
                                                prefix = fieldPrefixDraft.trim(),
                                                textAlign = fieldAlignDraft,
                                                colorTone = fieldToneDraft,
                                                isBold = fieldBoldDraft,
                                                highlightNegativeRed = fieldNegRedDraft,
                                                widthHintDp = fieldWidthHintDraft
                                            )
                                        } else {
                                            fields.map {
                                                if (it.id == editingFieldId) {
                                                    it.copy(
                                                        label = lbl,
                                                        formulaExpr = if (it.type == LedgerFieldType.FORMULA) fieldFormulaDraft.trim() else it.formulaExpr,
                                                        summaryMode = fieldSummaryDraft,
                                                        isMoneyFormatted = if (it.type == LedgerFieldType.FORMULA) fieldMoneyFmtDraft else it.isMoneyFormatted,
                                                        suffix = fieldSuffixDraft.trim(),
                                                        showInCard = fieldShowInCardDraft,
                                                        selectOptions = if (it.type == LedgerFieldType.DROPDOWN) fieldSelectOptionsDraft else it.selectOptions,
                                                        decimalPlaces = fieldDecimalDraft,
                                                        showThousandsSeparator = fieldThousandsDraft,
                                                        prefix = fieldPrefixDraft.trim(),
                                                        textAlign = fieldAlignDraft,
                                                        colorTone = fieldToneDraft,
                                                        isBold = fieldBoldDraft,
                                                        highlightNegativeRed = fieldNegRedDraft,
                                                        widthHintDp = fieldWidthHintDraft
                                                    )
                                                } else it
                                            }
                                        }
                                        editingFieldId = null
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text(if (isNew) "কলাম যুক্ত করুন" else "পরিবর্তন সেভ করুন", fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }

                    fields.forEachIndexed { idx, field ->
                        Surface(
                            color = SlateBg,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        field.label,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = if (field.hidden) SlateMuted else SlateText
                                    )
                                    Text(
                                        buildString {
                                            append(field.type.labelBn)
                                            if (field.type == LedgerFieldType.FORMULA) append(" · স্বয়ংক্রিয়")
                                            if (field.summaryMode != LedgerSummaryMode.NONE) append(" · ${field.summaryMode.labelBn}")
                                            if (field.hidden) append(" · লুকানো")
                                        },
                                        fontSize = 11.5.sp,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingFieldId = field.id
                                        fieldLabelDraft = field.label
                                        fieldTypeDraft = field.type
                                        fieldFormulaDraft = field.formulaExpr
                                        fieldMoneyFmtDraft = field.isMoneyFormatted
                                        fieldSuffixDraft = field.suffix
                                        fieldSummaryDraft = field.summaryMode
                                        useAdvancedFormula = field.type == LedgerFieldType.FORMULA
                                        showFormattingSection = field.hasCustomFormatting
                                        fieldSelectOptionsDraft = field.selectOptions
                                        newSelectOptionText = ""
                                        fieldPrefixDraft = field.prefix
                                        fieldDecimalDraft = field.decimalPlaces
                                        fieldThousandsDraft = field.showThousandsSeparator
                                        fieldAlignDraft = field.textAlign
                                        fieldToneDraft = field.colorTone
                                        fieldBoldDraft = field.isBold
                                        fieldNegRedDraft = field.highlightNegativeRed
                                        fieldWidthHintDraft = field.widthHintDp
                                        fieldShowInCardDraft = field.showInCard
                                        formulaError = null
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Icon(Icons.Rounded.Edit, contentDescription = "এডিট", modifier = Modifier.size(18.dp), tint = TealPrimary) }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val m = fields.toMutableList()
                                            m.add(idx - 1, m.removeAt(idx))
                                            fields = m
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে নিন", modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        if (idx < fields.lastIndex) {
                                            val m = fields.toMutableList()
                                            m.add(idx + 1, m.removeAt(idx))
                                            fields = m
                                        }
                                    },
                                    enabled = idx < fields.lastIndex,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "নিচে নিন", modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    onClick = {
                                        fields = fields.map { if (it.id == field.id) it.copy(hidden = !it.hidden) else it }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        if (field.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (field.hidden) "দেখান" else "লুকান",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (fields.size > 1) {
                                    IconButton(
                                        onClick = {
                                            fields = fields.filterNot { it.id == field.id }
                                            if (editingFieldId == field.id) editingFieldId = null
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "কলাম মুছুন",
                                            tint = RoseDanger,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.5f))
                    Text("খাতসমূহ (Categories)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TealDark)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = true,
                                onClick = { categories = categories.filterNot { it == cat } },
                                label = { Text("$cat ×", fontSize = 11.5.sp) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newCategory,
                            onValueChange = { newCategory = it },
                            placeholder = { Text("নতুন খাত যোগ করুন") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = ledgerTonalFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = newCategory.trim()
                                if (clean.isNotBlank() && clean !in categories) {
                                    categories = categories + clean
                                    newCategory = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("যোগ") }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("বাতিল") }
                    Button(
                        onClick = {
                            val updated = book.copy(
                                title = title.trim().ifBlank { book.title },
                                unitLabel = unitLabel.trim().ifBlank { "৳" },
                                openingBalanceMinor = LedgerEngine.parseMoneyMinor(openingText),
                                balanceMode = balanceMode,
                                fields = fields,
                                categories = categories,
                                updatedAtMs = System.currentTimeMillis()
                            )
                            onSaveBook(LedgerTemplates.syncAutoFieldRefs(updated))
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1.35f).heightIn(min = 48.dp).testTag("ledger_save_columns_btn")
                    ) { Text("সেভ করুন", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

/**
 * কর্মচারী ও কর্মকর্তা ব্যবস্থাপনা ডায়ালগ।
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerStaffDirectoryDialog(
    staffMembers: List<LedgerStaffMember>,
    onSaveStaffList: (List<LedgerStaffMember>) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("অফিস সহায়ক") }
    var mobile by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val designationPresets = remember {
        listOf("দপ্তরি", "আয়া", "নৈশপ্রহরী", "অফিস সহায়ক", "হিসাব সহকারী", "সভাপতি", "কমিটি সদস্য", "অতিথি শিক্ষক", "ঠিকাদার")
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
                .widthIn(max = 560.dp)
                .heightIn(max = 760.dp)
                .testTag("ledger_staff_directory_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("কর্মচারী ও কর্মকর্তা তালিকা", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TealDark)
                        Text("বেতন/ভাতা, বিল ও রসিদে সহজে লিংক ও কল/SMS করতে পারবেন", fontSize = 12.sp, color = SlateMuted)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = TealSoft,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                Text(
                                    if (editingId == null) "নতুন কর্মচারী / কর্মকর্তা যোগ করুন" else "তথ্য সম্পাদনা",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = TealDark
                                )
                            }
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("পূর্ণ নাম *") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = TealPrimary,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("ledger_staff_name_input")
                            )
                            LedgerEditableDropdown(
                                label = "পদবি / ধরন",
                                value = designation,
                                options = designationPresets,
                                onValueChange = { designation = it },
                                placeholder = "পদবি বাছাই করুন বা লিখুন",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = mobile,
                                    onValueChange = { mobile = it },
                                    label = { Text("মোবাইল") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedBorderColor = TealPrimary,
                                        unfocusedBorderColor = Color.Transparent
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    label = { Text("মন্তব্য / বিভাগ") },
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (editingId != null) {
                                    OutlinedButton(
                                        onClick = {
                                            editingId = null; name = ""; designation = "অফিস সহায়ক"; mobile = ""; note = ""
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("বাতিল") }
                                }
                                Button(
                                    onClick = {
                                        val cleanName = name.trim()
                                        if (cleanName.isBlank()) return@Button
                                        val updated = if (editingId == null) {
                                            listOf(
                                                LedgerStaffMember(
                                                    name = cleanName,
                                                    designation = designation.trim().ifBlank { "অফিস সহায়ক" },
                                                    mobile = mobile.trim(),
                                                    note = note.trim()
                                                )
                                            ) + staffMembers
                                        } else {
                                            staffMembers.map {
                                                if (it.id == editingId) it.copy(
                                                    name = cleanName,
                                                    designation = designation.trim().ifBlank { "অফিস সহায়ক" },
                                                    mobile = mobile.trim(),
                                                    note = note.trim()
                                                ) else it
                                            }
                                        }
                                        onSaveStaffList(updated)
                                        editingId = null; name = ""; designation = "অফিস সহায়ক"; mobile = ""; note = ""
                                    },
                                    enabled = name.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("ledger_save_staff_btn")
                                ) { Text(if (editingId == null) "তালিকায় যোগ করুন" else "আপডেট করুন", fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }

                    Text(
                        "সংরক্ষিত কর্মচারী ও কর্মকর্তা (${LedgerEngine.toBnDigits(staffMembers.size.toString())})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = SlateText
                    )
                    if (staffMembers.isEmpty()) {
                        Text("এখনো কোনো কর্মচারী বা কর্মকর্তা যোগ করা হয়নি", fontSize = 12.5.sp, color = SlateMuted)
                    } else {
                        staffMembers.forEach { member ->
                            Surface(
                                color = SlateBg,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(color = TealSoft, shape = CircleShape, modifier = Modifier.size(40.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                            Text(
                                                member.name.take(1),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = TealDark
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = SlateText)
                                        Text(
                                            listOfNotNull(
                                                member.designation.takeIf { it.isNotBlank() },
                                                member.mobile.takeIf { it.isNotBlank() }?.let { LedgerEngine.toBnDigits(it) },
                                                member.note.takeIf { it.isNotBlank() }
                                            ).joinToString(" · "),
                                            fontSize = 12.sp,
                                            color = SlateMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (member.mobile.isNotBlank()) {
                                        IconButton(
                                            onClick = { openDialer(ctx, member.mobile) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Icon(Icons.Rounded.Call, contentDescription = "কল করুন", tint = TealPrimary, modifier = Modifier.size(18.dp)) }
                                    }
                                    IconButton(
                                        onClick = {
                                            editingId = member.id
                                            name = member.name
                                            designation = member.designation
                                            mobile = member.mobile
                                            note = member.note
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) { Icon(Icons.Rounded.Edit, contentDescription = "এডিট", modifier = Modifier.size(18.dp)) }
                                    IconButton(
                                        onClick = { onSaveStaffList(staffMembers.filterNot { it.id == member.id }) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = RoseDanger, modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
