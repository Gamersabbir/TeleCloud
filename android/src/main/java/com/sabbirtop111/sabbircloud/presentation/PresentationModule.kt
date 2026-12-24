package com.sabbirtop111.sabbircloud.presentation

import com.sabbirtop111.sabbircloud.presentation.di.sharedUiModule
import com.sabbirtop111.sabbircloud.presentation.platform.AndroidPlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.platform.AndroidPowerSaveMonitor
import com.sabbirtop111.sabbircloud.presentation.platform.AndroidStandardFolderPaths
import com.sabbirtop111.sabbircloud.presentation.platform.PlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.platform.PowerSaveMonitor
import com.sabbirtop111.sabbircloud.presentation.platform.StandardFolderPaths
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val presentationModule = module {
    singleOf(::AndroidStandardFolderPaths) bind StandardFolderPaths::class
    singleOf(::AndroidPlatformCapabilities) bind PlatformCapabilities::class
    singleOf(::AndroidPowerSaveMonitor) bind PowerSaveMonitor::class
    includes(sharedUiModule)
}
