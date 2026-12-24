package com.sabbirtop111.sabbircloud.di

import com.sabbirtop111.sabbircloud.core.common.commonModule
import com.sabbirtop111.sabbircloud.core.crypto.cryptoModule
import com.sabbirtop111.sabbircloud.core.dispatchers.dispatchersModule
import com.sabbirtop111.sabbircloud.core.files.filesModule
import com.sabbirtop111.sabbircloud.core.files.sharedFilesModule
import com.sabbirtop111.sabbircloud.core.logging.debugLogModule
import com.sabbirtop111.sabbircloud.core.media.mediaModule
import com.sabbirtop111.sabbircloud.core.network.networkModule
import com.sabbirtop111.sabbircloud.core.power.powerModule
import com.sabbirtop111.sabbircloud.core.permissions.permissionsModule
import com.sabbirtop111.sabbircloud.core.proxy.proxyModule
import com.sabbirtop111.sabbircloud.core.publish.publishModule
import com.sabbirtop111.sabbircloud.core.security.securityModule
import com.sabbirtop111.sabbircloud.core.telegram.telegramModule
import com.sabbirtop111.sabbircloud.core.transfer.transferEngineModule
import com.sabbirtop111.sabbircloud.core.transfer.transferModule
import com.sabbirtop111.sabbircloud.core.update.updateModule
import com.sabbirtop111.sabbircloud.data.local.database.daosModule
import com.sabbirtop111.sabbircloud.data.local.database.databaseModule
import com.sabbirtop111.sabbircloud.data.local.preferences.preferencesModule
import com.sabbirtop111.sabbircloud.data.repository.localDataModule
import com.sabbirtop111.sabbircloud.data.repository.repositoryModule
import com.sabbirtop111.sabbircloud.domain.usecase.useCaseModule
import com.sabbirtop111.sabbircloud.presentation.presentationModule

val appModules = listOf(
    commonModule,
    cryptoModule,
    dispatchersModule,
    filesModule,
    mediaModule,
    networkModule,
    powerModule,
    permissionsModule,
    proxyModule,
    publishModule,
    securityModule,
    telegramModule,
    transferModule,
    updateModule,
    databaseModule,
    daosModule,
    preferencesModule,
    repositoryModule,
    localDataModule,
    sharedFilesModule,
    debugLogModule,
    transferEngineModule,
    useCaseModule,
    presentationModule
)
