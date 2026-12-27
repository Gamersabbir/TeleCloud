package com.sabbirtop111.sabbircloud.presentation.platform

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import java.io.File

/**
 * Reads the device media collections (all volumes) the way Google Photos
 * does: every image and video on the phone, newest first.
 */
class AndroidLocalMediaScanner(context: Context) : LocalMediaScanner {

    private val appContext = context.applicationContext

    override suspend fun loadMedia(): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<LocalMediaItem>()
        loadImages()?.let(items::addAll)
        loadVideos()?.let(items::addAll)
        items
            .sortedByDescending { it.dateTakenMs }
            .distinctBy { it.path }
            .take(MAX_ITEMS)
    }

    @Composable
    override fun MediaPage(item: LocalMediaItem, isActive: Boolean, modifier: Modifier) {
        when {
            !item.isVideo -> ZoomableAsyncImage(
                model = Uri.parse(item.id),
                contentDescription = item.name,
                modifier = modifier
            )

            isActive -> VideoPage(item, modifier)

            else -> AsyncImage(
                model = File(item.path),
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                modifier = modifier
            )
        }
    }

    @Composable
    private fun VideoPage(item: LocalMediaItem, modifier: Modifier) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val player = remember(item.id) {
            ExoPlayer.Builder(context).build().apply {
                val attributes = AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build()
                setAudioAttributes(attributes, true)
                setMediaItem(MediaItem.fromUri(Uri.parse(item.id)))
                prepare()
                playWhenReady = true
            }
        }
        DisposableEffect(player, lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) player.pause()
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                player.release()
            }
        }
        AndroidView(
            factory = { PlayerView(it) },
            update = { it.player = player },
            modifier = modifier
        )
    }

    private fun loadImages(): List<LocalMediaItem>? = try {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.SIZE
        )
        val result = mutableListOf<LocalMediaItem>()
        appContext.contentResolver.query(collection, projection, null, null, null)
            ?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val dataIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
                val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val takenIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val modifiedIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIndex)
                    val path = cursor.getString(dataIndex) ?: continue
                    val taken = cursor.getLong(takenIndex)
                    val modified = cursor.getLong(modifiedIndex) * 1000L
                    result += LocalMediaItem(
                        id = ContentUris.withAppendedId(collection, id).toString(),
                        path = path,
                        name = cursor.getString(nameIndex) ?: path.substringAfterLast('/'),
                        isVideo = false,
                        durationMs = null,
                        dateTakenMs = if (taken > 0L) taken else modified,
                        sizeBytes = cursor.getLong(sizeIndex)
                    )
                }
            }
        result
    } catch (e: SecurityException) {
        null
    } catch (e: Exception) {
        null
    }

    private fun loadVideos(): List<LocalMediaItem>? = try {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.SIZE,
            MediaStore.Video.VideoColumns.DURATION
        )
        val result = mutableListOf<LocalMediaItem>()
        appContext.contentResolver.query(collection, projection, null, null, null)
            ?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val dataIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
                val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val modifiedIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.VideoColumns.DURATION)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIndex)
                    val path = cursor.getString(dataIndex) ?: continue
                    val duration = cursor.getLong(durationIndex)
                    result += LocalMediaItem(
                        id = ContentUris.withAppendedId(collection, id).toString(),
                        path = path,
                        name = cursor.getString(nameIndex) ?: path.substringAfterLast('/'),
                        isVideo = true,
                        durationMs = duration.takeIf { it > 0L },
                        dateTakenMs = cursor.getLong(modifiedIndex) * 1000L,
                        sizeBytes = cursor.getLong(sizeIndex)
                    )
                }
            }
        result
    } catch (e: SecurityException) {
        null
    } catch (e: Exception) {
        null
    }

    override fun open(item: LocalMediaItem) {
        val uri = Uri.parse(item.id)
        val extension = item.name.substringAfterLast('.', "").lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
            ?: if (item.isVideo) "video/*" else "image/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            appContext.startActivity(intent)
        } catch (ignored: Exception) {
            // No viewer installed for this file.
        }
    }

    private companion object {
        const val MAX_ITEMS = 3000
    }
}
