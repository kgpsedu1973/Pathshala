package com.kgps.result.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.kgps.result.LedgerBalanceMode
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerFieldDef
import com.kgps.result.LedgerFieldType
import com.kgps.result.LedgerSummaryMode
import com.kgps.result.LedgerTemplateKind
import com.kgps.result.LedgerTemplates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class LedgerAiChatMessage(
    val id: String = "msg_${UUID.randomUUID().toString().replace("-", "").take(8)}",
    val isUser: Boolean,
    val text: String,
    val imageUri: String? = null,
    val draftBook: LedgerBook? = null,
    val warnings: List<String> = emptyList(),
    val usedModel: String = "",
    val isError: Boolean = false
)

data class LedgerAiTurnResult(
    val replyBn: String,
    val draftBook: LedgerBook?,
    val warnings: List<String> = emptyList(),
    val usedModel: String
)

/**
 * হিসাব খাতার জন্য বিচ্ছিন্ন (isolated) Gemini AI চ্যাট ও ইমেজ-টু-ফরমেট বিল্ডার।
 * এটি বিদ্যমান GeminiApiConfig ও DirectGeminiAiRepository.callGenerateContent কেবল রিড-অনলিভাবে ব্যবহার করে।
 */
object LedgerAiBuilder {

    private val ALLOWED_ACCENTS = setOf("teal", "indigo", "amber", "emerald", "sky", "slate")
    private val ALLOWED_ALIGNS = setOf("", "start", "center", "end")
    private val ALLOWED_TONES = setOf("", "green", "red", "teal", "amber", "indigo")

    suspend fun decodeAndPrepareBitmap(context: Context, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            TemplateMakerAiAnalyzer.decodeUriToBitmap(context, uri, autoCropAndDeskew = false)
        }

