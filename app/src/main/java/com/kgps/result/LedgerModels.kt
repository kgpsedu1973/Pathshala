package com.kgps.result

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * ইউনিভার্সাল হিসাব খাতা — ডাইনামিক কলামের ধরন।
 * টাকা সংক্রান্ত হিসাব সর্বদা Long (পয়সা/minor unit) এ প্রক্রিয়া করা হয় যাতে দশমিক ভুল না হয়।
 */
enum class LedgerFieldType(
    val id: String,
    val labelBn: String,
    val hintBn: String
) {
    TEXT("text", "টেক্সট", "বিবরণ, নাম, ভাউচার নং"),
    DATE("date", "তারিখ", "YYYY-MM-DD"),
    NUMBER("number", "সংখ্যা", "পরিমাণ, দিন, ঘণ্টা"),
    MONEY("money", "টাকা (৳)", "নির্ধারিত ফি, বরাদ্দ, দর"),
    INCOME("income", "জমা / আয় (+)", "ব্যালেন্সে যোগ হবে"),
    EXPENSE("expense", "খরচ / ব্যয় (−)", "ব্যালেন্স থেকে বিয়োগ হবে"),
    CATEGORY("category", "খাত (ড্রপডাউন)", "বইয়ের খাত তালিকা থেকে নির্বাচন"),
    DROPDOWN("dropdown", "তালিকা (কাস্টম অপশন)", "নিজের অপশন তালিকা থেকে নির্বাচন"),
    BOOLEAN("boolean", "হ্যাঁ / না", "পরিশোধিত / সম্পন্ন টগল"),
    PHONE("phone", "মোবাইল নম্বর", "১-ট্যাপে কল বা SMS করা যাবে"),
    NOTES("notes", "বড় নোট / মন্তব্য", "একাধিক লাইনের বিস্তারিত বিবরণ"),
    STUDENT("student", "শিক্ষার্থী লিংক", "অ্যাপের শিক্ষার্থী তালিকা থেকে নির্বাচন"),
    TEACHER("teacher", "শিক্ষক লিংক", "বিদ্যালয়ের শিক্ষক তালিকা বা কাস্টম নাম"),
    STAFF("staff", "কর্মচারী / কর্মকর্তা", "দপ্তরি, আয়া, কর্মকর্তা বা কাস্টম নাম"),
    FORMULA("formula", "স্বয়ংক্রিয় ফর্মুলা", "অন্য কলাম থেকে নিজেই হিসাব হবে");

    val isNumericForFormula: Boolean
        get() = this == NUMBER || this == MONEY || this == INCOME || this == EXPENSE || this == FORMULA

    val isMoneyLike: Boolean
        get() = this == MONEY || this == INCOME || this == EXPENSE

    companion object {
        fun fromId(raw: String?): LedgerFieldType =
            entries.firstOrNull { it.id == raw } ?: TEXT
    }
}

enum class LedgerSummaryMode(val id: String, val labelBn: String) {
    NONE("none", "মোট নয়"),
    SUM("sum", "যোগফল"),
    AVG("avg", "গড়"),
    COUNT_TRUE("count_true", "হ্যাঁ গণনা");

    companion object {
        fun fromId(raw: String?): LedgerSummaryMode =
            entries.firstOrNull { it.id == raw } ?: NONE
    }
}

enum class LedgerBalanceMode(val id: String, val labelBn: String) {
    NONE("none", "চলমান জের নেই"),
    MONEY_FLOW("money_flow", "চলমান জের (+জমা −খরচ)"),
    STOCK_FLOW("stock_flow", "চলমান স্টক (+গ্রহণ −বিতরণ)");

    companion object {
        fun fromId(raw: String?): LedgerBalanceMode =
            entries.firstOrNull { it.id == raw } ?: NONE
    }
}

enum class LedgerDatePreset(val id: String, val labelBn: String) {
    ALL("all", "সব তারিখ"),
    THIS_MONTH("this_month", "এই মাস"),
    LAST_MONTH("last_month", "গত মাস"),
    FISCAL_YEAR("fiscal_year", "অর্থবছর (জুলাই–জুন)"),
    CUSTOM("custom", "কাস্টম রেঞ্জ")
}

