@file:OptIn(ExperimentalLayoutApi::class)

package com.kgps.result.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.AcademicYearEngine
import com.kgps.result.AcademicYearSession
import com.kgps.result.PROMO_STATUS_PROMOTED
import com.kgps.result.PROMO_STATUS_REPEATER
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.X_KEY_PROMO_PREV_CLS
import com.kgps.result.X_KEY_PROMO_PREV_ROLL
import com.kgps.result.X_KEY_PROMO_PREV_YEAR
import com.kgps.result.activeClassIds
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.fromBn
import com.kgps.result.ui.components.CompactOptionDropdown
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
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

enum class PreviousYearImportAction(val labelBn: String) {
    PROMOTE("প্রমোশন"),
    REPEAT("রিপিটার"),
    SKIP("এখন আনব না")
}

data class PreviousYearImportCommitItem(
    val sourceStudent: Student,
    val targetCls: Int,
    val newRoll: Int,
    val promoStatus: String
)

private enum class ImportFilterTab(val labelBn: String) {
    PENDING("বাকি"),
    IMPORTED("আনা হয়েছে"),
    ALL("সবাই")
}

private data class ImportDraftState(
    val action: PreviousYearImportAction,
    val targetCls: Int,
    val rollText: String
)

private fun findAlreadyImportedMatch(
    sourceYear: String,
    src: Student,
    currentStudents: List<Student>
): Student? {
    currentStudents.firstOrNull { it.id == src.id }?.let { return it }
    val srcYearKey = AcademicYearEngine.canonicalYearKey(sourceYear)
    if (srcYearKey.isEmpty() || src.cls <= 0 || src.roll <= 0) return null
    return currentStudents.firstOrNull { cur ->
        AcademicYearEngine.canonicalYearKey(cur.x[X_KEY_PROMO_PREV_YEAR].orEmpty()) == srcYearKey &&
            cur.x[X_KEY_PROMO_PREV_CLS]?.toIntOrNull() == src.cls &&
            cur.x[X_KEY_PROMO_PREV_ROLL]?.toIntOrNull() == src.roll
    }
}

private fun nextFreeRoll(
    targetCls: Int,
    currentStudents: List<Student>,
    reservedRolls: Set<Int>
): Int {
    val used = currentStudents
        .filter { it.cls == targetCls && it.roll > 0 }
        .map { it.roll }
        .toMutableSet()
    used.addAll(reservedRolls)
    var candidate = (used.maxOrNull() ?: 0) + 1
    if (candidate <= 0) candidate = 1
    while (candidate in used) candidate++
    return candidate
}

/**
 * নতুন খালি শিক্ষাবর্ষে পূর্বের শিক্ষাবর্ষ থেকে প্রমোশন বা রিপিটার হিসেবে
 * আলাদা আলাদা বা একসাথে শিক্ষার্থী আনার ডায়ালগ।
 * প্রাক্তন (Alumni) এবং অন্যত্র (TC) আলাদাভাবে সংরক্ষিত থাকায় এখানে শুধু সক্রিয় আনয়ন দেখানো হয়।
 */
