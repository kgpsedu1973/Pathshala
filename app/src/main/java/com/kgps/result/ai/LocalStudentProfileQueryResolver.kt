package com.kgps.result.ai

import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentProfileHelper
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.hasName
import com.kgps.result.isSpecialNeeds

/**
 * শিক্ষার্থীর প্রোফাইল সম্পর্কিত সরাসরি প্রশ্ন (যেমন: পিতার নাম, মাতার নাম, জন্মতারিখ, বয়স,
 * মোবাইল, ঠিকানা, ইমেইল, ধর্ম, লিঙ্গ, ভর্তির তারিখ, কাস্টম ফিল্ড ইত্যাদি) বাহ্যিক AI-তে না পাঠিয়ে
 * ডিভাইস থেকে তাৎক্ষণিক ও ১০০% নির্ভুলভাবে উত্তর দেয়।
 */
object LocalStudentProfileQueryResolver {

    private enum class ProfileFactKind(val columnHeaderBn: String) {
        FATHER("পিতার নাম"),
        MOTHER("মাতার নাম"),
        GUARDIAN("অভিভাবক"),
        DOB("জন্মতারিখ"),
        AGE("বয়স"),
        MOBILE("মোবাইল"),
        ADDRESS("ঠিকানা"),
        EMAIL("ইমেইল"),
        ADMISSION_DATE("ভর্তির তারিখ"),
        RELIGION("ধর্ম"),
        GENDER("লিঙ্গ"),
        SPECIAL_NEEDS("বিশেষ চাহিদা"),
        ROLL_CLASS("শ্রেণি ও রোল"),
        STUDENT_CODE("শিক্ষার্থী আইডি"),
        PROFILE_OVERVIEW("সম্পূর্ণ প্রোফাইল")
    }

    private data class MatchedFactRequest(
        val kinds: List<ProfileFactKind>,
        val customFieldKeys: List<Pair<String, String>> // key to label
    ) {
        val isEmpty: Boolean get() = kinds.isEmpty() && customFieldKeys.isEmpty()
    }

    private val NON_CONTACT_NUMBER_PHRASES = listOf(
        "রোল নম্বর", "নম্বর বিভাজন", "নম্বরপত্র", "মোট নম্বর", "গড় নম্বর", "গড় নম্বর",
        "পরীক্ষার নম্বর", "প্রান্তিক নম্বর", "নম্বর কত", "নম্বর তালিকা", "নম্বরের", "মার্ক",
        "জন্ম নিবন্ধন নম্বর", "জন্মনিবন্ধন নম্বর", "নিবন্ধন নম্বর"
    )

    private val TEACHER_HINTS = listOf(
        "শিক্ষক", "শিক্ষিকা", "প্রধান শিক্ষক", "সহকারী শিক্ষক", "স্যার", "ম্যাডাম", "আপু", "মাস্টার",
        "teacher", "sir", "madam", "head teacher", "ht"
    )

    private val SCHOOL_SELF_HINTS = listOf(
        "বিদ্যালয়ের", "বিদ্যালয়ের", "স্কুলের", "প্রতিষ্ঠানের", "বিদ্যালয় ঠিকানা", "বিদ্যালয়ের ঠিকানা",
        "স্কুল ঠিকানা", "school address", "school email", "school phone"
    )

    private val ANALYTICAL_OR_OTHER_MODULE_HINTS = listOf(
        "ফলাফল", "রেজাল্ট", "গড়", "গড়", "পাস", "উত্তীর্ণ", "ফেল", "অনুত্তীর্ণ", "মেধা", "গ্রেড", "জিপিএ",
        "মার্ক", "পরীক্ষা", "প্রান্তিক", "মূল্যায়ন", "মূল্যায়ন", "বিষয়", "বিষয়", "দুর্বল", "সর্বোচ্চ", "সর্বনিম্ন",
        "হাজিরা", "উপস্থিতি", "অনুপস্থিতি", "কার্যদিবস", "চার্ট", "গ্রাফ", "পাই", "ডোনাট", "লাইন", "বার",
        "তুলনা", "বিশ্লেষণ", "সারসংক্ষেপ", "সারাংশ", "ওভারভিউ", "রিপোর্ট কার্ড", "টেবুলেশন", "প্রবেশপত্র",
        "আসন", "সিট প্ল্যান", "প্রশংসাপত্র", "প্রত্যয়ন", "প্রত্যয়ন", "মতামত", "চিঠি", "নোটিশ", "বক্তব্য",
        "জরিপ", "হিসাব", "ক্যাশবুক", "বকেয়া", "বকেয়া", "বাজেট", "আয়", "আয়", "ব্যয়", "ব্যয়", "খরচ",
        "রিটার্ন", "স্ক্যান", "ওসিআর", "কেন", "কীভাবে", "কিভাবে", "পরামর্শ", "result", "marks", "grade",
        "pass", "fail", "merit", "attendance", "chart", "graph", "compare", "summary", "report card",
        "admit", "seat", "testimonial", "remark", "letter", "notice", "survey", "ledger", "return", "scan"
    )

