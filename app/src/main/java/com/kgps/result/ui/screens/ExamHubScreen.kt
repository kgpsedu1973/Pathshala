package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.kgps.result.BatchPdfStepOptions
import com.kgps.result.BulkSheetUiState
import com.kgps.result.ReportCardDesign
import com.kgps.result.ReportSummaryColumn
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.activeClassIds
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.components.BatchReportDialog
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

private data class ExamHubModuleItem(
    val title: String,
    val subtitle: String,
    val badgeText: String? = null,
    val icon: ImageVector,
    val accent: Color,
    val softBg: Color,
    val enabled: Boolean = true,
    val testTag: String,
    val onClick: () -> Unit
)

private data class ExamHubTabDef(
    val index: Int,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun ExamHubScreen(
    students: List<Student>,
    settings: Settings,
    cls: Int,
    permissions: TeacherPermissions,
    sheetState: BulkSheetUiState = BulkSheetUiState(),
    includeClassHighest: Boolean = false,
    onToggleClassHighest: (Boolean) -> Unit = {},
    includeSummaryTable: Boolean = false,
    summaryColumns: List<ReportSummaryColumn> = ReportSummaryColumn.DEFAULT_SELECTED,
    onToggleSummaryTable: (Boolean) -> Unit = {},
    onUpdateSummaryColumns: (List<ReportSummaryColumn>) -> Unit = {},
    reportDesign: ReportCardDesign = ReportCardDesign.BOOKLET_4PAGE,
    onChangeReportDesign: (ReportCardDesign) -> Unit = {},
    singleTerm: Int = 1,
    onChangeSingleTerm: (Int) -> Unit = {},
    onChangeMode: (String) -> Unit = {},
    onChangeTerm: (Int) -> Unit = {},
    onChangeSubKey: (String) -> Unit = {},
    onChangeNavDir: (String) -> Unit = {},
    onChangeUseBnDigits: (Boolean) -> Unit = {},
    onSelectClass: (Int) -> Unit,
    onUpsertStudent: (Student) -> Unit,
    onPatchStudentField: (studentId: String, fieldPath: String, value: Any?) -> Unit,
    onOpenStudent: (Student) -> Unit,
    onClassPdf: () -> Unit,
    onEmailClassPdf: () -> Unit = {},
    onBatchEdit: (Int) -> Unit = {},
    onBatchPatchTraits: (studentIds: Set<String>, xKeys: Set<String>, value: String?) -> Unit = { _, _, _ -> },
    onBatchPatchAttendance: (studentIds: Set<String>, term: Int, workingDays: Int?, presentDays: Int?) -> Unit = { _, _, _, _ -> },
    onBatchPatchRemarks: (term: Int, remarksByStudentId: Map<String, String?>) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit,
    onAiScan: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenTabulationPdf: () -> Unit,
    onOpenTabulationPdfFromSheet: () -> Unit,
    onOpenResultSummaryPdf: () -> Unit = {},
    onOpenAdmitCardPdf: () -> Unit,
    onOpenSeatPlanPdf: () -> Unit,
    onOpenBlankSheetPdf: () -> Unit,
    onPrintBatch: (List<Student>, String, BatchPdfStepOptions) -> Unit,
    onExportBatchPdf: (List<Student>, String, BatchPdfStepOptions) -> Unit,
    onEmailBatchPdf: (List<Student>, String, BatchPdfStepOptions) -> Unit = { _, _, _ -> },
    statusMessage: String? = null
) {
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var showBatchDialog by rememberSaveable { mutableStateOf(false) }

    val availableClassIds = remember(settings.customClasses) { activeClassIds(settings) }
    val visibleClasses = remember(permissions, availableClassIds) {
        permissions.effectiveClasses(availableClassIds)
    }
    val sortedAllowedStudents = remember(students, visibleClasses) {
        val allowed = visibleClasses.toSet()
        students.filter { it.cls in allowed }.sortedWith(compareBy({ it.cls }, { it.roll }))
    }

    val canPrint = permissions.canExportPdf
    val canScanSheet = permissions.canManageStudents ||
        permissions.allSubjects ||
        permissions.effectiveSubjects().isNotEmpty()

    val tabs = remember {
        listOf(
            ExamHubTabDef(0, "নম্বর এন্ট্রি", Icons.Rounded.EditNote, "exam_tab_marks"),
            ExamHubTabDef(1, "প্রস্তুতি", Icons.Rounded.FactCheck, "exam_tab_prep"),
            ExamHubTabDef(2, "ফলাফল ও প্রিন্ট", Icons.Rounded.LibraryBooks, "exam_tab_results")
        )
    }

    val prepModules = remember(
        canPrint,
        canScanSheet,
        onAiScan,
        onOpenAdmitCardPdf,
        onOpenSeatPlanPdf,
        onOpenBlankSheetPdf
    ) {
        listOf(
            ExamHubModuleItem(
                title = "নম্বরপত্র AI স্ক্যান",
                subtitle = "ছবি বা স্ক্যান করা খাতা/নম্বরপত্র থেকে স্বয়ংক্রিয় এন্ট্রি",
                badgeText = "AI স্ক্যান",
                icon = Icons.Rounded.DocumentScanner,
                accent = EmeraldGrade,
                softBg = EmeraldSoft,
                enabled = canScanSheet,
                testTag = "exam_ai_scan_btn",
                onClick = onAiScan
            ),
            ExamHubModuleItem(
                title = "প্রবেশপত্র (Admit)",
                subtitle = "পরীক্ষার রুটিন ও স্বাক্ষরসহ প্রিন্ট",
                badgeText = "PDF",
                icon = Icons.Rounded.Badge,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = canPrint,
                testTag = "exam_admit_card_btn",
                onClick = onOpenAdmitCardPdf
            ),
            ExamHubModuleItem(
                title = "আসন বিন্যাস",
                subtitle = "কক্ষ ও বেঞ্চ অনুযায়ী সিট প্ল্যান",
                badgeText = "PDF",
                icon = Icons.Rounded.EventSeat,
                accent = SkyInfo,
                softBg = SkySoft,
                enabled = canPrint,
                testTag = "exam_seat_plan_btn",
                onClick = onOpenSeatPlanPdf
            ),
            ExamHubModuleItem(
                title = "ফাঁকা ফর্ম শিট",
                subtitle = "হাতে নম্বর তোলার প্রিন্টযোগ্য ফর্ম",
                badgeText = "ফর্ম",
                icon = Icons.Rounded.TableChart,
                accent = TealDark,
                softBg = TealSoft,
                enabled = canPrint,
                testTag = "exam_blank_sheet_btn",
                onClick = onOpenBlankSheetPdf
            )
        )
    }

    val resultModules = remember(
        canPrint,
        onOpenStudio,
        onOpenTabulationPdf,
        onOpenResultSummaryPdf
    ) {
        listOf(
            ExamHubModuleItem(
                title = "রিপোর্ট কার্ড স্টুডিও",
                subtitle = "একক শিক্ষার্থীর বিস্তারিত প্রিভিউ ও প্রিন্ট",
                badgeText = "স্টুডিও",
                icon = Icons.Rounded.LibraryBooks,
                accent = TealPrimary,
                softBg = TealSoft,
                enabled = canPrint,
                testTag = "exam_report_studio_btn",
                onClick = onOpenStudio
            ),
            ExamHubModuleItem(
                title = "ব্যাচ রিপোর্ট কার্ড",
                subtitle = "শ্রেণি বা সব শিক্ষার্থীর একসাথে PDF",
                badgeText = "ব্যাচ",
                icon = Icons.Rounded.Print,
                accent = AmberNotice,
                softBg = AmberBg,
                enabled = canPrint,
                testTag = "exam_batch_report_btn",
                onClick = { showBatchDialog = true }
            ),
            ExamHubModuleItem(
                title = "ফলাফল টেবিল",
                subtitle = "শ্রেণিভিত্তিক সম্মিলিত ট্যাবুলেশন শিট",
                badgeText = "টেবিল",
                icon = Icons.Rounded.TableView,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = canPrint,
                testTag = "exam_tabulation_btn",
                onClick = onOpenTabulationPdf
            ),
            ExamHubModuleItem(
                title = "ফলাফল সারসংক্ষেপ",
                subtitle = "এক পৃষ্ঠায় শ্রেণিভিত্তিক পাশ-ফেল ও হার",
                badgeText = "সারসংক্ষেপ",
                icon = Icons.Rounded.Summarize,
                accent = EmeraldGrade,
                softBg = EmeraldSoft,
                enabled = canPrint,
                testTag = "exam_result_summary_btn",
                onClick = onOpenResultSummaryPdf
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateBg)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = SlateSurfaceVariant,
                        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            tabs.forEach { tab ->
                                val selected = activeTab == tab.index
                                Surface(
                                    onClick = { activeTab = tab.index },
                                    color = if (selected) TealContainer else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (selected) BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag(tab.testTag)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            tint = if (selected) TealDark else SlateMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.size(4.dp))
                                        Text(
                                            text = tab.label,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) TealDark else SlateText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.6f), thickness = 0.75.dp)
            }
        }

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                fadeIn(tween(180)).togetherWith(fadeOut(tween(140)))
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "exam_hub_tab_transition"
        ) { tab ->
            when (tab) {
                0 -> BulkSheetScreen(
                    students = students,
                    settings = settings,
                    cls = cls,
                    permissions = permissions,
                    sheetState = sheetState,
                    onChangeMode = onChangeMode,
                    onChangeTerm = onChangeTerm,
                    onChangeSubKey = onChangeSubKey,
                    onChangeNavDir = onChangeNavDir,
                    onChangeUseBnDigits = onChangeUseBnDigits,
                    onSelectClass = onSelectClass,
                    onUpsertStudent = onUpsertStudent,
                    onPatchStudentField = onPatchStudentField,
                    onOpenStudent = onOpenStudent,
                    onClassPdf = onClassPdf,
                    onEmailClassPdf = onEmailClassPdf,
                    onBatchEdit = onBatchEdit,
                    onBatchPatchTraits = onBatchPatchTraits,
                    onBatchPatchAttendance = onBatchPatchAttendance,
                    onBatchPatchRemarks = onBatchPatchRemarks,
                    onShowMessage = onShowMessage,
                    onAiScan = onAiScan,
                    onOpenTabulationPdf = onOpenTabulationPdfFromSheet
                )

                1 -> ExamHubModuleList(
                    headerTitle = "পরীক্ষার প্রস্তুতি ও AI স্ক্যান",
                    headerSubtitle = "নম্বরপত্র স্ক্যান, প্রবেশপত্র, আসন বিন্যাস ও হাতে লেখার শিট",
                    accentColor = IndigoOffice,
                    items = prepModules,
                    showPrintPermissionBanner = !canPrint
                )

                else -> ExamHubModuleList(
                    headerTitle = "ফলাফল ও রিপোর্ট প্রিন্ট",
                    headerSubtitle = "রিপোর্ট কার্ড, ব্যাচ PDF, ট্যাবুলেশন ও সারসংক্ষেপ",
                    accentColor = TealPrimary,
                    items = resultModules,
                    showPrintPermissionBanner = !canPrint
                )
            }
        }
    }

    if (showBatchDialog) {
        BatchReportDialog(
            sortedStudents = sortedAllowedStudents,
            initialClass = cls,
            settings = settings,
            reportDesign = reportDesign,
            onChangeReportDesign = onChangeReportDesign,
            singleTerm = singleTerm,
            onChangeSingleTerm = onChangeSingleTerm,
            includeClassHighest = includeClassHighest,
            onToggleClassHighest = onToggleClassHighest,
            includeSummaryTable = includeSummaryTable,
            summaryColumns = summaryColumns,
            onToggleSummaryTable = onToggleSummaryTable,
            onUpdateSummaryColumns = onUpdateSummaryColumns,
            onPrintBatch = onPrintBatch,
            onExportBatchPdf = onExportBatchPdf,
            onEmailBatchPdf = onEmailBatchPdf,
            statusMessage = statusMessage,
            onDismiss = { showBatchDialog = false }
        )
    }
}

