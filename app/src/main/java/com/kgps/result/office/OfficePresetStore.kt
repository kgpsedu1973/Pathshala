package com.kgps.result.office

import android.content.Context
import com.kgps.result.Settings
import com.kgps.result.SignatureHubStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Reusable quick-insert Presets library (`filesDir/office_docs_v1/presets.json`).
 * Saves frequently used blocks like School Name & Address, Head Teacher Name & Signature,
 * Memo/Date header, Subject line, or any custom saved block.
 */
object OfficePresetStore {
    private const val DIR_NAME = "office_docs_v1"
    private const val PRESETS_FILE = "presets.json"

    private fun storeFile(context: Context): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, PRESETS_FILE)
    }

    fun loadUserPresets(context: Context): List<OfficeQuickPreset> {
        val file = storeFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val blocksArr = o.optJSONArray("blocks") ?: JSONArray()
                    val blocks = buildList {
                        for (j in 0 until blocksArr.length()) {
                            blocksArr.optJSONObject(j)?.let { OfficeDocStore.blockFromJson(it)?.let(::add) }
                        }
                    }
                    if (blocks.isNotEmpty()) {
                        add(
                            OfficeQuickPreset(
                                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                                name = o.optString("name").ifBlank { "সংরক্ষিত প্রিসেট" },
                                category = o.optString("category").ifBlank { "কাস্টম" },
                                blocks = blocks
                            )
                        )
                    }
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveUserPreset(context: Context, name: String, category: String, blocks: List<OfficeBlock>): List<OfficeQuickPreset> {
        val cleanName = name.trim().ifBlank { "কাস্টম প্রিসেট" }
        val fresh = OfficeQuickPreset(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            category = category.ifBlank { "কাস্টম" },
            blocks = blocks
        )
        val next = listOf(fresh) + loadUserPresets(context)
        persist(context, next)
        return next
    }

    fun deleteUserPreset(context: Context, presetId: String): List<OfficeQuickPreset> {
        val next = loadUserPresets(context).filterNot { it.id == presetId }
        persist(context, next)
        return next
    }

    private fun persist(context: Context, list: List<OfficeQuickPreset>) {
        val arr = JSONArray()
        list.forEach { preset ->
            arr.put(
                JSONObject().apply {
                    put("id", preset.id)
                    put("name", preset.name)
                    put("category", preset.category)
                    val bArr = JSONArray()
                    preset.blocks.forEach { bArr.put(OfficeDocStore.blockToJson(it)) }
                    put("blocks", bArr)
                }
            )
        }
        runCatching { storeFile(context).writeText(arr.toString(), Charsets.UTF_8) }
    }

    /**
     * Generates live one-tap built-in presets pulled directly from the app's School Settings
     * and Signature Hub (head teacher name, title, signature PNG, school name & address, date).
     */
    fun buildSmartSchoolPresets(context: Context, settings: Settings): List<OfficeQuickPreset> {
        val hub = SignatureHubStore.loadHubPrefs(context)
        val schoolName = settings.school.ifBlank { "সরকারি প্রাথমিক বিদ্যালয়" }
        val schoolAddr = settings.schoolAddress.ifBlank { "উপজেলা, জেলা" }
        val headName = hub.headTeacherName.trim()
        val headTitle = hub.headTeacherTitle.ifBlank { "প্রধান শিক্ষক" }
        val dateStr = OfficeFormulaEngine.toBanglaDigits(
            SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())
        )
        val sigBmp = SignatureHubStore.loadHeadmasterSignatureBitmap(context)
        val sigBlocks = buildList {
            if (sigBmp != null) {
                val fn = OfficeDocStore.saveImageBitmap(
                    context = context,
                    bitmap = sigBmp,
                    prefix = "head_sig",
                    fixedFileName = "head_sig_preset.png"
                )
                if (fn != null) {
                    add(
                        OfficeBlock.ImageBlock(
                            id = "sig_${UUID.randomUUID().toString().take(8)}",
                            imageFileName = fn,
                            caption = "",
                            widthFraction = 0.28f,
                            align = OfficeAlign.RIGHT,
                            isSignature = true
                        )
                    )
                }
            }
            add(
                OfficeBlock.TextBlock(
                    id = "hs_${UUID.randomUUID().toString().take(8)}",
                    text = buildString {
                        if (headName.isNotEmpty()) append("$headName\n")
                        append("$headTitle\n$schoolName")
                    },
                    fontSizeSp = 11.5f,
                    bold = true,
                    align = OfficeAlign.RIGHT,
                    spaceAfterDp = 6f
                )
            )
        }

        return listOf(
            OfficeQuickPreset(
                id = "smart_school_header",
                name = "বিদ্যালয়ের নাম ও ঠিকানা",
                category = "বিদ্যালয়",
                blocks = listOf(
                    OfficeBlock.TextBlock(
                        id = "sh_${UUID.randomUUID().toString().take(8)}",
                        text = schoolName,
                        fontSizeSp = 18f,
                        bold = true,
                        stylePreset = OfficeTextStylePreset.TITLE,
                        align = OfficeAlign.CENTER,
                        spaceAfterDp = 2f
                    ),
                    OfficeBlock.TextBlock(
                        id = "sa_${UUID.randomUUID().toString().take(8)}",
                        text = schoolAddr,
                        fontSizeSp = 12f,
                        align = OfficeAlign.CENTER,
                        textColorInt = 0xFF334155.toInt(),
                        spaceAfterDp = 8f
                    )
                )
            ),
            OfficeQuickPreset(
                id = "smart_head_signature",
                name = if (sigBmp != null) "প্রধান শিক্ষকের নাম ও স্বাক্ষর (ছবিসহ)" else "প্রধান শিক্ষকের নাম ও পদবি",
                category = "স্বাক্ষর",
                blocks = sigBlocks
            ),
            OfficeQuickPreset(
                id = "smart_memo_date",
                name = "স্মারক নম্বর ও আজকের তারিখ",
                category = "চিঠি",
                blocks = listOf(
                    OfficeBlock.TextBlock(
                        id = "md_${UUID.randomUUID().toString().take(8)}",
                        text = "স্মারক নং-                              তারিখ: $dateStr খ্রি.",
                        fontSizeSp = 12f,
                        align = OfficeAlign.LEFT,
                        spaceAfterDp = 8f
                    )
                )
            ),
            OfficeQuickPreset(
                id = "smart_subject_line",
                name = "বিষয় লাইন (বক্সসহ)",
                category = "চিঠি",
                blocks = listOf(
                    OfficeBlock.TextBlock(
                        id = "sb_${UUID.randomUUID().toString().take(8)}",
                        text = "বিষয়: ................................................ প্রসঙ্গে।",
                        fontSizeSp = 12.5f,
                        bold = true,
                        paraShadingColorInt = 0xFFF1F5F9.toInt(),
                        paraBorder = OfficeBorderStyle.LEFT_ACCENT,
                        spaceAfterDp = 8f
                    )
                )
            ),
            OfficeQuickPreset(
                id = "smart_mail_merge_cert",
                name = "মেইল মার্জ প্রত্যয়ন ছক",
                category = "মেইল মার্জ",
                blocks = listOf(
                    OfficeBlock.TextBlock(
                        id = "mmt_${UUID.randomUUID().toString().take(8)}",
                        text = "প্রত্যয়ন পত্র",
                        fontSizeSp = 17f,
                        bold = true,
                        underline = true,
                        align = OfficeAlign.CENTER,
                        spaceAfterDp = 10f
                    ),
                    OfficeBlock.TextBlock(
                        id = "mmb_${UUID.randomUUID().toString().take(8)}",
                        text = "এই মর্মে প্রত্যয়ন করা যাচ্ছে যে, {{নাম}}, অভিভাবক: {{অভিভাবক}}, গ্রাম: {{গ্রাম}}, শ্রেণি: {{শ্রেণি}}, রোল নং: {{রোল}}, {{বিদ্যালয়}}-এর একজন নিয়মিত শিক্ষার্থী। আমি তার উজ্জ্বল ভবিষ্যৎ কামনা করি।",
                        fontSizeSp = 13f,
                        align = OfficeAlign.JUSTIFY,
                        lineSpacing = 1.6f,
                        spaceAfterDp = 16f
                    )
                )
            )
        )
    }

    /** Clones preset blocks with fresh UUIDs so repeated insertions remain independent. */
    fun cloneBlocksWithFreshIds(blocks: List<OfficeBlock>): List<OfficeBlock> = blocks.map { b ->
        val id = "${b.id.substringBefore('_').ifBlank { "b" }}_${UUID.randomUUID().toString().take(8)}"
        when (b) {
            is OfficeBlock.TextBlock -> b.copy(id = id)
            is OfficeBlock.TableBlock -> b.copy(
                id = id,
                rows = b.rows.map { r -> r.map { c -> c.copy(id = "c_${UUID.randomUUID().toString().take(8)}") } }
            )
            is OfficeBlock.ImageBlock -> b.copy(id = id)
            is OfficeBlock.ShapeBlock -> b.copy(id = id)
            is OfficeBlock.PageBreakBlock -> b.copy(id = id)
        }
    }
}
