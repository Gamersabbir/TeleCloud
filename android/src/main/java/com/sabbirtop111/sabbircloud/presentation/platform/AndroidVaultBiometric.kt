package com.sabbirtop111.sabbircloud.presentation.platform

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Wraps the vault master key with a biometric-gated AndroidKeyStore key. The Keystore key
 * requires a fresh authentication per use and is invalidated when biometric enrollment
 * changes, in which case enrollment must be redone after PIN unlock.
 */
class AndroidVaultBiometric(
    private val activity: FragmentActivity?
) : VaultBiometric {

    override val isSupported: Boolean
        get() = activity != null &&
            BiometricManager.from(activity)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS

    override fun encapsulate(
        masterKey: ByteArray,
        title: String,
        subtitle: String,
        onResult: (ByteArray?) -> Unit
    ) {
        val host = activity ?: return onResult(null)
        val cipher = encryptionCipher() ?: return onResult(null)
        prompt(
            host = host,
            cipher = cipher,
            title = title,
            subtitle = subtitle,
            onSuccess = {
                val sealed = runCatching {
                    cipher.iv + cipher.doFinal(masterKey)
                }.getOrNull()
                onResult(sealed)
            },
            onError = { onResult(null) }
        )
    }

    override fun decapsulate(
        sealed: ByteArray,
        title: String,
        subtitle: String,
        onResult: (ByteArray?) -> Unit
    ) {
        val host = activity ?: return onResult(null)
        if (sealed.size <= IV_LENGTH) return onResult(null)
        val cipher = decryptionCipher(sealed) ?: return onResult(null)
        prompt(
            host = host,
            cipher = cipher,
            title = title,
            subtitle = subtitle,
            onSuccess = {
                val key = runCatching {
                    cipher.doFinal(sealed, IV_LENGTH, sealed.size - IV_LENGTH)
                }.getOrNull()
                onResult(key)
            },
            onError = { onResult(null) }
        )
    }

    private fun encryptionCipher(): Cipher? {
        val key = synchronizedKeyOrNull() ?: return null
        return runCatching {
            Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, key)
            }
        }.getOrElse {
            // Enrollment changed and invalidated the old key; mint a fresh one and retry.
            deleteKey()
            val fresh = synchronizedKeyOrNull() ?: return null
            runCatching {
                Cipher.getInstance(TRANSFORMATION).apply {
                    init(Cipher.ENCRYPT_MODE, fresh)
                }
            }.getOrNull()
        }
    }

    private fun decryptionCipher(sealed: ByteArray): Cipher? {
        val key = synchronizedKeyOrNull() ?: return null
        return runCatching {
            Cipher.getInstance(TRANSFORMATION).apply {
                init(
                    Cipher.DECRYPT_MODE,
                    key,
                    GCMParameterSpec(TAG_BITS, sealed, 0, IV_LENGTH)
                )
            }
        }.getOrNull()
    }

    @Synchronized
    private fun synchronizedKeyOrNull(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        return runCatching {
            val generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setUserAuthenticationRequired(true)
                    .setAuthenticationValidityDurationSeconds(-1)
                    .apply {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            setInvalidatedByBiometricEnrollment(true)
                        }
                    }
                    .build()
            )
            generator.generateKey()
        }.getOrNull()
    }

    @Synchronized
    private fun deleteKey() {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    private fun prompt(
        host: FragmentActivity,
        cipher: Cipher,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: () -> Unit
    ) {
        val prompt = BiometricPrompt(
            host,
            ContextCompat.getMainExecutor(host),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError()
                }
            }
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build(),
            BiometricPrompt.CryptoObject(cipher)
        )
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "sabbircloud_vault_biometric"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
        const val TAG_BITS = 128
    }
}
