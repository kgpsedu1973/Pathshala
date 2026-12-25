package com.kgps.result.ai

import com.kgps.result.StudentGender
import org.json.JSONArray
import org.json.JSONObject

enum class AiDataModule(val id: String, val labelBn: String, val shortBn: String) {
    STUDENTS_RESULTS("students_results", "শিক্ষার্থী ও ফলাফল", "ফলাফল"),
    ATTENDANCE("attendance", "দৈনিক ও মাসিক হাজিরা", "হাজিরা"),
    CHILD_SURVEY("child_survey", "শিশু জরিপ", "জরিপ"),
    LEDGER("ledger", "হিসাব খাতা ও বিল", "হিসাব খাতা"),
    ARCHIVED_LEAVERS("archived_leavers", "চলে যাওয়া শিক্ষার্থী / আর্কাইভ", "আর্কাইভ"),
    MONTHLY_RETURN("monthly_return", "মাসিক রিটার্ন ও শিক্ষক তথ্য", "মাসিক রিটার্ন"),
    SCHOOL_SETTINGS("school_settings", "বিদ্যালয় তথ্য ও সেটিংস", "সেটিংস"),
    APP_TOOLS("app_tools", "অ্যাপের টুলস ও নেভিগেশন", "টুলস");

    companion object {
        fun fromId(raw: String?): AiDataModule? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class AiLinkTarget(val id: String, val defaultLabelBn: String, val defaultSubtitleBn: String = "") {
    DASHBOARD("dashboard", "হোম ড্যাশবোর্ড", "আজকের সংক্ষিপ্ত বিবরণ ও দ্রুত টুলস"),
    ROSTER("roster", "শিক্ষার্থী তালিকা", "সকল শ্রেণির শিক্ষার্থী খুঁজুন ও সম্পাদনা"),
    EXAM_MARKS("exam_marks", "নম্বর শিট", "পরীক্ষা ট্যাবে নম্বর এন্ট্রি"),
    EXAM_SCAN("exam_scan", "নম্বরপত্র স্ক্যান", "ক্যামেরা/ছবি থেকে নম্বর তুলুন"),
    EXAM_PREP("exam_prep", "পরীক্ষার প্রস্তুতি", "প্রবেশপত্র, আসন বিন্যাস ও ফাঁকা ফর্ম"),
    EXAM_RESULTS("exam_results", "ফলাফল ও প্রিন্ট", "রিপোর্ট কার্ড, টেবুলেশন ও সারসংক্ষেপ"),
    OFFICE_OFFICIAL("office_official", "অফিস · দাপ্তরিক", "হাজিরা, মাসিক রিটার্ন, জরিপ ও সনদ"),
    OFFICE_TOOLS("office_tools", "অফিস · হিসাব ও টুলস", "হিসাব খাতা, টেমপ্লেট ও বয়স ক্যালকুলেটর"),
    ATTENDANCE("attendance", "দৈনিক হাজিরা", "উপস্থিতি এন্ট্রি ও মাসিক রিপোর্ট"),
    MONTHLY_RETURN("monthly_return", "মাসিক রিটার্ন", "শিক্ষক তথ্য ও সরকারি বিবরণী"),
    CHILD_SURVEY("child_survey", "শিশু জরিপ", "খানা, বয়স+ ও ড্রপআউট ছক"),
    TESTIMONIAL("testimonial", "প্রশংসাপত্র মেকার", "প্রশংসাপত্র ও প্রত্যয়নপত্র"),
    LEDGER("ledger", "হিসাব খাতা", "আয়-ব্যয়, বকেয়া ও বাজেট"),
    TEMPLATE_MAKER("template_maker", "টেমপ্লেট মেকার", "ছবি/PDF থেকে কাস্টম ফর্ম"),
    AGE_CALC("age_calc", "বয়স ক্যালকুলেটর", "জন্মতারিখ ও বয়সের হিসাব"),
    ADMIT_CARD("admit_card", "প্রবেশপত্র", "পরীক্ষার প্রবেশপত্র তৈরি ও প্রিন্ট"),
    SEAT_PLAN("seat_plan", "আসন বিন্যাস", "সিট প্ল্যান তৈরি ও প্রিন্ট"),
    BLANK_SHEET("blank_sheet", "ফাঁকা নম্বর শিট", "হাতে লেখার নম্বর শিট"),
    REPORT_STUDIO("report_studio", "রিপোর্ট কার্ড স্টুডিও", "ফলাফল কার্ড তৈরি ও শেয়ার"),
    TABULATION("tabulation", "ফলাফল টেবিল", "টেবুলেশন শিট ও PDF"),
    RESULT_SUMMARY("result_summary", "ফলাফল সারসংক্ষেপ", "পাস-ফেল ও শ্রেণিভিত্তিক হিসাব"),
    SETTINGS("settings", "সেটিংস", "বিদ্যালয় তথ্য, ব্যাকআপ ও API Key"),
    STUDENT_EDITOR("student_editor", "শিক্ষার্থীর প্রোফাইল", "তথ্য ও নম্বর সম্পাদনা"),
    STUDENT_REPORT("student_report", "শিক্ষার্থীর রিপোর্ট কার্ড", "ফলাফল কার্ড দেখুন ও PDF করুন"),
    BIRTH_CERT_SCAN("birth_cert_scan", "জন্ম নিবন্ধন স্ক্যান", "BRN ও তথ্য অটো এন্ট্রি"),
    CSV_IMPORT("csv_import", "CSV ইমপোর্ট", "বাল্ক শিক্ষার্থী/নম্বর আনুন"),
    BASIC_IMPORT("basic_import", "বেসিক শিক্ষার্থী ইমপোর্ট", "দ্রুত তালিকা যোগ করুন"),
    BATCH_EDIT("batch_edit", "ব্যাচ এডিট", "একসাথে অনেক শিক্ষার্থীর তথ্য");

    companion object {
        fun fromId(raw: String?): AiLinkTarget? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

data class AiActionLink(
    val id: String,
    val labelBn: String,
    val subtitleBn: String = "",
    val target: AiLinkTarget,
    val payloadId: String? = null,
    val tone: AiTone = AiTone.TEAL
)

data class AiSensitiveItem(
    val id: String,
    val groupTitle: String,
    val label: String,
    val value: String,
    val maskedValue: String,
    val requiresUnlock: Boolean = true
)

enum class AiTone(val id: String) {
    TEAL("teal"),
    INDIGO("indigo"),
    EMERALD("emerald"),
    AMBER("amber"),
    ROSE("rose"),
    SKY("sky"),
    SLATE("slate");

    companion object {
        fun fromId(raw: String?): AiTone =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: TEAL
    }
}

enum class AiChartType(val id: String, val labelBn: String) {
    BAR("bar", "বার চার্ট"),
    PIE("pie", "পাই চার্ট"),
    DONUT("donut", "ডোনাট চার্ট"),
    LINE("line", "লাইন চার্ট");

    companion object {
        fun fromId(raw: String?): AiChartType =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: BAR
    }
}

data class AiKpiCard(
    val label: String,
    val value: String,
    val subtitle: String = "",
    val tone: AiTone = AiTone.TEAL
)

data class AiTableBlock(
    val title: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val footnote: String = "",
    val tone: AiTone = AiTone.TEAL
)

data class AiChartPoint(
    val label: String,
    val value: Double,
    val colorKey: String = "",
    val note: String = ""
)

data class AiChartSeries(
    val name: String,
    val tone: AiTone = AiTone.TEAL,
    val values: List<Double>
)

data class AiChartBlock(
    val title: String,
    val type: AiChartType,
    val unit: String = "",
    val points: List<AiChartPoint> = emptyList(),
    val labels: List<String> = emptyList(),
    val series: List<AiChartSeries> = emptyList(),
    val subtitle: String = "",
    val centerLabel: String = ""
) {
    val hasRenderableData: Boolean
        get() = when (type) {
            AiChartType.LINE -> (labels.isNotEmpty() && series.any { it.values.isNotEmpty() }) || points.isNotEmpty()
            AiChartType.BAR, AiChartType.PIE, AiChartType.DONUT ->
                points.isNotEmpty() || (labels.isNotEmpty() && series.any { it.values.isNotEmpty() })
        }
}

data class AiSourceBadge(
    val module: AiDataModule,
    val labelBn: String,
    val recordCount: Int,
    val note: String = ""
)

data class AiQueryPlan(
    val rawQuery: String,
    val modules: Set<AiDataModule>,
    val classIds: Set<Int> = emptySet(),
    val roll: Int? = null,
    val searchName: String? = null,
    val genderFilter: StudentGender? = null,
    val religionFilter: String? = null,
    val termFilter: Int? = null,
    val monthFilter: Int? = null,
    val yearFilter: Int? = null,
    val onlyFailed: Boolean = false,
    val onlyMerit: Boolean = false,
    val onlySpecialNeeds: Boolean = false,
    val onlyZeroMarks: Boolean = false,
    val wantsTopAttendance: Boolean = false,
    val wantsLowAttendance: Boolean = false,
    val wantsPerClassBreakdown: Boolean = false,
    val includeContactInfo: Boolean = false,
    val preferredChart: AiChartType? = null,
    val wantsTable: Boolean = false,
    val wantsAllRows: Boolean = false,
    val isPureKnowledgeQuery: Boolean = false,
    val routerConfidence: Float = 0.8f,
    val routerReasonBn: String = ""
)

data class StructuredAiResponse(
    val summaryText: String,
    val kpis: List<AiKpiCard> = emptyList(),
    val tables: List<AiTableBlock> = emptyList(),
    val charts: List<AiChartBlock> = emptyList(),
    val sensitiveItems: List<AiSensitiveItem> = emptyList(),
    val links: List<AiActionLink> = emptyList(),
    val followUpSuggestions: List<String> = emptyList(),
    val usedSources: List<AiSourceBadge> = emptyList(),
    val includeContactInfoUsed: Boolean = false,
    val handledLocallyNoAi: Boolean = false
) {
    val hasRichVisuals: Boolean
        get() = kpis.isNotEmpty() || tables.isNotEmpty() || charts.any { it.hasRenderableData } || sensitiveItems.isNotEmpty()
}

data class AiContextPacket(
    val plan: AiQueryPlan,
    val contextText: String,
    val usedSources: List<AiSourceBadge>,
    val totalRecordsScanned: Int,
    val offlineFallback: StructuredAiResponse
)

object StructuredAiResponseParser {
    private fun stripMarkdownFences(raw: String): String {
        var s = raw.trim()
        if (s.startsWith("```")) {
            val firstNl = s.indexOf('\n')
            if (firstNl > 0) s = s.substring(firstNl + 1)
            val lastFence = s.lastIndexOf("```")
            if (lastFence >= 0) s = s.substring(0, lastFence)
        }
        return s.trim()
    }

    private fun extractFirstJsonObject(raw: String): JSONObject? {
        val cleaned = stripMarkdownFences(raw)
        runCatching { return JSONObject(cleaned) }
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start >= 0 && end > start) {
            runCatching { return JSONObject(cleaned.substring(start, end + 1)) }
        }
        return null
    }

    private fun safeDouble(arrOrObj: Any?): Double = when (arrOrObj) {
        is Number -> arrOrObj.toDouble().takeIf { it.isFinite() } ?: 0.0
        is String -> arrOrObj.trim()
            .replace(",", "")
            .replace("%", "")
            .replace("৳", "")
            .let { normalizeDigitsForParse(it).toDoubleOrNull() }
            ?: 0.0
        else -> 0.0
    }

    private fun normalizeDigitsForParse(s: String): String {
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(s.length)
        for (ch in s) {
            val idx = bnDigits.indexOf(ch)
            if (idx >= 0) sb.append('0' + idx) else sb.append(ch)
        }
        return sb.toString()
    }

    fun parse(
        rawReply: String,
        usedSources: List<AiSourceBadge> = emptyList(),
        includeContactInfoUsed: Boolean = false
    ): StructuredAiResponse {
        val cleanRaw = rawReply.trim()
        if (cleanRaw.isEmpty()) {
            return StructuredAiResponse(
                summaryText = "দুঃখিত, এই মুহূর্তে উত্তর পাওয়া যায়নি। আবার চেষ্টা করুন।",
                usedSources = usedSources,
                includeContactInfoUsed = includeContactInfoUsed
            )
        }
        val obj = extractFirstJsonObject(cleanRaw)
            ?: return StructuredAiResponse(
                summaryText = stripMarkdownFences(cleanRaw),
                usedSources = usedSources,
                includeContactInfoUsed = includeContactInfoUsed
            )

        val summary = obj.optString("summary")
            .ifBlank { obj.optString("summaryText") }
            .ifBlank { obj.optString("answer") }
            .ifBlank { obj.optString("text") }
            .trim()

        val kpis = buildList {
            val arr = obj.optJSONArray("kpis") ?: obj.optJSONArray("kpi")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val label = item.optString("label").trim()
                    val value = item.optString("value").trim()
                    if (label.isNotEmpty() && value.isNotEmpty()) {
                        add(
                            AiKpiCard(
                                label = label,
                                value = value,
                                subtitle = item.optString("subtitle").trim(),
                                tone = AiTone.fromId(item.optString("tone"))
                            )
                        )
                    }
                }
            }
        }

        val tables = buildList {
            val arr = obj.optJSONArray("tables")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    parseTable(arr.optJSONObject(i))?.let { add(it) }
                }
            } else {
                parseTable(obj.optJSONObject("table"))?.let { add(it) }
            }
        }

