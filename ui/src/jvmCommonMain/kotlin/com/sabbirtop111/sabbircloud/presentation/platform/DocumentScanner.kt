package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Platform document scanner (ML Kit on Android).
 *
 * [scan] eventually invokes exactly one callback: [onScanned] with the scanned
 * document reference (null when the user cancels), or [onUnavailable] when
 * scanning cannot run on this device.
 */
interface DocumentScanner {

    fun scan(onScanned: (String?) -> Unit, onUnavailable: () -> Unit)

    /**
     * Copies a scanned document under the user-chosen [displayName] and returns
     * a reference the import pipeline can read.
     */
    fun prepareImport(reference: String, displayName: String): String
}

val LocalDocumentScanner = staticCompositionLocalOf<DocumentScanner> {
    object : DocumentScanner {
        override fun scan(onScanned: (String?) -> Unit, onUnavailable: () -> Unit) {
            onUnavailable()
        }

        override fun prepareImport(reference: String, displayName: String): String = reference
    }
}