    suspend fun copyBitmapToCachePreview(context: Context, bitmap: Bitmap): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "ledger_ai_previews").apply { mkdirs() }
                val file = File(dir, "preview_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
                }
                file.absolutePath
            }.getOrNull()
        }

    suspend fun sendTurn(
        context: Context,
        history: List<LedgerAiChatMessage>,
        userPrompt: String,
        attachedBitmap: Bitmap?,
        currentDraft: LedgerBook?,
        defaultAcademicYear: String
    ): LedgerAiTurnResult = withContext(Dispatchers.IO) {
        val apiKey = GeminiApiConfig.getApiKey(context)
        if (apiKey.isBlank()) {
            throw IllegalStateException("Gemini API Key সেট করা নেই। সেটিংস → Gemini AI ও মডেল থেকে API Key যোগ করুন।")
        }
        val models = GeminiApiConfig.getOrderedModels(context)
        if (models.isEmpty()) {
            throw IllegalStateException("কোনো Gemini মডেল নির্বাচন করা নেই। সেটিংস → Gemini AI ও মডেল থেকে অন্তত ১টি মডেল বেছে নিন।")
        }

        val imageBase64 = if (attachedBitmap != null && !attachedBitmap.isRecycled) {
            withContext(Dispatchers.Default) {
                VisionImageOptimizer.prepareForTemplateVisionUpload(attachedBitmap, enhanceColor = false).base64
            }
        } else null

        val payload = buildChatPayload(
            history = history,
            userPrompt = userPrompt,
            imageBase64 = imageBase64,
            currentDraft = currentDraft,
            defaultAcademicYear = defaultAcademicYear
        )

        var lastError: Throwable? = null
        val outcomes = linkedMapOf<String, String>()
        for (modelId in models) {
            try {
                val rawResponse = DirectGeminiAiRepository.callGenerateContent(
                    apiKey = apiKey,
                    modelId = modelId,
                    body = payload,
                    usageContext = context
                )
                val responseJson = JSONObject(rawResponse)
                val text = DirectGeminiAiRepository.extractCandidateText(responseJson)
                return@withContext parseAiResponse(
                    rawText = text,
                    usedModel = modelId,
                    defaultAcademicYear = defaultAcademicYear,
                    fallbackDraft = currentDraft
                )
            } catch (e: Throwable) {
                lastError = e
                outcomes[modelId] = DirectGeminiAiRepository.shortErrorTag(e)
            }
        }

        val hadImage = imageBase64 != null
        val rawMsg = lastError?.let {
            it.message?.takeIf { m -> m.isNotBlank() } ?: it.localizedMessage
        }.orEmpty()
        val isTimeout = rawMsg.contains("অতিরিক্ত সময়") || rawMsg.contains("timeout", ignoreCase = true) ||
            outcomes.values.any { it.contains("টাইমআউট") }
        val baseFriendly = when {
            isTimeout && !hadImage ->
                "AI মডেল থেকে উত্তর আসতে অতিরিক্ত সময় লেগেছে। অনুগ্রহ করে আবার চেষ্টা করুন, অথবা সেটিংস → Gemini AI থেকে দ্রুততর Flash / Flash-Lite মডেল নির্বাচন করুন।"
            isTimeout && hadImage ->
                "ছবিটি বিশ্লেষণে অতিরিক্ত সময় লেগেছে। ছবিটি আরও ছোট/স্পষ্ট করে ক্রপ করে আবার দিন অথবা দ্রুততর Flash মডেল বেছে নিন।"
            rawMsg.isNotBlank() -> rawMsg
            else -> "AI থেকে উত্তর পাওয়া যায়নি। ইন্টারনেট সংযোগ ও API Key যাচাই করে আবার চেষ্টা করুন।"
        }
        val traceSuffix = if (outcomes.isNotEmpty()) {
            "\n(চেষ্টা করা মডেল: ${outcomes.entries.joinToString(" → ") { "${it.key} [${it.value}]" }})"
        } else ""
        throw IllegalStateException(baseFriendly + traceSuffix)
    }

    private fun buildChatPayload(
        history: List<LedgerAiChatMessage>,
        userPrompt: String,
        imageBase64: String?,
        currentDraft: LedgerBook?,
        defaultAcademicYear: String
    ): JSONObject {
        val contents = JSONArray()
        val recentTurns = history.filter { !it.isError }.takeLast(4)
        val promptBuilder = StringBuilder()
        promptBuilder.appendLine(buildSystemPrompt(defaultAcademicYear))
        promptBuilder.appendLine()

        if (recentTurns.isNotEmpty()) {
            promptBuilder.appendLine("আগের সংক্ষিপ্ত আলাপ:")
            recentTurns.forEach { msg ->
                val who = if (msg.isUser) "ব্যবহারকারী" else "AI"
                val imgTag = if (msg.isUser && !msg.imageUri.isNullOrBlank()) "[ছবি সংযুক্ত] " else ""
                promptBuilder.appendLine("$who: $imgTag${msg.text.take(280)}")
            }
            promptBuilder.appendLine()
        }

        if (currentDraft != null) {
            promptBuilder.appendLine("বর্তমান খসড়া JSON (পরিবর্তন চাইলে এটিই আপডেট করো):")
            promptBuilder.appendLine(serializeBookForPrompt(currentDraft))
            promptBuilder.appendLine()
        }
        if (imageBase64 != null) {
            promptBuilder.appendLine("সংযুক্ত ছবিটি (খাতা/ছক/রসিদ/Excel) দেখে কলাম, একক, ফরম্যাটিং, সম্ভাব্য ফর্মুলা ও অপশন শনাক্ত করে ফরমেট তৈরি করো। ছবির ডেটা/মান কপি করবে না।")
        }
        val cleanedUserPrompt = userPrompt.trim().ifBlank {
            if (imageBase64 != null) "এই ছবিটির মতো হিসাব খাতার ফরমেট তৈরি করে দাও।" else "একটি সহজ হিসাব খাতা সাজিয়ে দাও।"
        }
        promptBuilder.append("অনুরোধ: ").append(cleanedUserPrompt)

        val currentParts = JSONArray()
        if (imageBase64 != null) {
            currentParts.put(
                JSONObject().apply {
                    put("inline_data", JSONObject().apply {
                        put("mime_type", "image/jpeg")
                        put("data", imageBase64)
                    })
                }
            )
        }
        currentParts.put(JSONObject().put("text", promptBuilder.toString()))

        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", currentParts)
            }
        )

        return JSONObject().apply {
            put("contents", contents)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.15)
                put("maxOutputTokens", 3072)
                put("responseMimeType", "application/json")
            })
        }
    }

    private fun serializeBookForPrompt(book: LedgerBook): String {
        val obj = JSONObject().apply {
            put("title", book.title)
            put("subtitle", book.subtitle)
            put("unitLabel", book.unitLabel)
            put("balanceMode", book.balanceMode.id)
            put("openingBalance", LedgerEngine.minorToDouble(book.openingBalanceMinor))
            put("accentKey", book.accentKey)
            put("dueFormulaFieldId", book.dueFormulaFieldId)
            put("budgetFieldId", book.budgetFieldId)
            put("actualFieldId", book.actualFieldId)
            put("reorderFieldId", book.reorderFieldId)
            put("categories", JSONArray(book.categories))
            put("fields", JSONArray().apply {
                book.fields.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("label", f.label)
                        put("type", f.type.id)
                        if (f.formulaExpr.isNotBlank()) put("formulaExpr", f.formulaExpr)
                        put("summaryMode", f.summaryMode.id)
                        put("isMoneyFormatted", f.isMoneyFormatted)
                        if (f.prefix.isNotBlank()) put("prefix", f.prefix)
                        if (f.suffix.isNotBlank()) put("suffix", f.suffix)
                        put("decimalPlaces", f.decimalPlaces)
                        put("showThousandsSeparator", f.showThousandsSeparator)
                        if (f.textAlign.isNotBlank()) put("textAlign", f.textAlign)
                        if (f.colorTone.isNotBlank()) put("colorTone", f.colorTone)
                        put("isBold", f.isBold)
                        put("highlightNegativeRed", f.highlightNegativeRed)
                        if (f.widthHintDp > 0) put("widthHintDp", f.widthHintDp)
                        put("required", f.required)
                        put("showInCard", f.showInCard)
                        if (f.selectOptions.isNotEmpty()) put("selectOptions", JSONArray(f.selectOptions))
                    })
                }
            })
        }
        return obj.toString()
    }

    private fun buildSystemPrompt(defaultYear: String): String = """
তুমি একটি বাংলা হিসাব খাতা ডিজাইনার। কেবল বৈধ JSON রিটার্ন করো (কোনো markdown fence নেই)।
Schema:
{"reply":"বাংলায় সংক্ষিপ্ত ব্যাখ্যা","ready":true,"book":{"title":"","subtitle":"","unitLabel":"৳","balanceMode":"none|money_flow|stock_flow","openingBalance":0,"accentKey":"teal|indigo|amber|emerald|sky|slate","categories":[""],"dueFormulaFieldId":"","budgetFieldId":"","actualFieldId":"","reorderFieldId":"","fields":[{"id":"ascii_snake","label":"বাংলা নাম","type":"text|date|number|money|income|expense|category|dropdown|boolean|phone|notes|student|teacher|staff|formula","formulaExpr":"","summaryMode":"none|sum|avg|count_true","isMoneyFormatted":true,"prefix":"","suffix":"","decimalPlaces":-1,"showThousandsSeparator":true,"textAlign":"start|center|end","colorTone":"green|red|teal|amber|indigo","isBold":false,"highlightNegativeRed":false,"widthHintDp":0,"required":false,"showInCard":true,"selectOptions":[]}]}}
নিয়ম:
- field.id ইউনিক ASCII snake_case।
- ফর্মুলা: কেবল +, -, *, /, %, (), {id}, min(a,b), max(a,b), abs(a), round(a)। (IF/SUM নিষিদ্ধ)
- ক্যাশবুক/আয়-ব্যয়: money_flow (income+, expense−)। স্টক: stock_flow।
- ফি/বাকি: none, due ফর্মুলা max(0,{fee}-{discount}-{paid}), dueFormulaFieldId সেট করো।
- যৌথ বিল/ওয়াইফাই/অগ্রিম-বকেয়া: none, fields এ prev_balance(আগের জের/অগ্রিম-বকেয়া), paid(জমা), share(নির্ধারিত ভাগ), new_balance formula "{prev_balance} + {paid} - {share}" (highlightNegativeRed:true, isBold:true)।
- ফরম্যাট: টাকা/ফর্মুলা ডানে, তারিখ/স্ট্যাটাস মাঝে, জমা সবুজ, খরচ/বাকি লাল, শতাংশ suffix:"%"।
- অপশন তালিকা থাকলে type:"dropdown" + selectOptions। মোবাইল হলে "phone", দীর্ঘ নোট হলে "notes" (showInCard:false)।
- স্কুলের হলে student/teacher/staff টাইপ ব্যবহার করো। বছর: "$defaultYear"।
""".trimIndent()

    internal fun parseAiResponse(
        rawText: String,
        usedModel: String,
        defaultAcademicYear: String,
        fallbackDraft: LedgerBook? = null
    ): LedgerAiTurnResult {
        val cleaned = stripJsonFences(rawText)
        val jsonStr = extractBalancedJsonObject(cleaned)
        if (jsonStr.isBlank()) {
            return LedgerAiTurnResult(
                replyBn = cleaned.ifBlank { "AI থেকে উত্তর বোঝা যায়নি। একটু পরিষ্কারভাবে আবার লিখে দেখুন।" },
                draftBook = fallbackDraft,
                warnings = listOf("সঠিক JSON ফরমেট পাওয়া যায়নি"),
                usedModel = usedModel
            )
        }
        val root = runCatching { JSONObject(jsonStr) }.getOrElse {
            return LedgerAiTurnResult(
                replyBn = cleaned.ifBlank { "AI উত্তরটি পার্স করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।" },
                draftBook = fallbackDraft,
                warnings = listOf("JSON পার্স করতে সমস্যা হয়েছে"),
                usedModel = usedModel
            )
        }

        val replyBn = root.optString("reply").trim().ifBlank {
            "আপনার চাহিদা অনুযায়ী হিসাব খাতাটি সাজিয়ে দেওয়া হয়েছে। নিচের প্রিভিউ দেখে নিন।"
        }
        val bookObj = root.optJSONObject("book") ?: return LedgerAiTurnResult(
            replyBn = replyBn,
            draftBook = fallbackDraft,
            usedModel = usedModel
        )

        val warnings = mutableListOf<String>()
        val title = bookObj.optString("title").trim().ifBlank { "AI তৈরি হিসাব-বই" }
        val subtitle = bookObj.optString("subtitle").trim()
        val unitLabel = bookObj.optString("unitLabel").trim().ifBlank { "৳" }.take(8)
        val balanceMode = LedgerBalanceMode.fromId(bookObj.optString("balanceMode"))
        val openingDouble = bookObj.optDouble("openingBalance", 0.0).takeIf { it.isFinite() } ?: 0.0
        val openingMinor = LedgerEngine.doubleToMinor(openingDouble)
        val accentRaw = bookObj.optString("accentKey").trim().lowercase()
        val accentKey = if (accentRaw in ALLOWED_ACCENTS) accentRaw else "teal"

        val categories = mutableListOf<String>()
        bookObj.optJSONArray("categories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.optString(i).trim()
                if (c.isNotBlank() && c !in categories) categories.add(c)
            }
        }

        val parsedFields = mutableListOf<LedgerFieldDef>()
        val usedIds = mutableSetOf<String>()
        val fieldsArr = bookObj.optJSONArray("fields")
        if (fieldsArr != null) {
            for (i in 0 until fieldsArr.length()) {
                val fObj = fieldsArr.optJSONObject(i) ?: continue
                val label = fObj.optString("label").trim()
                if (label.isBlank()) continue
                val rawId = fObj.optString("id").trim()
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "_")
                    .trim('_')
                    .ifBlank { "col_${i + 1}" }
                var fieldId = rawId
                var counter = 2
                while (fieldId in usedIds) {
                    fieldId = "${rawId}_$counter"
                    counter++
                }
                usedIds.add(fieldId)

                val type = LedgerFieldType.fromId(fObj.optString("type").trim().lowercase())
                val summaryMode = LedgerSummaryMode.fromId(fObj.optString("summaryMode").trim().lowercase())
                val selectOptions = mutableListOf<String>()
                fObj.optJSONArray("selectOptions")?.let { arr ->
                    for (j in 0 until arr.length()) {
                        val opt = arr.optString(j).trim()
                        if (opt.isNotBlank() && opt !in selectOptions) selectOptions.add(opt)
                    }
                }

                val alignRaw = fObj.optString("textAlign").trim().lowercase()
                val textAlign = if (alignRaw in ALLOWED_ALIGNS) alignRaw else ""
                val toneRaw = fObj.optString("colorTone").trim().lowercase()
                val colorTone = if (toneRaw in ALLOWED_TONES) toneRaw else ""
                val decimals = fObj.optInt("decimalPlaces", -1).coerceIn(-1, 2)
                val widthHint = fObj.optInt("widthHintDp", 0).let { if (it <= 0) 0 else it.coerceIn(72, 220) }

                parsedFields.add(
                    LedgerFieldDef(
                        id = fieldId,
                        label = label,
                        type = type,
                        formulaExpr = fObj.optString("formulaExpr").trim(),
                        summaryMode = summaryMode,
                        isMoneyFormatted = if (fObj.has("isMoneyFormatted")) fObj.optBoolean("isMoneyFormatted", type.isMoneyLike) else type.isMoneyLike,
                        suffix = fObj.optString("suffix").trim().take(8),
                        required = fObj.optBoolean("required", false),
                        hidden = false,
                        showInCard = fObj.optBoolean("showInCard", type != LedgerFieldType.NOTES),
                        selectOptions = selectOptions,
                        decimalPlaces = decimals,
                        showThousandsSeparator = fObj.optBoolean("showThousandsSeparator", true),
                        prefix = fObj.optString("prefix").trim().take(6),
                        textAlign = textAlign,
                        colorTone = colorTone,
                        isBold = fObj.optBoolean("isBold", type == LedgerFieldType.FORMULA),
                        highlightNegativeRed = fObj.optBoolean("highlightNegativeRed", false),
                        widthHintDp = widthHint
                    )
                )
            }
        }

        if (parsedFields.isEmpty()) {
            warnings.add("AI কোনো কলাম তৈরি করতে পারেনি, অনুগ্রহ করে একটু বিস্তারিত লিখুন।")
            return LedgerAiTurnResult(
                replyBn = replyBn,
                draftBook = fallbackDraft,
                warnings = warnings,
                usedModel = usedModel
            )
        }

        // প্রতিটি ফর্মুলা যাচাই করি; ভুল হলে ক্র্যাশ না করে সতর্কবার্তা দিই
        val validIds = parsedFields.map { it.id }.toSet()
        val validatedFields = parsedFields.map { f ->
            if (f.type == LedgerFieldType.FORMULA) {
                if (f.formulaExpr.isBlank()) {
                    warnings.add("'${f.label}' কলামে কোনো ফর্মুলা নেই।")
                    f
                } else {
                    val err = LedgerEngine.validateFormula(f.formulaExpr, validIds - f.id)
                    if (err != null) {
                        warnings.add("'${f.label}' ফর্মুলাটি নিরাপদভাবে বাদ দেওয়া হয়েছে ($err)।")
                        f.copy(formulaExpr = "")
                    } else {
                        f
                    }
                }
            } else f
        }

        val now = System.currentTimeMillis()
        val draft = LedgerBook(
            id = "bk_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            title = title,
            subtitle = subtitle,
            templateKind = LedgerTemplateKind.CUSTOM_BLANK,
            academicYear = defaultAcademicYear.ifBlank { "২০২৬" },
            unitLabel = unitLabel,
            openingBalanceMinor = openingMinor,
            balanceMode = balanceMode,
            dueFormulaFieldId = bookObj.optString("dueFormulaFieldId").trim(),
            budgetFieldId = bookObj.optString("budgetFieldId").trim(),
            actualFieldId = bookObj.optString("actualFieldId").trim(),
            reorderFieldId = bookObj.optString("reorderFieldId").trim(),
            accentKey = accentKey,
            categories = categories,
            fields = validatedFields,
            entries = emptyList(),
            createdAtMs = now,
            updatedAtMs = now
        )

        val synced = LedgerTemplates.syncAutoFieldRefs(draft)
        return LedgerAiTurnResult(
            replyBn = replyBn,
            draftBook = synced,
            warnings = warnings,
            usedModel = usedModel
        )
    }
}