enum class LedgerTemplateKind(
    val id: String,
    val titleBn: String,
    val shortTitleBn: String,
    val subtitleBn: String,
    val badgeBn: String,
    val accentKey: String,
    val isSchoolPreset: Boolean = true
) {
    CUSTOM_BLANK(
        id = "custom_blank",
        titleBn = "সার্বজনীন হিসাব-বই",
        shortTitleBn = "সার্বজনীন",
        subtitleBn = "যেকোনো হিসাব — পরিমাণ × দর = মোট, নিজের মতো কলাম যোগ/বদল করুন",
        badgeBn = "সব হিসাব",
        accentKey = "teal",
        isSchoolPreset = false
    ),
    SLIP_CASHBOOK(
        id = "slip_cashbook",
        titleBn = "আয়-ব্যয় ও ক্যাশবুক",
        shortTitleBn = "ক্যাশবুক",
        subtitleBn = "স্লিপ অনুদান বা সাধারণ জমা (+), খরচ (−) ও চলমান জের",
        badgeBn = "জনপ্রিয়",
        accentKey = "emerald",
        isSchoolPreset = false
    ),
    STUDENT_FEE(
        id = "student_fee",
        titleBn = "শিক্ষার্থী ফি ও চাঁদা",
        shortTitleBn = "ফি আদায়",
        subtitleBn = "শিক্ষার্থী তালিকা থেকে নাম-রোল, নির্ধারিত ফি, ছাড়, জমা ও বাকি",
        badgeBn = "স্কুল",
        accentKey = "indigo",
        isSchoolPreset = true
    ),
    BUDGET_ACTUAL(
        id = "budget_actual",
        titleBn = "বাজেট বনাম খরচ",
        shortTitleBn = "বাজেট",
        subtitleBn = "ক্রীড়া, বই উৎসব বা প্রকল্পের বরাদ্দ বনাম ব্যয় ও উদ্বৃত্ত",
        badgeBn = "স্কুল",
        accentKey = "amber",
        isSchoolPreset = true
    ),
    INVENTORY_STOCK(
        id = "inventory_stock",
        titleBn = "বই ও স্টক রেজিস্টার",
        shortTitleBn = "স্টক",
        subtitleBn = "বই, খাতা, ড্রেস বা টিফিন গ্রহণ (+), বিতরণ (−) ও চলমান মজুদ",
        badgeBn = "স্কুল",
        accentKey = "sky",
        isSchoolPreset = true
    ),
    HONORARIUM_BILL(
        id = "honorarium_bill",
        titleBn = "সম্মানী ও বিল শিট",
        shortTitleBn = "বিল/ভাতা",
        subtitleBn = "শিক্ষক/কর্মচারী ডিউটি, দিন × হার − কর্তন = নিট প্রাপ্য",
        badgeBn = "স্কুল",
        accentKey = "teal",
        isSchoolPreset = true
    ),
    SHARED_BILL(
        id = "shared_bill",
        titleBn = "যৌথ বিল ও মাসিক চাঁদা",
        shortTitleBn = "যৌথ বিল",
        subtitleBn = "একই ছকে সবার আগের জের, জমা, ভাগ/চাঁদা ও নতুন বাকি হিসাব",
        badgeBn = "স্কুল",
        accentKey = "indigo",
        isSchoolPreset = true
    ),
    ITEMIZED_TOTAL(
        id = "itemized_total",
        titleBn = "ফর্দ / বাজারের তালিকা",
        shortTitleBn = "ফর্দ ও মোট",
        subtitleBn = "একই এন্ট্রিতে একাধিক আইটেম লিখে স্বয়ংক্রিয় মোট হিসাব",
        badgeBn = "তালিকা",
        accentKey = "slate",
        isSchoolPreset = false
    );

    companion object {
        fun fromId(raw: String?): LedgerTemplateKind =
            entries.firstOrNull { it.id == raw } ?: CUSTOM_BLANK
    }
}