    private val MOTHER_STANDALONE_REGEX = Regex("(^|[\\s,.?])মা(য়ের|য়ের|এর|\\s|$|\\?)")

    fun tryResolve(
        query: String,
        plan: AiQueryPlan,
        settings: Settings,
        students: List<Student>,
        permissions: TeacherPermissions,
        focusedStudentId: String?
    ): StructuredAiResponse? {
        val raw = query.trim()
        val norm = LocalSensitiveVaultResolver.normalizeBnForSearch(raw)
        if (norm.isEmpty()) return null

        // শিক্ষক বা বিদ্যালয় নিজস্ব তথ্য বা বিশ্লেষণাত্মক/জেনারেটিভ প্রশ্ন হলে এখানে আটকাবো না
        if (TEACHER_HINTS.any { norm.contains(LocalSensitiveVaultResolver.normalizeBnForSearch(it)) }) return null
        if (ANALYTICAL_OR_OTHER_MODULE_HINTS.any { norm.contains(LocalSensitiveVaultResolver.normalizeBnForSearch(it)) }) return null

        val factRequest = detectRequestedFacts(norm, settings)
        if (factRequest.isEmpty) return null

        val accessibleStudents = students.filter { it.hasName && permissions.canAccessClass(it.cls) }
        val matchedByNameOrRoll = LocalSensitiveVaultResolver.findMatchingStudents(
            query = raw,
            plan = plan,
            students = accessibleStudents,
            focusedStudentId = focusedStudentId
        )

        val asksAllInClass = norm.contains("সবার") || norm.contains("সবাই") ||
            norm.contains("সকল") || norm.contains("তালিকা") || norm.contains("all")

        val targets: List<Student> = when {
            plan.classIds.isNotEmpty() && matchedByNameOrRoll.isNotEmpty() && !asksAllInClass -> {
                val filtered = matchedByNameOrRoll.filter { it.cls in plan.classIds }
                filtered.ifEmpty { matchedByNameOrRoll }
            }
            matchedByNameOrRoll.isNotEmpty() && !asksAllInClass -> matchedByNameOrRoll
            plan.classIds.isNotEmpty() && asksAllInClass -> {
                accessibleStudents.filter { it.cls in plan.classIds }
                    .sortedWith(compareBy({ it.cls }, { it.roll }))
            }
            plan.classIds.isNotEmpty() && plan.roll == null && matchedByNameOrRoll.isEmpty() -> {
                // যেমন: "পঞ্চম শ্রেণির পিতার নাম"
                accessibleStudents.filter { it.cls in plan.classIds }
                    .sortedWith(compareBy({ it.cls }, { it.roll }))
            }
            else -> emptyList()
        }

        // কোনো শিক্ষার্থী না মিললে বিদ্যালয়ের ঠিকানা/ফোন/ইমেইল প্রশ্ন হলে AI/সেটিংসে যেতে দাও
        if (targets.isEmpty() && SCHOOL_SELF_HINTS.any { norm.contains(LocalSensitiveVaultResolver.normalizeBnForSearch(it)) }) {
            return null
        }

        if (targets.isEmpty()) {
            // যেমন "রোল ৯৯ এর পিতার নাম" বা অজানা নাম
            if (plan.roll != null || factRequest.kinds.any {
                    it == ProfileFactKind.FATHER || it == ProfileFactKind.MOTHER ||
                        it == ProfileFactKind.DOB || it == ProfileFactKind.AGE ||
                        it == ProfileFactKind.MOBILE || it == ProfileFactKind.ADMISSION_DATE ||
                        it == ProfileFactKind.PROFILE_OVERVIEW
                } || factRequest.customFieldKeys.isNotEmpty()
            ) {
                val fieldNames = formatRequestedFieldLabels(factRequest)
                val rollHint = plan.roll?.let { " (রোল ${bn(it.toString())})" }.orEmpty()
                return StructuredAiResponse(
                    summaryText = "আপনার প্রশ্নের সাথে মিলে এমন কোনো শিক্ষার্থী$rollHint খুঁজে পাওয়া যায়নি, তাই $fieldNames দেখানো যায়নি। অনুগ্রহ করে শিক্ষার্থীর সঠিক নাম অথবা শ্রেণি ও রোল লিখে আবার চেষ্টা করুন।",
                    links = listOf(
                        AiActionLink("roster_search", "শিক্ষার্থী তালিকা দেখুন", "সকল শিক্ষার্থীর নাম ও রোল খুঁজুন", AiLinkTarget.ROSTER, null, AiTone.TEAL)
                    ),
                    followUpSuggestions = listOf(
                        "পঞ্চম শ্রেণির রোল ১ এর পিতার নাম",
                        "সকল শ্রেণির শিক্ষার্থী সংখ্যা কত?"
                    ),
                    usedSources = listOf(AiSourceBadge(AiDataModule.STUDENTS_RESULTS, "শিক্ষার্থী প্রোফাইল (লোকাল)", 0, "AI-তে পাঠানো হয়নি")),
                    handledLocallyNoAi = true
                )
            }
            return null
        }

        val resolvedKinds = if (ProfileFactKind.PROFILE_OVERVIEW in factRequest.kinds && targets.size == 1) {
            listOf(
                ProfileFactKind.ROLL_CLASS,
                ProfileFactKind.FATHER,
                ProfileFactKind.MOTHER,
                ProfileFactKind.DOB,
                ProfileFactKind.AGE,
                ProfileFactKind.MOBILE,
                ProfileFactKind.ADDRESS,
                ProfileFactKind.EMAIL,
                ProfileFactKind.RELIGION,
                ProfileFactKind.GENDER,
                ProfileFactKind.ADMISSION_DATE,
                ProfileFactKind.STUDENT_CODE
            )
        } else {
            factRequest.kinds.filterNot { it == ProfileFactKind.PROFILE_OVERVIEW }
        }

        val requestedPairs = buildList {
            resolvedKinds.forEach { k -> add(k.columnHeaderBn to { s: Student -> readFactValue(s, k, settings) }) }
            factRequest.customFieldKeys.forEach { (cfKey, cfLabel) ->
                add(cfLabel to { s: Student -> s.x[cfKey]?.trim().orEmpty() })
            }
        }

        val links = mutableListOf<AiActionLink>()
        if (targets.size == 1) {
            val st = targets.first()
            val clsShort = classShortBn(st.cls, settings)
            val rollBn = bn(st.roll.toString())
            val isOverview = ProfileFactKind.PROFILE_OVERVIEW in factRequest.kinds

            val presentFacts = requestedPairs.map { (lbl, getter) -> lbl to getter(st) }
                .filter { !isOverview || it.second.isNotBlank() }

            val summaryText = if (!isOverview && presentFacts.size == 1) {
                val (lbl, value) = presentFacts.first()
                if (value.isNotBlank()) {
                    "${st.name} ($clsShort, রোল $rollBn)-এর $lbl: $value"
                } else {
                    "${st.name} ($clsShort, রোল $rollBn)-এর $lbl এখনো অ্যাপে সংরক্ষিত নেই। নিচের প্রোফাইল বাটনে ট্যাপ করে যোগ করতে পারেন।"
                }
            } else {
                buildString {
                    appendLine("${st.name} ($clsShort, রোল $rollBn)-এর তথ্য:")
                    var anyFound = false
                    presentFacts.forEach { (lbl, value) ->
                        if (value.isNotBlank()) {
                            appendLine("• $lbl: $value")
                            anyFound = true
                        } else if (!isOverview) {
                            appendLine("• $lbl: সংরক্ষিত নেই")
                        }
                    }
                    if (!anyFound && isOverview) {
                        append("অতিরিক্ত প্রোফাইল তথ্য এখনো সংরক্ষিত নেই।")
                    }
                }.trim()
            }

            val kpis = buildList {
                if (!isOverview && presentFacts.isNotEmpty()) {
                    presentFacts.take(3).forEach { (lbl, value) ->
                        add(
                            AiKpiCard(
                                label = lbl,
                                value = value.ifBlank { "সংরক্ষিত নেই" },
                                subtitle = "${st.name} · $clsShort, রোল $rollBn",
                                tone = if (value.isNotBlank()) AiTone.TEAL else AiTone.AMBER
                            )
                        )
                    }
                }
                add(
                    AiKpiCard(
                        label = "শিক্ষার্থী",
                        value = st.name,
                        subtitle = "${classNameBn(st.cls, settings)}, রোল $rollBn",
                        tone = AiTone.INDIGO
                    )
                )
            }

            links.add(
                AiActionLink(
                    id = "stu_editor_${st.id}",
                    labelBn = "${st.name} · প্রোফাইল",
                    subtitleBn = "$clsShort রোল $rollBn · সম্পাদনা করুন",
                    target = AiLinkTarget.STUDENT_EDITOR,
                    payloadId = st.id,
                    tone = AiTone.TEAL
                )
            )
            links.add(
                AiActionLink(
                    id = "stu_report_${st.id}",
                    labelBn = "রিপোর্ট কার্ড দেখুন",
                    subtitleBn = st.name,
                    target = AiLinkTarget.STUDENT_REPORT,
                    payloadId = st.id,
                    tone = AiTone.INDIGO
                )
            )

            val nextFollowUps = buildList {
                if (ProfileFactKind.FATHER !in resolvedKinds) add("${st.name}-এর পিতার নাম")
                if (ProfileFactKind.MOTHER !in resolvedKinds) add("${st.name}-এর মাতার নাম")
                if (ProfileFactKind.DOB !in resolvedKinds) add("${st.name}-এর জন্মতারিখ ও বয়স")
                add("${st.name}-এর ফলাফল দেখতে চাই")
            }.take(3)

            return StructuredAiResponse(
                summaryText = summaryText,
                kpis = kpis.take(4),
                links = links,
                followUpSuggestions = nextFollowUps,
                usedSources = listOf(
                    AiSourceBadge(AiDataModule.STUDENTS_RESULTS, "শিক্ষার্থী প্রোফাইল (লোকাল)", 1, "AI-তে পাঠানো হয়নি")
                ),
                includeContactInfoUsed = requestedPairs.any { it.first == "মোবাইল" || it.first == "ঠিকানা" || it.first == "ইমেইল" },
                handledLocallyNoAi = true
            )
        }

        // একাধিক শিক্ষার্থী মিললে ছক আকারে দেখাও (সর্বোচ্চ ৪০ জন)
        val shownTargets = targets.take(40)
        val colPairs = requestedPairs.take(3)
        val headers = listOf("শ্রেণি", "রোল", "নাম") + colPairs.map { it.first }
        val rows = shownTargets.map { st ->
            listOf(
                classShortBn(st.cls, settings),
                bn(st.roll.toString()),
                st.name
            ) + colPairs.map { (_, getter) -> getter(st).ifBlank { "—" } }
        }
        val firstCol = colPairs.firstOrNull()
        val savedCount = if (firstCol != null) targets.count { firstCol.second(it).isNotBlank() } else targets.size
        val fieldLabelsText = colPairs.joinToString(", ") { it.first }
        val summaryText = buildString {
            append("মোট ${bn(targets.size.toString())} জন শিক্ষার্থীর $fieldLabelsText নিচে দেওয়া হলো")
            if (firstCol != null) {
                append(" (সংরক্ষিত: ${bn(savedCount.toString())}/${bn(targets.size.toString())} জন)")
            }
            if (targets.size > shownTargets.size) {
                append("। প্রথম ${bn(shownTargets.size.toString())} জন দেখানো হয়েছে।")
            } else {
                append("।")
            }
        }

        val firstSt = targets.first()
        links.add(
            AiActionLink(
                id = "stu_editor_${firstSt.id}",
                labelBn = "${firstSt.name} · প্রোফাইল",
                subtitleBn = "${classShortBn(firstSt.cls, settings)} রোল ${bn(firstSt.roll.toString())}",
                target = AiLinkTarget.STUDENT_EDITOR,
                payloadId = firstSt.id,
                tone = AiTone.TEAL
            )
        )
        links.add(
            AiActionLink(
                id = "roster_list",
                labelBn = "শিক্ষার্থী তালিকা",
                subtitleBn = "সকল শিক্ষার্থীর তথ্য দেখুন",
                target = AiLinkTarget.ROSTER,
                payloadId = null,
                tone = AiTone.INDIGO
            )
        )

        return StructuredAiResponse(
            summaryText = summaryText,
            kpis = listOf(
                AiKpiCard("পাওয়া গেছে", bn(targets.size.toString()) + " জন", fieldLabelsText, AiTone.TEAL),
                AiKpiCard("তথ্য সংরক্ষিত", bn(savedCount.toString()) + " জন", "বাকি ${bn((targets.size - savedCount).toString())} জন", if (savedCount == targets.size) AiTone.EMERALD else AiTone.AMBER)
            ),
            tables = listOf(
                AiTableBlock(
                    title = "শিক্ষার্থীদের $fieldLabelsText",
                    headers = headers,
                    rows = rows,
                    tone = AiTone.TEAL
                )
            ),
            links = links,
            followUpSuggestions = listOf(
                "${firstSt.name}-এর সম্পূর্ণ তথ্য",
                "${classNameBn(firstSt.cls, settings)} শ্রেণির ফলাফল কেমন?"
            ),
            usedSources = listOf(
                AiSourceBadge(AiDataModule.STUDENTS_RESULTS, "শিক্ষার্থী প্রোফাইল (লোকাল)", targets.size, "AI-তে পাঠানো হয়নি")
            ),
            includeContactInfoUsed = requestedPairs.any { it.first == "মোবাইল" || it.first == "ঠিকানা" || it.first == "ইমেইল" },
            handledLocallyNoAi = true
        )
    }

