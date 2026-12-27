package com.kgps.result.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgps.result.CsvHeaderStyle
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.SkyInfo
import com.kgps.result.StudentPhotoStore
import com.kgps.result.activeClassIds
import com.kgps.result.ai.DiscoveredGeminiModel
import com.kgps.result.ai.GeminiApiConfig
import com.kgps.result.ai.ModelRateUsageSnapshot
import com.kgps.result.backup.AutoBackupStatus
import com.kgps.result.backup.BackupFileRetentionMode
import com.kgps.result.backup.BackupScheduleCalculator
import com.kgps.result.backup.BackupScheduleConfig
import com.kgps.result.backup.BackupScheduleMode
import com.kgps.result.backup.BackupSystemKind
import com.kgps.result.backup.CsvBackupFormat
import com.kgps.result.backup.DRIVE_SYNC_IDLE_OPTIONS_SEC
import com.kgps.result.backup.TopSyncBadgeState
import com.kgps.result.backup.formatDriveSyncIdleOptionLabelBn
import com.kgps.result.backup.resolveTopSyncBadgeInfo
import com.kgps.result.bn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.SchoolWorkspace
import com.kgps.result.cloud.TeacherPermissions
import java.util.Calendar
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.minimumInteractiveComponentSize
import com.kgps.result.ai.GeminiQuotaTracker
import com.kgps.result.ui.components.BiometricDeleteConfirmDialog
import com.kgps.result.ui.components.OrderedThreeModelsCard
import com.kgps.result.ui.components.ScanDelaySelectorCard
import com.kgps.result.ui.components.TreeBranchItem
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

@Composable
internal fun SettingsCategoryHeader(
    title: String,
    icon: ImageVector,
    accentColor: Color = TealPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            letterSpacing = 0.2.sp
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = SlateOutline
        )
    }
}