data class LedgerInstallment(
    val id: String = "ins_${UUID.randomUUID().toString().replace("-", "").take(8)}",
    val date: String,
    val amountMinor: Long,
    val method: String = "নগদ",
    val note: String = ""
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("date", date)
        put("amountMinor", amountMinor)
        put("method", method)
        put("note", note)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerInstallment = LedgerInstallment(
            id = obj.optString("id").ifBlank { "ins_${UUID.randomUUID().toString().take(8)}" },
            date = obj.optString("date"),
            amountMinor = obj.optLong("amountMinor", 0L),
            method = obj.optString("method", "নগদ"),
            note = obj.optString("note")
        )
    }
}

/**
 * একটি এন্ট্রির ভেতরে একাধিক আইটেম/ভ্যালু লিখে নিচে মোট নামানোর জন্য লাইন-আইটেম।
 */
data class LedgerLineItem(
    val id: String = "li_${UUID.randomUUID().toString().replace("-", "").take(8)}",
    val label: String,
    val qty: Double = 1.0,
    val rateMinor: Long = 0L,
    val amountMinor: Long = 0L
) {
    val effectiveAmountMinor: Long
        get() = if (amountMinor != 0L) amountMinor else ((qty * rateMinor)).toLong()

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("label", label)
        put("qty", qty)
        put("rateMinor", rateMinor)
        put("amountMinor", amountMinor)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerLineItem = LedgerLineItem(
            id = obj.optString("id").ifBlank { "li_${UUID.randomUUID().toString().take(8)}" },
            label = obj.optString("label"),
            qty = obj.optDouble("qty", 1.0).takeIf { it.isFinite() } ?: 1.0,
            rateMinor = obj.optLong("rateMinor", 0L),
            amountMinor = obj.optLong("amountMinor", 0L)
        )
    }
}

/**
 * মাসিক যৌথ বিল (যেমন ওয়াইফাই/আপ্যায়ন/অফিস বিল) — প্রতি সদস্যের সারি।
 * নতুন ব্যালান্স = আগের ব্যালান্স + এই মাসে দিয়েছি − এই মাসের ভাগ
 * (ঋণাত্মক মানে সদস্যের কাছে পাওনা/বাকি আছে, যেমন -60, -150)।
 */
data class SharedBillMemberRow(
    val id: String = "sbm_${UUID.randomUUID().toString().replace("-", "").take(8)}",
    val personId: String = "",
    val name: String,
    val prevBalanceMinor: Long = 0L,
    val paidMinor: Long = 0L,
    val shareMinor: Long = 0L
) {
    val newBalanceMinor: Long
        get() = prevBalanceMinor + paidMinor - shareMinor

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("personId", personId)
        put("name", name)
        put("prevBalanceMinor", prevBalanceMinor)
        put("paidMinor", paidMinor)
        put("shareMinor", shareMinor)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): SharedBillMemberRow = SharedBillMemberRow(
            id = obj.optString("id").ifBlank { "sbm_${UUID.randomUUID().toString().take(8)}" },
            personId = obj.optString("personId"),
            name = obj.optString("name").ifBlank { "সদস্য" },
            prevBalanceMinor = obj.optLong("prevBalanceMinor", 0L),
            paidMinor = obj.optLong("paidMinor", 0L),
            shareMinor = obj.optLong("shareMinor", 0L)
        )
    }
}

/**
 * মাসিক যৌথ বিলের একটি মাসের পাতা (আগস্ট, সেপ্টেম্বর, অক্টোবর ইত্যাদি)।
 * বিলদাতা (যেমন হেড ম্যাডাম) বিল পে করেন; পরে সবাই ভাগ করে পরিশোধ করেন।
 */
