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
            }
        }

        val friendly = lastError?.let {
            it.message?.takeIf { m -> m.isNotBlank() } ?: it.localizedMessage
        }.orEmpty()
        throw IllegalStateException(
            friendly.ifBlank { "AI থেকে উত্তর পাওয়া যায়নি। ইন্টারনেট সংযোগ ও API Key যাচাই করে আবার চেষ্টা করুন।" }
        )
    }

    private fun buildChatPayload(
        history: List<LedgerAiChatMessage>,
        userPrompt: String,
        imageBase64: String?,
        currentDraft: LedgerBook?,
        defaultAcademicYear: String
    ): JSONObject {
        val systemInstruction = buildSystemPrompt(defaultAcademicYear)
        val contents = JSONArray()

        // সাম্প্রতিক ৬টি টার্ন পাঠাই যাতে প্রসঙ্গ বজায় থাকে কিন্তু টোকেন অতিরিক্ত না হয়
        history.filter { !it.isError }.takeLast(6).forEach { msg ->
            val role = if (msg.isUser) "user" else "model"
            val textBody = if (msg.isUser) {
                val imgHint = if (!msg.imageUri.isNullOrBlank()) "[ব্যবহারকারী একটি খাতার/ছকের ছবি সংযুক্ত করেছিলেন]\n" else ""
                imgHint + msg.text.ifBlank { "এই ছবিটি দেখে হিসাব খাতা সাজিয়ে দাও।" }
            } else {
                val draftHint = msg.draftBook?.let { "\n[সর্বশেষ খসড়া: ${it.title}]" }.orEmpty()
                msg.text + draftHint
            }
            contents.put(
                JSONObject().apply {
                    put("role", role)
                    put("parts", JSONArray().put(JSONObject().put("text", textBody)))
                }
            )
        }

        // বর্তমান ইউজার মেসেজ + চলমান খসড়া JSON (থাকলে) + ছবি (থাকলে)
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
        val promptBuilder = StringBuilder()
        if (currentDraft != null) {
            promptBuilder.appendLine("বর্তমান খসড়া হিসাব খাতা (JSON) — ব্যবহারকারী কোনো পরিবর্তন চাইলে এই খসড়াটিই আপডেট করে সম্পূর্ণ নতুন `book` রিটার্ন করো:")
            promptBuilder.appendLine(serializeBookForPrompt(currentDraft))
            promptBuilder.appendLine()
        }
        if (imageBase64 != null) {
            promptBuilder.appendLine("নির্দেশনা: সংযুক্ত ছবিটি (খাতার পাতা, ছক, রসিদ, Excel স্ক্রিনশট বা রেজিস্টার) ভালোভাবে বিশ্লেষণ করো। ছবির প্রতিটি কলামের নাম, ধরন, একক, ফরম্যাটিং (টাকা/শতাংশ/দশমিক/গাঢ়/রঙ/অ্যালাইনমেন্ট), সম্ভাব্য ফর্মুলা (যেমন পরিমাণ×দর, আগের জের+জমা−ভাগ, বরাদ্দ−খরচ), এবং ক্যাটাগরি/ড্রপডাউন অপশন শনাক্ত করে সম্পূর্ণ হিসাব খাতা ডিজাইন করো। ছবির আসল ডেটা/মান কপি করবে না, কেবল ফরমেট তৈরি করবে।")
        }
        val cleanedUserPrompt = userPrompt.trim().ifBlank {
            if (imageBase64 != null) "এই ছবিটির মতো একটি হিসাব খাতার ফরমেট তৈরি করে দাও।" else "আমার জন্য একটি সহজ ও কার্যকর হিসাব খাতা সাজিয়ে দাও।"
        }
        promptBuilder.append("ব্যবহারকারীর অনুরোধ: ").append(cleanedUserPrompt)
        currentParts.put(JSONObject().put("text", promptBuilder.toString()))

        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", currentParts)
            }
        )

        return JSONObject().apply {
            put("system_instruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            })
            put("contents", contents)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.2)
                put("maxOutputTokens", 4096)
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
তুমি বাংলাদেশের একটি স্কুল ও সাধারণ হিসাব ব্যবস্থাপনা অ্যাপের "হিসাব খাতা ডিজাইনার"।
তোমার কাজ হলো ব্যবহারকারীর বাংলা (বা ইংরেজি) বর্ণনা এবং/অথবা সংযুক্ত ছবি (হাতে লেখা খাতা, ছক, Excel স্ক্রিনশট, রসিদ, রেজিস্টার) বুঝে অ্যাপের ইউনিভার্সাল হিসাব খাতা ইঞ্জিনের জন্য একটি কার্যকর, সহজ ও সুন্দর ফরমেট তৈরি বা সংশোধন করা।

অবশ্যই শুধুমাত্র বৈধ JSON রিটার্ন করবে (কোনো markdown fence বা বাড়তি টেক্সট নয়):
{
  "reply": "বাংলায় সংক্ষিপ্ত ও বন্ধুত্বপূর্ণ ব্যাখ্যা (কী কী কলাম, হিসাব ও ফরম্যাটিং রাখা হয়েছে; কোনো সীমাবদ্ধতা থাকলে সহজ ভাষায় বলো)",
  "ready": true,
  "book": {
    "title": "সংক্ষিপ্ত বাংলা শিরোনাম",
    "subtitle": "১ লাইনের সংক্ষিপ্ত বিবরণ",
    "unitLabel": "৳",
    "balanceMode": "none | money_flow | stock_flow",
    "openingBalance": 0,
    "accentKey": "teal | indigo | amber | emerald | sky | slate",
    "categories": ["খাত ১", "খাত ২"],
    "dueFormulaFieldId": "বাকি ফর্মুলা কলামের id (থাকলে, নতুবা খালি)",
    "budgetFieldId": "বাজেট কলামের id (থাকলে, নতুবা খালি)",
    "actualFieldId": "প্রকৃত খরচ কলামের id (থাকলে, নতুবা খালি)",
    "reorderFieldId": "স্টক সতর্কতা সীমা কলামের id (থাকলে, নতুবা খালি)",
    "fields": [
      {
        "id": "lowercase_ascii_snake_case",
        "label": "বাংলা কলাম নাম",
        "type": "text | date | number | money | income | expense | category | dropdown | boolean | phone | notes | student | teacher | staff | formula",
        "formulaExpr": "কেবল type=formula হলে; যেমন {qty} * {rate} বা max(0, {total_fee} - {discount} - {paid})",
        "summaryMode": "none | sum | avg | count_true",
        "isMoneyFormatted": true,
        "prefix": "",
        "suffix": "",
        "decimalPlaces": -1,
        "showThousandsSeparator": true,
        "textAlign": "start | center | end",
        "colorTone": "green | red | teal | amber | indigo",
        "isBold": false,
        "highlightNegativeRed": false,
        "widthHintDp": 0,
        "required": false,
        "showInCard": true,
        "selectOptions": ["কেবল type=dropdown হলে অপশন তালিকা"]
      }
    ]
  }
}

গুরুত্বপূর্ণ নিয়মাবলি:
1. প্রতিটি field.id অবশ্যই ইউনিক, ছোট ইংরেজি অক্ষর/সংখ্যা/underscore (যেমন: date, particulars, qty, rate, total, paid, due, status, mobile, notes)।
2. অনুমোদিত ফর্মুলা অপারেটর: +, -, *, /, %, (), {field_id}, min(a,b), max(a,b), abs(a), round(a)। কখনো অন্য কোনো ফাংশন (যেমন IF, SUM, AVG) লিখবে না।
3. `income` কলাম চলমান জেরে যোগ হয় (+) এবং `expense` বিয়োগ হয় (−)। স্টক রেজিস্টার হলে `balanceMode = "stock_flow"` ও `unitLabel` (যেমন "টি", "কেজি", "প্যাকেট") দাও। ক্যাশবুক/দোকান/আয়-ব্যয় হলে `balanceMode = "money_flow"` দাও।
4. ফি/চাঁদা/বাকি হিসাবে সাধারণত `balanceMode = "none"`, জমা কলাম `income`, এবং বাকি কলাম `formula` (`max(0, {fee} - {discount} - {paid})`) করে `dueFormulaFieldId` সেট করো।
5. ফরম্যাটিং স্মার্টলি দাও:
   - টাকা/আয়/ব্যয়/ফর্মুলা মোট: `textAlign: "end"`, `showThousandsSeparator: true`
   - জমা/আয় কলাম: `colorTone: "green"`; খরচ/বাকি: `colorTone: "red"` বা `highlightNegativeRed: true`
   - নিট মোট/বাকি/চলমান ফলাফল: `isBold: true`
   - শতাংশ কলাম: `isMoneyFormatted: false`, `suffix: "%"`, `decimalPlaces: 1` (বা 0), `textAlign: "end"`
   - তারিখ বা হ্যাঁ/না/স্ট্যাটাস: `textAlign: "center"`
   - ব্যবহারকারীর যেকোনো বিশেষ অপশন তালিকা (যেমন: পেমেন্ট পদ্ধতি: নগদ/বিকাশ/নগদ/ব্যাংক, অবস্থা: পরিশোধিত/আংশিক/বাকি, গ্রেড/মান) থাকলে `type: "dropdown"` ও `selectOptions` ব্যবহার করো।
   - ফোন/মোবাইল নম্বর থাকলে `type: "phone"` দাও (অ্যাপে ১-ট্যাপে কল/SMS হবে)।
   - দীর্ঘ বিবরণ/মন্তব্য থাকলে `type: "notes"` ও `showInCard: false` দাও।
6. স্কুলের শিক্ষার্থী হলে `student`, শিক্ষক হলে `teacher`, কর্মচারী/দপ্তরি হলে `staff` টাইপ ব্যবহার করো।
7. যদি ব্যবহারকারীর অনুরোধ অস্পষ্ট হয় বা খাতাটি কেবল পরামর্শমূলক হয়, তবুও একটি সেরা প্রাথমিক `book` খসড়া দিতে পারো অথবা প্রশ্ন করে `ready: false` ও `book: null` দিতে পারো। সাধারণভাবে খাতা ডিজাইনের অনুরোধ বা ছবি দিলে সরাসরি সম্পূর্ণ `book` দাও।
8. শিক্ষাবর্ষ ডিফল্ট: "$defaultYear"।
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
