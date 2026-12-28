package com.kgps.result.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import com.kgps.result.ui.theme.appFilterChipBorder
import com.kgps.result.ui.theme.appFilterChipColors

/**
 * Full-screen preview + student assignment screen shown right after capturing a photo
 * (or when tapping a photo inside the Pending Queue).
 */
@Composable
fun QuickPhotoAssignContent(
    previewBitmap: Bitmap?,
    settings: Settings,
    availableClasses: List<Int>,
    selectedClass: Int,
    classStudents: List<Student>,
    selectedStudent: Student?,
    existingPhotoIds: Set<String>,
    onlyMissing: Boolean,
    saveOriginalToGallery: Boolean,
    autoPassportFit: Boolean,
    isFromQueue: Boolean,
    queueIndex: Int = 0,
    queueTotal: Int = 0,
    isBusy: Boolean = false,
    onSelectClass: (Int) -> Unit,
    onSelectStudent: (Student) -> Unit,
    onToggleOnlyMissing: (Boolean) -> Unit,
    onToggleSaveGallery: (Boolean) -> Unit,
    onToggleAutoPassport: (Boolean) -> Unit,
    onAssignAndNext: () -> Unit,
    onSaveForLater: (() -> Unit)? = null,
    onRetakeOrClose: () -> Unit,
    onDeleteQueueItem: (() -> Unit)? = null,
    onPrevQueueItem: (() -> Unit)? = null,
    onNextQueueItem: (() -> Unit)? = null
) {
    var classMenuOpen by remember { mutableStateOf(false) }
    var studentMenuOpen by remember { mutableStateOf(false) }
    val rollRowState = rememberLazyListState()

    val visibleStudents = remember(classStudents, existingPhotoIds, onlyMissing, selectedStudent?.id) {
        if (!onlyMissing) classStudents
        else classStudents.filter { it.id !in existingPhotoIds || it.id == selectedStudent?.id }
    }
    val missingCount = remember(classStudents, existingPhotoIds) {
        classStudents.count { it.id !in existingPhotoIds }
    }
    val alreadyHasPhoto = selectedStudent != null && selectedStudent.id in existingPhotoIds

    // Keep the active roll chip visible inside the horizontal strip
    LaunchedEffect(selectedStudent?.id, visibleStudents.size) {
        val idx = visibleStudents.indexOfFirst { it.id == selectedStudent?.id }
        if (idx >= 0) {
            runCatching { rollRowState.animateScrollToItem((idx - 1).coerceAtLeast(0)) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1718))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onRetakeOrClose,
                enabled = !isBusy,
                modifier = Modifier.testTag("quick_assign_back_btn")
            ) {
                Icon(
                    imageVector = if (isFromQueue) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                    contentDescription = if (isFromQueue) "পেছনে যান" else "বন্ধ করুন",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isFromQueue) "অপেক্ষমাণ ছবি অ্যাসাইন" else "ছবি প্রিভিউ ও অ্যাসাইন",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isFromQueue && queueTotal > 0) {
                    Text(
                        text = "${bn((queueIndex + 1).toString())} / ${bn(queueTotal.toString())} টি অপেক্ষমাণ",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.5.sp
                    )
                }
            }
            if (isFromQueue && queueTotal > 1) {
                IconButton(
                    onClick = { onPrevQueueItem?.invoke() },
                    enabled = !isBusy && queueIndex > 0,
                    modifier = Modifier.testTag("quick_assign_prev_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "আগের ছবি",
                        tint = if (queueIndex > 0) Color.White else Color.White.copy(alpha = 0.3f)
                    )
                }
                IconButton(
                    onClick = { onNextQueueItem?.invoke() },
                    enabled = !isBusy && queueIndex + 1 < queueTotal,
                    modifier = Modifier.testTag("quick_assign_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "পরের ছবি",
                        tint = if (queueIndex + 1 < queueTotal) Color.White else Color.White.copy(alpha = 0.3f)
                    )
                }
            }
            if (onDeleteQueueItem != null) {
                IconButton(
                    onClick = onDeleteQueueItem,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("quick_assign_delete_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "ছবি মুছুন",
                        tint = Color(0xFFFF8A80)
                    )
                }
            }
        }

        // Photo preview area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (previewBitmap != null && !previewBitmap.isRecycled) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "তোলা ছবির প্রিভিউ",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF172224))
                )
            } else {
                Surface(
                    color = Color(0xFF172224),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = TealPrimary)
                    }
                }
            }

            // Subtle target overlay chip on top of preview bottom edge
            if (selectedStudent != null) {
                Surface(
                    color = Color(0xCC0D1B1E),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp, start = 12.dp, end = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (alreadyHasPhoto) Icons.Rounded.CheckCircle else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (alreadyHasPhoto) AmberNotice else EmeraldGrade,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${classNameBn(selectedClass, settings)} · রোল ${bn(selectedStudent.roll.toString())} · ${selectedStudent.name.ifBlank { "নামহীন" }}",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Bottom assignment card
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Class selector + Missing-only filter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = SlateBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(enabled = !isBusy) { classMenuOpen = true }
                                .testTag("quick_assign_class_dropdown")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = TealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (selectedClass > 0) classNameBn(selectedClass, settings) else "শ্রেণি বাছুন",
                                    color = SlateText,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = SlateMuted
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = classMenuOpen,
                            onDismissRequest = { classMenuOpen = false }
                        ) {
                            availableClasses.forEach { c ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = classNameBn(c, settings),
                                            fontWeight = if (c == selectedClass) FontWeight.Bold else FontWeight.Normal,
                                            color = if (c == selectedClass) TealDark else SlateText
                                        )
                                    },
                                    trailingIcon = if (c == selectedClass) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = TealPrimary) }
                                    } else null,
                                    onClick = {
                                        classMenuOpen = false
                                        onSelectClass(c)
                                    }
                                )
                            }
                        }
                    }

                    FilterChip(
                        selected = onlyMissing,
                        onClick = { onToggleOnlyMissing(!onlyMissing) },
                        label = {
                            Text(
                                text = "বাকি (${bn(missingCount.toString())})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(onlyMissing),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quick_assign_only_missing_chip")
                    )
                }

                // Selected student full dropdown (shows Roll · Name + photo checkmark)
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = TealSoft.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clickable(enabled = !isBusy && visibleStudents.isNotEmpty()) { studentMenuOpen = true }
                            .testTag("quick_assign_student_dropdown")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(TealPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = selectedStudent?.let { bn(it.roll.toString()) } ?: "—",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedStudent?.name?.ifBlank { "নামহীন শিক্ষার্থী" }
                                        ?: if (classStudents.isEmpty()) "এই শ্রেণিতে শিক্ষার্থী নেই" else "সব শিক্ষার্থীর ছবি তোলা আছে",
                                    color = SlateText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = selectedStudent?.let {
                                        if (it.id in existingPhotoIds) "রোল ${bn(it.roll.toString())} · আগে ছবি আছে"
                                        else "রোল ${bn(it.roll.toString())} · নতুন ছবি"
                                    } ?: "তালিকা থেকে শ্রেণি পরিবর্তন করুন",
                                    color = if (alreadyHasPhoto) AmberNotice else SlateMuted,
                                    fontSize = 11.5.sp,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "শিক্ষার্থী পরিবর্তন করুন",
                                tint = TealDark
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = studentMenuOpen,
                        onDismissRequest = { studentMenuOpen = false },
                        modifier = Modifier.heightIn(max = 320.dp)
                    ) {
                        visibleStudents.forEach { st ->
                            val hasPhoto = st.id in existingPhotoIds
                            val isSelected = st.id == selectedStudent?.id
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${bn(st.roll.toString())}. ${st.name.ifBlank { "নামহীন" }}",
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) TealDark else SlateText
                                    )
                                },
                                trailingIcon = {
                                    if (hasPhoto) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "ছবি আছে",
                                            tint = EmeraldGrade,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    studentMenuOpen = false
                                    onSelectStudent(st)
                                }
                            )
                        }
                    }
                }

                // Quick horizontal roll strip for 1-tap switching
                if (visibleStudents.isNotEmpty()) {
                    LazyRow(
                        state = rollRowState,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(visibleStudents, key = { it.id }) { st ->
                            val isSelected = st.id == selectedStudent?.id
                            val hasPhoto = st.id in existingPhotoIds
                            Surface(
                                color = when {
                                    isSelected -> TealPrimary
                                    hasPhoto -> EmeraldSoft
                                    else -> SlateBg
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = when {
                                        isSelected -> TealDark
                                        hasPhoto -> EmeraldGrade.copy(alpha = 0.5f)
                                        else -> SlateOutline
                                    }
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable(enabled = !isBusy) { onSelectStudent(st) }
                                    .testTag("quick_assign_roll_chip_${st.roll}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = bn(st.roll.toString()),
                                        color = when {
                                            isSelected -> Color.White
                                            hasPhoto -> EmeraldGrade
                                            else -> SlateText
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (hasPhoto) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (isSelected) Color.White else EmeraldGrade,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact option chips (Gallery Original & Auto Passport Fit)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = saveOriginalToGallery,
                        onClick = { onToggleSaveGallery(!saveOriginalToGallery) },
                        label = {
                            Text("গ্যালারিতে মূল ছবি", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        leadingIcon = if (saveOriginalToGallery) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        } else null,
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(saveOriginalToGallery),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quick_assign_gallery_chip")
                    )
                    FilterChip(
                        selected = autoPassportFit,
                        onClick = { onToggleAutoPassport(!autoPassportFit) },
                        label = {
                            Text("অটো পাসপোর্ট ফিট", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(autoPassportFit),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quick_assign_passport_chip")
                    )
                }

                // Gentle overwrite warning banner (no slow blocking dialog!)
                AnimatedVisibility(visible = alreadyHasPhoto) {
                    Surface(
                        color = AmberBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AmberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = AmberNotice,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "এই শিক্ষার্থীর আগের ছবি আছে — সেভ করলে নতুন ছবি বসবে।",
                                color = AmberNotice,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                HorizontalDivider(color = SlateOutline.copy(alpha = 0.55f))

                // Primary action button
                Button(
                    onClick = onAssignAndNext,
                    enabled = !isBusy && selectedStudent != null && previewBitmap != null,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (alreadyHasPhoto) AmberNotice else TealPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("quick_assign_save_btn")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("সেভ হচ্ছে...", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                selectedStudent == null -> "শিক্ষার্থী নির্বাচন করুন"
                                alreadyHasPhoto -> "ছবি বদলান ও পরের রোল"
                                else -> "সেভ ও পরের রোল"
                            },
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Secondary actions row: Save for later / Retake
                if (!isFromQueue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRetakeOrClose,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("quick_assign_retake_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = SlateText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("আবার তুলুন", color = SlateText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (onSaveForLater != null) {
                            OutlinedButton(
                                onClick = onSaveForLater,
                                enabled = !isBusy && previewBitmap != null,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("quick_assign_later_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = null,
                                    tint = TealDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("পরে মেলাব", color = TealDark, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