@Composable
fun ImportFromPreviousYearDialog(
    targetYear: String,
    previousSessions: List<AcademicYearSession>,
    currentStudents: List<Student>,
    settings: Settings,
    onDismiss: () -> Unit,
    onImportStudents: (sourceYear: String, items: List<PreviousYearImportCommitItem>, onComplete: (Int) -> Unit) -> Unit
) {
    val sortedSessions = remember(previousSessions) {
        previousSessions
            .filter { it.students.isNotEmpty() }
            .sortedByDescending {
                AcademicYearEngine.canonicalYearKey(it.year).filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0
            }
    }
    var selectedSourceYear by remember(sortedSessions) {
        mutableStateOf(sortedSessions.firstOrNull()?.year.orEmpty())
    }
    val sourceSession = remember(sortedSessions, selectedSourceYear) {
        sortedSessions.firstOrNull { AcademicYearEngine.isSameYear(it.year, selectedSourceYear) }
            ?: sortedSessions.firstOrNull()
    }
    val sourceYear = sourceSession?.year.orEmpty()
    val sourceStudents = remember(sourceSession) {
        sourceSession?.students
            ?.sortedWith(compareBy({ it.cls }, { if (it.roll > 0) it.roll else Int.MAX_VALUE }, { it.name }))
            .orEmpty()
    }
    val sourceClasses = remember(sourceStudents, settings) {
        val fromSrc = sourceStudents.map { it.cls }.filter { it > 0 }.distinct().sorted()
        if (fromSrc.isNotEmpty()) fromSrc else activeClassIds(settings)
    }
    val targetClassOptions = remember(settings) {
        activeClassIds(settings).filter { it > 0 }.ifEmpty { listOf(1, 2, 3, 4, 5) }
    }

    var selectedSourceCls by remember(sourceClasses) {
        mutableIntStateOf(sourceClasses.firstOrNull() ?: 1)
    }
    var filterTab by remember { mutableStateOf(ImportFilterTab.PENDING) }
    var searchQuery by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var savingSingleId by remember { mutableStateOf<String?>(null) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    val alreadyImportedMap = remember(sourceYear, sourceStudents, currentStudents) {
        sourceStudents.mapNotNull { src ->
            findAlreadyImportedMatch(sourceYear, src, currentStudents)?.let { src.id to it }
        }.toMap()
    }

    var draftMap by remember(sourceYear) { mutableStateOf<Map<String, ImportDraftState>>(emptyMap()) }

    fun defaultTargetClsForPromote(srcCls: Int): Int {
        val next = AcademicYearEngine.nextStandardClassAfter(srcCls, settings)
        return (next ?: srcCls).coerceIn(1, 20)
    }

    fun getOrDefaultDraft(src: Student): ImportDraftState {
        draftMap[src.id]?.let { return it }
        return ImportDraftState(
            action = PreviousYearImportAction.SKIP,
            targetCls = defaultTargetClsForPromote(src.cls),
            rollText = ""
        )
    }

    fun computeAutoRoll(src: Student, targetCls: Int): Int {
        val reserved = draftMap.entries
            .filter { it.key != src.id && it.key !in alreadyImportedMap }
            .filter { it.value.action != PreviousYearImportAction.SKIP && it.value.targetCls == targetCls }
            .mapNotNull { fromBn(it.value.rollText).toIntOrNull()?.takeIf { r -> r > 0 } }
            .toSet()
        return nextFreeRoll(targetCls, currentStudents, reserved)
    }

    fun setRowAction(src: Student, action: PreviousYearImportAction) {
        inlineError = null
        val nextCls = when (action) {
            PreviousYearImportAction.PROMOTE -> defaultTargetClsForPromote(src.cls)
            PreviousYearImportAction.REPEAT -> src.cls.coerceIn(1, 20)
            PreviousYearImportAction.SKIP -> getOrDefaultDraft(src).targetCls
        }
        val rollText = if (action == PreviousYearImportAction.SKIP) {
            ""
        } else {
            val existingRoll = draftMap[src.id]?.takeIf { it.targetCls == nextCls }?.rollText.orEmpty()
            existingRoll.ifBlank { computeAutoRoll(src, nextCls).toString() }
        }
        draftMap = draftMap + (src.id to ImportDraftState(action = action, targetCls = nextCls, rollText = rollText))
    }

    fun setRowRoll(src: Student, rawRoll: String) {
        inlineError = null
        val digits = fromBn(rawRoll).filter { it.isDigit() }.take(4)
        val cur = getOrDefaultDraft(src)
        draftMap = draftMap + (src.id to cur.copy(rollText = digits))
    }

    fun setRowTargetClass(src: Student, nextCls: Int) {
        inlineError = null
        val cur = getOrDefaultDraft(src)
        val autoRoll = computeAutoRoll(src, nextCls)
        draftMap = draftMap + (src.id to cur.copy(targetCls = nextCls, rollText = autoRoll.toString()))
    }

    fun selectAllVisibleWithAction(rows: List<Student>, action: PreviousYearImportAction) {
        inlineError = null
        val nextMap = draftMap.toMutableMap()
        val reservedByCls = mutableMapOf<Int, MutableSet<Int>>()
        nextMap.forEach { (id, st) ->
            if (id !in alreadyImportedMap && st.action != PreviousYearImportAction.SKIP) {
                fromBn(st.rollText).toIntOrNull()?.takeIf { it > 0 }?.let { r ->
                    reservedByCls.getOrPut(st.targetCls) { mutableSetOf() }.add(r)
                }
            }
        }
        rows.filter { it.id !in alreadyImportedMap }.forEach { src ->
            if (action == PreviousYearImportAction.PROMOTE && src.cls == 5) {
                return@forEach
            }
            val tgtCls = when (action) {
                PreviousYearImportAction.PROMOTE -> defaultTargetClsForPromote(src.cls)
                PreviousYearImportAction.REPEAT -> src.cls.coerceIn(1, 20)
                PreviousYearImportAction.SKIP -> src.cls.coerceIn(1, 20)
            }
            if (action == PreviousYearImportAction.SKIP) {
                nextMap[src.id] = ImportDraftState(PreviousYearImportAction.SKIP, tgtCls, "")
            } else {
                val resSet = reservedByCls.getOrPut(tgtCls) { mutableSetOf() }
                val assigned = nextFreeRoll(tgtCls, currentStudents, resSet)
                resSet.add(assigned)
                nextMap[src.id] = ImportDraftState(action, tgtCls, assigned.toString())
            }
        }
        draftMap = nextMap
    }

    val selectedCommitItems = remember(draftMap, sourceStudents, alreadyImportedMap) {
        sourceStudents.mapNotNull { src ->
            if (src.id in alreadyImportedMap) return@mapNotNull null
            val draft = draftMap[src.id] ?: return@mapNotNull null
            if (draft.action == PreviousYearImportAction.SKIP) return@mapNotNull null
            val rollInt = fromBn(draft.rollText).toIntOrNull() ?: 0
            PreviousYearImportCommitItem(
                sourceStudent = src,
                targetCls = draft.targetCls,
                newRoll = rollInt,
                promoStatus = if (draft.action == PreviousYearImportAction.PROMOTE) PROMO_STATUS_PROMOTED else PROMO_STATUS_REPEATER
            )
        }
    }

    val duplicateKeys = remember(selectedCommitItems, currentStudents) {
        val dupIds = mutableSetOf<String>()
        val existingByClsRoll = currentStudents
            .filter { it.roll > 0 }
            .map { it.cls to it.roll }
            .toSet()
        val seenBatch = mutableMapOf<Pair<Int, Int>, MutableList<String>>()
        selectedCommitItems.forEach { item ->
            if (item.newRoll <= 0) {
                dupIds.add(item.sourceStudent.id)
                return@forEach
            }
            val key = item.targetCls to item.newRoll
            if (key in existingByClsRoll) {
                dupIds.add(item.sourceStudent.id)
            }
            seenBatch.getOrPut(key) { mutableListOf() }.add(item.sourceStudent.id)
        }
        seenBatch.values.filter { it.size > 1 }.forEach { dupIds.addAll(it) }
        dupIds
    }

    val classStudents = remember(sourceStudents, selectedSourceCls) {
        sourceStudents.filter { it.cls == selectedSourceCls }
    }
    val q = searchQuery.trim().lowercase()
    val qDigits = fromBn(q)
    val visibleRows = remember(classStudents, filterTab, alreadyImportedMap, q, qDigits) {
        classStudents.filter { src ->
            val imported = src.id in alreadyImportedMap
            val tabMatch = when (filterTab) {
                ImportFilterTab.PENDING -> !imported
                ImportFilterTab.IMPORTED -> imported
                ImportFilterTab.ALL -> true
            }
            val searchMatch = q.isEmpty() ||
                src.name.lowercase().contains(q) ||
                src.guardian.lowercase().contains(q) ||
                src.roll.toString().contains(qDigits)
            tabMatch && searchMatch
        }
    }

    val totalPendingInSource = remember(sourceStudents, alreadyImportedMap) {
        sourceStudents.count { it.id !in alreadyImportedMap }
    }
    val totalImportedInSource = alreadyImportedMap.size

    Dialog(
        onDismissRequest = { if (!saving && savingSingleId == null) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Surface(
                    color = TealSoft,
                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = TealDark,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "পূর্বের বছর থেকে শিক্ষার্থী আনুন",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = TealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${bn(sourceYear)} → ${bn(targetYear)} · আনা হয়েছে ${bn(totalImportedInSource.toString())} জন · বাকি ${bn(totalPendingInSource.toString())} জন",
                                fontSize = 11.sp,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { if (!saving && savingSingleId == null) onDismiss() },
                            modifier = Modifier.testTag("import_prev_year_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateText)
                        }
                    }
                }

                if (sortedSessions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "আগের কোনো শিক্ষাবর্ষে শিক্ষার্থী পাওয়া যায়নি।",
                            color = SlateMuted,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (sortedSessions.size > 1) {
                            CompactOptionDropdown(
                                label = "উৎস শিক্ষাবর্ষ",
                                valueText = "${bn(sourceYear)} (${bn(sourceStudents.size.toString())} জন)",
                                options = sortedSessions.map { it.year },
                                isSelected = { AcademicYearEngine.isSameYear(it, sourceYear) },
                                optionLabel = { yr ->
                                    val cnt = sortedSessions.firstOrNull { AcademicYearEngine.isSameYear(it.year, yr) }?.students?.size ?: 0
                                    "${bn(yr)} (${bn(cnt.toString())} জন)"
                                },
                                onSelect = {
                                    selectedSourceYear = it
                                    draftMap = emptyMap()
                                },
                                testTag = "import_prev_year_source_dropdown"
                            )
                        }

                        // Class chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(sourceClasses, key = { it }) { c ->
                                val clsPending = sourceStudents.count { it.cls == c && it.id !in alreadyImportedMap }
                                FilterChip(
                                    selected = selectedSourceCls == c,
                                    onClick = { selectedSourceCls = c },
                                    label = {
                                        Text(
                                            text = if (clsPending > 0) "${classShortBn(c, settings)} (${bn(clsPending.toString())})" else "${classShortBn(c, settings)} ✓",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selectedSourceCls == c),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("import_prev_year_class_chip_$c")
                                )
                            }
                        }

                        // Search & Filter tabs
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("নাম বা পূর্বের রোল খুঁজুন...", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_prev_year_search_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ImportFilterTab.entries.forEach { tab ->
                                    val selected = filterTab == tab
                                    FilterChip(
                                        selected = selected,
                                        onClick = { filterTab = tab },
                                        label = { Text(tab.labelBn, fontSize = 11.5.sp) },
                                        colors = appFilterChipColors(),
                                        border = appFilterChipBorder(selected),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            if (visibleRows.any { it.id !in alreadyImportedMap }) {
                                TextButton(
                                    onClick = {
                                        val action = if (selectedSourceCls == 5) PreviousYearImportAction.REPEAT else PreviousYearImportAction.PROMOTE
                                        selectAllVisibleWithAction(visibleRows, action)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = if (selectedSourceCls == 5) "সবাইকে রিপিটার" else "সবাইকে প্রমোশন",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TealDark
                                    )
                                }
                            }
                        }

                        if (selectedSourceCls == 5) {
                            Surface(
                                color = AmberBg,
                                border = BorderStroke(1.dp, AmberBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "৫ম শ্রেণির বিদায়ী (প্রাক্তন) ও অন্যত্র (TC) আলাদাভাবে সংরক্ষিত থাকে। এখান থেকে শুধু প্রয়োজনে রিপিটার বা অন্য শ্রেণিতে আনতে পারবেন।",
                                    fontSize = 11.sp,
                                    color = AmberNotice,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        inlineError?.let { msg ->
                            Surface(
                                color = RoseBg,
                                border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                                    Text(text = msg, fontSize = 11.5.sp, color = RoseDanger)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = SlateOutline)

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (visibleRows.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when (filterTab) {
                                            ImportFilterTab.PENDING -> "এই শ্রেণির সবাইকে ইতিমধ্যে আনা হয়েছে ✓"
                                            ImportFilterTab.IMPORTED -> "এই শ্রেণি থেকে এখনো কাউকে আনা হয়নি"
                                            ImportFilterTab.ALL -> "কোনো শিক্ষার্থী পাওয়া যায়নি"
                                        },
                                        fontSize = 12.5.sp,
                                        color = SlateMuted
                                    )
                                }
                            }
                        }
                        items(visibleRows, key = { it.id }) { src ->
                            val importedMatch = alreadyImportedMap[src.id]
                            val draft = getOrDefaultDraft(src)
                            val isDup = src.id in duplicateKeys
                            val isBusySingle = savingSingleId == src.id

                            ImportStudentRowCard(
                                sourceStudent = src,
                                sourceYear = sourceYear,
                                importedMatch = importedMatch,
                                draft = draft,
                                targetClassOptions = targetClassOptions,
                                settings = settings,
                                isDuplicateOrInvalidRoll = isDup,
                                isBusySingle = isBusySingle,
                                globalSaving = saving,
                                onSelectAction = { setRowAction(src, it) },
                                onChangeTargetCls = { setRowTargetClass(src, it) },
                                onChangeRoll = { setRowRoll(src, it) },
                                onImportSingle = {
                                    val rollInt = fromBn(draft.rollText).toIntOrNull() ?: 0
                                    if (draft.action == PreviousYearImportAction.SKIP) {
                                        inlineError = "আগে প্রমোশন বা রিপিটার নির্বাচন করুন।"
                                    } else if (rollInt <= 0 || isDup) {
                                        inlineError = "সঠিক ও ইউনিক রোল নম্বর দিন।"
                                    } else {
                                        savingSingleId = src.id
                                        inlineError = null
                                        val item = PreviousYearImportCommitItem(
                                            sourceStudent = src,
                                            targetCls = draft.targetCls,
                                            newRoll = rollInt,
                                            promoStatus = if (draft.action == PreviousYearImportAction.PROMOTE) {
                                                PROMO_STATUS_PROMOTED
                                            } else {
                                                PROMO_STATUS_REPEATER
                                            }
                                        )
                                        onImportStudents(sourceYear, listOf(item)) { count ->
                                            savingSingleId = null
                                            if (count > 0) {
                                                draftMap = draftMap - src.id
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // Bottom bar
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedCommitItems.isEmpty()) {
                                        "যাদের আনবেন তাদের নির্বাচন করুন"
                                    } else {
                                        "নির্বাচিত: ${bn(selectedCommitItems.size.toString())} জন"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = SlateText
                                )
                                if (duplicateKeys.isNotEmpty()) {
                                    Text(
                                        text = "${bn(duplicateKeys.size.toString())} জনের রোল নম্বর ডুপ্লিকেট বা ফাঁকা",
                                        fontSize = 11.sp,
                                        color = RoseDanger
                                    )
                                } else {
                                    Text(
                                        text = "নম্বর ও উপস্থিতি ছাড়াই শুধু প্রোফাইল ও ছবি আসবে",
                                        fontSize = 10.5.sp,
                                        color = SlateMuted
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (duplicateKeys.isNotEmpty()) {
                                        inlineError = "একই শ্রেণিতে ডুপ্লিকেট বা ফাঁকা রোল রাখা যাবে না।"
                                        return@Button
                                    }
                                    saving = true
                                    inlineError = null
                                    onImportStudents(sourceYear, selectedCommitItems) { count ->
                                        saving = false
                                        if (count > 0) {
                                            val importedIds = selectedCommitItems.map { it.sourceStudent.id }.toSet()
                                            draftMap = draftMap.filterKeys { it !in importedIds }
                                        }
                                    }
                                },
                                enabled = selectedCommitItems.isNotEmpty() && duplicateKeys.isEmpty() && !saving && savingSingleId == null,
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("import_prev_year_commit_btn")
                            ) {
                                if (saving) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (selectedCommitItems.isEmpty()) "আনুন" else "সবাইকে আনুন (${bn(selectedCommitItems.size.toString())})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportStudentRowCard(
    sourceStudent: Student,
    sourceYear: String,
    importedMatch: Student?,
    draft: ImportDraftState,
    targetClassOptions: List<Int>,
    settings: Settings,
    isDuplicateOrInvalidRoll: Boolean,
    isBusySingle: Boolean,
    globalSaving: Boolean,
    onSelectAction: (PreviousYearImportAction) -> Unit,
    onChangeTargetCls: (Int) -> Unit,
    onChangeRoll: (String) -> Unit,
    onImportSingle: () -> Unit
) {
    val isImported = importedMatch != null
    val isSelected = !isImported && draft.action != PreviousYearImportAction.SKIP

    Surface(
        color = when {
            isImported -> EmeraldSoft.copy(alpha = 0.55f)
            isDuplicateOrInvalidRoll -> RoseBg
            isSelected -> TealSoft
            else -> SlateBg
        },
        border = BorderStroke(
            1.dp,
            when {
                isImported -> EmeraldGrade.copy(alpha = 0.45f)
                isDuplicateOrInvalidRoll -> RoseDanger.copy(alpha = 0.55f)
                isSelected -> TealPrimary.copy(alpha = 0.45f)
                else -> SlateOutline
            }
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("import_prev_row_${sourceStudent.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = if (isImported) EmeraldSoft else IndigoSoft,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (sourceStudent.roll > 0) bn(sourceStudent.roll.toString()) else "—",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isImported) EmeraldGrade else IndigoOffice,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = sourceStudent.name.ifBlank { "নামহীন শিক্ষার্থী" },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${bn(sourceYear)} · ${classNameBn(sourceStudent.cls, settings)} শ্রেণি" +
                            if (sourceStudent.guardian.isNotBlank()) " · ${sourceStudent.guardian}" else "",
                        fontSize = 11.sp,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (importedMatch != null) {
                    Surface(
                        color = EmeraldSoft,
                        border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldGrade, modifier = Modifier.size(14.dp))
                            Text(
                                text = "আনা হয়েছে (${classShortBn(importedMatch.cls, settings)} · রোল ${bn(importedMatch.roll.toString())})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGrade
                            )
                        }
                    }
                }
            }

            if (!isImported) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PreviousYearImportAction.entries.forEach { action ->
                        val active = draft.action == action
                        FilterChip(
                            selected = active,
                            onClick = { onSelectAction(action) },
                            label = {
                                Text(
                                    text = action.labelBn,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(active),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("import_prev_action_${sourceStudent.id}_${action.name}")
                        )
                    }
                }

                if (isSelected) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1.2f)) {
                            CompactOptionDropdown(
                                label = "নতুন শ্রেণি",
                                valueText = classNameBn(draft.targetCls, settings),
                                options = targetClassOptions,
                                isSelected = { it == draft.targetCls },
                                optionLabel = { classNameBn(it, settings) },
                                onSelect = onChangeTargetCls,
                                testTag = "import_prev_target_cls_${sourceStudent.id}"
                            )
                        }
                        OutlinedTextField(
                            value = draft.rollText,
                            onValueChange = onChangeRoll,
                            label = { Text("নতুন রোল", fontSize = 11.sp) },
                            singleLine = true,
                            isError = isDuplicateOrInvalidRoll,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("import_prev_roll_${sourceStudent.id}")
                        )
                        OutlinedButton(
                            onClick = onImportSingle,
                            enabled = !globalSaving && !isBusySingle && !isDuplicateOrInvalidRoll,
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("import_prev_single_btn_${sourceStudent.id}")
                        ) {
                            if (isBusySingle) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                            } else {
                                Text("আনুন", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TealDark)
                            }
                        }
                    }
                }
            }
        }
    }
}
