package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Fingerprint wrap/unwrap for the vault master key. Implementations hand the sealed bytes to
 * the vault gate; the biometric prompt itself stays platform-side. The desktop default never
 * reports support, so the vault UI simply hides fingerprint actions there.
 */
interface VaultBiometric {

    val isSupported: Boolean

    fun encapsulate(
        masterKey: ByteArray,
        title: String,
        subtitle: String,
        onResult: (ByteArray?) -> Unit
    )

    fun decapsulate(
        sealed: ByteArray,
        title: String,
        subtitle: String,
        onResult: (ByteArray?) -> Unit
    )
}

object NoOpVaultBiometric : VaultBiometric {

    override val isSupported: Boolean = false

    override fun encapsulate(
        masterKey: ByteArray,
        title: String,
        subtitle: String,
        onResult: (ByteArray?) -> Unit
    ) {
        onResult(null)
    }

    override fun decapsulate(
        sealed: ByteArray,
        title: String,
        subtitle: String,
        onResult: (ByteArray?) -> Unit
    ) {
        onResult(null)
    }
}

val LocalVaultBiometric = staticCompositionLocalOf<VaultBiometric> { NoOpVaultBiometric }
