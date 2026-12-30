package com.kgps.result.office

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.Closeable
import java.io.File

/**
 * Lightweight, low-RAM built-in PDF Reader backed by Android's `PdfRenderer`.
 * Zero extra dependencies; renders only one requested page at a time capped to [maxWidthPx].
 */
class OfficePdfReader private constructor(
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer
) : Closeable {

    val pageCount: Int get() = renderer.pageCount

    @Synchronized
    fun renderPage(index: Int, maxWidthPx: Int = 1280): Bitmap? {
        if (index !in 0 until renderer.pageCount) return null
        return runCatching {
            renderer.openPage(index).use { page ->
                val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.6f, 2.5f)
                val w = (page.width * scale).toInt().coerceAtLeast(1)
                val h = (page.height * scale).toInt().coerceAtLeast(1)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        }.getOrNull()
    }

    @Synchronized
    override fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }

    companion object {
        fun openFile(file: File): Result<OfficePdfReader> = runCatching {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            OfficePdfReader(pfd, PdfRenderer(pfd))
        }

        fun openUri(context: Context, uri: Uri): Result<OfficePdfReader> = runCatching {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: error("PDF ফাইল খোলা যায়নি")
            OfficePdfReader(pfd, PdfRenderer(pfd))
        }
    }
}
