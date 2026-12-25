package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.kgps.result.AttendanceMetricTriple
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
                    AttendanceMetricTriple(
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
        onClick = onOpenAttendance,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dash_today_attendance_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (data?.hasAnyRecord == true) EmeraldGrade.copy(alpha = 0.28f) else SlateOutline.copy(alpha = 0.85f)
        ),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Title + Date + Rate badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (data?.hasAnyRecord == true) EmeraldSoft else TealSoft,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(26.dp)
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
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Text(
                        text = "আজকের হাজিরা",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText,
                        maxLines = 1
                    )

                    if (data != null) {
                        Text(
                            text = "• ${data.dateLabelBn}",
                            fontSize = 10.5.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (data != null && data.hasAnyRecord) {
                        Surface(
                            color = EmeraldSoft,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = AttendanceEngine.formatPercentBn(data.ratePct),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldGrade,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else if (data != null) {
                        Surface(
                            color = AmberBg,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "এন্ট্রি বাকি",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberNotice,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "হাজিরা খুলুন",
                        tint = SlateMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (data == null) {
                // Row 2 (loading)
                Text(
                    text = "হাজিরার তথ্য লোড হচ্ছে...",
                    fontSize = 11.sp,
                    color = SlateMuted,
                    maxLines = 1
                )
            } else if (data.hasAnyRecord) {
                // Row 2: Slim progress bar
                LinearProgressIndicator(
                    progress = { (data.ratePct / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = EmeraldGrade,
                    trackColor = SlateSurfaceVariant,
                    strokeCap = StrokeCap.Round
                )

                // Row 3: Compact single-line breakdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InlineStatText(
                        label = "উপস্থিত ",
                        value = "${bn(data.presentTotal.toString())} (${bn(data.presentBoys.toString())}/${bn(data.presentGirls.toString())})",
                        accent = EmeraldGrade
                    )
                    InlineStatText(
                        label = "অনুপস্থিত ",
                        value = bn(data.absentCount.toString()),
                        accent = AmberNotice
                    )
                    InlineStatText(
                        label = "শ্রেণি ",
                        value = "${bn(data.markedClasses.toString())}/${bn(data.totalClasses.toString())}",
                        accent = TealDark
                    )
                }
            } else {
                // Row 2 (empty state — strictly 2 compact rows, no button)
                Text(
                    text = "আজ এখনো হাজিরা নেওয়া হয়নি • মোট ${bn(data.totalEnrolled.toString())} জন শিক্ষার্থী (${bn(data.totalClasses.toString())} শ্রেণি)",
                    fontSize = 11.sp,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun InlineStatText(
    label: String,
    value: String,
    accent: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = SlateMuted,
            maxLines = 1
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
    }
}