@Composable
private fun ExamHubModuleList(
    headerTitle: String,
    headerSubtitle: String,
    accentColor: Color,
    items: List<ExamHubModuleItem>,
    showPrintPermissionBanner: Boolean
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateBg),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showPrintPermissionBanner) {
                item(key = "exam_print_notice") {
                    Surface(
                        color = AmberBg,
                        border = BorderStroke(1.dp, AmberBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(18.dp))
                            Text(
                                text = "বর্তমানে আপনার অ্যাকাউন্টে PDF ও প্রিন্ট অনুমতি সীমিত আছে।",
                                fontSize = 11.5.sp,
                                color = SlateText
                            )
                        }
                    }
                }
            }

            item(key = "exam_module_section") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 4.dp, height = 30.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = headerTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = SlateText
                                )
                                Text(
                                    text = headerSubtitle,
                                    fontSize = 11.5.sp,
                                    color = SlateMuted
                                )
                            }
                        }

                        if (isWide) {
                            items.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        ExamHubModuleTile(
                                            item = item,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items.forEach { item ->
                                    ExamHubModuleTile(
                                        item = item,
                                        modifier = Modifier.fillMaxWidth()
                                    )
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
private fun ExamHubModuleTile(
    item: ExamHubModuleItem,
    modifier: Modifier = Modifier
) {
    val contentAlpha = if (item.enabled) 1f else 0.56f
    Surface(
        onClick = item.onClick,
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.75f)),
        shape = RoundedCornerShape(13.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 64.dp)
            .minimumInteractiveComponentSize()
            .testTag(item.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = item.softBg.copy(alpha = contentAlpha),
                shape = RoundedCornerShape(11.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.accent.copy(alpha = contentAlpha),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = SlateText.copy(alpha = contentAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!item.enabled) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "সীমিত",
                            tint = AmberNotice,
                            modifier = Modifier.size(13.dp)
                        )
                    } else if (item.badgeText != null) {
                        Surface(
                            color = item.softBg,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = item.badgeText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = item.accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = item.subtitle,
                    fontSize = 11.sp,
                    color = SlateMuted.copy(alpha = contentAlpha),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = SlateMuted.copy(alpha = contentAlpha),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
