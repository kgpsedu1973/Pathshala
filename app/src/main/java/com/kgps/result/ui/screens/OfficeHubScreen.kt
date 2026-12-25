package com.kgps.result.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OfficeHubScreen(
    permissions: TeacherPermissions,
    requestedTabIndex: Int? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onOpenTemplateMaker: () -> Unit = {},
    onOpenMonthlyReturnPdf: () -> Unit,
    onOpenTestimonialPdf: () -> Unit,
    onOpenChildSurvey: () -> Unit = {},
    onOpenAttendance: () -> Unit = {},
    onOpenAgeCalculator: () -> Unit = {},
    onOpenPersonalLedger: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    var showSubTabBar by remember { mutableStateOf(true) }
    val canPrint = permissions.canExportPdf

    LaunchedEffect(requestedTabIndex) {
        val target = requestedTabIndex?.coerceIn(0, 1)
        if (target != null) {
            pagerState.animateScrollToPage(target)
            onConsumeRequestedTab()
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        showSubTabBar = true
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

    val subTabs = remember {
        listOf(
            HubBottomTabSpec(0, "দাপ্তরিক", Icons.Rounded.FolderShared, testTag = "office_subtab_official"),
            HubBottomTabSpec(1, "হিসাব ও টুলস", Icons.Rounded.Build, testTag = "office_subtab_tools")
        )
    }

    val officialModules = remember(
        canPrint,
        onOpenAttendance,
        onOpenMonthlyReturnPdf,
        onOpenChildSurvey,
        onOpenTestimonialPdf
    ) {
        listOf(
            HubGridModuleItem(
                title = "দৈনিক হাজিরা",
                subtitle = "উপস্থিতি এন্ট্রি, মাসিক গড় ও PDF",
                badgeText = "হাজিরা",
                icon = Icons.AutoMirrored.Rounded.FactCheck,
                accent = EmeraldGrade,
                softBg = EmeraldSoft,
                enabled = true,
                testTag = "office_attendance_btn",
                onClick = onOpenAttendance
            ),
            HubGridModuleItem(
                title = "মাসিক রিটার্ন",
                subtitle = "সরকারি অর্থবছর ও মাসিক বিবরণী",
                badgeText = "দাপ্তরিক",
                icon = Icons.Rounded.Description,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = canPrint,
                testTag = "office_monthly_return_btn",
                onClick = onOpenMonthlyReturnPdf
            ),
            HubGridModuleItem(
                title = "শিশু জরিপ",
                subtitle = "খানা, বয়স+ ও সরকারি ছক",
                badgeText = "জরিপ",
                icon = Icons.Rounded.FamilyRestroom,
                accent = TealPrimary,
                softBg = TealSoft,
                enabled = true,
                testTag = "office_child_survey_btn",
                onClick = onOpenChildSurvey
            ),
            HubGridModuleItem(
                title = "প্রশংসাপত্র মেকার",
                subtitle = "প্রশংসাপত্র ও প্রত্যয়নপত্র",
                badgeText = "সনদ",
                icon = Icons.Rounded.WorkspacePremium,
                accent = EmeraldGrade,
                softBg = EmeraldSoft,
                enabled = canPrint,
                testTag = "office_testimonial_btn",
                onClick = onOpenTestimonialPdf
            )
        )
    }

    val toolModules = remember(
        canPrint,
        onOpenPersonalLedger,
        onOpenTemplateMaker,
        onOpenAgeCalculator
    ) {
        listOf(
            HubGridModuleItem(
                title = "হিসাব খাতা",
                subtitle = "স্লিপ ক্যাশবুক, ফি, বাজেট ও স্টক",
                badgeText = "হিসাব",
                icon = Icons.Rounded.AccountBalanceWallet,
                accent = EmeraldGrade,
                softBg = EmeraldSoft,
                enabled = true,
                testTag = "office_personal_ledger_btn",
                onClick = onOpenPersonalLedger
            ),
            HubGridModuleItem(
                title = "টেমপ্লেট মেকার",
                subtitle = "ছবি/PDF থেকে ফরমেট বানান",
                badgeText = "AI",
                icon = Icons.Rounded.AutoAwesome,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = canPrint,
                testTag = "office_template_maker_btn",
                onClick = onOpenTemplateMaker
            ),
            HubGridModuleItem(
                title = "বয়স ক্যালকুলেটর",
                subtitle = "বয়স, তুলনা, সীমা ও ব্যবধান",
                badgeText = "টুল",
                icon = Icons.Rounded.CalendarMonth,
                accent = TealPrimary,
                softBg = TealSoft,
                enabled = true,
                testTag = "office_age_calc_btn",
                onClick = onOpenAgeCalculator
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
                0 -> HubThumbZoneTwoColGrid(
                    headerTitle = "দাপ্তরিক কাজ ও রেজিস্টার",
                    headerSubtitle = "দৈনিক হাজিরা, মাসিক রিটার্ন, জরিপ ও প্রশংসাপত্র",
                    accentColor = EmeraldGrade,
                    items = officialModules,
                    showPrintPermissionBanner = !canPrint,
                    bottomPaddingDp = 62
                )

                else -> HubThumbZoneTwoColGrid(
                    headerTitle = "হিসাব ও সহায়ক টুলস",
                    headerSubtitle = "হিসাব খাতা, ফরমেট টেমপ্লেট ও বয়স ক্যালকুলেটর",
                    accentColor = IndigoOffice,
                    items = toolModules,
                    showPrintPermissionBanner = !canPrint,
                    bottomPaddingDp = 62
                )
            }
        }

        HubCompactBottomSubTabBar(
            tabs = subTabs,
            selectedIndex = pagerState.currentPage,
            visible = showSubTabBar,
            onSelectTab = { target ->
                scope.launch { pagerState.animateScrollToPage(target) }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
