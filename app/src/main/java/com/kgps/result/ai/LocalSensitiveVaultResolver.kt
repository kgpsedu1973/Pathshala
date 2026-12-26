package com.kgps.result.ai

import android.content.Context
import com.kgps.result.AcademicYearSession
import com.kgps.result.ArchivedStudentRecord
import com.kgps.result.ChildSurveyLocalStore
import com.kgps.result.MonthlyReturnLocalStore
import com.kgps.result.MonthlyReturnReport
import com.kgps.result.MonthlyReturnTeacher
import com.kgps.result.ResultRulesEngine
import com.kgps.result.Settings
import com.kgps.result.Student
import com.kgps.result.StudentProfileHelper
import com.kgps.result.bn
import com.kgps.result.classNameBn
import com.kgps.result.classShortBn
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.fmtEn
import com.kgps.result.fromBn
import com.kgps.result.hasName

/**
 * সংবেদনশীল তথ্য (যেমন: শিক্ষকের NID, ব্যাংক হিসাব, মূল বেতন, শিক্ষার্থীর জন্ম নিবন্ধন নম্বর/BRN,
 * বিদ্যালয়ের EMIS/কোড/দলিল/হিসাব নম্বর) কোনো অবস্থাতেই বাহ্যিক AI API-তে না পাঠিয়ে
 * ১০০% লোকালভাবে ডিভাইস থেকে নিরাপদে দেখানোর রিজলভার।
 */
object LocalSensitiveVaultResolver {

    private val NID_KEYWORDS = listOf(
        "nid", "এনআইডি", "এন আই ডি", "জাতীয় পরিচয়", "জাতীয় পরিচয়", "পরিচয়পত্র", "পরিচয়পত্র",
        "national id", "voter id", "ভোটার", "আইডি কার্ড", "স্মার্ট কার্ড"
    )

    private val BANK_PAY_KEYWORDS = listOf(
        "ব্যাংক", "ব্যাংক হিসাব", "অ্যাকাউন্ট", "একাউন্ট", "স্লিপ হিসাব", "হিসাব নম্বর", "হিসাব নং",
        "বেতন", "মূল বেতন", "বেসিক পে", "স্কেল", "bank", "account", "salary", "basic pay", "pay scale"
    )

    private val SCHOOL_SECRET_KEYWORDS = listOf(
        "emis", "ইএমআইএস", "ইআইআইএন", "eiin", "বিদ্যালয় কোড", "বিদ্যালয়ের কোড", "স্কুল কোড",
        "school code", "দলিল", "খতিয়ান", "খতিয়ান", "দাগ নম্বর", "দাগ নং", "deed", "khatian", "dag",
        "ইউএপিইও", "uapeo", "এটিও", "ato", "api key", "পাসওয়ার্ড", "password", "গোপন"
    )

    private val BRN_KEYWORDS = listOf(
        "brn", "বিআরএন", "জন্ম নিবন্ধন", "জন্মনিবন্ধন", "নিবন্ধন নম্বর", "নিবন্ধন নং",
        "birth reg", "birth certificate", "শিক্ষার্থী আইডি", "student id", "stu_id", "ইউনিক আইডি", "unique id"
    )

    private val TEACHER_HINT_KEYWORDS = listOf(
        "শিক্ষক", "শিক্ষিকা", "প্রধান শিক্ষক", "সহকারী শিক্ষক", "স্যার", "ম্যাডাম", "আপু", "মাস্টার",
        "teacher", "sir", "madam", "head teacher", "ht"
    )

    private val TEACHER_PRIVATE_FIELD_KEYWORDS = listOf(
        "যোগদান", "জয়েনিং", "জয়েনিং", "joining", "জন্ম তারিখ", "জন্মতারিখ", "dob", "birth date",
        "ফোন", "মোবাইল", "নাম্বার", "mobile", "phone", "ইন্ডেক্স", "index", "টিআইএন", "tin", "পাসপোর্ট", "passport"
    )

    private val NAV_ONLY_HINTS = listOf(
        "কোথায় পাবো", "কোথায় পাবো", "কোথায় পাব", "কোথায় পাব", "কোথায় আছে", "কোথায় আছে",
        "কিভাবে যাব", "কীভাবে যাব", "নিয়ে যাও", "নিয়ে যাও", "ওপেন করো", "খোলো", "খুলুন",
        "লিংক দাও", "লিঙ্ক দাও", "অ্যাপে কী কী", "কোন ট্যাবে", "where is", "open ", "go to", "link"
    )

    private val SENSITIVE_FIELD_MARKERS = listOf(
        "nid", "এনআইডি", "পরিচয়", "পরিচয়", "brn", "জন্ম নিবন্ধন", "জন্মনিবন্ধন",
        "bank", "ব্যাংক", "account", "অ্যাকাউন্ট", "একাউন্ট", "salary", "বেতন",
        "tin", "টিআইএন", "passport", "পাসপোর্ট", "pin", "password", "secret", "api"
    )

    private val EXPLICIT_LOCAL_KEYWORDS = listOf(
        "ai ছাড়া", "ai ছাড়া", "ai-তে না", "ai তে না", "লোকালভাবে", "লোকালি", "অফলাইনে",
        "without ai", "no ai", "locally", "local only", "শুধু ডিভাইস"
    )

    private val LONG_NUMERIC_ID_REGEX = Regex("(?<![0-9০-৯])[0-9০-৯]{10,17}(?![0-9০-৯])")
    private val API_KEY_REGEX = Regex("AIza[0-9A-Za-z_\\-]{20,}")

    fun isSensitiveFieldName(nameOrKey: String): Boolean {
        val lower = nameOrKey.lowercase()
        return SENSITIVE_FIELD_MARKERS.any { lower.contains(it) }
    }