        val charts = buildList {
            val arr = obj.optJSONArray("charts")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    parseChart(arr.optJSONObject(i))?.let { if (it.hasRenderableData) add(it) }
                }
            } else {
                parseChart(obj.optJSONObject("chart"))?.let { if (it.hasRenderableData) add(it) }
            }
        }

        val followUps = buildList {
            val arr = obj.optJSONArray("followUpSuggestions") ?: obj.optJSONArray("followUps")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val t = arr.optString(i).trim()
                    if (t.isNotEmpty()) add(t)
                }
            }
        }.distinct().take(4)

        val links = buildList {
            val arr = obj.optJSONArray("links") ?: obj.optJSONArray("actions")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val target = AiLinkTarget.fromId(item.optString("target")) ?: continue
                    val label = item.optString("label").trim().ifBlank { target.defaultLabelBn }
                    val subtitle = item.optString("subtitle").trim().ifBlank { target.defaultSubtitleBn }
                    val payloadId = item.optString("payloadId").trim().ifBlank { null }
                    add(
                        AiActionLink(
                            id = "${target.id}_${payloadId.orEmpty()}_$i",
                            labelBn = label,
                            subtitleBn = subtitle,
                            target = target,
                            payloadId = payloadId,
                            tone = AiTone.fromId(item.optString("tone"))
                        )
                    )
                }
            }
        }.distinctBy { it.target to it.payloadId }.take(6)

        val finalSummary = if (summary.isNotBlank()) {
            summary
        } else if (kpis.isNotEmpty() || tables.isNotEmpty() || charts.isNotEmpty() || links.isNotEmpty()) {
            "নিচে আপনার প্রশ্নের ভিত্তিতে সংক্ষিপ্ত ফলাফল ও চিত্র উপস্থাপন করা হলো।"
        } else {
            stripMarkdownFences(cleanRaw)
        }

        return StructuredAiResponse(
            summaryText = finalSummary,
            kpis = kpis.take(8),
            tables = tables.take(4),
            charts = charts.take(4),
            links = links,
            followUpSuggestions = followUps,
            usedSources = usedSources,
            includeContactInfoUsed = includeContactInfoUsed
        )
    }

    private fun parseTable(obj: JSONObject?): AiTableBlock? {
        if (obj == null) return null
        val headersArr = obj.optJSONArray("headers") ?: obj.optJSONArray("columns") ?: return null
        val headers = (0 until headersArr.length()).map { headersArr.optString(it).trim() }.filter { it.isNotEmpty() }
        if (headers.isEmpty()) return null
        val rowsArr = obj.optJSONArray("rows") ?: JSONArray()
        val rows = buildList {
            for (r in 0 until rowsArr.length()) {
                val rowArr = rowsArr.optJSONArray(r) ?: continue
                val cells = (0 until headers.size).map { c ->
                    if (c < rowArr.length()) rowArr.optString(c).trim() else ""
                }
                if (cells.any { it.isNotEmpty() }) add(cells)
            }
        }
        if (rows.isEmpty()) return null
        return AiTableBlock(
            title = obj.optString("title").trim().ifBlank { "তথ্য ছক" },
            headers = headers,
            rows = rows.take(60),
            footnote = obj.optString("footnote").trim(),
            tone = AiTone.fromId(obj.optString("tone"))
        )
    }

    private fun parseChart(obj: JSONObject?): AiChartBlock? {
        if (obj == null) return null
        val type = AiChartType.fromId(obj.optString("type"))
        val title = obj.optString("title").trim().ifBlank { type.labelBn }
        val unit = obj.optString("unit").trim()
        val subtitle = obj.optString("subtitle").trim()
        val centerLabel = obj.optString("centerLabel").trim()

        val points = buildList {
            val arr = obj.optJSONArray("points") ?: obj.optJSONArray("data")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONObject(i) ?: continue
                    val label = p.optString("label").ifBlank { p.optString("name") }.trim()
                    val value = safeDouble(p.opt("value"))
                    if (label.isNotEmpty()) {
                        add(
                            AiChartPoint(
                                label = label,
                                value = value,
                                colorKey = p.optString("color").ifBlank { p.optString("tone") }.trim(),
                                note = p.optString("note").trim()
                            )
                        )
                    }
                }
            }
        }

        val labels = buildList {
            val arr = obj.optJSONArray("labels")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val l = arr.optString(i).trim()
                    if (l.isNotEmpty()) add(l)
                }
            }
        }

        val series = buildList {
            val arr = obj.optJSONArray("series")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val valsArr = s.optJSONArray("values") ?: continue
                    val vals = (0 until valsArr.length()).map { safeDouble(valsArr.opt(it)) }
                    if (vals.isNotEmpty()) {
                        add(
                            AiChartSeries(
                                name = s.optString("name").trim().ifBlank { "ধারা ${i + 1}" },
                                tone = AiTone.fromId(s.optString("tone")),
                                values = vals
                            )
                        )
                    }
                }
            }
        }

        return AiChartBlock(
            title = title,
            type = type,
            unit = unit,
            points = points,
            labels = labels,
            series = series,
            subtitle = subtitle,
            centerLabel = centerLabel
        )
    }

    fun toJsonSchemaPromptHint(): String = """
        অবশ্যই নিচের JSON ফরম্যাটে উত্তর দিন (JSON-এর বাইরে কোনো অতিরিক্ত লেখা বা ব্যাখ্যা দেবেন না):
        {
          "summary": "সহজ ও প্রাতিষ্ঠানিক বাংলায় সংক্ষিপ্ত কিন্তু কার্যকর মূল উত্তর (প্রয়োজনে বুলেট পয়েন্ট)",
          "kpis": [
            {"label": "সংক্ষিপ্ত শিরোনাম", "value": "সংখ্যা/মান", "subtitle": "ঐচ্ছিক", "tone": "teal|indigo|emerald|amber|rose|sky|slate"}
          ],
          "tables": [
            {"title": "ছকের শিরোনাম", "headers": ["কলাম১", "কলাম২"], "rows": [["মান১", "মান২"]], "footnote": "ঐচ্ছিক", "tone": "teal|indigo|emerald|amber|rose|sky"}
          ],
          "charts": [
            {
              "title": "চার্টের শিরোনাম",
              "type": "bar|pie|donut|line",
              "unit": "% বা জন বা ৳",
              "subtitle": "ঐচ্ছিক",
              "centerLabel": "ডোনাটের কেন্দ্রের ছোট লেখা",
              "points": [{"label": "লেবেল", "value": 45, "color": "teal|indigo|emerald|amber|rose|sky"}],
              "labels": ["জানু", "ফেব"],
              "series": [{"name": "সিরিজ নাম", "tone": "teal", "values": [80, 85]}]
            }
          ],
          "links": [
            {"target": "attendance|monthly_return|child_survey|ledger|exam_marks|exam_scan|exam_prep|exam_results|office_official|office_tools|admit_card|seat_plan|blank_sheet|report_studio|tabulation|result_summary|testimonial|template_maker|age_calc|roster|dashboard|settings|birth_cert_scan|csv_import|batch_edit", "label": "সংক্ষিপ্ত বাটন নাম", "subtitle": "ঐচ্ছিক", "tone": "teal|indigo|emerald|amber|sky"}
          ],
          "followUpSuggestions": ["পরবর্তী সংক্ষিপ্ত প্রশ্ন ১", "পরবর্তী সংক্ষিপ্ত প্রশ্ন ২"]
        }
        নিয়ম:
        - প্রদত্ত তথ্যের বাইরে কোনো কাল্পনিক সংখ্যা বা নাম বানাবেন না।
        - তুলনামূলক তথ্যে bar, হার/অংশবিশেষে pie বা donut, সময়ের ধারায় line চার্ট ব্যবহার করুন।
        - line চার্টে labels এবং series ব্যবহার করুন; bar/pie/donut চার্টে points ব্যবহার করুন।
        - প্রশ্নটি যে স্ক্রিন/টুলের সাথে সম্পর্কিত, links অ্যারেতে উপযুক্ত ১–৪টি অভ্যন্তরীণ লিঙ্ক যোগ করুন (শুধু প্রদত্ত target ID ব্যবহার করুন)।
        - সাধারণ পরামর্শ বা নিয়ম-ব্যাখ্যার প্রশ্নে অপ্রয়োজনীয় চার্ট/টেবিল খালি [] রাখতে পারেন।
    """.trimIndent()
}
