package com.kgps.result.ui.screens.ledger

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import com.kgps.result.LedgerBalanceMode
import com.kgps.result.LedgerBook
import com.kgps.result.LedgerEngine
import com.kgps.result.LedgerFieldDef
import com.kgps.result.LedgerFieldType
import com.kgps.result.LedgerLocalStore
import com.kgps.result.ai.GeminiApiConfig
import com.kgps.result.ai.LedgerAiBuilder
import com.kgps.result.ai.LedgerAiChatMessage
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.HeroTealGradientColors
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private val AI_LEDGER_STARTERS = listOf(
    "পিকনিকের চাঁদা, ছাড়, জমা ও বাকি হিসাব",
    "দোকানের আয়-ব্যয়, ডিসকাউন্ট ও লাভ",
    "পরীক্ষার ডিউটি ও সম্মানী বিল শিট",
    "বই ও স্টক গ্রহণ-বিতরণ রেজিস্টার",
    "মাসিক ভাড়া, বিদ্যুৎ ও মোবাইল নম্বরসহ খাতা"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerAiChatDialog(
    defaultYear: String,
    onCreateBook: (LedgerBook) -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val isKeyReady = remember(ctx) {
        GeminiApiConfig.isConfigured(ctx) && GeminiApiConfig.hasSelectedModels(ctx)
    }

    val messages = remember { mutableStateListOf<LedgerAiChatMessage>() }
    var currentDraft by remember { mutableStateOf<LedgerBook?>(null) }
    var promptText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingPreviewPath by remember { mutableStateOf<String?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var copyNotice by remember { mutableStateOf<String?>(null) }

    val copyToClipboard: (String, String) -> Unit = { text, label ->
        if (text.isNotBlank()) {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText(label, text))
            copyNotice = "$label কপি হয়েছে"
        }
    }

    LaunchedEffect(copyNotice) {
        if (copyNotice != null) {
            delay(1800)
            copyNotice = null
        }
    }

    val attachUri: (Uri) -> Unit = { uri ->
        scope.launch {
            val bmp = LedgerAiBuilder.decodeAndPrepareBitmap(ctx, uri)
            if (bmp != null) {
                pendingBitmap = bmp
                pendingPreviewPath = LedgerAiBuilder.copyBitmapToCachePreview(ctx, bmp)
            }
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) attachUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null && file.exists()) {
            attachUri(Uri.fromFile(file))
        }
    }

    val sendPrompt: (String) -> Unit = { rawText ->
        val trimmed = rawText.trim()
        val bmp = pendingBitmap
        val previewPath = pendingPreviewPath
        if (!isLoading && (trimmed.isNotBlank() || bmp != null)) {
            val userMsg = LedgerAiChatMessage(
                isUser = true,
                text = trimmed.ifBlank { "এই ছবিটি দেখে হিসাব খাতার ফরমেট তৈরি করে দাও।" },
                imageUri = previewPath
            )
            val historySnapshot = messages.toList()
            messages.add(userMsg)
            promptText = ""
            pendingBitmap = null
            pendingPreviewPath = null
            isLoading = true

            scope.launch {
                runCatching {
                    LedgerAiBuilder.sendTurn(
                        context = ctx,
                        history = historySnapshot,
                        userPrompt = trimmed,
                        attachedBitmap = bmp,
                        currentDraft = currentDraft,
                        defaultAcademicYear = defaultYear
                    )
                }.onSuccess { result ->
                    if (result.draftBook != null) currentDraft = result.draftBook
                    messages.add(
                        LedgerAiChatMessage(
                            isUser = false,
                            text = result.replyBn,
                            draftBook = result.draftBook,
                            warnings = result.warnings,
                            usedModel = result.usedModel
                        )
                    )
                }.onFailure { err ->
                    messages.add(
                        LedgerAiChatMessage(
                            isUser = false,
                            text = err.localizedMessage ?: "অনুরোধ সম্পন্ন করা যায়নি। আবার চেষ্টা করুন।",
                            isError = true
                        )
                    )
                }
                isLoading = false
            }
        }
    }

    LaunchedEffect(messages.size, isLoading) {
        val totalItems = messages.size + if (isLoading) 1 else 0
        if (totalItems > 0) {
            runCatching { listState.animateScrollToItem((totalItems - 1).coerceAtLeast(0)) }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            if (dialogWindow != null) {
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                @Suppress("DEPRECATION")
                dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                dialogWindow.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f))
                .statusBarsPadding()
                .padding(top = 8.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = SlateBg,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .testTag("ledger_ai_chat_dialog")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    ) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(HeroTealGradientColors))
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "AI দিয়ে হিসাব খাতা বানান",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "লিখে বলুন বা খাতার ছবি দিন — কলাম ও সূত্র নিজেই সাজবে",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (messages.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    val transcript = messages.joinToString("\n\n") { m ->
                                        val who = if (m.isUser) "আমি" else if (m.isError) "ত্রুটি" else "AI"
                                        "$who:\n${m.text}"
                                    }
                                    copyToClipboard(transcript, "পুরো চ্যাট")
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_ai_copy_all_btn")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "পুরো চ্যাট কপি করুন", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = {
                                    messages.clear()
                                    currentDraft = null
                                    pendingBitmap = null
                                    pendingPreviewPath = null
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_ai_clear_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "চ্যাট পরিষ্কার করুন", tint = Color.White)
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("ledger_ai_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = Color.White)
                        }
                    }
                }

                // API Warning Banner
                if (!isKeyReady) {
                    Surface(
                        color = AmberBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(20.dp))
                            Text(
                                "Gemini API Key বা মডেল সেট করা নেই। আগে সেটিংস → Gemini AI ও মডেল থেকে সংযোগ চালু করুন।",
                                fontSize = 12.sp,
                                color = SlateText,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                // Chat Thread
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "কী ধরনের হিসাব খাতা লাগবে বলুন",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = TealDark
                                    )
                                    Text(
                                        "নিচের যেকোনো উদাহরণে ট্যাপ করুন, অথবা নিচে নিজের মতো লিখুন কিংবা খাতার/ছকের ছবি সংযুক্ত করুন। পরে চ্যাটেই যেকোনো কলাম বা ফরম্যাটিং বদলাতে পারবেন।",
                                        fontSize = 12.5.sp,
                                        color = SlateMuted,
                                        lineHeight = 18.sp
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AI_LEDGER_STARTERS.forEach { starter ->
                                            Surface(
                                                onClick = { sendPrompt(starter) },
                                                enabled = !isLoading && isKeyReady,
                                                color = TealSoft,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                ) {
                                                    Text(
                                                        starter,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = TealDark
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Surface(
                                        color = SlateBg,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                                            Text(
                                                "টিপস: হাতে লেখা খাতা, রসিদ বা Excel ছকের ছবি তুললে কলাম, একক ও সূত্র নিজেই ধরে নেবে।",
                                                fontSize = 11.5.sp,
                                                color = SlateMuted,
                                                lineHeight = 16.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(messages, key = { it.id }) { msg ->
                        if (msg.isUser) {
                            AiUserBubble(
                                msg = msg,
                                onCopy = { copyToClipboard(msg.text, "বার্তা") }
                            )
                        } else {
                            AiAssistantBubble(
                                msg = msg,
                                onCopy = { copyToClipboard(msg.text, if (msg.isError) "ত্রুটি বার্তা" else "উত্তর") }
                            )
                        }
                    }

                    if (isLoading) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TealPrimary)
                                    Text("খাতার কাঠামো ও ফরম্যাটিং সাজানো হচ্ছে…", fontSize = 12.5.sp, color = SlateMuted)
                                }
                            }
                        }
                    }
                }

                // Sticky Confirm CTA when a draft exists
                currentDraft?.let { draft ->
                    HorizontalDivider(color = SlateOutline.copy(alpha = 0.45f))
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    draft.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = SlateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${LedgerEngine.toBnDigits(draft.fields.size.toString())}টি কলাম · ${draft.unitLabel}",
                                    fontSize = 11.5.sp,
                                    color = SlateMuted
                                )
                            }
                            Button(
                                onClick = { onCreateBook(draft) },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("ledger_ai_create_book_btn")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("এই খাতা তৈরি করুন", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                // Composer
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val previewPath = pendingPreviewPath
                        if (previewPath != null) {
                            val bmp = remember(previewPath) { runCatching { BitmapFactory.decodeFile(previewPath) }.getOrNull() }
                            Surface(color = TealSoft, shape = RoundedCornerShape(14.dp)) {
                                Row(
                                    modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (bmp != null && !bmp.isRecycled) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "সংযুক্ত ছবি",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    Text(
                                        "ছবি সংযুক্ত — চাইলে নির্দেশনা লিখুন",
                                        fontSize = 12.sp,
                                        color = TealDark,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = { pendingBitmap = null; pendingPreviewPath = null },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "ছবি সরান", tint = TealDark, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    val tmp = LedgerLocalStore.createCameraReceiptTempFile(ctx)
                                    pendingCameraFile = tmp
                                    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", tmp)
                                    cameraLauncher.launch(uri)
                                },
                                enabled = !isLoading,
                                color = SlateSurfaceVariant,
                                shape = CircleShape,
                                modifier = Modifier.minimumInteractiveComponentSize().size(48.dp).testTag("ledger_ai_camera_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "ছবি তুলুন", tint = TealPrimary, modifier = Modifier.padding(12.dp))
                            }
                            Surface(
                                onClick = {
                                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !isLoading,
                                color = SlateSurfaceVariant,
                                shape = CircleShape,
                                modifier = Modifier.minimumInteractiveComponentSize().size(48.dp).testTag("ledger_ai_gallery_btn")
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "গ্যালারি থেকে ছবি", tint = TealPrimary, modifier = Modifier.padding(12.dp))
                            }
                            OutlinedTextField(
                                value = promptText,
                                onValueChange = { promptText = it },
                                placeholder = {
                                    Text(
                                        if (currentDraft == null) "কী হিসাব রাখতে চান…" else "কোনো পরিবর্তন বলুন…",
                                        fontSize = 13.sp
                                    )
                                },
                                maxLines = 3,
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = SlateSurfaceVariant,
                                    unfocusedContainerColor = SlateSurfaceVariant,
                                    focusedBorderColor = TealPrimary,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f).testTag("ledger_ai_prompt_input")
                            )
                            val canSend = !isLoading && isKeyReady && (promptText.isNotBlank() || pendingBitmap != null)
                            Surface(
                                onClick = { sendPrompt(promptText) },
                                enabled = canSend,
                                color = if (canSend) TealPrimary else SlateOutline,
                                shape = CircleShape,
                                modifier = Modifier.minimumInteractiveComponentSize().size(48.dp).testTag("ledger_ai_send_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "পাঠান", tint = Color.White, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                }
                    }

                    copyNotice?.let { notice ->
                        Surface(
                            color = TealDark.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 74.dp)
                        ) {
                            Text(
                                notice,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiUserBubble(
    msg: LedgerAiChatMessage,
    onCopy: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Surface(
            color = TealPrimary,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val path = msg.imageUri
                if (!path.isNullOrBlank()) {
                    val bmp = remember(path) { runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
                    if (bmp != null && !bmp.isRecycled) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "পাঠানো খাতার ছবি",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
                SelectionContainer {
                    Text(msg.text, color = Color.White, fontSize = 13.5.sp, lineHeight = 19.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        onClick = onCopy,
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "কপি করুন", tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("কপি", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiAssistantBubble(
    msg: LedgerAiChatMessage,
    onCopy: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Surface(
            color = if (msg.isError) RoseDanger.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            modifier = Modifier.fillMaxWidth(0.95f)
        ) {
            Column(modifier = Modifier.padding(start = 13.dp, end = 8.dp, top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        if (msg.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (msg.isError) RoseDanger else TealPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        if (msg.isError) "সমস্যা হয়েছে" else "হিসাব খাতা ডিজাইনার",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (msg.isError) RoseDanger else TealDark
                    )
                    if (msg.usedModel.isNotBlank() && !msg.isError) {
                        Surface(color = SlateBg, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                msg.usedModel,
                                fontSize = 10.sp,
                                color = SlateMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "কপি করুন",
                            tint = if (msg.isError) RoseDanger else SlateMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                SelectionContainer {
                    Text(
                        msg.text,
                        fontSize = 13.sp,
                        color = if (msg.isError) RoseDanger else SlateText,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(end = 5.dp)
                    )
                }
                msg.warnings.forEach { warn ->
                    Surface(color = AmberBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            warn,
                            fontSize = 11.sp,
                            color = AmberNotice,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        msg.draftBook?.let { draft ->
            AiDraftPreviewCard(draft)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiDraftPreviewCard(draft: LedgerBook) {
    val palette = ledgerAccentFor(draft.accentKey)
    val labelById = remember(draft.fields) { draft.fields.associate { it.id to it.label } }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(draft.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = SlateText)
                    if (draft.subtitle.isNotBlank()) {
                        Text(draft.subtitle, fontSize = 11.5.sp, color = SlateMuted)
                    }
                }
                Surface(color = palette.softBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        "একক: ${draft.unitLabel}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val modeTxt = when (draft.balanceMode) {
                    LedgerBalanceMode.MONEY_FLOW -> "চলমান জের (+জমা −খরচ)"
                    LedgerBalanceMode.STOCK_FLOW -> "চলমান স্টক (+গ্রহণ −বিতরণ)"
                    LedgerBalanceMode.NONE -> "সাধারণ সার্বজনীন হিসাব"
                }
                Surface(color = TealSoft, shape = RoundedCornerShape(999.dp)) {
                    Text(modeTxt, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = TealDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
                if (draft.openingBalanceMinor != 0L) {
                    Surface(color = SlateBg, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            "প্রারম্ভিক ${LedgerEngine.formatMoneyBn(draft.openingBalanceMinor, draft.unitLabel)}",
                            fontSize = 10.5.sp, color = SlateText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (draft.dueFormulaFieldId.isNotBlank()) {
                    Surface(color = AmberBg, shape = RoundedCornerShape(999.dp)) {
                        Text("বাকি ট্র্যাকিং চালু", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = AmberNotice, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                draft.fields.forEach { f ->
                    AiDraftFieldRow(f, labelById)
                }
            }

            if (draft.categories.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    draft.categories.take(8).forEach { cat ->
                        Surface(color = SlateBg, shape = RoundedCornerShape(999.dp)) {
                            Text(cat, fontSize = 10.5.sp, color = SlateMuted, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiDraftFieldRow(field: LedgerFieldDef, labelById: Map<String, String>) {
    val formulaReadable = remember(field.formulaExpr, labelById) {
        if (field.formulaExpr.isBlank()) ""
        else Regex("""\{([^}]+)\}""").replace(field.formulaExpr) { m ->
            labelById[m.groupValues[1].trim()] ?: m.groupValues[1]
        }
    }
    val fmtBadges = remember(field) {
        buildList {
            if (field.isBold) add("গাঢ়")
            when (field.colorTone) {
                "green" -> add("সবুজ")
                "red" -> add("লাল")
                "teal" -> add("টিল")
                "amber" -> add("অ্যাম্বার")
                "indigo" -> add("ইন্ডিগো")
            }
            if (field.highlightNegativeRed) add("ঋণাত্মক লাল")
            if (field.decimalPlaces in 0..2) add("${LedgerEngine.toBnDigits(field.decimalPlaces.toString())} দশমিক")
            if (field.prefix.isNotBlank()) add("আগে '${field.prefix}'")
            if (field.suffix.isNotBlank()) add("শেষে '${field.suffix}'")
            when (field.textAlign) {
                "center" -> add("মাঝে")
                "end" -> add("ডানে")
            }
        }
    }

    Surface(color = SlateBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    field.label,
                    fontSize = 12.5.sp,
                    fontWeight = if (field.isBold) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = when (field.colorTone) {
                        "green" -> EmeraldGrade
                        "red" -> RoseDanger
                        "teal" -> TealDark
                        "amber" -> AmberNotice
                        else -> SlateText
                    },
                    modifier = Modifier.weight(1f)
                )
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        field.type.labelBn,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = SlateMuted,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            if (formulaReadable.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Functions, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(13.dp))
                    Text(formulaReadable, fontSize = 11.sp, color = TealDark)
                }
            }
            if (field.selectOptions.isNotEmpty()) {
                Text(
                    "অপশন: ${field.selectOptions.joinToString(", ")}",
                    fontSize = 10.5.sp,
                    color = SlateMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (fmtBadges.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    fmtBadges.forEach { b ->
                        Surface(color = TealSoft.copy(alpha = 0.7f), shape = RoundedCornerShape(999.dp)) {
                            Text(b, fontSize = 9.5.sp, color = TealDark, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                        }
                    }
                }
            }
        }
    }
}