data class SharedBillMonth(
    val id: String = "sbmth_${UUID.randomUUID().toString().replace("-", "").take(8)}",
    val monthLabel: String,
    val dateLabel: String = "",
    val payerName: String = "হেড ম্যাডাম",
    val payerPersonId: String = "",
    val totalBillMinor: Long = 0L,
    val settledToPayerMinor: Long = 0L,
    val autoSettleToCollected: Boolean = true,
    val note: String = "",
    val rows: List<SharedBillMemberRow> = emptyList()
) {
    val totalPrevBalanceMinor: Long get() = rows.sumOf { it.prevBalanceMinor }
    val totalPaidMinor: Long get() = rows.sumOf { it.paidMinor }
    val totalShareMinor: Long get() = rows.sumOf { it.shareMinor }
    val totalNewBalanceMinor: Long get() = rows.sumOf { it.newBalanceMinor }
    val effectiveSettledToPayerMinor: Long
        get() = if (autoSettleToCollected) totalPaidMinor else settledToPayerMinor
    val remainingToPayerMinor: Long
        get() = totalPaidMinor - effectiveSettledToPayerMinor
    val totalMemberDueMinor: Long
        get() = rows.filter { it.newBalanceMinor < 0L }.sumOf { -it.newBalanceMinor }
    val unpaidMemberCount: Int
        get() = rows.count { it.newBalanceMinor < 0L }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("monthLabel", monthLabel)
        put("dateLabel", dateLabel)
        put("payerName", payerName)
        put("payerPersonId", payerPersonId)
        put("totalBillMinor", totalBillMinor)
        put("settledToPayerMinor", settledToPayerMinor)
        put("autoSettleToCollected", autoSettleToCollected)
        put("note", note)
        put("rows", JSONArray().apply { rows.forEach { put(it.toJsonObject()) } })
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): SharedBillMonth {
            val rowList = mutableListOf<SharedBillMemberRow>()
            obj.optJSONArray("rows")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { rowList.add(SharedBillMemberRow.fromJsonObject(it)) }
                }
            }
            return SharedBillMonth(
                id = obj.optString("id").ifBlank { "sbmth_${UUID.randomUUID().toString().take(8)}" },
                monthLabel = obj.optString("monthLabel").ifBlank { "মাস" },
                dateLabel = obj.optString("dateLabel"),
                payerName = obj.optString("payerName").ifBlank { "হেড ম্যাডাম" },
                payerPersonId = obj.optString("payerPersonId"),
                totalBillMinor = obj.optLong("totalBillMinor", 0L),
                settledToPayerMinor = obj.optLong("settledToPayerMinor", 0L),
                autoSettleToCollected = obj.optBoolean("autoSettleToCollected", true),
                note = obj.optString("note"),
                rows = rowList
            )
        }
    }
}