    fun isSensitiveQuery(query: String, settings: Settings? = null): Boolean {
        val lower = query.lowercase().trim()
        if (lower.isEmpty()) return false
        if (EXPLICIT_LOCAL_KEYWORDS.any { lower.contains(it) }) return true
        if (NID_KEYWORDS.any { lower.contains(it) }) return true
        if (BRN_KEYWORDS.any { lower.contains(it) }) return true
        if (BANK_PAY_KEYWORDS.any { lower.contains(it) }) return true
        if (SCHOOL_SECRET_KEYWORDS.any { lower.contains(it) }) return true
        val asksTeacher = TEACHER_HINT_KEYWORDS.any { lower.contains(it) }
        if (asksTeacher && TEACHER_PRIVATE_FIELD_KEYWORDS.any { lower.contains(it) }) return true
        if (settings != null && settings.customFields.any { cf ->
                isSensitiveFieldName(cf.key) || isSensitiveFieldName(cf.label)
            } && settings.customFields.any { cf ->
                cf.label.isNotBlank() && lower.contains(cf.label.lowercase()) && isSensitiveFieldName(cf.label)
            }
        ) return true
        return false
    }

    fun maskValue(raw: String, visibleTail: Int = 3): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return "নেই"
        if (clean.length <= visibleTail + 1) return "•".repeat(clean.length.coerceAtLeast(4))
        val tail = clean.takeLast(visibleTail)
        val hiddenCount = (clean.length - visibleTail).coerceIn(4, 10)
        return "•".repeat(hiddenCount) + " " + tail
    }

    /**
     * প্রতিরক্ষা স্তর: বাহ্যিক AI-তে যাওয়ার আগে যেকোনো দীর্ঘ আইডি/NID/BRN/API Key (বাংলা ও ইংরেজি অঙ্ক) স্বয়ংক্রিয়ভাবে মুছে দেয়।
     */
    fun stripSensitiveMarkersForAi(text: String): String {
        var cleaned = API_KEY_REGEX.replace(text, "[REDACTED_KEY]")
        cleaned = LONG_NUMERIC_ID_REGEX.replace(cleaned) { match ->
            val v = match.value
            val ascii = fromBn(v)
            // শুধু মোবাইল (01...) বাদে ১০–১৭ সংখ্যার যেকোনো NID/BRN/ব্যাংক নম্বর গোপন করে দাও
            if (ascii.length == 11 && ascii.startsWith("01")) v else "[গোপন নম্বর]"
        }
        return cleaned
    }

    fun tryResolve(
        ctx: Context,
        ownerId: String,
        query: String,
        plan: AiQueryPlan,
        settings: Settings,
        students: List<Student>,
        selectedYearLeavers: List<ArchivedStudentRecord>,
        allLeaversAcrossYears: List<ArchivedStudentRecord>,
        academicSessions: List<AcademicYearSession>,
        permissions: TeacherPermissions,
        focusedStudentId: String?,
        selectedAcademicYear: String,
        forceLocalOnly: Boolean
    ): StructuredAiResponse? {
        val lower = query.lowercase().trim()
        val sensitive = isSensitiveQuery(query, settings)
        val wantsExplicitLocal = forceLocalOnly || EXPLICIT_LOCAL_KEYWORDS.any { lower.contains(it) }
        val isPureNavQuery = !sensitive && !wantsExplicitLocal &&
            NAV_ONLY_HINTS.any { lower.contains(it) } &&
            query.length <= 72

        if (!sensitive && !wantsExplicitLocal && !isPureNavQuery) {
            return LocalStudentProfileQueryResolver.tryResolve(
                query = query,
                plan = plan,
                settings = settings,
                students = students,
                permissions = permissions,
                focusedStudentId = focusedStudentId
            )
        }

        val sensitiveItems = mutableListOf<AiSensitiveItem>()
        val links = linkedMapOf<AiLinkTarget, AiActionLink>()
        val summaryParts = mutableListOf<String>()
        val tables = mutableListOf<AiTableBlock>()
        val kpis = mutableListOf<AiKpiCard>()

        fun addLink(target: AiLinkTarget, label: String = target.defaultLabelBn, subtitle: String = target.defaultSubtitleBn, payloadId: String? = null, tone: AiTone = AiTone.TEAL) {
            links.putIfAbsent(target, AiActionLink(target.id + "_" + payloadId.orEmpty(), label, subtitle, target, payloadId, tone))
        }

        val accessibleStudents = students.filter { it.hasName && permissions.canAccessClass(it.cls) }
        val matchedStudents = findMatchingStudents(query, plan, accessibleStudents, focusedStudentId)

        if (sensitive) {
            val savedReturns = runCatching { MonthlyReturnLocalStore.loadAllSavedReports(ctx) }.getOrDefault(emptyList())
            val latestReturn = savedReturns.lastOrNull()
            val allTeachers = latestReturn?.teachers.orEmpty()
            val matchedTeachers = findMatchingTeachers(query, allTeachers)

            val asksNid = NID_KEYWORDS.any { lower.contains(it) }
            val asksBankOrPay = BANK_PAY_KEYWORDS.any { lower.contains(it) }
            val asksSchoolSecrets = SCHOOL_SECRET_KEYWORDS.any { lower.contains(it) }
            val asksBrn = BRN_KEYWORDS.any { lower.contains(it) }
            val asksTeacher = TEACHER_HINT_KEYWORDS.any { lower.contains(it) } || matchedTeachers.isNotEmpty()

            // ১) শিক্ষকের তথ্য / NID / ব্যাংক / বেতন
            if (asksTeacher || (asksNid && matchedStudents.isEmpty()) || (asksBankOrPay && !asksSchoolSecrets)) {
                val targetTeachers = if (matchedTeachers.isNotEmpty()) matchedTeachers else allTeachers
                var foundAnyNid = false

                // কাস্টম ফিল্ড বা schoolInfoItems এ NID আছে কিনা চেক করি
                latestReturn?.meta?.schoolInfoItems
                    ?.filter { isSensitiveFieldName(it.key) || isSensitiveFieldName(it.label) }
                    ?.filter { it.value.isNotBlank() }
                    ?.forEachIndexed { idx, item ->
                        if (NID_KEYWORDS.any { item.label.lowercase().contains(it) || item.key.lowercase().contains(it) }) {
                            foundAnyNid = true
                        }
                        sensitiveItems.add(
                            AiSensitiveItem(
                                id = "school_info_sec_$idx",
                                groupTitle = "বিদ্যালয় তথ্য (লোকাল)",
                                label = item.label,
                                value = item.value,
                                maskedValue = maskValue(item.value, 3),
                                requiresUnlock = true
                            )
                        )
                    }

                targetTeachers.take(10).forEachIndexed { idx, t ->
                    val (tName, tMob) = t.splitLinesNameAndMobile()
                    val displayName = tName.ifBlank { "শিক্ষক ${bn((idx + 1).toString())}" }
                    val group = "$displayName (${t.designation})"

                    if (tMob.isNotBlank() && (asksTeacher || asksNid || lower.contains("মোবাইল") || lower.contains("ফোন") || lower.contains("নাম্বার"))) {
                        sensitiveItems.add(
                            AiSensitiveItem("t_mob_$idx", group, "মোবাইল নম্বর", tMob, maskValue(tMob, 4), requiresUnlock = false)
                        )
                    }
                    if (t.bankAccount.isNotBlank() && (asksBankOrPay || asksTeacher || asksNid)) {
                        sensitiveItems.add(
                            AiSensitiveItem("t_bank_$idx", group, "ব্যাংক হিসাব নম্বর", t.bankAccount, maskValue(t.bankAccount, 4), requiresUnlock = true)
                        )
                    }
                    if (t.basicPay.isNotBlank() && (asksBankOrPay || asksTeacher)) {
                        sensitiveItems.add(
                            AiSensitiveItem("t_pay_$idx", group, "মূল বেতন", t.basicPay, maskValue(t.basicPay, 2), requiresUnlock = true)
                        )
                    }
                    if (t.birthDate.isNotBlank() && (asksTeacher || lower.contains("জন্ম") || lower.contains("dob"))) {
                        sensitiveItems.add(
                            AiSensitiveItem("t_dob_$idx", group, "জন্ম তারিখ", t.birthDate, maskValue(t.birthDate, 4), requiresUnlock = false)
                        )
                    }
                    if (t.firstJoiningDate.isNotBlank() && (asksTeacher || lower.contains("যোগদান") || lower.contains("joining"))) {
                        sensitiveItems.add(
                            AiSensitiveItem("t_join_$idx", group, "প্রথম যোগদান", t.firstJoiningDate, t.firstJoiningDate, requiresUnlock = false)
                        )
                    }
                }

                // সেটিংসের শ্রেণি শিক্ষকদের মোবাইল নম্বর (যদি রিটার্নে না থাকে)
                if (targetTeachers.isEmpty() && settings.teachers.isNotEmpty()) {
                    settings.teachers.entries.sortedBy { it.key }.forEach { (cls, tName) ->
                        val mob = settings.teacherMobiles[cls].orEmpty()
                        if (mob.isNotBlank()) {
                            sensitiveItems.add(
                                AiSensitiveItem(
                                    id = "set_t_mob_$cls",
                                    groupTitle = "$tName (${classShortBn(cls, settings)} শ্রেণি শিক্ষক)",
                                    label = "মোবাইল নম্বর",
                                    value = mob,
                                    maskedValue = maskValue(mob, 4),
                                    requiresUnlock = false
                                )
                            )
                        }
                    }
                }

                if (asksNid && !foundAnyNid) {
                    summaryParts.add(
                        "🔒 এই প্রশ্নটি AI-তে পাঠানো হয়নি — সম্পূর্ণ লোকালভাবে ডিভাইস থেকেই যাচাই করা হয়েছে।\n" +
                            "বর্তমানে অ্যাপের মাসিক রিটার্ন বা সেটিংসে শিক্ষকের জন্য আলাদা NID ফিল্ড সংরক্ষিত নেই। " +
                            "তবে মাসিক রিটার্নে সংরক্ষিত শিক্ষকের অন্যান্য গোপনীয় তথ্য (ব্যাংক হিসাব, মূল বেতন, মোবাইল ও জন্মতারিখ) নিচে নিরাপদে দেওয়া হলো।"
                    )
                } else if (sensitiveItems.isNotEmpty()) {
                    summaryParts.add(
                        "🔒 সংবেদনশীল তথ্যটি AI-তে না পাঠিয়ে সরাসরি আপনার ডিভাইস থেকে নিরাপদে আনা হয়েছে। " +
                            "প্রয়োজনে প্রতিটি কার্ডে 'দেখুন' বাটনে ট্যাপ করে আনলক করুন।"
                    )
                } else {
                    summaryParts.add(
                        "🔒 এই প্রশ্নটি AI-তে পাঠানো হয়নি। সংরক্ষিত মাসিক রিটার্ন বা সেটিংসে এই শিক্ষকের গোপনীয় তথ্য পাওয়া যায়নি। নিচের লিঙ্ক থেকে মাসিক রিটার্ন খুলে তথ্য যোগ করতে পারেন।"
                    )
                }
                addLink(AiLinkTarget.MONTHLY_RETURN, "মাসিক রিটার্ন খুলুন", "শিক্ষকের সব তথ্য দেখুন ও সম্পাদনা করুন", tone = AiTone.INDIGO)
                addLink(AiLinkTarget.SETTINGS, "সেটিংস খুলুন", "শ্রেণি শিক্ষক ও বিদ্যালয় সেটিংস", tone = AiTone.SLATE)
            }

            // ২) বিদ্যালয়ের EMIS / কোড / ব্যাংক হিসাব / জমি-দলিল
            if (asksSchoolSecrets || (asksBankOrPay && latestReturn != null)) {
                val meta = latestReturn?.meta
                if (meta != null) {
                    val schoolEntries = buildList {
                        if (meta.emisCode.isNotBlank()) add("EMIS কোড" to meta.emisCode)
                        if (meta.schoolCode.isNotBlank()) add("বিদ্যালয় কোড" to meta.schoolCode)
                        if (meta.slipAccountNo.isNotBlank()) add("স্লিপ হিসাব নম্বর" to meta.slipAccountNo)
                        if (meta.schoolAccountNo.isNotBlank()) add("বিদ্যালয়ের হিসাব নম্বর" to meta.schoolAccountNo)
                        if (meta.headTeacherAccountNo.isNotBlank()) add("প্রধান শিক্ষকের হিসাব নম্বর" to meta.headTeacherAccountNo)
                        if (meta.deedNo.isNotBlank()) add("দলিল নম্বর" to meta.deedNo)
                        if (meta.khatianNo.isNotBlank()) add("খতিয়ান নম্বর" to meta.khatianNo)
                        if (meta.dagNo.isNotBlank()) add("দাগ নম্বর" to meta.dagNo)
                        if (meta.uapeoMobile.isNotBlank()) add("UAPEO মোবাইল" to meta.uapeoMobile)
                        if (meta.email.isNotBlank()) add("বিদ্যালয় ইমেইল" to meta.email)
                    }
                    schoolEntries.forEachIndexed { idx, (lbl, valStr) ->
                        sensitiveItems.add(
                            AiSensitiveItem(
                                id = "school_sec_$idx",
                                groupTitle = meta.schoolName.ifBlank { settings.school.ifBlank { "বিদ্যালয়ের গোপনীয় তথ্য" } },
                                label = lbl,
                                value = valStr,
                                maskedValue = maskValue(valStr, 3),
                                requiresUnlock = lbl.contains("হিসাব") || lbl.contains("দলিল") || lbl.contains("EMIS")
                            )
                        )
                    }
                    if (summaryParts.isEmpty()) {
                        summaryParts.add(
                            "🔒 বিদ্যালয়ের গোপনীয় কোড ও হিসাব নম্বর AI-তে না পাঠিয়ে সরাসরি ডিভাইস থেকে নিরাপদে দেখানো হয়েছে।"
                        )
                    }
                } else if (summaryParts.isEmpty()) {
                    summaryParts.add("🔒 কোনো মাসিক রিটার্ন সংরক্ষিত নেই বলে EMIS/ব্যাংক হিসাব নম্বর পাওয়া যায়নি।")
                }
                addLink(AiLinkTarget.MONTHLY_RETURN, "মাসিক রিটার্ন খুলুন", "বিদ্যালয় প্রোফাইল ও ব্যাংক তথ্য", tone = AiTone.INDIGO)
            }

            // ৩) শিক্ষার্থীর জন্ম নিবন্ধন নম্বর (BRN) / STU_ID / কাস্টম সংবেদনশীল ফিল্ড
            if (asksBrn || (matchedStudents.isNotEmpty() && asksNid)) {
                val targets = if (matchedStudents.isNotEmpty()) matchedStudents.take(10) else accessibleStudents.take(12)
                targets.forEachIndexed { idx, s ->
                    val group = "${s.name} (${classShortBn(s.cls, settings)}, রোল ${bn(s.roll.toString())})"
                    val brn = StudentProfileHelper.resolveBirthRegNo(s, settings)
                    val stuId = StudentProfileHelper.resolveStudentCode(s, settings)
                    val dob = StudentProfileHelper.resolveDob(s, settings)
                    val email = StudentProfileHelper.resolveEmail(s, settings)
                    if (lower.contains("পিতা") || lower.contains("বাবা") || lower.contains("father")) {
                        val father = StudentProfileHelper.resolveFatherName(s, settings)
                        if (father.isNotBlank()) {
                            sensitiveItems.add(
                                AiSensitiveItem("stu_father_$idx", group, "পিতার নাম", father, father, requiresUnlock = false)
                            )
                        }
                    }
                    if (lower.contains("মাতা") || lower.contains("মায়ের") || lower.contains("মায়ের") || lower.contains("mother")) {
                        val mother = StudentProfileHelper.resolveMotherName(s, settings)
                        if (mother.isNotBlank()) {
                            sensitiveItems.add(
                                AiSensitiveItem("stu_mother_$idx", group, "মাতার নাম", mother, mother, requiresUnlock = false)
                            )
                        }
                    }
                    if (brn.isNotBlank()) {
                        sensitiveItems.add(
                            AiSensitiveItem("stu_brn_$idx", group, "জন্ম নিবন্ধন নম্বর (BRN)", brn, maskValue(brn, 4), requiresUnlock = true)
                        )
                    }
                    if (stuId.isNotBlank()) {
                        sensitiveItems.add(
                            AiSensitiveItem("stu_id_$idx", group, "শিক্ষার্থী কোড", stuId, maskValue(stuId, 4), requiresUnlock = false)
                        )
                    }
                    if (dob.isNotBlank() && asksBrn) {
                        sensitiveItems.add(
                            AiSensitiveItem("stu_dob_$idx", group, "জন্মতারিখ", dob, dob, requiresUnlock = false)
                        )
                    }
                    if (s.mobile.isNotBlank() && (lower.contains("মোবাইল") || lower.contains("ফোন") || matchedStudents.size <= 3)) {
                        sensitiveItems.add(
                            AiSensitiveItem("stu_mob_$idx", group, "অভিভাবকের মোবাইল", s.mobile, maskValue(s.mobile, 4), requiresUnlock = false)
                        )
                    }
                    if (email.isNotBlank() && lower.contains("ইমেইল")) {
                        sensitiveItems.add(
                            AiSensitiveItem("stu_email_$idx", group, "ইমেইল", email, maskValue(email, 4), requiresUnlock = false)
                        )
                    }
                    // কাস্টম সংবেদনশীল ফিল্ড (যেমন অভিভাবকের NID ইত্যাদি)
                    settings.customFields.forEach { cf ->
                        if (isSensitiveFieldName(cf.key) || isSensitiveFieldName(cf.label)) {
                            val v = s.x[cf.key].orEmpty().trim()
                            if (v.isNotBlank()) {
                                sensitiveItems.add(
                                    AiSensitiveItem("stu_cf_${idx}_${cf.key}", group, cf.label, v, maskValue(v, 4), requiresUnlock = true)
                                )
                            }
                        }
                    }
                }

                // শিশু জরিপ থেকেও BRN ম্যাচ চেক
                if (matchedStudents.isEmpty() || sensitiveItems.none { it.id.startsWith("stu_brn_") }) {
                    val surveyDb = runCatching { ChildSurveyLocalStore.load(ctx, settings) }.getOrNull()
                    val qNorm = fromBn(lower)
                    val matchedSurvey = surveyDb?.children.orEmpty().filter { c ->
                        c.birthRegNo.isNotBlank() && (
                            (c.name.isNotBlank() && lower.contains(c.name.lowercase())) ||
                                (c.nameEn.isNotBlank() && qNorm.contains(c.nameEn.lowercase())) ||
                                matchedStudents.any { st -> st.name.trim().equals(c.name.trim(), ignoreCase = true) }
                            )
                    }.take(5)
                    matchedSurvey.forEachIndexed { idx, c ->
                        sensitiveItems.add(
                            AiSensitiveItem(
                                id = "srv_brn_$idx",
                                groupTitle = "${c.name.ifBlank { c.nameEn }} (শিশু জরিপ)",
                                label = "জন্ম নিবন্ধন নম্বর (BRN)",
                                value = c.birthRegNo,
                                maskedValue = maskValue(c.birthRegNo, 4),
                                requiresUnlock = true
                            )
                        )
                    }
                }

                if (summaryParts.isEmpty()) {
                    summaryParts.add(
                        if (sensitiveItems.isNotEmpty()) {
                            "🔒 জন্ম নিবন্ধন ও ব্যক্তিগত তথ্যগুলো AI-তে না পাঠিয়ে সরাসরি ডিভাইস থেকে নিরাপদে দেখানো হয়েছে।"
                        } else {
                            "🔒 এই প্রশ্নটি AI-তে পাঠানো হয়নি। সংশ্লিষ্ট শিক্ষার্থীর জন্ম নিবন্ধন নম্বর (BRN) বা গোপনীয় তথ্য এখনো সংরক্ষিত নেই।"
                        }
                    )
                }
                matchedStudents.firstOrNull()?.let { st ->
                    addLink(AiLinkTarget.STUDENT_EDITOR, "${st.name} · প্রোফাইল", "তথ্য ও BRN সম্পাদনা করুন", payloadId = st.id, tone = AiTone.TEAL)
                }
                addLink(AiLinkTarget.BIRTH_CERT_SCAN, "জন্ম নিবন্ধন স্ক্যান", "নতুন সনদ স্ক্যান করে BRN যোগ করুন", tone = AiTone.INDIGO)
                addLink(AiLinkTarget.CHILD_SURVEY, "শিশু জরিপ খুলুন", "শিশু জরিপের BRN তথ্য দেখুন", tone = AiTone.EMERALD)
            }

            if (summaryParts.isEmpty()) {
                summaryParts.add("🔒 নিরাপত্তা রক্ষায় এই প্রশ্নটি AI-তে পাঠানো হয়নি। নিচে প্রাসঙ্গিক লোকাল তথ্য ও অ্যাপের লিঙ্ক দেওয়া হলো।")
            }

            return StructuredAiResponse(
                summaryText = summaryParts.joinToString("\n\n"),
                sensitiveItems = sensitiveItems.take(24),
                links = links.values.toList().take(6),
                followUpSuggestions = listOf(
                    "শিক্ষকের ব্যাংক ও বেতন তথ্য দেখাও",
                    "বিদ্যালয়ের EMIS ও হিসাব নম্বর দেখাও",
                    "শ্রেণিভিত্তিক ফলাফল সারসংক্ষেপ"
                ),
                usedSources = listOf(AiSourceBadge(AiDataModule.MONTHLY_RETURN, "ডিভাইস ভল্ট (লোকাল)", sensitiveItems.size, "AI-তে পাঠানো হয়নি")),
                includeContactInfoUsed = true,
                handledLocallyNoAi = true
            )
        }

        // নেভিগেশন বা শুধু লোকাল মোড
        val builtPacket = SmartAiDataBuilder.buildPacket(
            ctx = ctx,
            ownerId = ownerId,
            plan = plan,
            students = students,
            settings = settings,
            selectedYearLeavers = selectedYearLeavers,
            allLeaversAcrossYears = allLeaversAcrossYears,
            academicSessions = academicSessions,
            permissions = permissions,
            focusedStudentId = focusedStudentId,
            selectedAcademicYear = selectedAcademicYear
        )

        val autoLinks = buildContextualLinks(plan, matchedStudents, query, settings)
        autoLinks.forEach { addLink(it.target, it.labelBn, it.subtitleBn, it.payloadId, it.tone) }

        if (isPureNavQuery && !wantsExplicitLocal) {
            val navSummary = buildAppNavigationSummary(query)
            return StructuredAiResponse(
                summaryText = navSummary,
                links = links.values.toList().take(6),
                followUpSuggestions = listOf(
                    "আজকের হাজিরা কেমন?",
                    "সকল শ্রেণির ফলাফল সারসংক্ষেপ",
                    "শিক্ষকের তথ্য (লোকাল) দেখাও"
                ),
                usedSources = listOf(AiSourceBadge(AiDataModule.APP_TOOLS, "অ্যাপ নেভিগেশন", links.size, "লোকাল")),
                handledLocallyNoAi = true
            )
        }

        // শুধু লোকাল মোড: নির্দিষ্ট শিক্ষার্থী খুঁজে বিস্তারিত দেখাও + অফলাইন বিশ্লেষণ
        val baseFallback = builtPacket.offlineFallback
        if (matchedStudents.isNotEmpty() && (plan.roll != null || !plan.searchName.isNullOrBlank() || focusedStudentId != null)) {
            val st = matchedStudents.first()
            val rules = settings.resultRules
            val peers = accessibleStudents.filter { it.cls == st.cls }
            val activeTerms = ResultRulesEngine.activeTermsForClass(peers, rules, settings)
            val eval = ResultRulesEngine.evaluateStudent(st, rules, activeTerms, settings = settings)
            val father = StudentProfileHelper.resolveFatherName(st, settings)
            val mother = StudentProfileHelper.resolveMotherName(st, settings)
            val brn = StudentProfileHelper.resolveBirthRegNo(st, settings)
            if (brn.isNotBlank()) {
                sensitiveItems.add(
                    AiSensitiveItem(
                        id = "local_stu_brn",
                        groupTitle = "${st.name} (${classShortBn(st.cls, settings)}, রোল ${bn(st.roll.toString())})",
                        label = "জন্ম নিবন্ধন নম্বর (BRN)",
                        value = brn,
                        maskedValue = maskValue(brn, 4),
                        requiresUnlock = true
                    )
                )
            }
            if (st.mobile.isNotBlank()) {
                sensitiveItems.add(
                    AiSensitiveItem(
                        id = "local_stu_mob",
                        groupTitle = st.name,
                        label = "অভিভাবকের মোবাইল",
                        value = st.mobile,
                        maskedValue = maskValue(st.mobile, 4),
                        requiresUnlock = false
                    )
                )
            }
            val stuSummary = buildString {
                appendLine("🔒 লোকাল তথ্য (AI-তে পাঠানো হয়নি)")
                appendLine("নাম: ${st.name}")
                appendLine("শ্রেণি: ${classNameBn(st.cls, settings)} · রোল: ${bn(st.roll.toString())} · ধর্ম: ${st.religion}")
                if (father.isNotBlank()) appendLine("পিতা: $father")
                if (mother.isNotBlank()) appendLine("মাতা: $mother")
                if (eval.hasAnyData) {
                    appendLine("গড় নম্বর: ${bn(fmtEn(eval.pct))}% (${eval.grade}) · ${if (eval.isPromoted) "উত্তীর্ণ" else "অনুত্তীর্ণ"}")
                    eval.attendancePct?.let { appendLine("উপস্থিতি: ${bn(fmtEn(it))}%") }
                }
            }.trim()
            return baseFallback.copy(
                summaryText = stuSummary,
                kpis = buildList {
                    add(AiKpiCard("রোল", bn(st.roll.toString()), classShortBn(st.cls, settings), AiTone.TEAL))
                    if (eval.hasAnyData) {
                        add(AiKpiCard("গড় নম্বর", "${bn(fmtEn(eval.pct))}%", "গ্রেড ${eval.grade}", if (eval.isPromoted) AiTone.EMERALD else AiTone.ROSE))
                    }
                },
                sensitiveItems = sensitiveItems,
                links = links.values.toList().take(6),
                handledLocallyNoAi = true
            )
        }

        val cleanLocalText = baseFallback.summaryText
            .replace("(অফলাইন/লোকাল বিশ্লেষণ — বিস্তারিত AI ব্যাখ্যার জন্য সেটিংস থেকে Gemini API Key চালু রাখুন।)", "")
            .trim()
        return baseFallback.copy(
            summaryText = "🔒 লোকাল তথ্য (AI-তে পাঠানো হয়নি)\n\n$cleanLocalText",
            links = links.values.toList().take(6),
            handledLocallyNoAi = true
        )
    }

    fun buildContextualLinks(
        plan: AiQueryPlan,
        matchedStudents: List<Student>,
        query: String,
        settings: Settings? = null
    ): List<AiActionLink> {
        val lower = query.lowercase()
        val result = linkedMapOf<Pair<AiLinkTarget, String?>, AiActionLink>()
        fun push(target: AiLinkTarget, label: String = target.defaultLabelBn, subtitle: String = target.defaultSubtitleBn, payloadId: String? = null, tone: AiTone = AiTone.TEAL) {
            result.putIfAbsent(target to payloadId, AiActionLink("${target.id}_${payloadId.orEmpty()}", label, subtitle, target, payloadId, tone))
        }

        matchedStudents.firstOrNull()?.let { st ->
            push(AiLinkTarget.STUDENT_EDITOR, "${st.name} · প্রোফাইল", "${classShortBn(st.cls, settings)} রোল ${bn(st.roll.toString())}", st.id, AiTone.TEAL)
            push(AiLinkTarget.STUDENT_REPORT, "রিপোর্ট কার্ড দেখুন", st.name, st.id, AiTone.INDIGO)
        }

        if (lower.contains("প্রবেশপত্র") || lower.contains("admit")) push(AiLinkTarget.ADMIT_CARD, tone = AiTone.INDIGO)
        if (lower.contains("আসন") || lower.contains("সিট প্ল্যান") || lower.contains("seat")) push(AiLinkTarget.SEAT_PLAN, tone = AiTone.INDIGO)
        if (lower.contains("ফাঁকা") || lower.contains("blank")) push(AiLinkTarget.BLANK_SHEET, tone = AiTone.SLATE)
        if (lower.contains("স্ক্যান") || lower.contains("scan") || lower.contains("ওসিআর") || lower.contains("ocr")) {
            if (lower.contains("জন্ম") || lower.contains("birth")) push(AiLinkTarget.BIRTH_CERT_SCAN, tone = AiTone.EMERALD)
            else push(AiLinkTarget.EXAM_SCAN, tone = AiTone.TEAL)
        }
        if (lower.contains("টেবুলেশন") || lower.contains("ফলাফল টেবিল") || lower.contains("tabulation")) push(AiLinkTarget.TABULATION, tone = AiTone.INDIGO)
        if (lower.contains("রিপোর্ট কার্ড") || lower.contains("report card") || lower.contains("স্টুডিও")) push(AiLinkTarget.REPORT_STUDIO, tone = AiTone.TEAL)
        if (lower.contains("সারসংক্ষেপ") && AiDataModule.STUDENTS_RESULTS in plan.modules) push(AiLinkTarget.RESULT_SUMMARY, tone = AiTone.EMERALD)
        if (lower.contains("প্রশংসাপত্র") || lower.contains("প্রত্যয়ন") || lower.contains("testimonial")) push(AiLinkTarget.TESTIMONIAL, tone = AiTone.EMERALD)
        if (lower.contains("টেমপ্লেট") || lower.contains("template")) push(AiLinkTarget.TEMPLATE_MAKER, tone = AiTone.INDIGO)
        if (lower.contains("বয়স") || lower.contains("বয়স") || lower.contains("age")) push(AiLinkTarget.AGE_CALC, tone = AiTone.TEAL)
        if (lower.contains("csv") || lower.contains("সিএসভি") || lower.contains("ইমপোর্ট")) push(AiLinkTarget.CSV_IMPORT, tone = AiTone.SKY)
        if (lower.contains("ব্যাচ এডিট") || lower.contains("batch")) push(AiLinkTarget.BATCH_EDIT, tone = AiTone.AMBER)
        if (lower.contains("ব্যাকআপ") || lower.contains("সিংক") || lower.contains("backup") || lower.contains("sync") || lower.contains("api") || lower.contains("থিম")) push(AiLinkTarget.SETTINGS, tone = AiTone.SLATE)

        if (AiDataModule.ATTENDANCE in plan.modules) push(AiLinkTarget.ATTENDANCE, tone = AiTone.EMERALD)
        if (AiDataModule.MONTHLY_RETURN in plan.modules) push(AiLinkTarget.MONTHLY_RETURN, tone = AiTone.INDIGO)
        if (AiDataModule.CHILD_SURVEY in plan.modules) push(AiLinkTarget.CHILD_SURVEY, tone = AiTone.TEAL)
        if (AiDataModule.LEDGER in plan.modules) push(AiLinkTarget.LEDGER, tone = AiTone.AMBER)
        if (AiDataModule.SCHOOL_SETTINGS in plan.modules) push(AiLinkTarget.SETTINGS, tone = AiTone.SLATE)
        if (AiDataModule.STUDENTS_RESULTS in plan.modules && matchedStudents.isEmpty()) {
            push(AiLinkTarget.EXAM_MARKS, tone = AiTone.TEAL)
            push(AiLinkTarget.EXAM_RESULTS, tone = AiTone.INDIGO)
        }
        if (AiDataModule.ARCHIVED_LEAVERS in plan.modules) push(AiLinkTarget.ROSTER, "শিক্ষার্থী ও আর্কাইভ", "চলে যাওয়া শিক্ষার্থীর তালিকা দেখুন", tone = AiTone.SLATE)
        if (lower.contains("অফিস")) push(AiLinkTarget.OFFICE_OFFICIAL, tone = AiTone.EMERALD)
        if (lower.contains("পরীক্ষা")) push(AiLinkTarget.EXAM_PREP, tone = AiTone.INDIGO)

        return result.values.toList().take(6)
    }

    private fun buildAppNavigationSummary(query: String): String {
        val lower = query.lowercase()
        return when {
            lower.contains("প্রবেশপত্র") || lower.contains("সিট প্ল্যান") || lower.contains("আসন") || lower.contains("ফাঁকা") ->
                "পরীক্ষা ট্যাবের নিচের 'প্রস্তুতি' উপ-ট্যাবে প্রবেশপত্র, আসন বিন্যাস ও ফাঁকা নম্বর শিট পাবেন। নিচের লিঙ্কে ট্যাপ করে সরাসরি যান:"
            lower.contains("স্ক্যান") ->
                "পরীক্ষা ট্যাবের 'নম্বরপত্র স্ক্যান' উপ-ট্যাবে ক্যামেরা বা গ্যালারি থেকে নম্বরপত্র স্ক্যান করতে পারবেন। নিচের লিঙ্কে ট্যাপ করুন:"
            lower.contains("রিপোর্ট") || lower.contains("টেবুলেশন") || lower.contains("সারসংক্ষেপ") ->
                "পরীক্ষা ট্যাবের 'ফলাফল ও প্রিন্ট' উপ-ট্যাবে রিপোর্ট কার্ড স্টুডিও, ব্যাচ প্রিন্ট, ফলাফল টেবিল ও সারসংক্ষেপ পাবেন:"
            lower.contains("হাজিরা") ->
                "হোম ড্যাশবোর্ডের দ্রুত টুলস অথবা অফিস ট্যাবের 'দাপ্তরিক' উপ-ট্যাব থেকে দৈনিক হাজিরায় যেতে পারবেন:"
            lower.contains("রিটার্ন") || lower.contains("শিক্ষক") ->
                "হোম ড্যাশবোর্ড অথবা অফিস ট্যাবের 'দাপ্তরিক' উপ-ট্যাব থেকে মাসিক রিটার্নে যেতে পারবেন:"
            lower.contains("হিসাব") || lower.contains("বকেয়া") || lower.contains("ক্যাশবুক") ->
                "অফিস ট্যাবের 'হিসাব ও টুলস' উপ-ট্যাবে হিসাব খাতা পাবেন:"
            lower.contains("অন্য ড্রাইভ") || lower.contains("পুরোনো ড্রাইভ") || lower.contains("result maker") || lower.contains("রিস্টোর") ->
                "অন্য Google Drive (পূর্বের Result Maker) থেকে ডেটা ও ছবি রিস্টোর করতে যান: সেটিংস → অটো ব্যাকআপ ও সিঙ্ক → সিঙ্ক ট্যাব → 'উন্নত রিস্টোর অপশন' (রিস্টোরের পর এটি ওখানেই নিরাপদে লুকানো থাকে)।"
            lower.contains("সেটিংস") || lower.contains("ব্যাকআপ") || lower.contains("api") ->
                "উপরের ডানদিকের থ্রি-ডট (⋮) মেনু থেকে সেটিংসে যেতে পারবেন। সরাসরি যেতে নিচে ট্যাপ করুন:"
            else ->
                "অ্যাপের যেকোনো বিভাগে সরাসরি যেতে নিচের লিঙ্কগুলোতে ট্যাপ করুন:"
        }
    }

    fun normalizeBnForSearch(text: String): String = text
        .replace("\u200B", "")
        .replace("\u200C", "")
        .replace("\u200D", "")
        .replace("\uFEFF", "")
        .replace("য়", "য়")
        .replace("ড়", "ড়")
        .replace("ঢ়", "ঢ়")
        .trim()
        .lowercase()
        .replace(Regex("\\s+"), " ")

    private fun containsTokenBoundary(haystack: String, token: String): Boolean {
        if (token.isEmpty()) return false
        val pattern = Regex("(?<![\\u0980-\\u09FFa-z0-9])" + Regex.escape(token))
        return pattern.containsMatchIn(haystack)
    }

    fun findMatchingStudents(
        query: String,
        plan: AiQueryPlan,
        students: List<Student>,
        focusedStudentId: String?
    ): List<Student> {
        val normQuery = normalizeBnForSearch(query)
        val ascii = fromBn(normQuery)

        // ১) শ্রেণি ও রোল দিয়ে খোঁজা
        if (plan.roll != null) {
            val byRoll = students.filter {
                it.roll == plan.roll && (plan.classIds.isEmpty() || it.cls in plan.classIds)
            }
            if (byRoll.isNotEmpty()) return byRoll
        }

        // ২) পূর্ণ বা আংশিক নাম ম্যাচ (বাংলা ও ইংরেজি — বিভক্তি যেমন "-র", "-এর" সহ)
        val exactOrContains = students.filter { s ->
            val nm = normalizeBnForSearch(s.name)
            if (nm.length < 3) return@filter false
            containsTokenBoundary(normQuery, nm) || containsTokenBoundary(ascii, fromBn(nm))
        }
        if (exactOrContains.isNotEmpty()) return exactOrContains.take(10)

        // ৩) নামের প্রতিটি অংশ (টোকেন) দিয়ে খোঁজা — কমপক্ষে ৩ অক্ষরের শব্দ
        val ignoredTokens = setOf(
            "শিক্ষক", "শিক্ষিকা", "শিক্ষার্থী", "ছাত্র", "ছাত্রী", "ফলাফল", "রেজাল্ট", "হাজিরা", "নম্বর",
            "তালিকা", "দেখাও", "দাও", "বলো", "জানতে", "চাই", "নিবন্ধন", "জন্ম", "মোবাইল",
            "ঠিকানা", "শ্রেণি", "শ্রেণির", "রোল", "প্রোফাইল", "খোলো", "সম্পর্কে", "কেমন", "কত", "এর",
            "পিতা", "পিতার", "বাবা", "বাবার", "আব্বা", "আব্বু", "মাতা", "মাতার", "মায়ের", "মায়ের",
            "আম্মা", "আম্মু", "অভিভাবক", "অভিভাবকের", "নাম", "আইডি", "কোড", "বয়স", "বয়স",
            "জন্মতারিখ", "তারিখ", "ইমেইল", "লিঙ্গ", "ধর্ম", "গ্রাম", "ইউনিয়ন", "উপজেলা",
            "থানা", "জেলা", "ডাকঘর", "পোস্ট", "বিশেষ", "চাহিদা", "ভর্তি", "ভর্তির", "সেশন",
            "ফোন", "নাম্বার", "যোগাযোগ", "কন্টাক্ট", "ক্লাস", "গ্রুপ", "রক্ত", "রক্তের",
            "সবার", "সকল", "সবাই", "কোথায়", "থাকে", "কবে", "কোন", "পড়ে", "সম্পূর্ণ",
            "বিস্তারিত", "তথ্য", "আছে", "কিনা", "কি", "কী", "দেখতে", "খুঁজে", "প্রশ্ন",
            "md", "mst", "mohammad", "মোঃ", "মোছাঃ", "মোসাঃ", "মিসেস", "শ্রী", "শ্রীমতী"
        ).map(::normalizeBnForSearch).toSet()

        val scored = students.mapNotNull { s ->
            val nameTokens = normalizeBnForSearch(s.name)
                .split(Regex("[\\s.,'\"\\-]+"))
                .filter { it.length >= 3 && it !in ignoredTokens }
            if (nameTokens.isEmpty()) return@mapNotNull null
            val hits = nameTokens.count { tk -> containsTokenBoundary(normQuery, tk) }
            if (hits > 0) s to hits else null
        }.sortedByDescending { it.second }

        if (scored.isNotEmpty()) return scored.map { it.first }.take(8)

        // ৪) প্রশ্নে কোনো নাম বা রোল না থাকলে ফোকাসড শিক্ষার্থী ব্যবহার করো
        if (!focusedStudentId.isNullOrBlank() && plan.roll == null && plan.classIds.isEmpty()) {
            students.firstOrNull { it.id == focusedStudentId }?.let { st ->
                return listOf(st)
            }
        }
        return emptyList()
    }

    private fun findMatchingTeachers(
        query: String,
        teachers: List<MonthlyReturnTeacher>
    ): List<MonthlyReturnTeacher> {
        val lower = query.lowercase()
        return teachers.filter { t ->
            val (nm, _) = t.splitLinesNameAndMobile()
            val clean = nm.trim().lowercase()
            if (clean.length < 3) return@filter false
            if (lower.contains(clean)) return@filter true
            val parts = clean.split(Regex("[\\s.,'-]+")).filter { it.length >= 3 }
            parts.any { lower.contains(it) }
        }
    }
}