    private fun detectRequestedFacts(norm: String, settings: Settings): MatchedFactRequest {
        val kinds = mutableListOf<ProfileFactKind>()
        val customKeys = mutableListOf<Pair<String, String>>()

        fun hasAny(vararg words: String): Boolean =
            words.any { norm.contains(LocalSensitiveVaultResolver.normalizeBnForSearch(it)) }

        if (hasAny("পিতা", "পিতার", "বাবা", "বাবার", "আব্বা", "আব্বু", "father")) {
            kinds.add(ProfileFactKind.FATHER)
        }
        if (hasAny("মাতা", "মাতার", "মায়ের", "মায়ের", "আম্মা", "আম্মু", "mother") || MOTHER_STANDALONE_REGEX.containsMatchIn(norm)) {
            kinds.add(ProfileFactKind.MOTHER)
        }
        if (hasAny("অভিভাবক", "অভিভাবকের", "guardian") &&
            ProfileFactKind.FATHER !in kinds && ProfileFactKind.MOTHER !in kinds
        ) {
            kinds.add(ProfileFactKind.FATHER)
            kinds.add(ProfileFactKind.MOTHER)
        }

        val mentionsBrn = hasAny("নিবন্ধন", "brn", "birth reg", "birth certificate")
        if (!mentionsBrn && hasAny("জন্মতারিখ", "জন্ম তারিখ", "কবে জন্ম", "birth date", "date of birth", "dob")) {
            kinds.add(ProfileFactKind.DOB)
        }
        if (hasAny("বয়স", "বয়স", "age")) {
            kinds.add(ProfileFactKind.AGE)
        }

        var contactSanitized = norm
        NON_CONTACT_NUMBER_PHRASES.forEach { phrase ->
            contactSanitized = contactSanitized.replace(LocalSensitiveVaultResolver.normalizeBnForSearch(phrase), " ")
        }
        if (listOf("মোবাইল", "ফোন", "নাম্বার", "যোগাযোগ", "কন্টাক্ট", "mobile", "phone", "contact", "number")
                .any { contactSanitized.contains(LocalSensitiveVaultResolver.normalizeBnForSearch(it)) }
        ) {
            kinds.add(ProfileFactKind.MOBILE)
        }
        if (hasAny("ঠিকানা", "গ্রাম", "ডাকঘর", "পোস্ট", "ইউনিয়ন", "ইউনিয়ন", "উপজেলা", "থানা", "জেলা", "কোথায় থাকে", "কোথায় থাকে", "address", "village", "union", "upazila", "district")) {
            kinds.add(ProfileFactKind.ADDRESS)
        }
        if (hasAny("ইমেইল", "ই-মেইল", "email", "e-mail", "mail")) {
            kinds.add(ProfileFactKind.EMAIL)
        }
        if (hasAny("ভর্তির তারিখ", "ভর্তি তারিখ", "কবে ভর্তি", "admission date")) {
            kinds.add(ProfileFactKind.ADMISSION_DATE)
        }
        if (hasAny("ধর্ম", "religion")) {
            kinds.add(ProfileFactKind.RELIGION)
        }
        if (hasAny("লিঙ্গ", "জেন্ডার", "gender", "sex")) {
            kinds.add(ProfileFactKind.GENDER)
        }
        if (hasAny("বিশেষ চাহিদা", "প্রতিবন্ধী", "cwsn", "special needs")) {
            kinds.add(ProfileFactKind.SPECIAL_NEEDS)
        }
        if (hasAny("রোল কত", "কোন রোল", "কোন শ্রেণি", "কোন ক্লাস", "রোল ও শ্রেণি", "শ্রেণি ও রোল")) {
            kinds.add(ProfileFactKind.ROLL_CLASS)
        }
        if (!mentionsBrn && hasAny("শিক্ষার্থী আইডি", "স্টুডেন্ট আইডি", "student id", "stu_id")) {
            kinds.add(ProfileFactKind.STUDENT_CODE)
        }

        // কাস্টম ফিল্ড ম্যাচ (সংবেদনশীল নয় এমন)
        settings.customFields.forEach { cf ->
            val lbl = cf.label.trim()
            if (lbl.length < 2) return@forEach
            if (LocalSensitiveVaultResolver.isSensitiveFieldName(cf.key) || LocalSensitiveVaultResolver.isSensitiveFieldName(lbl)) return@forEach
            if (StudentProfileHelper.isHandledProfileCustomField(cf)) return@forEach
            val normLbl = LocalSensitiveVaultResolver.normalizeBnForSearch(lbl)
            if (normLbl.length >= 2 && norm.contains(normLbl)) {
                customKeys.add(cf.key to lbl)
            }
        }

        if (kinds.isEmpty() && customKeys.isEmpty() &&
            hasAny("সম্পূর্ণ তথ্য", "সব তথ্য", "প্রোফাইল", "বিস্তারিত তথ্য", "পরিচিতি", "profile", "details")
        ) {
            kinds.add(ProfileFactKind.PROFILE_OVERVIEW)
        }

        return MatchedFactRequest(kinds = kinds.distinct(), customFieldKeys = customKeys.distinctBy { it.first })
    }

