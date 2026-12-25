package com.sabbirtop111.sabbircloud.core.media

/**
 * Recognizes printed text inside a local image file so photos can be found
 * through search. Returns null when recognition is unavailable or finds nothing.
 */
interface PhotoTextRecognizer {
    suspend fun recognizeText(path: String): String?
}

object NoOpPhotoTextRecognizer : PhotoTextRecognizer {
    override suspend fun recognizeText(path: String): String? = null
}