data class LedgerFieldDef(
    val id: String,
    val label: String,
    val type: LedgerFieldType,
    val formulaExpr: String = "",
    val summaryMode: LedgerSummaryMode = LedgerSummaryMode.NONE,
    val isMoneyFormatted: Boolean = false,
    val suffix: String = "",
    val required: Boolean = false,
    val hidden: Boolean = false,
    val showInCard: Boolean = true,
    val selectOptions: List<String> = emptyList(),
    val decimalPlaces: Int = -1,
    val showThousandsSeparator: Boolean = true,
    val prefix: String = "",
    val textAlign: String = "",
    val colorTone: String = "",
    val isBold: Boolean = false,
    val highlightNegativeRed: Boolean = false,
    val widthHintDp: Int = 0
) {
    val hasCustomFormatting: Boolean
        get() = decimalPlaces in 0..2 || !showThousandsSeparator || prefix.isNotBlank() ||
            suffix.isNotBlank() || textAlign.isNotBlank() || colorTone.isNotBlank() ||
            isBold || highlightNegativeRed || widthHintDp > 0 || selectOptions.isNotEmpty()

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("label", label)
        put("type", type.id)
        put("formulaExpr", formulaExpr)
        put("summaryMode", summaryMode.id)
        put("isMoneyFormatted", isMoneyFormatted)
        put("suffix", suffix)
        put("required", required)
        put("hidden", hidden)
        put("showInCard", showInCard)
        if (selectOptions.isNotEmpty()) put("selectOptions", JSONArray(selectOptions))
        put("decimalPlaces", decimalPlaces)
        put("showThousandsSeparator", showThousandsSeparator)
        if (prefix.isNotEmpty()) put("prefix", prefix)
        if (textAlign.isNotEmpty()) put("textAlign", textAlign)
        if (colorTone.isNotEmpty()) put("colorTone", colorTone)
        put("isBold", isBold)
        put("highlightNegativeRed", highlightNegativeRed)
        put("widthHintDp", widthHintDp)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerFieldDef {
            val opts = mutableListOf<String>()
            obj.optJSONArray("selectOptions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotBlank() && s !in opts) opts.add(s)
                }
            }
            return LedgerFieldDef(
                id = obj.optString("id").ifBlank { "f_${UUID.randomUUID().toString().take(6)}" },
                label = obj.optString("label").ifBlank { "কলাম" },
                type = LedgerFieldType.fromId(obj.optString("type")),
                formulaExpr = obj.optString("formulaExpr"),
                summaryMode = LedgerSummaryMode.fromId(obj.optString("summaryMode")),
                isMoneyFormatted = obj.optBoolean("isMoneyFormatted", false),
                suffix = obj.optString("suffix"),
                required = obj.optBoolean("required", false),
                hidden = obj.optBoolean("hidden", false),
                showInCard = obj.optBoolean("showInCard", true),
                selectOptions = opts,
                decimalPlaces = obj.optInt("decimalPlaces", -1).coerceIn(-1, 2),
                showThousandsSeparator = obj.optBoolean("showThousandsSeparator", true),
                prefix = obj.optString("prefix"),
                textAlign = obj.optString("textAlign"),
                colorTone = obj.optString("colorTone"),
                isBold = obj.optBoolean("isBold", false),
                highlightNegativeRed = obj.optBoolean("highlightNegativeRed", false),
                widthHintDp = obj.optInt("widthHintDp", 0).let { if (it <= 0) 0 else it.coerceIn(72, 220) }
            )
        }
    }
}

data class LedgerEntry(
    val id: String = "ent_${UUID.randomUUID().toString().replace("-", "").take(10)}",
    val values: Map<String, String> = emptyMap(),
    val receiptPaths: List<String> = emptyList(),
    val installments: List<LedgerInstallment> = emptyList(),
    val lineItems: List<LedgerLineItem> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val lineItemsTotalMinor: Long
        get() = lineItems.sumOf { it.effectiveAmountMinor }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("createdAtMs", createdAtMs)
        put("updatedAtMs", updatedAtMs)
        val valsObj = JSONObject()
        values.forEach { (k, v) -> valsObj.put(k, v) }
        put("values", valsObj)
        put("receiptPaths", JSONArray(receiptPaths))
        put("installments", JSONArray().apply { installments.forEach { put(it.toJsonObject()) } })
        put("lineItems", JSONArray().apply { lineItems.forEach { put(it.toJsonObject()) } })
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerEntry {
            val map = linkedMapOf<String, String>()
            val vals = obj.optJSONObject("values")
            if (vals != null) {
                val keys = vals.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = vals.optString(k, "")
                }
            }
            val receipts = mutableListOf<String>()
            obj.optJSONArray("receiptPaths")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val p = arr.optString(i).trim()
                    if (p.isNotBlank()) receipts.add(p)
                }
            }
            val insList = mutableListOf<LedgerInstallment>()
            obj.optJSONArray("installments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { insList.add(LedgerInstallment.fromJsonObject(it)) }
                }
            }
            val liList = mutableListOf<LedgerLineItem>()
            obj.optJSONArray("lineItems")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { liList.add(LedgerLineItem.fromJsonObject(it)) }
                }
            }
            return LedgerEntry(
                id = obj.optString("id").ifBlank { "ent_${UUID.randomUUID().toString().take(10)}" },
                values = map,
                receiptPaths = receipts,
                installments = insList,
                lineItems = liList,
                createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
            )
        }
    }
}

