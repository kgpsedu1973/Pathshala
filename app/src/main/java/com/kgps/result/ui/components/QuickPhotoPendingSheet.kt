package com.kgps.result.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.bn
import com.kgps.result.photo.PendingQuickPhoto
import com.kgps.result.photo.QuickStudentPhotoStore
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Clean 3-column queue grid displaying all unassigned captured photos persisted locally.
 */
@Composable
fun QuickPhotoPendingContent(
    pendingPhotos: List<PendingQuickPhoto>,
    isSavingGallery: Boolean,
    onBackToCamera: () -> Unit,
    onOpenPhoto: (index: Int) -> Unit,
    onDeletePhoto: (PendingQuickPhoto) -> Unit,
    onSaveAllToGallery: () -> Unit,
    onImportFromGallery: () -> Unit = {}
) {
    val unsavedCount = pendingPhotos.count { !it.savedToGallery }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header bar
        Surface(
            color = TealDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToCamera,
                    modifier = Modifier.testTag("quick_pending_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "ক্যামেরায় ফিরুন",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "অপেক্ষমাণ ছবি (${bn(pendingPhotos.size.toString())})",
                        color = Color.White,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "যেকোনো ছবিতে ট্যাপ করে শ্রেণি ও রোলে মেলান",
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        if (pendingPhotos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = TealSoft,
                        shape = CircleShape,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Text(
                        text = "কোনো অপেক্ষমাণ ছবি নেই",
                        color = SlateText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ক্যামেরায় 'পরে মেলাব' বা 'দ্রুত মোড' চালু করে ছবি তুললে এখানে জমা থাকবে।",
                        color = SlateMuted,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onBackToCamera,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quick_pending_empty_camera_btn")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ছবি তুলুন", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onImportFromGallery,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quick_pending_empty_gallery_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = TealDark, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("গ্যালারি", color = TealDark, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                itemsIndexed(pendingPhotos, key = { _, item -> item.id }) { idx, photo ->
                    PendingPhotoGridTile(
                        photo = photo,
                        index = idx,
                        onOpen = { onOpenPhoto(idx) },
                        onDelete = { onDeletePhoto(photo) }
                    )
                }
            }

            Surface(
                color = Color.White,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onBackToCamera,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quick_pending_camera_btn")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = TealDark, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ক্যামেরা", color = TealDark, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportFromGallery,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quick_pending_gallery_import_btn")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = TealDark, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("গ্যালারি", color = TealDark, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onSaveAllToGallery,
                        enabled = !isSavingGallery && unsavedCount > 0,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 48.dp)
                            .testTag("quick_pending_save_all_gallery_btn")
                    ) {
                        if (isSavingGallery) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (unsavedCount > 0) "সেভ (${bn(unsavedCount.toString())})"
                                else "সব সেভ আছে",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingPhotoGridTile(
    photo: PendingQuickPhoto,
    index: Int,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, key1 = photo.id) {
        value = withContext(Dispatchers.IO) {
            val bytes = QuickStudentPhotoStore.readPendingBytes(context, photo) ?: return@withContext null
            QuickStudentPhotoStore.decodeOrientedBitmap(bytes, maxSide = 320)
        }
    }
    val timeText = SimpleDateFormat("hh:mm a", Locale.US).format(Date(photo.capturedAtMs))

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SlateOutline),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.78f)
            .clickable { onOpen() }
            .testTag("quick_pending_tile_$index")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (thumb != null && !thumb!!.isRecycled) {
                Image(
                    bitmap = thumb!!.asImageBitmap(),
                    contentDescription = "অপেক্ষমাণ ছবি ${bn((index + 1).toString())}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFE7EEEE)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = TealPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                }
            }

            // Index badge
            Surface(
                color = Color(0xCC0D1B1E),
                shape = RoundedCornerShape(bottomEnd = 10.dp),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = bn((index + 1).toString()),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            // Delete icon (full 48.dp touch target!)
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .testTag("quick_pending_delete_$index")
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xB3000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "মুছুন",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Bottom time + gallery indicator
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color(0x99000000))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = bn(timeText),
                    color = Color.White,
                    fontSize = 10.sp,
                    maxLines = 1
                )
                if (photo.savedToGallery) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "গ্যালারিতে সেভ",
                        tint = EmeraldGrade,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
