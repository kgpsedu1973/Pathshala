package com.kgps.result.office

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.kgps.result.SavedTemplate
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Offline atomic JSON persistence for unified Office Studio documents (`filesDir/office_docs_v1/`).
 * JSON encoding lives in [OfficeDocJsonCodec] and built-in starters in [OfficeDocStarters]
 * so every file stays small and easy to maintain.
 */
object OfficeDocStore {
    private const val DIR_NAME = "office_docs_v1"
    private const val MEDIA_DIR = "media"
    private const val VERSIONS_DIR = "versions"
    private const val FILE_NAME = "documents.json"
    private const val FOLDERS_FILE = "folders.json"
    private const val RECOVERY_FILE = "draft_recovery.json"
    private const val MAX_DOCS = 100
    private const val MAX_VERSIONS_PER_DOC = 10

    private fun rootDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun mediaDir(context: Context): File =
        File(rootDir(context), MEDIA_DIR).apply { if (!exists()) mkdirs() }

    private fun versionsDir(context: Context): File =
        File(rootDir(context), VERSIONS_DIR).apply { if (!exists()) mkdirs() }

    private fun storeFile(context: Context): File = File(rootDir(context), FILE_NAME)

    // ---- Documents CRUD ----

    fun loadAll(context: Context): List<OfficeDocument> {
        val file = storeFile(context)
        if (!file.exists()) {
            val starters = listOf(createBudgetFormulaStarter())
            saveAll(context, starters)
            return starters
        }
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(docFromJson(it)) }
                }
            }.sortedByDescending { it.updatedAtMs }
        }.getOrElse { emptyList() }
    }

    fun saveAll(context: Context, docs: List<OfficeDocument>) {
        val arr = JSONArray()
        docs.sortedByDescending { it.updatedAtMs }.take(MAX_DOCS).forEach { arr.put(docToJson(it)) }
        atomicWriteText(storeFile(context), arr.toString())
    }

    fun upsert(context: Context, doc: OfficeDocument): List<OfficeDocument> {
        val now = System.currentTimeMillis()
        val updated = doc.copy(updatedAtMs = now, lastOpenedAtMs = now)
        val current = loadAll(context).toMutableList()
        val idx = current.indexOfFirst { it.id == updated.id }
        if (idx >= 0) current[idx] = updated else current.add(0, updated)
        val sorted = current.sortedByDescending { it.updatedAtMs }
        saveAll(context, sorted)
        return sorted
    }

    fun delete(context: Context, docId: String): List<OfficeDocument> {
        val next = loadAll(context).filterNot { it.id == docId }
        saveAll(context, next)
        runCatching { File(versionsDir(context), "$docId.json").delete() }
        return next
    }

    fun duplicate(context: Context, doc: OfficeDocument): Pair<OfficeDocument, List<OfficeDocument>> {
        val now = System.currentTimeMillis()
        val copy = doc.copy(
            id = UUID.randomUUID().toString(),
            title = "${doc.title} (কপি)",
            updatedAtMs = now,
            lastOpenedAtMs = now
        )
        return copy to upsert(context, copy)
    }

    // ---- Folders ----

    fun loadFolders(context: Context): List<String> {
        val file = File(rootDir(context), FOLDERS_FILE)
        if (!file.exists()) return listOf("অফিসিয়াল নথি", "হিসাব ও বাজেট", "নোটিশ ও চিঠি")
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                }
            }.distinct()
        }.getOrElse { emptyList() }
    }

    fun addFolder(context: Context, name: String): List<String> {
        val clean = name.trim()
        if (clean.isEmpty()) return loadFolders(context)
        val next = (loadFolders(context) + clean).distinct()
        val arr = JSONArray().apply { next.forEach { put(it) } }
        atomicWriteText(File(rootDir(context), FOLDERS_FILE), arr.toString())
        return next
    }

    // ---- Crash Recovery Draft ----

    fun saveRecoveryDraft(context: Context, doc: OfficeDocument) {
        atomicWriteText(File(rootDir(context), RECOVERY_FILE), docToJson(doc).toString())
    }

    fun loadRecoveryDraft(context: Context): OfficeDocument? {
        val file = File(rootDir(context), RECOVERY_FILE)
        if (!file.exists()) return null
        return runCatching { docFromJson(JSONObject(file.readText(Charsets.UTF_8))) }.getOrNull()
    }

    fun clearRecoveryDraft(context: Context) {
        runCatching { File(rootDir(context), RECOVERY_FILE).delete() }
    }

    // ---- Version History ----

    fun saveVersionSnapshot(context: Context, doc: OfficeDocument, label: String = "ম্যানুয়াল সেভ"): List<OfficeDocVersion> {
        val file = File(versionsDir(context), "${doc.id}.json")
        val existing = loadVersions(context, doc.id).toMutableList()
        existing.add(
            0,
            OfficeDocVersion(
                id = UUID.randomUUID().toString(),
                savedAtMs = System.currentTimeMillis(),
                label = label,
                docJson = docToJson(doc).toString()
            )
        )
        val trimmed = existing.take(MAX_VERSIONS_PER_DOC)
        val arr = JSONArray()
        trimmed.forEach { v ->
            arr.put(
                JSONObject().apply {
                    put("id", v.id)
                    put("savedAtMs", v.savedAtMs)
                    put("label", v.label)
                    put("docJson", v.docJson)
                }
            )
        }
        atomicWriteText(file, arr.toString())
        return trimmed
    }

    fun loadVersions(context: Context, docId: String): List<OfficeDocVersion> {
        val file = File(versionsDir(context), "$docId.json")
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val raw = o.optString("docJson")
                    if (raw.isNotBlank()) {
                        add(
                            OfficeDocVersion(
                                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                                savedAtMs = o.optLong("savedAtMs"),
                                label = o.optString("label").ifBlank { "সংস্করণ" },
                                docJson = raw
                            )
                        )
                    }
                }
            }.sortedByDescending { it.savedAtMs }
        }.getOrElse { emptyList() }
    }

    fun restoreVersion(version: OfficeDocVersion): OfficeDocument? =
        runCatching { docFromJson(JSONObject(version.docJson)) }.getOrNull()

    // ---- Media Storage (Images & Signatures) ----

    fun saveImageBitmap(
        context: Context,
        bitmap: Bitmap,
        prefix: String = "img",
        fixedFileName: String? = null
    ): String? = runCatching {
        val maxSide = 1280
        val w = bitmap.width
        val h = bitmap.height
        val scaled = if (w > maxSide || h > maxSide) {
            val ratio = minOf(maxSide.toFloat() / w, maxSide.toFloat() / h)
            Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
        } else bitmap
        val fileName = fixedFileName ?: "${prefix}_${UUID.randomUUID().toString().take(8)}.png"
        FileOutputStream(File(mediaDir(context), fileName)).use { fos ->
            scaled.compress(Bitmap.CompressFormat.PNG, 92, fos)
        }
        fileName
    }.getOrNull()

    fun saveImageFromUri(context: Context, uri: Uri): String? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        saveImageBitmap(context, bmp, prefix = "photo")
    }.getOrNull()

    fun loadImageBitmap(context: Context, fileName: String): Bitmap? {
        if (fileName.isBlank()) return null
        val file = File(mediaDir(context), fileName)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    // ---- Delegated Starters & Codec (preserves existing API cleanly) ----

    fun createBlankDocument(folderName: String = ""): OfficeDocument = OfficeDocStarters.createBlankDocument(folderName)
    fun createBudgetFormulaStarter(): OfficeDocument = OfficeDocStarters.createBudgetFormulaStarter()
    fun createNoticeStarter(): OfficeDocument = OfficeDocStarters.createNoticeStarter()
    fun importFromSavedTemplate(tpl: SavedTemplate): OfficeDocument = OfficeDocStarters.importFromSavedTemplate(tpl)

    fun blockToJson(block: OfficeBlock): JSONObject = OfficeDocJsonCodec.blockToJson(block)
    fun blockFromJson(b: JSONObject): OfficeBlock? = OfficeDocJsonCodec.blockFromJson(b)
    fun docToJson(doc: OfficeDocument): JSONObject = OfficeDocJsonCodec.docToJson(doc)
    fun docFromJson(obj: JSONObject): OfficeDocument = OfficeDocJsonCodec.docFromJson(obj)

    private fun atomicWriteText(file: File, text: String) {
        val tmp = File(file.parentFile, "${file.name}.tmp")
        runCatching {
            tmp.writeText(text, Charsets.UTF_8)
            if (file.exists()) file.delete()
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        }
    }
}