data class LedgerBook(
    val id: String = "bk_${UUID.randomUUID().toString().replace("-", "").take(10)}",
    val title: String,
    val subtitle: String = "",
    val templateKind: LedgerTemplateKind = LedgerTemplateKind.CUSTOM_BLANK,
    val academicYear: String = "২০২৬",
    val unitLabel: String = "৳",
    val openingBalanceMinor: Long = 0L,
    val balanceMode: LedgerBalanceMode = LedgerBalanceMode.MONEY_FLOW,
    val incomeFieldId: String = "",
    val expenseFieldId: String = "",
    val primaryTitleFieldId: String = "",
    val categoryFieldId: String = "",
    val dateFieldId: String = "",
    val paidFieldId: String = "",
    val studentFieldId: String = "",
    val teacherFieldId: String = "",
    val staffFieldId: String = "",
    val budgetFieldId: String = "",
    val actualFieldId: String = "",
    val dueFormulaFieldId: String = "",
    val reorderFieldId: String = "",
    val accentKey: String = "teal",
    val categories: List<String> = emptyList(),
    val fields: List<LedgerFieldDef> = emptyList(),
    val entries: List<LedgerEntry> = emptyList(),
    val sharedBillMonths: List<SharedBillMonth> = emptyList(),
    val locked: Boolean = false,
    val archived: Boolean = false,
    val schemaVersion: Int = 3,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val visibleFields: List<LedgerFieldDef>
        get() = fields.filter { !it.hidden }

    val isLegacySharedBillMode: Boolean
        get() = templateKind == LedgerTemplateKind.SHARED_BILL && fields.isEmpty() && sharedBillMonths.isNotEmpty()

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("subtitle", subtitle)
        put("templateKind", templateKind.id)
        put("academicYear", academicYear)
        put("unitLabel", unitLabel)
        put("openingBalanceMinor", openingBalanceMinor)
        put("balanceMode", balanceMode.id)
        put("incomeFieldId", incomeFieldId)
        put("expenseFieldId", expenseFieldId)
        put("primaryTitleFieldId", primaryTitleFieldId)
        put("categoryFieldId", categoryFieldId)
        put("dateFieldId", dateFieldId)
        put("paidFieldId", paidFieldId)
        put("studentFieldId", studentFieldId)
        put("teacherFieldId", teacherFieldId)
        put("staffFieldId", staffFieldId)
        put("budgetFieldId", budgetFieldId)
        put("actualFieldId", actualFieldId)
        put("dueFormulaFieldId", dueFormulaFieldId)
        put("reorderFieldId", reorderFieldId)
        put("accentKey", accentKey)
        put("categories", JSONArray(categories))
        put("fields", JSONArray().apply { fields.forEach { put(it.toJsonObject()) } })
        put("entries", JSONArray().apply { entries.forEach { put(it.toJsonObject()) } })
        put("sharedBillMonths", JSONArray().apply { sharedBillMonths.forEach { put(it.toJsonObject()) } })
        put("locked", locked)
        put("archived", archived)
        put("schemaVersion", schemaVersion)
        put("createdAtMs", createdAtMs)
        put("updatedAtMs", updatedAtMs)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerBook {
            val cats = mutableListOf<String>()
            obj.optJSONArray("categories")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotBlank()) cats.add(s)
                }
            }
            val fieldList = mutableListOf<LedgerFieldDef>()
            obj.optJSONArray("fields")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { fieldList.add(LedgerFieldDef.fromJsonObject(it)) }
                }
            }
            val entryList = mutableListOf<LedgerEntry>()
            obj.optJSONArray("entries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { entryList.add(LedgerEntry.fromJsonObject(it)) }
                }
            }
            val monthList = mutableListOf<SharedBillMonth>()
            obj.optJSONArray("sharedBillMonths")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { monthList.add(SharedBillMonth.fromJsonObject(it)) }
                }
            }
            return LedgerBook(
                id = obj.optString("id").ifBlank { "bk_${UUID.randomUUID().toString().take(10)}" },
                title = obj.optString("title").ifBlank { "হিসাব-বই" },
                subtitle = obj.optString("subtitle"),
                templateKind = LedgerTemplateKind.fromId(obj.optString("templateKind")),
                academicYear = obj.optString("academicYear", "২০২৬"),
                unitLabel = obj.optString("unitLabel", "৳"),
                openingBalanceMinor = obj.optLong("openingBalanceMinor", 0L),
                balanceMode = LedgerBalanceMode.fromId(obj.optString("balanceMode")),
                incomeFieldId = obj.optString("incomeFieldId"),
                expenseFieldId = obj.optString("expenseFieldId"),
                primaryTitleFieldId = obj.optString("primaryTitleFieldId"),
                categoryFieldId = obj.optString("categoryFieldId"),
                dateFieldId = obj.optString("dateFieldId"),
                paidFieldId = obj.optString("paidFieldId"),
                studentFieldId = obj.optString("studentFieldId"),
                teacherFieldId = obj.optString("teacherFieldId"),
                staffFieldId = obj.optString("staffFieldId"),
                budgetFieldId = obj.optString("budgetFieldId"),
                actualFieldId = obj.optString("actualFieldId"),
                dueFormulaFieldId = obj.optString("dueFormulaFieldId"),
                reorderFieldId = obj.optString("reorderFieldId"),
                accentKey = obj.optString("accentKey", "teal"),
                categories = cats,
                fields = fieldList,
                entries = entryList,
                sharedBillMonths = monthList,
                locked = obj.optBoolean("locked", false),
                archived = obj.optBoolean("archived", false),
                schemaVersion = obj.optInt("schemaVersion", 3),
                createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
            )
        }
    }
}

