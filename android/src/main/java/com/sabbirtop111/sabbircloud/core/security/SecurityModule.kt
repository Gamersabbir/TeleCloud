package com.sabbirtop111.sabbircloud.core.security

import com.sabbirtop111.sabbircloud.core.security.vault.FileVaultStateStore
import com.sabbirtop111.sabbircloud.core.security.vault.VaultKeyring
import com.sabbirtop111.sabbircloud.core.security.vault.VaultPinGate
import com.sabbirtop111.sabbircloud.core.security.vault.VaultDecoyService
import com.sabbirtop111.sabbircloud.core.security.vault.VaultFileService
import com.sabbirtop111.sabbircloud.core.security.vault.VaultRecoveryService
import com.sabbirtop111.sabbircloud.core.security.vault.VaultStateStore
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val securityModule = module {
    singleOf(::AppLockManager)
    singleOf(::FileVaultStateStore) bind VaultStateStore::class
    single { VaultKeyring(get(), get(), get()) }
    single { VaultPinGate(get(), get()) }
    singleOf(::VaultRecoveryService)
    singleOf(::VaultFileService)
    singleOf(::VaultDecoyService)
}
