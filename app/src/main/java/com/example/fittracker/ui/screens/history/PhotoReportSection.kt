package com.example.fittracker.ui.screens.history

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.fittracker.data.model.WorkoutPhoto
import com.example.fittracker.media.PhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.res.stringResource
import com.example.fittracker.R

/**
 * Фотоотчёт тренировки: снимок камерой или выбор фото в системном окне выбора.
 * Системный выбор (Photo Picker) показывает только то, что пользователь сам отметил,
 * поэтому разрешение на доступ ко всей галерее не требуется.
 */
@Composable
fun PhotoReportSection(
    photos: List<WorkoutPhoto>,
    onPhotoFile: (File) -> Unit,
    onPhotoUri: (Uri) -> Unit,
    onDelete: (WorkoutPhoto) -> Unit
) {
    val context = LocalContext.current
    // Путь файла для камеры хранится в saveable-состоянии: переживает поворот экрана.
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    var viewing by remember { mutableStateOf<WorkoutPhoto?>(null) }
    var deleting by remember { mutableStateOf<WorkoutPhoto?>(null) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val path = pendingPath ?: return@rememberLauncherForActivityResult
        pendingPath = null
        if (saved) onPhotoFile(File(path)) else File(path).delete()
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhotoUri(uri)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.photo_report_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val file = PhotoStorage.newPhotoFile(context)
                    pendingPath = file.absolutePath
                    takePicture.launch(PhotoStorage.uriFor(context, file))
                }) {
                    Icon(Icons.Filled.AddAPhoto, contentDescription = null)
                    Text(stringResource(R.string.photo_take), modifier = Modifier.padding(start = 8.dp))
                }
                OutlinedButton(onClick = {
                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Text(stringResource(R.string.photo_pick), modifier = Modifier.padding(start = 8.dp))
                }
            }
            if (photos.isEmpty()) {
                Text(stringResource(R.string.photo_empty), style = MaterialTheme.typography.bodySmall)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(photos, key = { it.id }) { photo ->
                        Box {
                            PhotoImage(
                                path = photo.filePath,
                                maxSize = 256,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewing = photo }
                            )
                            IconButton(
                                onClick = { deleting = photo },
                                modifier = Modifier.align(Alignment.TopEnd).size(28.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.photo_delete_cd))
                            }
                        }
                    }
                }
            }
        }
    }

    viewing?.let { photo ->
        AlertDialog(
            onDismissRequest = { viewing = null },
            text = { PhotoImage(path = photo.filePath, maxSize = 1280, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { viewing = null }) { Text(stringResource(R.string.action_close)) } }
        )
    }
    deleting?.let { photo ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.photo_delete_title)) },
            confirmButton = {
                TextButton(onClick = { onDelete(photo); deleting = null }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

/** Фото из файла: декодируется уменьшенная копия вне главного потока. */
@Composable
private fun PhotoImage(
    path: String,
    maxSize: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path, maxSize) {
        value = withContext(Dispatchers.IO) { PhotoStorage.loadBitmap(path, maxSize) }
    }
    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded.asImageBitmap(),
            contentDescription = stringResource(R.string.photo_cd),
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.size(96.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.loading_placeholder))
        }
    }
}
