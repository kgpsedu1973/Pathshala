package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.AttendanceEngine
import com.kgps.result.AttendanceLocalStore
import com.kgps.result.LocalDataArea
import com.kgps.result.LocalDataChangeBus
import com.kgps.result.LocalDataEvent
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.bn
import com.kgps.result.formatIsoDateBn
import com.kgps.result.returnIsoDateKey
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

private data class TodayAttendanceOverview(
    val dateLabelBn: String,
    val weekdayBn: String,
    val totalClasses: Int,
    val markedClasses: Int,
    val totalEnrolled: Int,
    val markedEnrolled: Int,
    val presentBoys: Int,
    val presentGirls: Int,
    val absentCount: Int
) {
    val presentTotal: Int get() = presentBoys + presentGirls
    val ratePct: Double
        get() = if (markedEnrolled > 0) {
            ((presentTotal.toDouble() / markedEnrolled.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        } else 0.0
    val hasAnyRecord: Boolean get() = markedClasses > 0
}

@Composable
fun TodayAttendanceSummaryCard(
    students: List<Student>,
    settings: Settings,
    onOpenAttendance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        LocalDataChangeBus.events.collect { event ->
            if (event is LocalDataEvent.AreaChanged && event.area == LocalDataArea.ATTENDANCE) {
                refreshTick++
            }
        }
    }

    val overview by produceState<TodayAttendanceOverview?>(
        initialValue = null,
        context,
        students,
        settings,
        refreshTick
    ) {
        value = withContext(Dispatchers.IO) {
            val cal = Calendar.getInstance()
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH) + 1
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val todayIso = returnIsoDateKey(year, month, day)
            val monthFile = AttendanceLocalStore.loadMonth(context, year, month)
            val dayMap = monthFile.records[todayIso].orEmpty()

            val buckets = AttendanceEngine.bucketsFor(settings).filter { b ->
                b.isCore ||
                    AttendanceEngine.studentsForBucket(b, students, settings).isNotEmpty() ||
                    b.id in dayMap
            }

            var totalEnrolled = 0
            var markedClasses = 0
            var markedEnrolled = 0
            var presentBoys = 0
            var presentGirls = 0

            buckets.forEach { bucket ->
                val bucketStudents = AttendanceEngine.studentsForBucket(bucket, students, settings)
                val rosterEnrolled = AttendanceEngine.splitBoysGirls(bucketStudents, settings)
                val rec = dayMap[bucket.id]
                val effectiveEnrolled = if (rosterEnrolled.total > 0) {
                    rosterEnrolled
                } else if (rec != null && (rec.enrolledBoysOverride != null || rec.enrolledGirlsOverride != null)) {
                    com.kgps.result.AttendanceMetricTriple(
                        boys = rec.enrolledBoysOverride ?: 0,
                        girls = rec.enrolledGirlsOverride ?: 0
                    )
                } else {
                    rosterEnrolled
                }

                totalEnrolled += effectiveEnrolled.total
                if (rec != null) {
                    markedClasses++
                    markedEnrolled += effectiveEnrolled.total
                    val p = AttendanceEngine.resolveRecordPresentCounts(rec, bucketStudents, settings)
                    presentBoys += p.boys
                    presentGirls += p.girls
                }
            }

            val presentTotal = presentBoys + presentGirls
            val absent = (markedEnrolled - presentTotal).coerceAtLeast(0)

            TodayAttendanceOverview(
                dateLabelBn = formatIsoDateBn(year, month, day),
                weekdayBn = AttendanceEngine.weekdayShortBn(year, month, day),
                totalClasses = buckets.size,
                markedClasses = markedClasses,
                totalEnrolled = totalEnrolled,
                markedEnrolled = markedEnrolled,
                presentBoys = presentBoys,
                presentGirls = presentGirls,
                absentCount = absent
            )
        }
    }

    val data = overview

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dash_today_attendance_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (data?.hasAnyRecord == true) EmeraldGrade.copy(alpha = 0.28f) else SlateOutline.copy(alpha = 0.85f)
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (data?.hasAnyRecord == true) EmeraldSoft else TealSoft,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (data?.hasAnyRecord == true) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.AutoMirrored.Rounded.FactCheck
                                },
                                contentDescription = "আজকের হাজিরা",
                                tint = if (data?.hasAnyRecord == true) EmeraldGrade else TealPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "আজকের হাজিরা",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (data != null) {
                            Text(
                                text = "${data.dateLabelBn} (${data.weekdayBn})",
                                fontSize = 11.sp,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (data != null && data.hasAnyRecord) {
                    Surface(
                        color = EmeraldSoft,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = AttendanceEngine.formatPercentBn(data.ratePct),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldGrade,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Surface(
                        color = AmberBg,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "বাকি আছে",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberNotice,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (data == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "হাজিরার তথ্য লোড হচ্ছে...",
                        fontSize = 12.sp,
                        color = SlateMuted
                    )
                }
            } else if (data.hasAnyRecord) {
                val progress = (data.ratePct / 100.0).toFloat().coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = EmeraldGrade,
                    trackColor = SlateSurfaceVariant,
                    strokeCap = StrokeCap.Round
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AttendanceStatPill(
                        label = "উপস্থিত",
                        value = bn(data.presentTotal.toString()),
                        sub = "বালক ${bn(data.presentBoys.toString())} • বালিকা ${bn(data.presentGirls.toString())}",
                        accent = EmeraldGrade,
                        bg = EmeraldSoft.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1.35f)
                    )
                    AttendanceStatPill(
                        label = "অনুপস্থিত",
                        value = bn(data.absentCount.toString()),
                        sub = "এন্ট্রি ${bn(data.markedEnrolled.toString())}",
                        accent = AmberNotice,
                        bg = AmberBg.copy(alpha = 0.75f),
                        modifier = Modifier.weight(1f)
                    )
                    AttendanceStatPill(
                        label = "শ্রেণি",
                        value = "${bn(data.markedClasses.toString())}/${bn(data.totalClasses.toString())}",
                        sub = "এন্ট্রিকৃত",
                        accent = TealDark,
                        bg = TealSoft.copy(alpha = 0.75f),
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    onClick = onOpenAttendance,
                    color = SlateBg,
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("dash_today_attendance_open_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (data.markedClasses < data.totalClasses) {
                                "বাকি শ্রেণির হাজিরা নিন বা বিস্তারিত দেখুন"
                            } else {
                                "আজকের হাজিরা বিস্তারিত দেখুন / সম্পাদনা করুন"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = TealDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Surface(
                    color = SlateBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SlateSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventNote,
                                contentDescription = null,
                                tint = SlateMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "আজ এখনো কোনো শ্রেণির হাজিরা নেওয়া হয়নি",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateText
                            )
                            Text(
                                text = "মোট শিক্ষার্থী ${bn(data.totalEnrolled.toString())} জন • ${bn(data.totalClasses.toString())}টি শ্রেণি",
                                fontSize = 11.sp,
                                color = SlateMuted
                            )
                        }
                    }
                }

                Button(
                    onClick = onOpenAttendance,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dash_today_attendance_start_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = "এখনই আজকের হাজিরা নিন",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AttendanceStatPill(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(11.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                fontSize = 9.5.sp,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
