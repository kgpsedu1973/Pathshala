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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import com.kgps.result.Settings
import com.kgps.result.activeClassIds
import com.kgps.result.bn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft

private data class OfficeModuleItem(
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

private data class OfficeSubTabDef(
    val index: Int,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun OfficeHubScreen(
    settings: Settings,
    permissions: TeacherPermissions,
    listState: LazyListState = rememberLazyListState(),
    onOpenTemplateMaker: () -> Unit = {},
    onOpenMonthlyReturnPdf: () -> Unit,
    onOpenTestimonialPdf: () -> Unit,
    onOpenChildSurvey: () -> Unit = {},
    onOpenAttendance: () -> Unit = {},
    onOpenAgeCalculator: () -> Unit = {},
    onOpenPersonalLedger: () -> Unit = {},
    onOpenSettings: () -> Unit
) {
    var activeSubTab by rememberSaveable { mutableIntStateOf(0) }
    val toolsListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    val canPrint = permissions.canExportPdf
    val classCount = remember(settings.customClasses) { activeClassIds(settings).size }

    val subTabs = remember {
        listOf(
            OfficeSubTabDef(0, "দাপ্তরিক", Icons.Rounded.FolderShared, "office_subtab_official"),
            OfficeSubTabDef(1, "হিসাব ও টুলস", Icons.Rounded.Build, "office_subtab_tools"),
            OfficeSubTabDef(2, "সেটিংস", Icons.Rounded.Settings, "office_subtab_settings")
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
            OfficeModuleItem(
                title = "দৈনিক হাজিরা ও প্রতিবেদন",
                subtitle = "দৈনিক উপস্থিতি এন্ট্রি, মাসিক গড় ও PDF",
                badgeText = "হাজিরা",
                icon = Icons.AutoMirrored.Rounded.FactCheck,
                accent = EmeraldGrade,
                softBg = EmeraldSoft,
                enabled = true,
                testTag = "office_attendance_btn",
                onClick = onOpenAttendance
            ),
            OfficeModuleItem(
                title = "মাসিক রিটার্ন",
                subtitle = "সরকারি অর্থবছর ও মাসভিত্তিক বিবরণী",
                badgeText = "দাপ্তরিক",
                icon = Icons.Rounded.Description,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = canPrint,
                testTag = "office_monthly_return_btn",
                onClick = onOpenMonthlyReturnPdf
            ),
            OfficeModuleItem(
                title = "শিশু জরিপ",
                subtitle = "খানা, বয়স+ ও সরকারি জরিপ ছক",
                badgeText = "জরিপ",
                icon = Icons.Rounded.FamilyRestroom,
                accent = TealPrimary,
                softBg = TealSoft,
                enabled = true,
                testTag = "office_child_survey_btn",
                onClick = onOpenChildSurvey
            ),
            OfficeModuleItem(
                title = "প্রশংসাপত্র মেকার",
                subtitle = "প্রশংসাপত্র ও অধ্যয়ন প্রত্যয়নপত্র",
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
            OfficeModuleItem(
                title = "হিসাব খাতা (ব্যক্তিগত)",
                subtitle = "স্লিপ ক্যাশবুক, ফি, বাজেট, স্টক ও কাস্টম ফর্মুলা",
                badgeText = "হিসাব",
                icon = Icons.Rounded.AccountBalanceWallet,
                accent = EmeraldGrade,
                softBg = EmeraldSoft,
                enabled = true,
                testTag = "office_personal_ledger_btn",
                onClick = onOpenPersonalLedger
            ),
            OfficeModuleItem(
                title = "টেমপ্লেট মেকার",
                subtitle = "ছবি/PDF থেকে AI দিয়ে ফরমেট বানিয়ে PDF",
                badgeText = "AI",
                icon = Icons.Rounded.AutoAwesome,
                accent = IndigoOffice,
                softBg = IndigoSoft,
                enabled = canPrint,
                testTag = "office_template_maker_btn",
                onClick = onOpenTemplateMaker
            ),
            OfficeModuleItem(
                title = "বয়স ও তারিখ ক্যালকুলেটর",
                subtitle = "বয়স, তুলনা, সীমা যাচাই, ব্যবধান ও শ্রেণির তালিকা",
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

    val settingsModules = remember(onOpenSettings) {
        listOf(
            OfficeModuleItem(
                title = "বিদ্যালয় সেটিংস",
                subtitle = "প্রোফাইল, শ্রেণি, লোগো, অর্থবছর, ব্যাকআপ ও সিঙ্ক",
                badgeText = "সেটআপ",
                icon = Icons.Rounded.Settings,
                accent = SlateText,
                softBg = SlateSurfaceVariant,
                enabled = true,
                testTag = "office_settings_btn",
                onClick = onOpenSettings
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateBg)
    ) {
        AnimatedContent(
            targetState = activeSubTab,
            transitionSpec = {
                fadeIn(tween(180)).togetherWith(fadeOut(tween(140)))
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            label = "office_hub_subtab_transition"
        ) { subTab ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SlateBg),
                contentAlignment = Alignment.TopCenter
            ) {
                val isWide = maxWidth >= 700.dp

                LazyColumn(
                    state = when (subTab) {
                        0 -> listState
                        1 -> toolsListState
                        else -> settingsListState
                    },
                    modifier = Modifier
                        .widthIn(max = 960.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!canPrint && subTab != 2) {
                        item(key = "office_permission_notice") {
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

                    when (subTab) {
                        0 -> item(key = "office_official_section") {
                            OfficeSectionCard(
                                title = "দাপ্তরিক কাজ ও রেজিস্টার",
                                subtitle = "দৈনিক হাজিরা, মাসিক রিটার্ন, জরিপ ও প্রশংসাপত্র",
                                accentColor = EmeraldGrade,
                                items = officialModules,
                                twoColumns = isWide
                            )
                        }

                        1 -> item(key = "office_tools_section") {
                            OfficeSectionCard(
                                title = "হিসাব ও সহায়ক টুলস",
                                subtitle = "হিসাব খাতা, ফরমেট টেমপ্লেট ও বয়স ক্যালকুলেটর",
                                accentColor = IndigoOffice,
                                items = toolModules,
                                twoColumns = isWide
                            )
                        }

                        else -> {
                            item(key = "office_school_overview") {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            color = TealSoft,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.School,
                                                    contentDescription = "বিদ্যালয়ের তথ্য",
                                                    tint = TealDark,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = settings.school.ifBlank { "বিদ্যালয়ের নাম সেট করা হয়নি" },
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SlateText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append("সক্রিয় শ্রেণি: ${bn(classCount.toString())}টি")
                                                    if (settings.year.isNotBlank()) {
                                                        append(" • শিক্ষাবর্ষ: ${bn(settings.year)}")
                                                    }
                                                },
                                                fontSize = 11.5.sp,
                                                color = SlateMuted
                                            )
                                            if (settings.schoolAddress.isNotBlank()) {
                                                Text(
                                                    text = settings.schoolAddress,
                                                    fontSize = 11.sp,
                                                    color = SlateMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "office_settings_section") {
                                OfficeSectionCard(
                                    title = "বিদ্যালয় সেটআপ ও ব্যাকআপ",
                                    subtitle = "প্রতিষ্ঠানের তথ্য, লোগো, নিয়মাবলি ও ড্রাইভ সিঙ্ক",
                                    accentColor = TealPrimary,
                                    items = settingsModules,
                                    twoColumns = isWide
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom-accessible Office sub-tab bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.65f), thickness = 0.75.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = SlateSurfaceVariant,
                        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            subTabs.forEach { tab ->
                                val selected = activeSubTab == tab.index
                                Surface(
                                    onClick = { activeSubTab = tab.index },
                                    color = if (selected) TealContainer else Color.Transparent,
                                    border = if (selected) BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)) else null,
                                    shape = RoundedCornerShape(10.dp),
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
            }
        }
    }
}

@Composable
private fun OfficeSectionCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    items: List<OfficeModuleItem>,
    twoColumns: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 28.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = SlateText
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                }
            }

            if (twoColumns) {
                items.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            OfficeModuleTile(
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
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items.forEach { item ->
                        OfficeModuleTile(
                            item = item,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficeModuleTile(
    item: OfficeModuleItem,
    modifier: Modifier = Modifier
) {
    val contentAlpha = if (item.enabled) 1f else 0.56f
    Surface(
        onClick = item.onClick,
        color = SlateBg,
        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.75f)),
        shape = RoundedCornerShape(13.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 62.dp)
            .minimumInteractiveComponentSize()
            .testTag(item.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = item.softBg.copy(alpha = contentAlpha),
                shape = RoundedCornerShape(11.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.accent.copy(alpha = contentAlpha),
                        modifier = Modifier.size(21.dp)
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
                        fontSize = 13.sp,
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
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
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