@Composable
internal fun SettingsOverviewCard(
    schoolName: String,
    year: String,
    studentCount: Int,
    activeSchool: SchoolWorkspace?,
    currentUserId: String,
    isGeminiConfigured: Boolean,
    geminiModel: String
) {
    val showCollaborationUi = activeSchool != null && activeSchool.joinCode != "LOCAL"
    val isOwner = activeSchool?.ownerUid == currentUserId
    val roleText = when {
        !showCollaborationUi -> "লোকাল + Drive"
        isOwner -> "প্রতিষ্ঠাতা"
        else -> activeSchool?.roleOf(currentUserId)?.labelBn ?: "শিক্ষক"
    }
    Surface(
        color = TealSoft,
        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = schoolName.ifBlank { "প্রাথমিক বিদ্যালয়" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = TealDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "শিক্ষাবর্ষ ${bn(year)} · ${bn(studentCount.toString())} জন শিক্ষার্থী",
                        fontSize = 11.5.sp,
                        color = SlateMuted
                    )
                }
                Surface(
                    color = TealPrimary,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = roleText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showCollaborationUi && activeSchool != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text("স্কুল কোড", fontSize = 10.sp, color = SlateMuted)
                            Text(
                                activeSchool.joinCode,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealDark,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text("সদস্য শিক্ষক", fontSize = 10.sp, color = SlateMuted)
                            Text(
                                "${bn(activeSchool.members.size.toString())} জন",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateText,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1.1f)
                    ) {
                        Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text("ডাটা সংরক্ষণ", fontSize = 10.sp, color = SlateMuted)
                            Text(
                                "অফলাইন + Drive সিঙ্ক",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Text("Gemini AI", fontSize = 10.sp, color = SlateMuted)
                        Text(
                            text = if (isGeminiConfigured) geminiModel else "সেটআপ বাকি",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isGeminiConfigured) EmeraldGrade else AmberNotice,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BackupScheduleControl(
    kind: BackupSystemKind,
    titleBn: String,
    schedule: BackupScheduleConfig,
    enabled: Boolean,
    segmentBackgroundColor: Color,
    allowedModes: List<BackupScheduleMode> = BackupScheduleMode.entries,
    onUpdateSchedule: (BackupScheduleConfig) -> Unit
) {
    var showTimePicker by remember { mutableStateOf(false) }

    val activeBadgeText = when (schedule.mode) {
        BackupScheduleMode.ON_CHANGE -> "তাৎক্ষণিক"
        BackupScheduleMode.EVERY_6_HOURS -> "৬ ঘণ্টা পরপর"
        BackupScheduleMode.EVERY_12_HOURS -> "১২ ঘণ্টা পরপর"
        BackupScheduleMode.DAILY -> "প্রতিদিন · ${BackupScheduleCalculator.formatTime12hBn(schedule.hour, schedule.minute)}"
        BackupScheduleMode.WEEKLY -> "${BackupScheduleCalculator.formatWeekdayShortBn(schedule.dayOfWeek)} · ${BackupScheduleCalculator.formatTime12hBn(schedule.hour, schedule.minute)}"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        HorizontalDivider(color = SlateOutline.copy(alpha = 0.65f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "সময়সূচি:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateText
                )
            }
            Surface(
                color = if (enabled) TealSoft else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = activeBadgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) TealDark else SlateMuted,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        // Dropdown selector for backup schedule mode
        CompactOptionDropdown(
            label = "সময়সূচির ধরন",
            valueText = schedule.mode.shortBn,
            options = allowedModes,
            isSelected = { schedule.mode == it },
            optionLabel = { it.shortBn },
            enabled = true,
            testTag = "settings_sched_dropdown_${kind.name.lowercase()}",
            optionTestTag = { mode -> "settings_sched_${kind.name.lowercase()}_${mode.id}" },
            onSelect = { mode -> onUpdateSchedule(schedule.copy(mode = mode)) }
        )

        // Weekday dropdown (shown only for Weekly)
        AnimatedVisibility(visible = schedule.mode == BackupScheduleMode.WEEKLY) {
            val weekDays = listOf(
                Calendar.SATURDAY,
                Calendar.SUNDAY,
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY
            )
            CompactOptionDropdown(
                label = "সাপ্তাহিক দিন",
                valueText = BackupScheduleCalculator.formatWeekdayFullBn(schedule.dayOfWeek),
                options = weekDays,
                isSelected = { schedule.dayOfWeek == it },
                optionLabel = { dow -> BackupScheduleCalculator.formatWeekdayFullBn(dow) },
                enabled = true,
                testTag = "settings_sched_weekday_dropdown_${kind.name.lowercase()}",
                optionTestTag = { dow -> "settings_sched_weekday_${kind.name.lowercase()}_$dow" },
                onSelect = { dow -> onUpdateSchedule(schedule.copy(dayOfWeek = dow)) }
            )
        }

        // Clock time row (strictly hidden for Instant / ON_CHANGE)
        AnimatedVisibility(visible = schedule.mode != BackupScheduleMode.ON_CHANGE) {
            val timeFieldLabel = when (schedule.mode) {
                BackupScheduleMode.EVERY_6_HOURS -> "শুরুর সময় (প্রতি ৬ ঘণ্টা):"
                BackupScheduleMode.EVERY_12_HOURS -> "শুরুর সময় (প্রতি ১২ ঘণ্টা):"
                BackupScheduleMode.DAILY -> "প্রতিদিন ব্যাকআপের সময়:"
                BackupScheduleMode.WEEKLY -> "প্রতি ${BackupScheduleCalculator.formatWeekdayFullBn(schedule.dayOfWeek)} সময়:"
                BackupScheduleMode.ON_CHANGE -> ""
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = timeFieldLabel,
                    fontSize = 10.5.sp,
                    color = SlateText,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                FilledTonalButton(
                    onClick = { showTimePicker = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("settings_backup_time_btn_${kind.name.lowercase()}")
                ) {
                    Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(
                        text = BackupScheduleCalculator.formatTime12hBn(schedule.hour, schedule.minute),
                        fontSize = 10.5.sp
                    )
                }
            }
        }

        val scheduleHint = when {
            !enabled -> "সুইচ বন্ধ আছে · চালু করলে \"$activeBadgeText\" নিয়মে চলবে"
            schedule.mode == BackupScheduleMode.ON_CHANGE ->
                "ডাটা বদলালেই সাথে সাথে ব্যাকআপ হবে (আলাদা সময়ের দরকার নেই)"
            else -> "পরবর্তী ব্যাকআপ: ${BackupScheduleCalculator.formatNextRunBn(schedule)}"
        }
        Text(
            text = scheduleHint,
            fontSize = 10.sp,
            lineHeight = 13.5.sp,
            color = if (enabled) TealDark else SlateMuted
        )
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = schedule.hour,
            initialMinute = schedule.minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp),
            title = {
                Text(
                    "$titleBn · ${schedule.mode.shortBn} সময়",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TimePicker(state = pickerState)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            8 to 0 to "সকাল ৮:০০",
                            14 to 0 to "দুপুর ২:০০",
                            20 to 0 to "রাত ৮:০০",
                            22 to 0 to "রাত ১০:০০"
                        ).forEach { (hm, label) ->
                            FilledTonalButton(
                                onClick = {
                                    val nextMode = if (schedule.mode == BackupScheduleMode.ON_CHANGE) {
                                        BackupScheduleMode.DAILY
                                    } else {
                                        schedule.mode
                                    }
                                    onUpdateSchedule(
                                        schedule.copy(
                                            mode = nextMode,
                                            hour = hm.first,
                                            minute = hm.second
                                        )
                                    )
                                    showTimePicker = false
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(label, fontSize = 10.5.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nextMode = if (schedule.mode == BackupScheduleMode.ON_CHANGE) {
                            BackupScheduleMode.DAILY
                        } else {
                            schedule.mode
                        }
                        onUpdateSchedule(
                            schedule.copy(
                                mode = nextMode,
                                hour = pickerState.hour,
                                minute = pickerState.minute
                            )
                        )
                        showTimePicker = false
                    },
                    modifier = Modifier.testTag("settings_backup_time_confirm_btn")
                ) { Text("সেট করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
internal fun CsvHeaderStyleSelector(
    selectedStyle: CsvHeaderStyle,
    onSelectStyle: (CsvHeaderStyle) -> Unit,
    @Suppress("UNUSED_PARAMETER") segmentBackgroundColor: Color = Color.White
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CompactOptionDropdown(
            label = "CSV কলাম হেডার ফরম্যাট",
            valueText = selectedStyle.shortBn,
            options = CsvHeaderStyle.entries,
            isSelected = { it == selectedStyle },
            optionLabel = { style -> "${style.shortBn} · ${style.previewBn}" },
            testTag = "settings_csv_header_dropdown",
            optionTestTag = { style -> "settings_csv_header_${style.id}" },
            onSelect = onSelectStyle
        )
        Text(
            text = "উদাহরণ: ${selectedStyle.previewBn}",
            fontSize = 10.sp,
            color = SlateMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsSectionPillTabBar(
    tabs: List<Triple<String, ImageVector, String>>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, (label, icon, tag) ->
                val selected = idx == selectedIndex
                Surface(
                    color = if (selected) TealPrimary else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectTab(idx) }
                        .testTag(tag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) Color.White else SlateMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else SlateText,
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
internal fun BackupStatusBadgePill(
    label: String,
    active: Boolean,
    activeBg: Color = TealSoft,
    activeBorder: Color = TealPrimary.copy(alpha = 0.35f),
    activeText: Color = TealDark
) {
    Surface(
        color = if (active) activeBg else SlateBg,
        border = BorderStroke(1.dp, if (active) activeBorder else SlateOutline),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) activeText else SlateMuted,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AutoBackupTierCard(
    title: String,
    subtitle: String,
    tagText: String,
    icon: ImageVector,
    iconBgColor: Color,
    iconTintColor: Color,
    borderColor: Color,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    checked: Boolean,
    switchEnabled: Boolean = true,
    switchTestTag: String,
    onCheckedChange: (Boolean) -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        color = containerColor,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = iconBgColor,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = iconTintColor,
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
                            text = title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = if (checked) iconBgColor else SlateBg,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(
                                0.75.dp,
                                if (checked) iconTintColor.copy(alpha = 0.35f) else SlateOutline
                            )
                        ) {
                            Text(
                                text = tagText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (checked) iconTintColor else SlateMuted,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = SlateMuted,
                        lineHeight = 14.5.sp
                    )
                }
                Switch(
                    checked = checked,
                    enabled = switchEnabled,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag(switchTestTag)
                )
            }

            content()
        }
    }
}

@Composable
internal fun SettingsAutoBackupContent(
    backupStatus: AutoBackupStatus,
    isAdmin: Boolean = true,
    legacyMigrationHidden: Boolean = false,
    onOpenLegacyDriveMigration: () -> Unit = {},
    onSetLegacyMigrationHidden: (Boolean) -> Unit = {},
    onBackupNowAll: () -> Unit,
    onBackupLocalNow: () -> Unit,
    onToggleDriveSync: (Boolean) -> Unit = {},
    onSelectDriveSyncIdleDelaySec: (Int) -> Unit = {},
    onSyncDriveNow: () -> Unit = {},
    onRestoreAllFromDrive: () -> Unit = {},
    onTogglePhotoSync: (Boolean) -> Unit = {},
    onSyncPhotosNow: () -> Unit = {},
    onImportPhotosFromDrive: () -> Unit = {},
    onOpenPhotoArchive: () -> Unit = {},
    rawImportDriveStatus: com.kgps.result.backup.RawImportDriveStatus = com.kgps.result.backup.RawImportDriveStatus(),
    onSelectRawImportRetentionDays: (Int) -> Unit = {},
    onSyncRawImportBackup: () -> Unit = {},
    onBackupDriveNow: () -> Unit,
    onToggleSecondaryDriveBackup: (Boolean) -> Unit = {},
    onPickSecondaryDriveEmail: () -> Unit = {},
    onClearSecondaryDriveEmail: () -> Unit = {},
    onBackupSecondaryDriveNow: () -> Unit = {},
    onBackupCsvNow: () -> Unit,
    onToggleLocalAutoBackup: (Boolean) -> Unit,
    onPickLocalFolder: () -> Unit,
    onShowLocalSnapshots: () -> Unit,
    onToggleDriveAutoBackup: (Boolean) -> Unit,
    onShowDriveBackups: () -> Unit,
    onToggleCsvAutoBackup: (Boolean) -> Unit,
    onPickCsvFolder: () -> Unit,
    onShowCsvSnapshots: () -> Unit,
    onSelectCsvHeaderStyle: (CsvHeaderStyle) -> Unit,
    onSelectCsvBackupFormat: (CsvBackupFormat) -> Unit,
    onUpdateBackupSchedule: (BackupSystemKind, BackupScheduleConfig) -> Unit,
    onUpdateBackupRetentionMode: (BackupSystemKind, BackupFileRetentionMode) -> Unit = { _, _ -> },
    formatTime: (Long) -> String,
    activeSubPage: String? = null,
    onOpenSubPage: ((String) -> Unit)? = null
) {
    val ctx = LocalContext.current
    val photoVersion by StudentPhotoStore.photoVersion.collectAsStateWithLifecycle()
    val localPhotoSummary = remember(photoVersion) { StudentPhotoStore.localPhotoSummary(ctx) }
    val anyDriveBusy = backupStatus.driveBusy || backupStatus.driveSyncBusy ||
        backupStatus.secondaryDriveBusy || backupStatus.photoSyncBusy || backupStatus.photoImportBusy
    val syncBadge = remember(backupStatus) { resolveTopSyncBadgeInfo(backupStatus) }
    var pendingClearSecondaryEmail by remember { mutableStateOf(false) }
    var activeBackupTab by remember { mutableStateOf(0) }
    val isChromeDrillDown = onOpenSubPage != null
    val isChromeMenu = isChromeDrillDown && activeSubPage == null
    val backupTabs = remember {
        listOf(
            Triple("সিঙ্ক", Icons.Rounded.Sync, "settings_backup_tab_sync"),
            Triple("পূর্ণ ব্যাকআপ", Icons.Rounded.CloudDone, "settings_backup_tab_full"),
            Triple("লোকাল ও CSV", Icons.Rounded.SdStorage, "settings_backup_tab_local")
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!isChromeDrillDown || isChromeMenu) {
        // Quick Action & Live Sync Summary Card
        Surface(
            color = TealSoft,
            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "ব্যাকআপ ও সিঙ্ক নিয়ন্ত্রণ প্যানেল",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = TealDark
                        )
                        Text(
                            text = "প্রতিটি স্তর আলাদা কার্ডে সাজানো — প্রয়োজনে প্রতিটি সক্রিয়/বন্ধ করুন",
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                    BackupStatusBadgePill(
                        label = syncBadge.labelBn,
                        active = syncBadge.state != TopSyncBadgeState.DISABLED &&
                            syncBadge.state != TopSyncBadgeState.ERROR,
                        activeBg = if (syncBadge.state == TopSyncBadgeState.PENDING || syncBadge.state == TopSyncBadgeState.NOT_SYNCED) {
                            AmberBg
                        } else Color.White,
                        activeBorder = if (syncBadge.state == TopSyncBadgeState.PENDING || syncBadge.state == TopSyncBadgeState.NOT_SYNCED) {
                            AmberBorder
                        } else TealPrimary.copy(alpha = 0.4f),
                        activeText = if (syncBadge.state == TopSyncBadgeState.ERROR) {
                            RoseDanger
                        } else if (syncBadge.state == TopSyncBadgeState.PENDING || syncBadge.state == TopSyncBadgeState.NOT_SYNCED) {
                            AmberNotice
                        } else TealDark
                    )
                }

                Button(
                    onClick = onBackupNowAll,
                    enabled = !anyDriveBusy,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_backup_both_now_btn")
                ) {
                    if (anyDriveBusy) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                    } else {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                    }
                    Text(
                        text = "এখনই সব ব্যাকআপ ও সিঙ্ক (লোকাল · Drive · ${backupStatus.csvBackupFormat.shortBn})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        }

        if (isChromeMenu) {
            val localPhotoKbMenu = ((localPhotoSummary.totalBytes.coerceAtLeast(0L) + 512L) / 1024L).coerceAtLeast(0L)
            ChromePreferenceGroup {
                ChromePreferenceRow(
                    title = "Drive মডুলার সিঙ্ক",
                    subtitle = if (backupStatus.driveSyncEnabled) {
                        "চালু · বিরতি ${formatDriveSyncIdleOptionLabelBn(backupStatus.driveSyncIdleDelaySec)}"
                    } else {
                        "বন্ধ · চালু করতে ট্যাপ করুন"
                    },
                    icon = Icons.Rounded.Sync,
                    badgeText = if (backupStatus.driveSyncEnabled) "চালু" else "বন্ধ",
                    badgeColor = if (backupStatus.driveSyncEnabled) EmeraldGrade else SlateMuted,
                    badgeContainerColor = if (backupStatus.driveSyncEnabled) TealSoft else SlateBg,
                    testTag = "settings_backup_menu_modular",
                    onClick = { onOpenSubPage?.invoke("modular") }
                )
                ChromeRowDivider()
                ChromePreferenceRow(
                    title = "শিক্ষার্থীর ছবি ব্যাকআপ",
                    subtitle = "${if (backupStatus.photoSyncEnabled) "চালু" else "বন্ধ"} · ${bn(localPhotoSummary.count.toString())}টি ছবি (${bn(localPhotoKbMenu.toString())} KB)",
                    icon = Icons.Rounded.PhotoLibrary,
                    iconTint = EmeraldGrade,
                    badgeText = if (backupStatus.photoSyncEnabled) "চালু" else "বন্ধ",
                    badgeColor = if (backupStatus.photoSyncEnabled) EmeraldGrade else SlateMuted,
                    badgeContainerColor = if (backupStatus.photoSyncEnabled) EmeraldSoft else SlateBg,
                    testTag = "settings_backup_menu_photos",
                    onClick = { onOpenSubPage?.invoke("photos") }
                )
                ChromeRowDivider()
                ChromePreferenceRow(
                    title = "পূর্ণ ব্যাকআপ",
                    subtitle = "প্রাইমারি: ${if (backupStatus.driveEnabled) "চালু" else "বন্ধ"} · সেকেন্ডারি: ${if (backupStatus.secondaryDriveEnabled) "চালু" else "বন্ধ"}",
                    icon = Icons.Rounded.CloudDone,
                    iconTint = SkyInfo,
                    badgeText = backupStatus.driveSchedule.mode.shortBn,
                    testTag = "settings_backup_menu_drive",
                    onClick = { onOpenSubPage?.invoke("drive") }
                )
                ChromeRowDivider()
                ChromePreferenceRow(
                    title = "লোকাল (JSON)",
                    subtitle = "${if (backupStatus.localEnabled) "চালু" else "বন্ধ"} · ${backupStatus.localSchedule.mode.shortBn} · ${bn(backupStatus.localSnapshots.size.toString())} স্ন্যাপশট",
                    icon = Icons.Rounded.SdStorage,
                    badgeText = if (backupStatus.localEnabled) "চালু" else "বন্ধ",
                    badgeColor = if (backupStatus.localEnabled) TealDark else SlateMuted,
                    badgeContainerColor = if (backupStatus.localEnabled) TealSoft else SlateBg,
                    testTag = "settings_backup_menu_local",
                    onClick = { onOpenSubPage?.invoke("local") }
                )
                ChromeRowDivider()
                ChromePreferenceRow(
                    title = "CSV/Excel",
                    subtitle = "${if (backupStatus.csvEnabled) "চালু" else "বন্ধ"} · ${backupStatus.csvBackupFormat.shortBn} · ${backupStatus.csvHeaderStyle.labelBn}",
                    icon = Icons.Rounded.TableChart,
                    iconTint = EmeraldGrade,
                    badgeText = backupStatus.csvBackupFormat.shortBn,
                    testTag = "settings_backup_menu_csv",
                    onClick = { onOpenSubPage?.invoke("csv") }
                )
            }
        } else {
            if (!isChromeDrillDown) {
                SettingsSectionPillTabBar(
                    tabs = backupTabs,
                    selectedIndex = activeBackupTab,
                    onSelectTab = { activeBackupTab = it }
                )
            }

            val effectiveSections: List<String> = if (isChromeDrillDown) {
                listOf(activeSubPage.orEmpty())
            } else {
                when (activeBackupTab) {
                    0 -> listOf("modular", "photos")
                    1 -> listOf("drive")
                    else -> listOf("local", "csv")
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if ("modular" in effectiveSections) {
        // Card 1: Primary Google Drive Modular Incremental Sync (Idle-debounced chunks, Data-only)
        AutoBackupTierCard(
            title = "প্রাইমারি Drive মডুলার সিঙ্ক",
            subtitle = "প্রোফাইল, শ্রেণির শিক্ষার্থী, নম্বর, রিটার্ন, ফর্ম ও টুলসের পরিবর্তিত অংশ সিঙ্ক হয় (ছবি ছাড়া হালকা ব্যাকআপ)",
            tagText = "তাৎক্ষণিক সিঙ্ক",
            icon = Icons.Rounded.Sync,
            iconBgColor = TealSoft,
            iconTintColor = TealPrimary,
            borderColor = TealPrimary.copy(alpha = 0.42f),
            checked = backupStatus.driveSyncEnabled,
            switchEnabled = !backupStatus.driveSyncBusy,
            switchTestTag = "settings_drive_sync_switch",
            onCheckedChange = onToggleDriveSync
        ) {
            if (backupStatus.lastDriveSyncMs > 0L) {
                Surface(
                    color = TealSoft.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "সর্বশেষ সিঙ্ক: ${formatTime(backupStatus.lastDriveSyncMs)}" +
                            if (backupStatus.lastDriveSyncSummary.isNotBlank()) " · ${backupStatus.lastDriveSyncSummary}" else "",
                        fontSize = 11.sp,
                        color = EmeraldGrade,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
            if (!backupStatus.lastDriveSyncError.isNullOrBlank()) {
                Surface(
                    color = RoseBg,
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = backupStatus.lastDriveSyncError,
                        fontSize = 10.5.sp,
                        color = RoseDanger,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            // Idle-After-Edit Interval Selector (10s / 15s / 30s / 1m)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "এডিট থামার পর অটো সিঙ্ক বিরতি:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateText
                        )
                    }
                    CompactOptionDropdown(
                        label = "বিরতির সময়কাল",
                        valueText = formatDriveSyncIdleOptionLabelBn(backupStatus.driveSyncIdleDelaySec),
                        options = DRIVE_SYNC_IDLE_OPTIONS_SEC,
                        isSelected = { backupStatus.driveSyncIdleDelaySec == it },
                        optionLabel = { formatDriveSyncIdleOptionLabelBn(it) },
                        onSelect = onSelectDriveSyncIdleDelaySec,
                        enabled = backupStatus.driveSyncEnabled,
                        testTag = "settings_sync_idle_dropdown",
                        optionTestTag = { sec -> "settings_sync_idle_${sec}s" }
                    )
                    Text(
                        text = "এডিট করার পর ${formatDriveSyncIdleOptionLabelBn(backupStatus.driveSyncIdleDelaySec)} আর কোনো পরিবর্তন না হলে একবারে Drive-এ সিঙ্ক হবে।",
                        fontSize = 10.sp,
                        color = TealDark,
                        lineHeight = 14.sp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = onSyncDriveNow,
                    enabled = !backupStatus.driveSyncBusy && !backupStatus.driveBusy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_sync_drive_now_btn")
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp))
                    Text(
                        if (backupStatus.driveSyncBusy) "সিঙ্ক হচ্ছে..." else "এখনই সিঙ্ক",
                        fontSize = 11.5.sp,
                        maxLines = 1
                    )
                }
                FilledTonalButton(
                    onClick = onRestoreAllFromDrive,
                    enabled = !backupStatus.driveSyncBusy && !backupStatus.driveBusy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_restore_drive_all_btn")
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("Drive থেকে রিস্টোর", fontSize = 11.5.sp, maxLines = 1)
                }
            }
        }
                }
                if ("photos" in effectiveSections) {
        // Card 1B: Dedicated Google Drive Student Photo Sub-Backup & Archive (separate from JSON/data sync)
        val localPhotoKb = ((localPhotoSummary.totalBytes.coerceAtLeast(0L) + 512L) / 1024L).coerceAtLeast(0L)
        AutoBackupTierCard(
            title = "শিক্ষার্থীর ছবি সাব-ব্যাকআপ (Google Drive)",
            subtitle = "তথ্য ব্যাকআপ থেকে আলাদা: শিক্ষাবর্ষ/শ্রেণি অনুযায়ী ১ বার জমা থাকে, প্রমোশনে কপি হয় না — ১টি ছবি বদলালে শুধু সেটিই সিঙ্ক হয়",
            tagText = "আলাদা ছবি সিঙ্ক",
            icon = Icons.Rounded.PhotoLibrary,
            iconBgColor = EmeraldSoft,
            iconTintColor = EmeraldGrade,
            borderColor = EmeraldGrade.copy(alpha = 0.4f),
            checked = backupStatus.photoSyncEnabled,
            switchEnabled = !backupStatus.photoSyncBusy && !backupStatus.photoImportBusy,
            switchTestTag = "settings_photo_sync_switch",
            onCheckedChange = onTogglePhotoSync
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (localPhotoSummary.count > 0) {
                            "ফোনে সংরক্ষিত ছবি: ${bn(localPhotoSummary.count.toString())}টি (মোট ${bn(localPhotoKb.toString())} KB · প্রতিটি ৩০০px হালকা JPG)"
                        } else {
                            "এই ডিভাইসে এখনো কোনো শিক্ষার্থীর ছবি নেই (প্রয়োজনে নিচ থেকে Drive থেকে আনুন)"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = SlateText
                    )
                    Text(
                        text = "Drive ফোল্ডার: PathShala Backups/student_photos/<শিক্ষাবর্ষ>/<শ্রেণি>",
                        fontSize = 10.sp,
                        color = TealDark
                    )
                }
            }

            if (backupStatus.lastPhotoSyncMs > 0L || backupStatus.lastPhotoSyncSummary.isNotBlank()) {
                Surface(
                    color = TealSoft.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val timePart = if (backupStatus.lastPhotoSyncMs > 0L) "সর্বশেষ: ${formatTime(backupStatus.lastPhotoSyncMs)}" else ""
                    val sumPart = backupStatus.lastPhotoSyncSummary
                    val combinedText = listOf(timePart, sumPart).filter { it.isNotBlank() }.joinToString(" · ")
                    Text(
                        text = combinedText,
                        fontSize = 11.sp,
                        color = EmeraldGrade,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            if (!backupStatus.lastPhotoSyncError.isNullOrBlank()) {
                Surface(
                    color = RoseBg,
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = backupStatus.lastPhotoSyncError,
                        fontSize = 10.5.sp,
                        color = RoseDanger,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = onSyncPhotosNow,
                    enabled = !backupStatus.photoSyncBusy && !backupStatus.photoImportBusy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_photo_sync_now_btn")
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp))
                    Text(
                        if (backupStatus.photoSyncBusy) "সিঙ্ক হচ্ছে..." else "এখনই সিঙ্ক",
                        fontSize = 11.5.sp,
                        maxLines = 1
                    )
                }
                FilledTonalButton(
                    onClick = onImportPhotosFromDrive,
                    enabled = !backupStatus.photoSyncBusy && !backupStatus.photoImportBusy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1.1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_photo_import_btn")
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp))
                    Text(
                        if (backupStatus.photoImportBusy) "আনা হচ্ছে..." else "Drive থেকে আনুন",
                        fontSize = 11.5.sp,
                        maxLines = 1
                    )
                }
            }

            FilledTonalButton(
                onClick = onOpenPhotoArchive,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_photo_archive_btn")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.size(6.dp))
                Text(
                    text = "ছবির আর্কাইভ দেখুন (সব বছর, শ্রেণি ও প্রাক্তন)",
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Dedicated Google Drive Raw Scan / CSV Text Backup File (default 30 days)
        SettingsRawImportBackupCard(
            status = rawImportDriveStatus,
            onSelectRetentionDays = onSelectRawImportRetentionDays,
            onSyncNow = onSyncRawImportBackup,
            formatTime = formatTime
        )

        // Legacy / Other Google Drive Restore (with Photos) — auto-hides into collapsible row after completion
        LegacyDriveMigrationCollapsibleCard(
            isAdmin = isAdmin,
            isHidden = legacyMigrationHidden,
            busy = anyDriveBusy,
            onOpenMigration = onOpenLegacyDriveMigration,
            onSetHidden = onSetLegacyMigrationHidden
        )
                }
                if ("drive" in effectiveSections) {
        // Card 2: Primary Google Drive Periodic Full-File Backup (pure backup, NOT sync)
        AutoBackupTierCard(
            title = "প্রাইমারি পূর্ণ এক-ফাইল ব্যাকআপ",
            subtitle = "নির্দিষ্ট সময় পরপর সবকিছুর ১টি পূর্ণাঙ্গ JSON ফাইল Google Drive-এ সংরক্ষণ (এটি sync নয়)",
            tagText = "পূর্ণ ফাইল",
            icon = Icons.Rounded.CloudDone,
            iconBgColor = SkyInfo.copy(alpha = 0.14f),
            iconTintColor = SkyInfo,
            borderColor = SlateOutline,
            checked = backupStatus.driveEnabled,
            switchEnabled = !backupStatus.driveBusy,
            switchTestTag = "settings_drive_backup_switch",
            onCheckedChange = onToggleDriveAutoBackup
        ) {
            if (backupStatus.lastDriveBackupMs > 0L) {
                Text(
                    text = "সর্বশেষ: ${formatTime(backupStatus.lastDriveBackupMs)} (${backupStatus.lastDriveFileName})",
                    fontSize = 10.5.sp,
                    color = EmeraldGrade,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!backupStatus.lastDriveError.isNullOrBlank()) {
                Surface(
                    color = RoseBg,
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        backupStatus.lastDriveError,
                        fontSize = 10.5.sp,
                        color = RoseDanger,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            BackupScheduleControl(
                kind = BackupSystemKind.DRIVE,
                titleBn = "প্রাইমারি পূর্ণ এক-ফাইল ব্যাকআপ",
                schedule = backupStatus.driveSchedule,
                enabled = backupStatus.driveEnabled,
                segmentBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                allowedModes = listOf(
                    BackupScheduleMode.EVERY_6_HOURS,
                    BackupScheduleMode.EVERY_12_HOURS,
                    BackupScheduleMode.DAILY,
                    BackupScheduleMode.WEEKLY
                ),
                onUpdateSchedule = { cfg -> onUpdateBackupSchedule(BackupSystemKind.DRIVE, cfg) }
            )

            BackupRetentionModeSelector(
                kind = BackupSystemKind.DRIVE,
                selectedMode = backupStatus.driveRetentionMode,
                enabled = backupStatus.driveEnabled,
                segmentBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                onSelectMode = { mode -> onUpdateBackupRetentionMode(BackupSystemKind.DRIVE, mode) }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = onShowDriveBackups,
                    enabled = !backupStatus.driveBusy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1.35f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("Drive তালিকা ও রিস্টোর", fontSize = 11.sp, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onBackupDriveNow,
                    enabled = !backupStatus.driveBusy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(0.85f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_backup_drive_now_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(3.dp))
                    Text("এখনই", fontSize = 11.sp, maxLines = 1)
                }
            }
        }

        // Card 3: Secondary Email Periodic Full-File Backup ONLY (NOT sync)
        AutoBackupTierCard(
            title = "সেকেন্ডারি ইমেইল পূর্ণ ব্যাকআপ",
            subtitle = "নির্দিষ্ট সময় পরপর আরেকটি আলাদা Gmail Drive-এ ১ ফাইল পূর্ণ ব্যাকআপ (শুধু ব্যাকআপ, sync নয়)",
            tagText = "দ্বিতীয় Gmail",
            icon = Icons.Rounded.Email,
            iconBgColor = AmberBg,
            iconTintColor = AmberNotice,
            borderColor = if (backupStatus.secondaryDriveEnabled) AmberBorder else SlateOutline,
            checked = backupStatus.secondaryDriveEnabled,
            switchEnabled = !backupStatus.secondaryDriveBusy,
            switchTestTag = "settings_secondary_drive_switch",
            onCheckedChange = onToggleSecondaryDriveBackup
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("নির্বাচিত সেকেন্ডারি Gmail", fontSize = 10.sp, color = SlateMuted)
                        Text(
                            text = backupStatus.secondaryDriveEmail.ifBlank { "কোনো সেকেন্ডারি Gmail নির্বাচিত নয়" },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (backupStatus.secondaryDriveEmail.isNotBlank()) TealDark else SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (backupStatus.secondaryDriveEmail.isNotBlank()) {
                        IconButton(
                            onClick = { pendingClearSecondaryEmail = true },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "সেকেন্ডারি ইমেইল সরান", tint = SlateMuted)
                        }
                    }
                }
            }
            if (pendingClearSecondaryEmail) {
                BiometricDeleteConfirmDialog(
                    title = "সেকেন্ডারি Gmail সরাবেন?",
                    description = "“${backupStatus.secondaryDriveEmail}” অ্যাকাউন্টটি সেকেন্ডারি Google Drive ব্যাকআপ তালিকা থেকে সরানো হবে।",
                    warningDescription = "সেকেন্ডারি ব্যাকআপ Gmail সরাতে ডাবল ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন করুন।",
                    confirmButtonTestTag = "settings_confirm_clear_secondary_email",
                    onDismiss = { pendingClearSecondaryEmail = false },
                    onConfirmedDelete = onClearSecondaryDriveEmail
                )
            }

            if (backupStatus.secondaryDriveNeedsConsent) {
                Text(
                    text = "এই ইমেইলের Google Drive অনুমতি এখনও দেওয়া হয়নি — \"এখনই ব্যাকআপ\" বা সুইচ চালু করলে লগইন/অনুমতির পর্দা খুলবে।",
                    fontSize = 10.5.sp,
                    color = AmberNotice
                )
            }
            if (backupStatus.lastSecondaryDriveBackupMs > 0L) {
                Text(
                    "সর্বশেষ: ${formatTime(backupStatus.lastSecondaryDriveBackupMs)} (${backupStatus.lastSecondaryDriveFileName})",
                    fontSize = 10.5.sp,
                    color = EmeraldGrade,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!backupStatus.lastSecondaryDriveError.isNullOrBlank()) {
                Surface(
                    color = RoseBg,
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        backupStatus.lastSecondaryDriveError,
                        fontSize = 10.5.sp,
                        color = RoseDanger,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            BackupScheduleControl(
                kind = BackupSystemKind.SECONDARY_DRIVE,
                titleBn = "সেকেন্ডারি ইমেইল পূর্ণ ব্যাকআপ",
                schedule = backupStatus.secondaryDriveSchedule,
                enabled = backupStatus.secondaryDriveEnabled,
                segmentBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                allowedModes = listOf(
                    BackupScheduleMode.EVERY_6_HOURS,
                    BackupScheduleMode.EVERY_12_HOURS,
                    BackupScheduleMode.DAILY,
                    BackupScheduleMode.WEEKLY
                ),
                onUpdateSchedule = { cfg -> onUpdateBackupSchedule(BackupSystemKind.SECONDARY_DRIVE, cfg) }
            )

            BackupRetentionModeSelector(
                kind = BackupSystemKind.SECONDARY_DRIVE,
                selectedMode = backupStatus.secondaryDriveRetentionMode,
                enabled = backupStatus.secondaryDriveEnabled,
                segmentBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                onSelectMode = { mode -> onUpdateBackupRetentionMode(BackupSystemKind.SECONDARY_DRIVE, mode) }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = onPickSecondaryDriveEmail,
                    enabled = !backupStatus.secondaryDriveBusy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_pick_secondary_email_btn")
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("Gmail বাছুন / যোগ", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onBackupSecondaryDriveNow,
                    enabled = !backupStatus.secondaryDriveBusy && backupStatus.secondaryDriveEmail.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(0.95f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_backup_secondary_now_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(3.dp))
                    Text("এখনই ব্যাকআপ", fontSize = 11.sp, maxLines = 1)
                }
            }
        }
                }
                if ("local" in effectiveSections) {
        // Card 4: Local Device JSON Auto Backup
        AutoBackupTierCard(
            title = "লোকাল ডিভাইস (JSON)",
            subtitle = backupStatus.localFolderLabel,
            tagText = "ফোন স্টোরেজ",
            icon = Icons.Rounded.SdStorage,
            iconBgColor = TealSoft,
            iconTintColor = TealDark,
            borderColor = SlateOutline,
            checked = backupStatus.localEnabled,
            switchTestTag = "settings_local_backup_switch",
            onCheckedChange = onToggleLocalAutoBackup
        ) {
            if (backupStatus.lastLocalBackupMs > 0L) {
                Text(
                    "সর্বশেষ: ${formatTime(backupStatus.lastLocalBackupMs)} (${backupStatus.lastLocalFileName})",
                    fontSize = 10.5.sp,
                    color = EmeraldGrade,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!backupStatus.lastLocalError.isNullOrBlank()) {
                Text("ত্রুটি: ${backupStatus.lastLocalError}", fontSize = 10.5.sp, color = RoseDanger)
            }

            BackupScheduleControl(
                kind = BackupSystemKind.LOCAL,
                titleBn = "লোকাল JSON ব্যাকআপ",
                schedule = backupStatus.localSchedule,
                enabled = backupStatus.localEnabled,
                segmentBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                onUpdateSchedule = { cfg -> onUpdateBackupSchedule(BackupSystemKind.LOCAL, cfg) }
            )

            BackupRetentionModeSelector(
                kind = BackupSystemKind.LOCAL,
                selectedMode = backupStatus.localRetentionMode,
                enabled = backupStatus.localEnabled,
                segmentBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                onSelectMode = { mode -> onUpdateBackupRetentionMode(BackupSystemKind.LOCAL, mode) }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = onPickLocalFolder,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier.weight(0.95f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(3.dp))
                    Text("ফোল্ডার", fontSize = 11.sp, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onShowLocalSnapshots,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1.15f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(3.dp))
                    Text("স্ন্যাপশট (${bn(backupStatus.localSnapshots.size.toString())})", fontSize = 11.sp, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onBackupLocalNow,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_backup_local_now_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(2.dp))
                    Text("এখনই", fontSize = 11.sp, maxLines = 1)
                }
            }
        }
                }
                if ("csv" in effectiveSections) {
        // Card 5: CSV / Multi-Sheet Excel Auto Backup
        AutoBackupTierCard(
            title = "CSV / Excel অটো ব্যাকআপ",
            subtitle = backupStatus.csvFolderLabel,
            tagText = backupStatus.csvBackupFormat.shortBn,
            icon = Icons.Rounded.TableChart,
            iconBgColor = EmeraldSoft,
            iconTintColor = EmeraldGrade,
            borderColor = SlateOutline,
            checked = backupStatus.csvEnabled,
            switchTestTag = "settings_csv_backup_switch",
            onCheckedChange = onToggleCsvAutoBackup
        ) {
            if (backupStatus.lastCsvBackupMs > 0L) {
                Text(
                    "সর্বশেষ: ${formatTime(backupStatus.lastCsvBackupMs)} (${backupStatus.lastCsvFileName})",
                    fontSize = 10.5.sp,
                    color = EmeraldGrade,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!backupStatus.lastCsvError.isNullOrBlank()) {
                Text("ত্রুটি: ${backupStatus.lastCsvError}", fontSize = 10.5.sp, color = RoseDanger)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HorizontalDivider(color = SlateOutline.copy(alpha = 0.65f))
                CompactOptionDropdown(
                    label = "অটো ব্যাকআপ ফরম্যাট",
                    valueText = backupStatus.csvBackupFormat.shortBn,
                    options = CsvBackupFormat.entries,
                    isSelected = { backupStatus.csvBackupFormat == it },
                    optionLabel = { fmt -> "${fmt.shortBn} · ${fmt.descBn}" },
                    testTag = "settings_csv_auto_fmt_dropdown",
                    optionTestTag = { fmt -> "settings_csv_auto_fmt_${fmt.id}" },
                    onSelect = onSelectCsvBackupFormat
                )
                Text(
                    text = backupStatus.csvBackupFormat.descBn,
                    fontSize = 10.sp,
                    color = TealDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            BackupScheduleControl(
                kind = BackupSystemKind.CSV,
                titleBn = "CSV / Excel অটো ব্যাকআপ",
                schedule = backupStatus.csvSchedule,
                enabled = backupStatus.csvEnabled,
                segmentBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                onUpdateSchedule = { cfg -> onUpdateBackupSchedule(BackupSystemKind.CSV, cfg) }
            )

            BackupRetentionModeSelector(
                kind = BackupSystemKind.CSV,
                selectedMode = backupStatus.csvRetentionMode,
                enabled = backupStatus.csvEnabled,
                segmentBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                onSelectMode = { mode -> onUpdateBackupRetentionMode(BackupSystemKind.CSV, mode) }
            )

            HorizontalDivider(color = SlateOutline.copy(alpha = 0.65f))

            CsvHeaderStyleSelector(
                selectedStyle = backupStatus.csvHeaderStyle,
                onSelectStyle = onSelectCsvHeaderStyle,
                segmentBackgroundColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = onPickCsvFolder,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(3.dp))
                    Text("ফোল্ডার", fontSize = 11.sp, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onShowCsvSnapshots,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1.05f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_csv_snapshots_btn")
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(3.dp))
                    Text("ফাইল (${bn(backupStatus.csvSnapshots.size.toString())})", fontSize = 11.sp, maxLines = 1)
                }
                Button(
                    onClick = onBackupCsvNow,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_backup_csv_now_btn")
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(2.dp))
                    Text("এক্সপোর্ট", fontSize = 11.sp, maxLines = 1)
                }
            }
        }
                }
            }
        }
    }
}

@Composable
private fun BackupRetentionModeSelector(
    kind: BackupSystemKind,
    selectedMode: BackupFileRetentionMode,
    enabled: Boolean,
    @Suppress("UNUSED_PARAMETER") segmentBackgroundColor: Color,
    onSelectMode: (BackupFileRetentionMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CompactOptionDropdown(
            label = "ফাইল সংরক্ষণ মোড",
            valueText = selectedMode.shortBn,
            options = BackupFileRetentionMode.entries,
            isSelected = { selectedMode == it },
            optionLabel = { mode -> "${mode.shortBn} · ${mode.descBn}" },
            enabled = true,
            testTag = "settings_backup_retention_dropdown_${kind.name.lowercase()}",
            optionTestTag = { mode -> "settings_backup_retention_${kind.name.lowercase()}_${mode.id}" },
            onSelect = onSelectMode
        )
        Text(
            text = selectedMode.descBn,
            fontSize = 10.sp,
            color = if (enabled) TealDark else SlateMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun SettingsCsvJsonContent(
    permissions: TeacherPermissions,
    isAdmin: Boolean,
    availableClassIds: List<Int> = activeClassIds(),
    studentCountByClass: Map<Int, Int>,
    csvHeaderStyle: CsvHeaderStyle,
    onSelectCsvHeaderStyle: (CsvHeaderStyle) -> Unit,
    onInstantCsvExport: () -> Unit,
    onExportAllPdf: () -> Unit,
    onEmailAllPdf: () -> Unit = {},
    onExportAllCsvSingleFile: () -> Unit,
    onExportExcelMultiTab: () -> Unit,
    onExportCsvForClass: (Int) -> Unit,
    onExportCsvTemplateForClass: (Int) -> Unit,
    onExportPerClassCsvZip: () -> Unit,
    onOpenSmartCsvImport: () -> Unit,
    onOpenBasicStudentImport: () -> Unit = {},
    onPickCsvFile: () -> Unit,
    onExportJson: () -> Unit,
    onRestoreJsonFile: () -> Unit,
    activeSubPage: String? = null,
    onOpenSubPage: ((String) -> Unit)? = null
) {
    val allowedClasses = remember(permissions, availableClassIds) {
        permissions.effectiveClasses(availableClassIds).ifEmpty { availableClassIds }
    }
    var selectedExportCls by remember(allowedClasses) {
        mutableStateOf(allowedClasses.first())
    }
    var activeDataTab by remember { mutableStateOf(0) }
    val isChromeDrillDown = onOpenSubPage != null
    val isChromeMenu = isChromeDrillDown && activeSubPage == null
    val dataTabs = remember {
        listOf(
            Triple("PDF", Icons.Rounded.PictureAsPdf, "settings_data_tab_pdf"),
            Triple("CSV ও Excel", Icons.Rounded.TableChart, "settings_data_tab_csv"),
            Triple("JSON ব্যাকআপ", Icons.Rounded.Backup, "settings_data_tab_json")
        )
    }

    if (isChromeMenu) {
        ChromePreferenceGroup {
            ChromePreferenceRow(
                title = "PDF রিপোর্ট",
                subtitle = if (permissions.canExportPdf) "সব শিক্ষার্থীর প্রগতি প্রতিবেদন তৈরি ও ইমেইল" else "PDF এক্সপোর্ট অনুমতি নেই",
                icon = Icons.Rounded.PictureAsPdf,
                testTag = "settings_data_menu_pdf",
                onClick = { onOpenSubPage?.invoke("pdf") }
            )
            ChromeRowDivider()
            ChromePreferenceRow(
                title = "CSV এক্সপোর্ট",
                subtitle = "হেডার: ${csvHeaderStyle.labelBn} · ${bn(allowedClasses.size.toString())}টি শ্রেণি · Excel/ZIP",
                icon = Icons.Rounded.TableChart,
                iconTint = EmeraldGrade,
                testTag = "settings_data_menu_csv_export",
                onClick = { onOpenSubPage?.invoke("csv_export") }
            )
            ChromeRowDivider()
            ChromePreferenceRow(
                title = "CSV ইমপোর্ট",
                subtitle = if (permissions.canManageStudents) "স্মার্ট CSV, বেসিক ডেটা ও .xlsx ফাইল ইমপোর্ট" else "শিক্ষার্থী ব্যবস্থাপনা অনুমতি নেই",
                icon = Icons.Rounded.UploadFile,
                testTag = "settings_data_menu_csv_import",
                onClick = { onOpenSubPage?.invoke("csv_import") }
            )
            ChromeRowDivider()
            ChromePreferenceRow(
                title = "JSON ব্যাকআপ ও রিস্টোর",
                subtitle = if (isAdmin) "পূর্ণাঙ্গ JSON এক্সপোর্ট ও ফাইল থেকে রিস্টোর" else "পূর্ণাঙ্গ JSON এক্সপোর্ট (রিস্টোর শুধু অ্যাডমিন)",
                icon = Icons.Rounded.Backup,
                testTag = "settings_data_menu_json",
                onClick = { onOpenSubPage?.invoke("json") }
            )
        }
        return
    }

    val effectiveDataKeys: List<String> = if (isChromeDrillDown) {
        listOf(activeSubPage.orEmpty())
    } else {
        when (activeDataTab) {
            0 -> listOf("pdf")
            1 -> listOf("csv_export", "csv_import")
            else -> listOf("json")
        }
    }

    val bodyContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!isChromeDrillDown) {
                SettingsSectionPillTabBar(
                    tabs = dataTabs,
                    selectedIndex = activeDataTab,
                    onSelectTab = { activeDataTab = it }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if ("pdf" in effectiveDataKeys) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureAsPdf,
                                        contentDescription = "PDF রিপোর্ট",
                                        tint = TealPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "সব শিক্ষার্থীর প্রগতি প্রতিবেদন (PDF)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SlateText
                                        )
                                        Text(
                                            text = "এক ক্লিকে প্রিন্ট বা ইমেইলের জন্য পূর্ণাঙ্গ বুকলেট PDF তৈরি করুন।",
                                            fontSize = 11.sp,
                                            color = SlateMuted
                                        )
                                    }
                                }
                                if (permissions.canExportPdf) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onExportAllPdf,
                                            modifier = Modifier
                                                .weight(1.25f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_all_pdf_btn"),
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("সব শিক্ষার্থীর PDF", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = onEmailAllPdf,
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_all_email_pdf_btn"),
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, TealPrimary),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ইমেইল", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "আপনার অ্যাকাউন্টে PDF এক্সপোর্ট করার অনুমতি নেই।",
                                        fontSize = 11.5.sp,
                                        color = SlateMuted
                                    )
                                }
                            }
                        }
                }
                if ("csv_export" in effectiveDataKeys) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = null,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "CSV ও Excel এক্সপোর্ট",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark
                                    )

                                    CsvHeaderStyleSelector(
                                        selectedStyle = csvHeaderStyle,
                                        onSelectStyle = onSelectCsvHeaderStyle,
                                        segmentBackgroundColor = MaterialTheme.colorScheme.surface
                                    )

                                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.65f))

                                    Button(
                                        onClick = onInstantCsvExport,
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_instant_csv_export_btn")
                                    ) {
                                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(5.dp))
                                        Text("তাৎক্ষণিক এক্সপোর্ট (CSV / Excel বেছে নিন)", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        FilledTonalButton(
                                            onClick = onExportAllCsvSingleFile,
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_csv_all_single_btn")
                                        ) {
                                            Text("সব শ্রেণি ১টি CSV", fontSize = 11.sp, maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = onExportExcelMultiTab,
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp),
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_xlsx_multitab_export_btn")
                                        ) {
                                            Text("Excel (আলাদা শিট)", fontSize = 11.sp, maxLines = 1)
                                        }
                                    }

                                    CompactOptionDropdown(
                                        label = "একক শ্রেণি নির্বাচন",
                                        valueText = "${classShortBn(selectedExportCls)} (${bn((studentCountByClass[selectedExportCls] ?: 0).toString())})",
                                        options = allowedClasses,
                                        isSelected = { selectedExportCls == it },
                                        optionLabel = { c -> "${classShortBn(c)} (${bn((studentCountByClass[c] ?: 0).toString())})" },
                                        onSelect = { selectedExportCls = it },
                                        testTag = "settings_csv_class_dropdown",
                                        optionTestTag = { c -> "settings_csv_class_chip_$c" }
                                    )

                                    val clsLabel = classShortBn(selectedExportCls)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        FilledTonalButton(
                                            onClick = { onExportCsvForClass(selectedExportCls) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_csv_export_btn"),
                                            shape = RoundedCornerShape(50)
                                        ) { Text("$clsLabel শ্রেণি CSV", fontSize = 11.sp, maxLines = 1) }
                                        FilledTonalButton(
                                            onClick = { onExportCsvTemplateForClass(selectedExportCls) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_csv_template_btn"),
                                            shape = RoundedCornerShape(50)
                                        ) { Text("$clsLabel টেমপ্লেট", fontSize = 11.sp, maxLines = 1) }
                                    }

                                    FilledTonalButton(
                                        onClick = onExportPerClassCsvZip,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_csv_zip_export_btn"),
                                        shape = RoundedCornerShape(50)
                                    ) { Text("সব শ্রেণির আলাদা CSV ফাইল (ZIP আর্কাইভ)", fontSize = 11.sp, maxLines = 1) }
                                }
                            }
                        }
                }
                if ("csv_import" in effectiveDataKeys) {
                            if (permissions.canManageStudents) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "CSV ও Excel ইমপোর্ট",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TealDark
                                        )
                                        Button(
                                            onClick = onOpenBasicStudentImport,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_basic_import_btn"),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text("শিক্ষার্থীর পূর্ণাঙ্গ বেসিক ডেটা ইমপোর্ট (.xlsx / CSV)", fontSize = 12.sp)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            FilledTonalButton(
                                                onClick = onOpenSmartCsvImport,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("settings_smart_csv_btn"),
                                                shape = RoundedCornerShape(50)
                                            ) { Text("স্মার্ট CSV ইমপোর্ট", fontSize = 12.sp) }
                                            FilledTonalButton(
                                                onClick = onPickCsvFile,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("settings_pick_csv_btn"),
                                                shape = RoundedCornerShape(50)
                                            ) { Text("CSV / Excel খুলুন", fontSize = 12.sp) }
                                        }
                                    }
                                }
                            } else if (isChromeDrillDown) {
                                Surface(
                                    color = AmberBg,
                                    border = BorderStroke(1.dp, AmberBorder),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "CSV বা Excel ইমপোর্ট করার অনুমতি শুধুমাত্র শিক্ষার্থী ব্যবস্থাপনার অনুমতিপ্রাপ্ত শিক্ষক বা অ্যাডমিনের আছে।",
                                        fontSize = 12.sp,
                                        color = AmberNotice,
                                        lineHeight = 17.sp,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                }
                if ("json" in effectiveDataKeys) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Backup,
                                        contentDescription = "JSON ব্যাকআপ",
                                        tint = TealPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "পূর্ণাঙ্গ JSON ব্যাকআপ ও রিস্টোর",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SlateText
                                        )
                                        Text(
                                            text = "সকল শ্রেণির শিক্ষার্থী, নম্বর, সেটিংস, ফর্ম ও শিক্ষাবর্ষ ১টি JSON ফাইলে সংরক্ষণ বা ফিরিয়ে আনুন।",
                                            fontSize = 11.sp,
                                            color = SlateMuted
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = onExportJson,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_json_export_btn"),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("JSON এক্সপোর্ট", fontSize = 12.sp)
                                    }
                                    if (isAdmin) {
                                        FilledTonalButton(
                                            onClick = onRestoreJsonFile,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_json_restore_btn"),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ফাইল থেকে রিস্টোর", fontSize = 12.sp)
                                        }
                                    }
                                }
                                if (!isAdmin) {
                                    Text(
                                        text = "JSON ফাইল থেকে রিস্টোর শুধুমাত্র বিদ্যালয়ের অ্যাডমিন করতে পারবেন।",
                                        fontSize = 11.sp,
                                        color = SlateMuted
                                    )
                                }
                            }
                        }
                }
            }
        }
    }
    if (isChromeDrillDown) {
        bodyContent()
    } else {
        TreeBranchItem(isLast = true) {
            bodyContent()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsGeminiAiContent(
    apiKeyInput: String,
    onApiKeyChange: (String) -> Unit,
    showApiKey: Boolean,
    onToggleShowApiKey: () -> Unit,
    modelSearchQuery: String,
    onModelSearchChange: (String) -> Unit,
    showAllLiveModels: Boolean,
    onToggleShowAllLiveModels: () -> Unit,
    geminiApiKey: String,
    geminiOrderedModels: List<String>,
    geminiAvailableModels: List<DiscoveredGeminiModel>,
    geminiCustomModels: List<String>,
    geminiNewModelIds: Set<String>,
    geminiRefreshingModels: Boolean,
    geminiModelsError: String?,
    geminiTesting: Boolean,
    geminiTestStatus: String?,
    geminiTestSuccess: Boolean?,
    onSaveGeminiConfig: (String) -> Unit,
    onTestGeminiConnection: (String) -> Unit,
    onRefreshGeminiModels: (String) -> Unit,
    onToggleOrderedModel: (String) -> Unit,
    onSetOrderedModelSlot: (Int, String?) -> Unit,
    onMoveOrderedModelSlot: (Int, Int) -> Unit,
    onAddCustomGeminiModel: (String) -> Unit,
    onRemoveCustomGeminiModel: (String) -> Unit,
    onClearGeminiApiKey: () -> Unit,
    geminiUsageByModel: Map<String, ModelRateUsageSnapshot> = emptyMap(),
    onSetGeminiModelRpmLimit: (String, Int?) -> Unit = { _, _ -> },
    geminiScanDelaySec: Int = GeminiQuotaTracker.DEFAULT_SCAN_DELAY_SEC,
    onSetGeminiScanDelaySec: (Int) -> Unit = {},
    activeSubPage: String? = null,
    onOpenSubPage: ((String) -> Unit)? = null
) {
    var editingApiKey by remember(geminiApiKey) { mutableStateOf(geminiApiKey.isBlank()) }
    var askClearApiKey by remember { mutableStateOf(false) }
    var pendingRemoveCustomModel by remember { mutableStateOf<String?>(null) }
    var customModelInput by remember { mutableStateOf("") }
    var showCustomInput by remember { mutableStateOf(false) }
    val isChromeDrillDown = onOpenSubPage != null
    val isChromeMenu = isChromeDrillDown && activeSubPage == null

    val sortedLiveModels = remember(geminiAvailableModels, geminiNewModelIds, geminiOrderedModels) {
        geminiAvailableModels.sortedWith(
            compareBy<DiscoveredGeminiModel> { m ->
                val idx = geminiOrderedModels.indexOf(m.id)
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenByDescending { it.id in geminiNewModelIds }
        )
    }
    val filteredLiveModels = remember(sortedLiveModels, modelSearchQuery) {
        val q = modelSearchQuery.trim().lowercase()
        if (q.isBlank()) sortedLiveModels
        else sortedLiveModels.filter {
            it.id.lowercase().contains(q) || it.displayName.lowercase().contains(q)
        }
    }
    val effectiveKey = apiKeyInput.trim().ifBlank { geminiApiKey }

    val showApiKeySection = !isChromeDrillDown || activeSubPage == "api_key"
    val showModelPickerSection = !isChromeDrillDown || activeSubPage == "model_picker"
    val showCustomModelSection = !isChromeDrillDown || activeSubPage == "custom_model"
    val showSaveTestSection = !isChromeDrillDown || isChromeMenu || activeSubPage == "api_key"

    if (isChromeMenu) {
        val maskedSuffix = if (geminiApiKey.length >= 4) "••••${geminiApiKey.takeLast(4)}" else "সংরক্ষিত"
        ChromePreferenceGroup {
            ChromePreferenceRow(
                title = "API Key",
                subtitle = if (geminiApiKey.isNotBlank()) "সংরক্ষিত ($maskedSuffix)" else "API Key যুক্ত করা হয়নি",
                icon = Icons.Rounded.Key,
                badgeText = if (geminiApiKey.isNotBlank()) "প্রস্তুত" else "বাকি",
                badgeColor = if (geminiApiKey.isNotBlank()) EmeraldGrade else AmberNotice,
                badgeContainerColor = if (geminiApiKey.isNotBlank()) TealSoft else AmberBg,
                testTag = "settings_ai_menu_api_key",
                onClick = { onOpenSubPage?.invoke("api_key") }
            )
            ChromeRowDivider()
            ChromePreferenceRow(
                title = "মডেল বাছাই",
                subtitle = if (geminiOrderedModels.isNotEmpty()) {
                    "${geminiOrderedModels.first()} · মোট ${bn(geminiOrderedModels.size.toString())}/৩টি"
                } else {
                    "লাইভ তালিকা (${bn(geminiAvailableModels.size.toString())}টি) · নির্বাচন বাকি"
                },
                icon = Icons.Rounded.CloudDownload,
                badgeText = "${bn(geminiOrderedModels.size.toString())}/৩",
                testTag = "settings_ai_menu_model_picker",
                onClick = { onOpenSubPage?.invoke("model_picker") }
            )
            ChromeRowDivider()
            ChromePreferenceRow(
                title = "কাস্টম মডেল",
                subtitle = if (geminiCustomModels.isNotEmpty()) {
                    "${bn(geminiCustomModels.size.toString())}টি কাস্টম মডেল যুক্ত"
                } else {
                    "ম্যানুয়াল মডেল আইডি যোগ করুন"
                },
                icon = Icons.Rounded.Add,
                badgeText = if (geminiCustomModels.isNotEmpty()) "${bn(geminiCustomModels.size.toString())}টি" else null,
                testTag = "settings_ai_menu_custom_model",
                onClick = { onOpenSubPage?.invoke("custom_model") }
            )
        }
    }

    // ধাপ ১: API Key কার্ড
    if (showApiKeySection) {
    TreeBranchItem(isLast = isChromeDrillDown) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(color = TealContainer, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "ধাপ ১",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "Gemini API Key",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = SlateText
                )
            }

            if (geminiApiKey.isNotBlank() && !editingApiKey) {
                Surface(
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "সংরক্ষিত",
                            tint = EmeraldGrade,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "API Key সংরক্ষিত",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TealDark
                            )
                            val maskedSuffix = if (geminiApiKey.length >= 4) "••••${geminiApiKey.takeLast(4)}" else "••••"
                            Text(
                                text = "এই ডিভাইসে সুরক্ষিত · $maskedSuffix",
                                fontSize = 10.5.sp,
                                color = SlateMuted
                            )
                        }
                        FilledTonalButton(
                            onClick = { editingApiKey = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_gemini_change_key_btn")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("পরিবর্তন", fontSize = 11.5.sp)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "aistudio.google.com/apikey থেকে কী দিন (শুধু এই ডিভাইসে থাকে)",
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                    ChromeTextField(
                        value = apiKeyInput,
                        onValueChange = onApiKeyChange,
                        label = { Text("Gemini API Key", fontSize = 12.sp) },
                        placeholder = { Text("AIza...", fontSize = 12.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.5.sp),
                        leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            IconButton(
                                onClick = onToggleShowApiKey,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_gemini_key_toggle_btn")
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showApiKey) "কী লুকান" else "কী দেখুন",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_gemini_api_key_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (geminiApiKey.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    onApiKeyChange(geminiApiKey)
                                    editingApiKey = false
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("বাতিল", fontSize = 11.5.sp, color = SlateMuted)
                            }
                            TextButton(
                                onClick = { askClearApiKey = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_gemini_clear_btn")
                            ) {
                                Text("API Key মুছুন", fontSize = 11.5.sp, color = RoseDanger)
                            }
                        }
                        if (apiKeyInput.isNotBlank() && apiKeyInput.trim() != geminiApiKey) {
                            FilledTonalButton(
                                onClick = {
                                    editingApiKey = false
                                    onSaveGeminiConfig(apiKeyInput)
                                },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_gemini_save_key_btn")
                            ) {
                                Text("কী সংরক্ষণ", fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
    }

    // ধাপ ২: API থেকে লাইভ মডেল আনা ও বাছাই (কোনো ডিফল্ট/প্রস্তাবিত মডেল নেই)
    if (showModelPickerSection) {
    TreeBranchItem(isLast = isChromeDrillDown) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(color = TealContainer, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "ধাপ ২",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TealDark,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "লাইভ মডেল (API)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = SlateText
                )
                if (geminiAvailableModels.isNotEmpty()) {
                    Surface(color = TealSoft, shape = RoundedCornerShape(5.dp)) {
                        Text(
                            text = "${bn(geminiAvailableModels.size.toString())}টি",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (geminiAvailableModels.size > 6) {
                    Text(
                        text = if (showAllLiveModels) "সংক্ষিপ্ত" else "সব দেখুন",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealPrimary,
                        modifier = Modifier
                            .clickable { onToggleShowAllLiveModels() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("settings_toggle_all_live_models_btn")
                    )
                }
            }

            Button(
                onClick = { onRefreshGeminiModels(effectiveKey) },
                enabled = !geminiRefreshingModels,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_refresh_models_btn")
            ) {
                if (geminiRefreshingModels) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("API থেকে লাইভ মডেল আনা হচ্ছে...", fontSize = 12.sp)
                } else {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = if (geminiAvailableModels.isEmpty()) {
                            "API থেকে লাইভ মডেল আনুন"
                        } else {
                            "লাইভ মডেল তালিকা রিফ্রেশ করুন"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!geminiModelsError.isNullOrBlank()) {
                Surface(
                    color = RoseBg,
                    border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = geminiModelsError,
                        fontSize = 11.sp,
                        color = RoseDanger,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (geminiAvailableModels.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "কোনো ডিফল্ট/প্রস্তাবিত মডেল নেই। উপরের বোতামে ট্যাপ করে আপনার API Key অনুযায়ী লাইভ মডেল আনুন, তারপর পছন্দের ৩টি মডেল ক্রম অনুযায়ী নির্বাচন করুন।",
                        fontSize = 11.sp,
                        color = SlateMuted,
                        lineHeight = 15.5.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                Text(
                    text = "মডেল নির্বাচন করতে কার্ডে ট্যাপ করুন (সর্বোচ্চ ৩টি: ক্রম ১ → ২ → ৩)",
                    fontSize = 10.5.sp,
                    color = SlateMuted
                )

                if (geminiAvailableModels.size > 5) {
                    ChromeTextField(
                        value = modelSearchQuery,
                        onValueChange = onModelSearchChange,
                        placeholder = { Text("মডেল খুঁজুন (যেমন: flash, pro)...", fontSize = 11.5.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        trailingIcon = {
                            if (modelSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onModelSearchChange("") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "খোঁজ মুছুন", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.sp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_live_model_search_input")
                    )
                }

                if (filteredLiveModels.isEmpty()) {
                    Text(
                        text = "\"$modelSearchQuery\"-এর সাথে কোনো লাইভ মডেল মেলেনি।",
                        fontSize = 11.sp,
                        color = SlateMuted
                    )
                } else {
                    val visibleLimit = if (showAllLiveModels || modelSearchQuery.isNotBlank()) filteredLiveModels.size else 8
                    val visibleModels = filteredLiveModels.take(visibleLimit)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        visibleModels.forEach { item ->
                            val rankIdx = geminiOrderedModels.indexOf(item.id)
                            val isSelected = rankIdx >= 0
                            val isNew = item.id in geminiNewModelIds
                            Surface(
                                color = if (isSelected) TealContainer.copy(alpha = 0.65f) else SlateBg,
                                border = BorderStroke(
                                    if (isSelected) 1.5.dp else 1.dp,
                                    if (isSelected) TealPrimary else SlateOutline
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleOrderedModel(item.id) }
                                    .testTag("settings_live_model_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = item.id,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected || isNew) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (isSelected) TealDark else SlateText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isNew) {
                                                Surface(color = TealSoft, shape = RoundedCornerShape(4.dp)) {
                                                    Text(
                                                        text = "নতুন",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TealDark,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (item.displayName.isNotBlank() && !item.displayName.equals(item.id, ignoreCase = true)) {
                                            Text(
                                                text = item.displayName,
                                                fontSize = 10.5.sp,
                                                color = SlateMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (isSelected) {
                                        Surface(color = TealPrimary, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = "#${bn((rankIdx + 1).toString())}",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = null,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "যোগ করুন",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = SlateMuted,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!showAllLiveModels && modelSearchQuery.isBlank() && filteredLiveModels.size > 8) {
                        TextButton(
                            onClick = onToggleShowAllLiveModels,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "আরও ${bn((filteredLiveModels.size - 8).toString())}টি লাইভ মডেল দেখুন",
                                fontSize = 11.5.sp,
                                color = TealPrimary
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showCustomModelSection) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (geminiCustomModels.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    geminiCustomModels.forEach { customId ->
                        val rankIdx = geminiOrderedModels.indexOf(customId)
                        val selected = rankIdx >= 0
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleOrderedModel(customId) },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected),
                            label = {
                                Text(
                                    text = if (selected) "#${bn((rankIdx + 1).toString())} · $customId" else customId,
                                    fontSize = 10.5.sp
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "$customId সরান",
                                    tint = SlateMuted,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { pendingRemoveCustomModel = customId }
                                )
                            }
                        )
                    }
                }
            }

            if (!isChromeDrillDown) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCustomInput = !showCustomInput }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ম্যানুয়াল কাস্টম মডেল আইডি (ঐচ্ছিক)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = SlateMuted
                        )
                        Icon(
                            imageVector = if (showCustomInput) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showCustomInput) "বন্ধ করুন" else "খুলুন",
                            tint = SlateMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showCustomInput || (isChromeDrillDown && activeSubPage == "custom_model")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChromeTextField(
                        value = customModelInput,
                        onValueChange = { customModelInput = it },
                        label = { Text("মডেল আইডি লিখুন", fontSize = 11.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_gemini_model_input")
                    )
                    Button(
                        onClick = {
                            onAddCustomGeminiModel(customModelInput)
                            customModelInput = ""
                        },
                        enabled = customModelInput.trim().removePrefix("models/").trim().isNotBlank(),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_add_custom_model_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(3.dp))
                        Text("যোগ", fontSize = 11.5.sp)
                    }
                }
            }
            if (isChromeDrillDown && geminiCustomModels.isEmpty()) {
                Text(
                    text = "যেকোনো Gemini মডেল আইডি (যেমন: gemini-2.5-flash) লিখে যোগ করুন। যোগ করার পর মডেল বাছাই পেজ থেকে ক্রমে বসাতে পারবেন।",
                    fontSize = 11.5.sp,
                    color = SlateMuted,
                    lineHeight = 16.sp
                )
            }
        }
    }

    // ধাপ ৩: নির্বাচিত ৩টি মডেলের ক্রম ও মাল্টি-ইমেজ বিরতি (১ → ২ → ৩)
    if (showModelPickerSection) {
    TreeBranchItem(isLast = isChromeDrillDown) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OrderedThreeModelsCard(
                orderedModels = geminiOrderedModels,
                availableModels = geminiAvailableModels,
                customModels = geminiCustomModels,
                onSetModelSlot = onSetOrderedModelSlot,
                onMoveModelSlot = onMoveOrderedModelSlot,
                onRequestFetchLiveModels = { onRefreshGeminiModels(effectiveKey) },
                modelUsageById = geminiUsageByModel,
                onSetModelRpmLimit = onSetGeminiModelRpmLimit
            )
            ScanDelaySelectorCard(
                scanDelaySec = geminiScanDelaySec,
                onSelectScanDelaySec = onSetGeminiScanDelaySec
            )
        }
    }
    }

    // ধাপ ৪: সংরক্ষণ ও সংযোগ পরীক্ষা
    if (showSaveTestSection) {
    TreeBranchItem(isLast = true) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        if (apiKeyInput.isNotBlank()) editingApiKey = false
                        onSaveGeminiConfig(apiKeyInput)
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_gemini_save_btn"),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("সংরক্ষণ", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = { onTestGeminiConnection(apiKeyInput) },
                    enabled = !geminiTesting,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_gemini_test_btn"),
                    shape = RoundedCornerShape(50)
                ) {
                    if (geminiTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.size(6.dp))
                        Text("পরীক্ষা হচ্ছে...", fontSize = 11.5.sp)
                    } else {
                        Text("সংযোগ পরীক্ষা", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (!geminiTestStatus.isNullOrBlank()) {
                val isSuccess = geminiTestSuccess == true
                Surface(
                    color = if (isSuccess) TealSoft else RoseBg,
                    border = BorderStroke(
                        1.dp,
                        if (isSuccess) TealPrimary.copy(alpha = 0.4f) else RoseDanger.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(9.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSuccess) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = TealDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = geminiTestStatus,
                            fontSize = 11.5.sp,
                            color = if (isSuccess) TealDark else RoseDanger,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
    }

    if (askClearApiKey) {
        BiometricDeleteConfirmDialog(
            title = "Gemini API Key মুছবেন?",
            description = "এই ডিভাইসে সংরক্ষিত Gemini API Key মুছে ফেলা হবে।",
            warningDescription = "সংরক্ষিত Gemini API Key মুছতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "settings_confirm_clear_api_key_btn",
            onDismiss = { askClearApiKey = false },
            onConfirmedDelete = onClearGeminiApiKey
        )
    }

    pendingRemoveCustomModel?.let { customModelId ->
        BiometricDeleteConfirmDialog(
            title = "কাস্টম মডেল মুছবেন?",
            description = "\"$customModelId\" মডেল আইডিটি সংরক্ষিত তালিকা থেকে মুছে ফেলা হবে।",
            warningDescription = "\"$customModelId\" মডেলটি মুছতে আপনার ফিঙ্গারপ্রিন্ট অনুমতি দিন।",
            confirmActionLabel = "ফিঙ্গারপ্রিন্ট অনুমতি দিয়ে মুছুন",
            confirmButtonTestTag = "settings_confirm_remove_custom_model_btn",
            onDismiss = { pendingRemoveCustomModel = null },
            onConfirmedDelete = { onRemoveCustomGeminiModel(customModelId) }
        )
    }
}

@Composable
private fun LegacyDriveMigrationCollapsibleCard(
    isAdmin: Boolean,
    isHidden: Boolean,
    busy: Boolean,
    onOpenMigration: () -> Unit,
    onSetHidden: (Boolean) -> Unit
) {
    var expanded by remember(isHidden) { mutableStateOf(!isHidden) }

    Surface(
        color = if (isHidden && !expanded) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isHidden && !expanded) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                TealPrimary.copy(alpha = 0.35f)
            }
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_legacy_drive_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("settings_legacy_drive_toggle_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isHidden) MaterialTheme.colorScheme.surfaceVariant else TealSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        tint = if (isHidden) SlateMuted else TealPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isHidden) {
                            "উন্নত রিস্টোর অপশন (লুকানো)"
                        } else {
                            "অন্য ড্রাইভ থেকে রিস্টোর (ছবি সহ)"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isHidden && !expanded) SlateText else TealDark
                    )
                    Text(
                        text = if (isHidden) {
                            "অন্য ড্রাইভ থেকে রিস্টোর (ছবি সহ) এখানে লুকানো আছে — ট্যাপ করে খুলুন"
                        } else {
                            "পূর্বের Result Maker বা অন্য ইমেইলের Drive থেকে ডেটা ও ছবি ফিরিয়ে আনুন"
                        },
                        fontSize = 10.5.sp,
                        color = SlateMuted,
                        lineHeight = 14.sp
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "সংকুচিত করুন" else "বিস্তারিত দেখুন",
                    tint = SlateMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "যেকোনো Google ইমেইলের ড্রাইভে থাকা \"Result Maker Backups\" বা \"PathShala Backups\" ফোল্ডার ও \"student_photos\" থেকে সব ডেটা ও ছবি একসাথে আনা যাবে (শুধু পড়ার অনুমতি / drive.readonly)।",
                        fontSize = 11.5.sp,
                        color = SlateText,
                        lineHeight = 16.sp
                    )
                    Surface(
                        color = TealSoft.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "নির্দেশনা: রিস্টোর সম্পন্ন হলে এই অপশনটি স্বয়ংক্রিয়ভাবে এখানেই লুকানো থাকবে। ভবিষ্যতে আবার দরকার হলে যান: সেটিংস → অটো ব্যাকআপ ও সিঙ্ক → সিঙ্ক ট্যাব → 'উন্নত রিস্টোর অপশন'।",
                            fontSize = 10.5.sp,
                            color = TealDark,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                        )
                    }
                    if (!isAdmin) {
                        Text(
                            text = "নোট: অন্য ড্রাইভ থেকে রিস্টোর শুধুমাত্র বিদ্যালয়ের অ্যাডমিন করতে পারবেন।",
                            fontSize = 10.5.sp,
                            color = AmberNotice
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onOpenMigration,
                            enabled = isAdmin && !busy,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_legacy_drive_restore_btn")
                        ) {
                            Icon(
                                Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                "অন্য ড্রাইভ থেকে রিস্টোর",
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = { onSetHidden(!isHidden) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_legacy_drive_hide_btn")
                        ) {
                            Text(
                                text = if (isHidden) "সবসময় দেখান" else "লুকান",
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}


