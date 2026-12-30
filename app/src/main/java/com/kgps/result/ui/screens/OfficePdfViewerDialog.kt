package com.kgps.result.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.office.OfficeFormulaEngine
import com.kgps.result.office.OfficePdfReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Built-in full-screen PDF Reader dialog using Android's `PdfRenderer`.
 * Renders only the active page for low-RAM safety with pinch & button zoom.
 */
@Composable
fun OfficePdfViewerDialog(
    title: String,
    pdfFile: File? = null,
    pdfUri: Uri? = null,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var reader by remember { mutableStateOf<OfficePdfReader?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var rendering by remember { mutableStateOf(true) }

    LaunchedEffect(pdfFile, pdfUri) {
        rendering = true
        loadError = null
        val opened = withContext(Dispatchers.IO) {
            when {
                pdfFile != null -> OfficePdfReader.openFile(pdfFile)
                pdfUri != null -> OfficePdfReader.openUri(ctx, pdfUri)
                else -> Result.failure(IllegalArgumentException("PDF উৎস পাওয়া যায়নি"))
            }
        }
        opened.onSuccess { reader = it }
            .onFailure { loadError = it.message ?: "PDF পড়া যায়নি"; rendering = false }
    }

    LaunchedEffect(reader, pageIndex) {
        val r = reader ?: return@LaunchedEffect
        rendering = true
        pageBitmap = withContext(Dispatchers.IO) { r.renderPage(pageIndex, maxWidthPx = 1280) }
        rendering = false
    }

    DisposableEffect(Unit) {
        onDispose {
            reader?.close()
            reader = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFF1F2937))) {
            Surface(color = MobiTopBarBg, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val total = reader?.pageCount ?: 0
                        if (total > 0) {
                            Text(
                                "পৃষ্ঠা ${OfficeFormulaEngine.toBanglaDigits((pageIndex + 1).toString())} / ${OfficeFormulaEngine.toBanglaDigits(total.toString())}",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.7f) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "জুম-", tint = Color.White)
                    }
                    IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(3.0f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "জুম+", tint = Color.White)
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, scaleChange, _ ->
                            if (scaleChange != 1f) zoom = (zoom * scaleChange).coerceIn(0.7f, 3.0f)
                        }
                    }
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                when {
                    loadError != null -> Text(loadError!!, color = Color(0xFFFCA5A5), fontSize = 14.sp)
                    rendering && pageBitmap == null -> CircularProgressIndicator(color = Color.White)
                    pageBitmap != null -> {
                        val widthDp = (360f * zoom).dp
                        Surface(color = Color.White, shadowElevation = 8.dp) {
                            Image(
                                bitmap = pageBitmap!!.asImageBitmap(),
                                contentDescription = "PDF পৃষ্ঠা ${pageIndex + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.width(widthDp)
                            )
                        }
                    }
                }
            }

            val total = reader?.pageCount ?: 0
            if (total > 1) {
                Surface(color = MobiTopBarBg, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        IconButton(enabled = pageIndex > 0, onClick = { pageIndex-- }) {
                            Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "আগের পৃষ্ঠা", tint = if (pageIndex > 0) Color.White else Color.Gray)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "${OfficeFormulaEngine.toBanglaDigits((pageIndex + 1).toString())} / ${OfficeFormulaEngine.toBanglaDigits(total.toString())}  ·  ${(zoom * 100).toInt()}%",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.width(12.dp))
                        IconButton(enabled = pageIndex < total - 1, onClick = { pageIndex++ }) {
                            Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "পরের পৃষ্ঠা", tint = if (pageIndex < total - 1) Color.White else Color.Gray)
                        }
                    }
                }
            }
            Spacer(Modifier.height(0.dp))
        }
    }
}
