package com.sabbirtop111.sabbircloud.core.update

import com.sabbirtop111.sabbircloud.BuildConfig
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val updateModule = module {
    single { UpdateChecker(BuildConfig.VERSION_NAME) }
    singleOf(::UpdateNotices)
    workerOf(::UpdateCheckWorker)
}
