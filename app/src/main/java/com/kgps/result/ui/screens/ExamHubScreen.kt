package com.kgps.result.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateBlueAccent
import com.kgps.result.ui.theme.SlateBlueSoft
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.VioletAccent
import com.kgps.result.ui.theme.VioletSoft
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExamHubScreen(
    students: List<Student>,
    settings: Settings,
    cls: Int,
    permissions: TeacherPermissions,
    sheetState: BulkSheetUiState = BulkSheetUiState(),
    requestedTabIndex: Int? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onTabChanged: (Int) -> Unit = {},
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
    scannerContent: @Composable () -> Unit,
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
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 2, pageCount = { 3 })
    var showBatchDialog by rememberSaveable { mutableStateOf(false) }
    var showSubTabBar by remember { mutableStateOf(true) }

    LaunchedEffect(requestedTabIndex) {
        if (requestedTabIndex != null) {
            val mappedTarget = when {
                requestedTabIndex <= 0 -> 0
                requestedTabIndex == 1 -> 1
                else -> 2
            }
            pagerState.animateScrollToPage(mappedTarget)
            onConsumeRequestedTab()
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        showSubTabBar = true
        onTabChanged(pagerState.currentPage)
    }

    val subTabScrollConnection = remember {
        var accumulatedDelta = 0f
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val dy = consumed.y
                if (kotlin.math.abs(dy) > 0.5f) {
                    accumulatedDelta = if ((accumulatedDelta > 0f && dy > 0f) || (accumulatedDelta < 0f && dy < 0f)) {
                        accumulatedDelta + dy
                    } else {
                        dy
                    }
                    if (accumulatedDelta < -22f) {
                        showSubTabBar = false
                        accumulatedDelta = 0f
                    } else if (accumulatedDelta > 18f) {
                        showSubTabBar = true
                        accumulatedDelta = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

    val availableClassIds = remember(settings.customClasses) { activeClassIds(settings) }
    val visibleClasses = remember(permissions, availableClassIds) {
        permissions.effectiveClasses(availableClassIds)
    }
    val sortedAllowedStudents = remember(students, visibleClasses) {
        val allowed = visibleClasses.toSet()
        students.filter { it.cls in allowed }.sortedWith(compareBy({ it.cls }, { it.roll }))
    }
    val canPrint = permissions.canExportPdf

    val tabs = remember {
        listOf(
            HubBottomTabSpec(0, "নম্বর", Icons.Rounded.EditNote, weight = 0.85f, testTag = "exam_tab_marks"),
            HubBottomTabSpec(1, "নম্বরপত্র স্ক্যান", Icons.Rounded.DocumentScanner, weight = 1.25f, testTag = "exam_tab_scan"),
            HubBottomTabSpec(2, "টুলস ও প্রিন্ট", Icons.Rounded.GridView, weight = 1.15f, testTag = "exam_tab_tools")
        )
    }

    val examModules = remember(
        canPrint,
        onOpenAdmitCardPdf,
        onOpenSeatPlanPdf,
        onOpenBlankSheetPdf,
        onOpenStudio,
        onOpenTabulationPdf,
        onOpenResultSummaryPdf
    ) {
        listOf(
            HubGridModuleItem(
                title = "প্রবেশপত্র",
                subtitle = "রুটিন ও স্বাক্ষরসহ Admit PDF",
                badgeText = "PDF",
                icon = Icons.Rounded.Badge,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = canPrint,
                testTag = "exam_admit_card_btn",
                onClick = onOpenAdmitCardPdf
            ),
            HubGridModuleItem(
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
            HubGridModuleItem(
                title = "ফাঁকা ফর্ম শিট",
                subtitle = "হাতে নম্বর তোলার প্রিন্টযোগ্য ফর্ম",
                badgeText = "ফর্ম",
                icon = Icons.Rounded.TableChart,
                accent = SlateBlueAccent,
                softBg = SlateBlueSoft,
                enabled = canPrint,
                testTag = "exam_blank_sheet_btn",
                onClick = onOpenBlankSheetPdf
            ),
            HubGridModuleItem(
                title = "ব্যাচ রিপোর্ট কার্ড",
                subtitle = "শ্রেণি বা সবার একসাথে PDF",
                badgeText = "ব্যাচ",
                icon = Icons.Rounded.Print,
                accent = AmberNotice,
                softBg = AmberBg,
                enabled = canPrint,
                testTag = "exam_batch_report_btn",
                onClick = { showBatchDialog = true }
            ),
            HubGridModuleItem(
                title = "ফলাফল টেবিল",
                subtitle = "সম্মিলিত ট্যাবুলেশন শিট",
                badgeText = "টেবিল",
                icon = Icons.Rounded.TableView,
                accent = VioletAccent,
                softBg = VioletSoft,
                enabled = canPrint,
                testTag = "exam_tabulation_btn",
                onClick = onOpenTabulationPdf
            ),
            HubGridModuleItem(
                title = "ফলাফল সারসংক্ষেপ",
                subtitle = "এক পৃষ্ঠায় পাশ-ফেল ও হার",
                badgeText = "সারসংক্ষেপ",
                icon = Icons.Rounded.Summarize,
                accent = EmeraldGrade,
                softBg = EmeraldSoft,
                enabled = canPrint,
                testTag = "exam_result_summary_btn",
                onClick = onOpenResultSummaryPdf
            ),
            HubGridModuleItem(
                title = "রিপোর্ট কার্ড স্টুডিও",
                subtitle = "একক শিক্ষার্থীর প্রিভিউ ও প্রিন্ট",
                badgeText = "স্টুডিও",
                icon = Icons.Rounded.LibraryBooks,
                accent = TealPrimary,
                softBg = TealSoft,
                enabled = canPrint,
                testTag = "exam_report_studio_btn",
                onClick = onOpenStudio
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateBg)
            .nestedScroll(subTabScrollConnection)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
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
                    onAiScan = { scope.launch { pagerState.animateScrollToPage(1) } },
                    onOpenTabulationPdf = onOpenTabulationPdfFromSheet,
                    hubTabs = tabs,
                    selectedHubTabIndex = pagerState.currentPage,
                    onSelectHubTab = { target ->
                        scope.launch { pagerState.animateScrollToPage(target) }
                    }
                )

                1 -> Box(modifier = Modifier.fillMaxSize()) {
                    scannerContent()
                }

                else -> HubThumbZoneTwoColGrid(
                    headerTitle = "পরীক্ষার প্রস্তুতি, ফলাফল ও প্রিন্ট",
                    headerSubtitle = "প্রবেশপত্র, আসন বিন্যাস, ফর্ম শিট, রিপোর্ট কার্ড ও সারসংক্ষেপ",
                    accentColor = TealPrimary,
                    items = examModules,
                    showPrintPermissionBanner = !canPrint,
                    bottomPaddingDp = 62
                )
            }
        }

        HubCompactBottomSubTabBar(
            tabs = tabs,
            selectedIndex = pagerState.currentPage,
            visible = showSubTabBar && pagerState.currentPage != 0,
            onSelectTab = { target ->
                scope.launch { pagerState.animateScrollToPage(target) }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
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