data class LedgerStaffMember(
    val id: String = "stf_${UUID.randomUUID().toString().replace("-", "").take(8)}",
    val name: String,
    val designation: String = "অফিস সহায়ক",
    val mobile: String = "",
    val note: String = "",
    val active: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("designation", designation)
        put("mobile", mobile)
        put("note", note)
        put("active", active)
        put("createdAtMs", createdAtMs)
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerStaffMember = LedgerStaffMember(
            id = obj.optString("id").ifBlank { "stf_${UUID.randomUUID().toString().take(8)}" },
            name = obj.optString("name").ifBlank { "কর্মচারী" },
            designation = obj.optString("designation", "অফিস সহায়ক"),
            mobile = obj.optString("mobile"),
            note = obj.optString("note"),
            active = obj.optBoolean("active", true),
            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis())
        )
    }
}

data class LedgerDatabase(
    val books: List<LedgerBook> = emptyList(),
    val staffMembers: List<LedgerStaffMember> = emptyList(),
    val updatedAtMs: Long = 0L,
    val schemaVersion: Int = 2
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("schemaVersion", schemaVersion)
        put("updatedAtMs", updatedAtMs)
        put("books", JSONArray().apply { books.forEach { put(it.toJsonObject()) } })
        put("staffMembers", JSONArray().apply { staffMembers.forEach { put(it.toJsonObject()) } })
    }

    companion object {
        fun fromJsonObject(obj: JSONObject): LedgerDatabase {
            val list = mutableListOf<LedgerBook>()
            obj.optJSONArray("books")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { list.add(LedgerBook.fromJsonObject(it)) }
                }
            }
            val staff = mutableListOf<LedgerStaffMember>()
            obj.optJSONArray("staffMembers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { staff.add(LedgerStaffMember.fromJsonObject(it)) }
                }
            }
            return LedgerDatabase(
                books = list,
                staffMembers = staff,
                updatedAtMs = obj.optLong("updatedAtMs", 0L),
                schemaVersion = obj.optInt("schemaVersion", 2)
            )
        }
    }
}

/**
 * শিক্ষক লিংকের জন্য সমন্বিত প্রোফাইল (SignatureHubStore + settings.teachers + activeSchool.members)।
 */
data class LinkedTeacherOption(
    val id: String,
    val name: String,
    val designation: String = "সহকারী শিক্ষক",
    val mobile: String = "",
    val classSummary: String = "",
    val isStaffOrOfficial: Boolean = false
)
