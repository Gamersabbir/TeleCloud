package com.sabbirtop111.sabbircloud.core.permissions

import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Auto-start and background-running toggles live in OEM security apps; Android has no standard
 * screen for them. Tries each known phone maker's startup manager, then falls back to this app's
 * own App info page, where ColorOS and FuntouchOS show the same toggles.
 */
fun openAutoStartSettings(context: Context) {
    for ((pkg, cls) in STARTUP_MANAGERS) {
        val intent = Intent().apply {
            component = ComponentName(pkg, cls)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val opened = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (opened) return
    }

    openAppSettings(context)
}

private val STARTUP_MANAGERS = listOf(
    // Oppo / Realme (ColorOS)
    "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
    "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
    // Vivo (FuntouchOS / OriginOS)
    "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
    // Xiaomi (MIUI / HyperOS)
    "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
    // Huawei / Honor (EMUI / MagicOS)
    "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
)
