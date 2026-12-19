package com.horivya.app.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Task photo (1.0.5) without a Room migration: one JPEG per task id in the app's
 * internal storage (filesDir/task_photos/<id>.jpg), downscaled on save. It survives
 * restarts, is never uploaded, and is NOT part of backups (no schema field).
 */
object TaskPhotoStore {
    private fun file(context: Context, taskId: Long): File =
        File(File(context.filesDir, "task_photos").apply { mkdirs() }, "$taskId.jpg")

    fun exists(context: Context, taskId: Long): Boolean = file(context, taskId).let { it.isFile && it.length() > 0 }

    suspend fun load(context: Context, taskId: Long): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { BitmapFactory.decodeFile(file(context, taskId).absolutePath) }.getOrNull()
    }

    suspend fun save(context: Context, taskId: Long, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: return@withContext false
            val scaled = downscale(bitmap, 1600)
            file(context, taskId).outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            true
        }.getOrDefault(false)
    }

    suspend fun delete(context: Context, taskId: Long) = withContext(Dispatchers.IO) {
        runCatching { file(context, taskId).delete() }
        Unit
    }

    internal fun downscale(bitmap: Bitmap, maxSide: Int): Bitmap {
        val side = maxOf(bitmap.width, bitmap.height)
        if (side <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / side
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * ratio).toInt().coerceAtLeast(1), (bitmap.height * ratio).toInt().coerceAtLeast(1), true)
    }
}

@Composable
fun TaskPhotoSection(taskId: Long, onError: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember(taskId) { mutableStateOf<Bitmap?>(null) }
    var version by remember(taskId) { mutableIntStateOf(0) }
    LaunchedEffect(taskId, version) { bitmap = TaskPhotoStore.load(context, taskId) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            if (TaskPhotoStore.save(context, taskId, uri)) version++ else onError()
        }
    }
    FieldRow(Icons.Outlined.Image) {
        Column {
            Text(stringResource(R.string.b105_photo_title), style = MaterialTheme.typography.titleSmall)
            bitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = stringResource(R.string.b105_photo_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).padding(top = 8.dp)
                        .clip(MaterialTheme.shapes.medium),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { picker.launch("image/*") }) {
                    Text(stringResource(if (bitmap == null) R.string.b105_photo_add else R.string.b105_photo_change))
                }
                if (bitmap != null) {
                    TextButton(onClick = { scope.launch { TaskPhotoStore.delete(context, taskId); version++ } }) {
                        Text(stringResource(R.string.b105_photo_delete))
                    }
                }
            }
            Text(
                stringResource(R.string.b105_photo_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
