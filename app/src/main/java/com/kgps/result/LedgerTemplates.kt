package com.kgps.result

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * বাংলাদেশের প্রাথমিক/মাধ্যমিক বিদ্যালয়ের বহুল ব্যবহৃত হিসাব ছক অনুসারে পরিমার্জিত টেমপ্লেট।
 * (SLIP ফান্ড ক্যাশবুক, ফি আদায় রেজিস্টার, বাজেট বনাম প্রকৃত খরচ, স্টক/বিতরণ ও সম্মানী বিল শিট)
 */
object LedgerTemplates {

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun createBookFromTemplate(
        kind: LedgerTemplateKind,
        customTitle: String = "",
        academicYear: String = "২০২৬",
        openingBalanceMinor: Long = 0L,
        unitLabelOverride: String? = null
    ): LedgerBook {
        val now = System.currentTimeMillis()
        val id = "bk_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val title = customTitle.trim().ifBlank { kind.titleBn }

        return when (kind) {
            LedgerTemplateKind.SLIP_CASHBOOK -> LedgerBook(
                id = id,
                title = title,
                subtitle = "প্রারম্ভিক জের, প্রাপ্তি, ভাউচার, প্রদান ও চলমান জের",
                templateKind = kind,
                academicYear = academicYear,
                unitLabel = unitLabelOverride?.ifBlank { "৳" } ?: "৳",
                openingBalanceMinor = openingBalanceMinor,
                balanceMode = LedgerBalanceMode.MONEY_FLOW,
                incomeFieldId = "income",
                expenseFieldId = "expense",
                primaryTitleFieldId = "particulars",
                categoryFieldId = "category",
                dateFieldId = "date",
                accentKey = kind.accentKey,
                categories = listOf(
                    "সরকারি স্লিপ অনুদান",
                    "প্রারম্ভিক জের",
                    "সাধারণ তহবিল",
                    "শিক্ষা উপকরণ",
                    "হোয়াইটবোর্ড ও স্টেশনারি",
                    "আসবাবপত্র মেরামত",
                    "ক্রীড়া ও সাংস্কৃতিক",
                    "পরিষ্কার-পরিচ্ছন্নতা",
                    "আপ্যায়ন",
                    "বিদ্যুৎ ও বিল",
                    "অন্যান্য"
                ),
                fields = listOf(
                    LedgerFieldDef("date", "তারিখ", LedgerFieldType.DATE, required = true),
                    LedgerFieldDef("particulars", "খাতের বিবরণ / বিবরণী", LedgerFieldType.TEXT, required = true),
                    LedgerFieldDef("voucher", "রসিদ / ভাউচার নং", LedgerFieldType.TEXT),
                    LedgerFieldDef("cheque", "চেক / ব্যাংক বিবরণ", LedgerFieldType.TEXT, showInCard = false),
                    LedgerFieldDef("category", "খাত", LedgerFieldType.CATEGORY),
                    LedgerFieldDef("income", "প্রাপ্তি / আয় (+)", LedgerFieldType.INCOME, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true),
                    LedgerFieldDef("expense", "প্রদান / ব্যয় (−)", LedgerFieldType.EXPENSE, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true)
                ),
                createdAtMs = now,
                updatedAtMs = now
            )

            LedgerTemplateKind.STUDENT_FEE -> LedgerBook(
                id = id,
                title = title,
                subtitle = "শিক্ষার্থীভিত্তিক নির্ধারিত ফি, ছাড়, জমা ও বাকি",
                templateKind = kind,
                academicYear = academicYear,
                unitLabel = unitLabelOverride?.ifBlank { "৳" } ?: "৳",
                openingBalanceMinor = openingBalanceMinor,
                balanceMode = LedgerBalanceMode.NONE,
                incomeFieldId = "paid",
                primaryTitleFieldId = "student",
                categoryFieldId = "fee_type",
                dateFieldId = "date",
                studentFieldId = "student",
                dueFormulaFieldId = "due",
                accentKey = kind.accentKey,
                categories = listOf(
                    "পরীক্ষা ফি",
                    "সেশন ফি",
                    "পিকনিক / শিক্ষা সফর",
                    "আইডি কার্ড",
                    "ক্রীড়া ও মিলাদ",
                    "মাসিক বেতন",
                    "অন্যান্য"
                ),
                fields = listOf(
                    LedgerFieldDef("date", "তারিখ", LedgerFieldType.DATE),
                    LedgerFieldDef("student", "শিক্ষার্থী", LedgerFieldType.STUDENT, required = true),
                    LedgerFieldDef("fee_type", "ফি-এর ধরন", LedgerFieldType.CATEGORY),
                    LedgerFieldDef("total_fee", "নির্ধারিত ফি", LedgerFieldType.MONEY, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true),
                    LedgerFieldDef("discount", "ছাড় / মওকুফ", LedgerFieldType.MONEY, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true, showInCard = false),
                    LedgerFieldDef("paid", "জমা / আদায়", LedgerFieldType.INCOME, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true),
                    LedgerFieldDef(
                        id = "due",
                        label = "বাকি",
                        type = LedgerFieldType.FORMULA,
                        formulaExpr = "max(0, {total_fee} - {discount} - {paid})",
                        summaryMode = LedgerSummaryMode.SUM,
                        isMoneyFormatted = true
                    ),
                    LedgerFieldDef("note", "মন্তব্য / রসিদ", LedgerFieldType.TEXT, showInCard = false)
                ),
                createdAtMs = now,
                updatedAtMs = now
            )

            LedgerTemplateKind.BUDGET_ACTUAL -> LedgerBook(
                id = id,
                title = title,
                subtitle = "বরাদ্দ / আনুমানিক বাজেট বনাম প্রকৃত খরচ ও উদ্বৃত্ত",
                templateKind = kind,
                academicYear = academicYear,
                unitLabel = unitLabelOverride?.ifBlank { "৳" } ?: "৳",
                openingBalanceMinor = openingBalanceMinor,
                balanceMode = LedgerBalanceMode.NONE,
                expenseFieldId = "actual",
                budgetFieldId = "budget",
                actualFieldId = "actual",
                primaryTitleFieldId = "item",
                categoryFieldId = "category",
                dateFieldId = "date",
                accentKey = kind.accentKey,
                categories = listOf(
                    "বার্ষিক ক্রীড়া",
                    "বই উৎসব",
                    "জাতীয় দিবস",
                    "আপ্যায়ন",
                    "পুরস্কার ও সনদ",
                    "সাজসজ্জা ও মাইক",
                    "ছাপা ও ফটোকপি",
                    "যাতায়াত",
                    "অন্যান্য"
                ),
                fields = listOf(
                    LedgerFieldDef("date", "তারিখ", LedgerFieldType.DATE),
                    LedgerFieldDef("item", "খাত / আইটেমের নাম", LedgerFieldType.TEXT, required = true),
                    LedgerFieldDef("category", "ক্যাটাগরি", LedgerFieldType.CATEGORY),
                    LedgerFieldDef("budget", "বরাদ্দ / বাজেট", LedgerFieldType.MONEY, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true),
                    LedgerFieldDef("actual", "প্রকৃত খরচ", LedgerFieldType.EXPENSE, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true),
                    LedgerFieldDef(
                        id = "variance",
                        label = "উদ্বৃত্ত / ঘাটতি",
                        type = LedgerFieldType.FORMULA,
                        formulaExpr = "{budget} - {actual}",
                        summaryMode = LedgerSummaryMode.SUM,
                        isMoneyFormatted = true
                    ),
                    LedgerFieldDef(
                        id = "pct",
                        label = "ব্যয় হার",
                        type = LedgerFieldType.FORMULA,
                        formulaExpr = "round(({actual} / {budget}) * 100)",
                        suffix = "%",
                        showInCard = false
                    ),
                    LedgerFieldDef("note", "মন্তব্য", LedgerFieldType.TEXT, showInCard = false)
                ),
                createdAtMs = now,
                updatedAtMs = now
            )

            LedgerTemplateKind.INVENTORY_STOCK -> LedgerBook(
                id = id,
                title = title,
                subtitle = "বই, খাতা, ড্রেস বা টিফিন গ্রহণ, বিতরণ ও অবশিষ্ট স্টক",
                templateKind = kind,
                academicYear = academicYear,
                unitLabel = unitLabelOverride?.ifBlank { "টি" } ?: "টি",
                openingBalanceMinor = openingBalanceMinor,
                balanceMode = LedgerBalanceMode.STOCK_FLOW,
                incomeFieldId = "received",
                expenseFieldId = "issued",
                primaryTitleFieldId = "item",
                categoryFieldId = "category",
                dateFieldId = "date",
                reorderFieldId = "reorder",
                accentKey = kind.accentKey,
                categories = listOf(
                    "পাঠ্যবই",
                    "খাতা ও কলম",
                    "স্কুল ড্রেস",
                    "ক্রীড়া সামগ্রী",
                    "টিফিন / বিস্কুট",
                    "পরিষ্কার সামগ্রী",
                    "অন্যান্য"
                ),
                fields = listOf(
                    LedgerFieldDef("date", "তারিখ", LedgerFieldType.DATE, required = true),
                    LedgerFieldDef("item", "সামগ্রীর বিবরণ", LedgerFieldType.TEXT, required = true),
                    LedgerFieldDef("category", "খাত", LedgerFieldType.CATEGORY),
                    LedgerFieldDef("received", "গ্রহণ (+)", LedgerFieldType.INCOME, summaryMode = LedgerSummaryMode.SUM),
                    LedgerFieldDef("issued", "বিতরণ / ব্যবহার (−)", LedgerFieldType.EXPENSE, summaryMode = LedgerSummaryMode.SUM),
                    LedgerFieldDef("recipient", "প্রাপক / শ্রেণি", LedgerFieldType.TEXT),
                    LedgerFieldDef("reorder", "সতর্কতা সীমা", LedgerFieldType.NUMBER, showInCard = false)
                ),
                createdAtMs = now,
                updatedAtMs = now
            )

            LedgerTemplateKind.HONORARIUM_BILL -> LedgerBook(
                id = id,
                title = title,
                subtitle = "সংখ্যা/দিন × দর = মোট বিল − কর্তন = নিট প্রাপ্য",
                templateKind = kind,
                academicYear = academicYear,
                unitLabel = unitLabelOverride?.ifBlank { "৳" } ?: "৳",
                openingBalanceMinor = openingBalanceMinor,
                balanceMode = LedgerBalanceMode.NONE,
                expenseFieldId = "net_pay",
                primaryTitleFieldId = "person",
                teacherFieldId = "person",
                categoryFieldId = "work_type",
                dateFieldId = "date",
                paidFieldId = "paid_flag",
                accentKey = kind.accentKey,
                categories = listOf(
                    "পরীক্ষার ডিউটি",
                    "খাতা দেখা",
                    "অতিথি শিক্ষক",
                    "শ্রমিক মজুরি",
                    "পরিবহন বিল",
                    "অন্যান্য"
                ),
                fields = listOf(
                    LedgerFieldDef("date", "তারিখ", LedgerFieldType.DATE),
                    LedgerFieldDef("person", "শিক্ষক / প্রাপকের নাম", LedgerFieldType.TEACHER, required = true),
                    LedgerFieldDef("work_type", "কাজের ধরন", LedgerFieldType.CATEGORY),
                    LedgerFieldDef("qty", "দিন / সংখ্যা", LedgerFieldType.NUMBER, summaryMode = LedgerSummaryMode.SUM),
                    LedgerFieldDef("rate", "একক হার", LedgerFieldType.MONEY, isMoneyFormatted = true),
                    LedgerFieldDef(
                        id = "gross",
                        label = "মোট বিল",
                        type = LedgerFieldType.FORMULA,
                        formulaExpr = "{qty} * {rate}",
                        summaryMode = LedgerSummaryMode.SUM,
                        isMoneyFormatted = true
                    ),
                    LedgerFieldDef("deduction", "কর্তন / অগ্রিম", LedgerFieldType.MONEY, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true, showInCard = false),
                    LedgerFieldDef(
                        id = "net_pay",
                        label = "নিট প্রাপ্য",
                        type = LedgerFieldType.FORMULA,
                        formulaExpr = "max(0, {gross} - {deduction})",
                        summaryMode = LedgerSummaryMode.SUM,
                        isMoneyFormatted = true
                    ),
                    LedgerFieldDef("paid_flag", "পরিশোধিত", LedgerFieldType.BOOLEAN, summaryMode = LedgerSummaryMode.COUNT_TRUE)
                ),
                createdAtMs = now,
                updatedAtMs = now
            )

            LedgerTemplateKind.SHARED_BILL -> LedgerBook(
                id = id,
                title = title,
                subtitle = "সদস্যভিত্তিক আগের জের, জমা, ভাগ ও নতুন বাকি হিসাব",
                templateKind = kind,
                academicYear = academicYear,
                unitLabel = unitLabelOverride?.ifBlank { "৳" } ?: "৳",
                openingBalanceMinor = openingBalanceMinor,
                balanceMode = LedgerBalanceMode.NONE,
                incomeFieldId = "paid",
                primaryTitleFieldId = "person",
                teacherFieldId = "person",
                categoryFieldId = "category",
                dateFieldId = "date",
                paidFieldId = "settled",
                accentKey = kind.accentKey,
                categories = listOf("ওয়াইফাই বিল", "বিদ্যুৎ বিল", "আপ্যায়ন / চা-নাস্তা", "অনুষ্ঠান চাঁদা", "অন্যান্য"),
                fields = listOf(
                    LedgerFieldDef("date", "তারিখ / মাস", LedgerFieldType.DATE),
                    LedgerFieldDef("person", "সদস্যের নাম", LedgerFieldType.TEACHER, required = true),
                    LedgerFieldDef("category", "বিলের ধরন", LedgerFieldType.CATEGORY),
                    LedgerFieldDef("prev_balance", "আগের জের", LedgerFieldType.MONEY, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true),
                    LedgerFieldDef("paid", "এই মাসে জমা", LedgerFieldType.INCOME, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true),
                    LedgerFieldDef("share", "নির্ধারিত ভাগ", LedgerFieldType.MONEY, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true),
                    LedgerFieldDef(
                        id = "new_balance",
                        label = "নতুন জের / বাকি",
                        type = LedgerFieldType.FORMULA,
                        formulaExpr = "{prev_balance} + {paid} - {share}",
                        summaryMode = LedgerSummaryMode.SUM,
                        isMoneyFormatted = true
                    ),
                    LedgerFieldDef("settled", "পরিশোধিত", LedgerFieldType.BOOLEAN, summaryMode = LedgerSummaryMode.COUNT_TRUE, showInCard = false)
                ),
                createdAtMs = now,
                updatedAtMs = now
            )

            LedgerTemplateKind.ITEMIZED_TOTAL -> LedgerBook(
                id = id,
                title = title,
                subtitle = "একই এন্ট্রিতে একাধিক আইটেম লিখে স্বয়ংক্রিয় মোট হিসাব",
                templateKind = kind,
                academicYear = academicYear,
                unitLabel = unitLabelOverride?.ifBlank { "৳" } ?: "৳",
                openingBalanceMinor = openingBalanceMinor,
                balanceMode = LedgerBalanceMode.MONEY_FLOW,
                expenseFieldId = "total",
                primaryTitleFieldId = "title",
                categoryFieldId = "category",
                dateFieldId = "date",
                accentKey = kind.accentKey,
                categories = listOf("বাজার / কেনাকাটা", "স্টেশনারি", "আপ্যায়ন", "মেরামত", "অনুষ্ঠান খরচ", "অন্যান্য"),
                fields = listOf(
                    LedgerFieldDef("date", "তারিখ", LedgerFieldType.DATE, required = true),
                    LedgerFieldDef("title", "ফর্দ / বিলের শিরোনাম", LedgerFieldType.TEXT, required = true),
                    LedgerFieldDef("category", "খাত", LedgerFieldType.CATEGORY),
                    LedgerFieldDef("total", "মোট টাকা", LedgerFieldType.EXPENSE, summaryMode = LedgerSummaryMode.SUM, isMoneyFormatted = true),
                    LedgerFieldDef("note", "মন্তব্য / ভাউচার নং", LedgerFieldType.TEXT, showInCard = false)
                ),
                createdAtMs = now,
                updatedAtMs = now
            )

            LedgerTemplateKind.CUSTOM_BLANK -> LedgerBook(
                id = id,
                title = title,
                subtitle = "যেকোনো হিসাব — নিজের মতো কলাম ও ফর্মুলা সাজান",
                templateKind = kind,
                academicYear = academicYear,
                unitLabel = unitLabelOverride?.ifBlank { "৳" } ?: "৳",
                openingBalanceMinor = openingBalanceMinor,
                balanceMode = LedgerBalanceMode.NONE,
                primaryTitleFieldId = "title",
                categoryFieldId = "category",
                dateFieldId = "date",
                accentKey = kind.accentKey,
                categories = listOf("সাধারণ", "জরুরি", "অন্যান্য"),
                fields = listOf(
                    LedgerFieldDef("date", "তারিখ", LedgerFieldType.DATE),
                    LedgerFieldDef("title", "বিবরণ", LedgerFieldType.TEXT, required = true),
                    LedgerFieldDef("category", "খাত", LedgerFieldType.CATEGORY, showInCard = false),
                    LedgerFieldDef("qty", "পরিমাণ", LedgerFieldType.NUMBER, summaryMode = LedgerSummaryMode.SUM),
                    LedgerFieldDef("rate", "দর / একক মান", LedgerFieldType.MONEY, isMoneyFormatted = true),
                    LedgerFieldDef(
                        id = "total",
                        label = "মোট",
                        type = LedgerFieldType.FORMULA,
                        formulaExpr = "{qty} * {rate}",
                        summaryMode = LedgerSummaryMode.SUM,
                        isMoneyFormatted = true
                    )
                ),
                createdAtMs = now,
                updatedAtMs = now
            )
        }
    }

