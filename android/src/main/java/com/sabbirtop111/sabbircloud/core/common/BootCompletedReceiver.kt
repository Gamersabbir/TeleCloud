package com.sabbirtop111.sabbircloud.core.common

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sabbirtop111.sabbircloud.core.transfer.MediaTriggerScheduler
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Re-arms the media trigger at boot. Persisted JobScheduler jobs survive reboot on their own, but
 * OEM battery savers (ColorOS/FuntouchOS) drop them; scheduling again is cheap insurance. The
 * worker the trigger wakes checks the user's backup preferences before doing anything.
 */
class BootCompletedReceiver : BroadcastReceiver(), KoinComponent {

    private val mediaTriggerScheduler: MediaTriggerScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        runCatching { mediaTriggerScheduler.schedule() }
    }
}
