package com.kgps.result.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentGender
import com.kgps.result.StudentProfileHelper
import com.kgps.result.activeClassIds
import com.kgps.result.ai.AiGenderConfidence
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.OnSoftAccentContent
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

data class AiGenderReviewRow(
    val studentId: String,
    val cls: Int,
    val roll: Int,
    val name: String,
    val existingGender: StudentGender?,
    val selectedGender: StudentGender?,
    val confidence: AiGenderConfidence = AiGenderConfidence.MEDIUM,
    val selected: Boolean = false
)

data class AiGenderModalState(
    val isOpen: Boolean = false,
    val classFilter: Int = 0, // 0 = all accessible classes
    val onlyMissingGender: Boolean = true,
    val isLoading: Boolean = false,
    val sentCount: Int = 0,
    val modelLabel: String = "",
    val isPlaceholder: Boolean = false,
    val wasTruncated: Boolean = false,
    val errorMessage: String? = null,
    val rows: List<AiGenderReviewRow> = emptyList()
)

@Composable
fun AiGenderFetchDialog(
    state: AiGenderModalState,
    students: List<Student>,
    settings: Settings,
    permissions: TeacherPermissions,
    isGeminiConfigured: Boolean,
    onDismiss: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onSelectClassFilter: (Int) -> Unit,
    onSelectOnlyMissing: (Boolean) -> Unit,
    onFetch: () -> Unit,
    onToggleRowSelection: (String) -> Unit,
    onChangeRowGender: (String, StudentGender) -> Unit,
    onSelectAllConfident: () -> Unit,
    onSelectAllWithPrediction: () -> Unit,
    onClearSelection: () -> Unit,
    onApply: () -> Unit
) {
    val availableClassIds = remember(settings.customClasses) { activeClassIds(settings) }
    val allowedClasses = remember(permissions, availableClassIds) {
        permissions.effectiveClasses(availableClassIds)
    }

    val accessibleNamed = remember(students, allowedClasses, state.classFilter) {
        students.filter { st ->
            st.name.isNotBlank() &&
                st.cls in allowedClasses &&
                (state.classFilter == 0 || st.cls == state.classFilter)
        }
    }
    val missingCount = remember(accessibleNamed, settings) {
        accessibleNamed.count { StudentProfileHelper.resolveGender(it, settings) == null }
    }
    val targetCount = if (state.onlyMissingGender) missingCount else accessibleNamed.size
    val selectedSaveCount = remember(state.rows) {
        state.rows.count { it.selected && it.selectedGender != null }
    }
    val uncertainCount = remember(state.rows) {
        state.rows.count { it.selectedGender == null || it.confidence == AiGenderConfidence.LOW }
    }
    var showOnlyUncertain by remember(state.rows.size) { mutableStateOf(false) }

    val displayedRows = remember(state.rows, showOnlyUncertain) {
        if (showOnlyUncertain) {
            state.rows.filter { it.selectedGender == null || it.confidence == AiGenderConfidence.LOW }
        } else {
            state.rows
        }
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 840.dp)
                .heightIn(min = 460.dp, max = 780.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Surface(color = IndigoSoft) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = IndigoOffice.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = IndigoOffice,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gemini AI দিয়ে লিঙ্গ নির্ণয়",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = IndigoOffice
                            )
                            Text(
                                text = "একবারে সবার নাম পাঠিয়ে ছাত্র/ছাত্রী নির্ণয় করুন (শুধু নাম পাঠানো হয়)",
                                fontSize = 11.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("ai_gender_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "বন্ধ করুন",
                                tint = SlateText
                            )
                        }
                    }
                }
                HorizontalDivider(color = SlateOutline)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // API Key notice if not configured
                    AnimatedVisibility(visible = !isGeminiConfigured) {
                        Surface(
                            color = AmberBg,
                            border = BorderStroke(1.dp, AmberBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = AmberNotice,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "প্রথমে সেটিংসে আপনার Gemini API Key ও মডেল যুক্ত করুন।",
                                    fontSize = 12.sp,
                                    color = SlateText,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenAiSettings()
                                    },
                                    border = BorderStroke(1.dp, AmberNotice),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ai_gender_open_settings_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = AmberNotice,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("সেটিংস", fontSize = 11.5.sp, color = AmberNotice)
                                }
                            }
                        }
                    }

                    // Scope toggle chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = state.onlyMissingGender,
                            onClick = { onSelectOnlyMissing(true) },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(state.onlyMissingGender),
                            label = {
                                Text(
                                    "লিঙ্গ ফাঁকা (${bn(missingCount.toString())})",
                                    fontSize = 12.sp
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ai_gender_scope_missing")
                        )
                        FilterChip(
                            selected = !state.onlyMissingGender,
                            onClick = { onSelectOnlyMissing(false) },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(!state.onlyMissingGender),
                            label = {
                                Text(
                                    "সব শিক্ষার্থী (${bn(accessibleNamed.size.toString())})",
                                    fontSize = 12.sp
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ai_gender_scope_all")
                        )
                    }

                    // Class filter chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = state.classFilter == 0,
                            onClick = { onSelectClassFilter(0) },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(state.classFilter == 0),
                            label = { Text("সব শ্রেণি", fontSize = 11.5.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        allowedClasses.forEach { c ->
                            val isSel = state.classFilter == c
                            FilterChip(
                                selected = isSel,
                                onClick = { onSelectClassFilter(c) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(isSel),
                                label = { Text(classNameBn(c, settings), fontSize = 11.5.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    // Fetch trigger button
                    Button(
                        onClick = onFetch,
                        enabled = !state.isLoading && isGeminiConfigured && targetCount > 0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoOffice),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ai_gender_fetch_btn")
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "একবারে ${bn(state.sentCount.toString())} জনের তথ্য যাচাই হচ্ছে...",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        } else {
                            Icon(
                                imageVector = if (state.rows.isEmpty()) Icons.Rounded.AutoAwesome else Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.rows.isEmpty()) {
                                    "একবারে সবার লিঙ্গ আনুন (${bn(targetCount.toString())} জন)"
                                } else {
                                    "আবার Gemini দিয়ে যাচাই করুন (${bn(targetCount.toString())} জন)"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Error banner
                    if (!state.errorMessage.isNullOrBlank()) {
                        Surface(
                            color = RoseBg,
                            border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.errorMessage,
                                fontSize = 12.sp,
                                color = RoseDanger,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Truncation warning
                    if (state.wasTruncated) {
                        Surface(
                            color = AmberBg,
                            border = BorderStroke(1.dp, AmberBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "তালিকা খুব বড় হওয়ায় উত্তরের শেষ অংশ অসম্পূর্ণ এসেছে। শ্রেণি অনুযায়ী আলাদা করে fetch করলে পুরো তালিকা পাবেন।",
                                fontSize = 11.5.sp,
                                color = AmberNotice,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Results body
                    if (state.rows.isEmpty() && !state.isLoading) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = IndigoOffice.copy(alpha = 0.5f),
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = if (targetCount == 0 && state.onlyMissingGender) {
                                        "সব শিক্ষার্থীর লিঙ্গ আগেই সেট করা আছে!"
                                    } else {
                                        "উপরের বাটনে চাপ দিলে একবারের API কলেই সবার নাম পাঠিয়ে সম্ভাব্য ছাত্র/ছাত্রী তালিকা এখানে দেখাবে।"
                                    },
                                    fontSize = 12.5.sp,
                                    color = SlateMuted
                                )
                            }
                        }
                    } else if (state.rows.isNotEmpty()) {
                        // Summary + quick selection row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (state.modelLabel.isNotBlank()) {
                                Surface(
                                    color = TealSoft,
                                    border = BorderStroke(1.dp, TealContainer),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = state.modelLabel,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TealDark,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (uncertainCount > 0) {
                                FilterChip(
                                    selected = showOnlyUncertain,
                                    onClick = { showOnlyUncertain = !showOnlyUncertain },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(showOnlyUncertain),
                                    label = {
                                        Text(
                                            "অনিশ্চিত (${bn(uncertainCount.toString())})",
                                            fontSize = 11.sp
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                            TextButton(
                                onClick = onSelectAllConfident,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("নিশ্চিতগুলো", fontSize = 11.sp)
                            }
                            TextButton(
                                onClick = onSelectAllWithPrediction,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("সব প্রাপ্ত", fontSize = 11.sp)
                            }
                            if (selectedSaveCount > 0) {
                                TextButton(
                                    onClick = onClearSelection,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("মুছুন", fontSize = 11.sp, color = SlateMuted)
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(displayedRows, key = { it.studentId }) { row ->
                                AiGenderResultRowCard(
                                    row = row,
                                    settings = settings,
                                    onToggleSelect = { onToggleRowSelection(row.studentId) },
                                    onPickGender = { g -> onChangeRowGender(row.studentId, g) }
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }

                HorizontalDivider(color = SlateOutline)

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = onApply,
                        enabled = !state.isLoading && selectedSaveCount > 0,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGrade,
                            contentColor = OnSoftAccentContent
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_gender_apply_btn")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "নির্বাচিত ${bn(selectedSaveCount.toString())} জনে সেভ করুন",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiGenderResultRowCard(
    row: AiGenderReviewRow,
    settings: Settings,
    onToggleSelect: () -> Unit,
    onPickGender: (StudentGender) -> Unit
) {
    val isUncertain = row.selectedGender == null || row.confidence == AiGenderConfidence.LOW
    val cardColor = when {
        row.selected -> TealContainer.copy(alpha = 0.5f)
        isUncertain -> AmberBg
        else -> SlateBg
    }
    val borderColor = when {
        row.selected -> TealPrimary
        isUncertain -> AmberBorder
        else -> SlateOutline
    }

    Surface(
        color = cardColor,
        border = BorderStroke(if (row.selected) 1.5.dp else 1.dp, borderColor),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = row.selectedGender != null, onClick = onToggleSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Checkbox(
                checked = row.selected,
                enabled = row.selectedGender != null,
                onCheckedChange = { onToggleSelect() }
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = row.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${classShortBn(row.cls, settings)}·${bn(row.roll.toString().padStart(2, '0'))}",
                        fontSize = 10.5.sp,
                        color = SlateMuted
                    )
                    if (row.existingGender != null) {
                        Text(
                            text = "বর্তমান: ${row.existingGender.labelBn}",
                            fontSize = 10.5.sp,
                            color = SlateMuted
                        )
                    }
                    Surface(
                        color = when (row.confidence) {
                            AiGenderConfidence.HIGH -> TealSoft
                            AiGenderConfidence.MEDIUM -> SlateSurfaceVariant
                            AiGenderConfidence.LOW -> AmberBg
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (row.selectedGender == null) "অনিশ্চিত" else row.confidence.labelBn,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = when (row.confidence) {
                                AiGenderConfidence.HIGH -> TealDark
                                AiGenderConfidence.MEDIUM -> SlateText
                                AiGenderConfidence.LOW -> AmberNotice
                            },
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Compact Boy / Girl toggle pills with 48dp min touch targets
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GenderToggleChip(
                    label = "ছাত্র",
                    selected = row.selectedGender == StudentGender.BOY,
                    isGirl = false,
                    onClick = { onPickGender(StudentGender.BOY) },
                    testTag = "ai_gender_boy_${row.studentId}"
                )
                GenderToggleChip(
                    label = "ছাত্রী",
                    selected = row.selectedGender == StudentGender.GIRL,
                    isGirl = true,
                    onClick = { onPickGender(StudentGender.GIRL) },
                    testTag = "ai_gender_girl_${row.studentId}"
                )
            }
        }
    }
}

@Composable
private fun GenderToggleChip(
    label: String,
    selected: Boolean,
    isGirl: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val activeColor = if (isGirl) RoseDanger else IndigoOffice
    val activeBg = if (isGirl) RoseBg else IndigoSoft
    Surface(
        color = if (selected) activeBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) activeColor else SlateOutline
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = if (isGirl) Icons.Rounded.Female else Icons.Rounded.Male,
                contentDescription = label,
                tint = if (selected) activeColor else SlateMuted,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) activeColor else SlateMuted
            )
        }
    }
}