    /**
     * কলাম যোগ, মোছা বা সাজানোর পর বইয়ের মূল ফিল্ড রেফারেন্সগুলো স্বয়ংক্রিয়ভাবে ঠিক রাখে,
     * যাতে যেকোনো কাস্টম বইও প্রিসেটের মতোই স্মার্টলি কাজ করে।
     */
    fun syncAutoFieldRefs(book: LedgerBook): LedgerBook {
        val f = book.fields
        fun keepOrFirst(currentId: String, predicate: (LedgerFieldDef) -> Boolean): String {
            if (currentId.isNotBlank() && f.any { it.id == currentId }) return currentId
            return f.firstOrNull(predicate)?.id.orEmpty()
        }
        val titleId = keepOrFirst(book.primaryTitleFieldId) {
            it.type == LedgerFieldType.STUDENT || it.type == LedgerFieldType.TEACHER ||
                it.type == LedgerFieldType.STAFF || it.type == LedgerFieldType.TEXT
        }
        val dateId = keepOrFirst(book.dateFieldId) { it.type == LedgerFieldType.DATE }
        val catId = keepOrFirst(book.categoryFieldId) { it.type == LedgerFieldType.CATEGORY }
        val incId = keepOrFirst(book.incomeFieldId) { it.type == LedgerFieldType.INCOME }
        val expId = keepOrFirst(book.expenseFieldId) { it.type == LedgerFieldType.EXPENSE }
        val stuId = keepOrFirst(book.studentFieldId) { it.type == LedgerFieldType.STUDENT }
        val tchId = keepOrFirst(book.teacherFieldId) { it.type == LedgerFieldType.TEACHER }
        val stfId = keepOrFirst(book.staffFieldId) { it.type == LedgerFieldType.STAFF }
        val paidId = keepOrFirst(book.paidFieldId) { it.type == LedgerFieldType.BOOLEAN }
        val dueId = if (book.dueFormulaFieldId.isNotBlank() && f.any { it.id == book.dueFormulaFieldId }) book.dueFormulaFieldId else ""
        val budId = if (book.budgetFieldId.isNotBlank() && f.any { it.id == book.budgetFieldId }) book.budgetFieldId else ""
        val actId = if (book.actualFieldId.isNotBlank() && f.any { it.id == book.actualFieldId }) book.actualFieldId else ""
        val reoId = if (book.reorderFieldId.isNotBlank() && f.any { it.id == book.reorderFieldId }) book.reorderFieldId else ""

        return book.copy(
            primaryTitleFieldId = titleId,
            dateFieldId = dateId,
            categoryFieldId = catId,
            incomeFieldId = incId,
            expenseFieldId = expId,
            studentFieldId = stuId,
            teacherFieldId = tchId,
            staffFieldId = stfId,
            paidFieldId = paidId,
            dueFormulaFieldId = dueId,
            budgetFieldId = budId,
            actualFieldId = actId,
            reorderFieldId = reoId
        )
    }

