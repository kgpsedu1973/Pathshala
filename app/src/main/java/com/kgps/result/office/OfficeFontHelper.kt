package com.kgps.result.office

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.kgps.result.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads the app's 17 bundled Bangla & English fonts for both live Compose editing
 * and crisp Android PdfDocument rendering.
 */
object OfficeFontHelper {
    private val typefaceCache = ConcurrentHashMap<String, Typeface>()
    private val composeFamilyCache = ConcurrentHashMap<String, FontFamily>()

    fun fontResId(fontId: String): Int = when (fontId) {
        "nikosh" -> R.font.nikosh
        "sutonny_mj" -> R.font.sutonny_mj
        "kalpurush" -> R.font.kalpurush
        "solaiman_lipi" -> R.font.solaiman_lipi
        "tiro_bangla" -> R.font.tiro_bangla
        "noto_sans" -> R.font.noto_sans_bengali
        "hind_siliguri" -> R.font.hind_siliguri
        "anek_bangla" -> R.font.anek_bangla
        "mina" -> R.font.mina
        "baloo_da_2" -> R.font.baloo_da_2
        "times_new_roman" -> R.font.times_new_roman
        "tinos" -> R.font.tinos
        "arimo" -> R.font.arimo
        "roboto" -> R.font.roboto
        "merriweather" -> R.font.merriweather
        "plus_jakarta_sans" -> R.font.plus_jakarta_sans
        else -> R.font.noto_serif_bengali
    }

    fun getComposeFontFamily(fontId: String, fallback: OfficeFontFamily = OfficeFontFamily.DEFAULT): FontFamily {
        if (fontId.isBlank() || fontId == "system") {
            return when (fallback) {
                OfficeFontFamily.SERIF -> FontFamily.Serif
                OfficeFontFamily.MONO -> FontFamily.Monospace
                OfficeFontFamily.SANS -> FontFamily.SansSerif
                OfficeFontFamily.DEFAULT -> FontFamily.Default
            }
        }
        return composeFamilyCache.getOrPut(fontId) {
            runCatching {
                FontFamily(Font(resId = fontResId(fontId), weight = FontWeight.Normal))
            }.getOrElse { FontFamily.Default }
        }
    }

    fun getTypeface(
        context: Context,
        fontId: String,
        bold: Boolean = false,
        italic: Boolean = false,
        fallback: OfficeFontFamily = OfficeFontFamily.DEFAULT
    ): Typeface {
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val key = "$fontId:$style:${fallback.name}"
        return typefaceCache.getOrPut(key) {
            val base = runCatching {
                if (fontId.isBlank() || fontId == "system") {
                    when (fallback) {
                        OfficeFontFamily.SERIF -> Typeface.SERIF
                        OfficeFontFamily.MONO -> Typeface.MONOSPACE
                        OfficeFontFamily.SANS -> Typeface.SANS_SERIF
                        OfficeFontFamily.DEFAULT -> Typeface.DEFAULT
                    }
                } else {
                    ResourcesCompat.getFont(context, fontResId(fontId)) ?: Typeface.DEFAULT
                }
            }.getOrElse { Typeface.DEFAULT }
            Typeface.create(base, style)
        }
    }
}
