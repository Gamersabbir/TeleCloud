package com.sabbirtop111.sabbircloud.core.media

import android.graphics.BitmapFactory
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class MlKitPhotoTextRecognizer : PhotoTextRecognizer {

    override suspend fun recognizeText(path: String): String? {
        val bitmap = decodeSampled(path) ?: return null
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                client.process(image).awaitResult()
                    .text
                    .trim()
                    .ifEmpty { null }
            } finally {
                client.close()
            }
        } catch (e: Exception) {
            null
        } finally {
            bitmap.recycle()
        }
    }

    private fun decodeSampled(path: String): android.graphics.Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null
        var sample = 1
        var width = options.outWidth
        var height = options.outHeight
        while (width > MAX_DIMENSION || height > MAX_DIMENSION) {
            sample *= 2
            width /= 2
            height /= 2
        }
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(path, decodeOptions)
    }

    private companion object {
        const val MAX_DIMENSION = 2000
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result -> continuation.resume(result) }
    addOnFailureListener { error -> continuation.resumeWithException(error) }
    continuation.invokeOnCancellation {
        @Suppress("UNUSED_EXPRESSION")
        cancel()
    }
}
