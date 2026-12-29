package com.kgps.result.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.PlumAccent
import com.kgps.result.ui.theme.PlumSoft
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.ui.theme.SkySoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.VioletAccent
import com.kgps.result.ui.theme.VioletSoft

@Composable
fun OfficeHubScreen(
    permissions: TeacherPermissions,
    requestedTabIndex: Int? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onOpenTemplateMaker: () -> Unit = {},
    onOpenOfficeStudio: () -> Unit = {},
    onOpenMonthlyReturnPdf: () -> Unit,
    onOpenTestimonialPdf: () -> Unit,
    onOpenChildSurvey: () -> Unit = {},
    onOpenAttendance: () -> Unit = {},
    onOpenAgeCalculator: () -> Unit = {},
    onOpenPersonalLedger: () -> Unit = {}
) {
    val canPrint = permissions.canExportPdf

    LaunchedEffect(requestedTabIndex) {
        if (requestedTabIndex != null) {
            onConsumeRequestedTab()
        }
    }

    val officeModules = remember(
        canPrint,
        onOpenAttendance,
        onOpenMonthlyReturnPdf,
        onOpenChildSurvey,
        onOpenTestimonialPdf,
        onOpenPersonalLedger,
        onOpenTemplateMaker,
        onOpenOfficeStudio,
        onOpenAgeCalculator
    ) {
        listOf(
            HubGridModuleItem(
                title = "অফিস স্টুডিও",
                subtitle = "Word + Excel · ফর্মুলা ও PDF",
                badgeText = "নতুন",
                icon = Icons.Rounded.Article,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = true,
                testTag = "office_studio_btn",
                onClick = onOpenOfficeStudio
            ),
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
                accent = SkyInfo,
                softBg = SkySoft,
                enabled = true,
                testTag = "office_child_survey_btn",
                onClick = onOpenChildSurvey
            ),
            HubGridModuleItem(
                title = "হিসাব খাতা",
                subtitle = "যেকোনো হিসাব, ক্যাশবুক, ফি ও স্টক",
                badgeText = "হিসাব",
                icon = Icons.Rounded.AccountBalanceWallet,
                accent = AmberNotice,
                softBg = AmberBg,
                enabled = true,
                testTag = "office_personal_ledger_btn",
                onClick = onOpenPersonalLedger
            ),
            HubGridModuleItem(
                title = "টেমপ্লেট মেকার",
                subtitle = "ছবি/PDF থেকে ফরমেট বানান",
                badgeText = "AI",
                icon = Icons.Rounded.AutoAwesome,
                accent = VioletAccent,
                softBg = VioletSoft,
                enabled = canPrint,
                testTag = "office_template_maker_btn",
                onClick = onOpenTemplateMaker
            ),
            HubGridModuleItem(
                title = "বয়স ক্যালকুলেটর",
                subtitle = "বয়স, তুলনা, সীমা ও ব্যবধান",
                badgeText = "টুল",
                icon = Icons.Rounded.CalendarMonth,
                accent = PlumAccent,
                softBg = PlumSoft,
                enabled = true,
                testTag = "office_age_calc_btn",
                onClick = onOpenAgeCalculator
            ),
            HubGridModuleItem(
                title = "প্রশংসাপত্র মেকার",
                subtitle = "প্রশংসাপত্র ও প্রত্যয়নপত্র",
                badgeText = "সনদ",
                icon = Icons.Rounded.WorkspacePremium,
                accent = TealPrimary,
                softBg = TealSoft,
                enabled = canPrint,
                testTag = "office_testimonial_btn",
                onClick = onOpenTestimonialPdf
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateBg)
    ) {
        HubThumbZoneTwoColGrid(
            headerTitle = "অফিস, হিসাব ও সহায়ক টুলস",
            headerSubtitle = "হাজিরা, মাসিক রিটার্ন, জরিপ, হিসাব খাতা, প্রশংসাপত্র ও টুলস",
            accentColor = TealPrimary,
            items = officeModules,
            showPrintPermissionBanner = !canPrint,
            bottomPaddingDp = 24
        )
    }
}