    /**
     * সহজ বাংলা ফর্মুলা টেমপ্লেট (কোনো সিনট্যাক্স লিখতে হয় না)।
     */
    enum class QuickFormulaKind(val labelBn: String, val descBn: String, val needsThreeFields: Boolean = false) {
        MULTIPLY("গুণফল (A × B)", "যেমন: পরিমাণ × দর"),
        SUBTRACT("বিয়োগফল (A − B)", "যেমন: বাজেট − খরচ"),
        ADD("যোগফল (A + B)", "যেমন: মূল ফি + জরিমানা"),
        DUE_THREE("বাকি হিসাব (A − B − C)", "যেমন: ফি − ছাড় − জমা (কমপক্ষে ০)", needsThreeFields = true),
        BALANCE_THREE("নতুন জের (A + B − C)", "যেমন: আগের জের + জমা − ভাগ", needsThreeFields = true),
        PERCENT("শতাংশ (A ÷ B × ১০০)", "যেমন: ব্যয় ÷ বাজেট × ১০০")
    }

    fun buildQuickFormula(kind: QuickFormulaKind, aId: String, bId: String, cId: String = ""): String = when (kind) {
        QuickFormulaKind.MULTIPLY -> "{$aId} * {$bId}"
        QuickFormulaKind.SUBTRACT -> "{$aId} - {$bId}"
        QuickFormulaKind.ADD -> "{$aId} + {$bId}"
        QuickFormulaKind.DUE_THREE -> "max(0, {$aId} - {$bId} - {$cId})"
        QuickFormulaKind.BALANCE_THREE -> "{$aId} + {$bId} - {$cId}"
        QuickFormulaKind.PERCENT -> "round(({$aId} / {$bId}) * 100)"
    }
}