    private fun readFactValue(student: Student, kind: ProfileFactKind, settings: Settings): String = when (kind) {
        ProfileFactKind.FATHER -> StudentProfileHelper.resolveFatherName(student, settings)
        ProfileFactKind.MOTHER -> StudentProfileHelper.resolveMotherName(student, settings)
        ProfileFactKind.GUARDIAN -> student.guardian.trim().ifBlank { StudentProfileHelper.resolveFatherName(student, settings) }
        ProfileFactKind.DOB -> StudentProfileHelper.resolveDob(student, settings).takeIf { it.isNotBlank() }?.let { bn(it) }.orEmpty()
        ProfileFactKind.AGE -> {
            val dob = StudentProfileHelper.resolveDob(student, settings)
            StudentProfileHelper.calculateStudentAge(dob, settings)?.detailedBn.orEmpty()
        }
        ProfileFactKind.MOBILE -> student.mobile.trim().takeIf { it.isNotBlank() }?.let { bn(it) }.orEmpty()
        ProfileFactKind.ADDRESS -> StudentProfileHelper.resolveProfile(student, settings).fullAddress
        ProfileFactKind.EMAIL -> StudentProfileHelper.resolveEmail(student, settings)
        ProfileFactKind.ADMISSION_DATE -> StudentProfileHelper.resolveAdmissionDate(student).takeIf { it.isNotBlank() }?.let { bn(it) }.orEmpty()
        ProfileFactKind.RELIGION -> student.religion.trim()
        ProfileFactKind.GENDER -> StudentProfileHelper.resolveGender(student, settings)?.labelBn.orEmpty()
        ProfileFactKind.SPECIAL_NEEDS -> if (student.isSpecialNeeds) "হ্যাঁ" else "না"
        ProfileFactKind.ROLL_CLASS -> "${classNameBn(student.cls, settings)}, রোল ${bn(student.roll.toString())}"
        ProfileFactKind.STUDENT_CODE -> StudentProfileHelper.resolveStudentCode(student, settings)
        ProfileFactKind.PROFILE_OVERVIEW -> ""
    }

    private fun formatRequestedFieldLabels(req: MatchedFactRequest): String {
        val labels = req.kinds.map { it.columnHeaderBn } + req.customFieldKeys.map { it.second }
        return labels.distinct().joinToString(", ").ifBlank { "তথ্য" }
    }
}
